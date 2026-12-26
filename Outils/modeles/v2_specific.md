## Refactoring appliqué par rapport à la V1

| Technique | Résultat dans la V2 |
|---|---|
| Extract Class / Separation of Concerns | `TaskService` découpé en `TaskQueryService`, `TaskCommandService`, `TaskWorkflowService`, `AssigneeResolver`, `TaskEventPublisher`, `TaskMapper`, `ProjectAccessPolicy`, `TaskStatisticsService` |
| Introduce Parameter Object | `TaskFilter` remplace les 8 paramètres de la recherche |
| Replace Algorithm / Extract Method | filtres en base avec `TaskSpecifications`, statistiques par requêtes d'agrégation |
| Replace Conditional with Polymorphism | règles portées par les énumérations (`TaskStatus.requiresManagerApproval()`, `TaskPriority.weight()`) et `Task.changeStatus()` |
| Replace Magic Number with Symbolic Constant | `Notification.MESSAGE_MAX_LENGTH`, `DashboardProperties`, `Duration.ofMinutes()` |
| Dependency Injection (DIP) | interfaces `NotificationPublisher` et `ActivityRecorder` injectées ; `Clock` injectée |

Les fonctionnalités sont les mêmes que dans la V1 : les 49 tests d'intégration de l'API et les 44 scénarios
de `tests/scenarios/` sont identiques dans les deux versions et réussissent sur les deux.
