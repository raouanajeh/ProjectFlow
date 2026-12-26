#!/usr/bin/env bash
# Raccourci : lance V2/start-v2.sh avec les mêmes options.
exec bash "$(cd "$(dirname "$0")" && pwd)/V2/start-v2.sh" "$@"
