#!/usr/bin/env bash
#
# Claude Code PreToolUse hook (wired in .claude/settings.json).
#
# Blocks Edit / Write on files that hold signing material or machine-specific paths. The agent has no
# business changing these; the owner manages them by hand. Exit code 2 rejects the tool call and shows
# the message to the agent.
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
    */keystore/*|*/keystore.properties|*.jks|*.keystore|*/local.properties)
        echo "Refusing to edit '$file_path': it holds signing material or a machine-specific SDK path. Ask the owner to change it by hand." >&2
        exit 2
        ;;
esac

exit 0
