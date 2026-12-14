package com.example.calcajani.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

class CalculatorEngine(private val mathContext: MathContext = MathContext.DECIMAL128) {

    private val resultContext = MathContext(CalculatorLimits.MAX_DIGITS, RoundingMode.HALF_UP)
    private val overflowLimit = BigDecimal.TEN.pow(CalculatorLimits.MAX_DIGITS)

    fun evaluate(tokens: List<ExpressionToken>): CalculationResult =
        try {
            compute(tokens)
        } catch (e: ArithmeticException) {
            failure(CalculatorError.InvalidExpression)
        }

    private fun compute(tokens: List<ExpressionToken>): CalculationResult {
        if (tokens.isEmpty() || tokens.size % 2 == 0) return failure(CalculatorError.InvalidExpression)

        val numbers = mutableListOf<BigDecimal>()
        val operators = mutableListOf<MathOperator>()
        tokens.forEachIndexed { index, token ->
            val isOperandSlot = index % 2 == 0
            when {
                isOperandSlot && token is ExpressionToken.Operand ->
                    numbers += parse(token.text) ?: return failure(CalculatorError.InvalidExpression)
                !isOperandSlot && token is ExpressionToken.Operator -> operators += token.operator
                else -> return failure(CalculatorError.InvalidExpression)
            }
        }

        // Pass 1: fold ×/÷ left to right into terms.
        val terms = mutableListOf(numbers[0])
        val termSigns = mutableListOf(MathOperator.Add)
        operators.forEachIndexed { i, op ->
            val rhs = numbers[i + 1]
            when (op) {
                // Exact: at most 15 operands of <=16 digits, so products stay a few hundred digits.
                MathOperator.Multiply -> terms[terms.lastIndex] = terms.last().multiply(rhs)
                MathOperator.Divide -> {
                    if (rhs.signum() == 0) return failure(CalculatorError.DivisionByZero)
                    terms[terms.lastIndex] = terms.last().divide(rhs, mathContext)
                }
                MathOperator.Add, MathOperator.Subtract -> {
                    terms += rhs
                    termSigns += op
                }
            }
        }

        // Pass 2: sum terms with +/−. Exact (no MathContext); only the final result is rounded.
        var total = terms[0]
        for (i in 1 until terms.size) {
            total = if (termSigns[i] == MathOperator.Add) {
                total.add(terms[i])
            } else {
                total.subtract(terms[i])
            }
        }

        val rounded = total.round(resultContext)
        if (rounded.abs() >= overflowLimit) return failure(CalculatorError.Overflow)
        return success(rounded)
    }

    // Plain ASCII decimal only (no exponent, no Unicode digits); the regex guarantees BigDecimal(text) cannot throw.
    private fun parse(text: String): BigDecimal? =
        if (PLAIN_DECIMAL.matches(text)) BigDecimal(text) else null // "0." and "-0" are valid

    private fun success(value: BigDecimal): CalculationResult = CalculationResult.Success(value)

    private fun failure(error: CalculatorError): CalculationResult = CalculationResult.Failure(error)

    private companion object {
        val PLAIN_DECIMAL = Regex("-?(?:[0-9]+\\.?[0-9]*|\\.[0-9]+)")
    }
}
