package com.example.calcajani.ui.calculator

import app.cash.turbine.test
import com.example.calcajani.domain.CalculatorError
import com.example.calcajani.domain.MathOperator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val add = CalculatorAction.Operator(MathOperator.Add)
    private val sub = CalculatorAction.Operator(MathOperator.Subtract)
    private val mul = CalculatorAction.Operator(MathOperator.Multiply)
    private val div = CalculatorAction.Operator(MathOperator.Divide)

    private fun CalculatorViewModel.press(vararg actions: CalculatorAction) = actions.forEach(::onAction)

    private fun CalculatorViewModel.type(text: String) = text.forEach { c ->
        onAction(if (c == '.') CalculatorAction.Decimal else CalculatorAction.Digit(c))
    }

    private val CalculatorViewModel.state get() = uiState.value

    // region B1 initial state

    @Test
    fun `initial state has empty expression, display 0 and no error`() = runTest {
        val viewModel = CalculatorViewModel()

        viewModel.uiState.test {
            assertEquals(CalculatorUiState(expression = "", displayValue = "0", error = null), awaitItem())
            expectNoEvents()
        }
    }

    // endregion

    // region B2 digits and leading zeros

    @Test
    fun `typing zero repeatedly keeps a single 0`() {
        val viewModel = CalculatorViewModel()

        viewModel.type("000")

        assertEquals("0", viewModel.state.displayValue)
        assertEquals("0", viewModel.state.expression)
    }

    @Test
    fun `typing five after zero replaces the leading zero`() {
        val viewModel = CalculatorViewModel()

        viewModel.type("05")

        assertEquals("5", viewModel.state.displayValue)
        assertEquals("5", viewModel.state.expression)
    }

    @Test
    fun `digits emit one state per press in order`() = runTest {
        val viewModel = CalculatorViewModel()

        viewModel.uiState.test {
            assertEquals("0", awaitItem().displayValue)

            viewModel.onAction(CalculatorAction.Digit('1'))
            assertEquals("1", awaitItem().displayValue)

            viewModel.onAction(CalculatorAction.Digit('2'))
            assertEquals("12", awaitItem().displayValue)
        }
    }

    @Test
    fun `non digit char is ignored and emits nothing`() = runTest {
        val viewModel = CalculatorViewModel()
        viewModel.type("7")

        viewModel.uiState.test {
            assertEquals("7", awaitItem().displayValue)

            viewModel.onAction(CalculatorAction.Digit('a'))
            viewModel.onAction(CalculatorAction.Digit('.'))
            viewModel.onAction(CalculatorAction.Digit('/'))
            viewModel.onAction(CalculatorAction.Digit(':'))

            expectNoEvents()
        }
        assertEquals("7", viewModel.state.expression)
    }

    @Test
    fun `non digit char does not leave the evaluated state`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("2")
        viewModel.press(add)
        viewModel.type("3")
        viewModel.press(CalculatorAction.Equals)
        val before = viewModel.state

        viewModel.onAction(CalculatorAction.Digit('x'))

        assertEquals(before, viewModel.state)
        assertEquals("2 + 3 =", viewModel.state.expression)
    }

    // endregion

    // region B3 decimal

    @Test
    fun `decimal on empty input produces 0 point`() {
        val viewModel = CalculatorViewModel()

        viewModel.onAction(CalculatorAction.Decimal)

        assertEquals("0.", viewModel.state.displayValue)
        assertEquals("0.", viewModel.state.expression)
    }

    @Test
    fun `second decimal in the same number is ignored`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("1.2")

        viewModel.onAction(CalculatorAction.Decimal)

        assertEquals("1.2", viewModel.state.displayValue)
    }

    @Test
    fun `ignored second decimal emits no new state`() = runTest {
        val viewModel = CalculatorViewModel()
        viewModel.type("1.2")

        viewModel.uiState.test {
            awaitItem()
            viewModel.onAction(CalculatorAction.Decimal)
            expectNoEvents()
        }
    }

    @Test
    fun `decimal after an operator starts a new number with 0 point`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("1")
        viewModel.press(add)

        viewModel.onAction(CalculatorAction.Decimal)

        assertEquals("1 + 0.", viewModel.state.expression)
        assertEquals("0.", viewModel.state.displayValue)
    }

    // endregion

    // region B4 operators

    @Test
    fun `operator is shown with its unicode symbol`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("6")

        viewModel.press(div)

        assertEquals("6 ÷", viewModel.state.expression)
        assertEquals("6", viewModel.state.displayValue)
    }

    @Test
    fun `operator on empty input prepends 0`() {
        val viewModel = CalculatorViewModel()

        viewModel.press(add)

        assertEquals("0 +", viewModel.state.expression)
    }

    @Test
    fun `pressing plus then minus replaces the pending operator`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")

        viewModel.press(add, sub)

        assertEquals("5 −", viewModel.state.expression)
    }

    @Test
    fun `two plus three times four equals fourteen`() {
        val viewModel = CalculatorViewModel()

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
        val viewModel = CalculatorViewModel()
        viewModel.type("8")
        viewModel.press(sub)
        viewModel.type("3")

        viewModel.uiState.test {
            assertEquals("8 − 3", awaitItem().expression)

            viewModel.onAction(CalculatorAction.Equals)

            val evaluated = awaitItem()
            assertEquals("8 − 3 =", evaluated.expression)
            assertEquals("5", evaluated.displayValue)
        }
    }

    @Test
    fun `negative result is shown with ascii minus`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("3")
        viewModel.press(sub)
        viewModel.type("8")

        viewModel.press(CalculatorAction.Equals)

        assertEquals("-5", viewModel.state.displayValue)
    }

    @Test
    fun `decimal addition is exact`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("0.1")
        viewModel.press(add)
        viewModel.type("0.2")

        viewModel.press(CalculatorAction.Equals)

        assertEquals("0.3", viewModel.state.displayValue)
    }

    @Test
    fun `equals on a single number does nothing`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")
        val before = viewModel.state

        viewModel.press(CalculatorAction.Equals)

        assertEquals(before, viewModel.state)
    }

    @Test
    fun `equals with trailing operator evaluates without it`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")
        viewModel.press(add)

        viewModel.press(CalculatorAction.Equals)

        assertEquals("5 =", viewModel.state.expression)
        assertEquals("5", viewModel.state.displayValue)
    }

    @Test
    fun `operator after a result continues from that result`() {
        val viewModel = CalculatorViewModel()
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
        val viewModel = CalculatorViewModel()
        viewModel.type("12")

        viewModel.onAction(CalculatorAction.Delete)

        assertEquals("1", viewModel.state.displayValue)
    }

    @Test
    fun `deleting the last remaining digit resets display to 0`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("1")

        viewModel.onAction(CalculatorAction.Delete)

        assertEquals("0", viewModel.state.displayValue)
        assertEquals("", viewModel.state.expression)
    }

    @Test
    fun `delete on empty input is ignored`() = runTest {
        val viewModel = CalculatorViewModel()

        viewModel.uiState.test {
            awaitItem()
            viewModel.onAction(CalculatorAction.Delete)
            expectNoEvents()
        }
    }

    @Test
    fun `delete removes a pending operator`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")
        viewModel.press(add)

        viewModel.onAction(CalculatorAction.Delete)

        assertEquals("5", viewModel.state.expression)
    }

    @Test
    fun `delete after a result returns to empty editing`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("2")
        viewModel.press(add)
        viewModel.type("3")
        viewModel.press(CalculatorAction.Equals)

        viewModel.onAction(CalculatorAction.Delete)

        assertEquals(CalculatorUiState(), viewModel.state)
    }

    @Test
    fun `clear resets expression, display and error`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)

        viewModel.onAction(CalculatorAction.Clear)

        assertEquals(CalculatorUiState(expression = "", displayValue = "0", error = null), viewModel.state)
    }

    @Test
    fun `clear mid expression resets everything`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("12")
        viewModel.press(mul)
        viewModel.type("3.")

        viewModel.onAction(CalculatorAction.Clear)

        assertEquals(CalculatorUiState(), viewModel.state)
    }

    // endregion

    // region B6 error recovery

    @Test
    fun `dividing by zero sets a DivisionByZero error`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")

        viewModel.press(CalculatorAction.Equals)

        assertEquals(CalculatorError.DivisionByZero, viewModel.state.error)
        assertEquals("5 ÷ 0 =", viewModel.state.expression)
    }

    @Test
    fun `typing a digit after an error clears it and starts fresh`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)

        viewModel.onAction(CalculatorAction.Digit('7'))

        assertEquals(CalculatorUiState(expression = "7", displayValue = "7", error = null), viewModel.state)
    }

    @Test
    fun `operator is ignored while in the error state`() = runTest {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)

        viewModel.uiState.test {
            assertEquals(CalculatorError.DivisionByZero, awaitItem().error)
            viewModel.onAction(add)
            expectNoEvents()
        }
    }

    @Test
    fun `decimal after an error starts a fresh 0 point`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)

        viewModel.onAction(CalculatorAction.Decimal)

        assertEquals(CalculatorUiState(expression = "0.", displayValue = "0.", error = null), viewModel.state)
    }

    @Test
    fun `delete after an error clears it and returns to empty editing`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)

        viewModel.onAction(CalculatorAction.Delete)

        assertEquals(CalculatorUiState(), viewModel.state)
    }

    // endregion

    // region negate

    @Test
    fun `negate alternates the sign of the current number`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")

        viewModel.onAction(CalculatorAction.Negate)
        assertEquals("-5", viewModel.state.displayValue)

        viewModel.onAction(CalculatorAction.Negate)
        assertEquals("5", viewModel.state.displayValue)
    }

    @Test
    fun `negate on empty input alternates between -0 and 0`() {
        val viewModel = CalculatorViewModel()

        viewModel.onAction(CalculatorAction.Negate)
        assertEquals("-0", viewModel.state.displayValue)

        viewModel.onAction(CalculatorAction.Negate)
        assertEquals("0", viewModel.state.displayValue)

        viewModel.onAction(CalculatorAction.Negate)
        assertEquals("-0", viewModel.state.displayValue)
    }

    @Test
    fun `negate keeps the ascii minus in the expression text`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")
        viewModel.onAction(CalculatorAction.Negate)
        viewModel.press(add)
        viewModel.type("3")

        assertEquals("-5 + 3", viewModel.state.expression)
    }

    @Test
    fun `negate on a result flips its sign and keeps the expression`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("2")
        viewModel.press(add)
        viewModel.type("3")
        viewModel.press(CalculatorAction.Equals)

        viewModel.onAction(CalculatorAction.Negate)

        assertEquals("-5", viewModel.state.displayValue)
        assertEquals("2 + 3 =", viewModel.state.expression)
    }

    @Test
    fun `negate on a result of zero is ignored`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("1")
        viewModel.press(sub)
        viewModel.type("1")
        viewModel.press(CalculatorAction.Equals)

        viewModel.onAction(CalculatorAction.Negate)

        assertEquals("0", viewModel.state.displayValue)
    }

    @Test
    fun `negate is ignored in the error state`() {
        val viewModel = CalculatorViewModel()
        viewModel.type("5")
        viewModel.press(div)
        viewModel.type("0")
        viewModel.press(CalculatorAction.Equals)
        val before = viewModel.state

        viewModel.onAction(CalculatorAction.Negate)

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
        val viewModel = CalculatorViewModel()
        viewModel.fillToTokenCap()
        val before = viewModel.state

        viewModel.onAction(CalculatorAction.Digit('5'))

        assertEquals(before, viewModel.state)
    }

    @Test
    fun `decimal at the 30 token cap is ignored`() {
        val viewModel = CalculatorViewModel()
        viewModel.fillToTokenCap()
        val before = viewModel.state

        viewModel.onAction(CalculatorAction.Decimal)

        assertEquals(before, viewModel.state)
    }

    @Test
    fun `operator at the 30 token cap replaces the trailing operator without growing`() {
        val viewModel = CalculatorViewModel()
        viewModel.fillToTokenCap()

        viewModel.press(mul)

        val tokens = viewModel.state.expression.split(" ")
        assertEquals(30, tokens.size)
        assertEquals("×", tokens.last())
    }

    @Test
    fun `delete at the 30 token cap removes the operator and digits then work on the current number`() {
        val viewModel = CalculatorViewModel()
        viewModel.fillToTokenCap()

        viewModel.onAction(CalculatorAction.Delete)
        assertEquals(29, viewModel.state.expression.split(" ").size)

        viewModel.onAction(CalculatorAction.Digit('2'))

        assertEquals("12", viewModel.state.displayValue)
        assertEquals(29, viewModel.state.expression.split(" ").size)
    }

    @Test
    fun `new operator at 29 tokens is accepted and reaches the cap`() {
        val viewModel = CalculatorViewModel()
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
        val viewModel = CalculatorViewModel()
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
