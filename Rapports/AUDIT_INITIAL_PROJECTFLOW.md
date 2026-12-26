# Audit initial — ProjectFlow V1 et V2

Audit réalisé le 23/12/2026 sur la machine de l'étudiant (Ubuntu 26.04, Java 21.0.13, Maven 3.9.12,
Node 22.22.3, npm 10.9.8, PostgreSQL 18.7, Google Chrome 159), avant toute modification.
Sauvegardes prises avant modification : `~/Téléchargements/ProjectFlow_Livrable_backup_20261223_125703.tar.gz`
et `~/Téléchargements/ProjectFlow_Final_backup_20261223_125643.tar.gz`.

Référence : `05_Consignes_Profa/Template_Reponse_Etudiant_ProjectFlow_3GL.pdf` (4 étapes, 20 sections, barème 20 pts).

## 1. Architecture constatée

Les deux versions sont deux projets indépendants, chacun avec son backend, son frontend, sa base, ses scripts et ses tests.

| Élément | V1 (`02_ProjectFlow_V1/`) | V2 (`03_ProjectFlow_V2/`) |
|---|---|---|
| Backend | Spring Boot 3.5.16, Java 17, 74 fichiers Java en `src/main` | Même socle, 99 fichiers Java |
| Couches backend | controller → service (5 services, dont `TaskService` de 432 lignes) → repository → entity | controller → services découpés (`TaskQueryService`, `TaskCommandService`, `TaskWorkflowService`, `TaskStatisticsService`, `ProjectMemberService`…) → repository + `TaskSpecifications` ; mappers ; interfaces `NotificationPublisher` et `ActivityRecorder` (implémentations dans `service/impl`) ; `ProjectAccessPolicy` |
| Sécurité | Spring Security sans état, JWT HS384 (jjwt), BCrypt, `@PreAuthorize` + règles par URL | Identique |
| Base | PostgreSQL, Flyway `V1__init_schema.sql` + `db/seed` (profil dev) | Identique (même schéma) |
| Frontend | Angular 20, composants autonomes, Angular Material, Chart.js, Jest | Même structure, constantes et libellés factorisés (`shared/utils/labels.ts`, `constraints.ts`) |
| Ports (scripts) | Angular 4201, API 8081, e2e 8091 | Angular 4202, API 8082, e2e 8092 |
| Bases | `projectflow_v1`, `projectflow_v1_test`, `projectflow_v1_e2e` | `projectflow_v2`, `projectflow_v2_test`, `projectflow_v2_e2e` |
| Tests présents | 70 tests JUnit (unitaires, WebMvc, repository, 49 d'intégration), 22 Jest | 79 JUnit, 24 Jest |
| Communs | 16 vérifications SQL (`tests/database`), 44 scénarios métier API (`tests/scenarios`) | Identiques |

Pages Angular réellement implémentées (identiques en V1 et V2) : connexion, inscription, tableau de bord
(indicateurs + graphiques = rapports et statistiques), projets, détail d'un projet (tâches, membres = équipe du projet),
tâches (filtres), Kanban, équipe (gestion des utilisateurs, rôles, activation), profil (paramètres du compte et mot de passe).
Les notifications sont un menu de l'en-tête (cloche, badge du nombre de non lues, « Tout marquer comme lu »).
Il n'existe pas de page « Équipes » séparée ni de page « Rapports » séparée : le modèle de données n'a pas d'entité Équipe
(l'équipe d'un projet est sa liste de membres) et les statistiques sont sur le tableau de bord. Ce périmètre est celui du
cahier des charges du dossier (EX-F01 à EX-F05) ; il n'a pas été étendu, pour garder V1 et V2 comparables.

## 2. Problèmes détectés

Gravité : **Bloquant** (empêche de lancer ou de tester), **Majeur** (fonction ou exigence incorrecte),
**Mineur** (gêne, robustesse), **Info** (à documenter).

| # | Gravité | Version | Localisation | Problème observé | Plan de correction |
|---|---|---|---|---|---|
| P1 | Bloquant | V2 | PostgreSQL | Les bases `projectflow_v2`, `_test`, `_e2e` n'existent pas ; leur création exige les droits administrateur (`sudo -u postgres`), et sudo demande un mot de passe. | Commande unique à lancer par l'étudiant ; scripts qui l'indiquent clairement. |
| P2 | Majeur | V1, V2 | `scripts/setup-db.sh` | Le script appelle `sudo -u postgres` à **chaque** démarrage et à chaque test, même si les bases existent : `start-v*.sh` bloque sur une demande de mot de passe ou échoue sans terminal. | N'utiliser sudo que si une base manque ; vider la base e2e avec le rôle propriétaire (`DROP OWNED`) ; vérifier `pg_isready`. |
| P3 | Majeur | V1, V2 | `backend/src/main/resources/application.yml` | Valeurs par défaut `SERVER_PORT=8080`, base `projectflow`, CORS `http://localhost:4200` : lancé hors des scripts (IDE, `mvn spring-boot:run`), le backend ne respecte pas les ports imposés (8081/8082), vise une base inexistante et refuse le frontend (CORS). | Valeurs par défaut propres à chaque version ; port interne 8080 fixé explicitement dans `docker-compose.yml`. |
| P4 | Majeur | V1, V2 | `frontend/src/app/app.config.ts` (`provideNativeDateAdapter`) | Dates saisies au clavier lues au format américain alors qu'elles sont affichées en fr-FR : « 05/01/2027 » devient le 1er mai 2027, « 30/06/2027 » est invalide et le projet ne peut pas être enregistré. Détecté par le scénario d'interface (le sélecteur de calendrier, lui, fonctionnait). | Adaptateur de dates `FrenchDateAdapter` (JJ/MM/AAAA). |
| P5 | Mineur | V1, V2 | `start-v*.sh` | Le jar n'est recompilé que s'il est absent : une modification des sources n'est pas prise en compte. Aucune vérification que le proxy Angular joint l'API. | Recompilation si une source est plus récente que le jar ; contrôle final `POST /api/auth/login` via le port Angular. |
| P6 | Mineur | Racine | — | Pas de script pour lancer/arrêter les deux versions ensemble. | `start-all.sh`, `stop-all.sh`. |
| P7 | Mineur | V1, V2 | `quality-v*.sh` | Le script demande `pip install --user lizard multimetric`, refusé par Ubuntu 23.04+ (PEP 668) ; l'analyse statique ne peut pas être relancée. | Installation automatique dans un environnement virtuel local `.venv-quality/`. |
| P8 | Mineur | Livrable | `README_GENERAL.md` | Chemins incohérents (`chmod +x ProjectFlow_V*/…`, arborescence « ProjectFlow_Final/ Documentation/ Rapports/ » qui n'existe pas dans ce livrable) ; renvoi à un dépôt `ProjectFlow/` absent. | README réécrit avec les chemins réels. |
| P9 | Majeur (évaluation) | Livrable | Transversal | Aucun dépôt Git sur la machine (ni `ProjectFlow/`, ni `.git`), alors que le dossier cite les tags `v1.0`/`v2.0` et que le barème note le dépôt (2 pts). Champs d'identité du dossier non remplis. | Signalé ; commandes fournies. Non créé à la place de l'étudiant (identité, URL distante et historique lui appartiennent). |
| P10 | Info | V1, V2 | Captures | Aucune capture d'écran n'était présente (`Captures_Ecran/` ne contenait qu'un README). | Captures réelles avec Chrome piloté (puppeteer-core) sur les applications démarrées. |
| P11 | Info | V1, V2 | `Resultats_Tests/` | Résultats issus d'une autre machine (« vm »). | Relance complète sur la machine de l'étudiant, résultats ajoutés sans effacer les anciens. |
| P12 | Info | V1, V2 | Flyway 11.7.2 (géré par Spring Boot 3.5.16) | Avertissement « PostgreSQL 18.7 is newer than this version of Flyway » ; migrations et tests réussissent. | Laissé : forcer une version de Flyway hors du BOM Spring Boot est plus risqué que l'avertissement. |
| P13 | Info | Livrable | Arborescence | Dossiers `04_Conception/` et `06_Captures_Ecran/` au lieu de `04_Diagrammes/` et `06_Documentation/` demandés. | Renommage et mise à jour des références. |

Points vérifiés **sans défaut** : compilation Maven des deux versions, 70/70 et 79/79 tests sur H2, 70/70 sur
PostgreSQL 18 (V1), Jest 22/22 et 24/24, build de production Angular des deux versions, migrations Flyway, 16/16
vérifications de schéma (V1), 44/44 scénarios (V1), connexion et rôles (401 sans jeton, 403 pour un membre qui crée un projet,
401 pour un jeton dont le contenu ou la signature est modifié), CORS limité à l'origine de la version
(4201 accepté, 4202 refusé sur V1), Swagger (23 chemins, 32 opérations, schéma `bearerAuth`), proxy Angular.

## 3. Conformité au template officiel (dossier `01_Rapport/Dossier_ProjectFlow.docx`)

Les 20 sections (1.1 à 4.5) sont présentes dans l'ordre et avec la numérotation du template. Contrôle de l'étape 4
contre le code réel :

| Affirmation du dossier | Vérification dans le code / les rapports | Résultat |
|---|---|---|
| `TaskService.searchTasks` : 8 paramètres, CC 38, 87 lignes | `lizard` relancé : `87, 38, 685, 8, 87, NS 4` (l. 62-148) | Exact |
| `DashboardService.getDashboard` : 97 lignes, CC 26, imbrication 5 | `lizard` : `97, 26, 986, 0, 97, NS 5` | Exact |
| `new ActivityLogger(activityRepository)` dans les services (DIP) | `TaskService.java:55`, `ProjectService.java:55` | Exact |
| Troncature `500`/`497` recopiée | `TaskService.java` l. 205, 259, 298, 356 | Exact |
| `switch` de `changeStatus` (OCP) | `TaskService.java:313-363` (`case DONE` l. 339) | Exact |
| V2 : `TaskSpecifications.matching`, `TaskStatus.requiresManagerApproval`, `NotificationPublisher`, `Notification.MESSAGE_MAX_LENGTH` | présents (`repository/spec`, `entity`, `service`) | Exact |
| Métriques 4.1 et 4.5 (backend) | `quality-v1.sh` et `quality-v2.sh` relancés : valeurs identiques | Exact |

Les Code Smells de V1 sont réels et **ne doivent pas être corrigés** dans V1 (c'est le point de départ de l'étape 4).

## 4. Plan de correction (ordre suivi)

1. Sauvegarde des deux dossiers.
2. V1 : P2, P3, P5, P7 puis compilation, tests complets, démarrage, captures.
3. P4 dans les deux frontends (même correctif, sans toucher aux Code Smells de V1).
4. P6, P8, P13 ; régénération de `Analyse_Statique/` sur le code final (anciens rapports archivés).
5. V2 : après création des bases (P1), tests complets, démarrage, captures, puis fonctionnement simultané V1 + V2.
6. Rapport final `RAPPORT_FINAL_CORRECTIONS.md`.
