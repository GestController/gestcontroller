CREATE TABLE IF NOT EXISTS policy_rule (
    id VARCHAR(36) PRIMARY KEY,
    identity_id VARCHAR(128) NOT NULL,
    resource VARCHAR(128) NOT NULL,
    action VARCHAR(64) NOT NULL,
    effect VARCHAR(16) NOT NULL
);
