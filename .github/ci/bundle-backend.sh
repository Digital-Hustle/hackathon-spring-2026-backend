#!/usr/bin/env bash
set -Eeuo pipefail
repo=$(cd -- "$(dirname -- "$0")/../.." && pwd -P)
cd "$repo"
source_sha=$(git rev-parse --verify HEAD)
[[ "$source_sha" =~ ^[0-9a-f]{40}$ ]] || { echo 'Invalid source commit' >&2; exit 2; }
out="$repo/.ci-dist"
mkdir -p "$out"
work=$(mktemp -d)
cleanup() { rm -r -- "$work"; }; trap cleanup EXIT
folder="obcidian-backend-${source_sha}"
mkdir -p "$work/$folder/services" "$work/$folder/local-demo"
for service in auth-ms rag-workspace-ms gateway-server; do
  jar="$repo/services/$service/build/libs/$service-0.0.1-SNAPSHOT.jar"
  unzip -tq "$jar" > /dev/null
  cp -- "$jar" "$work/$folder/services/$service.jar"
done
cp -- deploy/local-demo/{auth.yml,gateway.yml,rag.yml,ollama_compat.py,README.md} "$work/$folder/local-demo/"
printf '%s\n' "$source_sha" > "$work/$folder/SOURCE-COMMIT.txt"
(
 cd "$work/$folder"
 sha256sum services/*.jar local-demo/* > SHA256SUMS
)
# No original config files, source, database state, credentials or job logs in the delivery bundle.
# The SHA appears in both the artifact name and the manifest; checksum includes all bytes of the outer archive.
source_epoch=$(git show -s --format=%ct "$source_sha")
[[ "$source_epoch" =~ ^[0-9]+$ ]]
tar --format=posix --sort=name --pax-option=delete=atime,delete=ctime \
    --mtime="@$source_epoch" --owner=0 --group=0 --numeric-owner --mode='u+rwX,go+rX,go-w' \
    -C "$work" -cf - "$folder" | gzip -n > "$out/$folder.tar.gz"
(cd "$out"; sha256sum "$folder.tar.gz" > "$folder.tar.gz.sha256"; sha256sum --strict -c "$folder.tar.gz.sha256")
