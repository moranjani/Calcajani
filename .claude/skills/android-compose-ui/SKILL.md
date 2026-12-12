---
name: android-compose-ui
description: Comprehensive Jetpack Compose UI, Material 3, Scaffold, Lifecycle-Aware State Collection, Event Decision Tree, and Navigation standards.
---

# Jetpack Compose UI & Material 3 Standards

This skill defines the standards for building clean, accessible, lifecycle-safe, and previewable Jetpack Compose user interfaces.

---

## 1. Screen vs. Content Pattern (Stateless & Previewable)

Every screen MUST be split into two layers:
1. **Stateful Screen Composable:** Obtains the `ViewModel`, collects `StateFlow` using `collectAsStateWithLifecycle()`, and handles side effects via `LaunchedEffect`.
2. **Stateless Content Composable:** Receives only immutable data (`uiState`) and event callbacks (`onAction: (CalculatorAction) -> Unit`).

```kotlin
// ✅ Modern: Stateful wrapper + Stateless content
@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CalculatorContent(
        uiState = uiState,
        onAction = viewModel::onAction
    )
}

@Composable
fun CalculatorContent(
    uiState: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Display & Keypad composables
        }
    }
}
```

---

## 2. State Collection & Side Effects in Compose

| Modern (Preferred) | Legacy (Avoid) |
|-------------------|----------------|
| `collectAsStateWithLifecycle()` | `collectAsState()` (continues collecting in background) |
| Single `uiState` object per screen | Dozens of separate `collectAsState` calls |
| `LaunchedEffect(key)` for one-time side effects | Triggering navigation/dialogs directly inside composition |
| `DisposableEffect(Unit)` for listener/resource cleanup | Manual lifecycle callbacks (`onResume` / `onDestroy`) |

### Consuming One-Time State Events
```kotlin
// ✅ Modern: Reacting to one-time state updates safely
LaunchedEffect(uiState.error) {
    uiState.error?.let { error ->
        snackbarHostState.showSnackbar(error.message)
        onAction(CalculatorAction.ConsumeError)
    }
}
```

---

## 3. Event Handling Decision Tree

Not every UI interaction belongs in the ViewModel. Follow this decision tree:

| Event Type | Where to Handle | Example |
|------------|-----------------|--------|
| **Pure UI state** (expand/collapse, scroll position, local press animation) | Locally inside Composable (`remember { mutableStateOf(...) }`) | `var expanded by remember { mutableStateOf(false) }` |
| **Business logic / state mutation** (math input, calculation, validation) | Delegate to ViewModel via `onAction(...)` | `onAction(CalculatorAction.Digit('7'))` |
| **ViewModel output** (error banner, navigation) | Observe via `uiState` + `LaunchedEffect` | `uiState.error` |

### List Item Callbacks (`LazyColumn` / `LazyRow`)
When rendering dynamic lists, embed lightweight callbacks or pass item IDs upward rather than passing a `ViewModel` into list items:
```kotlin
@Composable
fun HistoryItemRow(
    item: CalculationHistoryItem,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onSelect(item.result) }
            .padding(16.dp)
    ) {
        Text(text = item.expression, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        Text(text = item.result, style = MaterialTheme.typography.titleMedium)
    }
}
```

---

## 4. Scaffold & Insets Rules (Mandatory)

Every top-level Compose screen **must** be wrapped in `Scaffold`:
* **Insets & IME Handling:** Always apply the `paddingValues` passed by `Scaffold` (`Modifier.padding(paddingValues)`) to the root container so system status bars, navigation bars, and soft keyboards never overlap content.
* **Sticky Bottom Actions:** Place fixed bottom bars/buttons inside `Scaffold(bottomBar = { ... })` rather than manually aligning items at the bottom of a `Box`.
* **Never** replace `Scaffold` with a raw `Box` + manual `statusBarsPadding()` unless building a full-screen splash/overlay with explicit justification.

---

## 5. Material 3, Responsive Layouts & Accessibility

| Modern (Preferred) | Legacy (Avoid) |
|-------------------|----------------|
| `MaterialTheme.colorScheme` & `MaterialTheme.typography` | Hardcoded `Color(0xFF...)` or raw `sp` sizes in components |
| Proportional weights (`Modifier.weight(1f)`) for grids/keypads | Fixed hardcoded `dp` heights that clip on small screens |
| `Modifier.testTag("btn_equals")` & `contentDescription` on icons | Unlabeled `Icon`s or untestable UI nodes |
| `@Preview(showBackground = true)` for Light & Dark themes | Relying solely on manual emulator runs |

### Keypad Layout Best Practices
* Use equal `Modifier.weight(1f)` across rows and columns so buttons scale proportionally across portrait, landscape, and compact viewports.
* Prevent text overflow on long numbers by combining `maxLines = 1`, `softWrap = false`, and dynamic font scaling or horizontal scroll (`rememberScrollState()`) on the display readout.

---

## 6. Navigation Compose Rules (When Multi-Screen)

* Use typed routes (`sealed interface` / `@Serializable` routes) instead of raw string concatenation.
* When configuring `NavHost` transitions on `navigation-compose 2.10+`, always mirror `popEnterTransition` / `popExitTransition` onto `predictivePopEnterTransition` / `predictivePopExitTransition` so predictive back gestures match top-bar back navigation.
