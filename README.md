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

Распакуй `cunteinyr-USB.zip`. Для этой версии в `images.tar` нужен образ `catalog-jenkins:7`. В папке с `images.tar` вместо команд выше запусти скрипт для своей ОС.

- Windows — `.\offline.cmd`
- macOS / Linux — `bash offline.sh`

Для офлайн-образов на Apple Silicon и других ARM-компьютерах нужна эмуляция `linux/amd64`.

## 2. Войди в Jenkins

Открой [задание catalog](http://127.0.0.1:8081/job/catalog/) и войди как `admin` / `admin`. Этот вход действует и при первом запуске. [jenkins.yaml](jenkins/jenkins.yaml) задаёт учётку локального стенда.

## 3. Собери проект

При запуске контейнера Jenkins плагин Startup Trigger автоматически ставит задание `catalog` в очередь. Открой [задание catalog](http://127.0.0.1:8081/job/catalog/) и дождись `Finished: SUCCESS` в **Console Output**. Затем открой [каталог](http://127.0.0.1:8080/api/books) и [рекомендацию](http://127.0.0.1:8080/api/books/1/recommendation).

## Как настроен Jenkins

1. [compose.yaml](compose.yaml) поднимает Jenkins, PostgreSQL, Prometheus, Tempo и Grafana. Порт `127.0.0.1:8081` ведёт на порт `8080` внутри Jenkins. Оба Java-сервиса запустятся на стадии деплоя.
2. [jenkins/Dockerfile](jenkins/Dockerfile) добавляет Docker CLI и плагины Declarative Pipeline, Configuration as Code и Startup Trigger. Configuration as Code читает настройки входа из [jenkins.yaml](jenkins/jenkins.yaml).
3. [jenkins/config.xml](jenkins/config.xml) задаёт триггер запуска и путь к пайплайну. Файл копируется в образ как `config.xml.override`, поэтому при старте контейнера применяется версия задания из образа. Настройки задания, изменённые через интерфейс, заменяются при следующем запуске. Каждый прогон читает текущий `/project/Jenkinsfile`.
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
2. Перезапусти Jenkins командой `docker compose restart jenkins`. Дождись нового прогона `catalog` и `SUCCESS`, затем обнови [рекомендацию](http://127.0.0.1:8080/api/books/1/recommendation). Пушить изменения не нужно.

Если стенд уже работал со старым образом Jenkins, один раз обнови его командой `docker compose up -d --build jenkins`. Затем повторные запуски сборки можно проверять через `docker compose restart jenkins`.

## 6. Останови проект

```sh
docker compose down
```

Тома с данными и историей Jenkins сохраняются. Для повторного запуска стенда выполни `docker compose up -d --no-build jenkins`. При запуске с флешки используй скрипт `offline` для своей ОС, чтобы Jenkins получил образ с готовыми зависимостями Maven.
