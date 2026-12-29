CREATE TABLE IF NOT EXISTS recent_access_decision (
    event_id VARCHAR(36) PRIMARY KEY,
    decision_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    version INTEGER NOT NULL,
    occurred_at TIMESTAMP NOT NULL,
    identity_id VARCHAR(128) NOT NULL,
    resource VARCHAR(128) NOT NULL,
    action VARCHAR(64) NOT NULL,
    decision VARCHAR(16) NOT NULL,
    reason VARCHAR(128) NOT NULL,
    consumed_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_recent_access_decision_occurred_at
    ON recent_access_decision (occurred_at DESC);
