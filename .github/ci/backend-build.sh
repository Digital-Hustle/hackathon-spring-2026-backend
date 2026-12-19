#!/usr/bin/env bash
set -Eeuo pipefail
repo=$(cd -- "$(dirname -- "$0")/../.." && pwd -P)
starter=${1:?Path to exception-starter checked out at pinned revision}
starter=$(cd -- "$starter" && pwd -P)
: "${CI_DB_PORT:?Loopback PostgreSQL port is required}"
: "${CI_DB_USER:?Isolated CI database role is required}"
: "${CI_DB_PASSWORD:?Isolated CI database password is required}"
gradle_bin=${GRADLE_BIN:-gradle}
cd -- "$repo"
common=(--no-daemon --configure-on-demand --include-build "$starter")
(
  export SPRING_CONFIG_LOCATION="file:$repo/.github/ci/auth-test.yml"
  export SPRING_DATASOURCE_URL="jdbc:postgresql://127.0.0.1:$CI_DB_PORT/auth_db?currentSchema=auth_user"
  export SPRING_DATASOURCE_USERNAME="$CI_DB_USER" SPRING_DATASOURCE_PASSWORD="$CI_DB_PASSWORD"
  export SECURITY_JWT_SECRET
  SECURITY_JWT_SECRET=$(python3 -c 'import secrets; print(secrets.token_urlsafe(64))')
  "$gradle_bin" "${common[@]}" :services:auth-ms:test :services:auth-ms:bootJar
)
(
  export OBCIDIAN_TEST_JDBC_URL="jdbc:postgresql://127.0.0.1:$CI_DB_PORT/rag_workspace_db"
  export OBCIDIAN_TEST_DB_USER="$CI_DB_USER" OBCIDIAN_TEST_DB_PASSWORD="$CI_DB_PASSWORD"
  # The test uses disposable SQL tables; compile must never invoke the separate legacy migration task.
  "$gradle_bin" "${common[@]}" :services:rag-workspace-ms:test :services:rag-workspace-ms:bootJar \
    :services:gateway-server:bootJar -x :services:rag-workspace-ms:update
)
python3 "$repo/.github/ci/require-test-evidence.py"
