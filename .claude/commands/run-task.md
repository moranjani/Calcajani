---
description: Run one task from docs/tasks.md through the android pipeline (branch, dev, quality loop of up to 3 iterations until zero findings, commit)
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

### 1. Git setup
- Run `git branch --show-current`. If it is not `calcajani-dev`, run `git switch calcajani-dev`. If that fails, stop and report.
- Make sure the working tree is clean (`git status --short` prints nothing). If it has unrelated changes, stop and ask.
- Create the feature branch from `calcajani-dev`: `git switch -c <branch>`, where `<branch>` is the exact `Branch:` value in the task section (for example `feat/calculator-domain`). Do not rename it.
- If the branch already exists (`git show-ref --verify refs/heads/<branch>` succeeds), stop and ask instead of reusing it.

### 2. Develop with `android-dev`
- Delegate to the `android-dev` agent. It must follow `.claude/skills/android-architecture/SKILL.md` and, for UI work, `.claude/skills/android-compose-ui/SKILL.md`.
- Pass it the task section and the plan sections you read. Do not paste whole files.
- Only if the task is a UI task (its `Touches`/`Creates` list includes Compose screens or UI components), also tell it to reference `docs/references/pastel-ui-reference.md`. For non-UI tasks, do not open that file.
- Keep to the task's `Touches`/`Creates` list. Anything outside it is out of scope.

### 3. Quality loop (maximum 3 iterations)
Start at iteration 1. Each iteration runs 3a, 3b and 3c in order. Keep a record of every iteration's findings for the final report.

**3a. Test with `android-qa`**
- Delegate to `android-qa` to write or update the unit tests in the task's `Tests:` section. It must follow `.claude/skills/android-review-qa/SKILL.md`.
- From iteration 2 on, also give it the findings that `android-dev` just fixed, so it can add tests for any behaviour they changed.
- Run `./gradlew testDebugUnitTest` and `./gradlew assembleDebug`. Both must pass: zero failing and zero erroring tests, and a successful build.
- If either fails, send the failure output to `android-dev` (production code) or `android-qa` (test code), then rerun. Make at most 2 such fix attempts per iteration. If it is still red after that, stop the loop and go to step 4 with the failure recorded. Do not send red code to review.

**3b. Review with `android-reviewer`**
- Delegate a strict, read-only audit to `android-reviewer`. It must audit against `.claude/skills/android-review-qa/SKILL.md`, `.claude/skills/android-architecture/SKILL.md`, `.claude/skills/android-compose-ui/SKILL.md` and the anti-patterns list in the review-qa skill.
- Give it the change set, not your conclusions:
  - `git diff calcajani-dev` for tracked changes.
  - The output of `git ls-files --others --exclude-standard` for new files. It must read these in full.
- Every iteration it re-audits the whole change set, not only the previous findings. This catches fixes that break something else.
- It must report every finding at one of four severities:
  - **CRITICAL**: crashes, data loss, `Double` or `Float` used for math, Android imports in `domain/`, `collectAsState()`, unhandled exceptions.
  - **MAJOR**: missing unit tests for edge cases, a `ViewModel` passed to child Composables, missing `Scaffold` insets, hard-coded colours that break dark mode.
  - **MINOR**: naming, redundant modifiers, missing `@Preview`, formatting polish.
  - **NIT**: purely cosmetic and below MINOR, such as typos in comments or KDoc, import order, blank lines, trailing whitespace.
  The review skill and the reviewer agent define only the first three levels. NIT is added here. Each finding must cite a file and line.
- Tell it to run only read-only commands (`git diff`, `git show`, `git ls-files`, `grep`, reading files). It must not edit files or run Gradle.
- It ends its report with the count per severity and a total.

**3c. Decide**
- If the total is zero, stop the loop and go to step 4.
- If the total is above zero and this is iteration 1 or 2: send every finding of every severity to `android-dev`, with its file and line. It fixes all of them within the task's `Touches`/`Creates` list. If a fix needs a file outside that list, it reports the finding instead of editing that file. If it judges a finding wrong, it explains why in writing and leaves that code alone; the finding stays open. Then increase the iteration number by one and return to 3a.
- If the total is above zero and this is iteration 3: stop the loop. Do not send fixes that would never be reviewed. Record every remaining finding for the final report.

### 4. Wrap up and commit
- If the last test or build run in 3a was red, do not commit. Report and stop.
- Update `docs/tasks.md`: change the task's checkbox from `- [ ]` to `- [x]`, but only if no CRITICAL or MAJOR finding remains. CLAUDE.md requires CRITICAL and MAJOR findings to be fixed before a task is concluded. If one remains, leave `- [ ]`. Change nothing else in that file.
- Run `git status --short`. Every changed file must belong to the task: its `Touches`/`Creates` files, its test files, or `docs/tasks.md`. If any other file appears, stop and ask instead of staging it. Otherwise stage everything with `git add -A`.
- Commit on the feature branch with a Conventional Commit message that names the task, for example `feat(domain): add CalculatorEngine (T2)`. End the message with `Co-Authored-By: Claude Haiku 5.5 <noreply@anthropic.com>`, as the other commits in this repo do.
- Do not push and do not open a PR unless asked.

## Final report
Report, in this order:
- Branch name and commit hash. If nothing was committed, say so and say why.
- Result of `testDebugUnitTest` and `assembleDebug`, with the test counts.
- Quality loop: the number of iterations run (out of 3), and for each iteration the count of CRITICAL, MAJOR, MINOR and NIT findings.
- Fixes made, grouped by iteration. List every CRITICAL and MAJOR fix in full.
- Findings still open at the end, all severities, with file and line. If the loop stopped at 3 iterations or on a red build, say so plainly.
- Task status in `docs/tasks.md`, and why it is or is not marked done.
- Anything skipped or blocked, stated plainly.
