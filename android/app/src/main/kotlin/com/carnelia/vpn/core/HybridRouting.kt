package com.carnelia.vpn.core

/**
 * Hybrid mode: sites on the user's list are reached directly with TLS desync while everything else
 * goes through the VPN server. This object only turns the user's text into Xray domain rules.
 */
object HybridRouting {

    /** Domains TikTok uses; adding the service by name saves hunting for its CDN hosts. */
    val TIKTOK_PRESET = listOf(
        "tiktok.com", "tiktokv.com", "tiktokcdn.com", "byteoversea.com", "ibytedtos.com", "ibyteimg.com", "muscdn.com"
    )

    /** Valid, de-duplicated hostnames from free-form text; a leading "www." is dropped so subdomains match. */
    fun parseDomains(text: String): List<String> =
        BypassProbe.parseHosts(text).map { it.removePrefix("www.") }.distinct()

    /** Xray `domain:` rules (the domain and all its subdomains). */
    fun toXrayRules(domains: List<String>): List<String> = domains.map { "domain:$it" }

    /** Adds [extra] domains to the user's text, keeping what is already listed. */
    fun merge(text: String, extra: Collection<String>): String =
        (parseDomains(text) + extra.flatMap { parseDomains(it) }).distinct().joinToString("\n")
}
