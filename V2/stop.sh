#!/usr/bin/env bash
# Arrête ProjectFlow V2.
exec bash "$(cd "$(dirname "$0")" && pwd)/stop-v2.sh" "$@"
