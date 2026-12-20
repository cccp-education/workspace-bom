#!/usr/bin/env bash
# GBL-026 US-1 — produce build/workspace/tags-remote.txt for `verifyTagCommitIdentity`.
#
# A train spans several repositories and their tag namespaces collide (`v0.0.2`
# exists in api-key-pool, planner, readme…). A single flat `git ls-remote` map
# would let one borough shadow another, so the snapshot is written **per repo**:
# every block starts with `# repo: <url>` and holds that repository's raw
# `git ls-remote --tags` output.
#
# Usage: ci/train-tags-remote.sh   (TRAIN_TAGS_REMOTE_OUT overrides the path)
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
src="$root/sources.yml"
out="${TRAIN_TAGS_REMOTE_OUT:-$root/build/workspace/tags-remote.txt}"
mkdir -p "$(dirname "$out")"
: > "$out"

repos="$(awk '/^    repo: /{print $2}' "$src" | awk '!seen[$0]++')"
if [ -z "$repos" ]; then
  echo "train-tags-remote: no repo in $src" >&2
  exit 1
fi

missing=0
while IFS= read -r url; do
  [ -n "$url" ] || continue
  printf '# repo: %s\n' "$url" >> "$out"
  if ! git ls-remote --tags "$url" >> "$out" 2>/dev/null; then
    echo "MISSING repo '$url'" >&2
    missing=$((missing + 1))
  fi
done <<< "$repos"

count=$(grep -c '^# repo: ' "$out" | tr -d ' ')
echo "train-tags-remote: $count repo(s) -> $out ($missing missing)" >&2
[ "$missing" -eq 0 ]
