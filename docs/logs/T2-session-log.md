# Session log: T2

## Task & branch
- Task: T2 – Domain types, engine and formatter
- Branch: feat/calculator-domain
- Date: 2026-12-13
- Commits:
  - 56c63dd – feat(domain): add CalculatorEngine, types and DisplayFormatter (T2)
  - Superseded by amendments made outside this session (per reflog): 45144c2 (my original commit), 0aacb29, 25aa0bb. Those amends are not part of this session.

## User prompts (verbatim)

> 1. `/clear` (local command, typed by the user before the task run)

> 2. `/run-task T2` (expanded prompt, as sent to the model):
>
> You are the orchestrator for task **T2**. Follow CLAUDE.md's multi-agent workflow.
>
> ## Context budget (read only this)
>
> 1. Read `CLAUDE.md`.
> 2. From `docs/tasks.md`, read ONLY the section for task `T2`: from its `- [ ] **T2 – …**` (or `[x]`) line down to the next task line. Do not read other tasks.
> 3. From `docs/architecture-plan.md`, read ONLY the section(s) the task section references (for example `§3.4`) or that cover the files it touches. Do not read the whole plan.
> 4. Do not read `docs/references/pastel-ui-reference.md` yet (see step 2).
>
> If `T2` is empty or no matching task exists in `docs/tasks.md`, stop and report that instead of guessing.
>
> ## Workflow
>
> ### 1. Create the feature branch
> - Make sure the working tree has no unrelated changes. Stop and ask if it does.
> - Branch from `calcajani-dev`: `git switch calcajani-dev` then `git switch -c <branch>`, where `<branch>` is the exact `Branch:` value in the task section (for example `feat/calculator-domain`). Do not rename it.
> - If the branch already exists, stop and ask instead of reusing it.
>
> ### 2. Implement with `android-dev`
> - Delegate to the `android-dev` agent. It must follow `.claude/skills/android-architecture/SKILL.md` and, for UI work, `.claude/skills/android-compose-ui/SKILL.md`.
> - Pass it the task section and the plan sections you read. Do not paste whole files.
> - Only if the task is a UI task (its `Touches`/`Creates` list includes Compose screens or UI components), also tell it to reference `docs/references/pastel-ui-reference.md`. For non-UI tasks, do not open that file.
> - Keep to the task's `Touches`/`Creates` list. Anything outside it is out of scope.
>
> ### 3. Test with `android-qa`
> - Delegate to the `android-qa` agent to write the unit tests listed in the task's `Tests:` section and to follow `.claude/skills/android-review-qa/SKILL.md`.
> - Run `./gradlew testDebugUnitTest`. It must pass 100%: zero failing and zero erroring tests. If it fails, send the failure output back to `android-qa` or `android-dev` and rerun until it passes.
> - Also run `./gradlew assembleDebug` and confirm it succeeds.
>
> ### 4. Review with `android-reviewer`
> - Delegate a strict, read-only audit to `android-reviewer` using `.claude/skills/android-review-qa/SKILL.md`. Give it the diff (`git diff calcajani-dev`), not your conclusions.
> - Send every CRITICAL and MAJOR finding to `android-dev` to fix. Then rerun `./gradlew testDebugUnitTest`.
> - Re-review only if a fix was non-trivial. MINOR and NIT findings may be left as is, but list them in the final report.
>
> ### 5. Update status and commit
> - In `docs/tasks.md`, change the task's checkbox from `- [ ]` to `- [x]`. Change nothing else.
> - Stage only the files for this task plus `docs/tasks.md`. Do not stage unrelated files.
> - Commit on the feature branch with a Conventional Commit message that names the task, for example `feat(domain): add CalculatorEngine (T2)`.
> - Do not push and do not open a PR unless asked.
>
> ## Final report
> Report, in this order:
> - Branch name and commit hash.
> - Result of `testDebugUnitTest` and `assembleDebug`, with the test counts.
> - Review findings: the CRITICAL and MAJOR ones and how they were fixed, plus any MINOR or NIT ones left open.
> - Anything skipped or blocked, stated plainly.

