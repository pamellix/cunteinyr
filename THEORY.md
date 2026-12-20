# Карточка к зачёту · книжный каталог

Начни с трёх схем. Затем открой [compose.yaml](compose.yaml), [Dockerfile](Dockerfile) и [Jenkinsfile](Jenkinsfile) и найди в них шаги из схем.

## 1. Как всё связано

**Запуск с нуля**

~~~text
GitHub или флешка → папка проекта
docker compose up … jenkins → Jenkins + PostgreSQL + Prometheus + Tempo + Grafana
Запуск Jenkins → Startup Trigger → сборка образов → тесты → запуск catalog и recommendations
~~~

**Один запрос после запуска**

~~~text
Браузер → GET /api/books/1/recommendation → catalog
catalog → читает книги из PostgreSQL
catalog → POST /internal/recommendations/1 → recommendations
recommendations → возвращает ID похожей книги и причину
catalog → возвращает браузеру книгу, reason и traceId
~~~

**Что видно в Grafana**

~~~text
Prometheus → каждые 5 секунд опрашивает /actuator/prometheus у двух сервисов
Оба сервиса → отправляют данные трассировки в Tempo
Grafana → запрашивает метрики в Prometheus, трассы в Tempo
~~~

Для пересборки измени текст причины в `RecommendationController.java`, сохрани файл и выполни `docker compose restart jenkins`. Startup Trigger запускает задание `catalog`. Jenkins видит правку в примонтированной папке. Docker собирает новый образ `recommendations`. Если тесты прошли, Compose обновляет контейнер. После `SUCCESS` новый текст виден в поле `reason`.

## 2. Docker и Dockerfile

**Docker Engine** собирает образы и управляет контейнерами. Команда `docker` отправляет задачи движку. **Образ** содержит приложение и среду запуска. **Контейнер** запускается из образа. **Том** хранит данные отдельно от контейнера. Например, новый контейнер PostgreSQL может подключить прежний том с книгами.

Один [Dockerfile](Dockerfile) обслуживает оба Java-модуля.

| Строка или блок | Что делает |
|---|---|
| `ARG BUILDER`, `FROM ${BUILDER} AS base` | Выбирает образ с Maven и Java 21. По умолчанию используется Maven-образ, при старте с флешки — образ с готовыми зависимостями. |
| `WORKDIR /build`, три `COPY` для `pom.xml` | Задаёт рабочую папку. Копирует общий POM и POM обоих модулей, чтобы Maven видел структуру проекта. |
| `FROM base AS build`, `ARG SERVICE`, `COPY ${SERVICE}/src …` | Выбирает модуль и копирует его исходники. Для `SERVICE=recommendations` в сборку попадает код рекомендаций. |
| `mvn -ntp -pl ${SERVICE} package -DskipTests` | Упаковывает выбранный модуль в JAR. `-pl` выбирает Maven-модуль, `-ntp` убирает индикатор загрузки. Тесты выделены в отдельную стадию Jenkins. |
| `FROM base AS tests`, два `COPY`, `mvn -ntp test` | Копирует исходники обоих модулей и запускает их тесты. Jenkins выбирает эту часть командой `docker build --target tests`. |

`RUN --mount=type=cache,target=/root/.m2,sharing=locked` сохраняет скачанные зависимости Maven между сборками. `sharing=locked` выдаёт доступ к общему кешу по очереди. При изменении исходника Docker пересчитывает зависящие от него шаги. Для образа каталога Docker может использовать прежние слои.

| Финальный блок | Что делает |
|---|---|
| `FROM eclipse-temurin:21-jre-alpine` | Берёт среду запуска Java. Maven остаётся на стадии сборки. |
| `ARG SERVICE`, `COPY --from=build … /app.jar` | Копирует JAR выбранного модуля из стадии `build`. |
| `USER 10001` | Запускает Java от обычного пользователя контейнера. |
| `HEALTHCHECK … wget … /actuator/health` | Каждые 5 секунд проверяет HTTP-ответ самого приложения. Compose использует этот статус при ожидании готовности. |
| `ENTRYPOINT ["java", "-jar", "/app.jar"]` | Задаёт команду запуска контейнера. |

[.dockerignore](.dockerignore) ограничивает контекст сборки POM-файлами и исходниками. **Контекст** — набор файлов, из которых Docker может брать данные для `COPY`. В этом проекте корень `.` даёт доступ к обоим Maven-модулям.

## 3. Compose · как соединяются семь контейнеров

