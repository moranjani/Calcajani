# Calcajani – Architecture Plan

Status: Approved (all 8 sections finalized) · Ready for implementation · Owner: android-architect
Sources of truth: `.claude/CLAUDE.md`, `.claude/skills/android-architecture`, `android-compose-ui`, `android-review-qa`.
UI reference (design source, verbatim): `docs/references/pastel-ui-reference.md`.
Task order: `docs/tasks.md`.

---

## 0. Architecture Diagram

### 0.1 Component and dependency map
Arrows point from caller to callee. Each layer only calls the layer below it.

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

### 0.2 Data flow for one key press (`=` example)
```mermaid
sequenceDiagram
    actor User
    participant KP as PlasticKeypad
    participant CS as CalculatorScreen
    participant VM as CalculatorViewModel
    participant IN as CalculatorInput
    participant EN as CalculatorEngine
    participant FM as DisplayFormatter
    participant ST as _uiState StateFlow

    User->>KP: taps "="
    KP->>CS: onAction(CalculatorAction.Equals)
    CS->>VM: viewModel::onAction(Equals)
    VM->>IN: tokensForEvaluation()
    IN-->>VM: [Number, Operator, Number]
    VM->>EN: evaluate(tokens)
    alt Success(value)
        EN-->>VM: CalculationResult.Success
        VM->>FM: format(value)
        FM-->>VM: "18.5"
        VM->>IN: Evaluated(expression, "18.5")
    else Failure(error)
        EN-->>VM: CalculationResult.Failure
        VM->>IN: Failed(expression, error)
    end
    VM->>ST: _uiState.update { input.toUiState() }
    ST-->>CS: new CalculatorUiState
    CS-->>KP: recompose display and keypad
```

Rule of thumb: the ViewModel is the only class that calls the engine or formatter. The UI sees only `CalculatorUiState` and `CalculatorAction`, plus the `CalculatorError` value it displays. The domain never calls back up.

---

## 1. Scope and Non-Goals

**In scope**
- Four operations: `+`, `−`, `×`, `÷`, with standard precedence (`2 + 3 × 4 = 14`).
- Decimal entry, `C` (clear all), `⌫` (delete last input), and `±` (toggle sign).
- Edge cases: division by zero (including `0 ÷ 0`), consecutive operators, leading zeros, double decimal points, long input, overflow.
- Single screen in portrait and landscape, with fixed pastel keys in light and dark themes.

**Non-goals (v1)**
- History, memory keys, `%`, parentheses, scientific functions, thousands separators.
- Navigation, persistence (Room, DataStore), networking, Hilt, restoring state after the OS kills the process.
- Entering negatives by `0 − 5`. Use `±` instead.

**Landscape:** supported. The keypad keys are square where they fit, shrink toward 48 dp when the height is short, and scroll only below that (§4.3).

---

## 2. Package Layout (flattened)

```
com.example.calcajani
├── MainActivity.kt                      // setContent { CalcajaniTheme { CalculatorScreen() } }
├── domain/                              // pure Kotlin, ZERO android.* / androidx.* imports
│   ├── CalculatorEngine.kt
│   ├── DisplayFormatter.kt
│   ├── CalculatorInput.kt               // sealed input state + editing rules
│   └── CalculatorTypes.kt               // MathOperator, ExpressionToken, CalculationResult,
│                                        // CalculatorError, CalculatorLimits
└── ui/
    ├── theme/
    │   ├── Color.kt, Theme.kt, Type.kt  // existing
    │   └── CalcColors.kt                // fixed pastel palette (from design, §4.4)
    └── calculator/
        ├── CalculatorViewModel.kt
        ├── CalculatorUiState.kt         // CalculatorUiState, CalculatorAction, toUiState() mapper
        ├── CalculatorScreen.kt          // stateful CalculatorScreen + stateless CalculatorContent
        └── CalculatorComponents.kt      // CalculatorDisplay, PlasticKey, PlasticKeypad, KeyStyle
```

Tests mirror this structure under `app/src/test/java/com/example/calcajani/`. There is no `testutil/` folder (§6).
Design reference, not compiled: `docs/references/pastel-ui-reference.md`.

---

## 3. Domain

