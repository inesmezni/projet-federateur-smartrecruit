pipeline {
       agent {
        node {
            label ''
            customWorkspace 'C:/jenkins-workspace/smartrecruit'   // dossier accessible en écriture par Docker
        }
    }

    options {
        skipDefaultCheckout()
        disableConcurrentBuilds()
    }

    triggers {
        pollSCM('H/2 * * * *')   // vérifie GitHub toutes les 2 minutes
    }

    environment {
        ENV_FILE = credentials('smartrecruit-env')   // fichier .env stocké dans Jenkins
    }

    stages {
        stage('Checkout') {
            steps { checkout scm }
        }

        stage('Build') {
            parallel {
                stage('Backend') {
                    steps {
                        bat 'docker run --rm -v smartrecruit_m2:/root/.m2 -v "%WORKSPACE%/backend:/app" -w /app maven:3.9-eclipse-temurin-21 mvn -B compile'
                    }
                }
                stage('Frontend') {
                    steps {
                        bat 'docker run --rm -v "%WORKSPACE%/frontend:/app" -v /app/node_modules -w /app node:22-alpine sh -c "npm ci && npm run build"'
                    }
                }
            }
        }

        stage('Test') {
            parallel {
                stage('JUnit') {
                    steps {
                        bat 'docker run --rm -v smartrecruit_m2:/root/.m2 -v "%WORKSPACE%/backend:/app" -w /app maven:3.9-eclipse-temurin-21 mvn -B verify'
                    }
                }
                stage('Pytest') {
                    steps {
                        bat 'docker run --rm -v smartrecruit_pip:/root/.cache/pip -v "%WORKSPACE%/ai-service:/app" -v "%WORKSPACE%/data:/data:ro" -w /app python:3.12-slim sh -c "pip install -q -r requirements-dev.txt --extra-index-url https://download.pytorch.org/whl/cpu && ruff check . && pytest -v --cov=app --cov-fail-under=70 --junitxml=rapport.xml"'
                    }
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'backend/target/surefire-reports/*.xml, ai-service/rapport.xml'
                }
            }
        }

        stage('Docker Build') {
            steps { bat 'docker compose --env-file "%ENV_FILE%" build' }
        }

        stage('Deploy') {
            steps { bat 'docker compose --env-file "%ENV_FILE%" up -d --wait' }
        }

        stage('Verify') {
            steps {
                bat 'curl -fsS -o NUL http://localhost:3000/'
                bat 'curl -fsS -o NUL http://localhost:3000/api/v1/offres'
            }
        }
    }

    post {
        success { echo 'SmartRecruit déployé : http://localhost:3000' }
        failure { echo 'Échec : consulter la première étape en rouge' }
    }
}