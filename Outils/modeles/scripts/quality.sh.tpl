#!/usr/bin/env bash
# Analyse statique de ProjectFlow V@V@ (mêmes outils et mêmes règles que pour l'autre version).
# Usage : ./quality-v@V@.sh [dossier_de_sortie]      (par défaut : reports/quality)
# Outils : PMD, CPD, Checkstyle, JaCoCo (via Maven), lizard et multimetric (pip), ESLint, jscpd, Jest (npm).
set -euo pipefail
cd "$(dirname "$0")"
source scripts/env.sh
OUT=${1:-reports/quality}
for tool in mvn npx python3 lizard multimetric; do
  command -v "$tool" >/dev/null || pf_fail "$tool est introuvable. Installation : pip install --user lizard multimetric"
done
[ -d frontend/node_modules ] || (cd frontend && npm ci --no-audit --no-fund)
pf_info "Analyse en cours, résultats dans $OUT"
bash scripts/quality-analysis.sh "$PF_ROOT" "$OUT"
pf_info "Synthèse : $OUT/summary.json"
