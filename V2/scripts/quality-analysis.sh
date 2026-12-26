#!/bin/bash
# Analyse qualité ProjectFlow : exécute EXACTEMENT les mêmes outils et paramètres sur une version donnée.
# Usage : scripts/quality-analysis.sh <racine_de_la_version> <dossier_de_sortie>
#   ex. : git worktree add /tmp/pf-v1 v1.0 && scripts/quality-analysis.sh /tmp/pf-v1 reports/projectflow_v1
set -uo pipefail
ROOT=$(cd "$1" && pwd)
OUT=$(mkdir -p "$2" && cd "$2" && pwd)
SCRIPTS=$(cd "$(dirname "$0")" && pwd)
RULES="$SCRIPTS/../backend/quality"   # mêmes règles pour v1 et v2
mkdir -p "$OUT/backend" "$OUT/frontend"

echo "== Backend : tests + JaCoCo"
cd "$ROOT/backend"
mkdir -p quality && cp "$RULES/pmd-ruleset.xml" "$RULES/checkstyle.xml" quality/
mvn -B clean test > "$OUT/backend/maven-test.log" 2>&1
grep -E "Tests run:|BUILD" "$OUT/backend/maven-test.log" | grep -v "in tn\." | tail -3
cp -r target/site/jacoco "$OUT/backend/jacoco"
mkdir -p "$OUT/backend/surefire" && cp target/surefire-reports/*.xml "$OUT/backend/surefire/" 2>/dev/null

echo "== Backend : PMD, CPD, Checkstyle"
mvn -B pmd:pmd pmd:cpd checkstyle:checkstyle -Dformat=xml > "$OUT/backend/maven-analysis.log" 2>&1
cp target/pmd.xml target/cpd.xml target/checkstyle-result.xml "$OUT/backend/"
mvn -B pmd:pmd pmd:cpd -Dformat=html > /dev/null 2>&1
cp target/reports/pmd.html target/reports/cpd.html "$OUT/backend/" 2>/dev/null

echo "== Backend : lizard et multimetric"
lizard -ENS -l java --csv src/main/java > "$OUT/backend/lizard.csv"
lizard -ENS -l java -C 10 -L 40 -a 5 src/main/java > "$OUT/backend/lizard.txt"
multimetric --maintindex microsoft $(find src/main/java -name "*.java" | sort) > "$OUT/backend/multimetric.json" 2>/dev/null
find src/main/java -name "*.java" | sort | xargs wc -l > "$OUT/backend/loc.txt"

echo "== Frontend : ESLint, lizard, jscpd"
cd "$ROOT/frontend"
[ -d node_modules ] || npm ci --no-audit --no-fund > "$OUT/frontend/npm.log" 2>&1
npx eslint "src/**/*.ts" "src/**/*.html" -f json -o "$OUT/frontend/eslint.json" > /dev/null 2>&1
npx eslint "src/**/*.ts" "src/**/*.html" > "$OUT/frontend/eslint.txt" 2>&1
lizard -ENS -l typescript --csv -x "*.spec.ts" src/app > "$OUT/frontend/lizard.csv"
npx -y jscpd@4 src/app --pattern "**/*.ts" --ignore "**/*.spec.ts" --min-tokens 50 --reporters json,console \
  --output "$OUT/frontend/jscpd" --silent > /dev/null 2>&1
find src/app -name "*.ts" ! -name "*.spec.ts" | sort | xargs wc -l > "$OUT/frontend/loc.txt"
npx jest --coverage --silent > "$OUT/frontend/jest.log" 2>&1
cp coverage/coverage-summary.json "$OUT/frontend/coverage-summary.json" 2>/dev/null

echo "== Synthèse"
python3 -I "$SCRIPTS/quality_summary.py" "$OUT"
