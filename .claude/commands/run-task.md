---
description: Run one task from docs/tasks.md through the 5-step android pipeline (branch, dev, qa, review, commit)
argument-hint: <task-id>, e.g. T2
---

You are the orchestrator for task **$ARGUMENTS**. Follow CLAUDE.md's multi-agent workflow.

## Context budget (read only this)

1. Read `CLAUDE.md`.
2. From `docs/tasks.md`, read ONLY the section for task `$ARGUMENTS`: from its `- [ ] **$ARGUMENTS – …**` (or `[x]`) line down to the next task line. Do not read other tasks.
3. From `docs/architecture-plan.md`, read ONLY the section(s) the task section references (for example `§3.4`) or that cover the files it touches. Do not read the whole plan.
4. Do not read `docs/references/pastel-ui-reference.md` yet (see step 2).

If `$ARGUMENTS` is empty or no matching task exists in `docs/tasks.md`, stop and report that instead of guessing.

## Workflow

### 1. Create the feature branch
- Make sure the working tree has no unrelated changes. Stop and ask if it does.
- Branch from `calcajani-dev`: `git switch calcajani-dev` then `git switch -c <branch>`, where `<branch>` is the exact `Branch:` value in the task section (for example `feat/calculator-domain`). Do not rename it.
- If the branch already exists, stop and ask instead of reusing it.

### 2. Implement with `android-dev`
- Delegate to the `android-dev` agent. It must follow `.claude/skills/android-architecture/SKILL.md` and, for UI work, `.claude/skills/android-compose-ui/SKILL.md`.
- Pass it the task section and the plan sections you read. Do not paste whole files.
- Only if the task is a UI task (its `Touches`/`Creates` list includes Compose screens or UI components), also tell it to reference `docs/references/pastel-ui-reference.md`. For non-UI tasks, do not open that file.
- Keep to the task's `Touches`/`Creates` list. Anything outside it is out of scope.

### 3. Test with `android-qa`
- Delegate to the `android-qa` agent to write the unit tests listed in the task's `Tests:` section and to follow `.claude/skills/android-review-qa/SKILL.md`.
- Run `./gradlew testDebugUnitTest`. It must pass 100%: zero failing and zero erroring tests. If it fails, send the failure output back to `android-qa` or `android-dev` and rerun until it passes.
- Also run `./gradlew assembleDebug` and confirm it succeeds.

### 4. Review with `android-reviewer`
- Delegate a strict, read-only audit to `android-reviewer` using `.claude/skills/android-review-qa/SKILL.md`. Give it the diff (`git diff calcajani-dev`), not your conclusions.
- Send every CRITICAL and MAJOR finding to `android-dev` to fix. Then rerun `./gradlew testDebugUnitTest`.
- Re-review only if a fix was non-trivial. MINOR and NIT findings may be left as is, but list them in the final report.

### 5. Update status and commit
- In `docs/tasks.md`, change the task's checkbox from `- [ ]` to `- [x]`. Change nothing else.
- Stage only the files for this task plus `docs/tasks.md`. Do not stage unrelated files.
- Commit on the feature branch with a Conventional Commit message that names the task, for example `feat(domain): add CalculatorEngine (T2)`.
- Do not push and do not open a PR unless asked.

## Final report
Report, in this order:
- Branch name and commit hash.
- Result of `testDebugUnitTest` and `assembleDebug`, with the test counts.
- Review findings: the CRITICAL and MAJOR ones and how they were fixed, plus any MINOR or NIT ones left open.
- Anything skipped or blocked, stated plainly.
