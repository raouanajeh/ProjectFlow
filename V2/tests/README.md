# Tests de ProjectFlow V2

`./test-v2.sh` exécute tous les tests ci-dessous et écrit un rapport dans `test-results/<date>/RESULTATS.md`.

## Backend : 79 tests JUnit 5 (`backend/src/test/java/tn/essat/projectflow/`)

Exécutés deux fois par `./test-v2.sh` : sur H2 en mode PostgreSQL, puis sur une vraie base PostgreSQL
(`projectflow_v2_test`, migrations Flyway incluses). Les repositories sont surtout exercés par les tests
d'intégration, qui passent par toute la chaîne contrôleur → service → repository → base.

| Catégorie | Fichier | Tests |
|---|---|---|
| Contrôleur REST (MockMvc, couche web isolée) | `controller/TaskControllerWebMvcTest.java` | 7 |
| Intégration (API complète + base, MockMvc) | `integration/AuthIntegrationTest.java` | 9 |
| Intégration (API complète + base, MockMvc) | `integration/DashboardAndNotificationIntegrationTest.java` | 3 |
| Intégration (API complète + base, MockMvc) | `integration/ProjectIntegrationTest.java` | 11 |
| Intégration (API complète + base, MockMvc) | `integration/TaskIntegrationTest.java` | 16 |
| Intégration (API complète + base, MockMvc) | `integration/UserAdminIntegrationTest.java` | 10 |
| Repository (Spring Data JPA, @DataJpaTest) | `repository/ProjectRepositoryTest.java` | 1 |
| Sécurité (JWT, droits d'accès) | `security/JwtServiceTest.java` | 4 |
| Sécurité (JWT, droits d'accès) | `security/ProjectAccessPolicyTest.java` | 3 |
| Services (unitaires, Mockito) | `service/TaskCommandServiceTest.java` | 4 |
| Services (unitaires, Mockito) | `service/TaskWorkflowServiceTest.java` | 8 |
| Validation (contraintes personnalisées) | `validation/DateRangeValidatorTest.java` | 3 |

## Frontend : 24 tests Jest (`frontend/src/**/*.spec.ts`)

| Catégorie | Fichier | Tests |
|---|---|---|
| Navigation (gardes de routes : authentification, invité, rôle) | `src/app/core/guards/guards.spec.ts` | 4 |
| Service HTTP (ajout du jeton JWT) | `src/app/core/interceptors/auth.interceptor.spec.ts` | 2 |
| Service (connexion, session) | `src/app/core/services/auth.service.spec.ts` | 3 |
| Composant et formulaire de connexion | `src/app/features/auth/login/login.component.spec.ts` | 3 |
| Composant et formulaire d'inscription | `src/app/features/auth/register/register.component.spec.ts` | 2 |
| Composant Kanban (déplacement, refus de DONE) | `src/app/features/kanban/kanban-board.component.spec.ts` | 4 |
| Pipes d'affichage des libellés | `src/app/shared/pipes/label.pipes.spec.ts` | 2 |
| Validateurs de formulaires | `src/app/shared/utils/validators.spec.ts` | 4 |

## Base de données : `tests/database/verify-database.sh`

16 vérifications sur une base neuve migrée par Flyway : connexion, historique des migrations, 6 tables, 10 clés
étrangères, contraintes CHECK et d'unicité, règles ON DELETE, hachage BCrypt des mots de passe, et refus effectif
des données invalides (dans des transactions annulées).

```bash
tests/database/verify-database.sh projectflow_v2_e2e
```

## Scénarios métier de bout en bout : `tests/scenarios/api_scenarios.py`

44 scénarios exécutés contre l'API démarrée (authentification, comptes, projets, membres, tâches, affectation,
Kanban, notifications, recherche et filtres, tableau de bord, archivage, administration, suppression).
Le fichier est identique dans la V1 et la V2 : c'est le test de non-régression du refactoring.

```bash
python3 tests/scenarios/api_scenarios.py http://localhost:8082/api resultats.json
```
