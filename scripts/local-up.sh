#!/usr/bin/env bash
# Levanta RingPass en tu computadora igual que en el EC2. Requisito: RingMatch corriendo en local
# con su plataforma compartida (en el repositorio ring-match: ./scripts/local-up.sh).
#   1) Verifica la plataforma (MySQL y redes)
#   2) Crea la base y el usuario de RingPass dentro de ese MySQL
#   3) Crea las vistas de solo lectura rm_* sobre la base de RingMatch
#   4) Backend + frontend
# Uso: ./scripts/local-up.sh   ->   http://localhost:8089 (o el WEB_HOST_PORT de tu .env)
set -euo pipefail
cd "$(dirname "$0")/.."

[ -f .env ] || { cp .env.example .env; echo "Se creó .env a partir de .env.example: revisa las contraseñas."; }
val() { grep -E "^$1=" .env | cut -d= -f2- ; }

echo "==> Plataforma compartida"
estado=$(docker inspect -f '{{.State.Health.Status}}' plataforma-mysql 2>/dev/null || echo "no existe")
if [ "$estado" != healthy ]; then
  echo "plataforma-mysql: $estado. Levanta primero RingMatch (ring-match/scripts/local-up.sh)." >&2
  exit 1
fi
docker network inspect plataforma-db  >/dev/null
docker network inspect plataforma-web >/dev/null 2>&1 || docker network create plataforma-web

echo "==> Base de datos de RingPass"
docker exec -e BASES="$(val DB_NAME):$(val DB_USER):$(val DB_PASSWORD)" plataforma-mysql \
  /docker-entrypoint-initdb.d/10-bases.sh

echo "==> Vistas de RingMatch"
./scripts/vistas-ringmatch.sh .env

echo "==> RingPass"
docker compose -p ringpass-local -f docker-compose.yml -f docker-compose.local.yml --env-file .env \
  up -d --build --remove-orphans
echo "RingPass en http://localhost:$(val WEB_HOST_PORT || echo 8089)"
