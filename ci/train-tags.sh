#!/usr/bin/env bash
# GBL-021 D21.2 — produce build/workspace/tags.txt (alias tag) for the train lock.
#
# The lock records one `tag: vX.Y.Z` per artefact. `verifyTrainLockMatchesTags`
# needs the *pushed* tags: this script reads each source repo from `sources.yml`
# and asks `git ls-remote --tags` whether the lock's tag is actually pushed.
# Missing tags are reported on stderr (the guard then fails — as it should).
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
src="$root/sources.yml"
lock="$root/release/release.lock.yml"
out="${TRAIN_TAGS_OUT:-$root/build/workspace/tags.txt}"
mkdir -p "$(dirname "$out")"
: > "$out"

declare -A repo=()
alias=""
while IFS= read -r line; do
  if [[ "$line" =~ ^\ \ ([A-Za-z0-9._-]+):$ ]]; then
    alias="${BASH_REMATCH[1]}"
  fi
  if [[ "$line" =~ ^\ \ \ \ repo:\ (.*)$ ]]; then
    repo["$alias"]="${BASH_REMATCH[1]}"
  fi
done < "$src"

missing=0
alias=""
while IFS= read -r line; do
  if [[ "$line" =~ ^\ \ ([A-Za-z0-9._-]+):$ ]]; then
    alias="${BASH_REMATCH[1]}"
  fi
  if [[ "$line" =~ ^\ \ \ \ tag:\ (.*)$ ]]; then
    tag="${BASH_REMATCH[1]}"
    url="${repo[$alias]:-}"
    if [ -z "$url" ]; then
      echo "MISSING repo for '$alias' in sources.yml" >&2
      missing=$((missing + 1))
      continue
    fi
    if git ls-remote --tags "$url" "refs/tags/$tag" 2>/dev/null | grep -q "refs/tags/$tag$"; then
      echo "$alias $tag" >> "$out"
    else
      echo "MISSING pushed tag '$tag' for '$alias' ($url)" >&2
      missing=$((missing + 1))
    fi
  fi
done < "$lock"

count=$(wc -l < "$out" | tr -d ' ')
echo "train-tags: $count tag(s) pushed -> $out ($missing missing)" >&2
[ "$missing" -eq 0 ]
