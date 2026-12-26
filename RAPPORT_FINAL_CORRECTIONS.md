# Rapport final des corrections — ProjectFlow V1 et V2

Travail réalisé le 23/12/2026 sur la machine de l'étudiant : Ubuntu 26.04, Java 21.0.13, Maven 3.9.12, Node 22.22.3,
npm 10.9.8, PostgreSQL 18.7 (service activé au démarrage), Google Chrome 159.
Dossier livré : `/home/assus/Téléchargements/ProjectFlow_Final/`. L'audit préalable est dans
`Rapports/AUDIT_INITIAL_PROJECTFLOW.md`.

Aucune opération Git ou GitHub n'a été faite : pas de dépôt, de commit, de tag ni de push, et rien n'a été publié.

## 1. Synthèse

| Critère | V1 | V2 |
|---|---|---|
| Compilation Maven et build Angular de production | OK | OK |
| Tests backend sur H2 | **70/70** | **79/79** |
| Tests backend sur PostgreSQL | **70/70** | non exécuté (bases V2 absentes, voir § 6) |
| Tests frontend Jest | **22/22** | **24/24** |
| ESLint | 0 erreur, 11 avertissements (Code Smells de V1, conservés) | 0 erreur, 0 avertissement |
| Base neuve : Flyway, relations, contraintes | **16/16** | non exécuté (§ 6) |
| Scénarios métier de bout en bout (API) | **44/44** | non exécuté (§ 6) |
| Scénario CRUD dans l'interface (Chrome) | **17/17** | non exécuté (§ 6) |
| Connexion des 7 comptes depuis `/`, puis tableau de bord | **8/8** (dont 1 refus de mauvais mot de passe) | non exécuté (§ 6) |
| Démarrage, arrêt, simulation d'après-redémarrage | OK | non exécuté (§ 6) |
| Captures réelles de l'application | 25 | 5 (analyse statique uniquement) |

Après la correction C0, V2 repasse aussi Jest 24/24, ESLint 0 avertissement et son build de production.

Les nombres de tests sont ceux des suites présentes : 70 et 79 tests JUnit, 22 et 24 tests Jest, 16 contrôles de base
et 44 scénarios. Aucun test n'a été supprimé, désactivé ou modifié.

## 2. Erreurs détectées et corrections

