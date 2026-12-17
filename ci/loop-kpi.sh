#!/usr/bin/env bash
# GBL-020/021 — loop KPIs (measured, not declared). Read-only.
# Usage: ci/loop-kpi.sh [days]   (default 7)
set -euo pipefail
DAYS="${1:-7}"
SINCE="${DAYS} days ago"

echo "# Loop KPIs — last ${DAYS} days"
echo

echo "## Releases (this repo)"
TOTAL=$(git tag --list | wc -l | tr -d ' ')
CUTOFF=$(date -d "$SINCE" +%s)
RECENT=$(git for-each-ref --format='%(creatordate:iso8601)' refs/tags \
  | while read -r d; do
      [ -n "$d" ] || continue
      ts=$(date -d "$d" +%s 2>/dev/null || echo 0)
      [ "$ts" -ge "$CUTOFF" ] && echo x
    done | wc -l | tr -d ' ')
echo "- tags total: ${TOTAL}, created in window: ${RECENT}"

echo
echo "## Commits (this repo)"
COMMITS=$(git log --since="$SINCE" --oneline | wc -l | tr -d ' ')
BUMPS=$(git log --since="$SINCE" --oneline | grep -ciE 'bump|catalog|release' || true)
echo "- commits: ${COMMITS}, release-plumbing: ${BUMPS}"

echo
echo "## Integration lock"
if [ -f sources.lock.yml ]; then
  echo "- pinned sources: $(grep -c 'ref:' sources.lock.yml || true)"
else
  echo "- no working-tree lock (everything is affected)"
fi

echo
echo "## CI runs (workspace-bom)"
if command -v gh >/dev/null 2>&1; then
  gh run list --repo cccp-education/workspace-bom --limit 100 \
    --json event,createdAt,displayTitle \
    --jq "(now - (${DAYS}*86400)) as \$since | [.[] | select((.createdAt|fromdateiso8601) >= \$since)] as \$runs | [\"- runs in window: \(\$runs|length)\", \"- push-triggered: \(\$runs|map(select(.event==\"push\"))|length)\", \"- manual: \(\$runs|map(select(.event==\"workflow_dispatch\"))|length)\", \"- documentation-titled: \(\$runs|map(select(.displayTitle|test(\"docs|adoc|closure\";\"i\")))|length)\"] | .[]" \
    | sed 's/^/  /'
else
  echo "- gh unavailable"
fi