### 3.1 Types (`CalculatorTypes.kt`)
```kotlin
enum class MathOperator(val symbol: String) { Add("+"), Subtract("−"), Multiply("×"), Divide("÷") }

sealed interface CalculatorError {
    data object DivisionByZero : CalculatorError
    data object Overflow : CalculatorError
    data object InvalidExpression : CalculatorError   // defensive; unreachable from the UI
}

sealed interface CalculationResult {
    data class Success(val value: BigDecimal) : CalculationResult
    data class Failure(val error: CalculatorError) : CalculationResult
}

sealed interface ExpressionToken {
    data class Number(val text: String) : ExpressionToken   // raw text: "0.", "12.50", "-0", "-5" (ASCII '-')
    data class Operator(val operator: MathOperator) : ExpressionToken
}

object CalculatorLimits {
    const val MAX_DIGITS = 15     // digits per operand and per displayed result
    const val MAX_TOKENS = 30     // numbers + operators in one expression
}
```
`CalculationResult` is used instead of `Result` because `Result` would shadow `kotlin.Result`.

### 3.2 Engine (`CalculatorEngine.kt`)
```kotlin
class CalculatorEngine(private val mathContext: MathContext = MathContext.DECIMAL128) {
    fun evaluate(tokens: List<ExpressionToken>): CalculationResult
}
```
- Pure and stateless. Never throws. Input must have the shape `Number (Operator Number)*`; anything else returns `Failure(InvalidExpression)`.
- Parsing uses `BigDecimal(text)` only. Never `Double`, never `BigDecimal(double)`.
- Precedence in two passes: fold `×`/`÷` left to right into terms, then sum the terms with `+`/`−`.
- Multiplication and addition/subtraction are exact (operands are capped, so products stay small). Only division uses `mathContext` (DECIMAL128), so `1 ÷ 3` never throws on a non-terminating expansion.
- Division by zero (`5 ÷ 0`, `0 ÷ 0`) returns `Failure(DivisionByZero)`.
- The final value is rounded to 15 significant digits. If its absolute value is `≥ 10^15`, it returns `Failure(Overflow)`.

### 3.3 Display formatting (`DisplayFormatter.kt`)
`format(value: BigDecimal): String`:
1. `signum == 0` → `"0"`.
2. Round to 15 significant digits (`HALF_UP`).
3. Cap decimal places at 15 (`setScale(15 − integerDigits, HALF_UP)` when needed). This stops tiny values such as `1E-18` from printing too long.
4. `stripTrailingZeros()`. If the result is zero, return `"0"`. Otherwise return `toPlainString()`. Never `toString()`, so no `E` notation.
- Maximum output for successful calculator results (which the engine has already rounded and overflow-checked): 15 significant digits, plus an optional `-`, a `.`, and a leading `0` for values below 1, so at most 18 characters (for example `-0.333333333333333`). Arbitrary `BigDecimal` inputs passed directly to the formatter, such as `1E+20`, are rendered in full and can produce longer plain strings.
- Examples: `4.00` → `4`, `1000` → `1000`, `1 ÷ 3` → `0.333333333333333`, `1E-18` → `0`.

### 3.4 Input state (`CalculatorInput.kt`)

Sealed, so an impossible combination can't be represented:
```kotlin
sealed interface CalculatorInput {
    data class Editing(val tokens: List<ExpressionToken> = emptyList()) : CalculatorInput
    data class Evaluated(val expression: List<ExpressionToken>, val result: String) : CalculatorInput
    data class Failed(val expression: List<ExpressionToken>, val error: CalculatorError) : CalculatorInput
}
```
Each transition is a pure function on the sealed type: `appendDigit`, `appendDecimal`, `appendOperator`, `negate`, `delete`, `evaluate` (the `=` key; named `evaluate` to avoid clashing with `Any.equals`), `clear`.

**Expression cap (`MAX_TOKENS = 30`):** a key that would *add* a token (a new number or a new operator) is ignored when the expression already has 30 tokens. Keys that change an existing token still work: digits and `.` on the current number, replacing an operator, `±` on an existing number, and `⌫`.

**Transition table**

| Key | Editing | Evaluated | Failed |
|---|---|---|---|
| Digit `d` | Last token is `"0"` or `"-0"`: replace the digit, keep the sign. Number with 15 digits: ignore. Number: append. Operator or empty: add new Number `d` (cap applies). | Start fresh: `Editing([d])` | Start fresh: `Editing([d])` |
| `.` | Number already has `.`: ignore. Number: append `.`. Operator or empty: add new Number `"0."` (cap applies). | `Editing(["0."])` | `Editing(["0."])` |
| Operator `op` | Empty: `["0", op]`. Last is Operator: replace it. Last is Number: strip a trailing `.`, then append (cap applies). | `Editing([Number(result), op])` (continue from result) | Ignored |
| `±` | Last is Number: toggle its leading `-`. Zero stays `"0"` or `"-0"`, and both are allowed. Empty or last is Operator: add new Number `"-0"` (cap applies). | `Evaluated(expression, result)` with the result's sign flipped. A result of `"0"` is unchanged. | Ignored |
| `⌫` | Last is Operator: remove it. Last is Number: drop its last character, and remove the token if it becomes `""` or `"-"`. Empty: no-op. | Reset to `Editing()` | Reset to `Editing()` |
| `=` | Empty or a single Number: no-op. Otherwise evaluate `tokensForEvaluation()` (drops a trailing operator and a trailing `.`). Success → `Evaluated`. Failure → `Failed`. | No-op | Ignored |
| `C` | Reset | Reset | Reset |

