#!/usr/bin/env bash
# Démarre ProjectFlow V2 (API :8082, Angular :4202). Options : --rebuild
exec bash "$(cd "$(dirname "$0")" && pwd)/start-v2.sh" "$@"
