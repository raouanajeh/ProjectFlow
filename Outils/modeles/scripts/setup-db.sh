#!/usr/bin/env bash
# Crée le rôle PostgreSQL et les bases de cette version si elles n'existent pas.
# Usage : scripts/setup-db.sh [--reset <base>]
# Par défaut, les commandes d'administration passent par « sudo -u postgres psql » (installation Ubuntu standard).
# Pour une autre configuration, définir PG_ADMIN_URL (ex. postgresql://postgres:motdepasse@localhost:5432/postgres).
set -euo pipefail
source "$(dirname "$0")/env.sh"

admin_psql() {
  if [ -n "${PG_ADMIN_URL:-}" ]; then
    psql "$PG_ADMIN_URL" -X -q -v ON_ERROR_STOP=1 "$@"
  else
    sudo -u postgres env ${PGHOST:+PGHOST=$PGHOST} PGPORT="$PF_DB_PORT" psql -X -q -v ON_ERROR_STOP=1 "$@"
  fi
}

admin_psql -d postgres <<SQL
DO \$\$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '$PF_DB_USER') THEN
    CREATE ROLE $PF_DB_USER LOGIN PASSWORD '$PF_DB_PASSWORD';
  END IF;
END \$\$;
SQL

if [ "${1:-}" = "--reset" ]; then
  pf_info "Réinitialisation de la base ${2:?nom de base attendu}"
  admin_psql -d postgres -c "DROP DATABASE IF EXISTS $2 WITH (FORCE)"
fi

for db in "$PF_DB_NAME" "$PF_DB_TEST_NAME" "$PF_DB_E2E_NAME"; do
  if [ "$(admin_psql -d postgres -t -A -c "SELECT 1 FROM pg_database WHERE datname = '$db'")" != "1" ]; then
    admin_psql -d postgres -c "CREATE DATABASE $db OWNER $PF_DB_USER ENCODING 'UTF8'"
    pf_info "Base $db créée"
  fi
done
pf_info "PostgreSQL prêt : $PF_DB_NAME, $PF_DB_TEST_NAME, $PF_DB_E2E_NAME (utilisateur $PF_DB_USER)"
