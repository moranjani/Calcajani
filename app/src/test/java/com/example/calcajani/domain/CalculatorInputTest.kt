package com.example.calcajani.domain

import com.example.calcajani.domain.ExpressionToken.Number as NumberToken
import com.example.calcajani.domain.ExpressionToken.Operator
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculatorInputTest {

    private val add = Operator(MathOperator.Add)
    private val sub = Operator(MathOperator.Subtract)

    private fun empty(): CalculatorInput = CalculatorInput.Editing()

    private fun CalculatorInput.type(digits: String): CalculatorInput =
        digits.fold(this) { input, c -> if (c == '.') input.appendDecimal() else input.appendDigit(c) }

    private fun editing(vararg tokens: ExpressionToken) = CalculatorInput.Editing(tokens.toList())

    /** Alternating "1 + 1 + ..." with [count] tokens (ends in an operator when count is even). */
    private fun alternating(count: Int): List<ExpressionToken> =
        List(count) { if (it % 2 == 0) NumberToken("1") else add }

    private fun evaluated(result: String) =
        CalculatorInput.Evaluated(listOf(NumberToken("1"), add, NumberToken("1")), result)

    private fun failed() =
        CalculatorInput.Failed(
            listOf(NumberToken("1"), Operator(MathOperator.Divide), NumberToken("0")),
            CalculatorError.DivisionByZero,
        )

    // region Leading zeros

    @Test
    fun `zero then zero stays a single 0`() =
        assertEquals(editing(NumberToken("0")), empty().type("00"))

    @Test
    fun `zero then five becomes 5`() =
        assertEquals(editing(NumberToken("5")), empty().type("05"))

    @Test
    fun `existing token 0 then five becomes 5`() =
        assertEquals(editing(NumberToken("5")), editing(NumberToken("0")).appendDigit('5'))

    @Test
    fun `negative zero then five becomes -5`() =
        assertEquals(editing(NumberToken("-5")), editing(NumberToken("-0")).appendDigit('5'))

    @Test
    fun `non digit character is ignored`() =
        assertEquals(editing(NumberToken("1")), empty().type("1").appendDigit('x'))

    // endregion

    // region Decimal point

    @Test
    fun `decimal on empty gives 0 point`() =
        assertEquals(editing(NumberToken("0.")), empty().appendDecimal())

    @Test
    fun `second decimal in same number is ignored`() =
        assertEquals(editing(NumberToken("1.2")), empty().type("1.2."))

    @Test
    fun `decimal after operator starts 0 point number`() =
        assertEquals(
            editing(NumberToken("5"), add, NumberToken("0.")),
            empty().type("5").appendOperator(MathOperator.Add).appendDecimal(),
        )

    // endregion

    // region Operators

    @Test
    fun `operator replaces pending operator`() {
        val result = empty().type("5").appendOperator(MathOperator.Add).appendOperator(MathOperator.Subtract)
        assertEquals(editing(NumberToken("5"), sub), result)
    }

    @Test
    fun `operator on empty yields 0 and operator`() =
        assertEquals(editing(NumberToken("0"), add), empty().appendOperator(MathOperator.Add))

    @Test
    fun `trailing decimal is stripped when operator is added`() =
        assertEquals(editing(NumberToken("5"), add), empty().type("5.").appendOperator(MathOperator.Add))

    @Test
    fun `trailing decimal is stripped from negative number when operator is added`() =
        assertEquals(editing(NumberToken("-0"), add), editing(NumberToken("-0.")).appendOperator(MathOperator.Add))

    // endregion

    // region Digit limit

    @Test
    fun `sixteenth digit is ignored`() {
        val fifteen = "123456789012345"
        assertEquals(editing(NumberToken(fifteen)), empty().type(fifteen + "6"))
    }

    @Test
    fun `fifteen digits are accepted`() {
        val fifteen = "123456789012345"
        assertEquals(editing(NumberToken(fifteen)), empty().type(fifteen))
    }

    @Test
    fun `decimal point and sign do not count toward digit limit`() {
        val input = empty().type("1234567890123.4").negate()
        assertEquals(editing(NumberToken("-1234567890123.4")), input)
        assertEquals(editing(NumberToken("-1234567890123.45")), input.appendDigit('5'))
    }

    @Test
    fun `multi-digit negative number accepts more digits`() =
        assertEquals(editing(NumberToken("-123")), editing(NumberToken("-12")).appendDigit('3'))

    // endregion

    // region Negate

    @Test
    fun `negate toggles 5 to -5 and back`() {
        val negated = empty().type("5").negate()
        assertEquals(editing(NumberToken("-5")), negated)
        assertEquals(editing(NumberToken("5")), negated.negate())
    }

    @Test
    fun `negate on empty yields -0 then 0 then -0`() {
        val first = empty().negate()
        assertEquals(editing(NumberToken("-0")), first)
        val second = first.negate()
        assertEquals(editing(NumberToken("0")), second)
        assertEquals(editing(NumberToken("-0")), second.negate())
    }

    @Test
    fun `negate on operator adds -0`() =
        assertEquals(
            editing(NumberToken("5"), add, NumberToken("-0")),
            empty().type("5").appendOperator(MathOperator.Add).negate(),
        )

    @Test
    fun `negate on evaluated flips the result`() =
        assertEquals(evaluated("-2"), evaluated("2").negate())

    @Test
    fun `negate on evaluated negative result flips back`() =
        assertEquals(evaluated("2"), evaluated("-2").negate())

    @Test
    fun `negate on evaluated then operator continues from negated result`() =
        assertEquals(editing(NumberToken("-2"), add), evaluated("2").negate().appendOperator(MathOperator.Add))

    @Test
    fun `negate on evaluated zero is unchanged`() =
        assertEquals(evaluated("0"), evaluated("0").negate())

    // endregion

    // region Delete

    @Test
    fun `delete on empty is a no-op`() =
        assertEquals(empty(), empty().delete())

    @Test
    fun `delete removes last digit`() =
        assertEquals(editing(NumberToken("12")), empty().type("123").delete())

    @Test
    fun `delete of single digit removes the token`() =
        assertEquals(empty(), empty().type("5").delete())

    @Test
    fun `delete on operator removes the operator`() =
        assertEquals(editing(NumberToken("5")), empty().type("5").appendOperator(MathOperator.Add).delete())

    @Test
    fun `delete on -5 removes the whole token`() =
        assertEquals(empty(), editing(NumberToken("-5")).delete())

    @Test
    fun `delete on -0 removes the whole token`() =
        assertEquals(empty(), empty().negate().delete())

    @Test
    fun `delete on 0 point leaves 0`() =
        assertEquals(editing(NumberToken("0")), empty().appendDecimal().delete())

    @Test
    fun `delete on negative number removes last digit`() =
        assertEquals(editing(NumberToken("-1")), editing(NumberToken("-12")).delete())

    @Test
    fun `delete on negative 0 point leaves -0`() =
        assertEquals(editing(NumberToken("-0")), editing(NumberToken("-0.")).delete())

    @Test
    fun `delete on evaluated resets to empty`() =
        assertEquals(empty(), evaluated("2").delete())

    @Test
    fun `delete on failed resets to empty`() =
        assertEquals(empty(), failed().delete())

    // endregion

    // region Evaluate

    @Test
    fun `evaluate with trailing operator evaluates the rest`() {
        val result = empty().type("5").appendOperator(MathOperator.Add).evaluate()
        assertEquals(CalculatorInput.Evaluated(listOf(NumberToken("5")), "5"), result)
    }

    @Test
    fun `evaluate on single number is a no-op`() {
        val input = empty().type("5")
        assertEquals(input, input.evaluate())
    }

    @Test
    fun `evaluate on empty is a no-op`() =
        assertEquals(empty(), empty().evaluate())

    @Test
    fun `evaluate computes simple sum`() {
        val result = empty().type("2").appendOperator(MathOperator.Add).type("3").evaluate()
        assertEquals(
            CalculatorInput.Evaluated(listOf(NumberToken("2"), add, NumberToken("3")), "5"),
            result
        )
    }

    @Test
    fun `evaluate strips trailing decimal from last operand`() {
        val result = empty().type("2").appendOperator(MathOperator.Add).type("3.").evaluate()
        assertEquals(
            CalculatorInput.Evaluated(listOf(NumberToken("2"), add, NumberToken("3")), "5"),
            result
        )
    }

    @Test
    fun `evaluate division by zero yields Failed with DivisionByZero`() {
        val result = empty().type("5").appendOperator(MathOperator.Divide).type("0").evaluate()
        assertEquals(
            CalculatorInput.Failed(
                listOf(NumberToken("5"), Operator(MathOperator.Divide), NumberToken("0")),
                CalculatorError.DivisionByZero
            ),
            result
        )
    }

    @Test
    fun `one divided by three times three rounds to 1 at 15 digits`() {
        val result = empty().type("1").appendOperator(MathOperator.Divide).type("3")
            .appendOperator(MathOperator.Multiply).type("3").evaluate()
        assertEquals("1", (result as CalculatorInput.Evaluated).result)
    }

    // endregion

    // region Token cap

    /** Builds a keypad-reachable state ending in a number by key transitions. Use odd [tokenCount] only. */
    private fun keypadExpression(tokenCount: Int): CalculatorInput {
        var input = empty().type("1")
        while ((input as CalculatorInput.Editing).tokens.size < tokenCount) {
            input = input.appendOperator(MathOperator.Add).appendDigit('1')
        }
        assertEquals(tokenCount, (input as CalculatorInput.Editing).tokens.size)
        return input
    }

    private fun reachCap(): CalculatorInput.Editing {
        val atCap = keypadExpression(29).appendOperator(MathOperator.Add) as CalculatorInput.Editing
        assertEquals(30, atCap.tokens.size)
        return atCap
    }

    @Test
    fun `operator is accepted at 29 tokens and reaches the cap`() {
        val atCap = reachCap()
        assertEquals(add, atCap.tokens.last())
    }

    @Test
    fun `digit is ignored once an operator reaches the cap`() {
        val atCap = reachCap()
        assertEquals(atCap, atCap.appendDigit('1'))
    }

    @Test
    fun `operator replaces the last operator at the cap without changing the count`() {
        val result = reachCap().appendOperator(MathOperator.Subtract) as CalculatorInput.Editing
        assertEquals(30, result.tokens.size)
        assertEquals(sub, result.tokens.last())
    }

    @Test
    fun `operator is ignored on a hand-built 30-token state ending in a number`() {
        // The keypad cannot produce this state; the guard is defensive.
        val atCap = CalculatorInput.Editing(alternating(29) + NumberToken("1"))
        assertEquals(30, atCap.tokens.size)
        assertEquals(atCap, atCap.appendOperator(MathOperator.Add))
    }

    @Test
    fun `new number is ignored at 30 tokens`() {
        val atCap = CalculatorInput.Editing(alternating(30))
        assertEquals(atCap, atCap.appendDigit('5'))
        assertEquals(atCap, atCap.appendDecimal())
    }

    @Test
    fun `negate that would add a token is ignored at 30 tokens`() {
        val atCap = CalculatorInput.Editing(alternating(30))
        assertEquals(atCap, atCap.negate())
    }

    // The "current number at 30 tokens" tests use hand-built states:
    // the keypad cannot reach 30 tokens ending in a Number.

    @Test
    fun `digit on current number still works at 30 tokens`() {
        val tokens = alternating(29) + NumberToken("1")
        val result = CalculatorInput.Editing(tokens).appendDigit('2')
        assertEquals(CalculatorInput.Editing(tokens.dropLast(1) + NumberToken("12")), result)
    }

    @Test
    fun `decimal on current number still works at 30 tokens`() {
        val tokens = alternating(29) + NumberToken("1")
        val result = CalculatorInput.Editing(tokens).appendDecimal() as CalculatorInput.Editing
        assertEquals(30, result.tokens.size)
        assertEquals(NumberToken("1."), result.tokens.last())
    }

    @Test
    fun `delete still works at 30 tokens`() {
        val atCap = CalculatorInput.Editing(alternating(30))
        assertEquals(CalculatorInput.Editing(alternating(29)), atCap.delete())
    }

    @Test
    fun `replacing operator still works at 30 tokens`() {
        val atCap = CalculatorInput.Editing(alternating(30))
        val expected = CalculatorInput.Editing(alternating(29) + sub)
        assertEquals(expected, atCap.appendOperator(MathOperator.Subtract))
    }

    @Test
    fun `negate toggles current number at 30 tokens`() {
        val tokens = alternating(29) + NumberToken("1")
        val result = CalculatorInput.Editing(tokens).negate()
        assertEquals(CalculatorInput.Editing(tokens.dropLast(1) + NumberToken("-1")), result)
    }

    // endregion

    // region Evaluated transitions

    @Test
    fun `evaluated then digit starts fresh number`() =
        assertEquals(editing(NumberToken("7")), evaluated("2").appendDigit('7'))

    @Test
    fun `evaluated then decimal starts 0 point`() =
        assertEquals(editing(NumberToken("0.")), evaluated("2").appendDecimal())

    @Test
    fun `evaluated then operator continues from result`() =
        assertEquals(editing(NumberToken("2"), add), evaluated("2").appendOperator(MathOperator.Add))

    @Test
    fun `evaluated then operator continues from negative result`() =
        assertEquals(editing(NumberToken("-2"), add), evaluated("-2").appendOperator(MathOperator.Add))

    @Test
    fun `evaluated then evaluate is a no-op`() =
        assertEquals(evaluated("2"), evaluated("2").evaluate())

    @Test
    fun `evaluated then clear resets`() =
        assertEquals(empty(), evaluated("2").clear())

    // endregion

    // region Failed transitions

    @Test
    fun `failed then digit starts fresh number`() =
        assertEquals(editing(NumberToken("7")), failed().appendDigit('7'))

    @Test
    fun `failed then decimal starts 0 point`() =
        assertEquals(editing(NumberToken("0.")), failed().appendDecimal())

    @Test
    fun `failed then operator is ignored`() {
        val input = failed()
        assertEquals(input, input.appendOperator(MathOperator.Add))
    }

    @Test
    fun `failed then negate is ignored`() {
        val input = failed()
        assertEquals(input, input.negate())
    }

    @Test
    fun `failed then evaluate is ignored`() {
        val input = failed()
        assertEquals(input, input.evaluate())
    }

    @Test
    fun `failed then clear resets`() =
        assertEquals(empty(), failed().clear())

    // endregion

    @Test
    fun `clear resets an editing expression`() =
        assertEquals(empty(), empty().type("12").appendOperator(MathOperator.Add).type("3").clear())

    // region Carried-forward result over the digit cap

    private fun oneThird(): CalculatorInput =
        empty().type("1").appendOperator(MathOperator.Divide).type("3").evaluate()

    @Test
    fun `one divided by three carries forward a result longer than the digit cap`() {
        val result = (oneThird() as CalculatorInput.Evaluated).result
        assertEquals("0.333333333333333", result)
        assertEquals(CalculatorLimits.MAX_DIGITS + 1, result.count { it in '0'..'9' })
    }

    @Test
    fun `digit after operator and delete on an over-cap carried result is ignored`() {
        val input = oneThird().appendOperator(MathOperator.Add).delete().appendDigit('5')
        assertEquals(editing(NumberToken("0.333333333333333")), input)
    }

    @Test
    fun `expression using an over-cap carried result evaluates`() {
        val input = oneThird().appendOperator(MathOperator.Add).type("1").evaluate()
        assertEquals("1.33333333333333", (input as CalculatorInput.Evaluated).result)
    }

    // endregion
}
