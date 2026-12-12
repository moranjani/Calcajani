---
name: android-review-qa
description: Comprehensive Code Review checklist, Android Anti-Patterns catalog, Unit Testing standards, and Git/Session safety rules.
---

# Code Review, Anti-Patterns & QA Testing Standards

This skill serves as the strict quality gate for all Pull Requests, code audits, and automated test suites.

---

## 1. Critical Anti-Patterns Checklist (Reject PR if Found)

| Anti-Pattern | Why It Fails | Required Fix |
|--------------|--------------|--------------|
| **`Double` / `Float` or `BigDecimal(double)`** | Floating-point precision bugs (`0.1 + 0.2 = 0.30000000000000004`) | Use `BigDecimal("string")` exclusively for arithmetic |
| **Android imports in `domain/`** | Breaks pure Kotlin unit testability and violates Clean Architecture | Remove `android.*` / `androidx.compose.*` from domain classes |
| **Passing `ViewModel` to child Composables** | Tight coupling, breaks `@Preview`, complicates UI testing | Pass immutable `UiState` and lambda callbacks |
| **UI mutating state directly** | Breaks Unidirectional Data Flow (UDF) | UI emits actions; only ViewModel mutates `_uiState` |
| **Using `collectAsState()`** | Keeps upstream flows active when app is in background | Use `collectAsStateWithLifecycle()` |
| **`Channel` for ViewModel → UI events** | Events can be dropped if UI is not actively collecting during config change | Model as `UiState` property + `consume*()` method |
| **Heavy data loading inside `init { }`** | Runs before test mocks are configured and wastes resources | Use `onSubscription { }`, `SharingStarted.WhileSubscribed(5_000)`, or explicit triggers |
| **Long operations (5s+) in `viewModelScope`** | Cancelled prematurely if user navigates away | Offload durable work to `WorkManager` or app-scoped coroutine |
| **Raw `Box` instead of `Scaffold`** | Loses system bar insets, IME padding, and layout consistency | Wrap screens in `Scaffold` and consume `paddingValues` |
| **Hardcoded hex colors in Composables** | Breaks Dark Mode and Material 3 theming | Use `MaterialTheme.colorScheme` tokens |
| **Nested Compose `Dialog` inside `DialogFragment`** | Double window nesting prevents dialog from rendering | Render content directly or use Compose `AlertDialog`/`Dialog` |
| **Missing `UNKNOWN` fallback on network enums** | App crashes when backend adds new enum values | Add `UNKNOWN` entry with safe fallback deserializer |
| **Unhandled `ArithmeticException` / `NumberFormatException`** | Crashes app on division by zero or multiple decimals (`"1..2"`) | Validate inputs and return typed domain error states |

---

## 2. Unit Testing Standards (`android-qa`)

Every feature MUST ship with fast, deterministic JVM unit tests (`./gradlew testDebugUnitTest`).

### Test Naming & Structure
* Use descriptive backtick names following `given_when_then` or behavior phrasing:
  * ``fun `adding 0_1 and 0_2 returns exact 0_3 without floating point error`()``
  * ``fun `dividing by zero returns DivisionByZero error without throwing`()``
* Follow **Arrange – Act – Assert** structure clearly in every test.
* Inject `TestDispatcher` (via `StandardTestDispatcher` / `UnconfinedTestDispatcher`) instead of hardcoding `Dispatchers.Main` or `Dispatchers.IO`.
* Use **Turbine** (`viewModel.uiState.test { ... }`) when asserting sequences of `StateFlow` emissions.

### Mandatory Test Matrix for Calculator App

#### A. Domain / Engine Tests (`CalculatorEngineTest`)
1. **Basic Operations:** Addition, subtraction, multiplication, division with positive integers.
2. **Decimal Precision:** `0.1 + 0.2 = 0.3`, `1.005 * 2 = 2.01`, trailing zero stripping (`4.00` → `"4"`).
3. **Negative Numbers:** Negative operands, subtracting a larger number from a smaller number (`3 - 8 = -5`), multiplying two negatives.
4. **Zero Handling:** `0 + 5 = 5`, `0 * 99 = 0`, `0 / 5 = 0`.
5. **Division by Zero:** `5 / 0` and `0 / 0` must gracefully return `Result.Failure(CalculatorError.DivisionByZero)` (never crash).
6. **Large Numbers & Overflow:** Very large numbers formatted cleanly without scientific notation bugs or crashes.

#### B. ViewModel Tests (`CalculatorViewModelTest`)
1. **Initial State:** Starts with `"0"` display, empty expression, and `null` error.
2. **Digit Input & Leading Zeros:** Typing `"0"` repeatedly keeps `"0"`; typing `"5"` replaces leading `"0"` with `"5"`.
3. **Decimal Point Edge Cases:**
  - Pressing `.` on empty display produces `"0."`.
  - Pressing `.` twice in the same number (`"1.2."`) ignores the second dot.
4. **Operator Handling & Replacement:**
  - Pressing `+` then `-` replaces the pending operator with `-` instead of crashing or stacking.
  - Chained calculations (`2 + 3 * 4` or step-by-step evaluation per spec) produce accurate results.
5. **Delete (Backspace) & Clear (`AC`):**
  - Delete removes last character; deleting the last remaining digit resets display to `"0"`.
  - Clear (`AC`) resets expression, display, operator, and error states completely.
6. **Error Recovery:**
  - After triggering `DivisionByZero`, typing a new digit clears the error and starts a fresh calculation cleanly.

---

## 3. Code Review Severity Classification (`android-reviewer`)

When auditing a PR or git diff, categorize every finding clearly:
* **[CRITICAL]:** Crashes, data loss, `Double` used for math, Android imports in `domain/`, `collectAsState()` instead of `collectAsStateWithLifecycle()`, unhandled exceptions. *(Blocks PR merge)*
* **[MAJOR]:** Missing unit tests for edge cases, passing `ViewModel` to child Composables, missing `Scaffold` insets, hardcoded colors breaking Dark Mode. *(Must fix before PR)*
* **[MINOR]:** Naming improvements, redundant modifiers, missing `@Preview` annotations, minor formatting polish. *(Recommended)*

---

## 4. Git & End-of-Session Discipline

* **Atomic PRs:** Keep each Pull Request focused on a single task from `docs/tasks.md` (e.g., PR 1: Domain Engine + Tests, PR 2: ViewModel + Tests, PR 3: Compose UI + Previews).
* **Never push directly to `main`/`dev`:** Always work on feature branches (`feat/calculator-domain`, `feat/calculator-ui`) and verify `git branch -vv` before pushing.
* **End-of-Session Review:** Before closing a task, verify `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` pass with zero warnings/failures, and export session logs to `docs/logs/`.
