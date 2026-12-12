---
name: android-architecture
description: Comprehensive Android MVVM, Clean Architecture, Kotlin, StateFlow, Coroutines, Dependency Injection, and Domain logic standards.
---

# Android Architecture, State Management & Kotlin Standards

This skill defines the modern Android engineering standards for architecture, state production, concurrency, dependency injection, and error handling. Always prefer modern reactive Kotlin patterns over legacy approaches.

---

## 1. Architecture & Layering Patterns

| Modern (Preferred) | Legacy (Avoid) |
|-------------------|----------------|
| **MVVM with Clean Domain / Repository pattern** | Direct data access or business logic in Activities/UI |
| ViewModels with `@HiltViewModel` (or clean constructor injection) | Manual ViewModel instantiation or static singletons |
| Pure Kotlin Domain Layer (`domain/`) with zero `android.*` imports | Coupling business rules to Android framework classes |
| `StateFlow` / `MutableStateFlow` for reactive state | `LiveData`, callbacks, or RxJava |
| Feature-based packages (`ui/calculator/`, `domain/usecase/`) | Layer-only monolithic packages or Java POJOs |

### Data Flow Architecture (Unidirectional Data Flow)
```
┌─────────────────────────────────────────────────────────────┐
│                        COMPOSE UI                           │
│  val uiState by viewModel.uiState                           │
│      .collectAsStateWithLifecycle()                         │
│  Button(onClick = { viewModel.onAction(...) })              │
└─────────────────────────────────────────────────────────────┘
                          │                    ▲
                          │ Events (Actions)   │ Immutable State
                          ▼                    │
┌─────────────────────────────────────────────────────────────┐
│                       VIEWMODEL                             │
│  _uiState.update { it.copy(...) }                           │
│  Coordinates UseCases / Repositories on viewModelScope      │
└─────────────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────────────┐
│                 DOMAIN / REPOSITORY LAYER                   │
│  Pure Kotlin UseCases, Engines & Data Sources               │
└─────────────────────────────────────────────────────────────┘
```

---

## 2. UI State Management & Naming Conventions

| Modern (Preferred) | Legacy (Avoid) |
|-------------------|----------------|
| `sealed interface` / `sealed class` for mutually exclusive states | Multiple conflicting boolean flags (`isLoading`, `isError`) |
| Single `_uiState: MutableStateFlow<UiState>` exposed via `.asStateFlow()` | Multiple independent `StateFlow`s for screen state |
| Pattern: `<Functionality>UiState` (e.g., `CalculatorUiState`) | Inconsistent naming or uppercase `*UIState` |
| Atomic state updates via `_uiState.update { it.copy(...) }` | Direct assignment `_uiState.value = ...` |


### Example: Sealed Interface & Data Class State Modeling
```kotlin
// ✅ Modern: Clear, immutable UI state with descriptive naming
data class CalculatorUiState(
    val expression: String = "",
    val displayValue: String = "0",
    val activeOperator: MathOperator? = null,
    val error: CalculatorError? = null
)

// ✅ Modern: Sealed hierarchy for mutually exclusive screen states
sealed interface ScreenUiState<out T> {
    data object Loading : ScreenUiState<Nothing>
    data object Empty : ScreenUiState<Nothing>
    data class Success<T>(val data: T) : ScreenUiState<T>
    data class Error(val error: AppError) : ScreenUiState<Nothing>
}

// In ViewModel: Private mutable, public immutable
private val _uiState = MutableStateFlow(CalculatorUiState())
val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()
```

---

## 3. UI Event Handling & One-Time Events

**Core Principle:** UI triggers events → ViewModel processes → State updates → UI recomposes.

### Naming Convention for Event Handlers
* Prefer a single sealed `onAction(action: CalculatorAction)` entry point or explicit `on<Event>()` handlers:
  * `fun onDigitEntered(digit: Char)`
  * `fun onOperatorSelected(operator: MathOperator)`
  * `fun onEqualsClicked()`
  * `fun onClearClicked()`
  * `CalculatorAction.ConsumeError` (clears the error through `onAction`)
  * `fun consumeNavigation()`

