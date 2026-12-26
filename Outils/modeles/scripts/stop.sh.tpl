#!/usr/bin/env bash
# Arrête l'API et le frontend de ProjectFlow V@V@ démarrés par ./start-v@V@.sh.
set -uo pipefail
cd "$(dirname "$0")"
source scripts/env.sh
pf_stop_process frontend
pf_stop_process backend
pf_stop_process e2e-backend
pf_info "V@V@ arrêtée"
