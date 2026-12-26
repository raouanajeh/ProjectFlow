#!/usr/bin/env bash
# Analyse statique de ProjectFlow V2 (mêmes outils et mêmes règles que pour l'autre version).
# Usage : ./quality-v2.sh [dossier_de_sortie]      (par défaut : reports/quality)
# Outils : PMD, CPD, Checkstyle, JaCoCo (via Maven), lizard et multimetric (pip), ESLint, jscpd, Jest (npm).
set -euo pipefail
cd "$(dirname "$0")"
source scripts/env.sh
OUT=${1:-reports/quality}
for tool in mvn npx python3; do
  command -v "$tool" >/dev/null || pf_fail "$tool est introuvable (voir README.md, section Prérequis)"
done
# lizard et multimetric (Python) : Ubuntu 23.04+ refuse « pip install --user » (PEP 668),
# ils sont donc installés au besoin dans un environnement virtuel local .venv-quality/.
if ! command -v lizard >/dev/null || ! command -v multimetric >/dev/null; then
  if [ ! -x .venv-quality/bin/multimetric ] || [ ! -x .venv-quality/bin/lizard ]; then
    pf_info "Installation de lizard et multimetric dans .venv-quality/ (une seule fois)"
    python3 -m venv .venv-quality || pf_fail "python3 -m venv a échoué (sudo apt install python3-venv)"
    .venv-quality/bin/pip install -q lizard multimetric || pf_fail "installation de lizard/multimetric impossible"
  fi
  export PATH="$PF_ROOT/.venv-quality/bin:$PATH"
fi
[ -d frontend/node_modules ] || (cd frontend && npm ci --no-audit --no-fund)
pf_info "Analyse en cours, résultats dans $OUT"
bash scripts/quality-analysis.sh "$PF_ROOT" "$OUT"
pf_info "Synthèse : $OUT/summary.json"
