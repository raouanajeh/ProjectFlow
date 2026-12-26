#!/usr/bin/env bash
# Vérifie une base ProjectFlow migrée par Flyway : migrations, tables, relations, contraintes.
# Les tests négatifs sont exécutés dans des transactions annulées (ROLLBACK) : la base n'est pas modifiée.
# Usage : tests/database/verify-database.sh <nom_de_la_base> [fichier_rapport.json]
# Variables : PF_DB_HOST (localhost), PF_DB_PORT (5432), PF_DB_USER (projectflow), PF_DB_PASSWORD (projectflow)
set -uo pipefail
DB=${1:?nom de la base attendu}
REPORT=${2:-}
export PGHOST=${PF_DB_HOST:-localhost} PGPORT=${PF_DB_PORT:-5432} PGUSER=${PF_DB_USER:-projectflow}
export PGPASSWORD=${PF_DB_PASSWORD:-projectflow} PGDATABASE=$DB
PASSED=0; TOTAL=0; JSON=""

record() { # id, titre, ok(0/1)
  TOTAL=$((TOTAL + 1))
  if [ "$3" = 0 ]; then PASSED=$((PASSED + 1)); echo "[OK ] $1 $2"; ok=true; else echo "[ECHEC] $1 $2"; ok=false; fi
  JSON="$JSON{\"id\":\"$1\",\"scenario\":\"$2\",\"ok\":$ok},"
}
q() { psql -X -q -t -A -v ON_ERROR_STOP=1 -c "$1" 2>/dev/null; }
equals() { [ "$(q "$2")" = "$3" ]; record "$1" "$4" $?; }
must_fail() { psql -X -q -v ON_ERROR_STOP=1 -c "BEGIN; $2; ROLLBACK;" >/dev/null 2>&1; [ $? -ne 0 ]; record "$1" "$3" $?; }

q "SELECT 1" >/dev/null; record D01 "Connexion PostgreSQL à la base $DB" $?
equals D02 "SELECT count(*) FROM flyway_schema_history WHERE NOT success" "0" "Aucune migration Flyway en échec"
equals D03 "SELECT count(*) FROM flyway_schema_history WHERE version = '1' AND success" "1" "Migration V1 (schéma) appliquée"
equals D04 "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_name IN
  ('users','projects','project_members','tasks','notifications','activities')" "6" "Les 6 tables métier existent"
equals D05 "SELECT count(*) FROM information_schema.table_constraints WHERE table_schema = 'public'
  AND constraint_type = 'FOREIGN KEY'" "10" "Les 10 clés étrangères (relations entre entités) existent"
equals D06 "SELECT string_agg(conname, ',' ORDER BY conname) FROM pg_constraint WHERE contype = 'c'
  AND conname LIKE 'ck_%'" "ck_projects_dates,ck_projects_status,ck_tasks_priority,ck_tasks_status,ck_users_role" \
  "Les 5 contraintes CHECK (rôles, statuts, priorités, dates) existent"
equals D07 "SELECT string_agg(conname, ',' ORDER BY conname) FROM pg_constraint WHERE contype = 'u' AND conname LIKE 'uk_%'" \
  "uk_members_project_user,uk_users_email" "Les contraintes d'unicité (email, membre par projet) existent"
equals D08 "SELECT confdeltype FROM pg_constraint WHERE conname = 'fk_tasks_project'" "c" \
  "Supprimer un projet supprime ses tâches (ON DELETE CASCADE)"
equals D09 "SELECT confdeltype FROM pg_constraint WHERE conname = 'fk_tasks_assignee'" "n" \
  "Supprimer un utilisateur désaffecte ses tâches (ON DELETE SET NULL)"
equals D10 "SELECT (SELECT count(*) > 0 FROM users WHERE role = 'ADMIN') AND (SELECT count(*) > 0 FROM projects)" "t" "Données de démonstration présentes (administrateur et projets du profil dev)"
equals D11 "SELECT count(*) FROM users WHERE password_hash NOT LIKE '\$2%'" "0" "Tous les mots de passe sont des hachages BCrypt"
must_fail D12 "INSERT INTO projects (name, start_date, deadline, status, owner_id, created_at, updated_at)
  VALUES ('x', DATE '2026-05-10', DATE '2026-05-01', 'ACTIVE', (SELECT min(id) FROM users), now(), now())" \
  "Une date limite antérieure au début est refusée par la base"
must_fail D13 "INSERT INTO tasks (title, status, priority, project_id, created_by_id, created_at, updated_at)
  VALUES ('t', 'INCONNU', 'LOW', (SELECT min(id) FROM projects), (SELECT min(id) FROM users), now(), now())" \
  "Un statut de tâche inconnu est refusé par la base"
must_fail D14 "INSERT INTO users (first_name, last_name, email, password_hash, role, created_at, updated_at)
  VALUES ('a', 'b', (SELECT min(email) FROM users), 'x', 'TEAM_MEMBER', now(), now())" "Un email en double est refusé par la base"
must_fail D15 "INSERT INTO users (first_name, last_name, email, password_hash, role, created_at, updated_at)
  VALUES ('a', 'b', 'role.invalide@test.tn', 'x', 'SUPERUSER', now(), now())" "Un rôle inconnu est refusé par la base"
must_fail D16 "INSERT INTO tasks (title, status, priority, project_id, created_by_id, created_at, updated_at)
  VALUES ('t', 'TODO', 'LOW', 999999999, (SELECT min(id) FROM users), now(), now())" "Une tâche sur un projet inexistant est refusée"

echo
echo "Vérifications base de données réussies : $PASSED/$TOTAL"
if [ -n "$REPORT" ]; then
  printf '{"database":"%s","passed":%d,"total":%d,"results":[%s]}\n' "$DB" "$PASSED" "$TOTAL" "${JSON%,}" > "$REPORT"
fi
[ "$PASSED" -eq "$TOTAL" ]
