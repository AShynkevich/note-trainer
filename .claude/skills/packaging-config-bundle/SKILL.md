---
name: packaging-config-bundle
description: Use when the project's rules, hooks, settings or skills change and the portable bundle kept in the owner's configuration catalog must be refreshed, or when a bundle like this should be produced for another project.
---

# Packaging the portable config bundle

The portable bundle is **not part of this repository**. The owner keeps it outside the project, in a
configuration catalog repository, and copies it into other projects by hand. This project must not
reference that location: no hardcoded sibling paths in skills, docs or scripts. The folder name alone
may appear in `.gitignore`, so a local copy is never committed.

Ask the owner where the bundle lives for this session and pass it as an environment variable:

```bash
BUNDLE_DIR=/path/to/ai-android-compose-config-template
```

The bundle mirrors the project layout (`rules/`, `.claude/`) so that copying its contents into another
repository applies everything at once. The catalog repository may have its own rules (no commits or
pushes without approval, do not move or rename folders, do not touch other configurations) — respect
them, and touch only the one folder you are refreshing.

## When to use

- `rules/`, `.claude/settings.json`, `.claude/hooks/` or `.claude/skills/` changed in this project.
- The owner asks to refresh the bundle or to produce one for another project.
- The bundle is suspected to be stale.

## Bundle layout

```
ai-android-compose-config-template/
├── README.md                     guide for the agent applying the bundle
├── rules/
│   ├── kotlin-conventions.md
│   ├── agent-workflow.md
│   └── check-kotlin-rules.sh
└── .claude/
    ├── settings.json
    ├── hooks/{check-kotlin-file.sh, guard-sensitive-files.sh}
    └── skills/{adaptive-ui-verification, android-release, packaging-config-bundle}
```

## Refresh procedure

1. **Sync from the live configuration** — the bundle is a copy, never a second source of truth:

   ```bash
   bundle="${BUNDLE_DIR:?Set BUNDLE_DIR to the bundle folder (ask the owner)}"
   [ -d "$bundle" ] || { echo "bundle not found: $bundle"; exit 1; }
   rm -rf "$bundle/rules" "$bundle/.claude/hooks" "$bundle/.claude/skills"
   mkdir -p "$bundle/rules" "$bundle/.claude/hooks" "$bundle/.claude/skills"
   cp rules/* "$bundle/rules/"
   cp .claude/settings.json "$bundle/.claude/"
   cp .claude/hooks/* "$bundle/.claude/hooks/"
   cp -R .claude/skills/* "$bundle/.claude/skills/"
   chmod +x "$bundle/rules/"*.sh "$bundle/.claude/hooks/"*.sh
   ```

   Keep the bundle's `README.md` — do not copy it over; update it by hand when behaviour changes.
   This skill itself is synced like any other skill, so the copy in the bundle stays identical.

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

4. **Update `$bundle/README.md`** when any of these changed: rule wording, new rule files, new
   forbidden patterns, new hooks, new skills, the apply/verify commands, thresholds.

5. **Report the delta** — what was refreshed, what changed in behaviour, whether the bundle is in sync,
   and the `git status` of both repositories. Commit only when the owner asks.

## Guardrails

- **Never hardcode the bundle location** (the external path) in project files; take it from
  `BUNDLE_DIR` for the session. The folder *name* alone is fine in `.gitignore`.
- Never rename or move the project's own `rules/` or `.claude/`, and never move or rename folders in the
  catalog repository.
- Never commit: `.gitignore` lists the bundle folder name so a local copy is never committed; the
  catalog repository is committed by the owner.
- Never let the bundle drift ahead of the project (a bundle with newer rules than the project is a bug).
- Keep the bundle self-contained: no references to this project's package names, versions or module
  names beyond examples.
- If a skill is added or changed in the project, sync it to the bundle **and** mention it in the
  README's contents table.
- Do not touch other configurations in the catalog while refreshing this one.

## Definition of done

- [ ] `diff` steps above printed "bundle in sync".
- [ ] The temporary-project check produced the expected failures and exit codes.
- [ ] Bundle `README.md` matches the current behaviour (commands, paths, rule table).
- [ ] Nothing staged or committed in either repository.
