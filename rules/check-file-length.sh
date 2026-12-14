#!/usr/bin/env bash
#
# Enforces the Kotlin file-size budget from kotlin-conventions.md (R2):
# target 250 lines, hard limit 300. Generated code and build output are ignored.
#
# Portable: copy next to the rules file and run from any repository root.
#   ./rules/check-file-length.sh            # checks the current directory
#   ./rules/check-file-length.sh path/to/repo
#
set -uo pipefail

ROOT="${1:-.}"
WARN_LINES=250
FAIL_LINES=300
status=0
count=0
worst=0

while IFS= read -r file; do
    lines=$(wc -l < "$file")
    lines=$((lines))
    count=$((count + 1))
    [ "$lines" -gt "$worst" ] && worst=$lines

    if [ "$lines" -gt "$FAIL_LINES" ]; then
        echo "FAIL  ${lines} lines (limit ${FAIL_LINES}): ${file#./}"
        status=1
    elif [ "$lines" -gt "$WARN_LINES" ]; then
        echo "warn  ${lines} lines (target ${WARN_LINES}): ${file#./}"
    fi
done < <(find "$ROOT" -type f -name '*.kt' \
    -not -path '*/build/*' \
    -not -path '*/.gradle/*' \
    -not -path '*/generated/*' \
    -not -path '*/.git/*' | sort)

if [ "$status" -eq 0 ]; then
    echo "Kotlin file length OK: ${count} files, largest ${worst} lines (target ${WARN_LINES}, limit ${FAIL_LINES})."
else
    echo "Kotlin file length budget exceeded — split the files above by responsibility." >&2
fi

exit "$status"
