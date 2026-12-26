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
