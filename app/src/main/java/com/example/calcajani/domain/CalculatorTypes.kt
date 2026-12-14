package com.example.calcajani.domain

import java.math.BigDecimal

enum class MathOperator(val symbol: String) {
    Add("+"),
    Subtract("−"),
    Multiply("×"),
    Divide("÷"),
}

sealed interface CalculatorError {
    data object DivisionByZero : CalculatorError
    data object Overflow : CalculatorError
    data object InvalidExpression : CalculatorError
}

sealed interface CalculationResult {
    data class Success(val value: BigDecimal) : CalculationResult
    data class Failure(val error: CalculatorError) : CalculationResult
}

sealed interface ExpressionToken {
    /** Raw text such as "0.", "12.50", "-0", "-5" (ASCII '-'). */
    data class Operand(val text: String) : ExpressionToken
    data class Operator(val operator: MathOperator) : ExpressionToken
}

object CalculatorLimits {
    /** Digits per operand and per displayed result. */
    const val MAX_DIGITS = 15

    /** Numbers + operators in one expression. */
    const val MAX_TOKENS = 30
}
