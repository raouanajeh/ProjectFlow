# ProjectFlow V1 — code initial (avant refactoring)

Version initiale fonctionnelle, exportée du tag Git `v1.0`. Elle contient volontairement des défauts de conception documentés, corrigés dans `../V2`.

Application web de gestion de projets et de tâches : Spring Boot 3 (Java 17), Angular 20, PostgreSQL 16,
Spring Security + JWT, Flyway, Swagger / OpenAPI, tests JUnit 5 / Mockito / MockMvc et Jest.

| Élément | Valeur pour la V1 |
|---|---|
| Application Angular | http://localhost:4201 |
| API REST | http://localhost:8081/api |
| Swagger UI | http://localhost:8081/swagger-ui.html |
| Base PostgreSQL | `projectflow_v1` (tests : `projectflow_v1_test`, scénarios : `projectflow_v1_e2e`) |
| API temporaire des scénarios | port 8091 |

Ces ports et ces bases sont propres à la V1 : la V1 et la V2 peuvent tourner en même temps sur la même machine.

## Démarrage rapide

```bash
cd ~/Téléchargements/ProjectFlow_Final/V1
./setup.sh      # une fois : prérequis, rôle et bases PostgreSQL, npm ci, mvn package
./start.sh      # API :8081 puis Angular :4201 ; ouvrir http://localhost:4201
./stop.sh
./test.sh       # tous les tests (résultats dans test-results/<date>/RESULTATS.md)
```

Après un redémarrage d'Ubuntu : PostgreSQL redémarre seul (service activé), il suffit de relancer `./start.sh`
(les anciens PID enregistrés dans `run/` sont reconnus comme périmés).

## Organisation

```
V1/
├── backend/            API Spring Boot (controller, service, repository, entity, dto, security, exception, ...)
│   ├── src/main/resources/db/migration/   migrations Flyway (schéma)
│   ├── src/main/resources/db/seed/        données de démonstration (profil dev)
│   ├── src/test/java/                     tests unitaires, web, sécurité, validation, repository, intégration
│   └── quality/                           règles PMD et Checkstyle (identiques pour V1 et V2)
├── frontend/           Application Angular (core, shared, features, layouts) et tests Jest (*.spec.ts)
├── database/           Schéma exporté (schema.sql), modèle physique (erd.png) et notes Flyway
├── scripts/            env.sh (ports, bases), setup-db.sh, quality-analysis.sh, perf-test.sh
├── tests/              scénarios métier de bout en bout et vérification de la base (voir tests/README.md)
├── setup.sh  start.sh  stop.sh  test.sh   (installation, démarrage, arrêt, tests)
├── start-v1.sh  stop-v1.sh  test-v1.sh  quality-v1.sh   (scripts détaillés appelés par les précédents)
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
sudo apt install -y openjdk-17-jdk maven postgresql postgresql-contrib curl python3 python3-venv
# Node.js 22 (dépôt NodeSource)
curl -fsSL https://deb.nodesource.com/setup_22.x | sudo -E bash -
sudo apt install -y nodejs
sudo systemctl enable --now postgresql
```

Pour l'analyse statique : `sudo apt install -y python3-venv` ; `quality-v1.sh` installe lui-même lizard et multimetric
dans `.venv-quality/` (PMD, Checkstyle et JaCoCo sont téléchargés par Maven, ESLint et jscpd par npm).

## 2. Installation des dépendances

```bash
cd ProjectFlow_Final/V1
chmod +x *.sh scripts/*.sh tests/database/*.sh   # si les droits d'exécution ont été perdus
(cd frontend && npm ci)                    # dépendances Angular
(cd backend && mvn -B -DskipTests package) # dépendances Maven et compilation de l'API
```

`./start-v1.sh` fait ces deux étapes automatiquement si elles n'ont pas encore été faites.

## 3. Configuration de PostgreSQL

```bash
scripts/setup-db.sh
```

Le script crée, s'ils n'existent pas, le rôle `projectflow` (mot de passe `projectflow`) et les trois bases de la V1.
Il ne supprime rien. S'il manque une base (première installation), il passe par `sudo -u postgres psql` (installation
Ubuntu standard) et demande donc le mot de passe sudo ; ensuite il se contente de vérifier la connexion, sans sudo.
L'option `--reset projectflow_v1_e2e` (utilisée par `./test.sh`) vide la base des scénarios avec le rôle `projectflow`,
qui en est propriétaire ; elle refuse toute base qui n'appartient pas à la V1. Autre configuration :
`PG_ADMIN_URL=postgresql://postgres:<mot_de_passe>@localhost:5432/postgres scripts/setup-db.sh`.

Équivalent manuel :

```bash
sudo -u postgres psql -c "CREATE ROLE projectflow LOGIN PASSWORD 'projectflow';"
sudo -u postgres psql -c "CREATE DATABASE projectflow_v1 OWNER projectflow;"
sudo -u postgres psql -c "CREATE DATABASE projectflow_v1_test OWNER projectflow;"
sudo -u postgres psql -c "CREATE DATABASE projectflow_v1_e2e OWNER projectflow;"
```

## 4. Variables d'environnement

Les valeurs par défaut sont dans `scripts/env.sh` ; aucune variable n'est obligatoire en local.

