#!/usr/bin/env bash
# Configuration de ProjectFlow V2 : ports et bases dédiés, pour que V1 et V2 tournent en même temps sans conflit.
# Chaque valeur peut être remplacée par une variable d'environnement PF_* avant de lancer un script.
PF_VERSION=2
PF_ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
PF_BACKEND_PORT=${PF_BACKEND_PORT:-8082}     # API (développement)
PF_FRONTEND_PORT=4202                        # Angular (fixé dans frontend/angular.json et proxy.conf.json)
PF_E2E_PORT=${PF_E2E_PORT:-8092}             # API temporaire des scénarios de test
PF_DB_HOST=${PF_DB_HOST:-localhost}
PF_DB_PORT=${PF_DB_PORT:-5432}
PF_DB_USER=${PF_DB_USER:-projectflow}
PF_DB_PASSWORD=${PF_DB_PASSWORD:-projectflow}
PF_DB_NAME=${PF_DB_NAME:-projectflow_v2}          # base de l'application (avec données de démonstration)
PF_DB_TEST_NAME=projectflow_v2_test               # base des tests d'intégration sur PostgreSQL
PF_DB_E2E_NAME=projectflow_v2_e2e                 # base recréée à chaque exécution des scénarios
PF_LOG_DIR=$PF_ROOT/logs
PF_RUN_DIR=$PF_ROOT/run
export PF_DB_HOST PF_DB_PORT PF_DB_USER PF_DB_PASSWORD

pf_info() { printf '\033[1;34m[V%s]\033[0m %s\n' "$PF_VERSION" "$*"; }
pf_fail() { printf '\033[1;31m[V%s] ERREUR :\033[0m %s\n' "$PF_VERSION" "$*" >&2; exit 1; }

pf_jdbc_url() { echo "jdbc:postgresql://$PF_DB_HOST:$PF_DB_PORT/$1"; }

pf_backend_jar() { ls "$PF_ROOT"/backend/target/projectflow-backend-*.jar 2>/dev/null | grep -v '\.original$' | head -1; }

pf_wait_http() { # url, secondes
  local i
  for i in $(seq 1 "$2"); do curl -sf -o /dev/null "$1" && return 0; sleep 1; done
  return 1
}

pf_port_free() { ! (exec 3<>"/dev/tcp/127.0.0.1/$1") 2>/dev/null; }

pf_start_process() { # nom, fichier_log, commande...
  local name=$1 log=$2; shift 2
  mkdir -p "$PF_RUN_DIR" "$PF_LOG_DIR"
  setsid "$@" > "$log" 2>&1 < /dev/null &
  # PID + identifiant de démarrage d'Ubuntu : après un redémarrage, l'ancien PID est ignoré
  echo "$! $(pf_boot_id)" > "$PF_RUN_DIR/$name.pid"
}

pf_boot_id() { cat /proc/sys/kernel/random/boot_id 2>/dev/null || echo inconnu; }

pf_running_pid() { # nom -> affiche le PID s'il est vivant et lancé depuis ce démarrage, sinon supprime le fichier
  local file="$PF_RUN_DIR/$1.pid" pid boot
  [ -f "$file" ] || return 1
  read -r pid boot < "$file"
  if [ -n "$pid" ] && [ "$boot" = "$(pf_boot_id)" ] && kill -0 "$pid" 2>/dev/null; then
    echo "$pid"; return 0
  fi
  rm -f "$file"; return 1
}

pf_stop_process() { # nom
  local file="$PF_RUN_DIR/$1.pid" pid
  pid=$(pf_running_pid "$1") || return 0
  if kill -0 "$pid" 2>/dev/null; then
    kill -- "-$pid" 2>/dev/null || kill "$pid" 2>/dev/null
    for _ in $(seq 1 20); do kill -0 "$pid" 2>/dev/null || break; sleep 0.5; done
    kill -0 "$pid" 2>/dev/null && kill -9 -- "-$pid" 2>/dev/null
  fi
  rm -f "$file"
}

pf_check_prereqs() {
  local missing=() cmd
  for cmd in java mvn node npm psql curl python3; do command -v "$cmd" >/dev/null || missing+=("$cmd"); done
  [ ${#missing[@]} -eq 0 ] || pf_fail "commandes manquantes : ${missing[*]} (voir README.md, section Prérequis)"
  local jv nv
  jv=$(java -version 2>&1 | awk -F'"' '/version/ {print $2}' | cut -d. -f1)
  [ "${jv:-0}" -ge 17 ] || pf_fail "Java 17 ou plus est requis (trouvé : $jv)"
  nv=$(node -v | tr -d v); 
  python3 -c "import sys; v=tuple(map(int,'$nv'.split('.'))); sys.exit(0 if (v[0]==20 and v>=(20,19)) or (v[0]==22 and v>=(22,12)) or v[0]>=24 else 1)" \
    || pf_fail "Node.js 20.19+, 22.12+ ou 24+ est requis par Angular 20 (trouvé : $nv)"
}
