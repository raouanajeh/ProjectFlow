-- =====================================================================
-- ProjectFlow - Données de démonstration (profil dev uniquement)
-- Comptes : admin@projectflow.tn / Admin@2026
--           (chefs de projet) Manager@2026, (membres) Member@2026
-- =====================================================================

INSERT INTO users (first_name, last_name, email, password_hash, role, job_title, active, created_at, updated_at) VALUES
 ('Amine',   'Ben Salah', 'admin@projectflow.tn',   '$2a$10$FFReg5oFQjaN418Q94AArurAt.gLCoPTb8tTylk3967EbE7wx3w8S', 'ADMIN',           'Administrateur plateforme', TRUE, NOW() - INTERVAL '30 days', NOW() - INTERVAL '30 days'),
 ('Sana',    'Trabelsi',  'sana.trabelsi@projectflow.tn', '$2a$10$8IHbmeXm4e.PinpuRtUEhu6ygiwD1m1CGmoOtSNxaDTVQolZ.Xqcm', 'PROJECT_MANAGER', 'Cheffe de projet',  TRUE, NOW() - INTERVAL '28 days', NOW() - INTERVAL '28 days'),
 ('Karim',   'Gharbi',    'karim.gharbi@projectflow.tn',  '$2a$10$8IHbmeXm4e.PinpuRtUEhu6ygiwD1m1CGmoOtSNxaDTVQolZ.Xqcm', 'PROJECT_MANAGER', 'Chef de projet',    TRUE, NOW() - INTERVAL '27 days', NOW() - INTERVAL '27 days'),
 ('Yasmine', 'Hamdi',     'yasmine.hamdi@projectflow.tn', '$2a$10$y3ypd.1J1639B7CA3dt6hunFLm.q259oFeoaCpqIye8N7ym5rNp.e', 'TEAM_MEMBER',     'Développeuse Frontend', TRUE, NOW() - INTERVAL '25 days', NOW() - INTERVAL '25 days'),
 ('Mehdi',   'Jlassi',    'mehdi.jlassi@projectflow.tn',  '$2a$10$y3ypd.1J1639B7CA3dt6hunFLm.q259oFeoaCpqIye8N7ym5rNp.e', 'TEAM_MEMBER',     'Développeur Backend',   TRUE, NOW() - INTERVAL '25 days', NOW() - INTERVAL '25 days'),
 ('Ines',    'Mansour',   'ines.mansour@projectflow.tn',  '$2a$10$y3ypd.1J1639B7CA3dt6hunFLm.q259oFeoaCpqIye8N7ym5rNp.e', 'TEAM_MEMBER',     'Testeuse QA',           TRUE, NOW() - INTERVAL '24 days', NOW() - INTERVAL '24 days'),
 ('Walid',   'Ayari',     'walid.ayari@projectflow.tn',   '$2a$10$y3ypd.1J1639B7CA3dt6hunFLm.q259oFeoaCpqIye8N7ym5rNp.e', 'TEAM_MEMBER',     'Designer UI/UX',        TRUE, NOW() - INTERVAL '20 days', NOW() - INTERVAL '20 days');

INSERT INTO projects (name, description, start_date, deadline, status, owner_id, created_at, updated_at)
SELECT 'Portail e-learning ESSAT', 'Plateforme de cours en ligne pour les étudiants : catalogue, inscriptions et suivi des notes.',
       CURRENT_DATE - 20, CURRENT_DATE + 40, 'ACTIVE', u.id, NOW() - INTERVAL '20 days', NOW() - INTERVAL '2 days'
FROM users u WHERE u.email = 'sana.trabelsi@projectflow.tn';

INSERT INTO projects (name, description, start_date, deadline, status, owner_id, created_at, updated_at)
SELECT 'Application mobile Gabès Transport', 'Application de consultation des horaires de bus et de suivi en temps réel.',
       CURRENT_DATE - 15, CURRENT_DATE + 25, 'ACTIVE', u.id, NOW() - INTERVAL '15 days', NOW() - INTERVAL '1 days'
FROM users u WHERE u.email = 'karim.gharbi@projectflow.tn';

INSERT INTO projects (name, description, start_date, deadline, status, owner_id, created_at, updated_at)
SELECT 'Refonte site vitrine', 'Nouvelle charte graphique et migration du site institutionnel.',
       CURRENT_DATE - 60, CURRENT_DATE - 5, 'COMPLETED', u.id, NOW() - INTERVAL '60 days', NOW() - INTERVAL '5 days'
FROM users u WHERE u.email = 'sana.trabelsi@projectflow.tn';

INSERT INTO project_members (project_id, user_id, joined_at)
SELECT p.id, u.id, NOW() - INTERVAL '19 days' FROM projects p, users u
WHERE p.name = 'Portail e-learning ESSAT' AND u.email IN ('yasmine.hamdi@projectflow.tn', 'mehdi.jlassi@projectflow.tn', 'ines.mansour@projectflow.tn');

INSERT INTO project_members (project_id, user_id, joined_at)
SELECT p.id, u.id, NOW() - INTERVAL '14 days' FROM projects p, users u
WHERE p.name = 'Application mobile Gabès Transport' AND u.email IN ('mehdi.jlassi@projectflow.tn', 'walid.ayari@projectflow.tn');

