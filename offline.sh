#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"

# Все образы в images.tar собраны для x86-64.
export DOCKER_DEFAULT_PLATFORM=linux/amd64
export BUILDER=catalog-offline:2
docker load -i images.tar
docker compose up -d --no-build --pull never jenkins

echo "http://127.0.0.1:8081/job/catalog/"
echo "Login: admin   Password: admin"
