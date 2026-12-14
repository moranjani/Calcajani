package com.example.calcajani.domain

import com.example.calcajani.domain.ExpressionToken.Number as NumberToken
import com.example.calcajani.domain.ExpressionToken.Operator

private val DEFAULT_ENGINE = CalculatorEngine()

/**
 * Immutable input state machine. Every transition returns a new value.
 *
 * Token lists are not defensively copied; callers must pass lists they will not mutate afterwards.
 *
 * Digit cap: a number holds at most [CalculatorLimits.MAX_DIGITS] digits. Only digits count (not the sign
 * or the point), and the leading `0` of a fraction counts, so `0.` accepts 14 fractional digits.
 * A carried-forward result may exceed the cap (e.g. 16 digits for 0.333333333333333); it parses fine
 * but accepts no further digits.
 */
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
                    last is NumberToken && (last.text == "0" || last.text == "-0") ->
                        copy(tokens = tokens.replaceLast(NumberToken(last.text.dropLast(1) + digit)))
                    last is NumberToken ->
                        if (last.text.count { it in '0'..'9' } >= CalculatorLimits.MAX_DIGITS) this
                        else copy(tokens = tokens.replaceLast(NumberToken(last.text + digit)))
                    else -> addToken(NumberToken(digit.toString()))
                }
            }
            is Evaluated, is Failed -> Editing(listOf(NumberToken(digit.toString())))
        }
    }

    fun appendDecimal(): CalculatorInput = when (this) {
        is Editing -> {
            val last = tokens.lastOrNull()
            when {
                last is NumberToken ->
                    if ('.' in last.text) this else copy(tokens = tokens.replaceLast(NumberToken(last.text + ".")))
                else -> addToken(NumberToken("0."))
            }
        }
        is Evaluated, is Failed -> Editing(listOf(NumberToken("0.")))
    }

    fun appendOperator(operator: MathOperator): CalculatorInput = when (this) {
        is Editing -> when (val last = tokens.lastOrNull()) {
            null -> Editing(listOf(NumberToken("0"), Operator(operator)))
            is Operator -> copy(tokens = tokens.replaceLast(Operator(operator)))
            is NumberToken ->
                if (tokens.size >= CalculatorLimits.MAX_TOKENS) this
                else Editing(tokens.replaceLast(NumberToken(last.text.removeSuffix("."))) + Operator(operator))
        }
        is Evaluated -> Editing(listOf(NumberToken(result), Operator(operator)))
        is Failed -> this
    }

    fun negate(): CalculatorInput = when (this) {
        is Editing -> {
            val last = tokens.lastOrNull()
            if (last is NumberToken) copy(tokens = tokens.replaceLast(NumberToken(last.text.toggleSign())))
            else addToken(NumberToken("-0"))
        }
        is Evaluated -> if (result == "0") this else copy(result = result.toggleSign())
        is Failed -> this
    }

    fun delete(): CalculatorInput = when (this) {
        is Editing -> when (val last = tokens.lastOrNull()) {
            null -> this
            is Operator -> copy(tokens = tokens.dropLast(1))
            is NumberToken -> {
                val text = last.text.dropLast(1)
                copy(
                    tokens = if (text.isEmpty() || text == "-") tokens.dropLast(1)
                    else tokens.replaceLast(NumberToken(text)),
                )
            }
        }
        is Evaluated, is Failed -> Editing()
    }

    /** The `=` key. Named `evaluate` to avoid clashing with `Any.equals`. */
    fun evaluate(engine: CalculatorEngine = DEFAULT_ENGINE): CalculatorInput {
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
    val last = trimmed.lastOrNull() as? NumberToken ?: return trimmed
    return trimmed.replaceLast(NumberToken(last.text.removeSuffix(".")))
}

private fun CalculatorInput.Editing.addToken(token: ExpressionToken): CalculatorInput =
    if (tokens.size >= CalculatorLimits.MAX_TOKENS) this else copy(tokens = tokens + token)

private fun List<ExpressionToken>.replaceLast(token: ExpressionToken): List<ExpressionToken> =
    dropLast(1) + token

private fun String.toggleSign(): String = if (startsWith("-")) substring(1) else "-$this"
