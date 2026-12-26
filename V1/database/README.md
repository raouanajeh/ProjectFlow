# Base de données ProjectFlow (PostgreSQL 16)

Le schéma est géré **exclusivement par Flyway** : les scripts versionnés sont dans
`backend/src/main/resources/db/` et sont appliqués automatiquement au démarrage du backend.

| Script | Rôle |
|---|---|
| `db/migration/V1__init_schema.sql` | Tables, clés étrangères, contraintes CHECK/UNIQUE et index |
| `db/seed/V1_1__demo_data.sql` | Données de démonstration (profil `dev` uniquement) |

Fichiers de ce dossier :

- `schema.sql` : export du schéma réellement créé par Flyway (`pg_dump --schema-only`), pour consultation.
- `erd.puml` / `erd.png` : modèle physique des données.
- Jeu de performance : `scripts/perf-dataset.sql` (20 projets, 1 000 tâches).

Création manuelle de la base (sans Docker) :

```sql
CREATE USER projectflow WITH PASSWORD 'projectflow';
CREATE DATABASE projectflow OWNER projectflow;
```

Comptes de démonstration (profil `dev`) :

| Rôle | Email | Mot de passe |
|---|---|---|
| ADMIN | admin@projectflow.tn | Admin@2026 |
| PROJECT_MANAGER | sana.trabelsi@projectflow.tn | Manager@2026 |
| PROJECT_MANAGER | karim.gharbi@projectflow.tn | Manager@2026 |
| TEAM_MEMBER | yasmine.hamdi@projectflow.tn (et 3 autres) | Member@2026 |
