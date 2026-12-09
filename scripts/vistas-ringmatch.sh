#!/usr/bin/env bash
# Crea o actualiza las vistas de solo lectura rm_* dentro de la base de RingPass, apuntando a la
# base de RingMatch del MISMO ambiente. Es idempotente.
#   - El usuario de RingPass no recibe ningún permiso sobre la base de RingMatch.
#   - El dueño (DEFINER) de las vistas es lector_<base RingMatch>: una cuenta BLOQUEADA (no puede
#     iniciar sesión) que solo tiene SELECT sobre 5 tablas. Por eso un INSERT/UPDATE/DELETE a través
#     de las vistas se rechaza: las vistas son de solo lectura de verdad.
# Lo usan scripts/local-up.sh y el Jenkinsfile.
# Uso: ./scripts/vistas-ringmatch.sh ruta/al/.env
set -euo pipefail
ENV_FILE=${1:?Uso: $0 ruta/al/.env}
MYSQL_CONTAINER=${PLATAFORMA_MYSQL:-plataforma-mysql}

val() { grep -E "^$1=" "$ENV_FILE" | cut -d= -f2- ; }
RP=$(val DB_NAME)
RM=$(val RINGMATCH_DB)
for n in "$RP" "$RM"; do
  [[ "$n" =~ ^[a-z0-9_]+$ ]] || { echo "Nombre de base inválido: '$n'" >&2; exit 1; }
done

# root solo puede entrar desde dentro del contenedor; la clave nunca sale de él.
mysql_root() { docker exec -i "$MYSQL_CONTAINER" sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" --batch --skip-column-names "$@" 2>/dev/null' -- "$@"; }

faltan=$(mysql_root -e "
  SELECT GROUP_CONCAT(t.n) FROM (
    SELECT 'events' n UNION SELECT 'bouts' UNION SELECT 'boxers' UNION SELECT 'gyms' UNION SELECT 'weight_categories'
  ) t
  LEFT JOIN information_schema.tables i ON i.table_schema = '$RM' AND i.table_name = t.n
  WHERE i.table_name IS NULL;")
if [ -n "$faltan" ] && [ "$faltan" != "NULL" ]; then
  echo "Faltan tablas de RingMatch en '$RM': $faltan" >&2
  echo "Despliega RingMatch en este ambiente antes que RingPass." >&2
  exit 1
fi

LECTOR="lector_$RM"
D="DEFINER='$LECTOR'@'localhost' SQL SECURITY DEFINER"
mysql_root <<SQL
CREATE USER IF NOT EXISTS '$LECTOR'@'localhost' ACCOUNT LOCK;
GRANT SELECT ON \`$RM\`.events            TO '$LECTOR'@'localhost';
GRANT SELECT ON \`$RM\`.bouts             TO '$LECTOR'@'localhost';
GRANT SELECT ON \`$RM\`.boxers            TO '$LECTOR'@'localhost';
GRANT SELECT ON \`$RM\`.gyms              TO '$LECTOR'@'localhost';
GRANT SELECT ON \`$RM\`.weight_categories TO '$LECTOR'@'localhost';
CREATE OR REPLACE $D VIEW \`$RP\`.rm_events AS
  SELECT id, name, description, event_date, venue, status FROM \`$RM\`.events;
CREATE OR REPLACE $D VIEW \`$RP\`.rm_bouts AS
  SELECT id, event_id, red_corner_id, blue_corner_id, weight_category_id, bout_order, rounds FROM \`$RM\`.bouts;
CREATE OR REPLACE $D VIEW \`$RP\`.rm_boxers AS
  SELECT id, first_name, last_name, gym_id, weight_category_id, active FROM \`$RM\`.boxers;
CREATE OR REPLACE $D VIEW \`$RP\`.rm_gyms AS
  SELECT id, name FROM \`$RM\`.gyms;
CREATE OR REPLACE $D VIEW \`$RP\`.rm_weight_categories AS
  SELECT id, name FROM \`$RM\`.weight_categories;
SQL
echo "Vistas rm_* de solo lectura listas en '$RP' (origen: '$RM', dueño: $LECTOR)."
