#!/usr/bin/env bash
# GBL-021 — train candidates: for each internal artefact, compare the catalogue
# version with the last tag in its repo and the Central (repo1) proof.
# Read-only. Usage: ci/train-candidates.sh [--no-http]
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
WS="$ROOT/workspace-bom"
HTTP=1
[ "${1:-}" = "--no-http" ] && HTTP=0

echo "| alias | version | local tag | Central |"
echo "|---|---|---|---|"

awk '
  /^  [a-z0-9-]+:$/ { entry=$1; sub(":$","",entry) }
  /^    group:/ { group=$2 }
  /^    name:/ { name=$2 }
  /^    repo:/ { repo=$2; sub(/.*\//,"",repo) }
  /^    subdir:/ { subdir=$2 }
  /^    mode:/ { print entry"\t"group"\t"name"\t"repo"\t"subdir }
' "$WS/sources.yml" |
while IFS=$'\t' read -r alias group name repo subdir; do
  version=$(sed -n "/^$alias = \"/s/.*= \"\(.*\)\"/\1/p" "$WS/gradle/central/libs.versions.toml" | head -1)
  version=${version#v}
  [ -n "$version" ] || continue
  [ "$repo" = "workspace-bom" ] && dir="$WS" || dir="$ROOT/$repo"
  if git -C "$dir" tag --list "v$version" | grep -q .; then tag="v$version"; else tag="—"; fi
  http="—"
  if [ "$HTTP" = 1 ]; then
    path="${group//.//}/$name/$version/$name-$version.pom"
    http=$(curl -s --max-time 15 -o /dev/null -w "%{http_code}" "https://repo1.maven.org/maven2/$path" || echo 0)
  fi
  echo "| $alias | $version | $tag | $http |"
done
