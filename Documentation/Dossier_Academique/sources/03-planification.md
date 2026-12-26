# ÉTAPE 3 — PLANIFICATION ET GESTION DES RISQUES (CHAPITRE III)

## 3.1. Priorisation du Backlog, Définition du MVP et Estimation en Story Points

| ID US | Intitulé de la User Story | Priorité | Périmètre (MVP / Hors MVP) | Story Points |
|---|---|---|---|---|
| US-01 | S'inscrire et se connecter (JWT, rôles) | Haute | MVP | 3 |
| US-02 | Créer un projet et gérer ses membres | Haute | MVP | 5 |
| US-03 | Créer et affecter des tâches (avec notification) | Haute | MVP | 8 |
| US-04 | Faire avancer ses tâches sur le Kanban | Moyenne | MVP | 5 |
| US-05 | Consulter le tableau de bord | Basse | Hors MVP (Sprint 2) | 5 |
| US-06 | Rechercher et filtrer les tâches | Moyenne | Hors MVP (Sprint 2) | 3 |
| US-07 | Administrer les comptes et les rôles | Basse | Hors MVP (Sprint 2) | 3 |

**Synthèse d'arbitrage (Iron Triangle).** La durée (un semestre, avec un rendu intermédiaire) et la capacité (une équipe réduite d'étudiants) sont fixes : c'est donc le périmètre qui sert de variable d'ajustement, sans sacrifier la qualité, qui est évaluée à part entière (tests, analyse statique). Le MVP (Sprint 1, 21 SP) contient la chaîne de valeur minimale : un utilisateur se connecte (US-01), un responsable crée un projet et son équipe (US-02), crée et affecte des tâches (US-03), et les membres les font avancer (US-04). Sans l'une de ces quatre stories, l'application ne rend aucun service. Le tableau de bord, la recherche avancée et l'administration des comptes (11 SP) apportent du confort et du pilotage mais peuvent être livrés au Sprint 2 : en attendant, la liste des projets donne déjà la progression et les comptes peuvent être créés par inscription.

**Justification des estimations.** Les points sont relatifs : US-01 (3 SP) sert de référence car Spring Security et JWT sont bien documentés ; US-02 et US-04 (5 SP) combinent CRUD, contrôle des droits et, pour US-04, le glisser-déposer ; US-03 (8 SP) cumule validations croisées (échéance ≤ date limite, affecté membre du projet, compte actif), notifications et règles de droits.

