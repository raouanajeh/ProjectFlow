#!/usr/bin/env bash
# Démarre ProjectFlow V1 en local : base PostgreSQL, API Spring Boot et frontend Angular.
# Usage : ./start-v1.sh [--rebuild]      Arrêt : ./stop-v1.sh
set -euo pipefail
cd "$(dirname "$0")"
source scripts/env.sh
trap 'printf "\033[1;31m[V%s] ERREUR :\033[0m arrêt inattendu (ligne %s : %s)\n" "$PF_VERSION" "$LINENO" "$BASH_COMMAND" >&2' ERR
pf_check_prereqs

pf_running_pid backend >/dev/null \
  && pf_fail "la V1 semble déjà démarrée (./stop-v1.sh pour l'arrêter)"
pf_port_free "$PF_BACKEND_PORT" || pf_fail "le port $PF_BACKEND_PORT est déjà utilisé"
pf_port_free "$PF_FRONTEND_PORT" || pf_fail "le port $PF_FRONTEND_PORT est déjà utilisé"

pf_info "1/4 Base de données"
bash scripts/setup-db.sh

pf_info "2/4 Compilation du backend"
JAR=$(pf_backend_jar || true)
if [ "${1:-}" = "--rebuild" ] || [ -z "$JAR" ] || [ -n "$(find backend/src/main backend/pom.xml -newer "$JAR" -print -quit)" ]; then
  pf_info "    sources modifiées ou jar absent : mvn package (1 à 2 minutes)"
  (cd backend && mvn -B -q -DskipTests package) || pf_fail "compilation du backend impossible"
else
  pf_info "    jar à jour : $(basename "$JAR") (./start-v1.sh --rebuild pour forcer)"
fi

pf_info "3/4 Démarrage de l'API sur le port $PF_BACKEND_PORT (journal : logs/backend.log)"
SPRING_PROFILES_ACTIVE=dev SERVER_PORT=$PF_BACKEND_PORT DB_URL=$(pf_jdbc_url "$PF_DB_NAME") \
  DB_USERNAME=$PF_DB_USER DB_PASSWORD=$PF_DB_PASSWORD CORS_ORIGINS=http://localhost:$PF_FRONTEND_PORT \
  pf_start_process backend "$PF_LOG_DIR/backend.log" java -jar "$(pf_backend_jar)"
pf_wait_http "http://localhost:$PF_BACKEND_PORT/actuator/health" 120 \
  || { tail -30 "$PF_LOG_DIR/backend.log"; pf_stop_process backend; pf_fail "l'API n'a pas démarré"; }

pf_info "4/4 Démarrage du frontend sur le port $PF_FRONTEND_PORT (journal : logs/frontend.log)"
if [ ! -d frontend/node_modules ]; then
  (cd frontend && npm ci --no-audit --no-fund) || pf_fail "installation des dépendances npm impossible"
fi
(cd frontend && pf_start_process frontend "$PF_LOG_DIR/frontend.log" npx ng serve --port "$PF_FRONTEND_PORT")
pf_wait_http "http://localhost:$PF_FRONTEND_PORT" 180 \
  || { tail -30 "$PF_LOG_DIR/frontend.log"; pf_fail "le frontend n'a pas démarré (l'API reste active)"; }

# Vérifie la chaîne complète navigateur -> proxy Angular -> API : une connexion vide doit être refusée (400) par l'API.
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST -H 'Content-Type: application/json' -d '{}' \
  "http://localhost:$PF_FRONTEND_PORT/api/auth/login")
[ "$code" = "400" ] || pf_fail "le proxy Angular ne joint pas l'API (code HTTP $code au lieu de 400), voir frontend/proxy.conf.json"
pf_info "Proxy Angular -> API vérifié (http://localhost:$PF_FRONTEND_PORT/api -> :$PF_BACKEND_PORT)"

cat <<MSG

ProjectFlow V1 est démarré.
  Application : http://localhost:$PF_FRONTEND_PORT
  API         : http://localhost:$PF_BACKEND_PORT/api
  Swagger     : http://localhost:$PF_BACKEND_PORT/swagger-ui.html
  Comptes     : admin@projectflow.tn / Admin@2026, sana.trabelsi@projectflow.tn / Manager@2026,
                yasmine.hamdi@projectflow.tn / Member@2026
  Arrêt       : ./stop-v1.sh
MSG
