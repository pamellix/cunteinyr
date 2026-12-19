#!/usr/bin/env bash
set -e

for i in {1..30}; do
    curl -fsS -o /dev/null http://127.0.0.1:8080/api/books/1/recommendation
done

# Книги 99 нет в каталоге. Ожидаем HTTP 404.
curl -sS -i http://127.0.0.1:8080/api/books/99/recommendation
