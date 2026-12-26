#!/usr/bin/env bash
# Arrête ProjectFlow V1.
exec bash "$(cd "$(dirname "$0")" && pwd)/stop-v1.sh" "$@"
