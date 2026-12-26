#!/usr/bin/env bash
# Arrête l'API et le frontend de ProjectFlow V2 démarrés par ./start-v2.sh.
set -uo pipefail
cd "$(dirname "$0")"
source scripts/env.sh
pf_stop_process frontend
pf_stop_process backend
pf_stop_process e2e-backend
for port in "$PF_FRONTEND_PORT" "$PF_BACKEND_PORT"; do
  pf_port_free "$port" || pf_info "attention : le port $port reste occupé par un processus non lancé par ce script (ss -ltnp | grep :$port)"
done
pf_info "V2 arrêtée"
