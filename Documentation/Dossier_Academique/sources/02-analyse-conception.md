# ÉTAPE 2 — ANALYSE DES BESOINS ET CONCEPTION INITIALE (CHAPITRE II)

## 2.1. Cahier des charges : Spécification des exigences

| ID | Type (F / NF) | Catégorie | Énoncé précis et vérifiable de l'exigence |
|---|---|---|---|
| EX-F01 | Fonctionnelle | Gestion des projets | Le système doit permettre à un responsable de projet (ou à un administrateur) de créer un projet en renseignant un nom obligatoire (120 caractères maximum), une description facultative (2 000 caractères maximum), une date de début et une date limite obligatoires. Une date limite antérieure à la date de début est refusée (HTTP 400). Un membre d'équipe qui tente de créer un projet reçoit un refus (HTTP 403). |
| EX-F02 | Fonctionnelle | Gestion des tâches | Le système doit permettre au responsable du projet de créer, modifier et supprimer une tâche avec un titre obligatoire (150 caractères maximum), une description facultative, une priorité parmi {LOW, MEDIUM, HIGH, URGENT} (MEDIUM par défaut), un statut parmi {TODO, IN_PROGRESS, REVIEW, DONE} (TODO par défaut) et une échéance facultative qui ne peut pas dépasser la date limite du projet. |
| EX-F03 | Fonctionnelle | Affectation & Suivi | Une tâche ne peut être affectée qu'à un compte actif membre du projet ou à son responsable ; l'affecté reçoit une notification « TASK_ASSIGNED ». Le membre affecté peut passer sa tâche en TODO, IN_PROGRESS ou REVIEW ; seul le responsable peut la passer en DONE (sinon HTTP 403). La progression d'un projet est égale au pourcentage de ses tâches DONE, arrondi à l'entier. |
| EX-F04 | Fonctionnelle | Recherche & Archivage | Le système doit permettre de rechercher les tâches visibles par mot-clé dans le titre ou la description (insensible à la casse) et de combiner les filtres statut, priorité, projet, membre affecté, intervalle d'échéance et « en retard ». Un projet archivé n'accepte plus de nouvelle tâche ni de changement de statut. |
| EX-F05 | Fonctionnelle | Tableau de bord | Le tableau de bord affiche, pour les projets visibles de l'utilisateur : nombre de projets, projets actifs, nombre de tâches, tâches terminées, tâches en retard (échéance passée et statut différent de DONE), progression globale (%), répartition des tâches par statut et par priorité, les 10 dernières activités et les tâches dont l'échéance tombe dans les 7 prochains jours. |
| EX-F06 | Fonctionnelle | Comptes & Rôles | L'administrateur peut créer un compte avec l'un des rôles ADMIN, PROJECT_MANAGER ou TEAM_MEMBER, changer le rôle d'un autre utilisateur et désactiver un compte ; un compte désactivé ne peut plus se connecter (HTTP 401). L'inscription publique crée toujours un compte TEAM_MEMBER. |
| EX-NF01 | Non Fonctionnelle | Performance | 95 % des requêtes de recherche ou de filtrage de tâches (GET /api/tasks) doivent s'exécuter en moins de 2 secondes côté serveur, sur un jeu de données de 1 000 tâches et 20 projets. |
| EX-NF02 | Non Fonctionnelle | Sécurité / Droits | Les mots de passe sont stockés uniquement sous forme de hachage BCrypt et doivent contenir au moins 8 caractères dont une lettre et un chiffre. Toute route /api, hors connexion et inscription, exige un jeton JWT valide (sinon HTTP 401) ; le jeton expire après 480 minutes ; une action non autorisée par le rôle ou l'appartenance au projet renvoie HTTP 403. |
| EX-NF03 | Non Fonctionnelle | Ergonomie / Fiabilité | Chaque formulaire signale les champs invalides avant l'envoi ; l'API valide à nouveau les données et renvoie toute erreur au format JSON (statut, message, champs en erreur) avec un code 400, 401, 403, 404 ou 409, sans trace technique. Chaque liste présente un état de chargement, un état vide et un état d'erreur avec possibilité de réessayer. |
| EX-NF04 | Non Fonctionnelle | Maintenabilité | Le code backend est organisé en couches (controller, service, repository, entity, dto, mapper, security, exception, config, validation). En version v2, aucune méthode ne dépasse une complexité cyclomatique de 10 (mesure lizard) et le taux de lignes dupliquées détecté par CPD (blocs de 50 jetons ou plus) est inférieur à 3 % (seuil de la « quality gate » par défaut de SonarQube). |

## 2.2. Product Backlog et critères d'acceptation

