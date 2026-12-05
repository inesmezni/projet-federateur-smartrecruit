-- ==============================================================================
-- SmartRecruit — Script d'initialisation de la base de données (PostgreSQL 16)
-- Fichier : database/init.sql
-- Exécuté automatiquement par Docker au PREMIER démarrage (volume vide).
-- Pour le rejouer : docker compose down -v && docker compose up -d
-- ==============================================================================

BEGIN;

-- ------------------------------------------------------------------------------
-- Fonction utilitaire : mise à jour automatique de la colonne updated_at
-- ------------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ==============================================================================
-- 1. users — Identité et rôle (candidat ou recruteur)
-- ==============================================================================
CREATE TABLE users (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255)    NOT NULL UNIQUE,
    hashed_password VARCHAR(255)    NOT NULL,
    nom             VARCHAR(100)    NOT NULL,
    prenom          VARCHAR(100)    NOT NULL,
    role            VARCHAR(20)     NOT NULL CHECK (role IN ('CANDIDAT', 'RECRUTEUR')),
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 2. offres — Entité métier principale (publiée par un recruteur)
-- ==============================================================================
CREATE TABLE offres (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    recruteur_id    UUID            NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    titre           VARCHAR(150)    NOT NULL,
    description     TEXT,
    experience_min  SMALLINT        NOT NULL DEFAULT 0 CHECK (experience_min >= 0),
    statut          VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE' CHECK (statut IN ('ACTIVE', 'CLOTUREE')),
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 3. competences — Référentiel des compétences (une ligne par compétence)
--    Les synonymes (« Postgres » ≈ « PostgreSQL ») sont gérés par le micro-service IA.
-- ==============================================================================
CREATE TABLE competences (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    nom             VARCHAR(100)    NOT NULL UNIQUE,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 4. offre_competences — Association n,m entre offres et compétences
-- ==============================================================================
CREATE TABLE offre_competences (
    offre_id        UUID            NOT NULL REFERENCES offres(id) ON DELETE CASCADE,
    competence_id   UUID            NOT NULL REFERENCES competences(id) ON DELETE RESTRICT,
    type            VARCHAR(10)     NOT NULL CHECK (type IN ('REQUISE', 'SOUHAITEE')),
    PRIMARY KEY (offre_id, competence_id)
);

-- ==============================================================================
-- 5. candidatures — Dépôt d'un CV par un candidat sur une offre
--    Le PDF n'est PAS stocké en base : seul son chemin (cv_file_path) l'est.
-- ==============================================================================
CREATE TABLE candidatures (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    candidat_id         UUID            NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    offre_id            UUID            NOT NULL REFERENCES offres(id) ON DELETE CASCADE,
    cv_file_name        VARCHAR(255)    NOT NULL,
    cv_file_path        VARCHAR(500)    NOT NULL,
    cv_file_size_bytes  INTEGER         NOT NULL CHECK (cv_file_size_bytes > 0 AND cv_file_size_bytes <= 5242880),
    statut              VARCHAR(20)     NOT NULL DEFAULT 'EN_ATTENTE' CHECK (statut IN ('EN_ATTENTE', 'SHORTLIST', 'REFUSE')),
    statut_updated_at   TIMESTAMPTZ,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_candidature_unique UNIQUE (candidat_id, offre_id)
);

-- ==============================================================================
-- 6. ai_analyses — Trace immuable de chaque inférence du micro-service IA
--    Stockage hybride : métadonnées typées + payload JSON complet (JSONB).
-- ==============================================================================
CREATE TABLE ai_analyses (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    candidature_id      UUID            NOT NULL REFERENCES candidatures(id) ON DELETE CASCADE,
    model_version       VARCHAR(100)    NOT NULL,
    status              VARCHAR(20)     NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'success', 'failed')),
    score_global        NUMERIC(5,2)    CHECK (score_global >= 0 AND score_global <= 100),
    structured_output   JSONB,
    error_code          VARCHAR(50),
    latency_ms          INTEGER         CHECK (latency_ms >= 0),
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- Une analyse réussie doit obligatoirement contenir un score et une sortie JSON
    CONSTRAINT ck_analyse_success CHECK (
        status <> 'success' OR (score_global IS NOT NULL AND structured_output IS NOT NULL)
    ),
    -- Une analyse en échec doit indiquer la cause
    CONSTRAINT ck_analyse_failed CHECK (status <> 'failed' OR error_code IS NOT NULL)
);

