# ProjectFlow — livraison finale V1 et V2

Projet fil rouge du module Advanced Software Engineering (3ème GL, ESSAT Privée de Gabès, A.U. 2026/2027,
Mme Nadia Ghaibi). Application web de gestion de projets et de tâches : Spring Boot 3.5 / Java 17, Angular 20,
PostgreSQL, JWT, Flyway, Swagger. Deux projets **indépendants** : V1 (avant refactoring) et V2 (après refactoring).

Emplacement : `~/Téléchargements/ProjectFlow_Final/` (`/home/assus/Téléchargements/ProjectFlow_Final`).

| Information | Valeur |
|---|---|
| Étudiant(s) | [Saisir Nom et Prénom] — [Étudiant 2 ou Travail individuel] |
| Groupe | [Ex. 3ème GL — Groupe A] |
| Dépôt Git distant | [URL GitHub / GitLab à compléter] |

## Organisation

```
ProjectFlow_Final/
├── V1/                 Code complet V1 : backend, frontend, database, scripts, tests, README.md,
│                       setup.sh, start.sh, stop.sh, test.sh
├── V2/                 Code complet V2 (même organisation)
├── Tests/
│   ├── V1/  V2/        Résultats réels des exécutions de test.sh (RESULTATS.md, journaux, JUnit, JaCoCo)
│   ├── ui/             Scénario CRUD dans Chrome (ui-crud.js) et scripts de capture
│   └── README.md
├── Screenshots/V1/ V2/ Captures réelles des applications démarrées et des rapports
├── Rapports/           AUDIT_INITIAL_PROJECTFLOW.md, Rapport_V1/, Rapport_V2/, Rapport_Comparatif/,
│                       Analyse_Statique_V1/, Analyse_Statique_V2/ (PMD, CPD, Checkstyle, lizard, JaCoCo, ESLint…)
├── Documentation/      Dossier académique (DOCX/PDF + sources), UML, PERT, Gantt, base de données, consignes
├── Outils/             Génération des rapports et modèles de scripts
├── RAPPORT_FINAL_CORRECTIONS.md
├── start-all.sh  stop-all.sh  status.sh   V1 et V2 ensemble ; état de PostgreSQL, des 6 bases, des API et des frontends
└── start-v1.sh … quality-v2.sh          raccourcis vers les scripts de V1/ et V2/
```

## Ports et bases (aucun conflit : V1 et V2 tournent en même temps)

| Élément | V1 | V2 |
|---|---|---|
| Application Angular | http://localhost:4201 | http://localhost:4202 |
| API REST | http://localhost:8081/api | http://localhost:8082/api |
| Swagger | http://localhost:8081/swagger-ui.html | http://localhost:8082/swagger-ui.html |
| Bases PostgreSQL (port 5432) | `projectflow_v1`, `projectflow_v1_test`, `projectflow_v1_e2e` | `projectflow_v2`, `projectflow_v2_test`, `projectflow_v2_e2e` |
| API temporaire des scénarios de test | 8091 | 8092 |

Rôle PostgreSQL commun : `projectflow` / `projectflow`, propriétaire des six bases.
Chaque backend n'accède qu'à ses trois bases et n'accepte (CORS) que son propre frontend.

## Comptes de démonstration

| Rôle | Email | Mot de passe |
|---|---|---|
| Administrateur | admin@projectflow.tn | Admin@2026 |
| Responsable de projet | sana.trabelsi@projectflow.tn, karim.gharbi@projectflow.tn | Manager@2026 |
| Membre d'équipe | yasmine.hamdi@projectflow.tn, mehdi.jlassi@projectflow.tn, ines.mansour@projectflow.tn, walid.ayari@projectflow.tn | Member@2026 |

