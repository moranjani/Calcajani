# Calcajani – Task Breakdown

Spec: `docs/architecture-plan.md` (approved). UI design source: `docs/references/pastel-ui-reference.md`.
One task = one PR = one branch off `main`.
Pipeline per task (CLAUDE.md): android-dev implements → android-qa writes and runs tests → android-reviewer reviews.
Every task must leave `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` green.
Paths are relative to `app/src/{main,test}/java/com/example/calcajani/` unless they start with `app/`, `gradle/` or `docs/`.

**Dependency graph:** `T1` and `T2` start in parallel → `T3` (needs T2) → `T4` (needs T1, T3) → `T5` (needs T4) → `T6` (needs T5) → `T7` (needs T6) → `T8`.

---

- [x] **T1 – Build and test dependencies**
  - Branch: `feat/build-deps`
  - Touches: `gradle/libs.versions.toml`, `app/build.gradle.kts`
  - Depends on: none
  - Work: rename `lifecycleRuntimeKtx` to `lifecycle` and pin the latest stable release that syncs with AGP 9.5.3. Add `coroutines` and `turbine` version refs. Add `lifecycle-runtime-compose`, `lifecycle-viewmodel-compose`, `kotlinx-coroutines-test` and `turbine` exactly as in plan §7. Nothing else.
  - Acceptance: Gradle sync and `assembleDebug` succeed. No Hilt, KSP, Room, Retrofit or Navigation added. The template app still launches.
  - Tests: the template `ExampleUnitTest` still passes. No new tests.

- [x] **T2 – Domain types, engine and formatter**
  - Branch: `feat/calculator-domain`
  - Creates: `domain/CalculatorTypes.kt`, `domain/CalculatorEngine.kt`, `domain/DisplayFormatter.kt`
  - Depends on: none
  - Acceptance: zero `android.*` or `androidx.*` imports under `domain/`. No `Double`, `Float`, `toDouble` or `BigDecimal(double)`. The engine never throws. Precedence is `×`/`÷` before `+`/`−`. Math uses `DECIMAL128`. `CalculatorLimits.MAX_DIGITS = 15` and `MAX_TOKENS = 30` are defined here. The formatter never outputs `E` notation (plan §3.3).
  - Tests:
    - `CalculatorEngineTest`: review-qa matrix A1–A6. Basic ops. `0.1 + 0.2 = 0.3`. `1.005 × 2 = 2.01`. `3 − 8 = -5`. Negative × negative. `0 + 5`, `0 × 99`, `0 ÷ 5`. `5 ÷ 0` and `0 ÷ 0` → `CalculationResult.Failure(CalculatorError.DivisionByZero)`. `999999999999999 × 999999999999999` → `Failure(Overflow)`. `2 + 3 × 4 = 14`. `1 ÷ 3` does not throw. Malformed token lists → `Failure(InvalidExpression)`.
    - `DisplayFormatterTest`: `4.00` → `"4"`. `1000` → `"1000"`. Zero with a scale → `"0"`. `1 ÷ 3` → 15 digits. `1E-18` → `"0"`. Negatives. A 15-digit integer is unchanged.

- [x] **T3 – Input state machine**
  - Branch: `feat/calculator-input`
  - Creates: `domain/CalculatorInput.kt`
  - Depends on: T2
  - Acceptance: a sealed `CalculatorInput` with `Editing`, `Evaluated` and `Failed`. Implements every cell of the plan §3.4 table, including `±`, `C`, and the `MAX_TOKENS` cap. Pure Kotlin and immutable: every transition returns a new value.
  - Tests: `CalculatorInputTest`.
    - Leading zeros: `0`, `0` → `"0"`. `0`, `5` → `"5"`. `"0"`, `5` → `"5"`.
    - `.` on empty → `"0."`. A second `.` is ignored.
    - Operator replacement (`+` then `−`). An operator on empty → `["0", op]`. A trailing `.` is stripped when an operator is added.
    - 16th digit ignored.
    - `±`: `5` → `-5` → `5`. Empty → `-0` → `0` → `-0`. On an operator → adds `-0`. On `Evaluated` → flips the result, and `"0"` is unchanged.
    - `⌫` in each state, including `"-5"` → `"-"` removes the token, and `"-0"` → `"-"` removes the token.
    - `=` with a trailing operator → evaluates the rest (`5 +` → `5`). `=` on a single number → no-op.
    - Cap: at 30 tokens, a new operator, a new number or a `±` that adds a token is ignored. A digit on the current number, `⌫`, and replacing an operator still work.
    - Evaluated and Failed transitions for each key.

- [x] **T4 – UI state, actions and ViewModel**
  - Branch: `feat/calculator-viewmodel`
  - Creates: `ui/calculator/CalculatorUiState.kt` (`CalculatorUiState`, `CalculatorAction`, `CalculatorInput.toUiState()`), `ui/calculator/CalculatorViewModel.kt`
  - Depends on: T1, T3
  - Acceptance: `CalculatorAction` includes `Digit`, `Operator`, `Decimal`, `Negate`, `Equals`, `Delete` and `Clear`. `CalculatorUiState` has `expression`, `displayValue` and `error`, with no active-operator field. The ViewModel keeps `input` as a private var and publishes through private `_uiState` with `update { }` and `asStateFlow()`. There's a single `onAction` entry point. There is no logic in `init {}`, no `Channel`, no `LiveData`, and no dispatchers. Non-digit `Char` in `Digit` is ignored.
  - Tests:
    - `CalculatorUiStateMapperTest`: Unicode symbols in the expression text, `" ="` suffix after evaluation, `displayValue` falls back to `"0"`, and error passthrough.
    - `CalculatorViewModelTest` (`runTest` + Turbine, no `MainDispatcherRule`): review-qa matrix B1–B6. Initial state. Leading zeros. Decimal edge cases. Operator replacement. `2 + 3 × 4 = 14`. `C` resets everything. `5 ÷ 0 =` → error, then a digit clears it and starts fresh. `2 + 3 = + 1 =` → `6`. `±` alternation and `±` on a result. The 30-token cap. Ignored inputs are asserted with `uiState.value` or `expectNoEvents()`.

