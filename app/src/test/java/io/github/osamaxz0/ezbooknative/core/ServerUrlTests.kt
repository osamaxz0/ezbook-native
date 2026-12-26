package io.github.osamaxz0.ezbooknative.core

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 0.92.36 bughunt #21: the normalizer used to accept mangled hosts
 * verbatim, so garbage input surfaced later as a DNS failure against a
 * nonsense name. Structurally invalid input now normalizes to blank
 * (callers already report blank as "enter a usable address"); valid
 * forms — bare host, scheme, port, subpath, pasted authorize endpoint —
 * are unchanged.
 */
class ServerUrlTests {

    @Test
    fun bareHostGetsHttps() {
        assertEquals("https://finance.example.com", ServerUrl.normalize("finance.example.com"))
    }

    @Test
    fun schemeAndPortKept() {
        assertEquals("http://192.168.1.20:8895", ServerUrl.normalize("http://192.168.1.20:8895"))
    }

    @Test
    fun pastedAuthorizeEndpointStripped() {
        assertEquals(
            "https://finance.example.com",
            ServerUrl.normalize("https://finance.example.com/api/authorize.json"),
        )
    }

    @Test
    fun subpathKept() {
        assertEquals("https://example.com/ezb", ServerUrl.normalize("https://example.com/ezb/"))
    }

    @Test
    fun blankStaysBlank() {
        assertEquals("", ServerUrl.normalize("  "))
    }

    @Test
    fun garbageHostsRejected() {
        assertEquals("", ServerUrl.normalize("https://not a host!!"))
        assertEquals("", ServerUrl.normalize("not a valid host"))
        assertEquals("", ServerUrl.normalize("https://["))
        assertEquals("", ServerUrl.normalize("https://"))
        assertEquals("", ServerUrl.normalize("https://256.256.256.256"))
    }

    @Test
    fun badPortRejected() {
        assertEquals("", ServerUrl.normalize("https://finance.example.com:99999"))
        assertEquals("https://finance.example.com:8895", ServerUrl.normalize("finance.example.com:8895"))
    }
}