**Notes**
- The digit cap counts digits only, so the sign and `.` don't count toward the 15 limit.
- `±` never leaves a bare `"-"` token. An empty entry starts at `"-0"`, so the display is always a valid number.
- Pressing `±` repeatedly alternates the sign, for example `5 → -5 → 5`, and `-0 → 0 → -0` on an empty entry.
- Negating a result changes only its sign text, so the expression line is unchanged.
- Results carry forward as displayed (15 digits, not full precision). What you see is what gets computed: `1 ÷ 3 =` shows `0.333333333333333`, and `× 3 =` on that displayed value gives `0.999999999999999`. By contrast, the single expression `1 ÷ 3 × 3 =` is computed at full precision and gives `1`.

---

## 4. Presentation

### 4.1 State and actions (`CalculatorUiState.kt`)
```kotlin
data class CalculatorUiState(
    val expression: String = "",              // "12 + 3 ×" while editing, "12 + 3 =" after evaluation
    val displayValue: String = "0",           // current entry or result; last Number token, else "0"
    val error: CalculatorError? = null,       // when set, the value line shows the error message instead
)

sealed interface CalculatorAction {
    data class Digit(val value: Char) : CalculatorAction      // '0'..'9'; anything else is ignored
    data class Operator(val operator: MathOperator) : CalculatorAction
    data object Decimal : CalculatorAction
    data object Negate : CalculatorAction                      // ±
    data object Equals : CalculatorAction
    data object Delete : CalculatorAction                      // ⌫
    data object Clear : CalculatorAction                       // C
}
```
- `CalculatorInput.toUiState()` is a pure mapper in `CalculatorUiState.kt`. It uses Unicode operator symbols for the expression text.
- The active-operator highlight is **dropped** for v1. The design doesn't include it, so it isn't part of the state.
- There is no `ConsumeError` action. The error stays on the display until the next digit, `.`, `⌫` or `C`, so it isn't a one-time event. `±` and operators are ignored while an error is shown (§3.4).

### 4.2 ViewModel (`CalculatorViewModel.kt`)
```kotlin
class CalculatorViewModel(
    private val engine: CalculatorEngine = CalculatorEngine(),
    private val formatter: DisplayFormatter = DisplayFormatter(),
) : ViewModel() {
    private var input: CalculatorInput = CalculatorInput.Editing()   // source of truth; only touched in onAction
    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    fun onAction(action: CalculatorAction) {
        input = when (action) { /* map to input functions; Equals runs engine + formatter */ }
        _uiState.update { input.toUiState() }
    }
}
```
- Standard `_uiState` pattern, as agreed. `input` is a private field and `_uiState` is the only published state.
- Evaluation runs synchronously in `onAction` on the main thread (§6). There are no `init {}` blocks, no `Channel`, no `LiveData`, and no dispatchers.

### 4.3 Compose and keypad layout

**Screen**
- `CalculatorScreen(viewModel: CalculatorViewModel = viewModel { CalculatorViewModel() })` collects state with `collectAsStateWithLifecycle()` and renders `CalculatorContent(uiState, viewModel::onAction)`. The ViewModel is never passed to children.
- `CalculatorContent` is stateless and wrapped in `Scaffold`. It applies `paddingValues` to its root.
- `MainActivity` hosts only `CalculatorScreen()`, with no nested `Scaffold`.

**Display (`CalculatorDisplay`, in `CalculatorComponents.kt`)**
- Expression line: `titleLarge`, `onSurfaceVariant`, `maxLines = 1`, `softWrap = false`.
- Value line: `displayLarge`, `maxLines = 1`, `softWrap = false`. It is a polite live region (`Modifier.semantics { liveRegion = LiveRegionMode.Polite }`), so TalkBack announces results.
- Font size is picked by the value's character count, with no `autoSize`. Thresholds (tune on device): up to 9 characters at 56 sp, up to 13 at 40 sp, and anything longer at 28 sp. The maximum is 18 characters.
- When `error` is set, the value line shows the error message in `colorScheme.error`.
- Spacing: 12 dp between the expression and the value line, and 32 dp between the display and the keypad. The display takes its natural height and sits directly above the keypad; spare height goes above it.

