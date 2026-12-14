package com.example.calcajani.domain

import com.example.calcajani.domain.ExpressionToken.Number
import com.example.calcajani.domain.ExpressionToken.Operator

/** Immutable input state machine. Every transition returns a new value. */
sealed interface CalculatorInput {

    data class Editing(val tokens: List<ExpressionToken> = emptyList()) : CalculatorInput

    data class Evaluated(val expression: List<ExpressionToken>, val result: String) : CalculatorInput

    data class Failed(val expression: List<ExpressionToken>, val error: CalculatorError) : CalculatorInput

    fun appendDigit(digit: Char): CalculatorInput {
        if (digit !in '0'..'9') return this
        return when (this) {
            is Editing -> {
                val last = tokens.lastOrNull()
                when {
                    last is Number && (last.text == "0" || last.text == "-0") ->
                        copy(tokens = tokens.replaceLast(Number(last.text.dropLast(1) + digit)))
                    last is Number ->
                        if (last.text.count { it in '0'..'9' } >= CalculatorLimits.MAX_DIGITS) this
                        else copy(tokens = tokens.replaceLast(Number(last.text + digit)))
                    else -> addToken(Number(digit.toString()))
                }
            }
            is Evaluated, is Failed -> Editing(listOf(Number(digit.toString())))
        }
    }

    fun appendDecimal(): CalculatorInput = when (this) {
        is Editing -> {
            val last = tokens.lastOrNull()
            when {
                last is Number -> if ('.' in last.text) this else copy(tokens = tokens.replaceLast(Number(last.text + ".")))
                else -> addToken(Number("0."))
            }
        }
        is Evaluated, is Failed -> Editing(listOf(Number("0.")))
    }

    fun appendOperator(operator: MathOperator): CalculatorInput = when (this) {
        is Editing -> when (val last = tokens.lastOrNull()) {
            null -> Editing(listOf(Number("0"), Operator(operator)))
            is Operator -> copy(tokens = tokens.replaceLast(Operator(operator)))
            is Number ->
                if (tokens.size >= CalculatorLimits.MAX_TOKENS) this
                else Editing(tokens.replaceLast(Number(last.text.removeSuffix("."))) + Operator(operator))
        }
        is Evaluated -> Editing(listOf(Number(result), Operator(operator)))
        is Failed -> this
    }

    fun negate(): CalculatorInput = when (this) {
        is Editing -> {
            val last = tokens.lastOrNull()
            if (last is Number) copy(tokens = tokens.replaceLast(Number(last.text.toggleSign())))
            else addToken(Number("-0"))
        }
        is Evaluated -> if (result == "0") this else copy(result = result.toggleSign())
        is Failed -> this
    }

    fun delete(): CalculatorInput = when (this) {
        is Editing -> when (val last = tokens.lastOrNull()) {
            null -> this
            is Operator -> copy(tokens = tokens.dropLast(1))
            is Number -> {
                val text = last.text.dropLast(1)
                copy(tokens = if (text.isEmpty() || text == "-") tokens.dropLast(1) else tokens.replaceLast(Number(text)))
            }
        }
        is Evaluated, is Failed -> Editing()
    }

    /** The `=` key. Named `evaluate` to avoid clashing with `Any.equals`. */
    fun evaluate(engine: CalculatorEngine = CalculatorEngine()): CalculatorInput {
        if (this !is Editing || tokens.size < 2) return this
        val expression = tokensForEvaluation()
        return when (val outcome = engine.evaluate(expression)) {
            is CalculationResult.Success -> Evaluated(expression, DisplayFormatter.format(outcome.value))
            is CalculationResult.Failure -> Failed(expression, outcome.error)
        }
    }

    fun clear(): CalculatorInput = Editing()
}

/** Drops a trailing operator, then a trailing "." from the last number. */
private fun CalculatorInput.Editing.tokensForEvaluation(): List<ExpressionToken> {
    val trimmed = if (tokens.last() is Operator) tokens.dropLast(1) else tokens
    val last = trimmed.lastOrNull() as? Number ?: return trimmed
    return trimmed.replaceLast(Number(last.text.removeSuffix(".")))
}

private fun CalculatorInput.Editing.addToken(token: ExpressionToken): CalculatorInput =
    if (tokens.size >= CalculatorLimits.MAX_TOKENS) this else copy(tokens = tokens + token)

private fun List<ExpressionToken>.replaceLast(token: ExpressionToken): List<ExpressionToken> =
    dropLast(1) + token

private fun String.toggleSign(): String = if (startsWith("-")) substring(1) else "-$this"