INSERT INTO project_members (project_id, user_id, joined_at)
SELECT p.id, u.id, NOW() - INTERVAL '58 days' FROM projects p, users u
WHERE p.name = 'Refonte site vitrine' AND u.email IN ('walid.ayari@projectflow.tn', 'yasmine.hamdi@projectflow.tn');

-- Tâches : (titre, description, statut, priorité, échéance relative, projet, assigné, créateur)
INSERT INTO tasks (title, description, status, priority, due_date, project_id, assignee_id, created_by_id, created_at, updated_at, completed_at)
SELECT t.title, t.description, t.status, t.priority, CURRENT_DATE + t.due_offset, p.id, a.id, c.id,
       NOW() - (t.age || ' days')::INTERVAL, NOW() - (t.age || ' days')::INTERVAL,
       CASE WHEN t.status = 'DONE' THEN NOW() - INTERVAL '1 days' END
FROM (VALUES
  ('Maquettes des écrans principaux', 'Réaliser les maquettes Figma du catalogue et du tableau de bord étudiant.', 'DONE', 'HIGH', -10, 'Portail e-learning ESSAT', 'yasmine.hamdi@projectflow.tn', 'sana.trabelsi@projectflow.tn', 18),
  ('API d''inscription aux cours', 'Endpoints REST d''inscription et de désinscription avec contrôle des places.', 'IN_PROGRESS', 'URGENT', 2, 'Portail e-learning ESSAT', 'mehdi.jlassi@projectflow.tn', 'sana.trabelsi@projectflow.tn', 12),
  ('Page catalogue des cours', 'Liste filtrable des cours avec pagination.', 'REVIEW', 'MEDIUM', 4, 'Portail e-learning ESSAT', 'yasmine.hamdi@projectflow.tn', 'sana.trabelsi@projectflow.tn', 10),
  ('Plan de tests fonctionnels', 'Rédiger les scénarios de recette des inscriptions.', 'TODO', 'MEDIUM', 12, 'Portail e-learning ESSAT', 'ines.mansour@projectflow.tn', 'sana.trabelsi@projectflow.tn', 8),
  ('Export des notes en PDF', 'Générer le relevé de notes au format PDF.', 'TODO', 'LOW', 30, 'Portail e-learning ESSAT', NULL, 'sana.trabelsi@projectflow.tn', 5),
  ('Correction des droits d''accès', 'Un étudiant ne doit pas voir les notes des autres.', 'TODO', 'HIGH', -2, 'Portail e-learning ESSAT', 'mehdi.jlassi@projectflow.tn', 'sana.trabelsi@projectflow.tn', 6),
  ('Modèle de données des lignes', 'Lignes, arrêts et horaires.', 'DONE', 'HIGH', -8, 'Application mobile Gabès Transport', 'mehdi.jlassi@projectflow.tn', 'karim.gharbi@projectflow.tn', 14),
  ('Écran carte en temps réel', 'Afficher la position des bus sur la carte.', 'IN_PROGRESS', 'HIGH', 6, 'Application mobile Gabès Transport', 'walid.ayari@projectflow.tn', 'karim.gharbi@projectflow.tn', 9),
  ('Notifications de retard', 'Alerte push lorsque le bus a plus de 10 minutes de retard.', 'TODO', 'MEDIUM', 15, 'Application mobile Gabès Transport', NULL, 'karim.gharbi@projectflow.tn', 4),
  ('Icônes et identité visuelle', 'Jeu d''icônes et palette de couleurs.', 'REVIEW', 'LOW', -1, 'Application mobile Gabès Transport', 'walid.ayari@projectflow.tn', 'karim.gharbi@projectflow.tn', 7),
  ('Nouvelle charte graphique', 'Validation de la charte avec la direction.', 'DONE', 'MEDIUM', -30, 'Refonte site vitrine', 'walid.ayari@projectflow.tn', 'sana.trabelsi@projectflow.tn', 55),
  ('Migration des contenus', 'Reprise des pages et actualités existantes.', 'DONE', 'HIGH', -10, 'Refonte site vitrine', 'yasmine.hamdi@projectflow.tn', 'sana.trabelsi@projectflow.tn', 40)
) AS t(title, description, status, priority, due_offset, project_name, assignee_email, creator_email, age)
JOIN projects p ON p.name = t.project_name
LEFT JOIN users a ON a.email = t.assignee_email
JOIN users c ON c.email = t.creator_email;

INSERT INTO activities (type, description, actor_id, project_id, created_at)
SELECT 'PROJECT_CREATED', u.first_name || ' ' || u.last_name || ' a créé le projet « ' || p.name || ' »', u.id, p.id, p.created_at
FROM projects p JOIN users u ON u.id = p.owner_id;

INSERT INTO activities (type, description, actor_id, project_id, created_at)
SELECT 'TASK_CREATED', c.first_name || ' ' || c.last_name || ' a créé la tâche « ' || t.title || ' »', c.id, t.project_id, t.created_at
FROM tasks t JOIN users c ON c.id = t.created_by_id;

INSERT INTO notifications (recipient_id, type, message, task_id, is_read, created_at)
SELECT t.assignee_id, 'TASK_ASSIGNED',
       c.first_name || ' ' || c.last_name || ' vous a affecté la tâche « ' || t.title || ' »', t.id,
       t.status = 'DONE', t.created_at
FROM tasks t JOIN users c ON c.id = t.created_by_id
WHERE t.assignee_id IS NOT NULL;
