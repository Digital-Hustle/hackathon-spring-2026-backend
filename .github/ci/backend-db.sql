-- Isolated GitHub Actions database service only; run once on its fresh volume.
CREATE DATABASE auth_db;
CREATE DATABASE rag_workspace_db;
\connect auth_db
CREATE SCHEMA auth_user;
\connect rag_workspace_db
CREATE EXTENSION vector;
CREATE SCHEMA rag;
