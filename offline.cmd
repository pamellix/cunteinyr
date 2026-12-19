@echo off
setlocal
cd /d "%~dp0"
docker load -i images.tar || exit /b 1
set BUILDER=catalog-offline:2
docker compose up -d --no-build --pull never jenkins || exit /b 1
echo http://127.0.0.1:8081/job/catalog/
echo Login: admin   Password: admin
