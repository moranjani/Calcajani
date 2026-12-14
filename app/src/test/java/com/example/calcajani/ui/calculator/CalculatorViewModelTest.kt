package com.example.calcajani.ui.calculator

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.cash.turbine.test
import com.example.calcajani.domain.CalculatorError
import com.example.calcajani.domain.MathOperator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalculatorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    /** Stands in for the lifecycle-aware screen collector; WhileSubscribed only updates with one. */
    private val collectorScope = CoroutineScope(testDispatcher + Job())

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() {
        collectorScope.cancel()
        store.clear() // cancels viewModelScope so no stateIn collector outlives the test
        Dispatchers.resetMain()
    }

    /**
     * One ViewModel per test: the store returns the same instance for repeated calls.
     * An active uiState collector is started so that reads of uiState.value see updates.
     */
    private fun createViewModel(): CalculatorViewModel =
        ViewModelProvider(
            store,
            viewModelFactory { initializer { CalculatorViewModel() } },
        )[CalculatorViewModel::class.java].also { viewModel ->
            collectorScope.launch { viewModel.uiState.collect {} }
            testDispatcher.scheduler.advanceUntilIdle()
        }

    /** Sends the action, then lets the asynchronously published uiState catch up. */
    private fun CalculatorViewModel.send(action: CalculatorAction) {
        onAction(action)
        testDispatcher.scheduler.advanceUntilIdle()
    }

    private val add = CalculatorAction.Operator(MathOperator.Add)
    private val sub = CalculatorAction.Operator(MathOperator.Subtract)
    private val mul = CalculatorAction.Operator(MathOperator.Multiply)
    private val div = CalculatorAction.Operator(MathOperator.Divide)

    private fun CalculatorViewModel.press(vararg actions: CalculatorAction) = actions.forEach { send(it) }

    private fun CalculatorViewModel.type(text: String) = text.forEach { c ->
        send(if (c == '.') CalculatorAction.Decimal else CalculatorAction.Digit(c))
    }

    private val CalculatorViewModel.state get() = uiState.value

    // region B1 initial state

    @Test
    fun `initial state has empty expression, display 0 and no error`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(CalculatorUiState(expression = "", displayValue = "0", error = null), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `uiState keeps publishing during the grace period and stops after five seconds`() {
        // Own store and no fixture collector: this test controls exactly when uiState is subscribed.
        val ownStore = ViewModelStore()
        val scheduler = testDispatcher.scheduler
        val scope = CoroutineScope(testDispatcher + Job())
        try {
            val viewModel = ViewModelProvider(
                ownStore,
                viewModelFactory { initializer { CalculatorViewModel() } },
            )[CalculatorViewModel::class.java]

            val firstCollector = scope.launch { viewModel.uiState.collect {} }
            scheduler.advanceUntilIdle()

            viewModel.send(CalculatorAction.Digit('5'))
            assertEquals("5", viewModel.state.displayValue)

            // Grace period: no collector, but sharing stays alive, so the next action still publishes.
            // runCurrent instead of advanceUntilIdle, which would jump past the stop timeout.
            firstCollector.cancel()
            scheduler.advanceTimeBy(1_000)
            viewModel.onAction(CalculatorAction.Digit('7'))
            scheduler.runCurrent()
            assertEquals("57", viewModel.state.displayValue)

            // Grace period over: sharing stopped, so the operator is not published.
            scheduler.advanceTimeBy(5_000)
            viewModel.onAction(add)
            scheduler.runCurrent()
            assertEquals("57", viewModel.state.displayValue)
            assertEquals("57", viewModel.state.expression)

            // A new subscriber restarts sharing and sees the latest state.
            val secondCollector = scope.launch { viewModel.uiState.collect {} }
            scheduler.advanceUntilIdle()
            assertEquals("57 +", viewModel.state.expression)
            assertEquals("57", viewModel.state.displayValue)

            secondCollector.cancel()
        } finally {
            scope.cancel()
            ownStore.clear()
        }
    }

    // endregion

    // region B2 digits and leading zeros

    @Test
    fun `typing zero repeatedly keeps a single 0`() {
        val viewModel = createViewModel()

        viewModel.type("000")

        assertEquals("0", viewModel.state.displayValue)
        assertEquals("0", viewModel.state.expression)
    }

    @Test
    fun `typing five after zero replaces the leading zero`() {
        val viewModel = createViewModel()

        viewModel.type("05")

        assertEquals("5", viewModel.state.displayValue)
        assertEquals("5", viewModel.state.expression)
    }

    @Test
    fun `digits emit one state per press in order`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals("0", awaitItem().displayValue)

            viewModel.send(CalculatorAction.Digit('1'))
            assertEquals("1", awaitItem().displayValue)

            viewModel.send(CalculatorAction.Digit('2'))
            assertEquals("12", awaitItem().displayValue)
        }
    }

    @Test
    fun `non digit char is ignored and emits nothing`() = runTest {
        val viewModel = createViewModel()
        viewModel.type("7")

        viewModel.uiState.test {
            assertEquals("7", awaitItem().displayValue)

            viewModel.send(CalculatorAction.Digit('a'))
            viewModel.send(CalculatorAction.Digit('.'))
            viewModel.send(CalculatorAction.Digit('/'))
            viewModel.send(CalculatorAction.Digit(':'))

            expectNoEvents()
        }
        assertEquals("7", viewModel.state.expression)
    }

    @Test
    fun `non digit char does not leave the evaluated state`() {
        val viewModel = createViewModel()
        viewModel.type("2")
        viewModel.press(add)
        viewModel.type("3")
        viewModel.press(CalculatorAction.Equals)
        val before = viewModel.state

        viewModel.send(CalculatorAction.Digit('x'))

        assertEquals(before, viewModel.state)
        assertEquals("2 + 3 =", viewModel.state.expression)
    }

    // endregion

    // region B3 decimal

    @Test
    fun `decimal on empty input produces 0 point`() {
        val viewModel = createViewModel()

        viewModel.send(CalculatorAction.Decimal)

        assertEquals("0.", viewModel.state.displayValue)
        assertEquals("0.", viewModel.state.expression)
    }

    @Test
    fun `second decimal in the same number is ignored`() {
        val viewModel = createViewModel()
        viewModel.type("1.2")

        viewModel.send(CalculatorAction.Decimal)

        assertEquals("1.2", viewModel.state.displayValue)
    }

    @Test
    fun `ignored second decimal emits no new state`() = runTest {
        val viewModel = createViewModel()
        viewModel.type("1.2")

        viewModel.uiState.test {
            awaitItem()
            viewModel.send(CalculatorAction.Decimal)
            expectNoEvents()
        }
    }

    @Test
    fun `decimal after an operator starts a new number with 0 point`() {
        val viewModel = createViewModel()
        viewModel.type("1")
        viewModel.press(add)

        viewModel.send(CalculatorAction.Decimal)

        assertEquals("1 + 0.", viewModel.state.expression)
        assertEquals("0.", viewModel.state.displayValue)
    }

    // endregion

    // region B4 operators

    @Test
    fun `operator is shown with its unicode symbol`() {
        val viewModel = createViewModel()
        viewModel.type("6")

        viewModel.press(div)

        assertEquals("6 ÷", viewModel.state.expression)
        assertEquals("6", viewModel.state.displayValue)
    }

    @Test
    fun `operator on empty input prepends 0`() {
        val viewModel = createViewModel()

        viewModel.press(add)

        assertEquals("0 +", viewModel.state.expression)
    }

    @Test
    fun `pressing plus then minus replaces the pending operator`() {
        val viewModel = createViewModel()
        viewModel.type("5")

        viewModel.press(add, sub)

        assertEquals("5 −", viewModel.state.expression)
    }

    @Test
    fun `two plus three times four equals fourteen`() {
        val viewModel = createViewModel()

        viewModel.type("2")
        viewModel.press(add)
        viewModel.type("3")
        viewModel.press(mul)
        viewModel.type("4")
        viewModel.press(CalculatorAction.Equals)

        assertEquals("2 + 3 × 4 =", viewModel.state.expression)
        assertEquals("14", viewModel.state.displayValue)
        assertNull(viewModel.state.error)
    }

    @Test
    fun `equals emits the evaluated state after the editing state`() = runTest {
        val viewModel = createViewModel()
        viewModel.type("8")
        viewModel.press(sub)
        viewModel.type("3")

        viewModel.uiState.test {
            assertEquals("8 − 3", awaitItem().expression)

            viewModel.send(CalculatorAction.Equals)

            val evaluated = awaitItem()
            assertEquals("8 − 3 =", evaluated.expression)
            assertEquals("5", evaluated.displayValue)
        }
    }

    @Test
    fun `negative result is shown with ascii minus`() {
        val viewModel = createViewModel()
        viewModel.type("3")
        viewModel.press(sub)
        viewModel.type("8")

        viewModel.press(CalculatorAction.Equals)

        assertEquals("-5", viewModel.state.displayValue)
    }

    @Test
    fun `decimal addition is exact`() {
        val viewModel = createViewModel()
        viewModel.type("0.1")
        viewModel.press(add)
        viewModel.type("0.2")

        viewModel.press(CalculatorAction.Equals)

        assertEquals("0.3", viewModel.state.displayValue)
    }

    @Test
    fun `equals on a single number does nothing`() {
        val viewModel = createViewModel()
        viewModel.type("5")
        val before = viewModel.state

        viewModel.press(CalculatorAction.Equals)

        assertEquals(before, viewModel.state)
    }

    @Test
    fun `equals with trailing operator evaluates without it`() {
        val viewModel = createViewModel()
        viewModel.type("5")
        viewModel.press(add)

        viewModel.press(CalculatorAction.Equals)

        assertEquals("5 =", viewModel.state.expression)
        assertEquals("5", viewModel.state.displayValue)
    }

    @Test
    fun `operator after a result continues from that result`() {
        val viewModel = createViewModel()
        viewModel.type("2")
        viewModel.press(add)
        viewModel.type("3")
        viewModel.press(CalculatorAction.Equals)

        viewModel.press(add)
        viewModel.type("1")
        viewModel.press(CalculatorAction.Equals)

        assertEquals("5 + 1 =", viewModel.state.expression)
        assertEquals("6", viewModel.state.displayValue)
    }

    // endregion

    // region B5 delete and clear

    @Test
    fun `delete removes the last digit`() {
        val viewModel = createViewModel()
        viewModel.type("12")

        viewModel.send(CalculatorAction.Delete)

        assertEquals("1", viewModel.state.displayValue)
    }

    @Test
    fun `deleting the last remaining digit resets display to 0`() {
        val viewModel = createViewModel()
        viewModel.type("1")

        viewModel.send(CalculatorAction.Delete)

        assertEquals("0", viewModel.state.displayValue)
        assertEquals("", viewModel.state.expression)
    }

    @Test
    fun `delete on empty input is ignored`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            awaitItem()
            viewModel.send(CalculatorAction.Delete)
            expectNoEvents()
        }
    }

    @Test
    fun `delete removes a pending operator`() {
        val viewModel = createViewModel()
        viewModel.type("5")
        viewModel.press(add)

        viewModel.send(CalculatorAction.Delete)

        assertEquals("5", viewModel.state.expression)
    }

    @Test
    fun `delete after a result returns to empty editing`() {
        val viewModel = createViewModel()
        viewModel.type("2")
        viewModel.press(add)
        viewModel.type("3")
        viewModel.press(CalculatorAction.Equals)

        viewModel.send(CalculatorAction.Delete)

        assertEquals(CalculatorUiState(), viewModel.state)
    }

    @Test
    fun `clear resets expression, display and error`() {
        val viewModel = createViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)

        viewModel.send(CalculatorAction.Clear)

        assertEquals(CalculatorUiState(expression = "", displayValue = "0", error = null), viewModel.state)
    }

    @Test
    fun `clear mid expression resets everything`() {
        val viewModel = createViewModel()
        viewModel.type("12")
        viewModel.press(mul)
        viewModel.type("3.")

        viewModel.send(CalculatorAction.Clear)

        assertEquals(CalculatorUiState(), viewModel.state)
    }

    // endregion

    // region B6 error recovery

    @Test
    fun `dividing by zero sets a DivisionByZero error`() {
        val viewModel = createViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")

        viewModel.press(CalculatorAction.Equals)

        assertEquals(CalculatorError.DivisionByZero, viewModel.state.error)
        assertEquals("5 ÷ 0 =", viewModel.state.expression)
    }

    @Test
    fun `typing a digit after an error clears it and starts fresh`() {
        val viewModel = createViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)

        viewModel.send(CalculatorAction.Digit('7'))

        assertEquals(CalculatorUiState(expression = "7", displayValue = "7", error = null), viewModel.state)
    }

    @Test
    fun `operator is ignored while in the error state`() = runTest {
        val viewModel = createViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)

        viewModel.uiState.test {
            assertEquals(CalculatorError.DivisionByZero, awaitItem().error)
            viewModel.send(add)
            expectNoEvents()
        }
    }

    @Test
    fun `decimal after an error starts a fresh 0 point`() {
        val viewModel = createViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)

        viewModel.send(CalculatorAction.Decimal)

        assertEquals(CalculatorUiState(expression = "0.", displayValue = "0.", error = null), viewModel.state)
    }

    @Test
    fun `delete after an error clears it and returns to empty editing`() {
        val viewModel = createViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)

        viewModel.send(CalculatorAction.Delete)

        assertEquals(CalculatorUiState(), viewModel.state)
    }

    // endregion

    // region negate

    @Test
    fun `negate alternates the sign of the current number`() {
        val viewModel = createViewModel()
        viewModel.type("5")

        viewModel.send(CalculatorAction.Negate)
        assertEquals("-5", viewModel.state.displayValue)

        viewModel.send(CalculatorAction.Negate)
        assertEquals("5", viewModel.state.displayValue)
    }

    @Test
    fun `negate on empty input alternates between -0 and 0`() {
        val viewModel = createViewModel()

        viewModel.send(CalculatorAction.Negate)
        assertEquals("-0", viewModel.state.displayValue)

        viewModel.send(CalculatorAction.Negate)
        assertEquals("0", viewModel.state.displayValue)

        viewModel.send(CalculatorAction.Negate)
        assertEquals("-0", viewModel.state.displayValue)
    }

    @Test
    fun `negate keeps the ascii minus in the expression text`() {
        val viewModel = createViewModel()
        viewModel.type("5")
        viewModel.send(CalculatorAction.Negate)
        viewModel.press(add)
        viewModel.type("3")

        assertEquals("-5 + 3", viewModel.state.expression)
    }

    @Test
    fun `negate on a result flips its sign and keeps the expression`() {
        val viewModel = createViewModel()
        viewModel.type("2")
        viewModel.press(add)
        viewModel.type("3")
        viewModel.press(CalculatorAction.Equals)

        viewModel.send(CalculatorAction.Negate)

        assertEquals("-5", viewModel.state.displayValue)
        assertEquals("2 + 3 =", viewModel.state.expression)
    }

    @Test
    fun `negate on a result of zero is ignored`() {
        val viewModel = createViewModel()
        viewModel.type("1")
        viewModel.press(sub)
        viewModel.type("1")
        viewModel.press(CalculatorAction.Equals)

        viewModel.send(CalculatorAction.Negate)

        assertEquals("0", viewModel.state.displayValue)
    }

    @Test
    fun `negate is ignored in the error state`() {
        val viewModel = createViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)
        val before = viewModel.state

        viewModel.send(CalculatorAction.Negate)

        assertEquals(before, viewModel.state)
    }

    // endregion

    // region 30-token cap

    /** Builds "1 + 1 + ... +" ending in an operator with exactly 30 tokens. */
    private fun CalculatorViewModel.fillToTokenCap() {
        type("1")
        repeat(14) {
            press(add)
            type("1")
        }
        press(add) // 15 numbers + 15 operators = 30 tokens
    }

    @Test
    fun `digit at the 30 token cap is ignored`() {
        val viewModel = createViewModel()
        viewModel.fillToTokenCap()
        val before = viewModel.state

        viewModel.send(CalculatorAction.Digit('5'))

        assertEquals(before, viewModel.state)
    }

    @Test
    fun `decimal at the 30 token cap is ignored`() {
        val viewModel = createViewModel()
        viewModel.fillToTokenCap()
        val before = viewModel.state

        viewModel.send(CalculatorAction.Decimal)

        assertEquals(before, viewModel.state)
    }

    @Test
    fun `operator at the 30 token cap replaces the trailing operator without growing`() {
        val viewModel = createViewModel()
        viewModel.fillToTokenCap()

        viewModel.press(mul)

        val tokens = viewModel.state.expression.split(" ")
        assertEquals(30, tokens.size)
        assertEquals("×", tokens.last())
    }

    @Test
    fun `delete at the 30 token cap removes the operator and digits then work on the current number`() {
        val viewModel = createViewModel()
        viewModel.fillToTokenCap()

        viewModel.send(CalculatorAction.Delete)
        assertEquals(29, viewModel.state.expression.split(" ").size)

        viewModel.send(CalculatorAction.Digit('2'))

        assertEquals("12", viewModel.state.displayValue)
        assertEquals(29, viewModel.state.expression.split(" ").size)
    }

    @Test
    fun `new operator at 29 tokens is accepted and reaches the cap`() {
        val viewModel = createViewModel()
        viewModel.type("1")
        repeat(14) {
            viewModel.press(add)
            viewModel.type("1")
        }

        viewModel.press(add)

        assertEquals(30, viewModel.state.expression.split(" ").size)
    }

    // endregion

    // region Carried-forward result over the digit cap

    @Test
    fun `over-cap carried result ignores further digits and still evaluates`() {
        val viewModel = createViewModel()
        viewModel.type("1")
        viewModel.press(div)
        viewModel.type("3")
        viewModel.press(CalculatorAction.Equals, add, CalculatorAction.Delete)
        viewModel.type("5")

        assertEquals("0.333333333333333", viewModel.state.displayValue)

        viewModel.press(add)
        viewModel.type("1")
        viewModel.press(CalculatorAction.Equals)

        assertEquals("1.33333333333333", viewModel.state.displayValue)
        assertNull(viewModel.state.error)
    }

    // endregion
}
