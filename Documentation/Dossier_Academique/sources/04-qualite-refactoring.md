# ÉTAPE 4 — QUALITÉ DU CODE, ANALYSE STATIQUE ET REFACTORING (CHAPITRE IV)

## 4.1. Mesure de la qualité initiale (Version v1 — Avant refactoring)

**Version analysée :** tag Git `v1.0` (branche `release/v1`), backend Java (`backend/src/main/java`, 74 fichiers) et frontend Angular (`frontend/src/app`, hors fichiers de test).

**Outils utilisés.** SonarQube n'était pas téléchargeable dans l'environnement de développement utilisé ; nous l'avons remplacé par des outils open source qui mesurent les mêmes indicateurs, lancés par un script unique (`scripts/quality-analysis.sh`) avec des règles identiques pour v1 et v2 (`backend/quality/`) :

| Outil (version) | Rôle | Indicateurs |
|---|---|---|
| lizard 1.26.2 (extension NS) | Métriques par méthode, Java et TypeScript | LOC (NLOC), complexité cyclomatique (CCN), nombre de paramètres, profondeur d'imbrication (NS) |
| multimetric (méthode Microsoft) | Indice de maintenabilité par fichier | MI = max(0, (171 − 5,2 ln V − 0,23 CC − 16,2 ln LOC) × 100 / 171) |
| PMD 7 via maven-pmd-plugin 3.26.0 | Analyse statique (règles design, bonnes pratiques, erreurs) | Code Smells : méthodes longues ou complexes, longues listes de paramètres, littéraux dans les conditions… |
| CPD (PMD) | Détection de code dupliqué | Blocs identiques de 50 jetons ou plus |
| Checkstyle (maven-checkstyle-plugin 3.6.0) | Règles de conception | Nombres magiques, longueur des méthodes, nombre de paramètres, imbrication |
| JaCoCo 0.8.13 | Couverture des tests | Lignes et branches couvertes |
| ESLint (angular-eslint 20.7) et jscpd 4 | Frontend | Avertissements du linter, duplication TypeScript |

Rapports bruts : `reports/projectflow_v1/` (`pmd.xml`, `pmd.html`, `cpd.xml`, `checkstyle-result.xml`, `lizard.csv`, `multimetric.json`, `jacoco/`, `eslint.json`, `jscpd/`) et synthèse `reports/projectflow_v1/summary.json`.

**Métriques relevées sur v1 (backend) :**

| Indicateur | Valeur v1 | Lecture |
|---|---|---|
| LOC physiques / NLOC (lizard) | 3 110 / 2 619 | 74 fichiers, 248 méthodes |
| Complexité cyclomatique moyenne / max | 1,76 / **38** (`TaskService.searchTasks`) | 5 méthodes dépassent 10 |
| Profondeur d'imbrication max | **5** (`DashboardService.getDashboard`) | 2 méthodes au-delà de 3 niveaux |
| Méthode la plus longue | **97 NLOC** (`DashboardService.getDashboard`) | 5 méthodes de plus de 40 lignes |
| Duplication (CPD) | **7,65 %** (238 lignes, 10 blocs) | 7 blocs impliquent `TaskService` |
| Indice de maintenabilité (MI) | moyen 54,5 ; pondéré par LOC 34,7 ; **min 7,3** (`TaskService.java`) | `TaskService` en zone rouge (< 10) |
| Alertes PMD / Checkstyle | **34 / 38** | dont 20 nombres magiques et 6 listes de plus de 5 paramètres |
| Frontend : avertissements ESLint / duplication jscpd | 11 / 5,68 % | libellés et listes recopiés dans 6 composants |
| Tests backend / couverture | 70 tests, 0 échec ; 91,9 % des lignes, 64,6 % des branches | |

Image : `docs/quality/lizard-v1.png` — sortie réelle de lizard sur le tag `v1.0` (seuls les préfixes de chemins sont abrégés en « …/ »).

