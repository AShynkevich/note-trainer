#!/usr/bin/env bash
#
# Claude Code PostToolUse hook (wired in .claude/settings.json).
#
# Runs after Edit / Write / MultiEdit: feeds the edited Kotlin file to rules/check-kotlin-rules.sh.
# Exit code 2 is special for Claude Code — stderr goes back to the agent, so a violation is fixed in
# the same step instead of being left for review.
#
set -uo pipefail

file_path="$(python3 -c '
import json, sys
try:
    data = json.load(sys.stdin)
    print(data.get("tool_input", {}).get("file_path") or "")
except Exception:
    print("")
')"

[ -n "$file_path" ] || exit 0
case "$file_path" in
    *.kt) ;;
    *) exit 0 ;;
esac
[ -f "$file_path" ] || exit 0

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"

rc=0
output="$("$repo_root"/rules/check-kotlin-rules.sh "$file_path" 2>&1)" || rc=$?

if [ "$rc" -ne 0 ]; then
    printf '%s\n' "$output" | grep -v '^Kotlin rules OK\.$' >&2
    exit 2
fi

exit 0