**Keypad (`PlasticKeypad`, in `CalculatorComponents.kt`)**
```
[ C ] [ ± ] [ ⌫ ] [ ÷ ]
[ 7 ] [ 8 ] [ 9 ] [ × ]
[ 4 ] [ 5 ] [ 6 ] [ − ]
[ 1 ] [ 2 ] [ 3 ] [ + ]
[   0   ] [ . ] [ = ]        (0 spans 2 columns)
```
- 19 keys in a 4-column grid with 12 dp gaps. Each key carries its `CalculatorAction`, and the keypad's only callback is `onAction: (CalculatorAction) -> Unit`. There is no string-to-action mapping.
- **Sizing:** the keypad is bottom-aligned and sizes to min(rows, available height). Key width comes from the width, and rows are square when they fit. When the height is short, rows shrink toward 48 dp, and the keypad scrolls vertically only below that (and horizontally only below 48 dp wide keys). The sizing maths is the pure function `keypadMetrics`. This replaces the fixed 65 dp key height in the design.
- Key colours by role: digits cream, operators lavender, utility keys (`C`, `±`, `⌫`) peach, `=` mint. Colours don't change between light and dark themes.

**Keys (pastel 3D, from the design)**
- Custom `Box` + `clickable`, with `indication = null` and `Role.Button`. Do not use Material `Button`, `FilledTonalButton` or `IconButton`.
- Face sinks 4 dp in 60 ms on press, then springs back with `Spring.DampingRatioMediumBouncy` and `Spring.StiffnessMediumLow`.
- A 5 dp tinted plate under each face, coloured from `KeyStyle.edge`. The 5 dp is part of the key's height, so the face is the key height minus 5 dp.
- Labels are `#1E2630`, 26 sp, `FontWeight.Medium`, set explicitly and never white.
- `TextHandleMove` haptic on each press.
- Each key has an explicit `contentDescription`: `⌫` is "Delete", `±` is "Negate", `C` is "Clear", `=` is "Equals", and the operators and digits use their names.
- Test tags: `btn_0`–`btn_9`, `btn_decimal`, `btn_add`, `btn_subtract`, `btn_multiply`, `btn_divide`, `btn_equals`, `btn_clear`, `btn_delete`, `btn_negate`, plus `display_expression` and `display_value`.

**Strings** (`res/values/strings.xml`): `error_division_by_zero` ("Can't divide by zero"), `error_overflow` ("Number too large"), `error_invalid` ("Invalid expression"), and content descriptions for the keys.

**Previews:** `@Preview` in light and dark for `CalculatorContent` (initial, mid-expression, a 17-character number, an error) and for `PlasticKeypad`.

### 4.4 Pastel palette and 3D keys (source: `docs/references/pastel-ui-reference.md`)
- `CalcColors` (`ui/theme/CalcColors.kt`) and `PlasticKey` / `PlasticKeypad` (`CalculatorComponents.kt`) are taken from the design files, adapted as §4.3 describes.
- **Documented exception to the architecture skill:** the skill forbids hardcoded hex colours in composables. This design needs fixed pastel colours in every theme, so the hex values live only in `CalcColors.kt`, and the key composables reference those tokens. This goes in the PR description.
- The reference file is the design source. android-dev follows it directly, and the reviewer checks the rules listed there.

---

## 5. Dependency Injection

**Decision: no Hilt.** Plain constructor injection with default arguments, plus `viewModel { CalculatorViewModel() }` from `lifecycle-viewmodel-compose`.
Why: the object graph has two stateless, pure collaborators with no Android dependencies and no scopes or qualifiers. Hilt would add a KSP plugin, an `Application` class and annotations for no testability gain.
Process-death restoration (D4) would add a `SavedStateHandle` parameter to the factory. It isn't in v1.
Revisit if a repository or persistence layer is ever added.

---

## 6. Dispatchers and Testing

**Decision: evaluation runs synchronously in `onAction` on the main thread, with no injected dispatcher.**
Why: operands are capped at 15 digits, expressions at 30 tokens, and products and sums are exact while division uses DECIMAL128, so evaluation costs microseconds. Moving it to a background dispatcher would open an ordering race, where a digit tapped during `=` could overtake it.
Since the ViewModel launches no coroutines, `MainDispatcherRule` and the `testutil/` folder are dropped.

