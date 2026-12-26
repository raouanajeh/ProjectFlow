#!/usr/bin/env bash
# Prépare PostgreSQL pour cette version : rôle applicatif et trois bases (application, tests, scénarios).
# Usage : scripts/setup-db.sh [--reset <base>]
#
# 1. Si le rôle applicatif se connecte déjà aux trois bases, rien n'est fait : aucun droit administrateur requis.
# 2. --reset <base> vide une base existante avec le rôle applicatif, qui en est propriétaire
#    (DROP OWNED : tables, séquences et historique Flyway), sans sudo.
# 3. Sinon (première installation), les commandes d'administration passent par « sudo -u postgres psql »
#    (installation Ubuntu standard) ou par PG_ADMIN_URL
#    (ex. PG_ADMIN_URL=postgresql://postgres:motdepasse@localhost:5432/postgres).
set -euo pipefail
source "$(dirname "$0")/env.sh"

DATABASES=("$PF_DB_NAME" "$PF_DB_TEST_NAME" "$PF_DB_E2E_NAME")

app_psql() { # base, arguments psql...
  local db=$1; shift
  PGPASSWORD=$PF_DB_PASSWORD psql -X -q -v ON_ERROR_STOP=1 -h "$PF_DB_HOST" -p "$PF_DB_PORT" -U "$PF_DB_USER" -d "$db" "$@"
}
app_can_connect() { app_psql "$1" -t -A -c "SELECT 1" >/dev/null 2>&1; }

admin_psql() {
  if [ -n "${PG_ADMIN_URL:-}" ]; then
    psql "$PG_ADMIN_URL" -X -q -v ON_ERROR_STOP=1 "$@"
  else
    sudo -u postgres env ${PGHOST:+PGHOST=$PGHOST} PGPORT="$PF_DB_PORT" psql -X -q -v ON_ERROR_STOP=1 "$@"
  fi
}

if command -v pg_isready >/dev/null && ! pg_isready -q -h "$PF_DB_HOST" -p "$PF_DB_PORT"; then
  pf_fail "PostgreSQL ne répond pas sur $PF_DB_HOST:$PF_DB_PORT (sudo systemctl start postgresql)"
fi

RESET_DB=""
if [ "${1:-}" = "--reset" ]; then
  RESET_DB=${2:?nom de base attendu après --reset}
  case " ${DATABASES[*]} " in
    *" $RESET_DB "*) ;;
    *) pf_fail "--reset n'accepte que les bases de la V$PF_VERSION : ${DATABASES[*]}" ;;
  esac
fi

missing=()
for db in "${DATABASES[@]}"; do app_can_connect "$db" || missing+=("$db"); done

if [ ${#missing[@]} -gt 0 ]; then
  pf_info "Création du rôle $PF_DB_USER et des bases manquantes : ${missing[*]} (droits administrateur PostgreSQL)"
  if [ -z "${PG_ADMIN_URL:-}" ] && ! sudo -n true 2>/dev/null && [ ! -t 0 ]; then
    pf_fail "bases manquantes (${missing[*]}) et sudo demande un mot de passe. Lancez une fois dans un terminal :
    bash $(cd "$(dirname "$0")" && pwd)/setup-db.sh
ou définissez PG_ADMIN_URL=postgresql://postgres:<mot de passe>@localhost:5432/postgres"
  fi
  admin_psql -d postgres <<SQL
DO \$\$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '$PF_DB_USER') THEN
    CREATE ROLE $PF_DB_USER LOGIN PASSWORD '$PF_DB_PASSWORD';
  END IF;
END \$\$;
SQL
  for db in "${missing[@]}"; do
    if [ "$(admin_psql -d postgres -t -A -c "SELECT 1 FROM pg_database WHERE datname = '$db'")" != "1" ]; then
      admin_psql -d postgres -c "CREATE DATABASE $db OWNER $PF_DB_USER ENCODING 'UTF8'"
      pf_info "Base $db créée"
    else
      admin_psql -d postgres -c "ALTER DATABASE $db OWNER TO $PF_DB_USER"
      pf_info "Base $db : propriétaire corrigé ($PF_DB_USER)"
    fi
  done
  for db in "${DATABASES[@]}"; do
    app_can_connect "$db" \
      || pf_fail "le rôle $PF_DB_USER ne peut pas se connecter à $db (vérifier pg_hba.conf et le mot de passe)"
  done
fi

if [ -n "$RESET_DB" ]; then
  pf_info "Réinitialisation de la base $RESET_DB"
  app_psql "$RESET_DB" -c "DROP OWNED BY $PF_DB_USER CASCADE" || pf_fail "réinitialisation de $RESET_DB impossible"
fi
pf_info "PostgreSQL prêt : ${DATABASES[*]} (utilisateur $PF_DB_USER)"
