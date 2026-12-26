# Rapport ProjectFlow V1

Toutes les valeurs ci-dessous proviennent des fichiers de ce dossier, produits par `./test-v1.sh` et `./quality-v1.sh`.

## Tests exécutés

Exécution du 23/12/2026 à 10:59 sur vm, Java 21.0.13.1, Node v22.24.0.

| Étape | Résultat | Détail |
|---|---|---|
| Backend (H2) | OK | 70 tests, 0 échecs, 0 erreurs, 0 ignorés ; couverture lignes 91.9 %, branches 64.6 % |
| Backend (PostgreSQL) | OK | 70 tests, 0 échecs, 0 erreurs, 0 ignorés |
| Frontend (Jest) | OK | 22 passed, 22 total ; couverture lignes 25.62 % |
| Frontend (ESLint) | OK | 11 avertissement(s) |
| Frontend (build production) | OK | voir frontend-build.log |
| Base de données (Flyway, contraintes) | OK | Vérifications base de données réussies : 16/16 |
| Scénarios métier (API) | OK | Scénarios réussis : 44/44 |

Journaux et rapports détaillés : dossier `20261223-105816`.

## Scénarios métier (44/44)

| ID | Scénario | Résultat |
|---|---|---|
| S01 | L'API répond et son état de santé est UP | OK |
| S02 | Une route protégée sans jeton est refusée | OK |
| S03 | Une connexion avec un mauvais mot de passe est refusée | OK |
| S04 | L'administrateur de démonstration se connecte (JWT) | OK |
| S05 | L'inscription publique crée un compte TEAM_MEMBER | OK |
| S06 | Un mot de passe faible est refusé avec le champ en erreur | OK |
| S07 | L'administrateur crée un responsable de projet | OK |
| S08 | L'administrateur crée un second membre | OK |
| S09 | Un membre d'équipe ne peut pas créer de projet | OK |
| S10 | Une date limite antérieure à la date de début est refusée | OK |
| S11 | Le responsable crée un projet | OK |
| S12 | Le responsable ajoute un membre au projet | OK |
| S13 | Ajouter deux fois le même membre est un conflit | OK |
| S14 | Le membre ajouté voit le projet | OK |
| S15 | Un utilisateur non membre ne voit pas le projet | OK |
| S16 | Une échéance après la date limite du projet est refusée | OK |
| S17 | Une tâche sans titre est refusée | OK |
| S18 | Le responsable crée une tâche (statut TODO par défaut) | OK |
| S19 | Le responsable crée une tâche dont l'échéance est passée | OK |
| S20 | Affecter une tâche à un non-membre est refusé | OK |
| S21 | Affecter une tâche à un membre du projet | OK |
| S22 | Le membre affecté reçoit une notification TASK_ASSIGNED | OK |
| S23 | Kanban : le membre passe sa tâche en IN_PROGRESS | OK |
| S24 | Kanban : le membre passe sa tâche en REVIEW | OK |
| S25 | Kanban : le membre ne peut pas valider (DONE) | OK |
| S26 | Kanban : le responsable valide la tâche (DONE) | OK |
| S27 | Le responsable est notifié des changements de statut | OK |
| S28 | Recherche par mot-clé du titre, insensible à la casse | OK |
| S29 | Filtres combinés statut + priorité + projet | OK |
| S30 | Filtre par membre affecté | OK |
| S31 | Filtre des tâches en retard | OK |
| S32 | Filtre par intervalle d'échéance | OK |
| S33 | Une valeur de filtre invalide renvoie 400 | OK |
| S34 | Tableau de bord : compteurs du projet du responsable | OK |
| S35 | Modifier une tâche | OK |
| S36 | Archiver le projet | OK |
| S37 | Un projet archivé refuse les nouvelles tâches | OK |
| S38 | Un responsable ne peut pas changer les rôles | OK |
| S39 | L'administrateur change un rôle | OK |
| S40 | L'administrateur désactive un compte | OK |
| S41 | Un compte désactivé ne peut plus se connecter | OK |
| S42 | Supprimer une tâche | OK |
| S43 | Supprimer le projet | OK |
| S44 | Le projet supprimé n'existe plus | OK |

## Base de données (16/16)

| ID | Vérification | Résultat |
|---|---|---|
| D01 | Connexion PostgreSQL à la base projectflow_v1_e2e | OK |
| D02 | Aucune migration Flyway en échec | OK |
| D03 | Migration V1 (schéma) appliquée | OK |
| D04 | Les 6 tables métier existent | OK |
| D05 | Les 10 clés étrangères (relations entre entités) existent | OK |
| D06 | Les 5 contraintes CHECK (rôles, statuts, priorités, dates) existent | OK |
| D07 | Les contraintes d'unicité (email, membre par projet) existent | OK |
| D08 | Supprimer un projet supprime ses tâches (ON DELETE CASCADE) | OK |
| D09 | Supprimer un utilisateur désaffecte ses tâches (ON DELETE SET NULL) | OK |
| D10 | Données de démonstration présentes (administrateur et projets du profil dev) | OK |
| D11 | Tous les mots de passe sont des hachages BCrypt | OK |
| D12 | Une date limite antérieure au début est refusée par la base | OK |
| D13 | Un statut de tâche inconnu est refusé par la base | OK |
| D14 | Un email en double est refusé par la base | OK |
| D15 | Un rôle inconnu est refusé par la base | OK |
| D16 | Une tâche sur un projet inexistant est refusée | OK |

## Analyse statique (backend)

- Méthode la plus complexe : `TaskService::searchTasks` (CC 38)
- Imbrication maximale : `DashboardService::getDashboard` (5)
- Méthode la plus longue : `DashboardService::getDashboard` (97 NLOC)
- Fichier le moins maintenable : `TaskService.java` (MI 7,32)
- Alertes PMD par règle : {"CyclomaticComplexity": 7, "NPathComplexity": 5, "ExcessiveParameterList": 4, "NcssCount": 4, "CognitiveComplexity": 4, "SimplifyBooleanReturns": 4, "CollapsibleIfStatements": 3, "AvoidLiteralsInIfCondition": 1, "ExcessiveImports": 1, "AvoidDuplicateLiterals": 1}
- Alertes Checkstyle par règle : {"MagicNumber": 20, "ParameterNumber": 6, "CyclomaticComplexity": 5, "MethodLength": 5, "FileLength": 1, "ReturnCount": 1}

Rapports bruts : `analyse_statique/backend/` (pmd.html, cpd.html, checkstyle-result.xml, lizard.txt, multimetric.json, jacoco/) et `analyse_statique/frontend/`.

## Performance (EX-NF01)

requêtes=210 moyenne=14.7 ms médiane=14.4 ms p95=20.5 ms max=27.5 ms sous 2 s=100.0 %

Mesure du 20/12/2026 : 210 requêtes GET /api/tasks sur 1 012 tâches (scripts/perf-test.sh).