| # | Gravité | Erreur | Correction | Fichiers |
|---|---|---|---|---|
| C0 | **Bloquant** | Page d'accueil vide à l'URL racine `http://localhost:4201/` : le panneau gauche s'affiche, mais la partie droite reste vide, sans formulaire de connexion (signalé par l'étudiant). Cause : la route `path: ''` du gabarit `AuthLayoutComponent` n'a que les enfants `login` et `register`. Pour l'URL vide, le routeur Angular active ce parent **sans enfant** (le `guestGuard` laisse passer un visiteur), si bien que le `<router-outlet>` reste vide et que la redirection vers `/dashboard` puis `/login` n'est jamais atteinte. Aucune erreur JavaScript ni réseau. Le défaut échappait aux tests : les specs Jest testent les guards isolément, les scénarios testent l'API, et les captures ouvraient directement `/login`. Même défaut en V2 (routes identiques). | Redirection `{ path: '', pathMatch: 'full', redirectTo: 'login' }` ajoutée en premier enfant du gabarit d'authentification ; design inchangé. Un utilisateur déjà connecté qui ouvre `/` est envoyé sur `/dashboard` par le `guestGuard`. Le scénario d'interface vérifie maintenant ces deux cas, avec un formulaire réellement visible à l'écran. | `V1/frontend/src/app/app.routes.ts`, `V2/frontend/src/app/app.routes.ts`, `Tests/ui/ui-crud.js`, `Tests/ui/logins.js` (nouveau) |
| C1 | Majeur | `setup-db.sh` appelait `sudo -u postgres` à **chaque** démarrage et à chaque test, même quand les bases existaient. Sans mot de passe en cache, `start`/`test` bloquaient ou échouaient. | sudo n'est utilisé que si une base manque. Le script vérifie d'abord `pg_isready` et la connexion du rôle `projectflow`. `--reset` vide la base des scénarios avec son propriétaire (`DROP OWNED BY projectflow`), sans sudo, et refuse toute base qui n'est pas de la version. Messages d'erreur explicites, commande exacte à lancer. | `V1/scripts/setup-db.sh`, `V2/scripts/setup-db.sh` |
| C2 | Majeur | Valeurs par défaut du backend : port 8080, base `projectflow`, CORS `localhost:4200`. Lancé depuis l'IDE ou par `mvn spring-boot:run`, il ne respectait ni les ports ni les bases imposés. | Valeurs par défaut propres à chaque version : V1 → 8081 / `projectflow_v1` / CORS 4201, V2 → 8082 / `projectflow_v2` / CORS 4202. Le port interne 8080 est fixé explicitement dans Docker. | `V*/backend/src/main/resources/application.yml`, `V*/docker-compose.yml` |
| C3 | Majeur | Une date saisie au clavier était lue au format américain alors que l'affichage est en français : « 05/01/2027 » devenait le 1er mai, « 30/06/2027 » était refusée, et le projet ou la tâche ne pouvait pas être enregistré. Défaut trouvé par le scénario CRUD d'interface. | Adaptateur `FrenchDateAdapter` (JJ/MM/AAAA, contrôle des dates impossibles), déclaré à la place de `provideNativeDateAdapter()`. Même correctif dans les deux versions ; aucun Code Smell de V1 n'est touché. | `V*/frontend/src/app/core/french-date-adapter.ts` (nouveau), `V*/frontend/src/app/app.config.ts` |
| C4 | Majeur | Après un redémarrage d'Ubuntu, les PID enregistrés dans `run/` pouvaient désigner un autre programme. `start` répondait alors « déjà démarrée » et `stop` pouvait tuer ce programme. | Le fichier PID contient aussi le `boot_id` du système. Un PID d'un démarrage précédent est ignoré et le fichier supprimé. Testé avec un faux PID désignant un processus vivant : il n'est pas tué, et V1 redémarre. | `V*/scripts/env.sh`, `V*/start-v*.sh` |
| C5 | Mineur | Le jar n'était recompilé que s'il était absent, et rien ne vérifiait que le frontend joignait l'API. | Recompilation quand une source est plus récente que le jar (`--rebuild` pour forcer). Contrôle final : un `POST /api/auth/login` vide envoyé au port Angular doit recevoir une erreur 400 de l'API. Ajout d'un piège `ERR` qui affiche la ligne en cause. | `V*/start-v*.sh` |
| C6 | Mineur | `pip install --user lizard multimetric` est refusé par Ubuntu 23.04+ (PEP 668) : l'analyse statique ne pouvait pas être relancée. | Installation automatique dans `.venv-quality/`. | `V*/quality-v*.sh`, `V*/.gitignore` |
| C7 | Mineur | Les scripts `setup.sh`, `start.sh`, `stop.sh`, `test.sh` par version, le lancement simultané et un état global manquaient. | Création de ces scripts, ainsi que de `start-all.sh`, `stop-all.sh` et `status.sh`. `stop` signale un port resté occupé. | `V*/setup.sh`, `V*/start.sh`, `V*/stop.sh`, `V*/test.sh`, `start-all.sh`, `stop-all.sh`, `status.sh`, `V*/stop-v*.sh` |
| C8 | Mineur | `*.log` dans `.gitignore` aurait exclu de Git les journaux de preuves. | Exceptions ajoutées pour `Resultats_Tests/` et `Analyse_Statique/`. | `V*/.gitignore` |
| C9 | Info | Arborescence et README incohérents : `ProjectFlow_V1/`, chemins inexistants, renvoi à un dépôt `ProjectFlow/` absent. | Réorganisation demandée (`V1/`, `V2/`, `Tests/`, `Screenshots/`, `Rapports/`), README réécrits, raccourcis de la racine mis à jour. | `README_GENERAL.md`, `V*/README.md`, `*.sh` de la racine |
| C10 | Info | Après C3, la duplication frontend mesurée par jscpd passe de 5,68 à 5,62 % (V1) et de 1,98 à 1,96 % (V2). | Analyse statique régénérée sur le code final ; les anciens rapports sont archivés. Les deux valeurs sont mises à jour dans le dossier Word et dans le rapport comparatif ; PDF régénéré avec les mêmes polices. | `Rapports/Analyse_Statique_V*/`, `Documentation/Dossier_Academique/Dossier_ProjectFlow.{docx,pdf}`, `Rapports/Rapport_Comparatif/RAPPORT_COMPARATIF.md` |

Non modifié volontairement : les Code Smells de V1 (`TaskService.searchTasks` CC 38, God Class `TaskService`,
nombres magiques, duplication, longues listes de paramètres, violations SRP/OCP/DIP), qui sont l'objet de l'étape 4.
L'avertissement « Flyway 11.7.2 n'a pas été validé avec PostgreSQL 18 » est lui aussi laissé tel quel : c'est la version
gérée par Spring Boot 3.5.16, et les migrations comme les 70 tests passent sur PostgreSQL 18.

