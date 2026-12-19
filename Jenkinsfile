node {
    stage('Build and test') {
        sh 'cd /project && docker compose build catalog recommendations'
    }
    stage('Deploy') {
        sh 'cd /project && docker compose up -d --wait --no-build --no-deps recommendations catalog'
    }
    stage('Check API') {
        sh '''
            curl -fsS http://catalog:8080/api/books/1/recommendation > result.json
            cat result.json
            grep -q '"id":2' result.json
        '''
    }
}
