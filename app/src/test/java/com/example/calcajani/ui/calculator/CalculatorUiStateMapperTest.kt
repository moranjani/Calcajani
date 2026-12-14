package com.example.calcajani.ui.calculator

import com.example.calcajani.domain.CalculatorError
import com.example.calcajani.domain.CalculatorInput
import com.example.calcajani.domain.ExpressionToken.Number as NumberToken
import com.example.calcajani.domain.ExpressionToken.Operator
import com.example.calcajani.domain.MathOperator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorUiStateMapperTest {

    @Test
    fun `editing maps all four operators to their unicode symbols`() {
        val input = CalculatorInput.Editing(
            listOf(
                NumberToken("1"), Operator(MathOperator.Add),
                NumberToken("2"), Operator(MathOperator.Subtract),
                NumberToken("3"), Operator(MathOperator.Multiply),
                NumberToken("4"), Operator(MathOperator.Divide),
                NumberToken("5"),
            ),
        )

        val state = input.toUiState()

        assertEquals("1 + 2 − 3 × 4 ÷ 5", state.expression)
    }

    @Test
    fun `editing keeps negative numbers with ascii minus`() {
        val input = CalculatorInput.Editing(
            listOf(NumberToken("-5"), Operator(MathOperator.Add), NumberToken("3")),
        )

        assertEquals("-5 + 3", input.toUiState().expression)
    }

    @Test
    fun `editing uses the last number token as display value`() {
        val input = CalculatorInput.Editing(
            listOf(NumberToken("12"), Operator(MathOperator.Add), NumberToken("3.")),
        )

        assertEquals("3.", input.toUiState().displayValue)
    }

    @Test
    fun `editing with trailing operator shows the last number as display value`() {
        val input = CalculatorInput.Editing(listOf(NumberToken("7"), Operator(MathOperator.Add)))

        assertEquals("7", input.toUiState().displayValue)
    }

    @Test
    fun `editing with no tokens falls back to empty expression and display 0`() {
        val state = CalculatorInput.Editing().toUiState()

        assertEquals(CalculatorUiState(expression = "", displayValue = "0", error = null), state)
    }

    @Test
    fun `editing with only an operator falls back to display 0`() {
        val input = CalculatorInput.Editing(listOf(Operator(MathOperator.Add)))

        assertEquals("0", input.toUiState().displayValue)
    }

    @Test
    fun `editing has null error`() {
        val input = CalculatorInput.Editing(listOf(NumberToken("1")))

        assertNull(input.toUiState().error)
    }

    @Test
    fun `evaluated appends equals suffix and shows result as display value`() {
        val input = CalculatorInput.Evaluated(
            expression = listOf(NumberToken("2"), Operator(MathOperator.Multiply), NumberToken("3")),
            result = "6",
        )

        val state = input.toUiState()

        assertEquals("2 × 3 =", state.expression)
        assertEquals("6", state.displayValue)
    }

    @Test
    fun `evaluated has null error`() {
        val input = CalculatorInput.Evaluated(
            listOf(NumberToken("1"), Operator(MathOperator.Add), NumberToken("1")),
            "2",
        )

        assertNull(input.toUiState().error)
    }

    @Test
    fun `failed appends equals suffix and passes the error through`() {
        val input = CalculatorInput.Failed(
            expression = listOf(NumberToken("5"), Operator(MathOperator.Divide), NumberToken("0")),
            error = CalculatorError.DivisionByZero,
        )

        val state = input.toUiState()

        assertEquals("5 ÷ 0 =", state.expression)
        assertEquals(CalculatorError.DivisionByZero, state.error)
    }

    @Test
    fun `failed uses the last number of the expression as display value`() {
        val input = CalculatorInput.Failed(
            expression = listOf(NumberToken("5"), Operator(MathOperator.Divide), NumberToken("0")),
            error = CalculatorError.DivisionByZero,
        )

        assertEquals("0", input.toUiState().displayValue)
    }

    @Test
    fun `failed shows a nonzero final operand rather than the zero fallback`() {
        val input = CalculatorInput.Failed(
            expression = listOf(
                NumberToken("999999999999999"),
                Operator(MathOperator.Multiply),
                NumberToken("2"),
            ),
            error = CalculatorError.Overflow,
        )

        val state = input.toUiState()

        assertEquals("2", state.displayValue)
        assertEquals("999999999999999 × 2 =", state.expression)
        assertEquals(CalculatorError.Overflow, state.error)
    }

    @Test
    fun `failed with no number token falls back to display 0`() {
        val input = CalculatorInput.Failed(emptyList(), CalculatorError.InvalidExpression)

        val state = input.toUiState()

        assertEquals("0", state.displayValue)
        assertEquals(CalculatorError.InvalidExpression, state.error)
    }

    @Test
    fun `failed passes every error type through unchanged`() {
        val expression = listOf(NumberToken("1"), Operator(MathOperator.Add), NumberToken("1"))

        val errors = listOf(
            CalculatorError.DivisionByZero,
            CalculatorError.Overflow,
            CalculatorError.InvalidExpression,
        )
        errors.forEach { error ->
            assertEquals(error, CalculatorInput.Failed(expression, error).toUiState().error)
        }
    }
}
