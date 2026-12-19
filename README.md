# Книжный каталог

Два сервиса на Java 21 и Spring Boot. Каталог хранит книги в PostgreSQL. Сервис рекомендаций выбирает другую книгу того же жанра. Основа проекта — [практика № 10 по ПКП](https://cloud.mail.ru/public/Nanr/rDYFhpptY).

## Запуск на зачёте

Нужны Docker Desktop с Linux-контейнерами и свободные порты 8080, 8081, 3000 и 9090. Запусти Docker Desktop. Открой PowerShell.

**С GitHub** выполни три команды. При первом запуске нужен доступ к Docker Hub, плагинам Jenkins и Maven Central.

```powershell
git clone https://github.com/pamellix/cunteinyr.git
cd cunteinyr
docker compose up -d --build jenkins
```

**С флешки** распакуй архив на диск компьютера. Открой PowerShell в папке с `images.tar`. Вместо трёх команд выше выполни одну.

```powershell
.\offline.cmd
```

1. Открой [Jenkins](http://127.0.0.1:8081/job/catalog/). Логин и пароль — **admin**.
2. Нажми **Build Now**. В **Console Output** дождись `Finished: SUCCESS`.
3. Проверь [список книг](http://127.0.0.1:8080/api/books) и [рекомендацию](http://127.0.0.1:8080/api/books/1/recommendation).
4. Открой [Grafana](http://127.0.0.1:3000/). Когда доступны оба сервиса, запусти `.\demo.cmd`. Скрипт отправит 30 запросов рекомендаций и один запрос книги № 99. Для неё ожидаем 404.
5. Через 5–15 секунд нажми **Trace ID** в таблице Grafana. Откроется один запрос с тремя участками.

Учебный стенд работает на localhost. Пароль `admin` задаётся при каждом запуске Jenkins. Jenkins управляет Docker на компьютере, поэтому используй только доверенные исходники. На общем компьютере останови проект после показа.

## Как показать пересборку

1. Выполни `curl.exe -X POST http://127.0.0.1:8080/api/books/1/favorite`. Запомни число отметок.
2. В [RecommendationController.java](recommendations/src/main/java/demo/recommendations/RecommendationController.java) замени «Советуем прочитать ещё одну книгу» на «Вам также понравится книга». Сохрани файл.
3. Нажми **Build Now**. После `SUCCESS` обнови страницу рекомендации. Текст изменится. В списке книг у первой книги останется прежнее значение `favorites`.

Jenkins видит сохранённый код через папку `/project`. Для этого не нужен push в GitHub. Если изменился сам Jenkinsfile, выполни `docker compose restart jenkins`.

## Что делает каждая часть

| Файл | Как объяснить на защите |
|---|---|
| [compose.yaml](compose.yaml) | Docker запускает Jenkins и четыре зависимости. Это база, Prometheus, Tempo и Grafana. Два Java-сервиса запускает уже Jenkins через тот же Compose. |
| [jenkins/Dockerfile](jenkins/Dockerfile) | Берём Jenkins, копируем в него клиент Docker и Compose. Штатный установщик добавляет плагины Pipeline. |
| [jenkins/init.groovy](jenkins/init.groovy) | При запуске Jenkins задаём локальный вход, запрещаем анонимный доступ и загружаем Jenkinsfile в задание catalog. |
| [Jenkinsfile](Jenkinsfile) | Сначала собираем образы с тестами. Затем запускаем сервисы и ждём готовности. В конце запрашиваем рекомендацию. |
| [Dockerfile](Dockerfile) | Maven собирает выбранный модуль в JAR. Во второй образ копируем JAR и запускаем его на Java без Maven. |

### Что значат строки Compose и Dockerfile

- `127.0.0.1:8081:8080` — браузер идёт на порт 8081 компьютера, Docker передаёт запрос на 8080 внутри Jenkins.
- `data:/var/lib/postgresql/data` — Docker хранит данные PostgreSQL в отдельном томе. Пересоздание контейнера сохраняет книги.
- `.:/project:ro` — папка проекта доступна Jenkins только для чтения. Через `/var/run/docker.sock` клиент Docker отдаёт команды движку хоста.
- `SERVICE` выбирает Maven-модуль для `-pl`. `BUILDER` выбирает образ Maven. На флешке в нём уже есть библиотеки. При обычной сборке Docker сохраняет скачанные библиотеки в кеше `/root/.m2`. Параметр `sharing=locked` даёт двум сборкам доступ к кешу по очереди.
- `--no-deps` оставляет инфраструктуру в покое. `--wait` ждёт успешного ответа `/actuator/health`. Команда `curl -f` завершает сборку с ошибкой при ответе 4xx или 5xx.

Если тесты упали, развёртывание не начинается. При замене одного экземпляра сервиса возможна короткая пауза. Автоматического отката нет.

### Откуда берутся графики и трассировки

**Метрики.** [Prometheus](http://127.0.0.1:9090/targets) каждые 5 секунд запрашивает `/actuator/prometheus` у обоих сервисов. Grafana читает эти данные. `sum(up)` показывает число доступных сервисов. `rate` считает прирост счётчика в секунду. Среднее время ответа получаем делением суммарного времени на количество запросов за тот же интервал. Служебные запросы Actuator исключены из графиков API.

**Трассировки.** Каталог принимает GET для книги № 1, читает PostgreSQL и отправляет POST на `http://recommendations:8080`. Имя сервиса разрешает Docker. Входящий GET, исходящий POST и приём POST вторым сервисом имеют общий Trace ID. Spring отправляет эти данные в Tempo. Grafana показывает время каждого участка. Время POST уже входит во время GET.

## Остановка и повторный запуск

```powershell
docker compose ps
docker compose down
```

Обычный `down` сохраняет тома. Для повторного запуска уже собранного проекта выполни `docker compose up -d --no-build`. Если нужны последующие сборки без сети, перед запуском в PowerShell задай `$env:BUILDER = "catalog-offline:2"`.