| Сервисы | Что они делают |
|---|---|
| `db` | Хранит книги и авторов в PostgreSQL. `pg_isready` проверяет, принимает ли база подключения. |
| `catalog` и `recommendations` | Первый принимает запросы браузера и читает БД. Второй по HTTP получает кандидатов и выбирает книгу того же жанра. |
| `jenkins` | Собирает, тестирует и запускает два Java-сервиса. |
| `prometheus` и `tempo` | Собирают метрики и хранят трассировки соответственно. |
| `grafana` | Показывает данные из Prometheus и Tempo. |

| Что могут показать в compose.yaml | Как объяснить |
|---|---|
| `name: catalog-demo` | Фиксирует имя проекта Compose. Команды из терминала и Jenkins обращаются к одному стенду. |
| `image`, `build`, `args` | `image` указывает образ, `build` задаёт правила его сборки. `args` передаёт `SERVICE` и `BUILDER` в Dockerfile. |
| `ports: 127.0.0.1:8081:8080` | Слева адрес и порт компьютера, справа порт внутри контейнера. Браузер открывает Jenkins на `8081`. Внутри Jenkins слушает `8080`. |
| `depends_on`, `condition: service_healthy` | Зависимости задают порядок запуска. `service_healthy` дополнительно ждёт успешной проверки. Так каталог ждёт базу и рекомендации. |
| `volumes` | `data` хранит БД, `jenkins_home` — настройки и сборки, `metrics` и `traces` — метрики и трассы. Обычный `docker compose down` сохраняет эти тома. |

Compose создаёт общую сеть. В ней `db:5432` ведёт к PostgreSQL, а `recommendations:8080` — к рекомендациям. Внутри контейнера `localhost` указывает на этот контейнер. Поэтому проверка готовности каталога идёт через `127.0.0.1:8080`, а запрос из каталога в рекомендации идёт через имя `recommendations`.

**Как читать монтирование.** `./infra/prometheus.yml:/etc/prometheus/prometheus.yml:ro` подключает файл с компьютера по пути, который читает Prometheus. `ro` открывает файл только для чтения. `data:/var/lib/postgresql/data` подключает именованный том к каталогу данных PostgreSQL.

## 4. Jenkins · от первого старта до пересборки

1. [jenkins/Dockerfile](jenkins/Dockerfile) берёт Jenkins с Java 21. Из образа `docker:28-cli` копирует клиент Docker и плагины CLI, включая Compose. Команда `jenkins-plugin-cli` ставит Declarative Pipeline.
2. [jenkins/config.xml](jenkins/config.xml) попадает в шаблон `/usr/share/jenkins/ref/jobs/catalog/config.xml`. При первом старте Jenkins копирует его в свой рабочий каталог. Папка `jobs/catalog` задаёт имя задания. `sandbox` включает ограниченный режим исполнения Pipeline.
3. Мастер первого запуска отключён. Плагин Configuration as Code читает [jenkins.yaml](jenkins/jenkins.yaml), создаёт локального пользователя `admin` с паролем `admin` и закрывает анонимный доступ. Открываешь готовое задание `catalog`.
4. Startup Trigger ставит `catalog` в очередь при запуске Jenkins. При каждом прогоне строка `node { load '/project/Jenkinsfile' }` загружает актуальный [Jenkinsfile](Jenkinsfile). `.:/project:ro` даёт читать исходники. Через `/var/run/docker.sock` клиент Docker внутри Jenkins отправляет команды движку Docker. В нашем Compose Jenkins запущен как `root`, чтобы клиент мог обращаться к сокету на учебном стенде.

| Строки Jenkinsfile | Что делают |
|---|---|
| `pipeline`, `agent any` | Декларативный пайплайн. Jenkins выбирает доступный исполнитель. В нашем стенде он работает в контейнере Jenkins. |
| `environment`, `COMPOSE_FILE` | Указывают путь `/project/compose.yaml` для всех команд Compose. |
| `stages`, `stage`, `steps`, `sh` | Список стадий, отдельная стадия, список её шагов и запуск команды в оболочке. |

| Стадия | Команда и результат |
|---|---|
| **Сборка** | `docker compose build catalog recommendations` собирает два образа. |
| **Тесты** | `docker build --target tests --no-cache --build-arg BUILDER /project` выполняет тесты заново. `--build-arg BUILDER` передаёт выбранный Maven-образ, если он задан в окружении. |
| **Деплой** | `docker compose up -d --no-deps --wait catalog recommendations` запускает или обновляет сервисы. `-d` запускает в фоне, `--no-deps` пропускает зависимости, `--wait` ждёт готовности. |

