package com.example.calcajani.ui.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeypadMetricsTest {

    private val minKey = 126
    private val gap = 32
    private val rows = 5
    private val columns = 4

    // Width at which the column width is exactly [columnWidth].
    private fun widthFor(columnWidth: Int) = columnWidth * columns + gap * (columns - 1)

    // Height at which the fitted row height is exactly [row].
    private fun heightFor(row: Int) = row * rows + gap * (rows - 1)

    private fun metrics(
        width: Int = widthFor(225),
        height: Int = 5000,
        boundedWidth: Boolean = true,
        boundedHeight: Boolean = true,
    ) = keypadMetrics(
        maxWidthPx = width,
        maxHeightPx = height,
        hasBoundedWidth = boundedWidth,
        hasBoundedHeight = boundedHeight,
        minKeyPx = minKey,
        gapPx = gap,
        rowCount = rows,
        columns = columns,
    )

    @Test
    fun `plenty of height gives square rows and no scroll`() {
        val m = metrics()
        assertEquals(225, m.columnWidthPx)
        assertEquals(m.columnWidthPx, m.rowHeightPx)
        assertEquals(heightFor(225), m.keypadHeightPx)
        assertFalse(m.scrollsVertically)
        assertFalse(m.scrollsHorizontally)
    }

    @Test
    fun `short height shrinks rows to fit without scrolling`() {
        val m = metrics(height = heightFor(150))
        assertEquals(150, m.rowHeightPx)
        assertTrue(m.rowHeightPx in minKey until m.columnWidthPx)
        assertFalse(m.scrollsVertically)
        assertTrue(m.keypadHeightPx <= heightFor(150))
    }

    @Test
    fun `fit row equal to the minimum does not scroll`() {
        val m = metrics(height = heightFor(minKey))
        assertEquals(minKey, m.rowHeightPx)
        assertFalse(m.scrollsVertically)
        assertEquals(heightFor(minKey), m.keypadHeightPx)
    }

    @Test
    fun `fit row one below the minimum scrolls at the minimum row height`() {
        val height = heightFor(minKey - 1)
        val m = metrics(height = height)
        assertEquals(minKey - 1, (height - gap * (rows - 1)) / rows)
        assertTrue(m.scrollsVertically)
        assertEquals(minKey, m.rowHeightPx)
        assertEquals(height, m.keypadHeightPx)
    }

    @Test
    fun `height smaller than the gaps scrolls without negative sizes`() {
        val m = metrics(height = gap * (rows - 1) - 1)
        assertTrue(m.scrollsVertically)
        assertEquals(minKey, m.rowHeightPx)
        assertTrue(m.keypadHeightPx >= 0)
        assertTrue(m.columnWidthPx >= 0)
    }

    @Test
    fun `unbounded height uses the content height without scrolling`() {
        val m = metrics(height = Int.MAX_VALUE, boundedHeight = false)
        assertEquals(maxOf(minKey, m.columnWidthPx), m.rowHeightPx)
        assertFalse(m.scrollsVertically)
        assertEquals(m.rowHeightPx * rows + gap * (rows - 1), m.keypadHeightPx)
    }

    @Test
    fun `column width equal to the minimum does not scroll horizontally`() {
        val m = metrics(width = widthFor(minKey))
        assertFalse(m.scrollsHorizontally)
        assertEquals(minKey, m.columnWidthPx)
        assertEquals(widthFor(minKey), m.keypadWidthPx)
    }

    @Test
    fun `one pixel narrower scrolls horizontally at the minimum width`() {
        val m = metrics(width = widthFor(minKey) - 1)
        assertTrue(m.scrollsHorizontally)
        assertEquals(widthFor(minKey), m.keypadWidthPx)
        assertEquals(minKey, m.columnWidthPx)
    }

    @Test
    fun `unbounded width scrolls at the minimum width`() {
        val m = metrics(width = Int.MAX_VALUE, boundedWidth = false)
        assertTrue(m.scrollsHorizontally)
        assertEquals(widthFor(minKey), m.keypadWidthPx)
        assertEquals(minKey, m.columnWidthPx)
    }

    @Test
    fun `a two column key is two columns plus one gap and columns fit the width`() {
        val m = metrics(width = 1000)
        assertEquals(m.columnWidthPx, keySpanWidthPx(m.columnWidthPx, 1, gap))
        assertEquals(2 * m.columnWidthPx + gap, keySpanWidthPx(m.columnWidthPx, 2, gap))
        assertTrue(m.columnWidthPx * columns + gap * (columns - 1) <= m.keypadWidthPx)
    }

    @Test
    fun `zero width and height scroll without negative sizes`() {
        val m = metrics(width = 0, height = 0)
        assertTrue(m.scrollsHorizontally)
        assertTrue(m.scrollsVertically)
        assertTrue(m.columnWidthPx >= 0)
        assertTrue(m.rowHeightPx >= 0)
        assertTrue(m.keypadWidthPx >= 0)
        assertTrue(m.keypadHeightPx >= 0)
    }
}