- [x] **T5 – Pastel theme and 3D keys**
  - Branch: `feat/pastel-keys`
  - Creates: `ui/theme/CalcColors.kt`, `ui/calculator/CalculatorComponents.kt` (`KeyStyle`, `PlasticKeyStyles`, `PlasticKey`, `PlasticKeypad`)
  - Touches: `app/src/main/res/values/strings.xml` (key content descriptions)
  - Depends on: T4
  - Source: `docs/references/pastel-ui-reference.md` (follow its design rules).
  - Acceptance:
    - `CalcColors` uses the design palette. Hex values appear only in `CalcColors.kt`.
    - `PlasticKeypad(onAction: (CalculatorAction) -> Unit)` is the only callback, and each key carries its `CalculatorAction`.
    - The layout is `[C][±][⌫][÷]` / `[7][8][9][×]` / `[4][5][6][−]` / `[1][2][3][+]` / `[0 (2 cols)][.][=]`, in a 4-column grid with 12 dp gaps.
    - Keys are square where they fit and shrink toward 48 dp when the height is short. Each key is at least 48 dp, and the keypad scrolls only below that.
    - Custom `Box` + `clickable`, `indication = null`, `Role.Button`. No Material `Button`.
    - The press sink and spring match the design. The 5 dp edge is part of the key's height.
    - Labels are `#1E2630`, 26 sp, `FontWeight.Medium`, never white.
    - `TextHandleMove` haptic on press.
    - Explicit `contentDescription` on every key.
    - Test tags exactly as in plan §4.3.
  - Tests:
    - `CalculatorKeyTest` (JVM): 19 keys. Each digit maps to `Digit(c)`. Each operator maps to the right `MathOperator`. `±`, `C`, `⌫`, `=` and `.` map correctly. Test tags are unique. The grid is 4 columns, and `0` spans 2.
    - `@Preview` for `PlasticKeypad` in light and dark, to check that labels are readable and no grey outline appears.

- [x] **T6 – Display and stateless content**
  - Branch: `feat/calculator-content`
  - Creates: `CalculatorDisplay` in `ui/calculator/CalculatorComponents.kt`, `CalculatorContent` in `ui/calculator/CalculatorScreen.kt`
  - Touches: `app/src/main/res/values/strings.xml` (error messages)
  - Depends on: T5
  - Acceptance:
    - `CalculatorContent(uiState, onAction, modifier)` is stateless, wrapped in `Scaffold`, and applies `paddingValues` to its root.
    - The display has an expression line and a value line. Both are `maxLines = 1` and `softWrap = false`.
    - The value line is a polite live region.
    - Font size comes from a pure function of the character count (thresholds in plan §4.3): up to 9 characters at 60 sp, up to 13 at 44 sp, longer at 32 sp.
    - When `error` is set, the value line shows the error message in `colorScheme.error`.
    - Only `MaterialTheme` tokens are used, apart from the pastel palette.
  - Tests:
    - `DisplayTextSizeTest` (JVM): the size thresholds, including the boundaries at 9 and 13 characters.
    - `@Preview` for `CalculatorContent` in light and dark: initial, mid-expression, a 17-character number, and an error.

- [ ] **T7 – Screen wiring and MainActivity**
  - Branch: `feat/calculator-screen`
  - Touches: `ui/calculator/CalculatorScreen.kt` (adds the stateful `CalculatorScreen`), `MainActivity.kt`
  - Depends on: T6
  - Acceptance:
    - `CalculatorScreen(viewModel = viewModel { CalculatorViewModel() })` collects with `collectAsStateWithLifecycle()`, never `collectAsState()`, and passes `viewModel::onAction` to `CalculatorContent`.
    - `MainActivity` keeps `enableEdgeToEdge()`, removes the template `Scaffold`, `Greeting` and `GreetingPreview`, and hosts `CalcajaniTheme { CalculatorScreen() }`.
    - State survives rotation.
    - Manual check on a phone emulator, portrait and landscape: `12.5 + 3 × 2 = 18.5`, `5 ÷ 0`, `±` on a result, a 30-token expression, and that keys stay at least 48 dp with the keypad scrolling in landscape.
    - The `⌫` glyph renders. If it doesn't, switch to an inline vector drawable.
  - Tests: all existing unit tests pass. Optional, not a gate: a `CalculatorScreenTest` instrumented test for `2 + 3 =`, using the test tags.

- [ ] **T8 – Final review and fixes**
  - Branch: `feat/review-fixes`
  - Touches: only the files flagged by review
  - Depends on: T1–T7 merged
  - Work: android-reviewer audits `main` read-only against review-qa §1 and §3. Grep for `Double`, `toDouble`, `Float`, `BigDecimal(` with non-string arguments, `android.` under `domain/`, `collectAsState(`, `Channel`, and hex colours outside `CalcColors.kt`. android-dev fixes every CRITICAL and MAJOR finding. android-qa adds regression tests for each fix. Record the skill deviations in the PR descriptions (constructor DI instead of Hilt, no dispatcher, fixed pastel hex values).
  - Acceptance: zero open CRITICAL or MAJOR findings. `assembleDebug` and `testDebugUnitTest` pass with zero failures. Session log exported to `docs/logs/`.
