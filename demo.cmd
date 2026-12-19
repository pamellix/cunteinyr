@echo off
for /L %%i in (1,1,30) do (
    curl.exe -fsS -o NUL http://127.0.0.1:8080/api/books/1/recommendation || exit /b 1
)
curl.exe -sS -i http://127.0.0.1:8080/api/books/99/recommendation
