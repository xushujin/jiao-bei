package com.jiaobei.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ButtonTextFitTest {

    @Test
    fun `shrinks by half a sp per pass until the button label fits`() {
        assertEquals(15.5f, shrunkButtonFontSize(16f, 10f), 0.0001f)
        assertEquals(10.5f, shrunkButtonFontSize(11f, 10f), 0.0001f)
    }

    @Test
    fun `never shrinks below the readable minimum`() {
        assertEquals(10f, shrunkButtonFontSize(10f, 10f), 0.0001f)
        assertEquals(9f, shrunkButtonFontSize(9.4f, 9f), 0.0001f)
        assertEquals(12f, shrunkButtonFontSize(14f, 12f, stepSp = 5f), 0.0001f)
    }
}