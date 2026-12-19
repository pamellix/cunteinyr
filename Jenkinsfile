node {
    stage('Build and test') {
        sh 'cd /project && docker compose build catalog recommendations'
    }
    stage('Deploy') {
        sh 'cd /project && docker compose up -d --no-deps --wait catalog recommendations'
    }
    stage('Check API') {
        sh 'curl -f http://catalog:8080/api/books/1/recommendation'
    }
}
