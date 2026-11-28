--liquibase formatted sql

--changeset ilmira:notification-001
CREATE TABLE processed_messages (
    message_id   VARCHAR(255) PRIMARY KEY,
    processed_at TIMESTAMP    NOT NULL
);