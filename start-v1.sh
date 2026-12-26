#!/usr/bin/env bash
# Raccourci : lance V1/start-v1.sh avec les mêmes options.
exec bash "$(cd "$(dirname "$0")" && pwd)/V1/start-v1.sh" "$@"