**Testing**
- **Domain** (`CalculatorEngineTest`, `DisplayFormatterTest`, `CalculatorInputTest`): plain JUnit4, no coroutines.
- **Mapper** (`CalculatorUiStateMapperTest`): plain JUnit4.
- **ViewModel** (`CalculatorViewModelTest`): `runTest` and Turbine for emission sequences. For ignored inputs, assert `uiState.value` or `expectNoEvents()`, not `awaitItem()`, since `StateFlow` doesn't re-emit equal values.
- **Keypad model** (`CalculatorKeyTest`, JVM): each of the 19 keys maps to the right `CalculatorAction`, test tags are unique, and the grid has 4 columns with `0` spanning 2.
- Compose instrumented tests are optional and are not a merge gate.
- Test names use backticks and Arrange–Act–Assert, per the review-qa skill.
- Required cases beyond the review-qa matrix: `±` alternation (`5 → -5 → 5`, and empty → `-0` → `0`), `±` on a result, the 30-token cap (a new operator is ignored, while `⌫` and digits on the current number still work), and `=` on a trailing operator.
- Gate for every PR: `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` both green.

---

## 7. Build and Dependency Changes

`gradle/libs.versions.toml`:
- `[versions]`: rename `lifecycleRuntimeKtx` to `lifecycle` and move it to the latest stable release that syncs with AGP 9.5.3. Add `coroutines` (latest stable 1.10.x) and `turbine` (latest stable 1.2.x). Versions are pinned in T1 and checked by a successful build.
- `[libraries]`: `androidx-lifecycle-runtime-ktx` uses `lifecycle`. Add `androidx-lifecycle-runtime-compose`, `androidx-lifecycle-viewmodel-compose`, `kotlinx-coroutines-test` and `turbine`.

`app/build.gradle.kts`:
- `implementation(libs.androidx.lifecycle.runtime.compose)`
- `implementation(libs.androidx.lifecycle.viewmodel.compose)`
- `testImplementation(libs.kotlinx.coroutines.test)`
- `testImplementation(libs.turbine)`

No new plugins, no Hilt or KSP, no Room, Retrofit or Navigation, and no icon library. The `⌫` key uses a glyph, or an inline vector drawable if the glyph doesn't render.

---

## 8. Risks and Decisions

### 8.1 Decisions (final)

| # | Topic | Decision |
|---|---|---|
| D1 | Evaluation order | Precedence (`2 + 3 × 4 = 14`) |
| D2 | Result precision | Carried forward as displayed, at 15 digits |
| D3 | Overflow | Error at `≥ 10^15`. No E-notation anywhere |
| D4 | Process death | Not restored in v1 |
| D5 | `±` and `%` | `±` added (toggles sign). `%` omitted |
| D6 | `5 + =` | Gives `5` (trailing operator dropped) |
| D7 | Operator while in error | Ignored |
| D8 | Expression length | Capped at 30 tokens. Further additions ignored |
| D9 | `±` on empty entry | Starts `-0` |
| D10 | Active-operator highlight | Dropped for v1 |
| D11 | Display font sizing | By character count (thresholds in §4.3), not `autoSize` |
| D12 | Keypad | Design grid with `⌫` in the `%` slot. Typed `CalculatorAction`s. Weighted sizing with a 48 dp minimum, and scroll when needed |
| D13 | DI | No Hilt. Constructor defaults |
| D14 | Dispatchers | Synchronous on main. No `MainDispatcherRule` |

### 8.2 Risks

| # | Risk | Mitigation |
|---|---|---|
| R1 | Library versions vs AGP 9.5.3 / compileSdk 37 | Pin in T1 and verify with `assembleDebug` before other work merges |
| R2 | `Double` creeping in via `toDouble()` or literals | Reviewer greps for `Double`, `toDouble`, `Float`, and `BigDecimal(` with non-string args (T8) |
| R3 | Unicode `−`, `×`, `÷` leaking into numbers | Unicode symbols are display-only (`MathOperator.symbol`). Numbers always use ASCII `-` |
| R4 | Landscape height with a 48 dp minimum per key | Keypad scrolls instead of shrinking keys. Verified on a landscape emulator in T7 |
| R5 | `⌫` glyph missing from the system font | Check on an emulator in T5 (keypad) and T7 (final check). Fall back to an inline vector drawable |
| R6 | Fixed pastel colours vs the skill's "no hex in composables" rule | Hex limited to `CalcColors.kt`. Documented exception (§4.4) |
| R7 | `-0` entry shown on the display | Intended. It evaluates to `0`, and typing a digit replaces the zero |
