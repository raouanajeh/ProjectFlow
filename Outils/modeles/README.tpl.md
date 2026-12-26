# ProjectFlow V@V@ — @TITLE@

@INTRO@

Application web de gestion de projets et de tâches : Spring Boot 3 (Java 17), Angular 20, PostgreSQL 16,
Spring Security + JWT, Flyway, Swagger / OpenAPI, tests JUnit 5 / Mockito / MockMvc et Jest.

| Élément | Valeur pour la V@V@ |
|---|---|
| Application Angular | http://localhost:@FRONT@ |
| API REST | http://localhost:@BACK@/api |
| Swagger UI | http://localhost:@BACK@/swagger-ui.html |
| Base PostgreSQL | `projectflow_v@V@` (tests : `projectflow_v@V@_test`, scénarios : `projectflow_v@V@_e2e`) |
| API temporaire des scénarios | port @E2E@ |

Ces ports et ces bases sont propres à la V@V@ : la V1 et la V2 peuvent tourner en même temps sur la même machine.

## Organisation

```
ProjectFlow_V@V@/
├── backend/            API Spring Boot (controller, service, repository, entity, dto, security, exception, ...)
│   ├── src/main/resources/db/migration/   migrations Flyway (schéma)
│   ├── src/main/resources/db/seed/        données de démonstration (profil dev)
│   ├── src/test/java/                     tests unitaires, web, sécurité, validation, repository, intégration
│   └── quality/                           règles PMD et Checkstyle (identiques pour V1 et V2)
├── frontend/           Application Angular (core, shared, features, layouts) et tests Jest (*.spec.ts)
├── database/           Schéma exporté (schema.sql), modèle physique (erd.png) et notes Flyway
├── scripts/            env.sh (ports, bases), setup-db.sh, quality-analysis.sh, perf-test.sh
├── tests/              scénarios métier de bout en bout et vérification de la base (voir tests/README.md)
├── start-v@V@.sh  stop-v@V@.sh  test-v@V@.sh  quality-v@V@.sh
└── docker-compose.yml  (alternative avec Docker)
```

## 1. Prérequis (Ubuntu 22.04 / 24.04)

