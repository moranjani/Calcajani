package com.example.calcajani.domain

import java.math.BigDecimal
import java.math.MathContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DisplayFormatterTest {

    private fun fmt(text: String) = DisplayFormatter.format(BigDecimal(text))

    @Test
    fun `trailing zeros are stripped from 4_00`() = assertEquals("4", fmt("4.00"))

    @Test
    fun `1000 is not converted to scientific notation`() = assertEquals("1000", fmt("1000"))

    @Test
    fun `stripped 1E3 style value renders as plain 1000`() =
        assertEquals("1000", DisplayFormatter.format(BigDecimal("1000").stripTrailingZeros()))

    @Test
    fun `zero with scale renders as 0`() = assertEquals("0", fmt("0.00"))

    @Test
    fun `one third is limited to 15 digits`() {
        val value = BigDecimal.ONE.divide(BigDecimal("3"), MathContext.DECIMAL128)
        assertEquals("0.333333333333333", DisplayFormatter.format(value))
    }

    @Test
    fun `tiny value 1E-18 renders as 0`() = assertEquals("0", fmt("1E-18"))

    @Test
    fun `negative with trailing zero is stripped`() = assertEquals("-2.5", fmt("-2.50"))

    @Test
    fun `negative tiny value renders as 0 not negative zero`() = assertEquals("0", fmt("-1E-18"))

    @Test
    fun `15 digit integer is unchanged`() =
        assertEquals("999999999999999", fmt("999999999999999"))

    // Input is outside the engine's range (engine returns Overflow first); 21-char output is intentional.
    @Test
    fun `large value renders as plain digits without E`() =
        assertEquals("100000000000000000000", fmt("1E+20"))

    @Test
    fun `small representable value never contains E`() {
        val out = DisplayFormatter.format(BigDecimal("0.000001"))
        assertEquals("0.000001", out)
        assertFalse(out.contains('E'))
    }

    @Test
    fun `value is rounded half up at 15 significant digits`() =
        assertEquals("0.123456789012346", fmt("0.1234567890123456"))

    @Test
    fun `negative one third is rounded to 15 digits`() {
        val value = BigDecimal.ONE.negate().divide(BigDecimal("3"), MathContext.DECIMAL128)
        assertEquals("-0.333333333333333", DisplayFormatter.format(value))
    }

    @Test
    fun `small value has decimal places capped at 15`() =
        assertEquals("0.000123456789012", fmt("0.000123456789012345"))
}
