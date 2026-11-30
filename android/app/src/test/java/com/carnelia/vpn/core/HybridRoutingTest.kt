package com.carnelia.vpn.core

import org.junit.Assert.assertEquals
import org.junit.Test

class HybridRoutingTest {

    @Test
    fun parsesUrlsAndDropsWww() {
        assertEquals(
            listOf("tiktok.com", "x.com"),
            HybridRouting.parseDomains("https://www.TikTok.com/foo, x.com;x.com")
        )
    }

    @Test
    fun buildsDomainRules() {
        assertEquals(listOf("domain:a.org", "domain:b.io"), HybridRouting.toXrayRules(listOf("a.org", "b.io")))
    }

    @Test
    fun mergeKeepsExistingAndAddsNew() {
        assertEquals("a.org\nb.io\nc.net", HybridRouting.merge("a.org\nb.io", listOf("b.io", "www.c.net")))
    }
}