-- ==============================================================================
-- 7. user_actions_log — Journal d'audit (optionnel, conseillé par l'enseignant)
--    ON DELETE SET NULL : l'historique est conservé même si le compte est supprimé.
-- ==============================================================================
CREATE TABLE user_actions_log (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID            REFERENCES users(id) ON DELETE SET NULL,
    action_type     VARCHAR(50)     NOT NULL,
    entity_id       UUID,
    details         JSONB,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ------------------------------------------------------------------------------
-- Déclencheurs updated_at
-- ------------------------------------------------------------------------------
CREATE TRIGGER trg_users_updated_at        BEFORE UPDATE ON users        FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_offres_updated_at       BEFORE UPDATE ON offres       FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_candidatures_updated_at BEFORE UPDATE ON candidatures FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ------------------------------------------------------------------------------
-- Index (les clés primaires et UNIQUE sont déjà indexées automatiquement)
-- ------------------------------------------------------------------------------
CREATE INDEX idx_offres_recruteur              ON offres (recruteur_id);
CREATE INDEX idx_offre_competences_competence  ON offre_competences (competence_id);
CREATE INDEX idx_candidatures_offre            ON candidatures (offre_id);
CREATE INDEX idx_ai_analyses_candidature_date  ON ai_analyses (candidature_id, created_at DESC);
CREATE INDEX idx_ai_analyses_output_gin        ON ai_analyses USING GIN (structured_output jsonb_path_ops);
CREATE INDEX idx_user_actions_log_user         ON user_actions_log (user_id, created_at DESC);

-- ------------------------------------------------------------------------------
-- Vue : dernière analyse de chaque candidature (classement du recruteur, US-07)
-- ------------------------------------------------------------------------------
CREATE VIEW v_classement_candidats AS
SELECT DISTINCT ON (c.id)
    c.offre_id,
    c.id                AS candidature_id,
    u.prenom || ' ' || u.nom AS candidat,
    c.statut            AS statut_candidature,
    a.status            AS statut_analyse,
    a.score_global,
    a.structured_output ->> 'recommandation' AS recommandation,
    a.created_at        AS analyse_le
FROM candidatures c
JOIN users u            ON u.id = c.candidat_id
LEFT JOIN ai_analyses a ON a.candidature_id = c.id
ORDER BY c.id, a.created_at DESC NULLS LAST;

COMMIT;

-- ==============================================================================
-- DONNÉES DE TEST (seed)
-- Mot de passe de tous les comptes : Password123!  (hash BCrypt, compatible Spring Security)
-- UUID fixes pour faciliter les tests et les démonstrations.
-- ==============================================================================
BEGIN;

-- Utilisateurs : 1 recruteur + 3 candidats
INSERT INTO users (id, email, hashed_password, nom, prenom, role) VALUES
('11111111-1111-1111-1111-111111111111', 'sarra.recruteur@smartrecruit.tn', '$2a$10$1sqSJx467azLrU4fmuedXuJJyzd//QGUtAVA7LQno40SpT2FFUdT2', 'Ben Ali',  'Sarra',  'RECRUTEUR'),
('22222222-2222-2222-2222-222222222221', 'amine.k@mail.com',               '$2a$10$1sqSJx467azLrU4fmuedXuJJyzd//QGUtAVA7LQno40SpT2FFUdT2', 'Kacem',    'Amine',  'CANDIDAT'),
('22222222-2222-2222-2222-222222222222', 'sami.t@mail.com',                '$2a$10$1sqSJx467azLrU4fmuedXuJJyzd//QGUtAVA7LQno40SpT2FFUdT2', 'Trabelsi', 'Sami',   'CANDIDAT'),
('22222222-2222-2222-2222-222222222223', 'youssef.m@mail.com',             '$2a$10$1sqSJx467azLrU4fmuedXuJJyzd//QGUtAVA7LQno40SpT2FFUdT2', 'Mansour',  'Youssef','CANDIDAT');

-- Référentiel de compétences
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

-- Offres publiées par Sarra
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

-- Candidatures (CV stockés sur disque, seul le chemin est enregistré)
INSERT INTO candidatures (id, candidat_id, offre_id, cv_file_name, cv_file_path, cv_file_size_bytes, statut) VALUES
('55555555-0000-0000-0000-000000000001', '22222222-2222-2222-2222-222222222221', '44444444-0000-0000-0000-000000000001', 'CV_Amine_Kacem.pdf',     'uploads/cv/55555555-0000-0000-0000-000000000001.pdf', 398112, 'SHORTLIST'),
('55555555-0000-0000-0000-000000000002', '22222222-2222-2222-2222-222222222222', '44444444-0000-0000-0000-000000000001', 'CV_Sami_Trabelsi.pdf',   'uploads/cv/55555555-0000-0000-0000-000000000002.pdf', 421888, 'EN_ATTENTE'),
('55555555-0000-0000-0000-000000000003', '22222222-2222-2222-2222-222222222223', '44444444-0000-0000-0000-000000000001', 'CV_Youssef_Mansour.pdf', 'uploads/cv/55555555-0000-0000-0000-000000000003.pdf', 287504, 'REFUSE'),
('55555555-0000-0000-0000-000000000004', '22222222-2222-2222-2222-222222222222', '44444444-0000-0000-0000-000000000002', 'CV_Sami_scan.pdf',       'uploads/cv/55555555-0000-0000-0000-000000000004.pdf', 1835008, 'EN_ATTENTE');

UPDATE candidatures SET statut_updated_at = CURRENT_TIMESTAMP WHERE statut <> 'EN_ATTENTE';

-- Analyses IA : 3 réussies, 1 en échec (CV scanné sans texte)
-- Formule v1 : score = 100 × (0,6 × requises + 0,2 × souhaitées + 0,2 × expérience)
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

-- Journal d'audit
INSERT INTO user_actions_log (user_id, action_type, entity_id, details) VALUES
('11111111-1111-1111-1111-111111111111', 'CREATION_OFFRE', '44444444-0000-0000-0000-000000000001', '{"titre": "Développeur Java Spring Boot"}'),
('22222222-2222-2222-2222-222222222222', 'DEPOT_CV',       '55555555-0000-0000-0000-000000000002', '{"offre": "Développeur Java Spring Boot"}'),
('11111111-1111-1111-1111-111111111111', 'CHANGEMENT_STATUT', '55555555-0000-0000-0000-000000000001', '{"nouveau_statut": "SHORTLIST"}');

COMMIT;
