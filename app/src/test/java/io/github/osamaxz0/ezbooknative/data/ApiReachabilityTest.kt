package io.github.osamaxz0.ezbooknative.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiReachabilityTest {
    @Test
    fun `real ezBookkeeping version response counts as reachable`() {
        assertTrue(isEzBookkeepingAlive(400, """{"success":false,"errorCode":202012,"errorMessage":"token is empty"}"""))
        assertTrue(isEzBookkeepingAlive(200, """{"success":true,"result":{"version":"2.2.0"}}"""))
    }

    @Test
    fun `gateway html error pages and unrelated pages are unreachable`() {
        assertFalse(isEzBookkeepingAlive(502, "<html><body>Bad gateway</body></html>"))
        assertFalse(isEzBookkeepingAlive(200, "<!DOCTYPE html><html></html>"))
        assertFalse(isEzBookkeepingAlive(500, """{"success":false,"errorCode":1}"""))
        assertFalse(isEzBookkeepingAlive(404, ""))
    }
}
