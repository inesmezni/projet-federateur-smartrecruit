-- SmartRecruit — Schéma de la base de données (PostgreSQL 16)

BEGIN;

-- Mise à jour automatique de updated_at
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Utilisateurs (candidats et recruteurs)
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

-- Offres d'emploi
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

-- Référentiel des compétences
CREATE TABLE competences (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    nom             VARCHAR(100)    NOT NULL UNIQUE,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Compétences demandées par chaque offre (relation n,m)
CREATE TABLE offre_competences (
    offre_id        UUID            NOT NULL REFERENCES offres(id) ON DELETE CASCADE,
    competence_id   UUID            NOT NULL REFERENCES competences(id) ON DELETE RESTRICT,
    type            VARCHAR(10)     NOT NULL CHECK (type IN ('REQUISE', 'SOUHAITEE')),
    PRIMARY KEY (offre_id, competence_id)
);

-- Candidatures (seul le chemin du CV est stocké)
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

-- Résultats du micro-service IA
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
    CONSTRAINT ck_analyse_success CHECK (
        status <> 'success' OR (score_global IS NOT NULL AND structured_output IS NOT NULL)
    ),
    CONSTRAINT ck_analyse_failed CHECK (status <> 'failed' OR error_code IS NOT NULL)
);

-- Journal des actions
CREATE TABLE user_actions_log (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID            REFERENCES users(id) ON DELETE SET NULL,
    action_type     VARCHAR(50)     NOT NULL,
    entity_id       UUID,
    details         JSONB,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Triggers updated_at
CREATE TRIGGER trg_users_updated_at        BEFORE UPDATE ON users        FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_offres_updated_at       BEFORE UPDATE ON offres       FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_candidatures_updated_at BEFORE UPDATE ON candidatures FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Index
CREATE INDEX idx_offres_recruteur              ON offres (recruteur_id);
CREATE INDEX idx_offre_competences_competence  ON offre_competences (competence_id);
CREATE INDEX idx_candidatures_offre            ON candidatures (offre_id);
CREATE INDEX idx_ai_analyses_candidature_date  ON ai_analyses (candidature_id, created_at DESC);
CREATE INDEX idx_ai_analyses_output_gin        ON ai_analyses USING GIN (structured_output jsonb_path_ops);
CREATE INDEX idx_user_actions_log_user         ON user_actions_log (user_id, created_at DESC);

-- Dernière analyse de chaque candidature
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
