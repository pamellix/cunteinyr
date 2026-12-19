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

## 2. Собери проект в Jenkins

1. Открой [Jenkins](http://127.0.0.1:8081/job/catalog/). Логин и пароль — `admin`.
2. Нажми **Build Now**. В **Console Output** дождись `Finished: SUCCESS`.
3. Проверь [каталог](http://127.0.0.1:8080/api/books) и [рекомендацию](http://127.0.0.1:8080/api/books/1/recommendation).

## 3. Покажи метрики и трассировку

Открой [Grafana](http://127.0.0.1:3000/). Дождись двух доступных сервисов. В папке проекта запусти скрипт нагрузки.

- Windows — `.\demo.cmd`
- macOS / Linux — `bash demo.sh`

Последний ответ `404` ожидаемый. Через 5–15 секунд нажми **Trace ID** в таблице Grafana.

## 4. Покажи пересборку

1. Измени текст «Советуем прочитать ещё одну книгу» в [RecommendationController.java](recommendations/src/main/java/demo/recommendations/RecommendationController.java). Сохрани файл.
2. Снова нажми **Build Now**. После `SUCCESS` обнови [рекомендацию](http://127.0.0.1:8080/api/books/1/recommendation). Пушить изменения не нужно.

## 5. Останови проект

```sh
docker compose down
```

Повторный запуск собранного проекта — `docker compose up -d --no-build`.
