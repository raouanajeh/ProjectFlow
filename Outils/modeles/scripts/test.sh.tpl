#!/usr/bin/env bash
# Exécute toute la validation de ProjectFlow V@V@ et écrit un rapport dans test-results/<date>/.
#   1. Backend : tests unitaires, web, sécurité, validation, repository et intégration (H2) + couverture JaCoCo
#   2. Backend : les mêmes tests sur PostgreSQL (base projectflow_v@V@_test)
#   3. Frontend : tests Jest avec couverture, ESLint, build de production
#   4. Base : migrations Flyway sur une base neuve, puis vérification des tables, relations et contraintes
#   5. Scénarios métier de bout en bout contre l'API démarrée (mêmes scénarios pour V1 et V2)
# Usage : ./test-v@V@.sh [--skip-postgres] [--skip-frontend] [--skip-e2e]
set -uo pipefail
cd "$(dirname "$0")"
source scripts/env.sh
SKIP_PG=0; SKIP_FRONT=0; SKIP_E2E=0
for arg in "$@"; do
  case $arg in
    --skip-postgres) SKIP_PG=1 ;; --skip-frontend) SKIP_FRONT=1 ;; --skip-e2e) SKIP_E2E=1 ;;
    *) pf_fail "option inconnue : $arg" ;;
  esac
done
pf_check_prereqs
OUT="$PF_ROOT/test-results/$(date +%Y%m%d-%H%M%S)"
mkdir -p "$OUT"
STEPS=()
step() { STEPS+=("$1|$2|$3"); pf_info "$1 : $2 ($3)"; }

surefire_counts() { # dossier -> "tests échecs erreurs ignorés"
  python3 - "$1" <<'PY'
import sys, glob, xml.etree.ElementTree as ET
t = f = e = s = 0
for path in glob.glob(sys.argv[1] + "/TEST-*.xml"):
    r = ET.parse(path).getroot()
    t += int(r.get("tests", 0)); f += int(r.get("failures", 0)); e += int(r.get("errors", 0)); s += int(r.get("skipped", 0))
print(t, f, e, s)
PY
}

pf_info "Étape 1/5 : tests backend sur H2"
(cd backend && mvn -B clean test > "$OUT/backend-h2.log" 2>&1); rc=$?
read -r T F E S <<< "$(surefire_counts backend/target/surefire-reports)"
mkdir -p "$OUT/backend-h2" && cp backend/target/surefire-reports/*.xml "$OUT/backend-h2/" 2>/dev/null
cp -r backend/target/site/jacoco "$OUT/jacoco" 2>/dev/null
COV=$(python3 - backend/target/site/jacoco/jacoco.csv <<'PY'
import csv, sys
try:
    rows = list(csv.DictReader(open(sys.argv[1])))
    ml = sum(int(r["LINE_MISSED"]) for r in rows); cl = sum(int(r["LINE_COVERED"]) for r in rows)
    mb = sum(int(r["BRANCH_MISSED"]) for r in rows); cb = sum(int(r["BRANCH_COVERED"]) for r in rows)
    print(f"lignes {100*cl/(ml+cl):.1f} %, branches {100*cb/(mb+cb):.1f} %")
except Exception:
    print("non disponible")
PY
)
[ $rc -eq 0 ] && st=OK || st=ECHEC
step "Backend (H2)" "$st" "$T tests, $F échecs, $E erreurs, $S ignorés ; couverture $COV"

if [ $SKIP_PG -eq 0 ]; then
  pf_info "Étape 2/5 : tests backend sur PostgreSQL"
  if bash scripts/setup-db.sh > "$OUT/setup-db.log" 2>&1; then
    (cd backend && TEST_DB_URL=$(pf_jdbc_url "$PF_DB_TEST_NAME") TEST_DB_USERNAME=$PF_DB_USER \
      TEST_DB_PASSWORD=$PF_DB_PASSWORD mvn -B test -Djacoco.skip=true > "$OUT/backend-postgresql.log" 2>&1); rc=$?
    read -r T F E S <<< "$(surefire_counts backend/target/surefire-reports)"
    mkdir -p "$OUT/backend-postgresql" && cp backend/target/surefire-reports/*.xml "$OUT/backend-postgresql/" 2>/dev/null
    [ $rc -eq 0 ] && st=OK || st=ECHEC
    step "Backend (PostgreSQL)" "$st" "$T tests, $F échecs, $E erreurs, $S ignorés"
  else
    step "Backend (PostgreSQL)" "ECHEC" "PostgreSQL inaccessible, voir setup-db.log"
  fi
fi

if [ $SKIP_FRONT -eq 0 ]; then
  pf_info "Étape 3/5 : frontend"
  [ -d frontend/node_modules ] || (cd frontend && npm ci --no-audit --no-fund > "$OUT/npm-ci.log" 2>&1)
  (cd frontend && npx jest --coverage --ci > "$OUT/frontend-jest.log" 2>&1); rc=$?
  RES=$(grep -E "^Tests:" "$OUT/frontend-jest.log" | tail -1 | sed 's/Tests: *//')
  FCOV=$(python3 -c "import json;d=json.load(open('frontend/coverage/coverage-summary.json'))['total'];print(f\"lignes {d['lines']['pct']} %\")" 2>/dev/null || echo "non disponible")
  cp frontend/coverage/coverage-summary.json "$OUT/frontend-coverage-summary.json" 2>/dev/null
  [ $rc -eq 0 ] && st=OK || st=ECHEC
  step "Frontend (Jest)" "$st" "${RES:-aucun résultat} ; couverture $FCOV"
  (cd frontend && npx ng lint > "$OUT/frontend-lint.log" 2>&1); rc=$?
  WARN=$(grep -cE "^\s+[0-9]+:[0-9]+\s+warning" "$OUT/frontend-lint.log")
  [ $rc -eq 0 ] && st=OK || st=ECHEC
  step "Frontend (ESLint)" "$st" "$WARN avertissement(s)"
  (cd frontend && npx ng build > "$OUT/frontend-build.log" 2>&1); rc=$?
  [ $rc -eq 0 ] && st=OK || st=ECHEC
  step "Frontend (build production)" "$st" "voir frontend-build.log"
