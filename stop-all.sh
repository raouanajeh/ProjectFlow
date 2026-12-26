#!/usr/bin/env bash
# Arrête ProjectFlow V1 et V2 démarrés par ./start-all.sh, ./start-v1.sh ou ./start-v2.sh.
ROOT=$(cd "$(dirname "$0")" && pwd)
for v in 1 2; do
  dir="$ROOT/V$v"; [ -d "$dir" ] || dir=$(ls -d "$ROOT"/*ProjectFlow_V$v 2>/dev/null | head -1)
  [ -n "$dir" ] && bash "$dir/stop-v$v.sh"
done
