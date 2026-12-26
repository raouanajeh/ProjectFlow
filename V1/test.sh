#!/usr/bin/env bash
# Tous les tests de ProjectFlow V1. Options : --skip-postgres --skip-frontend --skip-e2e
exec bash "$(cd "$(dirname "$0")" && pwd)/test-v1.sh" "$@"
