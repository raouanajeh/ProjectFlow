# ANNEXES — COHÉRENCE GLOBALE ET TRAÇABILITÉ

## Annexe A — Matrice de traçabilité (exigences → User Stories → conception → code v2 → tests)

| Exigence | User Story | Cas d'utilisation | Code (v2) | Tests automatisés |
|---|---|---|---|---|
| EX-F01 Gestion des projets | US-02 | Créer / modifier un projet ; Archiver / supprimer | `ProjectController`, `ProjectService`, `ProjectRequest` + `@ValidDateRange` | `ProjectIntegrationTest` (managerCreatesProject, teamMemberCannotCreateProject, deadlineBeforeStartDateIsRejected), `DateRangeValidatorTest` |
| EX-F02 Gestion des tâches | US-03 | Créer / modifier / supprimer une tâche | `TaskController`, `TaskCommandService`, `TaskRequest` | `TaskIntegrationTest` (managerCreatesTaskWithDefaults, titleIsMandatory, dueDateAfterProjectDeadlineIsRejected, deleteTask), `TaskCommandServiceTest` |
| EX-F03 Affectation & Suivi | US-03, US-04 | Affecter une tâche (include vérifier l'appartenance, extend notifier) ; Changer le statut / Valider | `TaskWorkflowService`, `AssigneeResolver`, `ProjectAccessPolicy`, `TaskEventPublisher`, `TaskStatus`, Kanban Angular | `TaskIntegrationTest` (assigningToNonMemberIsRejected, assigningTaskNotifiesTheMember, assigneeMovesTaskUpToReviewButNotDone), `TaskWorkflowServiceTest`, `ProjectAccessPolicyTest`, `kanban-board.component.spec.ts` |
| EX-F04 Recherche & Archivage | US-06 | Rechercher et filtrer ; Filtrer par échéance | `TaskQueryService`, `TaskFilter`, `TaskSpecifications`, `TaskFiltersComponent` | `TaskIntegrationTest` (searchFiltersCombine, invalidFilterValueIsBadRequest, archivedProjectRefusesNewTasks), `ProjectIntegrationTest` (archiveThenSecondArchiveIsRejected) |
| EX-F05 Tableau de bord | US-05 | Consulter le tableau de bord | `DashboardService`, `TaskStatisticsService`, `DashboardComponent` (Chart.js) | `DashboardAndNotificationIntegrationTest` |
| EX-F06 Comptes & Rôles | US-01, US-07 | S'inscrire, Se connecter ; Gérer les comptes | `AuthService`, `UserService`, `UserAccountFactory`, `SecurityConfig`, `TeamListComponent` | `AuthIntegrationTest`, `UserAdminIntegrationTest` |
| EX-NF01 Performance | US-06 | — | Requêtes JPA filtrées en base, `@EntityGraph` | `scripts/perf-test.sh` (mesure ci-dessous) |
| EX-NF02 Sécurité / Droits | toutes | S'authentifier (JWT) | `JwtService`, `JwtAuthenticationFilter`, BCrypt, `ProjectAccessPolicy`, `@StrongPassword` | `JwtServiceTest`, `AuthIntegrationTest`, tests 403 de toutes les classes d'intégration |
| EX-NF03 Ergonomie / Fiabilité | toutes | — | `GlobalExceptionHandler`, `ApiError`, formulaires réactifs Angular, `LoadingStateComponent`, `EmptyStateComponent` | `TaskControllerWebMvcTest`, `login.component.spec.ts`, `register.component.spec.ts`, `validators.spec.ts` |
| EX-NF04 Maintenabilité | — | — | Architecture en couches, découpage v2 | `scripts/quality-analysis.sh` (chapitre IV) |

## Annexe B — Vérification des exigences non fonctionnelles

| Exigence | Méthode de vérification | Résultat mesuré | Statut |
|---|---|---|---|
| EX-NF01 | 210 requêtes GET /api/tasks (7 combinaisons de filtres) sur PostgreSQL 16 avec 1 012 tâches et 23 projets (`scripts/perf-dataset.sql`, `scripts/perf-test.sh`) | v1 : p95 = 20,5 ms, 100 % sous 2 s ; v2 : p95 = 22,3 ms, 100 % sous 2 s (`reports/projectflow_v*/perf-ex-nf01.txt`) | Respectée |
| EX-NF02 | Tests d'intégration et scénarios S02, S03, S09, S15, S25, S38, S41 : accès sans jeton (401), jeton invalide (401), actions hors rôle (403), compte désactivé (401), mot de passe faible (400) | Tous les tests concernés réussissent en v1 et v2 | Respectée |
| EX-NF03 | Tests : erreurs de validation au format JSON avec champs en erreur, valeur de filtre invalide → « Valeur invalide » sans trace technique ; tests Angular des formulaires | Tests réussis. Les états de chargement, vide et erreur sont présents dans chaque liste (revue du code) ; leur rendu visuel reste à vérifier par captures d'écran | Respectée (rendu visuel à capturer) |
| EX-NF04 | lizard et CPD sur v2 | CC max = 4 ; duplication CPD = 0,33 % | Respectée |

## Annexe C — Dépôt Git, versions et livrables

| Référence | Description |
|---|---|
| `v1.0` (tag) et `release/v1` (branche) | Version initiale fonctionnelle avant refactoring |
| `refactor/v2` (branche) | Travail de refactoring |
| `v2.0` (tag) et `main` | Version refactorée, fusionnée dans `main` |

Lien du dépôt distant : **[à compléter]**.

Les deux versions sont aussi livrées comme deux projets indépendants, exportés des tags `v1.0` et `v2.0`, qui peuvent tourner en même temps :

| Projet | API | Application Angular | Base PostgreSQL | Scripts |
|---|---|---|---|---|
| `ProjectFlow_V1/` | port 8081 | port 4201 | `projectflow_v1` | `start-v1.sh`, `stop-v1.sh`, `test-v1.sh`, `quality-v1.sh` |
| `ProjectFlow_V2/` | port 8082 | port 4202 | `projectflow_v2` | `start-v2.sh`, `stop-v2.sh`, `test-v2.sh`, `quality-v2.sh` |

Résultats de `./test-v1.sh` et `./test-v2.sh` (exécutés le 23/12/2026) :

| Étape | V1 | V2 |
|---|---|---|
| Tests backend sur H2 (unitaires, web, sécurité, validation, repository, intégration) | 70 tests, 0 échec | 79 tests, 0 échec |
| Mêmes tests backend sur PostgreSQL 16 | 70 tests, 0 échec | 79 tests, 0 échec |
| Couverture backend (JaCoCo, lignes / branches) | 91,9 % / 64,6 % | 96,3 % / 78,8 % |
| Tests frontend (Jest) | 22 tests, 0 échec | 24 tests, 0 échec |
| ESLint / build de production Angular | 0 erreur, 11 avertissements / OK | 0 erreur, 0 avertissement / OK |
| Base neuve : migrations Flyway, tables, relations, contraintes | 16 vérifications sur 16 | 16 vérifications sur 16 |
| Scénarios métier de bout en bout (mêmes 44 scénarios) | 44 sur 44 | 44 sur 44 |

L'analyse statique relancée le 23/12/2026 avec `./quality-v1.sh` et `./quality-v2.sh` donne exactement les mêmes valeurs que celles du chapitre IV.
