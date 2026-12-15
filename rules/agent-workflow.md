# Agent workflow

How an agent works in a repository owned by a human. Portable: copy `rules/` into a project and import
this file from its `CLAUDE.md` / `AGENTS.md`:

```
@rules/agent-workflow.md
```

## Commits and pushes need an explicit instruction

- **Never commit or push on your own initiative.** A green build, a finished refactor or "everything
  looks done" is not permission.
- Make the change, show what changed (files, diff, verification), then stop and wait for the owner:
  "commit", "push", "PR".
- `"commit"` means commit only, `"push"` means push only — do exactly what was asked, nothing more.
- Before committing, check what is staged: never sweep in unrelated files, build output, the portable
  config bundle, or secrets (`keystore*`, `*.jks`, `*.keystore`, `local.properties`, `.env`).

## Branches

- Commit only to the branch that is checked out.
- Never move, reset or push the default branch (`main`) from an agent session; changes reach it through a
  merged pull request.
- Push only the working branch, and only when asked. Tags and releases are created on the default
  branch after the merge.
- If the owner asks for a step that is deliberately reserved for humans (merge, tag, release, editing
  signing material), prepare it and hand over the exact commands instead of running them.

## When the owner says "commit"

1. Stage only the intended files (explicit paths or `git add -p`), never `git add -A` blindly.
2. Re-read `git status` and the staged diff for secrets, ignore-rule violations and stray files.
3. Write a message that says *why*, not only *what*; one logical change per commit when possible.
4. Report the commit hash and what remains uncommitted or unpushed.

## Pull requests

- One PR per branch. The body states behaviour changes and how they were verified.
- Do not merge the PR unless the owner asks.