## 3. Vérifications fonctionnelles réelles (V1)

Tous les contrôles ci-dessous ont été exécutés contre l'application démarrée sur PostgreSQL (`projectflow_v1`).

| Contrôle | Résultat |
|---|---|
| Page d'accueil `http://localhost:4201/` : redirection vers `/login` et formulaire visible en 1920×1080, 1366×768, 1280×720 et 1024×768 | OK (avant la correction C0 : formulaire absent) |
| Connexion des 7 comptes de démonstration par le formulaire depuis `/`, puis arrivée sur le tableau de bord (titre et 6 indicateurs chargés depuis l'API) ; mauvais mot de passe refusé avec message | **8/8** (`Tests/V1/logins_20261223.log`) |
| Scénario CRUD dans Chrome (`Tests/ui/ui-crud.js`). Chaque étape est vérifiée par l'API : créer, rechercher, consulter, modifier et supprimer un projet ; créer, filtrer, assigner, changer le statut et supprimer une tâche ; ajouter un membre ; vérifier la notification reçue ; affichage mobile 390 px ; aucune erreur 5xx ni JavaScript ; URL racine en visiteur puis connecté | **17/17** (`Tests/V1/ui-crud_20261223.log`) |
| Données de démonstration après le scénario | Intactes (3 projets, 12 tâches) |
| Sécurité | Sans jeton : 401. Jeton dont le contenu (rôle) ou la signature est modifié : 401. Membre qui crée un projet : 403. CORS : V1 accepte l'origine 4201 et refuse 4202. |
| Swagger | `/swagger-ui.html` : 200 ; 23 chemins, 32 opérations, schéma `bearerAuth` |
| Démarrage et arrêt | `start.sh` → API puis frontend, proxy vérifié ; `stop.sh` → ports libérés ; refus d'un double démarrage ; PID d'un démarrage précédent ignoré |

Pages réellement implémentées et vérifiées : connexion, tableau de bord (indicateurs et graphiques, qui tiennent lieu de
rapports et statistiques), projets, détail du projet (tâches et membres, qui forment l'équipe du projet), tâches avec
filtres, Kanban, équipe (utilisateurs, rôles, activation), notifications (menu de l'en-tête), profil (paramètres du compte
et mot de passe). Il n'y a pas de page « Équipes » ou « Rapports » séparée, ce qui correspond au cahier des charges
du dossier. Le périmètre n'a pas été étendu, pour garder V1 et V2 comparables.

## 4. Résultats des tests (exécutions réelles)

**V1** (`./V1/test.sh`, relancé le 23/12/2026 à 14:00 après la correction C0, `Tests/V1/execution_20261223-140050/RESULTATS.md` ; même résultat qu'à 13:38) :

| Étape | Résultat | Détail |
|---|---|---|
| Backend (H2) | OK | 70 tests, 0 échec ; couverture 91,9 % des lignes, 64,6 % des branches |
| Backend (PostgreSQL 18) | OK | 70 tests, 0 échec |
| Frontend (Jest) | OK | 22/22 ; couverture 25,33 % des lignes |
| Frontend (ESLint) | OK | 11 avertissements (attendus en V1) |
| Frontend (build production) | OK | |
| Base neuve (Flyway, contraintes) | OK | 16/16 |
| Scénarios métier (API) | OK | 44/44 |

**V2** (`./V2/test.sh --skip-postgres --skip-e2e`, 23/12/2026 13:43, `Tests/V2/execution_20261223-134208_sans_postgresql/`) :

| Étape | Résultat | Détail |
|---|---|---|
| Backend (H2) | OK | 79 tests, 0 échec ; couverture 96,3 % des lignes, 78,8 % des branches |
| Frontend (Jest) | OK | 24/24 ; couverture 28,2 % des lignes |
| Frontend (ESLint) | OK | 0 avertissement |
| Frontend (build production) | OK | |
| Backend (PostgreSQL), base neuve, scénarios, CRUD d'interface | **non exécutés** | bases V2 absentes (§ 6) |

## 5. Analyse statique (mêmes outils et règles, code final)

Les rapports sont dans `Rapports/Analyse_Statique_V1/` et `Rapports/Analyse_Statique_V2/` (synthèse : `summary.json`).

| Métrique | V1 | V2 | Évolution |
|---|---|---|---|
| LOC physiques backend / NLOC dans les méthodes | 3 110 / 1 347 | 3 632 / 1 316 | +17 % de lignes (plus de classes), −2 % de code dans les méthodes |
| Complexité cyclomatique max / moyenne | 38 / 1,76 | 4 / 1,31 | −89 % sur le maximum |
| Imbrication maximale | 5 | 2 | −3 niveaux |
| Duplication backend (CPD) / frontend (jscpd) | 7,65 % / 5,62 % | 0,33 % / 1,96 % | −96 % / −65 % |
| Indice de maintenabilité min / pondéré | 7,32 / 34,67 | 29,65 / 42,71 | +23 % sur le pondéré |
| Alertes PMD + Checkstyle / ESLint | 34 + 38 / 11 | 0 + 0 / 0 | toutes traitées |

Toutes les métriques backend sont identiques à celles du dossier académique.

## 6. Problème non résolu : bases de données V2

Les bases `projectflow_v2`, `projectflow_v2_test` et `projectflow_v2_e2e` n'existent pas sur la machine. Pour les créer, il
faut les droits administrateur de PostgreSQL, donc le mot de passe sudo, que je n'ai pas. Je n'ai pas cherché à contourner
cette protection. La commande ne supprime rien : elle exécute `CREATE DATABASE … OWNER projectflow` pour les trois bases.

```bash
cd ~/Téléchargements/ProjectFlow_Final
./V2/setup.sh          # demande le mot de passe sudo une seule fois
./V2/test.sh           # suite complète V2
./start-all.sh         # V1 + V2 simultanément ; ./status.sh pour l'état
cd Tests/ui && node ui-crud.js 4202 8082 ../../Screenshots/V2 && node capture.js 4202 8082 ../../Screenshots/V2
```

Tant que ces commandes n'ont pas été lancées, les résultats suivants **ne sont pas établis** pour V2 : tests sur
PostgreSQL, contrôles de la base neuve, 44 scénarios, CRUD d'interface, démarrage, captures de l'application, et
fonctionnement simultané de V1 et V2. Le dossier académique annonce pour V2 les résultats d'une exécution antérieure
sur une autre machine (`Tests/V2/execution_20261223-105816_vm/` : 79/79 sur PostgreSQL, 16/16, 44/44).

## 7. Autres limitations

- Aucun dépôt Git n'existe, alors que le dossier cite les tags `v1.0`/`v2.0` et que le barème note le dépôt. C'est à faire par l'étudiant.
- La capture de la structure du code dans VS Code reste à faire à la main : elle demanderait de capturer le bureau.
- Les captures « résultats des tests » et « analyse statique » sont des rendus, sans modification, des fichiers produits par les
  scripts. Chaque image porte un bandeau qui l'indique. Ce ne sont pas des captures de terminal.
- Les champs d'identité du dossier Word restent à compléter, puis le PDF à régénérer.

## 8. Captures produites (`Screenshots/V1/`)

`00_accueil_url_racine` (formulaire affiché depuis `/`), `01_connexion`, `02_dashboard`, `03_projets`, `04_detail_projet`, `05_taches`, `06_kanban`, `07_utilisateurs_equipe`,
`08_notifications` (compte membre), `09_profil_parametres`, `10_swagger`, `10b_swagger_complet`, `11_resultats_tests_v1`,
`12_couverture_jacoco_v1`, `13_pmd_v1`, `14_cpd_duplication_v1`, `15_lizard_v1`, `16_synthese_metriques_v1`, `17_eslint_v1`,
`20_crud_formulaire_projet`, `21_crud_recherche_projet`, `22_crud_filtre_taches`, `23_crud_statut_modifie`,
`24_crud_confirmation_suppression`, `25_responsive_mobile`.
`Screenshots/V2/` : `13_pmd_v2` à `17_eslint_v2`. Les captures de l'application V2 sont à produire après le § 6.

## 9. Commandes utilisées (extrait)

```bash
./V1/setup.sh ; ./V1/test.sh ; ./V1/stop.sh ; ./V1/start.sh ; ./status.sh
./V2/test.sh --skip-postgres --skip-e2e
./quality-v1.sh Analyse_Statique ; ./quality-v2.sh   # code final, rapports copiés dans Rapports/
cd Tests/ui && node capture.js 4201 8081 ../../Screenshots/V1 && node ui-crud.js 4201 8081 ../../Screenshots/V1
soffice --headless --convert-to pdf Dossier_ProjectFlow.docx   # avec substitution Consolas → DejaVu Sans Mono
```
