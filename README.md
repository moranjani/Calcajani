# Calcajani

**GitHub project:** https://github.com/moranjani/Calcajani

A clean, modern Android calculator written in Kotlin with Jetpack Compose and Material 3. It was built almost entirely by a team of Claude Code agents under a written standard, with a human reviewing each step. The full record is in [`TRANSCRIPT.txt`](./TRANSCRIPT.txt) and the session logs in [`docs/logs/`](./docs/logs/).

---

## What Was Built

### Features

- Four operations: `+`, `−`, `×`, `÷`, with standard precedence (`2 + 3 × 4 = 14`).
- Decimal entry, `C` (clear all), `⌫` (delete last input) and `±` (toggle sign).
- Edge cases handled:
  - Division by zero, including `0 ÷ 0`, shows an error instead of a result.
  - Consecutive operators replace each other rather than corrupting the expression.
  - A leading zero is replaced by the next digit (`0` then `7` shows `7`), and a second decimal point in the same number is ignored.
  - Long input is capped at 15 digits per number and 30 tokens per expression.
  - Results that overflow show an error.
- One screen, portrait and landscape, in light and dark themes. The keypad stays reachable in short windows and scrolls only below its minimum key size.

### BigDecimal precision

Every calculation uses `java.math.BigDecimal`. There is no `Double` or `Float` anywhere in the production sources, so values such as `0.1 + 0.2` are exact. The engine works with `MathContext.DECIMAL128`, and `DisplayFormatter` converts the `BigDecimal` result to text only at the display boundary.

### CalculatorInput state machine

The input is a pure-Kotlin `sealed interface` with three states:

| State | Meaning |
|---|---|
| `Editing(tokens)` | The user is typing an expression. |
| `Evaluated(expression, result)` | `=` produced a result, which the next digit or operator can continue from. |
| `Failed(expression, error)` | `=` produced an error (`DivisionByZero`, `Overflow` or `InvalidExpression`). |

Each key is a transition method: `appendDigit`, `appendDecimal`, `appendOperator`, `negate`, `delete`, `evaluate` and `clear`. The class has no Android imports, so the whole state machine is tested on the JVM.

### Tactile Pastel Plastic 3D UI

