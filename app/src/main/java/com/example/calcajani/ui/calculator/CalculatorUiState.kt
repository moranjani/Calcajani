package com.example.calcajani.ui.calculator

import com.example.calcajani.domain.CalculatorError
import com.example.calcajani.domain.CalculatorInput
import com.example.calcajani.domain.ExpressionToken
import com.example.calcajani.domain.MathOperator

data class CalculatorUiState(
    val expression: String = "",
    val displayValue: String = "0",
    val error: CalculatorError? = null,
)

sealed interface CalculatorAction {
    /** Only '0'..'9' are accepted; any other char is ignored. */
    data class Digit(val value: Char) : CalculatorAction
    data class Operator(val operator: MathOperator) : CalculatorAction
    data object Decimal : CalculatorAction
    data object Negate : CalculatorAction
    data object Equals : CalculatorAction
    data object Delete : CalculatorAction
    data object Clear : CalculatorAction
}

fun CalculatorInput.toUiState(): CalculatorUiState = when (this) {
    is CalculatorInput.Editing -> CalculatorUiState(
        expression = tokens.toText(),
        displayValue = tokens.lastOperandText(),
    )
    is CalculatorInput.Evaluated -> CalculatorUiState(
        expression = "${expression.toText()} =",
        displayValue = result,
    )
    is CalculatorInput.Failed -> CalculatorUiState(
        expression = "${expression.toText()} =",
        displayValue = expression.lastOperandText(),
        error = error,
    )
}

private fun List<ExpressionToken>.toText(): String = joinToString(" ") { token ->
    when (token) {
        is ExpressionToken.Operand -> token.text
        is ExpressionToken.Operator -> token.operator.symbol
    }
}

private fun List<ExpressionToken>.lastOperandText(): String =
    filterIsInstance<ExpressionToken.Operand>().lastOrNull()?.text ?: "0"
