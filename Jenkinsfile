pipeline {
    agent any

    environment {
        COMPOSE_FILE = '/project/compose.yaml'
    }

    stages {
        stage('Сборка') {
            steps {
                sh 'docker compose build catalog recommendations'
            }
        }

        stage('Тесты') {
            steps {
                sh 'docker build --target tests --no-cache --build-arg BUILDER /project'
            }
        }

        stage('Деплой') {
            steps {
                sh 'docker compose up -d --no-deps --wait catalog recommendations'
            }
        }
    }
}
