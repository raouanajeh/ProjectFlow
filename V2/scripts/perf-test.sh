#!/bin/bash
# Mesure EX-NF01 : temps de réponse de GET /api/tasks (recherche et filtres).
# Usage : scripts/perf-test.sh <url_api> <nombre_de_requetes> <fichier_resultat>
set -euo pipefail
API=${1:-http://localhost:8081/api}
N=${2:-200}
OUT=${3:-/tmp/perf.txt}
TOKEN=$(curl -s -X POST "$API/auth/login" -H 'Content-Type: application/json' \
  -d '{"email":"sana.trabelsi@projectflow.tn","password":"Manager@2026"}' | python3 -c "import json,sys;print(json.load(sys.stdin)['token'])")
QUERIES=("" "search=perf%201" "status=IN_PROGRESS" "priority=URGENT" "overdue=true" "status=TODO&priority=HIGH" "search=description&priority=LOW")
: > "$OUT"
for i in $(seq 1 "$N"); do
  q=${QUERIES[$((i % ${#QUERIES[@]}))]}
  curl -s -o /dev/null -w "%{time_total}\n" "$API/tasks?$q" -H "Authorization: Bearer $TOKEN" >> "$OUT"
done
python3 - "$OUT" <<'PY'
import statistics, sys
values = sorted(float(v) for v in open(sys.argv[1]) if v.strip())
p95 = values[int(round(0.95 * len(values))) - 1]
print(f"requêtes={len(values)} moyenne={statistics.mean(values)*1000:.1f} ms "
      f"médiane={statistics.median(values)*1000:.1f} ms p95={p95*1000:.1f} ms max={values[-1]*1000:.1f} ms "
      f"sous 2 s={sum(v < 2 for v in values) / len(values) * 100:.1f} %")
PY
