# Rapport comparatif ProjectFlow V1 / V2

Mêmes outils, mêmes règles (`backend/quality/`), mêmes tests d'intégration et mêmes scénarios pour les deux versions. Généré par `Outils/generer_rapports.py` à partir des fichiers de `Rapport_V1/` et `Rapport_V2/`.

## Non-régression fonctionnelle

- Scénarios métier de bout en bout : V1 44/44, V2 44/44 ; scénarios identiques : oui ; réussis sur les deux versions : 44.
- Vérifications de la base (Flyway, relations, contraintes) : V1 16/16, V2 16/16.
- Les 49 tests d'intégration de l'API sont les mêmes fichiers dans les deux versions et réussissent sur H2 et sur PostgreSQL.

## Résultats des tests

### V1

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

### V2

Exécution du 23/12/2026 à 10:54 sur vm, Java 21.0.13.1, Node v22.24.0.

| Étape | Résultat | Détail |
|---|---|---|
| Backend (H2) | OK | 79 tests, 0 échecs, 0 erreurs, 0 ignorés ; couverture lignes 96.3 %, branches 78.8 % |
| Backend (PostgreSQL) | OK | 79 tests, 0 échecs, 0 erreurs, 0 ignorés |
| Frontend (Jest) | OK | 24 passed, 24 total ; couverture lignes 28.52 % |
| Frontend (ESLint) | OK | 0 avertissement(s) |
| Frontend (build production) | OK | voir frontend-build.log |
| Base de données (Flyway, contraintes) | OK | Vérifications base de données réussies : 16/16 |
| Scénarios métier (API) | OK | Scénarios réussis : 44/44 |

Journaux et rapports détaillés : dossier `20261223-105311`.

## Métriques avant / après refactoring

| Indicateur | V1 | V2 | Évolution |
|---|---|---|---|
| Backend : fichiers Java | 74 | 99 | +34 % |
| Backend : LOC physiques | 3 110 | 3 632 | +17 % |
| Backend : NLOC total (lizard) | 2 619 | 2 904 | +11 % |
| Backend : NLOC dans les méthodes (lizard) | 1 347 | 1 316 | amélioration (-2 %) |
| Backend : nombre de méthodes | 248 | 321 | +29 % |
| Backend : complexité cyclomatique moyenne | 1,76 | 1,31 | amélioration (-26 %) |
| Backend : complexité cyclomatique max | 38 | 4 | amélioration (-89 %) |
| Backend : méthodes avec CC > 10 | 5 | 0 | amélioration (-100 %) |
| Backend : profondeur d'imbrication max | 5 | 2 | amélioration (-60 %) |
| Backend : méthode la plus longue (NLOC) | 97 | 21 | amélioration (-78 %) |
| Backend : méthodes de plus de 5 paramètres | 6 | 0 | amélioration (-100 %) |
| Backend : duplication CPD (%) | 7,65 | 0,33 | amélioration (-96 %) |
| Backend : indice de maintenabilité min | 7,32 | 29,65 | amélioration (+305 %) |
| Backend : indice de maintenabilité pondéré par LOC | 34,67 | 42,71 | amélioration (+23 %) |
| Backend : alertes PMD | 34 | 0 | amélioration (-100 %) |
| Backend : alertes Checkstyle | 38 | 0 | amélioration (-100 %) |
| Backend : total alertes PMD + Checkstyle | 72 | 0 | amélioration (-100 %) |
| Backend : tests automatisés | 70 | 79 | +13 % |
| Backend : couverture des lignes (%) | 91,9 | 96,3 | amélioration (+5 %) |
| Backend : couverture des branches (%) | 64,6 | 78,8 | amélioration (+22 %) |
| Frontend : LOC physiques | 2 662 | 2 631 | -1 % |
| Frontend : complexité cyclomatique max | 7 | 7 | identique |
| Frontend : avertissements ESLint | 11 | 0 | amélioration (-100 %) |
| Frontend : duplication jscpd (%) | 5,68 | 1,98 | amélioration (-65 %) |
| Frontend : couverture des lignes (%) | 25,62 | 28,52 | amélioration (+11 %) |

Le NLOC total augmente car l'extraction de classes ajoute des déclarations, des constructeurs et des imports ; le code contenu dans les méthodes, lui, diminue, et chaque méthode est plus courte et plus simple.

## Performance (EX-NF01, mesure du 20/12/2026)

- V1 : requêtes=210 moyenne=14.7 ms médiane=14.4 ms p95=20.5 ms max=27.5 ms sous 2 s=100.0 %
- V2 : requêtes=210 moyenne=14.7 ms médiane=14.0 ms p95=22.3 ms max=26.1 ms sous 2 s=100.0 %

## Fonctionnalités validées

Authentification JWT et rôles, inscription, gestion des comptes par l'administrateur, projets (création, modification, archivage, suppression, membres), tâches (création, modification, suppression, affectation, priorité, échéance), workflow Kanban avec validation réservée au responsable, notifications, recherche et filtres (mot-clé, statut, priorité, membre, échéance, retard), tableau de bord. Chaque point est couvert par au moins un scénario de `tests/scenarios/api_scenarios.py` et par les tests d'intégration.