### One-Time Events (Navigation, Toasts, Dialogs)
Model one-time events as properties inside `UiState` paired with a `consume*()` method rather than using `Channel`:
```kotlin
// ✅ Modern: State-backed one-time event handling
sealed interface NavigationEvent {
    data object Idle : NavigationEvent
    data class NavigateTo(val route: String) : NavigationEvent
}

// In ViewModel
fun onCompleted(route: String) {
    _uiState.update { it.copy(navigation = NavigationEvent.NavigateTo(route)) }
}

fun consumeNavigation() {
    _uiState.update { it.copy(navigation = NavigationEvent.Idle) }
}
```

---

## 4. Coroutines, Dispatchers & Flow Strategies

| Modern (Preferred) | Legacy (Avoid) |
|-------------------|----------------|
| `viewModelScope.launch` with `CoroutineExceptionHandler` | `GlobalScope` or `runBlocking` |
| `withContext(ioDispatcher)` for heavy/off-main work | `CoroutineScope(Dispatchers.IO).launch` |
| Injected dispatchers (`@IoDispatcher`, `@DefaultDispatcher`) | Hardcoded `Dispatchers.IO` / `Dispatchers.Default` |
| `combine()` + `stateIn()` for merging multiple streams | Multiple nested `.collect { }` blocks |
| `SharingStarted.WhileSubscribed(5_000)` | `SharingStarted.Eagerly` (wastes resources) |
| `onSubscription { }` for lazy data loading | Kicking off heavy data loads inside `init { }` |

### Why `SharingStarted.WhileSubscribed(5_000)`?
- Stops upstream flows 5 seconds after the last UI subscriber leaves (e.g., app backgrounded).
- Preserves active state across configuration changes (screen rotation) within the 5-second grace period.

### Example: Main-Safe Background Work

```kotlin
// ✅ Modern: Main-safe execution with injected dispatcher
// Assumes coroutineExceptionHandler is defined in the ViewModel
fun performCalculation(expression: String) {
    viewModelScope.launch(coroutineExceptionHandler) {
        _uiState.update { it.copy(error = null) }
        val result = withContext(defaultDispatcher) {
            calculatorEngine.evaluate(expression)
        }
        _uiState.update { it.copy(displayValue = result) }
    }
}

```

---

## 5. Dependency Injection & SavedStateHandle

| Modern (Preferred) | Legacy (Avoid) |
|-------------------|----------------|
| Constructor injection (`@Inject constructor`) | Service locators or static factories |
| Qualifier annotations for `CoroutineDispatcher`s | Untestable hardcoded dispatchers |
| `SavedStateHandle` for surviving process death on user inputs | Losing user input on OS process kill |

### Crucial Hilt Rule: Never Inject `@HiltViewModel` Into Another Class
`@HiltViewModel` classes must only be obtained via `hiltViewModel()` in Compose or `by viewModels()`. Never inject a ViewModel into a Manager/Service constructor (causes compile-time Hilt graph errors).

---

## 6. Precision & Error Handling Rules

| Modern (Preferred) | Legacy (Avoid) |
|-------------------|----------------|
| `BigDecimal("string")` for all decimal/arithmetic calculations | `Double`, `Float`, or `BigDecimal(double)` |
| Typed `sealed interface` domain errors (e.g., `DivisionByZero`) | Uncaught exceptions (`ArithmeticException`) |
| Safe `when` expressions with explicit fallback cases | Throwing crashes on unexpected inputs |

```kotlin
// ✅ Exact precision: Strip trailing zeros cleanly for display
val a = BigDecimal("0.1")
val b = BigDecimal("0.2")
val sum = a.add(b).stripTrailingZeros().toPlainString() // "0.3"
```

---

## 7. Scaffolding Template: Standard ViewModel
```kotlin
@HiltViewModel
class CalculatorViewModel @Inject constructor(
    private val calculatorEngine: CalculatorEngine,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    fun onAction(action: CalculatorAction) {
        when (action) {
            is CalculatorAction.Digit -> handleDigit(action.value)
            is CalculatorAction.Operator -> handleOperator(action.operator)
            CalculatorAction.Decimal -> handleDecimal()
            CalculatorAction.Equals -> handleEquals()
            CalculatorAction.Clear -> _uiState.update { CalculatorUiState() }
            CalculatorAction.Delete -> handleDelete()
            CalculatorAction.ConsumeError -> _uiState.update { it.copy(error = null) }
        }
    }
}
```