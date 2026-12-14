---
name: packaging-config-bundle
description: Use when the project's rules, hooks, settings or skills change and the portable bundle must be refreshed, or when a bundle like this should be produced for another project.
---

# Packaging the portable config bundle

The project keeps a self-contained copy of its agent configuration in
`ai-android-compose-config-teplate/` (gitignored — it is a deliverable, not project source). The bundle
mirrors the project layout exactly so that copying its contents into another repository applies
everything at once.

## When to use

- `rules/`, `.claude/settings.json`, `.claude/hooks/` or `.claude/skills/` changed in this project.
- The owner asks for a bundle to take to another project.
- The bundle is suspected to be stale (rules easier than the project's, missing hook, old README).

## Bundle layout

```
ai-android-compose-config-teplate/
├── README.md                     guide for the agent applying the bundle
├── rules/
│   ├── kotlin-conventions.md
│   └── check-kotlin-rules.sh
└── .claude/
    ├── settings.json
    ├── hooks/{check-kotlin-file.sh, guard-sensitive-files.sh}
    └── skills/{adaptive-ui-verification, android-release}
```

## Refresh procedure

1. **Sync from the live configuration** — the bundle is a copy, never a second source of truth:

   ```bash
   bundle=ai-android-compose-config-teplate
   rm -rf "$bundle/rules" "$bundle/.claude/hooks" "$bundle/.claude/skills"
   mkdir -p "$bundle/rules" "$bundle/.claude/hooks" "$bundle/.claude/skills"
   cp rules/* "$bundle/rules/"
   cp .claude/settings.json "$bundle/.claude/"
   cp .claude/hooks/* "$bundle/.claude/hooks/"
   cp -R .claude/skills/* "$bundle/.claude/skills/"
   chmod +x "$bundle/rules/"*.sh "$bundle/.claude/hooks/"*.sh
   ```

   Keep `README.md` — do not copy it over, update it by hand when behaviour changes.

2. **Prove the copy is identical** (this is the acceptance criterion):

   ```bash
   diff -r rules "$bundle/rules" \
     && diff .claude/settings.json "$bundle/.claude/settings.json" \
     && diff -r .claude/hooks "$bundle/.claude/hooks" \
     && diff -r .claude/skills "$bundle/.claude/skills" \
     && echo "bundle in sync"
   ```

3. **Check the bundle actually works in isolation** — the hooks resolve `../../rules` relative to
   themselves, so a broken layout must fail here, not in the target project:

   ```bash
   tmp=$(mktemp -d)
   mkdir -p "$tmp/app/src/main/java/demo"
   cp -R "$bundle/." "$tmp/"
   printf 'package demo\n\nfun f(a: Int): Int = a!!\n' > "$tmp/app/src/main/java/demo/Dirty.kt"
   "$tmp/rules/check-kotlin-rules.sh" "$tmp/app/src"                       # expect FAIL + exit 2
   echo '{"tool_input":{"file_path":"'"$tmp"'/app/src/main/java/demo/Dirty.kt"}}' \
     | "$tmp/.claude/hooks/check-kotlin-file.sh"                            # expect violations
   echo '{"tool_input":{"file_path":"'"$tmp"'/keystore.properties"}}' \
     | "$tmp/.claude/hooks/guard-sensitive-files.sh"                        # expect exit 2
   rm -rf "$tmp"
   ```

4. **Update `README.md`** when any of these changed: rule wording, new forbidden patterns, new hooks,
   new skills, the install/verify commands, thresholds.

5. **Report the delta** — what was refreshed, what changed in behaviour, and whether the bundle is in
   sync. Commit only when the owner asks; the bundle itself stays gitignored.

## Guardrails

- Never rename or move the project's own `rules/` or `.claude/` while packaging; the bundle is a copy.
- Never commit the bundle: `.gitignore` contains `ai-android-compose-config-teplate/`.
- Never let the bundle drift ahead of the project (a bundle with newer rules than the project is a bug).
- Keep the bundle self-contained: no references to this project's package names, versions or module
  names beyond examples.
- If a skill is added to the project, add it to the bundle's `.claude/skills/` **and** mention it in the
  README's contents table.

## Definition of done

- [ ] `diff` steps above printed "bundle in sync".
- [ ] The temporary-project check produced the expected failures and exit codes.
- [ ] `README.md` matches the current behaviour (commands, paths, rule table).
- [ ] Nothing in the bundle is staged in git.
