# Tests de ProjectFlow V1 et V2

Les tests font partie du code de chaque version (`V1/backend/src/test`, `V1/frontend/src/**/*.spec.ts`,
`V1/tests/database`, `V1/tests/scenarios`, idem pour V2). Ce dossier contient les **résultats réels** et le
scénario d'interface.

| Dossier | Contenu |
|---|---|
| `V1/execution_<date>/`, `V2/execution_<date>/` | Copie du dossier `test-results/<date>/` produit par `./V1/test.sh` / `./V2/test.sh` : `RESULTATS.md`, journaux Maven, Jest, ESLint, build, rapports JUnit (`backend-h2/`, `backend-postgresql/`), couverture JaCoCo (`jacoco/index.html`), `database.json` (16 contrôles), `scenarios.json` (44 scénarios) |
| `V1/execution_20261223-105816_vm/`, `V2/...` | Exécution d'origine, faite sur une autre machine (« vm »), conservée pour comparaison |
| `ui/` | `logins.js` : connexion des 7 comptes depuis l'URL racine ; `ui-crud.js` : scénario CRUD dans Chrome (17 contrôles, dont l'URL racine, vérifiés par l'API, données d'essai supprimées à la fin) ; `capture.js`, `results.js`, `analyse.js` : captures |

Ce que lance `./Vn/test.sh` :

1. Backend sur H2 : tests unitaires (services, JWT, validation), web (MockMvc), repository, intégration (API complète) + JaCoCo.
2. Les mêmes tests backend sur PostgreSQL (`projectflow_vn_test`).
3. Frontend : Jest avec couverture, ESLint, build de production Angular.
4. Base neuve `projectflow_vn_e2e` vidée puis migrée par Flyway : 16 contrôles (tables, 10 clés étrangères, contraintes CHECK et UNIQUE, cascade, BCrypt, refus des données invalides).
5. 44 scénarios métier contre l'API démarrée sur cette base (mêmes scénarios pour V1 et V2).

Scénario d'interface (application démarrée, Google Chrome installé) :

```bash
cd Tests/ui && npm install
node ui-crud.js 4201 8081 ../../Screenshots/V1     # V1
node ui-crud.js 4202 8082 ../../Screenshots/V2     # V2
```