fi

if [ $SKIP_E2E -eq 0 ]; then
  pf_info "Étape 4/5 et 5/5 : base neuve, vérification et scénarios de bout en bout"
  if bash scripts/setup-db.sh --reset "$PF_DB_E2E_NAME" > "$OUT/setup-e2e.log" 2>&1 \
     && (cd backend && mvn -B -q -DskipTests package > "$OUT/package.log" 2>&1) \
     && pf_port_free "$PF_E2E_PORT"; then
    SPRING_PROFILES_ACTIVE=dev SERVER_PORT=$PF_E2E_PORT DB_URL=$(pf_jdbc_url "$PF_DB_E2E_NAME") \
      DB_USERNAME=$PF_DB_USER DB_PASSWORD=$PF_DB_PASSWORD \
      pf_start_process e2e-backend "$OUT/e2e-backend.log" java -jar "$(pf_backend_jar)"
    if pf_wait_http "http://localhost:$PF_E2E_PORT/actuator/health" 120; then
      bash tests/database/verify-database.sh "$PF_DB_E2E_NAME" "$OUT/database.json" > "$OUT/database.log" 2>&1; rc=$?
      [ $rc -eq 0 ] && st=OK || st=ECHEC
      step "Base de données (Flyway, contraintes)" "$st" "$(tail -1 "$OUT/database.log")"
      python3 tests/scenarios/api_scenarios.py "http://localhost:$PF_E2E_PORT/api" "$OUT/scenarios.json" \
        > "$OUT/scenarios.log" 2>&1; rc=$?
      [ $rc -eq 0 ] && st=OK || st=ECHEC
      step "Scénarios métier (API)" "$st" "$(tail -1 "$OUT/scenarios.log")"
    else
      step "Scénarios métier (API)" "ECHEC" "l'API de test n'a pas démarré, voir e2e-backend.log"
    fi
    pf_stop_process e2e-backend
  else
    step "Scénarios métier (API)" "ECHEC" "préparation impossible (base, compilation ou port $PF_E2E_PORT occupé)"
  fi
fi

{
  echo "# Résultats des tests — ProjectFlow V$PF_VERSION"
  echo
  echo "Exécution du $(date '+%d/%m/%Y à %H:%M') sur $(uname -n), Java $(java -version 2>&1 | awk -F'"' '/version/ {print $2}'), Node $(node -v)."
  echo
  echo "| Étape | Résultat | Détail |"
  echo "|---|---|---|"
  for s in "${STEPS[@]}"; do IFS='|' read -r a b c <<< "$s"; echo "| $a | $b | $c |"; done
  echo
  echo "Journaux et rapports détaillés : dossier \`$(basename "$OUT")\`."
} > "$OUT/RESULTATS.md"
cat "$OUT/RESULTATS.md"
printf '%s\n' "${STEPS[@]}" | grep -q '|ECHEC|' && exit 1 || exit 0
