CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(32) NOT NULL CHECK (role IN ('HIRING_MANAGER', 'RECRUITER', 'ADMIN')),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE user_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    token_family_id UUID NOT NULL,
    device_info VARCHAR(512),
    ip_address VARCHAR(64),
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at TIMESTAMPTZ NOT NULL,
    last_used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_sessions_user_id ON user_sessions(user_id);
CREATE INDEX idx_sessions_family_id ON user_sessions(token_family_id);
CREATE INDEX idx_sessions_expires_at ON user_sessions(expires_at);

CREATE TABLE candidates (
    id UUID PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    phone VARCHAR(40),
    current_title VARCHAR(120),
    company VARCHAR(120),
    location VARCHAR(120) NOT NULL,
    years_of_experience INTEGER NOT NULL CHECK (years_of_experience >= 0),
    status VARCHAR(32) NOT NULL DEFAULT 'NEW'
        CHECK (status IN ('NEW', 'IN_REVIEW', 'SHORTLISTED', 'REJECTED', 'HIRED')),
    availability VARCHAR(40) NOT NULL,
    search_text TEXT GENERATED ALWAYS AS (lower(
        coalesce(full_name, '') || ' ' || coalesce(email, '') || ' ' ||
        coalesce(current_title, '') || ' ' || coalesce(company, '') || ' ' || coalesce(location, '')
    )) STORED,
    version BIGINT NOT NULL DEFAULT 0,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID NOT NULL REFERENCES users(id),
    updated_by UUID NOT NULL REFERENCES users(id),
    CONSTRAINT ck_candidates_deleted_at CHECK (
        (deleted = FALSE AND deleted_at IS NULL) OR (deleted = TRUE AND deleted_at IS NOT NULL)
    )
);
CREATE UNIQUE INDEX uq_candidates_live_email ON candidates(lower(email)) WHERE deleted = FALSE;
CREATE INDEX idx_candidates_status ON candidates(status) WHERE deleted = FALSE;
CREATE INDEX idx_candidates_location ON candidates(location) WHERE deleted = FALSE;
CREATE INDEX idx_candidates_experience ON candidates(years_of_experience) WHERE deleted = FALSE;
CREATE INDEX idx_candidates_created_at ON candidates(created_at DESC) WHERE deleted = FALSE;
CREATE INDEX idx_candidates_search_trgm ON candidates USING GIN (search_text gin_trgm_ops) WHERE deleted = FALSE;

CREATE TABLE candidate_skills (
    candidate_id UUID NOT NULL REFERENCES candidates(id) ON DELETE CASCADE,
    skill VARCHAR(60) NOT NULL,
    PRIMARY KEY (candidate_id, skill)
);
CREATE INDEX idx_candidate_skills_skill ON candidate_skills(skill);
