package com.example.calcajani.domain

import com.example.calcajani.domain.CalculationResult.Failure
import com.example.calcajani.domain.CalculationResult.Success
import com.example.calcajani.domain.ExpressionToken.Operand
import com.example.calcajani.domain.ExpressionToken.Operator
import java.math.BigDecimal
import java.math.MathContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CalculatorEngineTest {

    private val engine = CalculatorEngine()

    private fun n(text: String) = Operand(text)
    private fun op(o: MathOperator) = Operator(o)

    private fun binary(a: String, o: MathOperator, b: String) =
        engine.evaluate(listOf(n(a), op(o), n(b)))

    private fun assertSuccess(expected: String, result: CalculationResult) {
        if (result !is Success) fail("Expected Success but was $result")
        val actual = (result as Success).value
        assertTrue("Expected $expected but was $actual", BigDecimal(expected).compareTo(actual) == 0)
    }

    private fun assertFailure(error: CalculatorError, result: CalculationResult) {
        assertEquals(Failure(error), result)
    }

    @Test
    fun `adding two integers returns sum`() =
        assertSuccess("5", binary("2", MathOperator.Add, "3"))

    @Test
    fun `subtracting two integers returns difference`() =
        assertSuccess("4", binary("9", MathOperator.Subtract, "5"))

    @Test
    fun `multiplying two integers returns product`() =
        assertSuccess("42", binary("6", MathOperator.Multiply, "7"))

    @Test
    fun `dividing two integers returns quotient`() =
        assertSuccess("4", binary("20", MathOperator.Divide, "5"))

    @Test
    fun `adding 0_1 and 0_2 returns exact 0_3 without floating point error`() =
        assertSuccess("0.3", binary("0.1", MathOperator.Add, "0.2"))

    @Test
    fun `multiplying 1_005 by 2 returns exact 2_01`() =
        assertSuccess("2.01", binary("1.005", MathOperator.Multiply, "2"))

    @Test
    fun `subtracting larger from smaller returns negative result`() =
        assertSuccess("-5", binary("3", MathOperator.Subtract, "8"))

    @Test
    fun `multiplying two negatives returns positive`() =
        assertSuccess("12", binary("-3", MathOperator.Multiply, "-4"))

    @Test
    fun `zero plus five returns five`() =
        assertSuccess("5", binary("0", MathOperator.Add, "5"))

    @Test
    fun `zero times 99 returns zero`() =
        assertSuccess("0", binary("0", MathOperator.Multiply, "99"))

    @Test
    fun `zero divided by five returns zero`() =
        assertSuccess("0", binary("0", MathOperator.Divide, "5"))

    @Test
    fun `dividing five by zero returns DivisionByZero without throwing`() =
        assertFailure(CalculatorError.DivisionByZero, binary("5", MathOperator.Divide, "0"))

    @Test
    fun `dividing zero by zero returns DivisionByZero without throwing`() =
        assertFailure(CalculatorError.DivisionByZero, binary("0", MathOperator.Divide, "0"))

    @Test
    fun `dividing by decimal zero returns DivisionByZero`() =
        assertFailure(CalculatorError.DivisionByZero, binary("5", MathOperator.Divide, "0.00"))

    @Test
    fun `multiplying two 15 digit numbers returns Overflow`() =
        assertFailure(
            CalculatorError.Overflow,
            binary("999999999999999", MathOperator.Multiply, "999999999999999"),
        )

    @Test
    fun `multiplication has precedence over addition`() {
        val tokens = listOf(
            n("2"), op(MathOperator.Add), n("3"), op(MathOperator.Multiply), n("4"),
        )
        assertSuccess("14", engine.evaluate(tokens))
    }

    @Test
    fun `division and subtraction respect precedence`() {
        val tokens = listOf(
            n("10"), op(MathOperator.Subtract), n("6"), op(MathOperator.Divide), n("3"),
        )
        assertSuccess("8", engine.evaluate(tokens))
    }

    @Test
    fun `single number evaluates to itself`() =
        assertSuccess("7", engine.evaluate(listOf(n("7"))))

    @Test
    fun `one divided by three returns 15 significant digits`() =
        assertSuccess("0.333333333333333", binary("1", MathOperator.Divide, "3"))

    @Test
    fun `999999999999999 plus one returns Overflow`() =
        assertFailure(CalculatorError.Overflow, binary("999999999999999", MathOperator.Add, "1"))

    @Test
    fun `negative 999999999999999 minus one returns Overflow`() =
        assertFailure(CalculatorError.Overflow, binary("-999999999999999", MathOperator.Subtract, "1"))

    @Test
    fun `999999999999999 plus zero stays within limit`() =
        assertSuccess("999999999999999", binary("999999999999999", MathOperator.Add, "0"))

    @Test
    fun `rounding up to 10 to the 15 returns Overflow`() =
        assertFailure(CalculatorError.Overflow, binary("999999999999999.5", MathOperator.Add, "0"))

    @Test
    fun `subtraction is left associative`() {
        val tokens = listOf(n("10"), op(MathOperator.Subtract), n("3"), op(MathOperator.Subtract), n("2"))
        assertSuccess("5", engine.evaluate(tokens))
    }

    @Test
    fun `division and multiplication are left associative`() {
        val tokens = listOf(n("8"), op(MathOperator.Divide), n("2"), op(MathOperator.Multiply), n("4"))
        assertSuccess("16", engine.evaluate(tokens))
    }

    @Test
    fun `division by zero inside a longer expression returns DivisionByZero`() {
        val tokens = listOf(n("2"), op(MathOperator.Add), n("5"), op(MathOperator.Divide), n("0"))
        assertFailure(CalculatorError.DivisionByZero, engine.evaluate(tokens))
    }

    @Test
    fun `zero divided by decimal zero returns DivisionByZero`() =
        assertFailure(CalculatorError.DivisionByZero, binary("0", MathOperator.Divide, "0.00"))

    @Test
    fun `empty token list returns InvalidExpression`() =
        assertFailure(CalculatorError.InvalidExpression, engine.evaluate(emptyList()))

    @Test
    fun `list starting with operator returns InvalidExpression`() =
        assertFailure(
            CalculatorError.InvalidExpression,
            engine.evaluate(listOf(op(MathOperator.Add), n("1"))),
        )

    @Test
    fun `two operators in a row returns InvalidExpression`() =
        assertFailure(
            CalculatorError.InvalidExpression,
            engine.evaluate(
                listOf(n("1"), op(MathOperator.Add), op(MathOperator.Multiply), op(MathOperator.Add), n("2")),
            ),
        )

    @Test
    fun `list ending with operator returns InvalidExpression`() =
        assertFailure(
            CalculatorError.InvalidExpression,
            engine.evaluate(listOf(n("1"), op(MathOperator.Add))),
        )

    @Test
    fun `two numbers in a row returns InvalidExpression`() =
        assertFailure(
            CalculatorError.InvalidExpression,
            engine.evaluate(listOf(n("1"), n("2"), n("3"))),
        )

    @Test
    fun `unparseable number text returns InvalidExpression without throwing`() =
        assertFailure(CalculatorError.InvalidExpression, binary("abc", MathOperator.Add, "1"))

    @Test
    fun `number text with multiple decimals returns InvalidExpression without throwing`() =
        assertFailure(CalculatorError.InvalidExpression, binary("1..2", MathOperator.Add, "1"))

    @Test
    fun `trailing decimal point number text is accepted`() =
        assertSuccess("3", binary("1.", MathOperator.Add, "2"))

    @Test
    fun `result is rounded half up to 15 significant digits`() =
        assertSuccess("0.123456789012346", binary("0.1234567890123456", MathOperator.Add, "0"))

    @Test
    fun `negative result is rounded half up to 15 significant digits`() =
        assertSuccess("-0.123456789012346", binary("-0.1234567890123456", MathOperator.Add, "0"))

    @Test
    fun `supplementary plane digits return InvalidExpression without throwing`() {
        // Mathematical digits (here U+1D7D9, double-struck digit one, instead of ASCII 1) must be rejected as
        // InvalidExpression instead of crashing the app with an unhandled NumberFormatException.
        assertFailure(CalculatorError.InvalidExpression, engine.evaluate(listOf(n("\uD835\uDFD9"))))
        assertFailure(CalculatorError.InvalidExpression, engine.evaluate(listOf(n("1\uD835\uDFD9"))))
    }

    @Test
    fun `non-ASCII BMP digits return InvalidExpression`() {
        // U+0663 ARABIC-INDIC DIGIT THREE: BigDecimal would parse it as 3, so only the regex blocks it.
        assertFailure(CalculatorError.InvalidExpression, engine.evaluate(listOf(n("\u0663"))))
        assertFailure(CalculatorError.InvalidExpression, engine.evaluate(listOf(n("1\u0663"))))
    }

    @Test
    fun `exponent notation returns InvalidExpression`() =
        assertFailure(CalculatorError.InvalidExpression, binary("1E5", MathOperator.Add, "1"))

    @Test
    fun `plain decimal number texts are accepted`() {
        assertSuccess("1.5", engine.evaluate(listOf(n("1.5"))))
        assertSuccess("0", engine.evaluate(listOf(n("-0"))))
        assertSuccess("0", engine.evaluate(listOf(n("0."))))
        assertSuccess("-5", engine.evaluate(listOf(n("-5"))))
        assertSuccess("0.5", engine.evaluate(listOf(n(".5"))))
        assertSuccess("-0.5", engine.evaluate(listOf(n("-.5"))))
    }

    @Test
    fun `non-terminating division with unlimited precision returns InvalidExpression instead of throwing`() {
        val unlimited = CalculatorEngine(MathContext.UNLIMITED)
        val result = unlimited.evaluate(listOf(n("1"), op(MathOperator.Divide), n("3")))
        assertFailure(CalculatorError.InvalidExpression, result)
    }

    @Test
    fun `sign or dot only number text returns InvalidExpression`() {
        assertFailure(CalculatorError.InvalidExpression, engine.evaluate(listOf(n("-"))))
        assertFailure(CalculatorError.InvalidExpression, engine.evaluate(listOf(n("."))))
        assertFailure(CalculatorError.InvalidExpression, engine.evaluate(listOf(n(""))))
    }

    @Test
    fun `partial sums are exact so large terms cancel without losing the small one`() {
        val big = "999999999999999"
        val m = MathOperator.Multiply
        val product = listOf(n(big), op(m), n(big), op(m), n(big))
        val expression = product + op(MathOperator.Add) + n("1") + op(MathOperator.Subtract) + product

        assertSuccess("1", engine.evaluate(expression))
    }

    @Test
    fun `products are exact so literal cubes cancel to zero`() {
        val m = MathOperator.Multiply
        val nMinusOne = "99999999999999"
        val big = "100000000000000"
        val coefficient = "300000000000000"
        val expression = listOf(
            n(nMinusOne), op(m), n(nMinusOne), op(m), n(nMinusOne),
            op(MathOperator.Add), n("1"),
            op(MathOperator.Subtract), n(big), op(m), n(big), op(m), n(big),
            op(MathOperator.Add), n(coefficient), op(m), n(big),
            op(MathOperator.Subtract), n(coefficient),
        )

        assertSuccess("0", engine.evaluate(expression))
    }
}
