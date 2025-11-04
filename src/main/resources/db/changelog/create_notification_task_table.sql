-- liquibase formatted sql


-- changeset AntonS:1

CREATE TABLE IF NOT EXISTS create_notification_task_table (

    id BIGSERIAL PRIMARY KEY,
    chat_id BIGINT NOT NULL,
    message_text TEXT NOT NULL,
    notification_date_time TIMESTAMP NOT NULL,
    status TEXT NOT NULL DEFAULT 'Pending'

);