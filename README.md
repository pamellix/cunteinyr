# Книжный каталог — Windows, macOS и Linux

[Карточка по теории к зачёту](THEORY.md)

## 1. Запусти Docker и открой терминал

Запусти Docker Desktop. На Linux подойдёт Docker Engine с Compose v2. Открой PowerShell на Windows или Bash на macOS и Linux.

**С GitHub**

```sh
git clone https://github.com/pamellix/cunteinyr.git
cd cunteinyr
docker compose up -d --build jenkins
```

**С флешки без интернета**

Распакуй `cunteinyr-USB.zip`. В папке с `images.tar` вместо команд выше запусти скрипт для своей ОС.

- Windows — `.\offline.cmd`
- macOS / Linux — `bash offline.sh`

Для офлайн-образов на Apple Silicon и других ARM-компьютерах нужна эмуляция `linux/amd64`.

## 2. Войди в Jenkins

Открой [задание catalog](http://127.0.0.1:8081/job/catalog/). Если видишь **Sign in**, войди как `admin` / `admin`. Если задание уже открыто, переходи к **Build Now**.

<details>
<summary>Первый запуск с пустым томом Jenkins · экран Unlock Jenkins</summary>

Команда нужна только на экране **Unlock Jenkins**. Подставь её вывод в поле **Administrator password**.

```sh
docker compose exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

Выбери **Select plugins to install → None → Install**. Pipeline уже есть в образе. Создай пользователя `admin` с паролем `admin` и заверши настройку.

После настройки Jenkins хранит пользователя в томе `jenkins_home` и удаляет файл `initialAdminPassword`. При следующих запусках войди обычным паролем.

</details>

## 3. Собери проект

В [задании catalog](http://127.0.0.1:8081/job/catalog/) нажми **Build Now**. В **Console Output** дождись `Finished: SUCCESS`. Открой [каталог](http://127.0.0.1:8080/api/books) и [рекомендацию](http://127.0.0.1:8080/api/books/1/recommendation).

## Как настроен Jenkins

1. [compose.yaml](compose.yaml) поднимает Jenkins, PostgreSQL, Prometheus, Tempo и Grafana. Порт `127.0.0.1:8081` ведёт на порт `8080` внутри Jenkins. Оба Java-сервиса запустятся на стадии деплоя.
2. [jenkins/Dockerfile](jenkins/Dockerfile) берёт образ Jenkins, добавляет команды `docker` и `docker compose` и устанавливает плагин Declarative Pipeline.
3. [jenkins/config.xml](jenkins/config.xml) попадает в образ по пути `/usr/share/jenkins/ref/jobs/catalog/config.xml`. При первом запуске Jenkins копирует его в свой рабочий каталог. Папка `jobs/catalog` задаёт имя задания, а строка `node { load '/project/Jenkinsfile' }` загружает пайплайн при каждом нажатии **Build Now**.
4. Монтирование `.:/project:ro` даёт Jenkins доступ к текущим исходникам. `ro` означает «только чтение». Через `/var/run/docker.sock` Jenkins передаёт команды движку Docker. Том `jenkins_home` хранит настройки и историю сборок.

В [Jenkinsfile](Jenkinsfile) три стадии.

| Стадия | Что происходит |
|---|---|
| Сборка | `docker compose build` собирает образы `catalog` и `recommendations`. Maven упаковывает JAR с `-DskipTests`. |
| Тесты | `docker build --target tests` выполняет `mvn test` для обоих сервисов. Флаг `--no-cache` запускает тесты заново при каждой сборке. |
| Деплой | `docker compose up` запускает или обновляет сервисы. `--no-deps` пропускает их зависимости, `--wait` ждёт готовности контейнеров. |

`COMPOSE_FILE` указывает на `/project/compose.yaml`. При запуске с флешки `BUILDER` выбирает Maven-образ с загруженными зависимостями. Если тесты падают, Jenkins пропускает деплой.

## Как читать Compose

`compose.yaml` — стандартное имя. Docker Compose находит файл в текущей папке. Имя проекта `catalog-demo` задаёт общий префикс контейнеров и томов. Это позволяет Jenkins и командам из терминала работать с одним стендом.

- `services` описывает контейнеры. `image` указывает готовый образ, `build` задаёт его сборку.
- `depends_on` задаёт порядок старта. `service_healthy` ждёт готовности PostgreSQL и сервиса рекомендаций перед запуском каталога.
- `volumes` подключает конфиги и сохраняет данные. Отдельная сеть в YAML не нужна. Compose создаёт её сам, а сервисы обращаются друг к другу по имени, например `db:5432`.

## 4. Покажи метрики и трассировку

Открой [Grafana](http://127.0.0.1:3000/). Дождись двух доступных сервисов. В папке проекта запусти скрипт нагрузки.

- Windows — `.\demo.cmd`
- macOS / Linux — `bash demo.sh`

Скрипт делает 30 запросов рекомендаций и один запрос отсутствующей книги. Последний ответ `404` ожидаемый. Покажи графики частоты запросов и времени ответа. В таблице трассировок нажми **Trace ID**. Внутри видны запрос в каталог и вызов сервиса рекомендаций.

## 5. Покажи пересборку

1. Измени текст «Советуем прочитать ещё одну книгу» в [RecommendationController.java](recommendations/src/main/java/demo/recommendations/RecommendationController.java). Сохрани файл.
2. Снова нажми **Build Now**. После `SUCCESS` обнови [рекомендацию](http://127.0.0.1:8080/api/books/1/recommendation). Пушить изменения не нужно.

## 6. Останови проект

```sh
docker compose down
```

Тома с данными и историей Jenkins сохраняются. Повторный запуск собранного проекта — `docker compose up -d --no-build`. Если нужны пересборки без интернета, снова запусти скрипт `offline` для своей ОС и нажми **Build Now**.
