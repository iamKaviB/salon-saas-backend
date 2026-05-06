CREATE TABLE tenant_schema.tenants (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    subdomain   VARCHAR(63)  UNIQUE NOT NULL,
    custom_domain VARCHAR(253) UNIQUE,
    business_name VARCHAR(255) NOT NULL,
    plan_tier   VARCHAR(50)  NOT NULL DEFAULT 'STARTER',
    status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    timezone    VARCHAR(50)  NOT NULL DEFAULT 'UTC',
    currency    VARCHAR(3)   NOT NULL DEFAULT 'USD',
    settings    JSONB        NOT NULL DEFAULT '{}'::jsonb,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_subdomain_format CHECK (subdomain ~ '^[a-z0-9][a-z0-9-]*[a-z0-9]$')
);

CREATE INDEX idx_tenants_subdomain ON tenant_schema.tenants(subdomain);
CREATE INDEX idx_tenants_status    ON tenant_schema.tenants(status);