Image : `docs/quality/pmd-rapport-v1.png` — première page du rapport `pmd.html` généré par `mvn pmd:pmd` sur `v1.0` (converti en image avec LibreOffice).

Image : `docs/quality/alertes-v1-par-regle.png` — répartition des 72 alertes PMD et Checkstyle de v1 par règle (calculée à partir de `pmd.xml` et `checkstyle-result.xml`).

**Interprétation.** La moyenne de complexité (1,76) semble bonne, mais elle est tirée vers le bas par les nombreux accesseurs des entités : les problèmes sont concentrés. `TaskService` cumule une complexité totale de 129 selon PMD, une méthode de complexité 38 et un MI de 7,3, signes d'une classe qui fait trop de choses. `DashboardService.getDashboard` combine longueur (97 lignes) et imbrication (5 niveaux). La duplication de 7,65 % vient surtout des conversions entité → DTO et de la création de notifications recopiées. Ces chiffres guident le diagnostic ci-dessous.

## 4.2. Diagnostic des Code Smells

| Code Smell identifié | Localisation (Fichier / Classe / Méthode) | Risque pour la maintenabilité | Remède de refactoring prévu |
|---|---|---|---|
| 1. Long Method | `TaskService.java` / `TaskService.searchTasks()` (l. 62-148 : 87 lignes, CC 38, imbrication 4) et `DashboardService.getDashboard()` (97 lignes, CC 26, imbrication 5) | Méthodes impossibles à comprendre d'un coup d'œil ; chaque nouveau filtre ajoute un `if` imbriqué ; tests difficiles à écrire branche par branche. Filtrage en mémoire de toutes les tâches. | Extract Method et Replace Algorithm : critères JPA `TaskSpecifications`, statistiques par requêtes `COUNT … GROUP BY` dans `TaskStatisticsService`. |
| 2. God Class (Large Class) | `TaskService.java` / classe `TaskService` (432 lignes, 13 méthodes, complexité totale 129, MI 7,3) | Une modification de la recherche, des droits ou des notifications touche la même classe ; risque de régression élevé ; classe dépendante de 6 objets. | Move Responsibility / Extract Class : `TaskQueryService`, `TaskCommandService`, `TaskWorkflowService`, `AssigneeResolver`, `TaskEventPublisher`, `TaskMapper`, `ProjectAccessPolicy`. |
| 3. Magic Numbers | `TaskService` l. 205, 259, 298, 356 (`500`, `497`) ; `priorityWeight()` (`4`, `3`…) ; `DashboardService` l. 89, 99, 103 (`7`, `100.0`, `5`) ; `ProjectService` l. 191, 249 ; `JwtService` l. 57 (`60`) ; `SecurityConfig` l. 77 (`3600L`) — 20 alertes Checkstyle | Sens des valeurs caché ; une même règle (longueur 500) recopiée en 6 endroits peut être modifiée à un endroit et oubliée ailleurs. | Replace Magic Number with Symbolic Constant : `Notification.MESSAGE_MAX_LENGTH`, `TextUtils.abbreviate`, `TaskPriority.weight()`, `DashboardProperties` (`app.dashboard.*`), `Duration.ofMinutes()`. |
| 4. Duplicated Code | CPD : 10 blocs, 238 lignes. Ex. : création de notification copiée 3 fois dans `TaskService` (l. 244-262 et 283-301) ; `canView()/canManage()` copiés entre `ProjectService` (l. 221-241) et `TaskService` (l. 381-401) ; conversion Task → DTO copiée entre `TaskService.toResponse()` et `DashboardService` | Une correction (par exemple d'une règle de droits) doit être répétée partout : risque d'incohérence de sécurité. | Extract Method / Extract Class : `ProjectAccessPolicy`, `TaskMapper`, `ProjectMapper`, `TaskEventPublisher`, `UserAccountFactory`, `AuditableEntity`, contrainte `@StrongPassword`. |
| 5. Long Parameter List | `TaskService.searchTasks()` (8 paramètres), `createTask()` et `updateTask()` (7), `TaskController.search()` (8), constructeurs de `TaskService` et `ProjectService` (6) | Appels fragiles (inversion de deux `Long` non détectée par le compilateur), signatures à modifier à chaque nouveau champ. | Introduce Parameter Object : `TaskFilter` (record lié aux paramètres de la requête) et `TaskRequest` passé tel quel ; découpage des services pour limiter les dépendances. |

## 4.3. Analyse des violations des principes SOLID

| Principe SOLID violé | Constat dans le code initial (v1) | Correction architecturale apportée (v2) |
|---|---|---|
| SRP — Single Responsibility | `TaskService` cumule recherche et filtrage, CRUD, affectation, workflow des statuts, contrôle des droits, création des notifications, journalisation et conversion en DTO : il a au moins six raisons de changer. Même constat, à moindre échelle, pour `ProjectService` et `DashboardService`. | Une classe par responsabilité : `TaskQueryService` (lecture), `TaskCommandService` (création, modification, suppression), `TaskWorkflowService` (affectation et statut), `ProjectAccessPolicy` (droits), `TaskEventPublisher` (effets de bord), `TaskMapper` (conversion), `TaskStatisticsService` (indicateurs). `ProjectService` est séparé de `ProjectMemberService`. |
| OCP — Open/Closed | Le comportement d'un statut est codé dans un `switch` de `changeStatus()` (règle « DONE réservé au responsable », date de fin) et le poids des priorités dans un autre `switch` (`priorityWeight()`). Ajouter un statut (par exemple BLOCKED) oblige à modifier ces méthodes. | Chaque valeur d'énumération porte sa règle : `TaskStatus.isCompleted()`, `requiresManagerApproval()`, `TaskPriority.weight()`, et `Task.changeStatus()` met à jour la date de fin. Un nouveau statut s'ajoute dans l'énumération sans modifier les services. Les filtres de recherche sont des `Specification` composables. |
| DIP — Dependency Inversion | `TaskService` et `ProjectService` créent eux-mêmes leur journal (`this.activityLogger = new ActivityLogger(activityRepository)`) et fabriquent les notifications directement avec `NotificationRepository` : le métier dépend d'une implémentation concrète et ne peut pas être testé sans base. | Les services dépendent d'abstractions injectées par Spring : interfaces `NotificationPublisher` et `ActivityRecorder`, implémentées par `DatabaseNotificationPublisher` et `DatabaseActivityRecorder` (`service/impl`). L'horloge (`Clock`) et les paramètres du tableau de bord sont aussi injectés. Les tests unitaires remplacent ces dépendances par des objets Mockito. |

## 4.4. Réalisation du refactoring (Extraits Avant / Après)

**Extrait 1 — Long Method et imbrication : la recherche de tâches.** Techniques : Introduce Parameter Object, Replace Algorithm, Extract Method.

Avant (v1, `TaskService.searchTasks`, extrait) :

```java
public List<TaskResponse> searchTasks(String search, String status, String priority, Long projectId,
                                      Long assigneeId, LocalDate dueFrom, LocalDate dueTo, Boolean overdue) {
    ...
    List<Task> tasks = taskRepository.findByProjectIdIn(projectIds);   // toutes les tâches en mémoire
    for (Task task : tasks) {
        if (search != null && !search.isBlank()) {
            String term = search.trim().toLowerCase(Locale.ROOT);
            if (!task.getTitle().toLowerCase(Locale.ROOT).contains(term)) {
                if (task.getDescription() == null
                        || !task.getDescription().toLowerCase(Locale.ROOT).contains(term)) {
                    continue;
                }
            }
        }
        if (statusFilter != null && task.getStatus() != statusFilter) { continue; }
        ...
        if (dueFrom != null || dueTo != null) {
            if (task.getDueDate() == null) { continue; } else { ... }
        }
        filtered.add(task);
    }
```

Après (v2, `TaskQueryService.search` et `TaskSpecifications.matching`) :

```java
public List<TaskResponse> search(TaskFilter filter) {
    List<Long> projectIds = accessPolicy.visibleProjects(accessPolicy.currentUser()).stream()
            .map(Project::getId).toList();
    if (projectIds.isEmpty()) {
        return List.of();
    }
    return taskRepository.findAll(TaskSpecifications.matching(filter, projectIds, LocalDate.now(clock)))
            .stream().sorted(DISPLAY_ORDER).map(taskMapper::toResponse).toList();
}

public static Specification<Task> matching(TaskFilter filter, Collection<Long> ids, LocalDate today) {
    List<Specification<Task>> criteria = Stream.of(
                    inProjects(ids),
                    filter.hasSearch() ? textContains(filter.search()) : null,
                    equalTo(filter.status(), STATUS),
                    equalTo(filter.priority(), "priority"),
                    equalTo(filter.projectId(), PROJECT, ID),
                    equalTo(filter.assigneeId(), "assignee", ID),
                    dueOnOrAfter(filter.dueFrom()),
                    dueOnOrBefore(filter.dueTo()),
                    filter.onlyOverdue() ? overdue(today) : null)
            .filter(Objects::nonNull).toList();
    return Specification.allOf(criteria);
}
```

Justification : les huit paramètres deviennent un seul objet `TaskFilter` ; le filtrage se fait en SQL (une seule requête, avec `@EntityGraph` pour charger projet et affecté) au lieu de boucles imbriquées en mémoire ; chaque critère est une petite fonction testable. La complexité de la méthode passe de 38 à moins de 5.

**Extrait 2 — OCP, Guard Clauses et duplication : le changement de statut.** Techniques : Replace Conditional with Polymorphism (énumération), Move Responsibility, Guard Clauses.

Avant (v1, `TaskService.changeStatus`, extrait) :

```java
switch (newStatus) {
    case TODO:
        task.setCompletedAt(null);
        break;
    case IN_PROGRESS:
        task.setCompletedAt(null);
        break;
    case REVIEW:
        task.setCompletedAt(null);
        break;
    case DONE:
        if (!manager) {
            throw new ForbiddenOperationException("Seul le responsable du projet peut valider ...");
        }
        task.setCompletedAt(LocalDateTime.now());
        break;
    default:
        throw new BusinessRuleException("Statut inconnu");
}
task.setStatus(newStatus);
if (!manager && project.getOwner() != null && !project.getOwner().getId().equals(user.getId())) {
    Notification notification = new Notification();          // bloc recopié 3 fois dans la classe
    notification.setRecipient(project.getOwner());
    ...
    notification.setMessage(message.length() > 500 ? message.substring(0, 497) + "..." : message);
    notificationRepository.save(notification);
}
```

Après (v2, `TaskStatus`, `Task`, `TaskWorkflowService.changeStatus`) :

```java
public enum TaskStatus {
    TODO(false), IN_PROGRESS(false), REVIEW(false), DONE(true);
    ...
    public boolean requiresManagerApproval() { return completed; }
}

// Task (entité) : la règle de la date de fin est portée par l'objet métier
public void changeStatus(TaskStatus newStatus) {
    this.status = newStatus;
    this.completedAt = newStatus.isCompleted() ? LocalDateTime.now() : null;
}

public TaskResponse changeStatus(Long id, TaskStatus newStatus) {
    Task task = findTask(id);
    User actor = accessPolicy.currentUser();
    accessPolicy.requireStatusParticipant(actor, task);          // guard clause
    if (task.getProject().isArchived()) {
        throw new BusinessRuleException("Le projet est archivé"); // guard clause
    }
    TaskStatus previous = task.getStatus();
    if (previous == newStatus) {
        return taskMapper.toResponse(task);
    }
    accessPolicy.requireApproval(actor, task, newStatus);
    task.changeStatus(newStatus);
    events.statusChanged(task, previous, actor, accessPolicy.canManage(actor, task.getProject()));
    return taskMapper.toResponse(task);
}
```

Justification : le `switch` à branches identiques disparaît ; la règle « DONE réservé au responsable » est déclarée sur l'énumération (ajouter un statut ne modifie plus le service) ; les vérifications sont des clauses de garde en tête de méthode ; la notification est construite à un seul endroit (`TaskEventPublisher`), avec la constante `Notification.MESSAGE_MAX_LENGTH` au lieu de `500`/`497`.

**Extrait 3 — DIP et injection de dépendances : journal et notifications.**

Avant (v1, `TaskService` et `ProjectService`) :

```java
public TaskService(TaskRepository taskRepository, ProjectRepository projectRepository,
                   UserRepository userRepository, NotificationRepository notificationRepository,
                   ActivityRepository activityRepository, CurrentUserService currentUserService) {
    ...
    this.activityLogger = new ActivityLogger(activityRepository);   // dépendance concrète créée ici
}
```

Après (v2, abstractions injectées) :

```java
public interface NotificationPublisher {
    void publish(User recipient, NotificationType type, String message, Long taskId);
}

@Component
public class TaskEventPublisher {
    private final NotificationPublisher notifications;   // interface
    private final ActivityRecorder activities;           // interface

    public TaskEventPublisher(NotificationPublisher notifications, ActivityRecorder activities) { ... }
}

public TaskWorkflowService(TaskRepository taskRepository, ProjectAccessPolicy accessPolicy,
                           AssigneeResolver assigneeResolver, TaskEventPublisher events, TaskMapper taskMapper)
```

Justification : le code métier ne connaît plus la façon dont une notification est stockée ; une implémentation par e-mail ou WebSocket (évolution future prévue au 1.3) pourra être ajoutée sans modifier les services. Les tests unitaires (`TaskWorkflowServiceTest`, `TaskCommandServiceTest`) vérifient les notifications avec des objets simulés, sans base de données.

Image : `docs/uml/architecture-v1-v2.png` — vue d'ensemble des services avant et après refactoring.

Image : `docs/uml/sequence-assign-task-v2.png` — scénario « Affecter une tâche » (2.5) après refactoring : les droits, la résolution de l'affecté et les notifications sont délégués.

**Préservation du comportement.** Les 49 tests d'intégration (API complète : authentification, droits, projets, tâches, tableau de bord) sont identiques en v1 et v2 et passent sur les deux versions, sur H2 et sur PostgreSQL. En complément, les 44 mêmes scénarios métier de bout en bout (`tests/scenarios/api_scenarios.py`, exécutés contre l'application démarrée sur une base PostgreSQL neuve) réussissent 44 sur 44 sur les deux versions (exécution du 23/12/2026). Les tests unitaires des services ont été réécrits pour la nouvelle découpe (79 tests en v2 contre 70 en v1).

