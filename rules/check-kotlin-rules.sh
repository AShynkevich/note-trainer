#!/usr/bin/env bash
#
# Mechanical checks for rules/kotlin-conventions.md.
#
#   ./rules/check-kotlin-rules.sh <file-or-directory> [...]
#
# Covers what can be checked without a compiler:
#   R1 — wildcard imports, !!, GlobalScope, printStackTrace, System.out, Thread.sleep in app code
#   R2 — the 250/300 line budget
#   R3 — unused imports (conservative: operator functions and delegation hooks are skipped)
#
# Exit code 2 means at least one violation. `note:` lines are advisory only.
# Style rules that need real analysis (getter/setter pairs, scope-function abuse) are not here —
# they belong to detekt/ktlint in CI.
#
set -uo pipefail

WARN_LINES=250
FAIL_LINES=300
status=0

# Imported symbols that are used implicitly and never appear in the source text.
IMPLICIT_SYMBOLS="getValue setValue provideDelegate component1 component2 component3 component4
component5 plus minus times div rem inc dec unaryPlus unaryMinus not contains rangeTo rangeUntil
compareTo invoke iterator hasNext next equals hashCode toString"

is_implicit() {
    local symbol="$1"
    for known in $IMPLICIT_SYMBOLS; do
        [ "$symbol" = "$known" ] && return 0
    done
    return 1
}

check_file() {
    local file="$1"
    local lines
    lines=$(wc -l < "$file" | tr -d ' ')

    if [ "$lines" -gt "$FAIL_LINES" ]; then
        echo "FAIL $file: $lines lines, hard limit $FAIL_LINES (R2)"
        status=2
    elif [ "$lines" -gt "$WARN_LINES" ]; then
        echo "note $file: $lines lines, target $WARN_LINES (R2)"
    fi

    # R1: banned constructs, ignoring comment-only lines.
    local pattern
    for pattern in \
        '^import .*\.\*$|wildcard import' \
        '!!|non-null assertion' \
        'GlobalScope|GlobalScope' \
        'printStackTrace|printStackTrace' \
        'System\.out\.|System.out'
    do
        local regex="${pattern%%|*}"
        local label="${pattern##*|}"
        while IFS= read -r hit; do
            echo "FAIL $file:$hit — $label (R1)"
            status=2
        done < <(grep -nE "$regex" "$file" | grep -vE '^[0-9]+: *(\*|//)' || true)
    done

    # R1: blocking the main thread is only acceptable in tests.
    case "$file" in
        */src/test/*|*/src/androidTest/*) ;;
        *)
            while IFS= read -r hit; do
                echo "FAIL $file:$hit — Thread.sleep in app code (R1)"
                status=2
            done < <(grep -nE 'Thread\.sleep\(' "$file" | grep -vE '^[0-9]+: *(\*|//)' || true)
            ;;
    esac

    # R3: unused imports. Conservative — a symbol used only in KDoc counts as used.
    while IFS= read -r import_line; do
        local rest symbol
        rest="${import_line#import }"
        case "$rest" in
            *" as "*) symbol="${rest##* as }" ;;   # aliased import: track the alias
            *"*") continue ;;                      # wildcard imports are reported by R1 above
            *) symbol="${rest##*.}" ;;             # a.b.C -> C
        esac
        symbol="${symbol//\`/}"
        [ -n "$symbol" ] || continue
        is_implicit "$symbol" && continue
        if [ "$(grep -vE '^import ' "$file" | grep -cE "\\b${symbol}\\b")" -eq 0 ]; then
            echo "FAIL $file: unused import '$symbol' (R3)"
            status=2
        fi
    done < <(grep -E '^import ' "$file" || true)
}

while IFS= read -r target; do
    if [ -d "$target" ]; then
        while IFS= read -r file; do
            check_file "$file"
        done < <(find "$target" -type f -name '*.kt' \
            -not -path '*/build/*' -not -path '*/.gradle/*' -not -path '*/generated/*' | sort)
    elif [ -f "$target" ] && [ "${target##*.}" = "kt" ]; then
        check_file "$target"
    fi
done < <(printf '%s\n' "$@" | sed '/^$/d')

if [ "$status" -eq 0 ]; then
    echo "Kotlin rules OK."
fi
exit "$status"
