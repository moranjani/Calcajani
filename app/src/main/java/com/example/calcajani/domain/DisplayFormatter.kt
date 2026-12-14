package com.example.calcajani.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

object DisplayFormatter {

    private val digitsContext = MathContext(CalculatorLimits.MAX_DIGITS, RoundingMode.HALF_UP)

    /** Plain-string rendering, never in `E` notation. */
    fun format(value: BigDecimal): String {
        if (value.signum() == 0) return "0"
        var result = value.round(digitsContext)
        if (result.scale() > CalculatorLimits.MAX_DIGITS) {
            result = result.setScale(CalculatorLimits.MAX_DIGITS, RoundingMode.HALF_UP)
        }
        result = result.stripTrailingZeros()
        return if (result.signum() == 0) "0" else result.toPlainString()
    }
}