| ID US | User Story (Rôle / Action / Bénéfice) | Critères d'acceptation (Conditions de validation) |
|---|---|---|
| US-01 | En tant qu'utilisateur, je veux créer un compte et me connecter avec mon email et mon mot de passe, afin d'accéder de façon sécurisée aux projets qui me concernent. | • Un mot de passe de moins de 8 caractères ou sans chiffre est refusé avec un message explicite.<br>• Une connexion avec un mauvais mot de passe ou un compte désactivé est refusée.<br>• Après connexion, j'arrive sur le tableau de bord et les pages protégées sont inaccessibles sans être connecté. |
| US-02 | En tant que responsable de projet, je veux créer un projet avec ses dates et y ajouter des membres, afin d'organiser le travail de mon équipe. | • Le projet est créé avec un nom, une date de début et une date limite ; une date limite antérieure au début est refusée.<br>• Je ne peux ajouter qu'un compte actif, et une seule fois.<br>• Un membre ajouté voit le projet dans sa liste, un utilisateur non membre ne le voit pas. |
| US-03 | En tant que responsable de projet, je veux créer des tâches avec une priorité et une échéance et les affecter à un membre, afin de répartir clairement le travail. | • Une tâche sans titre ou dont l'échéance dépasse la date limite du projet est refusée.<br>• La liste des personnes affectables ne contient que les membres du projet et son responsable.<br>• Le membre affecté reçoit une notification indiquant la tâche et le projet. |
| US-04 | En tant que membre d'équipe, je veux faire avancer mes tâches sur un tableau Kanban, afin de montrer l'état réel de mon travail. | • Déplacer une carte vers une autre colonne enregistre le nouveau statut.<br>• Je ne peux déplacer que les tâches qui me sont affectées.<br>• Le passage en « Terminée » m'est refusé avec un message et la carte revient à sa place ; le responsable, lui, peut valider. |
| US-05 | En tant que responsable de projet, je veux consulter un tableau de bord de mes projets, afin de détecter rapidement les retards et l'avancement global. | • Les compteurs (projets, tâches, terminées, en retard) correspondent aux données de mes projets.<br>• La répartition des tâches par statut et par priorité est affichée sous forme de graphiques.<br>• Les tâches à échéance dans les 7 jours et les activités récentes sont listées. |
| US-06 | En tant que membre d'équipe, je veux rechercher et filtrer les tâches, afin de retrouver rapidement celles qui m'intéressent. | • La recherche par mot-clé du titre ne tient pas compte des majuscules.<br>• Les filtres statut, priorité, projet, membre et échéance se combinent.<br>• Si aucun résultat ne correspond, un message « Aucune tâche » est affiché. |
| US-07 | En tant qu'administrateur, je veux créer des comptes et attribuer les rôles, afin de contrôler qui peut gérer les projets. | • Je crée un compte en choisissant son rôle.<br>• Je ne peux pas modifier mon propre rôle ni désactiver mon propre compte.<br>• Un compte désactivé ne peut plus se connecter. |

## 2.3. Diagramme de cas d'utilisation initial

Image : `docs/uml/use-case.png` — source : `docs/uml/use-case.puml`.

**Justification des acteurs et relations.**
- Le **Visiteur** (non connecté) peut seulement s'inscrire et se connecter.
- **Utilisateur authentifié** est un acteur abstrait qui regroupe ce que tout compte connecté peut faire : tableau de bord, projets, recherche, Kanban, notifications, profil. **Membre d'équipe** et **Responsable de projet** en héritent.
- L'**Administrateur** hérite du Responsable de projet : il dispose des mêmes droits sur tous les projets, et gère en plus les comptes.
- « Se connecter », « Consulter le tableau de bord » et « Consulter le Kanban » **incluent** « S'authentifier (JWT) » : chaque appel est vérifié par le filtre JWT.
- « Affecter une tâche » **inclut** « Vérifier l'appartenance au projet » (règle systématique) et est **étendu** par « Notifier le membre » (uniquement si l'affecté n'est pas l'auteur de l'affectation).
- « Valider une tâche (DONE) » **étend** « Changer le statut » : c'est un cas particulier réservé au responsable.
- « Filtrer par échéance / retard » étend la recherche ; « Attribuer les rôles / activer un compte » étend la gestion des comptes.

## 2.4. Diagramme de classes initial

Image : `docs/uml/class-diagram.png` — source : `docs/uml/class-diagram.puml`.

**Responsabilités des classes.**
- **User** : identité et rôle d'un compte ; ne connaît ni les projets ni les tâches (aucune dépendance sortante), ce qui évite une classe « centrale » qui saurait tout.
- **Project** : agrégat racine qui possède ses membres et ses tâches (composition) ; il répond aux questions métier `isOwnedBy()` et `hasMember()`.
- **ProjectMember** : classe d'association entre Project et User (relation n..n) qui porte la date d'arrivée ; une contrainte d'unicité (projet, utilisateur) empêche les doublons.
- **Task** : unité de travail d'un projet, avec statut, priorité, échéance, affecté (0..1) et créateur (1).
- **Notification** : message destiné à un utilisateur (affectation, changement de statut, ajout à un projet) ; elle sait se marquer comme lue.
- **Activity** : journal des actions affiché dans le tableau de bord.
- Les **énumérations** (Role, ProjectStatus, TaskStatus, TaskPriority, NotificationType, ActivityType) bornent les valeurs autorisées ; elles sont aussi contrôlées en base par des contraintes CHECK.

## 2.5. Diagramme de séquence (Scénario métier hors authentification)

**Scénario choisi :** affecter une tâche à un membre du projet (US-03, EX-F03).

Image : `docs/uml/sequence-assign-task-v1.png` — source : `docs/uml/sequence-assign-task-v1.puml`.

**Commentaire du flux.** Le responsable choisit un membre dans l'interface Angular, qui envoie `PATCH /api/tasks/{id}/assignee` avec le jeton JWT. Le filtre JWT authentifie la requête, puis `TaskController` délègue à `TaskService.assignTask()`. Le service charge la tâche (`TaskRepository`), vérifie que l'utilisateur gère le projet (sinon 403), charge le membre (`UserRepository`) et vérifie qu'il appartient au projet et que son compte est actif (sinon 400). Il met à jour l'affectation, enregistre une notification (`NotificationRepository`) et une activité, puis renvoie le DTO `TaskResponse`. La mise à jour de la tâche est écrite en base au commit de la transaction.