| Variable | Rôle | Valeur par défaut |
|---|---|---|
| `PF_DB_HOST`, `PF_DB_PORT` | Serveur PostgreSQL | `localhost`, `5432` |
| `PF_DB_USER`, `PF_DB_PASSWORD` | Compte applicatif | `projectflow`, `projectflow` |
| `PF_BACKEND_PORT` | Port de l'API | `8081` |
| `JWT_SECRET` | Clé de signature JWT en Base64 (256 bits minimum) | clé de développement ; à fournir en production |

Lancement manuel de l'API (ce que fait `start-v1.sh`) :

```bash
SPRING_PROFILES_ACTIVE=dev SERVER_PORT=8081 DB_URL=jdbc:postgresql://localhost:5432/projectflow_v1 \
DB_USERNAME=projectflow DB_PASSWORD=projectflow CORS_ORIGINS=http://localhost:4201 \
java -jar backend/target/projectflow-backend-1.0.0.jar
```

## 5. Création de la base

Rien à faire à la main : au démarrage, Flyway crée les tables (`V1__init_schema.sql`) puis, avec le profil `dev`,
charge les données de démonstration (`V1_1__demo_data.sql`).

## 6 et 7. Démarrage du backend et du frontend

```bash
./start-v1.sh            # base + API + Angular ; ajouter --rebuild pour recompiler l'API
./stop-v1.sh             # arrêt
```

Journaux : `logs/backend.log` et `logs/frontend.log`.

Démarrage séparé, dans deux terminaux :

```bash
cd backend && mvn spring-boot:run   # valeurs par défaut : port 8081, base projectflow_v1, CORS http://localhost:4201
cd frontend && npx ng serve        # port 4201, les appels /api sont redirigés vers le port 8081 (proxy.conf.json)
```

Avec Docker à la place : `docker compose up --build` (PostgreSQL exposé sur le port 5441).

## 8. Exécution des tests

```bash
./test-v1.sh                     # tout : backend H2 + PostgreSQL, frontend, base, scénarios
./test-v1.sh --skip-postgres     # sans PostgreSQL pour les tests backend
```

Le rapport est écrit dans `test-results/<date>/RESULTATS.md`, avec les journaux, les rapports JUnit et la couverture
JaCoCo. Le détail des tests est dans `tests/README.md`.

Analyse statique (mêmes outils et mêmes règles que l'autre version) :

```bash
./quality-v1.sh                  # résultats dans reports/quality/ (summary.json + rapports bruts)
./quality-v1.sh ../Rapports/Analyse_Statique_V1   # régénère les rapports livrés
```

## 9. Vérification de l'API

```bash
curl http://localhost:8081/actuator/health
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"sana.trabelsi@projectflow.tn","password":"Manager@2026"}' | python3 -c "import json,sys;print(json.load(sys.stdin)['token'])")
curl -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/dashboard
python3 tests/scenarios/api_scenarios.py http://localhost:8081/api   # 44 scénarios (crée puis supprime ses données)
```

Swagger : http://localhost:8081/swagger-ui.html

## 10. Accès à l'application

Ouvrir http://localhost:4201 et se connecter avec un compte de démonstration :

| Rôle | Email | Mot de passe |
|---|---|---|
| Administrateur | admin@projectflow.tn | Admin@2026 |
| Responsable de projet | sana.trabelsi@projectflow.tn, karim.gharbi@projectflow.tn | Manager@2026 |
| Membre d'équipe | yasmine.hamdi@projectflow.tn, mehdi.jlassi@projectflow.tn, ines.mansour@projectflow.tn, walid.ayari@projectflow.tn | Member@2026 |

## Défauts de conception volontaires (démonstration du refactoring)

Cette version fonctionne entièrement (voir les résultats ci-dessous) mais contient des défauts de conception réels,
mesurés par PMD, CPD, Checkstyle et lizard, et corrigés dans la V2. Aucun défaut ne touche à la sécurité.

| Code Smell | Où le voir | Mesure |
|---|---|---|
| Long Method | `TaskService.searchTasks()`, `DashboardService.getDashboard()` | 87 et 97 lignes ; complexité 38 et 26 ; imbrication 4 et 5 |
| God Class | `TaskService` (recherche, CRUD, affectation, statuts, droits, notifications, conversions) | 432 lignes ; indice de maintenabilité 7,3 |
| Magic Numbers | `TaskService` (500, 497), `DashboardService` (7, 5, 100.0), `JwtService` (60), `SecurityConfig` (3600L) | 20 alertes Checkstyle MagicNumber |
| Duplicated Code | création des notifications, contrôles `canView()` / `canManage()`, conversion Task → DTO | 10 blocs CPD, 238 lignes, 7,65 % |
| Long Parameter List | `searchTasks()` et `TaskController.search()` (8), `createTask()` / `updateTask()` (7) | 6 méthodes de plus de 5 paramètres |

Principes SOLID violés : SRP (`TaskService`), OCP (`switch` sur les statuts et les priorités), DIP
(`new ActivityLogger(...)` créé dans les services). Détail et corrections : chapitre IV du dossier académique.


## Résultats

Résultats réels de la dernière exécution : `../Tests/V1/` et `../RAPPORT_FINAL_CORRECTIONS.md`.
Analyse statique : `../Rapports/Analyse_Statique_V1/summary.json` et `../Rapports/Rapport_V1/RAPPORT_V1.md`.
