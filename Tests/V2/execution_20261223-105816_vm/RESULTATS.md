# Résultats des tests — ProjectFlow V2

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
