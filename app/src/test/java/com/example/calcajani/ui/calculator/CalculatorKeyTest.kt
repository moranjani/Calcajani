package com.example.calcajani.ui.calculator

import com.example.calcajani.R
import com.example.calcajani.domain.MathOperator
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculatorKeyTest {

    private val keys = CalculatorKeyRows.flatten()
    private val byTag = keys.associateBy { it.testTag }

    private fun key(tag: String): CalculatorKey = checkNotNull(byTag[tag]) { "missing key $tag" }

    private fun assertKey(
        tag: String,
        label: String,
        action: CalculatorAction,
        role: KeyRole,
        span: Int = 1,
    ) {
        val key = key(tag)
        assertEquals("label of $tag", label, key.label)
        assertEquals("action of $tag", action, key.action)
        assertEquals("role of $tag", role, key.role)
        assertEquals("span of $tag", span, key.span)
    }

    @Test
    fun `keypad has 19 keys with unique test tags`() {
        assertEquals(19, keys.size)
        assertEquals(19, keys.map { it.testTag }.toSet().size)
    }

    @Test
    fun `each digit key maps to its exact digit action`() {
        for (c in '0'..'9') {
            assertKey(
                "btn_$c", c.toString(), CalculatorAction.Digit(c), KeyRole.Digit,
                span = if (c == '0') 2 else 1,
            )
        }
    }

    @Test
    fun `operator keys map to their math operators`() {
        assertKey("btn_add", "+", CalculatorAction.Operator(MathOperator.Add), KeyRole.Operator)
        assertKey(
            "btn_subtract", "−",
            CalculatorAction.Operator(MathOperator.Subtract), KeyRole.Operator,
        )
        assertKey(
            "btn_multiply", "×",
            CalculatorAction.Operator(MathOperator.Multiply), KeyRole.Operator,
        )
        assertKey(
            "btn_divide", "÷", CalculatorAction.Operator(MathOperator.Divide), KeyRole.Operator,
        )
    }

    @Test
    fun `utility equals and decimal keys map to their actions`() {
        assertKey("btn_negate", "±", CalculatorAction.Negate, KeyRole.Utility)
        assertKey("btn_clear", "C", CalculatorAction.Clear, KeyRole.Utility)
        assertKey("btn_delete", "⌫", CalculatorAction.Delete, KeyRole.Utility)
        assertKey("btn_equals", "=", CalculatorAction.Equals, KeyRole.Equals)
        assertKey("btn_decimal", ".", CalculatorAction.Decimal, KeyRole.Digit)
    }

    @Test
    fun `content descriptions are the matching string resources`() {
        val expected = mapOf(
            "btn_0" to R.string.key_0, "btn_1" to R.string.key_1, "btn_2" to R.string.key_2,
            "btn_3" to R.string.key_3, "btn_4" to R.string.key_4, "btn_5" to R.string.key_5,
            "btn_6" to R.string.key_6, "btn_7" to R.string.key_7, "btn_8" to R.string.key_8,
            "btn_9" to R.string.key_9, "btn_decimal" to R.string.key_decimal,
            "btn_add" to R.string.key_add, "btn_subtract" to R.string.key_subtract,
            "btn_multiply" to R.string.key_multiply, "btn_divide" to R.string.key_divide,
            "btn_equals" to R.string.key_equals, "btn_clear" to R.string.key_clear,
            "btn_delete" to R.string.key_delete, "btn_negate" to R.string.key_negate,
        )

        assertEquals(expected.keys, byTag.keys)
        expected.forEach { (tag, res) ->
            assertEquals("description of $tag", res, key(tag).contentDescriptionRes)
        }
        assertEquals(19, expected.values.toSet().size)
    }

    @Test
    fun `grid is four columns and every row spans exactly four`() {
        assertEquals(4, KEYPAD_COLUMNS)
        assertEquals(5, CalculatorKeyRows.size)
        CalculatorKeyRows.forEachIndexed { index, row ->
            assertEquals("row $index span", KEYPAD_COLUMNS, row.sumOf { it.span })
        }
        assertEquals(listOf("btn_0"), keys.filter { it.span != 1 }.map { it.testTag })
    }

    @Test
    fun `rows follow the planned layout`() {
        val labels = CalculatorKeyRows.map { row -> row.map { it.label } }

        assertEquals(
            listOf(
                listOf("C", "±", "⌫", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "="),
            ),
            labels,
        )
        assertEquals(listOf(2, 1, 1), CalculatorKeyRows.last().map { it.span })
    }
}