The UI was designed and built with Claude AI. The design session is here: [Claude AI session](https://claude.ai/share/14271a02-5ac2-422a-b753-a8f1080720f5).

The keypad is drawn with custom `Box` and `clickable` composables, not Material buttons:

- Each key has a 5 dp tinted edge plate under its face, so it reads as a physical key.
- On press the face sinks 4 dp in 60 ms, then springs back with a medium-bouncy spring.
- Key colours are fixed pastels in every theme: digits cream, operators lavender, utility keys (`C`, `±`, `⌫`) peach and `=` mint.
- Labels are always dark (`#1E2630`) on the pastel faces.
- Each press fires a haptic tick. Every key has `Role.Button` and a content description, and touch targets are at least 48 dp.

### Architecture

Clean layering with unidirectional data flow: the UI sends typed actions to the ViewModel, the ViewModel applies them to the domain, and the UI renders a single `StateFlow<CalculatorUiState>`.

```mermaid
flowchart TD
    subgraph UI["UI layer · ui/calculator"]
        MA["MainActivity"]
        CS["CalculatorScreen<br/>stateful · collects state"]
        CC["CalculatorContent<br/>stateless · Scaffold"]
        DS["CalculatorDisplay"]
        KP["PlasticKeypad + PlasticKey<br/>emits typed CalculatorAction"]
    end

    subgraph VM["ViewModel layer · ui/calculator"]
        VMC["CalculatorViewModel<br/>onAction(action) · private input + _uiState"]
        MAP["toUiState() mapper<br/>CalculatorUiState.kt"]
        FLOW[("uiState: StateFlow&lt;CalculatorUiState&gt;")]
    end

    subgraph DOM["Domain layer · pure Kotlin, no android.*"]
        IN["CalculatorInput<br/>sealed: Editing · Evaluated · Failed"]
        ENG["CalculatorEngine<br/>BigDecimal evaluation"]
        FMT["DisplayFormatter<br/>BigDecimal → String"]
        TYPES["CalculatorTypes.kt<br/>MathOperator · ExpressionToken · CalculationResult · CalculatorError · limits"]
    end

    MA -->|"setContent"| CS
    CS -->|"viewModel { CalculatorViewModel() }"| VMC
    CS -->|"collectAsStateWithLifecycle()"| FLOW
    CS -->|"uiState, viewModel::onAction"| CC
    CC --> DS
    CC --> KP
    KP -->|"CalculatorAction"| VMC

    VMC -->|"apply action"| IN
    VMC -->|"Equals: evaluate(tokens)"| ENG
    VMC -->|"format(value)"| FMT
    VMC -->|"input.toUiState()"| MAP
    MAP -->|"_uiState.update"| FLOW

    IN --> TYPES
    ENG --> TYPES
    FMT --> TYPES
```

Only the ViewModel calls the engine and formatter. The UI sees just `CalculatorUiState` and `CalculatorAction`, and the domain never calls back up.

### Tests

- 212 JVM unit tests in 8 suites, all passing.
- They cover the calculation engine, the `CalculatorInput` state machine, display formatting, the ViewModel (including the `WhileSubscribed` sharing behaviour), the UI state mapper, key mapping, and the keypad sizing and display text rules.
- No coverage tool is configured, so there is no coverage percentage. There are no instrumented (on-device) UI tests.

---

## How to Build & Run

### Prerequisites

- A current **Android Studio** release. The project uses Android Gradle Plugin 9.5.3 and Gradle 9.6.0; the Gradle wrapper is included, so you do not install Gradle yourself.
- **JDK 17 or newer.** The JDK bundled with Android Studio works.
- The **Android SDK platform** for the version compiled against in `app/build.gradle.kts` (target SDK 37).
- A device or emulator running **Android 7.0 (API 24) or newer**.
- `local.properties` is created by Android Studio with your SDK path. It is git-ignored and not needed in the repository.

### Run from Android Studio

1. Choose **File → Open** and select the project root folder (`Calcajani/`).
2. Wait for Gradle sync to finish.
3. Pick the `app` run configuration and a device or emulator.
4. Click **Run ▶**.

### Command line

```bash
# Compile the debug APK (output: app/build/outputs/apk/debug/app-debug.apk)
./gradlew assembleDebug

# Run the JVM unit test suite (report: app/build/reports/tests/testDebugUnitTest/index.html)
./gradlew testDebugUnitTest
```

On macOS and Linux use `./gradlew`; on Windows use `gradlew.bat`.

---

## How AI Was Used (Full Agentic Workflow)

The UI was designed in a Claude AI session ([link](https://claude.ai/share/14271a02-5ac2-422a-b753-a8f1080720f5)), and the project was then built with Claude Code as a set of role-specific agents working under a written standard. Every task ran through the same pipeline, and every prompt and agent report is recorded in [`TRANSCRIPT.txt`](./TRANSCRIPT.txt) and [`docs/logs/`](./docs/logs/).

### 1. Define the standard: `CLAUDE.md` and modular Skills

- [`.claude/CLAUDE.md`](./.claude/CLAUDE.md) states the project rules: Kotlin only, Jetpack Compose with Material 3, MVVM with a clean domain layer, `BigDecimal` for all arithmetic, no unnecessary infrastructure, and the build and test commands.
- The standards are split into three modular Skills under [`.claude/skills/`](./.claude/skills/), so each agent loads only what its role needs:
  - [`android-architecture`](./.claude/skills/android-architecture/SKILL.md): MVVM, clean architecture, Kotlin, `StateFlow`, coroutines and dependency injection.
  - [`android-compose-ui`](./.claude/skills/android-compose-ui/SKILL.md): Compose, Material 3, `Scaffold`, lifecycle-aware state collection and navigation.
  - [`android-review-qa`](./.claude/skills/android-review-qa/SKILL.md): the review checklist, the anti-pattern catalogue, unit-testing standards and git safety rules.

### 2. Create four role-specific Sub-Agents

Each agent in [`.claude/agents/`](./.claude/agents/) has its own role, skills, tool permissions and model:

| Agent | Model | Tools | Role |
|---|---|---|---|
| `android-architect` | Opus | Read, Grep, Glob, Write | Designs the architecture and task list. Writes only `docs/architecture-plan.md` and `docs/tasks.md`. Writes no production code. |
| `android-dev` | Sonnet | Read, Write, Edit, MultiEdit, Bash, Grep, Glob | Implements the domain, ViewModel and Compose UI code. |
| `android-qa` | Sonnet | Read, Write, Edit, MultiEdit, Bash, Grep, Glob | Writes the unit tests and runs the Gradle suite. |
| `android-reviewer` | Opus | Read, Grep, Glob, Bash | Read-only strict review against the standards and the anti-pattern list. |

Before any code was written, the architecture plan was reviewed section by section with the architect (see `docs/logs/02-architecture-review.txt`). Each section was approved or changed before the next one was drafted, and the approved plan is in [`docs/architecture-plan.md`](./docs/architecture-plan.md) with the task breakdown in [`docs/tasks.md`](./docs/tasks.md).

### 3. Build custom Slash Commands

Two reusable commands live in [`.claude/commands/`](./.claude/commands/):

- **`/run-task <id>`** ([`run-task.md`](./.claude/commands/run-task.md)) runs one task from `docs/tasks.md` end to end:
  1. Creates the feature branch named in the task.
  2. Has `android-dev` implement the task, following the Skills and the plan.
  3. Runs a quality loop of up to three iterations. Each iteration has `android-qa` write or update tests and run `./gradlew testDebugUnitTest` and `./gradlew assembleDebug`. Then `android-reviewer` audits the whole change set at four severities (CRITICAL, MAJOR, MINOR and NIT). Findings go back to `android-dev` until zero remain, or the loop stops after three iterations and reports what is left.
  4. Commits the task on its branch, with a Conventional Commit message, and reports the results.
- **`/log-task <id>`** ([`log-task.md`](./.claude/commands/log-task.md)) writes a chronological plain-text transcript of the session to `docs/logs/<id>-transcript.txt` and commits only that file. These logs are the source for `TRANSCRIPT.txt`.

### 4. Automated PR review with Qodo and the GitHub CLI

- **Qodo** is connected to this repository on GitHub and reviews pull requests automatically, posting a summary and inline comments.
- **Claude Code uses the GitHub CLI (`gh`)** to read Qodo's inline comments on each PR (`gh api repos/<owner>/<repo>/pulls/<n>/comments`), check each finding against the code, and fix the ones that are valid.
- Findings that were not valid were dismissed with a written reply on the thread, and the fixes were pushed as new commits. Claude then replied on each PR thread through `gh api`, so every thread shows its outcome before the PR was merged.
- Examples from this project: a missed regression test on the failed-display state (PR #4), a haptic that fired on release instead of on press (PR #5), and a product rounding bug in the engine (PR #9).

### 5. Read the record

- [`TRANSCRIPT.txt`](./TRANSCRIPT.txt) is the full session in one file, in chronological order: user prompts, architectural decisions, sub-agent reports, test results and Qodo feedback.
- [`docs/logs/`](./docs/logs/) holds the individual session logs it was merged from. Part 11 of the transcript (the T8 log) is a summary written by the orchestrator, not a verbatim log.
