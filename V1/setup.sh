#!/usr/bin/env bash
# Installation complète de ProjectFlow V1 (à lancer une fois, puis après chaque mise à jour du code) :
#   1. vérifie Java 17+, Maven, Node.js 20.19+/22.12+, npm, psql, curl, python3 et que PostgreSQL répond ;
#   2. crée le rôle PostgreSQL et les 3 bases de la V1 s'ils n'existent pas (scripts/setup-db.sh) ;
#      seule cette étape peut demander le mot de passe sudo, et seulement à la première installation ;
#      elle ne supprime rien (CREATE ROLE / CREATE DATABASE uniquement) ;
#   3. installe les dépendances npm (npm ci) et compile le backend (mvn package).
set -euo pipefail
cd "$(dirname "$0")"
source scripts/env.sh
pf_check_prereqs
pf_info "1/3 PostgreSQL : rôle $PF_DB_USER et bases $PF_DB_NAME, $PF_DB_TEST_NAME, $PF_DB_E2E_NAME"
bash scripts/setup-db.sh
pf_info "2/3 Dépendances du frontend (npm ci)"
(cd frontend && npm ci --no-audit --no-fund) || pf_fail "npm ci a échoué (voir ci-dessus)"
pf_info "3/3 Compilation du backend (mvn package)"
(cd backend && mvn -B -q -DskipTests package) || pf_fail "compilation du backend impossible"
pf_info "Installation terminée. Démarrage : ./start.sh   Tests : ./test.sh"