## 4.5. Nouvelle analyse statique et bilan comparatif (Avant vs Après)

Mêmes outils, mêmes règles et même script sur le tag `v2.0` : rapports dans `reports/projectflow_v2/`, synthèse `reports/projectflow_v2/summary.json`.

| Métrique / Indicateur de qualité | Avant refactoring (v1) | Après refactoring (v2) | Évolution & Interprétation |
|---|---|---|---|
| Lignes de code (LOC) | 3 110 LOC physiques ; 2 619 NLOC ; 74 fichiers ; 248 méthodes ; 5,4 NLOC par méthode | 3 632 LOC physiques ; 2 904 NLOC ; 99 fichiers ; 321 méthodes ; 4,1 NLOC par méthode | +11 % de NLOC : l'extraction de classes ajoute des déclarations, constructeurs et imports. Le code contenu dans les méthodes diminue en revanche de 1 347 à 1 316 NLOC (−2 %). Le volume total augmente légèrement, mais les unités sont plus petites (−24 % de lignes par méthode) et la plus longue méthode passe de 97 à 21 lignes. |
| Complexité cyclomatique max / moyenne (CC) | 38 / 1,76 ; 5 méthodes > 10 | 4 / 1,31 ; 0 méthode > 10 | Forte baisse du maximum (−89 %) : plus aucune méthode n'est difficile à tester. L'exigence EX-NF04 (CC ≤ 10) est respectée. |
| Profondeur d'imbrication maximale | 5 (`DashboardService.getDashboard`) | 2 | Les clauses de garde et les requêtes d'agrégation suppriment les `if` imbriqués. |
| Taux de duplication du code (%) | Backend 7,65 % (10 blocs, 238 lignes) ; frontend 5,68 % | Backend 0,33 % (1 bloc de 6 lignes) ; frontend 1,98 % | Duplication divisée par 23 côté backend. Le bloc restant concerne les annotations de validation du nom et de l'email dans deux DTO, laissé volontairement (deux contrats d'API distincts). Seuil EX-NF04 (< 3 %) respecté. |
| Indice de Maintenabilité (MI) | Min 7,3 (`TaskService`, zone rouge) ; pondéré par LOC 34,7 ; moyen 54,5 | Min 29,7 (`TaskCommandService`) ; pondéré par LOC 42,7 ; moyen 53,2 | Plus aucun fichier sous 20 (zone verte Microsoft). La moyenne simple baisse légèrement (−1,3) car de nombreux petits fichiers d'une vingtaine de lignes (interfaces, mappers) obtiennent un MI moyen ; la moyenne pondérée par la taille, plus représentative, progresse de 23 %. |
| Nombre de Code Smells / Alertes linter | PMD 34, Checkstyle 38, ESLint 11 (total 83) | PMD 0, Checkstyle 0, ESLint 0 | Toutes les alertes ont été traitées par refactoring, sans désactiver de règle. |

