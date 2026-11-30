package com.carnelia.vpn.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StrategyShareTest {

    @Test
    fun roundTrip() {
        val s = StrategyShare.Strategy("10-30", "10-20", doh = true)
        assertEquals(s, StrategyShare.parse(StrategyShare.toLink(s)))
    }

    @Test
    fun acceptsSingleValuesAndWhitespace() {
        val parsed = StrategyShare.parse("  chimerawire://strategy?v=1&len=5&int=0&doh=0\n")
        assertEquals(StrategyShare.Strategy("5", "0", false), parsed)
    }

    @Test
    fun rejectsExtraFieldsAndOtherSchemes() {
        assertNull(StrategyShare.parse("chimerawire://strategy?v=1&len=5&int=1&doh=0&server=1.2.3.4"))
        assertNull(StrategyShare.parse("vless://abc@host:443"))
        assertNull(StrategyShare.parse("https://example.org/?len=5"))
    }

    @Test
    fun rejectsOutOfRangeAndReversedNumbers() {
        assertNull(StrategyShare.parse("chimerawire://strategy?v=1&len=0&int=1&doh=0"))
        assertNull(StrategyShare.parse("chimerawire://strategy?v=1&len=9999&int=1&doh=0"))
        assertNull(StrategyShare.parse("chimerawire://strategy?v=1&len=30-10&int=1&doh=0"))
        assertNull(StrategyShare.parse("chimerawire://strategy?v=1&len=10&int=900&doh=0"))
    }
}
