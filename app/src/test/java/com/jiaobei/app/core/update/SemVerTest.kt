package com.jiaobei.app.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SemVerTest {

    @Test
    fun `parses tags with or without leading v`() {
        assertEquals(SemVer(1, 2, 0), SemVer.parse("v1.2.0"))
        assertEquals(SemVer(1, 2, 0), SemVer.parse("1.2.0"))
        assertEquals(SemVer(0, 0, 1), SemVer.parse("V0.0.1"))
        assertEquals(SemVer(10, 20, 30), SemVer.parse("  v10.20.30  "))
    }

    @Test
    fun `rejects non semantic versions`() {
        val invalid = listOf("", "v1.2", "1.2.3.4", "v1.2.3-beta", "v01.2.3", "release-1", "v-1.0.0", "v1.2.x", "v99999999999.0.0")
        for (value in invalid) {
            assertNull("expected null for '$value'", SemVer.parse(value))
        }
    }

    @Test
    fun `compares numeric components not strings`() {
        assertTrue(SemVer.parse("v1.10.0")!! > SemVer.parse("v1.9.9")!!)
        assertTrue(SemVer.parse("v2.0.0")!! > SemVer.parse("v1.99.99")!!)
        assertTrue(SemVer.parse("v1.2.4")!! > SemVer.parse("v1.2.3")!!)
        assertEquals(0, SemVer.parse("v1.2.3")!!.compareTo(SemVer.parse("1.2.3")!!))
        assertEquals("1.2.3", SemVer(1, 2, 3).toString())
    }
}