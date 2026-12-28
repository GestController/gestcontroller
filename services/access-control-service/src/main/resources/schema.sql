CREATE TABLE IF NOT EXISTS access_decision (
    id VARCHAR(36) PRIMARY KEY,
    identity_id VARCHAR(128) NOT NULL,
    resource VARCHAR(128) NOT NULL,
    action VARCHAR(64) NOT NULL,
    decision VARCHAR(16) NOT NULL,
    reason VARCHAR(128) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS decision_outbox (
    id VARCHAR(36) PRIMARY KEY,
    decision_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    published_at TIMESTAMP
);