**User Story la plus incertaine : US-03.** Ses règles touchent trois entités (Task, Project, User) et deux effets de bord (notification, journal d'activité) ; c'est elle qui porte la tâche technique F, dont l'estimation pessimiste (12 j) est la plus éloignée de la valeur probable (4 j). Elle est sur le chemin critique : tout retard la concernant décale la livraison du MVP. Pour la sécuriser, elle est couverte en priorité par des tests d'intégration.

## 3.2. Décomposition en tâches techniques et estimation des durées (PERT)

Calcul automatisé et vérifiable : `scripts/pert.py` (formule Te = (O + 4M + P) / 6).

| Code | Tâche technique | Antécédents | Effort (h/p) | O (j) | M (j) | P (j) | Te (j) |
|---|---|---|---|---|---|---|---|
| A | Finaliser besoins & contrat d'API (OpenAPI) | — | 12 | 1 | 2 | 3 | 2 |
| B | Conception de la base de données (Flyway) | A | 12 | 1 | 2 | 3 | 2 |
| C | Conception des interfaces UI (maquettes, thème) | A | 18 | 1 | 2 | 9 | 3 |
| D | Sécurité : authentification JWT et rôles (US-01) | B | 18 | 2 | 3 | 4 | 3 |
| E | API Projets et membres (US-02) | B | 18 | 2 | 3 | 4 | 3 |
| F | API Tâches : affectation, statuts, notifications (US-03, US-04) | E | 30 | 2 | 4 | 12 | 5 |
| G | Frontend : socle, connexion, navigation | C, D | 18 | 2 | 3 | 4 | 3 |
| H | Frontend : projets, tâches et Kanban | F, G | 24 | 3 | 4 | 5 | 4 |
| I | Intégration Frontend / Backend | H | 12 | 1 | 2 | 3 | 2 |
| J | Tests automatisés et corrections | I | 18 | 2 | 3 | 4 | 3 |

Effort = Te × 6 h (hypothèse : un développeur, 6 h productives par jour).

## 3.3. Réseau PERT et identification du chemin critique

Schéma : `docs/planning/pert-network.png` (rouge = tâches critiques ; chaque nœud porte ES, Te, EF en haut et LS, marges, LF en bas).

| Tâche | Te | Début au plus tôt (ES) | Fin au plus tôt (EF) | Début au plus tard (LS) | Fin au plus tard (LF) | Marge totale | Marge libre | Critique |
|---|---|---|---|---|---|---|---|---|
| A | 2 | 0 | 2 | 0 | 2 | 0 | 0 | Oui |
| B | 2 | 2 | 4 | 2 | 4 | 0 | 0 | Oui |
| C | 3 | 2 | 5 | 6 | 9 | 4 | 2 | Non |
| D | 3 | 4 | 7 | 6 | 9 | 2 | 0 | Non |
| E | 3 | 4 | 7 | 4 | 7 | 0 | 0 | Oui |
| F | 5 | 7 | 12 | 7 | 12 | 0 | 0 | Oui |
| G | 3 | 7 | 10 | 9 | 12 | 2 | 2 | Non |
| H | 4 | 12 | 16 | 12 | 16 | 0 | 0 | Oui |
| I | 2 | 16 | 18 | 16 | 18 | 0 | 0 | Oui |
| J | 3 | 18 | 21 | 18 | 21 | 0 | 0 | Oui |

**Chemin critique :** A → B → E → F → H → I → J

**Durée minimale du projet :** 21 jours ouvrés

Écart-type sur le chemin critique : σ = √(Σ variances) = 1.86 j (variance de chaque tâche = ((P − O) / 6)²).

**Détail du calcul.** Les dates au plus tôt se calculent de gauche à droite : ES = max(EF des antécédents), EF = ES + Te. Exemple : G dépend de C (EF = 5) et de D (EF = 7), donc ES(G) = 7. Les dates au plus tard se calculent de droite à gauche à partir de la durée totale (21 j) : LF = min(LS des successeurs), LS = LF − Te. La marge totale MT = LS − ES est le retard possible sans décaler la fin du projet ; la marge libre ML = min(ES des successeurs) − EF est le retard possible sans décaler aucun successeur. Exemple : C a MT = 4 j mais ML = 2 j, car au-delà de 2 j de retard elle repousse le début de G. Les tâches à marge totale nulle forment le chemin critique A → B → E → F → H → I → J, de durée 2 + 2 + 3 + 5 + 4 + 2 + 3 = **21 jours**.

## 3.4. Diagramme de Gantt simplifié

Image : `docs/planning/gantt-mvp.png` — source PlantUML : `docs/planning/gantt.puml` (généré à partir des mêmes données que le PERT).

Les tâches sont placées à leur date au plus tôt. Tâches parallèles : C (conception UI) en parallèle de B puis D/E ; D (sécurité) en parallèle de E ; G (socle frontend) en parallèle de F.

**Jalons clés :**
- **J1 — Conception validée** (fin du jour 5) : schéma de base et maquettes prêts.
- **J2 — API MVP prête** (fin du jour 12) : endpoints projets, tâches et sécurité disponibles et documentés dans Swagger.
- **J3 — MVP livré, fin du Sprint 1** (fin du jour 21) : application intégrée et testée.

## 3.5. Analyse et prévention des risques

| Risque identifié | Probabilité / Impact | Conséquences sur ProjectFlow | Action concrète de prévention |
|---|---|---|---|
| Risque 1 : Intégration tardive Frontend / Backend | Probabilité moyenne / Impact élevé | Formats JSON, codes d'erreur ou règles de droits découverts incompatibles en fin de sprint ; écrans non fonctionnels ; tâches H, I et J (critiques) retardées. | Contrat d'API fixé dès la tâche A et publié dans Swagger (OpenAPI) ; format d'erreur unique (ApiError) ; proxy Angular vers l'API dès le début pour intégrer au fil de l'eau ; tests d'intégration MockMvc sur chaque endpoint. |
| Risque 2 : Dérive du périmètre (Scope Creep) | Probabilité élevée / Impact moyen à élevé | Ajout de fonctions non prévues (commentaires, pièces jointes, temps réel) qui consomment la marge et repoussent le MVP. | MVP figé en début de sprint ; toute nouvelle idée va dans le backlog « Évolutions futures » ; arbitrage par Story Points et priorité ; revue du périmètre à chaque jalon. |
| Risque 3 : Sous-estimation de US-03 (règles d'affectation et de droits) | Probabilité moyenne / Impact élevé | Tâche F sur le chemin critique : chaque jour de retard décale directement la livraison. | Commencer F dès la fin de E ; écrire d'abord les tests d'intégration des règles ; suivre l'écart réel / estimé chaque jour. |
| Risque 4 : Régression ou perte de la version v1 pendant le refactoring | Probabilité faible / Impact élevé | Impossible de démontrer la comparaison v1 / v2 exigée à l'étape 4 ; fonctionnalités cassées. | Tag Git `v1.0` et branche `release/v1` avant tout refactoring ; refactoring sur une branche dédiée ; la même suite de tests d'intégration doit passer sur v1 et v2. |
