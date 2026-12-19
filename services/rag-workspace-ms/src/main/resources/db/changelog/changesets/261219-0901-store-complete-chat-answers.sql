-- liquibase formatted sql

-- changeset obcidian:261219-0901-chat-content-text
ALTER TABLE messages ALTER COLUMN content TYPE TEXT;
