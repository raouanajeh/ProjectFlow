#!/usr/bin/env bash
# Démarre ProjectFlow V1 (4201/8081) puis V2 (4202/8082) en même temps. Arrêt : ./stop-all.sh
# Options transmises aux deux scripts (ex. ./start-all.sh --rebuild).
set -uo pipefail
ROOT=$(cd "$(dirname "$0")" && pwd)
rc=0
for v in 1 2; do
  dir="$ROOT/V$v"; [ -d "$dir" ] || dir=$(ls -d "$ROOT"/*ProjectFlow_V$v 2>/dev/null | head -1)
  [ -n "$dir" ] || { echo "Dossier de la V$v introuvable" >&2; rc=1; continue; }
  echo "=============== ProjectFlow V$v ==============="
  bash "$dir/start-v$v.sh" "$@" || { echo "La V$v n'a pas démarré (voir ci-dessus)." >&2; rc=1; }
done
echo
echo "Récapitulatif :"
for p in 4201 8081 4202 8082; do
  if (exec 3<>"/dev/tcp/127.0.0.1/$p") 2>/dev/null; then echo "  port $p : actif"; else echo "  port $p : inactif"; fi
done
echo "  V1 : http://localhost:4201   API http://localhost:8081/swagger-ui.html"
echo "  V2 : http://localhost:4202   API http://localhost:8082/swagger-ui.html"
exit $rc
