CREATE TABLE auth_schema.users (
    id                   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id            UUID         NOT NULL,
    email                VARCHAR(255) NOT NULL,
    password_hash        VARCHAR(255),
    first_name           VARCHAR(100),
    last_name            VARCHAR(100),
    user_type            VARCHAR(20)  NOT NULL,
    email_verified       BOOLEAN      NOT NULL DEFAULT FALSE,
    failed_login_attempts INT         NOT NULL DEFAULT 0,
    locked_until         TIMESTAMPTZ,
    last_login_at        TIMESTAMPTZ,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE(tenant_id, email)
);

CREATE INDEX idx_users_tenant ON auth_schema.users(tenant_id);

ALTER TABLE auth_schema.users ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation_users ON auth_schema.users
    USING (tenant_id = current_setting('app.tenant_id', true)::UUID);

CREATE TABLE auth_schema.refresh_tokens (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id   UUID         NOT NULL,
    user_id     UUID         NOT NULL,
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked_at  TIMESTAMPTZ,
    replaced_by UUID,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_refresh_tokens_user ON auth_schema.refresh_tokens(tenant_id, user_id);
CREATE INDEX idx_refresh_tokens_hash ON auth_schema.refresh_tokens(token_hash);
