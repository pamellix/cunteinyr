@echo off
setlocal
cd /d "%~dp0"
docker load -i images.tar || exit /b 1
set BUILDER=catalog-offline:1
docker compose up -d --no-build --pull never jenkins || exit /b 1
echo Jenkins: http://127.0.0.1:8081/job/catalog/
echo User: admin
echo When Jenkins is ready, run this command to get your password:
echo docker compose exec jenkins cat /var/jenkins_home/secrets/catalog-password
