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
        VERSION  = "1.0.${BUILD_NUMBER}"             // une version par build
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

                stage('Load Images') {
            steps {
                script {
                    for (s in ['backend', 'frontend', 'ai-service']) {
                        bat "docker tag smartrecruit-prod-${s}:latest smartrecruit-${s}:%VERSION%"
                        bat "docker save smartrecruit-${s}:%VERSION% | docker exec -i minikube ctr -n k8s.io images import -"
                    }
                }
            }
        }

        stage('Deploy to Minikube') {
            steps {
                script {
                    // remplace la version 1.0.0 par celle du build
                    for (f in ['backend', 'frontend', 'ai-service']) {
                        writeFile file: "k8s/${f}.yaml", text: readFile("k8s/${f}.yaml").replace(':1.0.0', ":${env.VERSION}")
                    }
                }
                bat 'kubectl apply -f k8s/ -n smartrecruit'
            }
        }

        stage('Verify') {
            steps {
                bat 'kubectl rollout status deployment/ai-service -n smartrecruit --timeout=300s'
                bat 'kubectl rollout status deployment/backend -n smartrecruit --timeout=300s'
                bat 'kubectl rollout status deployment/frontend -n smartrecruit --timeout=300s'
                bat 'kubectl get --raw /api/v1/namespaces/smartrecruit/services/frontend:80/proxy/api/v1/offres'
            }
        }
        
        stage('Monitoring') {
            steps {
                bat 'kubectl apply -f k8s/monitoring/ -n smartrecruit'
                bat 'kubectl rollout status deployment/prometheus -n smartrecruit --timeout=300s'
                bat 'kubectl rollout status deployment/grafana -n smartrecruit --timeout=300s'
            }
        }
        
        stage('Performance') {
            steps {
                bat 'kubectl run k6-%BUILD_NUMBER% -n smartrecruit --rm -i --restart=Never --image=grafana/k6:2.4.0 -- run --quiet - < performance/charge.js'
            }
        }
    }

    post {
        success { echo "SmartRecruit ${env.VERSION} déployé sur Minikube" }
        failure { echo 'Échec : consulter la première étape en rouge' }
    }
}