При ошибке тестов стадия деплоя пропускается, прежние контейнеры продолжают работать. При успешной замене одного экземпляра `recommendations` возможна короткая пауза. `--wait` проверяет готовность, а новый текст демонстрируется отдельным запросом из браузера.

## 5. Java, БД и тесты

| Файлы | Зачем нужны |
|---|---|
| `pom.xml`, `catalog/pom.xml`, `recommendations/pom.xml` | Общий POM перечисляет модули и общие зависимости Spring Boot. POM каталога добавляет JDBC и драйвер PostgreSQL. |
| `CatalogApplication.java`, `RecommendationsApplication.java` | Точки входа двух Spring Boot-приложений. |
| `CatalogController.java`, `RecommendationClient.java` | Каталог читает книги и отправляет рекомендации список кандидатов с ID и жанром. Возвращает книгу, причину и Trace ID. Если книги нет, каталог отвечает 404 до вызова второго сервиса. |
| `RecommendationController.java` | Выбирает первую другую книгу того же жанра. Возвращает её ID и текст причины. |
| `schema.sql`, два `application.properties` | SQL создаёт таблицы и заполняет каталог. Настройки задают адрес БД, адрес рекомендаций, HTTP-точки для метрик и адрес Tempo. |

**Три теста.** Тест каталога проверяет 404 и отсутствие удалённого вызова для неизвестной книги. Два теста рекомендаций проверяют подбор другой книги того же жанра и 404, если подходящей книги или исходного ID нет.

## 6. Метрики и трассы

**Метрика** — число по множеству запросов. **Трасса** — путь одного запроса. Для рекомендации видны три участка: входящий GET в каталог, исходящий POST и приём POST сервисом рекомендаций. Клиент `RestClient` передаёт контекст трассировки, поэтому участки получают общий Trace ID. Запрос к PostgreSQL выполняется внутри обработки GET. Отдельный SQL-участок на этом стенде не настроен.

| Файл | Что настраивает |
|---|---|
| [infra/prometheus.yml](infra/prometheus.yml) | Опрос двух сервисов по `/actuator/prometheus` каждые 5 секунд. |
| [infra/tempo.yaml](infra/tempo.yaml) | Приём трассировок по OTLP HTTP на порту `4318`, локальное хранение и выдачу данных на `3200`. |
| [sources.yml](infra/provisioning/datasources/sources.yml) | Адреса Prometheus и Tempo, которыми пользуется Grafana. |
| [provider.yml](infra/provisioning/dashboards/provider.yml) | Папку `/etc/dashboards`, из которой Grafana читает шаблоны дашбордов. |
| [catalog.json](infra/dashboards/catalog.json) | Панели доступности, запросов, ошибок, времени ответа и таблицу трассировок. |

`sum(up)` показывает, сколько сервисов Prometheus успешно опрашивает. Среднее время ответа — суммарное время запросов, делённое на их число за тот же интервал. В графиках API запросы к Actuator исключены. На демонстрации сначала запусти скрипт нагрузки, затем в Grafana открой строку с **Trace ID**.

## 7. Запуск и файлы для зачёта

| Файл | Назначение |
|---|---|
| `offline.cmd` / `offline.sh` | Импортируют `images.tar`, передают `BUILDER=catalog-offline:2` и запускают Jenkins с инфраструктурой. Bash-версия выбирает `linux/amd64`, так как такой формат у образов с флешки. |
| `demo.cmd` / `demo.sh` | Делают 30 успешных запросов рекомендации и запрос книги № 99. Для книги № 99 ожидается 404. |
| `.gitattributes` / `.gitignore` | Первый задаёт окончания строк для файлов. Второй исключает из Git локальные сборки, архивы и служебные файлы. |
| [README.md](README.md) | Команды запуска, первый вход в Jenkins, демонстрация и остановка. |

Для показа открой [Jenkins](http://127.0.0.1:8081/job/catalog/), [рекомендацию](http://127.0.0.1:8080/api/books/1/recommendation) и [Grafana](http://127.0.0.1:3000/). После показа останови стенд командой `docker compose down`.

**Репетиция на две минуты.** Покажи в Compose строку `.:/project:ro` и монтирование `docker.sock`. Затем объясни на своих словах, как изменение текста у тебя на диске доходит до нового контейнера и появляется в ответе API.
