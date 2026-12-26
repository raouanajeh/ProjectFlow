from pathlib import Path
import re
CAT = {
 "controller": "Contrôleur REST (MockMvc, couche web isolée)", "integration": "Intégration (API complète + base, MockMvc)",
 "repository": "Repository (Spring Data JPA, @DataJpaTest)", "security": "Sécurité (JWT, droits d'accès)",
 "service": "Services (unitaires, Mockito)", "validation": "Validation (contraintes personnalisées)",
}
FRONT = {
 "guards.spec.ts": "Navigation (gardes de routes : authentification, invité, rôle)",
 "auth.interceptor.spec.ts": "Service HTTP (ajout du jeton JWT)", "auth.service.spec.ts": "Service (connexion, session)",
 "login.component.spec.ts": "Composant et formulaire de connexion", "register.component.spec.ts": "Composant et formulaire d'inscription",
 "kanban-board.component.spec.ts": "Composant Kanban (déplacement, refus de DONE)", "validators.spec.ts": "Validateurs de formulaires",
 "label.pipes.spec.ts": "Pipes d'affichage des libellés",
}
for v in (1, 2):
    root = Path(f"ProjectFlow_V{v}")
    rows, total_b = [], 0
    for f in sorted((root / "backend/src/test/java/tn/essat/projectflow").rglob("*.java")):
        n = len(re.findall(r"@Test\b", f.read_text()))
        if not n: continue
        total_b += n
        rows.append(f"| {CAT[f.parent.name]} | `{f.relative_to(root / 'backend/src/test/java/tn/essat/projectflow')}` | {n} |")
    frows, total_f = [], 0
    for f in sorted((root / "frontend/src").rglob("*.spec.ts")):
        n = len(re.findall(r"^\s*(?:it|test)\(", f.read_text(), re.M))
        total_f += n
        frows.append(f"| {FRONT[f.name]} | `{f.relative_to(root / 'frontend')}` | {n} |")
    text = f"""# Tests de ProjectFlow V{v}

`./test-v{v}.sh` exécute tous les tests ci-dessous et écrit un rapport dans `test-results/<date>/RESULTATS.md`.

## Backend : {total_b} tests JUnit 5 (`backend/src/test/java/tn/essat/projectflow/`)

Exécutés deux fois par `./test-v{v}.sh` : sur H2 en mode PostgreSQL, puis sur une vraie base PostgreSQL
(`projectflow_v{v}_test`, migrations Flyway incluses). Les repositories sont surtout exercés par les tests
d'intégration, qui passent par toute la chaîne contrôleur → service → repository → base.

| Catégorie | Fichier | Tests |
|---|---|---|
""" + "\n".join(rows) + f"""

## Frontend : {total_f} tests Jest (`frontend/src/**/*.spec.ts`)

| Catégorie | Fichier | Tests |
|---|---|---|
""" + "\n".join(frows) + f"""

## Base de données : `tests/database/verify-database.sh`

16 vérifications sur une base neuve migrée par Flyway : connexion, historique des migrations, 6 tables, 10 clés
étrangères, contraintes CHECK et d'unicité, règles ON DELETE, hachage BCrypt des mots de passe, et refus effectif
des données invalides (dans des transactions annulées).

```bash
tests/database/verify-database.sh projectflow_v{v}_e2e
```

## Scénarios métier de bout en bout : `tests/scenarios/api_scenarios.py`

44 scénarios exécutés contre l'API démarrée (authentification, comptes, projets, membres, tâches, affectation,
Kanban, notifications, recherche et filtres, tableau de bord, archivage, administration, suppression).
Le fichier est identique dans la V1 et la V2 : c'est le test de non-régression du refactoring.

```bash
python3 tests/scenarios/api_scenarios.py http://localhost:{8080 + v}/api resultats.json
```
"""
    (root / "tests/README.md").write_text(text)
print("ok")
