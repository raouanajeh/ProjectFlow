-- Jeu de données de performance (EX-NF01) : 20 projets et 1 000 tâches supplémentaires.
-- À exécuter après les migrations Flyway (profil dev) sur une base dédiée.
INSERT INTO projects (name, description, start_date, deadline, status, owner_id, created_at, updated_at)
SELECT 'Projet perf ' || g, 'Projet généré pour la mesure de performance', CURRENT_DATE - 30, CURRENT_DATE + 60,
       'ACTIVE', (SELECT id FROM users WHERE email = 'sana.trabelsi@projectflow.tn'), NOW(), NOW()
FROM generate_series(1, 20) AS g;

INSERT INTO project_members (project_id, user_id, joined_at)
SELECT p.id, u.id, NOW() FROM projects p, users u
WHERE p.name LIKE 'Projet perf %' AND u.role = 'TEAM_MEMBER';

INSERT INTO tasks (title, description, status, priority, due_date, project_id, assignee_id, created_by_id, created_at, updated_at)
SELECT 'Tâche perf ' || g,
       'Description de la tâche numéro ' || g,
       (ARRAY['TODO','IN_PROGRESS','REVIEW','DONE'])[1 + g % 4],
       (ARRAY['LOW','MEDIUM','HIGH','URGENT'])[1 + (g / 4) % 4],
       CURRENT_DATE + (g % 60) - 20,
       (SELECT id FROM projects WHERE name = 'Projet perf ' || (1 + g % 20)),
       (SELECT id FROM users WHERE role = 'TEAM_MEMBER' ORDER BY id OFFSET (g % 4) LIMIT 1),
       (SELECT id FROM users WHERE email = 'sana.trabelsi@projectflow.tn'),
       NOW(), NOW()
FROM generate_series(1, 1000) AS g;
