--liquibase formatted sql

--changeset ilmira:005-1
DROP TABLE outbox_messages;

--changeset ilmira:005-2
CREATE TABLE outbox_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    aggregate_type VARCHAR(255) NOT NULL,
    aggregate_id VARCHAR(255) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at TIMESTAMP
);

--changeset ilmira:005-3
CREATE INDEX idx_outbox_unsent
    ON outbox_events (created_at)
    WHERE sent_at IS NULL;