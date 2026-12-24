-- SmartRecruit — Données de test

BEGIN;

-- Utilisateurs (mot de passe : Password123!)
INSERT INTO users (id, email, hashed_password, nom, prenom, role) VALUES
('11111111-1111-1111-1111-111111111111', 'sarra.recruteur@smartrecruit.tn', '$2a$10$1sqSJx467azLrU4fmuedXuJJyzd//QGUtAVA7LQno40SpT2FFUdT2', 'Ben Ali',  'Sarra',  'RECRUTEUR'),
('22222222-2222-2222-2222-222222222221', 'amine.k@mail.com',               '$2a$10$1sqSJx467azLrU4fmuedXuJJyzd//QGUtAVA7LQno40SpT2FFUdT2', 'Kacem',    'Amine',  'CANDIDAT'),
('22222222-2222-2222-2222-222222222222', 'sami.t@mail.com',                '$2a$10$1sqSJx467azLrU4fmuedXuJJyzd//QGUtAVA7LQno40SpT2FFUdT2', 'Trabelsi', 'Sami',   'CANDIDAT'),
('22222222-2222-2222-2222-222222222223', 'youssef.m@mail.com',             '$2a$10$1sqSJx467azLrU4fmuedXuJJyzd//QGUtAVA7LQno40SpT2FFUdT2', 'Mansour',  'Youssef','CANDIDAT');

-- Compétences
INSERT INTO competences (id, nom) VALUES
('33333333-0000-0000-0000-000000000001', 'Java'),
('33333333-0000-0000-0000-000000000002', 'Spring Boot'),
('33333333-0000-0000-0000-000000000003', 'PostgreSQL'),
('33333333-0000-0000-0000-000000000004', 'Docker'),
('33333333-0000-0000-0000-000000000005', 'Git'),
('33333333-0000-0000-0000-000000000006', 'REST'),
('33333333-0000-0000-0000-000000000007', 'React'),
('33333333-0000-0000-0000-000000000008', 'Kubernetes'),
('33333333-0000-0000-0000-000000000009', 'TypeScript'),
('33333333-0000-0000-0000-000000000010', 'GitHub Actions');

-- Offres
INSERT INTO offres (id, recruteur_id, titre, description, experience_min) VALUES
('44444444-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'Développeur Java Spring Boot',
 'Conception et maintenance d''API REST Spring Boot, base PostgreSQL, conteneurs Docker.', 2),
('44444444-0000-0000-0000-000000000002', '11111111-1111-1111-1111-111111111111', 'Développeur Frontend React',
 'Développement d''interfaces React connectées à des API REST.', 1);

-- Compétences de chaque offre
INSERT INTO offre_competences (offre_id, competence_id, type) VALUES
('44444444-0000-0000-0000-000000000001', '33333333-0000-0000-0000-000000000001', 'REQUISE'),
('44444444-0000-0000-0000-000000000001', '33333333-0000-0000-0000-000000000002', 'REQUISE'),
('44444444-0000-0000-0000-000000000001', '33333333-0000-0000-0000-000000000003', 'REQUISE'),
('44444444-0000-0000-0000-000000000001', '33333333-0000-0000-0000-000000000004', 'REQUISE'),
('44444444-0000-0000-0000-000000000001', '33333333-0000-0000-0000-000000000005', 'REQUISE'),
('44444444-0000-0000-0000-000000000001', '33333333-0000-0000-0000-000000000006', 'REQUISE'),
('44444444-0000-0000-0000-000000000001', '33333333-0000-0000-0000-000000000007', 'SOUHAITEE'),
('44444444-0000-0000-0000-000000000001', '33333333-0000-0000-0000-000000000008', 'SOUHAITEE'),
('44444444-0000-0000-0000-000000000002', '33333333-0000-0000-0000-000000000007', 'REQUISE'),
('44444444-0000-0000-0000-000000000002', '33333333-0000-0000-0000-000000000009', 'REQUISE'),
('44444444-0000-0000-0000-000000000002', '33333333-0000-0000-0000-000000000006', 'SOUHAITEE');

