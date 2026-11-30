package com.carnelia.vpn.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProblemReportTest {

    @Test
    fun masksUuidIpKeysAndUrls() {
        val raw = "uuid dfbff7f9-18f7-4462-94f0-f769c092fbfd server 95.85.230.247 " +
            "pbk=JJ0siF6k3xssmPu_xtYt40nSnAQxFHP4WiDfrmTQjlI sub https://example.org/sub/abc?token=1 " +
            "vless://dfbff7f9@host.example.com:443?x=1 mail me@site.io"
        val out = ProblemReport.mask(raw)
        assertFalse(out.contains("dfbff7f9"))
        assertFalse(out.contains("95.85.230.247"))
        assertFalse(out.contains("JJ0siF6k"))
        assertFalse(out.contains("example.org"))
        assertFalse(out.contains("host.example.com"))
        assertFalse(out.contains("me@site.io"))
        assertTrue(out.contains("vless://<masked>"))
    }

    @Test
    fun keepsPrivateAddressesAndCodeNames() {
        val raw = "tun 10.111.222.1 lan 192.168.1.5 loop 127.0.0.1 com.carnelia.vpn libxray_core.so v1.2.3"
        assertEquals(raw, ProblemReport.mask(raw))
    }

    @Test
    fun masksBareDomainAndSecretPairs() {
        val out = ProblemReport.mask("resolve www.tiktok.com password=hunter2 sid: abc123")
        assertFalse(out.contains("tiktok"))
        assertFalse(out.contains("hunter2"))
        assertFalse(out.contains("abc123"))
    }
}