| Outil | Version | Vérification |
|---|---|---|
| Java JDK | 17 ou plus | `java -version` |
| Maven | 3.9 ou plus | `mvn -v` |
| Node.js | 20.19+, 22.12+ ou 24+ (exigé par Angular 20) | `node -v` |
| PostgreSQL | 14 ou plus (testé avec 16) | `psql --version` |
| curl, python3 | — | présents par défaut sur Ubuntu |

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk maven postgresql postgresql-contrib curl python3
# Node.js 22 (dépôt NodeSource)
curl -fsSL https://deb.nodesource.com/setup_22.x | sudo -E bash -
sudo apt install -y nodejs
sudo systemctl enable --now postgresql
```

Pour l'analyse statique uniquement : `pip install --user lizard multimetric` (PMD, Checkstyle et JaCoCo sont
téléchargés par Maven, ESLint et jscpd par npm).

## 2. Installation des dépendances

```bash
cd ProjectFlow_V@V@
chmod +x *.sh scripts/*.sh tests/database/*.sh   # si les droits d'exécution ont été perdus
(cd frontend && npm ci)                    # dépendances Angular
(cd backend && mvn -B -DskipTests package) # dépendances Maven et compilation de l'API
```

`./start-v@V@.sh` fait ces deux étapes automatiquement si elles n'ont pas encore été faites.

## 3. Configuration de PostgreSQL

```bash
scripts/setup-db.sh
```

Le script crée, s'ils n'existent pas, le rôle `projectflow` (mot de passe `projectflow`) et les trois bases de la V@V@.
Il passe par `sudo -u postgres psql`, ce qui fonctionne avec l'installation Ubuntu standard. Autre configuration :
`PG_ADMIN_URL=postgresql://postgres:<mot_de_passe>@localhost:5432/postgres scripts/setup-db.sh`.

Équivalent manuel :

```bash
sudo -u postgres psql -c "CREATE ROLE projectflow LOGIN PASSWORD 'projectflow';"
sudo -u postgres psql -c "CREATE DATABASE projectflow_v@V@ OWNER projectflow;"
sudo -u postgres psql -c "CREATE DATABASE projectflow_v@V@_test OWNER projectflow;"
sudo -u postgres psql -c "CREATE DATABASE projectflow_v@V@_e2e OWNER projectflow;"
```

## 4. Variables d'environnement

Les valeurs par défaut sont dans `scripts/env.sh` ; aucune variable n'est obligatoire en local.

| Variable | Rôle | Valeur par défaut |
|---|---|---|
| `PF_DB_HOST`, `PF_DB_PORT` | Serveur PostgreSQL | `localhost`, `5432` |
| `PF_DB_USER`, `PF_DB_PASSWORD` | Compte applicatif | `projectflow`, `projectflow` |
| `PF_BACKEND_PORT` | Port de l'API | `@BACK@` |
| `JWT_SECRET` | Clé de signature JWT en Base64 (256 bits minimum) | clé de développement ; à fournir en production |

Lancement manuel de l'API (ce que fait `start-v@V@.sh`) :

```bash
SPRING_PROFILES_ACTIVE=dev SERVER_PORT=@BACK@ DB_URL=jdbc:postgresql://localhost:5432/projectflow_v@V@ \
DB_USERNAME=projectflow DB_PASSWORD=projectflow CORS_ORIGINS=http://localhost:@FRONT@ \
java -jar backend/target/projectflow-backend-@JARVERSION@.jar
```

## 5. Création de la base

Rien à faire à la main : au démarrage, Flyway crée les tables (`V1__init_schema.sql`) puis, avec le profil `dev`,
charge les données de démonstration (`V1_1__demo_data.sql`).

## 6 et 7. Démarrage du backend et du frontend

```bash
./start-v@V@.sh            # base + API + Angular ; ajouter --rebuild pour recompiler l'API
./stop-v@V@.sh             # arrêt
```

Journaux : `logs/backend.log` et `logs/frontend.log`.

Démarrage séparé, dans deux terminaux :

```bash
cd backend && SERVER_PORT=@BACK@ DB_URL=jdbc:postgresql://localhost:5432/projectflow_v@V@ CORS_ORIGINS=http://localhost:@FRONT@ mvn spring-boot:run
cd frontend && npx ng serve        # port @FRONT@, les appels /api sont redirigés vers le port @BACK@ (proxy.conf.json)
```

Avec Docker à la place : `docker compose up --build` (PostgreSQL exposé sur le port @DBPORT@).

## 8. Exécution des tests

```bash
./test-v@V@.sh                     # tout : backend H2 + PostgreSQL, frontend, base, scénarios
./test-v@V@.sh --skip-postgres     # sans PostgreSQL pour les tests backend
```

Le rapport est écrit dans `test-results/<date>/RESULTATS.md`, avec les journaux, les rapports JUnit et la couverture
JaCoCo. Le détail des tests est dans `tests/README.md`.

Analyse statique (mêmes outils et mêmes règles que l'autre version) :

```bash
./quality-v@V@.sh                  # résultats dans reports/quality/ (summary.json + rapports bruts)
```

## 9. Vérification de l'API

```bash
curl http://localhost:@BACK@/actuator/health
TOKEN=$(curl -s -X POST http://localhost:@BACK@/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"sana.trabelsi@projectflow.tn","password":"Manager@2026"}' | python3 -c "import json,sys;print(json.load(sys.stdin)['token'])")
curl -H "Authorization: Bearer $TOKEN" http://localhost:@BACK@/api/dashboard
python3 tests/scenarios/api_scenarios.py http://localhost:@BACK@/api   # 44 scénarios (crée puis supprime ses données)
```

Swagger : http://localhost:@BACK@/swagger-ui.html

## 10. Accès à l'application

Ouvrir http://localhost:@FRONT@ et se connecter avec un compte de démonstration :

| Rôle | Email | Mot de passe |
|---|---|---|
| Administrateur | admin@projectflow.tn | Admin@2026 |
| Responsable de projet | sana.trabelsi@projectflow.tn, karim.gharbi@projectflow.tn | Manager@2026 |
| Membre d'équipe | yasmine.hamdi@projectflow.tn, mehdi.jlassi@projectflow.tn, ines.mansour@projectflow.tn, walid.ayari@projectflow.tn | Member@2026 |

@SPECIFIC@

## Résultats vérifiés le 23/12/2026

@RESULTS@