-- Candidatures
INSERT INTO candidatures (id, candidat_id, offre_id, cv_file_name, cv_file_path, cv_file_size_bytes, statut) VALUES
('55555555-0000-0000-0000-000000000001', '22222222-2222-2222-2222-222222222221', '44444444-0000-0000-0000-000000000001', 'CV_Amine_Kacem.pdf',     'uploads/cv/55555555-0000-0000-0000-000000000001.pdf', 398112, 'SHORTLIST'),
('55555555-0000-0000-0000-000000000002', '22222222-2222-2222-2222-222222222222', '44444444-0000-0000-0000-000000000001', 'CV_Sami_Trabelsi.pdf',   'uploads/cv/55555555-0000-0000-0000-000000000002.pdf', 421888, 'EN_ATTENTE'),
('55555555-0000-0000-0000-000000000003', '22222222-2222-2222-2222-222222222223', '44444444-0000-0000-0000-000000000001', 'CV_Youssef_Mansour.pdf', 'uploads/cv/55555555-0000-0000-0000-000000000003.pdf', 287504, 'REFUSE'),
('55555555-0000-0000-0000-000000000004', '22222222-2222-2222-2222-222222222222', '44444444-0000-0000-0000-000000000002', 'CV_Sami_scan.pdf',       'uploads/cv/55555555-0000-0000-0000-000000000004.pdf', 1835008, 'EN_ATTENTE');

UPDATE candidatures SET statut_updated_at = CURRENT_TIMESTAMP WHERE statut <> 'EN_ATTENTE';

-- Analyses IA
INSERT INTO ai_analyses (id, candidature_id, model_version, status, score_global, structured_output, error_code, latency_ms) VALUES
('66666666-0000-0000-0000-000000000001', '55555555-0000-0000-0000-000000000001', 'v1.0-paraphrase-multilingual-MiniLM-L12-v2', 'success', 90.00,
 '{"profil_extrait": {"email": "amine.k@mail.com", "competences": ["Java", "Spring Boot", "PostgreSQL", "Docker", "Git", "REST", "React"], "experience_annees": 4, "niveau_etudes": "Bac+5"},
   "detail_score": {"competences_requises": 1.0, "competences_souhaitees": 0.5, "experience": 1.0},
   "competences_trouvees": ["Java", "Spring Boot", "PostgreSQL", "Docker", "Git", "REST", "React"],
   "competences_manquantes": ["Kubernetes"], "recommandation": "PRIORITAIRE"}', NULL, 3150),
('66666666-0000-0000-0000-000000000002', '55555555-0000-0000-0000-000000000002', 'v1.0-paraphrase-multilingual-MiniLM-L12-v2', 'success', 79.80,
 '{"profil_extrait": {"email": "sami.t@mail.com", "competences": ["Java", "Spring Boot", "Docker", "Git", "REST", "React"], "experience_annees": 3, "niveau_etudes": "Bac+5"},
   "detail_score": {"competences_requises": 0.83, "competences_souhaitees": 0.5, "experience": 1.0},
   "competences_trouvees": ["Java", "Spring Boot", "Docker", "Git", "REST", "React"],
   "competences_manquantes": ["PostgreSQL", "Kubernetes"], "recommandation": "A_ETUDIER"}', NULL, 2870),
('66666666-0000-0000-0000-000000000003', '55555555-0000-0000-0000-000000000003', 'v1.0-paraphrase-multilingual-MiniLM-L12-v2', 'success', 30.00,
 '{"profil_extrait": {"email": "youssef.m@mail.com", "competences": ["Java", "Git"], "experience_annees": 1, "niveau_etudes": "Bac+3"},
   "detail_score": {"competences_requises": 0.33, "competences_souhaitees": 0.0, "experience": 0.5},
   "competences_trouvees": ["Java", "Git"],
   "competences_manquantes": ["Spring Boot", "PostgreSQL", "Docker", "REST", "React", "Kubernetes"], "recommandation": "NON_ADAPTE"}', NULL, 2410),
('66666666-0000-0000-0000-000000000004', '55555555-0000-0000-0000-000000000004', 'v1.0-paraphrase-multilingual-MiniLM-L12-v2', 'failed', NULL, NULL, 'CV_NON_LISIBLE_422', 640);

-- Journal des actions
INSERT INTO user_actions_log (user_id, action_type, entity_id, details) VALUES
('11111111-1111-1111-1111-111111111111', 'CREATION_OFFRE', '44444444-0000-0000-0000-000000000001', '{"titre": "Développeur Java Spring Boot"}'),
('22222222-2222-2222-2222-222222222222', 'DEPOT_CV',       '55555555-0000-0000-0000-000000000002', '{"offre": "Développeur Java Spring Boot"}'),
('11111111-1111-1111-1111-111111111111', 'CHANGEMENT_STATUT', '55555555-0000-0000-0000-000000000001', '{"nouveau_statut": "SHORTLIST"}');

COMMIT;
