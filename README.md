# Книжный каталог — Windows, macOS и Linux

## 1. Запусти Docker и открой терминал

Windows — PowerShell. macOS и Linux — терминал с Bash. Нужен Docker Compose v2.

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

## 2. Настрой Jenkins один раз

1. Открой [Jenkins](http://127.0.0.1:8081/). Если он просит разблокировку, получи стартовый пароль командой ниже.
2. Выбери **Select plugins to install → None → Install**. Pipeline уже есть в образе. Создай локального пользователя `admin` с паролем `admin`.

```sh
docker compose exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

## 3. Собери проект

В [задании catalog](http://127.0.0.1:8081/job/catalog/) нажми **Build Now**. В **Console Output** дождись `Finished: SUCCESS`. Открой [каталог](http://127.0.0.1:8080/api/books) и [рекомендацию](http://127.0.0.1:8080/api/books/1/recommendation).

`jenkins/config.xml` добавляет задание `catalog`. Три стадии описаны в [Jenkinsfile](Jenkinsfile).

## 4. Покажи метрики и трассировку

Открой [Grafana](http://127.0.0.1:3000/). Дождись двух доступных сервисов. В папке проекта запусти скрипт нагрузки.

- Windows — `.\demo.cmd`
- macOS / Linux — `bash demo.sh`

Последний ответ `404` ожидаемый. Через 5–15 секунд нажми **Trace ID** в таблице Grafana.

## 5. Покажи пересборку

1. Измени текст «Советуем прочитать ещё одну книгу» в [RecommendationController.java](recommendations/src/main/java/demo/recommendations/RecommendationController.java). Сохрани файл.
2. Снова нажми **Build Now**. После `SUCCESS` обнови [рекомендацию](http://127.0.0.1:8080/api/books/1/recommendation). Пушить изменения не нужно.

## 6. Останови проект

```sh
docker compose down
```

Повторный запуск собранного проекта — `docker compose up -d --no-build`.
