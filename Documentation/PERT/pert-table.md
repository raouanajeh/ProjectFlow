# Planification PERT du MVP (généré par scripts/pert.py)

## 3.2 Décomposition en tâches techniques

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

## 3.3 Dates et marges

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
