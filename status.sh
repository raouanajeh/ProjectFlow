#!/usr/bin/env bash
# État de PostgreSQL, des 6 bases, des API et des frontends V1 et V2.
ok() { printf '  \033[32m%-34s OK\033[0m %s\n' "$1" "${2:-}"; }
ko() { printf '  \033[31m%-34s ARRÊTÉ / INACCESSIBLE\033[0m %s\n' "$1" "${2:-}"; }
echo "PostgreSQL (localhost:5432)"
if pg_isready -q -h localhost -p 5432; then ok "serveur"; else ko "serveur" "(sudo systemctl start postgresql)"; fi
for db in projectflow_v1 projectflow_v1_test projectflow_v1_e2e projectflow_v2 projectflow_v2_test projectflow_v2_e2e; do
  if PGPASSWORD=${PF_DB_PASSWORD:-projectflow} psql -X -q -h localhost -U "${PF_DB_USER:-projectflow}" -d "$db" -tAc 'SELECT 1' >/dev/null 2>&1; then
    ok "base $db"; else ko "base $db" "(./V${db:13:1}/setup.sh)"; fi
done
for v in 1 2; do
  echo "ProjectFlow V$v"
  h=$(curl -s -m 3 "http://localhost:808$v/actuator/health")
  [[ $h == *'"UP"'* ]] && ok "API http://localhost:808$v" "swagger : /swagger-ui.html" || ko "API http://localhost:808$v"
  c=$(curl -s -m 3 -o /dev/null -w '%{http_code}' "http://localhost:420$v/")
  [ "$c" = 200 ] && ok "frontend http://localhost:420$v" || ko "frontend http://localhost:420$v"
done
