// Pipeline de RingPass. En Jenkins se crean DOS jobs tipo "Pipeline" que leen este archivo:
//   ringpass-test  -> rama */test  -> https://ringmatch.duckdns.org/ringpass-test/ringpass/
//   ringpass-prod  -> rama */prod  -> https://ringmatch.duckdns.org/ringpass/ringpass/
// Requisitos en el servidor:
//   - la plataforma compartida (infra/plataforma del repositorio ring-match) ya levantada
//   - RingMatch desplegado en el mismo ambiente (RingPass lee sus eventos por vistas de solo lectura)
// Credenciales en Jenkins (nada sensible en el repositorio):
//   Jenkins              Username with password (usuario + token de GitHub) para clonar
//   ringpass-test-env    Secret file con el .env de test
//   ringpass-prod-env    Secret file con el .env de prod
pipeline {
    agent any

    options {
        skipDefaultCheckout()
        disableConcurrentBuilds()
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '15'))
        timeout(time: 30, unit: 'MINUTES')
    }

    environment {
        APP_NAME = 'ringpass'
        PLATAFORMA_MYSQL = 'plataforma-mysql'
    }

    stages {
        stage('Checkout') {
            steps {
                script {
                    def scmVars = checkout scm
                    def branch = (env.BRANCH_NAME ?: scmVars.GIT_BRANCH ?: '').replaceFirst(/^origin\//, '')
                    if (!(branch in ['test', 'prod'])) {
                        // Respaldo: el ambiente se toma del nombre del job (ringpass-test / ringpass-prod)
                        branch = env.JOB_NAME.tokenize('/').last().tokenize('-').last()
                    }
                    if (!(branch in ['test', 'prod'])) {
                        error "No se pudo determinar el ambiente (rama '${branch}'). Usa las ramas test o prod."
                    }
                    env.DEPLOY_ENV = branch
                    env.COMPOSE_PROJECT = "${env.APP_NAME}-${branch}"
                    env.ENV_CREDENTIAL = "${env.APP_NAME}-${branch}-env"
                    // Debe coincidir con ROUTES en infra/plataforma/.env del servidor (repo ring-match)
                    env.PUBLIC_PATH = branch == 'prod' ? "/${env.APP_NAME}/${env.APP_NAME}/" : "/${env.APP_NAME}-${branch}/${env.APP_NAME}/"
                    currentBuild.displayName = "#${env.BUILD_NUMBER} ${branch}"
                }
                sh 'git log -1 --oneline'
            }
        }

        stage('Pruebas backend') {
            steps {
                dir('backend') {
                    sh 'chmod +x mvnw && ./mvnw -B test'
                }
            }
            post {
                always { junit allowEmptyResults: true, testResults: 'backend/target/surefire-reports/*.xml' }
            }
        }

        stage('Lint y pruebas frontend') {
            // Corre en un contenedor de Node para no instalar Node en el servidor.
            steps {
                sh '''
                    docker run --rm -u "$(id -u):$(id -g)" -e HOME=/tmp \
                      -v "$WORKSPACE/frontend:/app" -w /app node:22-alpine \
                      sh -c "npm ci --no-audit --no-fund && npm run lint && npm test"
                '''
            }
        }

        stage('Plataforma compartida') {
            steps {
                sh '''
                    docker network inspect plataforma-web >/dev/null
                    docker network inspect plataforma-db  >/dev/null
                    # El healthcheck puede decir "healthy" mientras MySQL todavía se inicializa con un
                    # servidor temporal sin red; se espera hasta que acepte conexiones TCP (hasta 5 min).
                    for i in $(seq 1 60); do
                      docker exec "$PLATAFORMA_MYSQL" mysqladmin ping -h127.0.0.1 --silent >/dev/null 2>&1 && { echo "Plataforma lista"; exit 0; }
                      echo "Esperando MySQL compartido ($i/60)..."; sleep 5
                    done
                    echo "MySQL compartido no responde"; exit 1
                '''
            }
        }

        stage('Base de datos') {
            steps {
                withCredentials([file(credentialsId: env.ENV_CREDENTIAL, variable: 'ENV_FILE')]) {
                    sh '''
                        val() { grep -E "^$1=" "$ENV_FILE" | cut -d= -f2- ; }
                        # Base y usuario propios de RingPass (idempotente, script de la plataforma)
                        docker exec -e BASES="$(val DB_NAME):$(val DB_USER):$(val DB_PASSWORD)" "$PLATAFORMA_MYSQL" \
                          /docker-entrypoint-initdb.d/10-bases.sh
                        # Vistas rm_* de solo lectura sobre la base de RingMatch del mismo ambiente
                        chmod +x scripts/vistas-ringmatch.sh
                        ./scripts/vistas-ringmatch.sh "$ENV_FILE"
                    '''
                }
            }
        }

        stage('Build de imágenes') {
            steps {
                withCredentials([file(credentialsId: env.ENV_CREDENTIAL, variable: 'ENV_FILE')]) {
                    sh 'docker compose -p "$COMPOSE_PROJECT" --env-file "$ENV_FILE" build --pull'
                }
            }
        }

        // --force-recreate: cada despliegue usa la imagen recién construida (si no, Compose puede dejar el contenedor
        // anterior corriendo con una imagen sin etiqueta).
        stage('Despliegue') {
            steps {
                withCredentials([file(credentialsId: env.ENV_CREDENTIAL, variable: 'ENV_FILE')]) {
                    sh 'docker compose -p "$COMPOSE_PROJECT" --env-file "$ENV_FILE" up -d --force-recreate --remove-orphans'
                }
            }
        }

        stage('Verificación de salud') {
            steps {
                withCredentials([file(credentialsId: env.ENV_CREDENTIAL, variable: 'ENV_FILE')]) {
                    sh '''
                        dc() { docker compose -p "$COMPOSE_PROJECT" --env-file "$ENV_FILE" "$@"; }
                        for i in $(seq 1 30); do
                          if dc exec -T backend curl -fs http://localhost:8080/actuator/health | grep -q UP; then
                            echo "Backend saludable"
                            # El frontend sirve la app y su Nginx alcanza al backend por /api/
                            dc exec -T frontend wget -qO- http://127.0.0.1/ | grep -q '<div id="root">'
                            dc exec -T frontend sh -c 'wget -S -qO- http://127.0.0.1/api/ping 2>&1 | grep -q "HTTP/1.1 401"'
                            echo "Frontend y proxy /api listos"
                            exit 0
                          fi
                          echo "Esperando backend ($i/30)..."; sleep 5
                        done
                        dc logs --tail=80 backend
                        exit 1
                    '''
                }
            }
        }
    }

    post {
        success { echo "Pipeline OK · ${env.APP_NAME} desplegado en ${env.DEPLOY_ENV}" }
        always  { sh 'docker image prune -f >/dev/null 2>&1 || true' }
    }
}