> 3. before i review the code myself, run the android-dev sub agent to fix all the remaining comments from the reviewer sub agent, then run the reviewer again

> 4. question: why do i need those wrapper functions?
>
>     private fun invalid() = failure(CalculatorError.InvalidExpression)
>
>     private fun failure(error: CalculatorError) = CalculationResult.Failure(error)
>
> why not call directly to failure

> 5. i want a single format, if we are using a shorthand for failure, use only it, and then create one for success as well.
> just make it a single standard

> 6. run the tests

> 7. `/log-task T2` (expanded prompt, as sent to the model):
>
> Create a session log for task **T2** and commit it on the current branch.
>
> (Full expanded instructions: gather facts, write `docs/logs/T2-session-log.md` with the sections above, commit only that path, do not push, report the hash and path.)

## Chronology
1. Read CLAUDE.md, the T2 section of `docs/tasks.md`, and plan §3.1–3.3. Confirmed a clean tree and no existing `feat/calculator-domain` branch. (Orchestrator)
2. Created `feat/calculator-domain` from `calcajani-dev`. (Orchestrator)
3. Delegated T2 implementation to `android-dev`: created the three domain files. `assembleDebug` passed in its run. (android-dev)
4. Launched a placeholder agent by mistake. It made no changes and was stopped. (Orchestrator)
5. Delegated tests to `android-qa`: 27 engine tests and 12 formatter tests were written. `testDebugUnitTest` passed with 40 tests. (android-qa)
6. Ran `testDebugUnitTest` and `assembleDebug` myself. Both passed; the test XML showed 27 and 12 plus 1 existing. (Orchestrator)
7. Marked new files intent-to-add and sent the diff to `android-reviewer`, round 1. Result: 0 CRITICAL, 3 MAJOR (test gaps), several MINOR and NIT. (android-reviewer)
8. Sent the 3 MAJOR findings to `android-dev`. It added the value assertion, the overflow boundary tests, and the associativity tests. Re-ran with `--rerun-tasks`: 35 engine tests, 12 formatter tests, 1 existing; passed. (android-dev; verified by orchestrator)
9. Set the T2 checkbox to `[x]` and committed the T2 work as 45144c2. (Orchestrator)
10. On your instruction, sent all remaining MINOR and NIT items to `android-dev` (items A–H). It changed the spec sentence, added rounding and decimal-cap tests, added a strict plain-decimal parse, made the rounding mode explicit, and tidied tests. Result: 40 engine, 14 formatter, 1 existing; passed. (android-dev)
11. Corrected the stale "17 characters" line in `docs/architecture-plan.md` §4 to 18. (Orchestrator)
12. Reviewer round 2: verdict clean, no CRITICAL or MAJOR. Listed 3 MINOR (§3.3 wording, missing ArithmeticException test, missing `.5` parse test) and NITs. (android-reviewer)
13. Fixed the §3.3 wording myself. `android-dev` added the `MathContext.UNLIMITED` ArithmeticException test and `.5` / `-.5` parse tests, changed `BigDecimal(3)` to `BigDecimal("3")`, and documented the `1E+20` test. It skipped one NIT because removing the cast does not compile. Result: 41 engine, 14 formatter, 1 existing; passed. (android-dev; verified by orchestrator)
14. Answered your question on the wrapper functions. No edits. (Orchestrator)
15. Replaced the mixed result construction in `CalculatorEngine.kt` with `success(...)` and `failure(...)` helpers and removed `invalid()`. Result: 41 engine, 14 formatter, 1 existing; passed. (Orchestrator)
16. Ran `testDebugUnitTest --rerun-tasks`: 56 tests, all passing. (Orchestrator)
17. Checked this log's facts. The branch HEAD is `56c63dd`, the working tree is clean, and the reflog shows three amends of the T2 commit that were not made in this session. (Orchestrator)