Image : `docs/quality/lizard-v2.png` — sortie réelle de lizard sur le tag `v2.0` : plus aucune méthode au-delà des seuils.

Image : `docs/quality/pmd-rapport-v2.png` — rapport `pmd.html` de `v2.0` : aucune alerte.

Image : `docs/quality/comparaison-v1-v2.png` — comparaison des principaux indicateurs v1 / v2 (valeurs issues des fichiers `summary.json`).

Image : `docs/quality/maintenabilite-par-fichier.png` — indice de maintenabilité des fichiers les plus faibles, v1 et v2 (multimetric).

Indicateurs complémentaires : couverture JaCoCo de 91,9 % à 96,3 % des lignes et de 64,6 % à 78,8 % des branches ; tests backend 70 → 79, tous réussis ; tests frontend 22 → 24, tous réussis ; performance de la recherche (EX-NF01, 1 000 tâches, 210 requêtes) : p95 de 20,5 ms en v1 et 22,3 ms en v2, soit un écart négligeable bien en dessous du seuil de 2 s.

**Conclusion.** Le refactoring n'a pas réduit la taille du code ; il l'a réorganisée. En contrepartie d'environ 11 % de lignes supplémentaires, la v2 n'a plus de classe en zone rouge, plus de méthode complexe ni de duplication significative, et chaque responsabilité (droits, recherche, notifications, statistiques) a désormais un emplacement unique. Les évolutions prévues au chapitre I (notifications par e-mail, nouveaux filtres, nouveaux statuts) se font par ajout de classes ou de valeurs d'énumération, sans modifier le code existant. La suite de tests d'intégration commune aux deux versions montre que ce gain de maintenabilité a été obtenu sans régression fonctionnelle.

*Note sur les preuves : les images ci-dessus sont produites à partir des rapports réellement générés (sorties texte de lizard, rapports HTML de PMD convertis en image, graphiques calculés à partir des fichiers XML et JSON). Les rapports complets (PMD, CPD, Checkstyle, JaCoCo) sont dans `reports/`. SonarQube n'a pas été exécuté ; une analyse optionnelle peut être lancée avec la commande indiquée dans le README.*
