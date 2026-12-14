package com.example.calcajani.ui.calculator

import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayTextSizeTest {

    @Test
    fun `zero characters uses the largest size`() {
        assertEquals(60.sp, displayTextSizeFor(0))
    }

    @Test
    fun `one character uses the largest size`() {
        assertEquals(60.sp, displayTextSizeFor(1))
    }

    @Test
    fun `nine characters is the upper boundary of the largest size`() {
        assertEquals(60.sp, displayTextSizeFor(9))
    }

    @Test
    fun `ten characters is the lower boundary of the medium size`() {
        assertEquals(44.sp, displayTextSizeFor(10))
    }

    @Test
    fun `thirteen characters is the upper boundary of the medium size`() {
        assertEquals(44.sp, displayTextSizeFor(13))
    }

    @Test
    fun `fourteen characters is the lower boundary of the smallest size`() {
        assertEquals(32.sp, displayTextSizeFor(14))
    }

    @Test
    fun `eighteen characters uses the smallest size`() {
        assertEquals(32.sp, displayTextSizeFor(18))
    }

    @Test
    fun `very long text keeps the smallest size`() {
        assertEquals(32.sp, displayTextSizeFor(100))
    }
}