## Sub-agent actions
### android-dev
- Created `domain/CalculatorTypes.kt`: `MathOperator`, `CalculatorError`, `CalculationResult`, `ExpressionToken`, `CalculatorLimits`.
- Created `domain/CalculatorEngine.kt`: two-pass evaluator with `DECIMAL128`, division-by-zero and overflow checks, and a catch for `ArithmeticException`.
- Created `domain/DisplayFormatter.kt`: 15-significant-digit HALF_UP formatting with no `E` notation.
- Fixed 3 MAJOR review findings in `CalculatorEngineTest.kt`: value assertion for `1 ÷ 3`, overflow boundary tests, and left-to-right associativity tests.
- Fixed the MINOR and NIT items: spec wording in `docs/architecture-plan.md` §3.3; rounding, decimal-cap and `1E+20` tests in `DisplayFormatterTest.kt`; the strict `PLAIN_DECIMAL` regex with explicit `RoundingMode.HALF_UP`, and removal of the unreachable `NumberFormatException` catch in `CalculatorEngine.kt`; and test cleanups.
- Added the `MathContext.UNLIMITED` ArithmeticException test and the `.5` / `-.5` parse tests. Changed `BigDecimal(3)` to `BigDecimal("3")`. Documented the `1E+20` test.

### android-qa
- `CalculatorEngineTest.kt`: basic operations, `0.1 + 0.2`, `1.005 × 2`, signs, zero cases, division by zero (`5 ÷ 0`, `0 ÷ 0`), overflow, precedence, malformed token lists, and never-throw behaviour for bad text.
- `DisplayFormatterTest.kt`: `4.00`, `1000`, zero with scale, `1 ÷ 3`, `1E-18`, negatives, 15-digit integers, and no `E` notation.

### android-reviewer
- Round 1: CRITICAL: none. MAJOR: 3 (test gaps: `1 ÷ 3` value not asserted; overflow boundary untested; associativity untested). MINOR: spec character-count inconsistency; missing 15-digit rounding test; missing decimal-cap test; weak `1E+20` assertion; missing negative-rounding formatter test. NIT: `fail()` cast; `BigDecimal(3)` form; `5 ÷ 0.00` / `0 ÷ 0.00` duplication; unreachable catch; implicit HALF_UP; looser exponent parsing; duplicate `1E-18` test. Fixed: all MAJOR and MINOR; NITs fixed except the `fail()` cast (does not compile without the cast) and the `5 ÷ 0.00` / `0 ÷ 0.00` duplication, which was kept on purpose.
- Round 2: CRITICAL: none. MAJOR: none. MINOR: §3.3 sentence wording; missing `ArithmeticException` test; missing `.5` parse test. NIT: the same `fail()` cast; duplicate division-by-zero tests; `BigDecimal(3)`; undocumented `1E+20` test. Fixed: all MINOR, plus the `BigDecimal(3)` and `1E+20` NITs. Left open: the `fail()` cast and the duplicate division-by-zero tests.

## Test results
- `./gradlew testDebugUnitTest`: PASS. Final run in this session (`--rerun-tasks`, before the amends in the reflog): 56 tests, 0 failures, 0 errors, 0 skipped. Per suite: `ExampleUnitTest` 1, `CalculatorEngineTest` 41, `DisplayFormatterTest` 14.
- `./gradlew assembleDebug`: PASS. Last run in this session was the combined `testDebugUnitTest assembleDebug --rerun-tasks` after the helper refactor: BUILD SUCCESSFUL.

## Review fixes
- MAJOR (round 1): `1 ÷ 3` test asserted only success, not the value. Fix: asserts `0.333333333333333`. File: `CalculatorEngineTest.kt`.
- MAJOR (round 1): overflow boundary untested. Fix: added tests for `999999999999999 + 1`, `-999999999999999 - 1`, `999999999999999 + 0` (success), and `999999999999999.5 + 0` (overflow after rounding). File: `CalculatorEngineTest.kt`.
- MAJOR (round 1): left-to-right associativity untested. Fix: added `10 − 3 − 2`, `8 ÷ 2 × 4`, `2 + 5 ÷ 0`, and `0 ÷ 0.00`. File: `CalculatorEngineTest.kt`.
- No CRITICAL findings in either round. No MAJOR findings in round 2.
