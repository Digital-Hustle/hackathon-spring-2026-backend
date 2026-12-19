-- liquibase formatted sql

-- changeset obcidian:261219-0900-workspace-owner
ALTER TABLE workspaces ADD COLUMN owner_id UUID;
CREATE INDEX idx_workspaces_owner_id ON workspaces (owner_id);
-- Old rows remain unowned and unavailable. Adoption requires a separate authorized migration.