## 1. Installer les prérequis (une fois)

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk maven postgresql curl python3 python3-venv
curl -fsSL https://deb.nodesource.com/setup_22.x | sudo -E bash -    # Node.js 22 (Angular 20 : 20.19+, 22.12+ ou 24+)
sudo apt install -y nodejs
sudo systemctl enable --now postgresql                                # PostgreSQL démarre aussi après chaque redémarrage
```

Sur cette machine, tout est déjà installé (Java 21, Maven 3.9.12, Node 22.22, PostgreSQL 18.7).

## 2. Installer chaque version (une fois)

```bash
cd ~/Téléchargements/ProjectFlow_Final
chmod +x *.sh V*/*.sh V*/scripts/*.sh V*/tests/database/*.sh
./V1/setup.sh
./V2/setup.sh
```

`setup.sh` vérifie les prérequis, crée le rôle `projectflow` et les trois bases de la version si elles manquent,
installe les dépendances npm et compile le backend. **La création des bases est la seule étape qui demande le mot de
passe sudo**, et uniquement la première fois : elle exécute `CREATE ROLE` / `CREATE DATABASE` en tant qu'utilisateur
système `postgres` et ne supprime rien. Équivalent manuel pour la V2 :

```bash
sudo -u postgres psql -c "CREATE DATABASE projectflow_v2 OWNER projectflow ENCODING 'UTF8';"
sudo -u postgres psql -c "CREATE DATABASE projectflow_v2_test OWNER projectflow ENCODING 'UTF8';"
sudo -u postgres psql -c "CREATE DATABASE projectflow_v2_e2e OWNER projectflow ENCODING 'UTF8';"
```

Les tables et les données de démonstration sont créées par Flyway au premier démarrage du backend.

## 3. Lancer

```bash
cd ~/Téléchargements/ProjectFlow_Final
./V1/start.sh      # V1 : http://localhost:4201      arrêt : ./V1/stop.sh
./V2/start.sh      # V2 : http://localhost:4202      arrêt : ./V2/stop.sh
./start-all.sh     # V1 et V2 simultanément          arrêt : ./stop-all.sh
```

Chaque script affiche l'état de PostgreSQL, du backend et du frontend, les ports et les URLs. Il recompile le
backend si les sources ont changé (`--rebuild` pour forcer), attend que l'API réponde, puis vérifie que le proxy
Angular joint l'API. Journaux : `V1/logs/backend.log`, `V1/logs/frontend.log` (idem pour V2).
Après un redémarrage d'Ubuntu, relancer simplement `./start-all.sh`.

## 4. Tester

```bash
./V1/test.sh       # backend H2 + PostgreSQL, Jest, ESLint, build de production, base neuve, 44 scénarios métier
./V2/test.sh       # résultats : V2/test-results/<date>/RESULTATS.md
# Scénario CRUD dans l'interface (Chrome) sur une version démarrée :
cd Tests/ui && npm install && node ui-crud.js 4201 8081 ../../Screenshots/V1
node ui-crud.js 4202 8082 ../../Screenshots/V2
# Analyse statique (mêmes outils et règles pour V1 et V2) :
cd ~/Téléchargements/ProjectFlow_Final && ./quality-v1.sh ../Rapports/Analyse_Statique_V1 && ./quality-v2.sh ../Rapports/Analyse_Statique_V2
```

Résultats réels, corrections et limitations : `RAPPORT_FINAL_CORRECTIONS.md`.

## Git

Aucun dépôt Git n'a été créé (ni commit, ni tag, ni push). Les fichiers `.gitignore` de `V1/` et `V2/` sont prêts :
ils excluent `node_modules/`, `target/`, `dist/`, `logs/`, `run/`, `test-results/` et `.venv-quality/`.

## Reste à faire par l'étudiant

1. Compléter les informations personnelles (ce fichier, page 1 de `Documentation/Dossier_Academique/Dossier_ProjectFlow.docx`).
2. Créer le dépôt Git et le publier, puis reporter son URL dans le dossier.
3. Insérer les captures de `Screenshots/` dans le dossier Word ; ajouter une capture de la structure du code dans
   VS Code (`code V1` puis `code V2`, dossier `backend/src/main/java/tn/essat/projectflow/service`, Impr. écran).
