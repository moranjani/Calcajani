---
description: Write and commit a structured session log for a task to docs/logs/<task-id>-session-log.md
argument-hint: <task-id>, e.g. T2
---

Create a session log for task **$ARGUMENTS** and commit it on the current branch.

## 1. Gather the facts
- Current branch: `git branch --show-current`. Record it, and the task's `Branch:` value from `docs/tasks.md` if it exists.
- Commits for this task: `git log --oneline calcajani-dev..HEAD` (or the task branch's log). Record the hashes and messages.
- Test results: take them from this session's `./gradlew testDebugUnitTest` and `./gradlew assembleDebug` runs. Do not invent numbers. If a run is not in this session, say so.
- Sub-agent work: take it from this session's `android-dev`, `android-qa` and `android-reviewer` runs. Summarize only what each one actually did.

## 2. Write `docs/logs/$ARGUMENTS-session-log.md`

Use exactly these sections, in this order:

```
# Session log: $ARGUMENTS

## Task & branch
- Task: <id and title from docs/tasks.md>
- Branch: <current branch>
- Date: <today's date, YYYY-MM-DD>
- Commits: <hash – message, one per line>

## User prompts (verbatim)
<Every user message from this session, in order, copied exactly as written. Do not paraphrase, shorten or fix typos. Put each one in its own block quote, prefixed with its sequence number.>

## Chronology
<Numbered steps in time order, one line each: what happened, which agent did it, and the outcome.>

## Sub-agent actions
### android-dev
<Files created or changed, and what each change does.>
### android-qa
<Tests written, and what each one covers.>
### android-reviewer
<Findings by severity: CRITICAL, MAJOR, MINOR, NIT. Say which were fixed.>

## Test results
- `./gradlew testDebugUnitTest`: <pass/fail, test counts, exact outcome>
- `./gradlew assembleDebug`: <pass/fail>

## Review fixes
<Each CRITICAL and MAJOR finding: what it was, the fix applied, and the file(s) changed. If there were none, say "None.">
```

Write only facts from this session. If a section has nothing to report, write "None." Do not leave placeholders.

## 3. Commit only the log
- Stage the file: `git add docs/logs/$ARGUMENTS-session-log.md`.
- Commit only that path, so other staged files are left out:
  `git commit -m "docs: add session log for $ARGUMENTS" -- docs/logs/$ARGUMENTS-session-log.md`
- Do not push.

## 4. Report
Give the commit hash and the log path.
