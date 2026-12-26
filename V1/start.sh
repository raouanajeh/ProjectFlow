#!/usr/bin/env bash
# Démarre ProjectFlow V1 (API :8081, Angular :4201). Options : --rebuild
exec bash "$(cd "$(dirname "$0")" && pwd)/start-v1.sh" "$@"
