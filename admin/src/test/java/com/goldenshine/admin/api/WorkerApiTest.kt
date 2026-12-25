package com.goldenshine.admin.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private class FakeTransport(vararg responses: ApiResponse) : Transport {
    private val queue = ArrayDeque(responses.toList())
    val requests = mutableListOf<ApiRequest>()

    override fun send(request: ApiRequest): ApiResponse {
        requests += request
        return queue.removeFirst()
    }
}

class WorkerApiTest {
    private val fingerprint = "gsadmin-test-fingerprint-0001"

    private fun api(vararg responses: ApiResponse) = WorkerApi(
        baseUrl = "https://staging.example.workers.dev/",
        deviceFingerprint = fingerprint,
        transport = FakeTransport(*responses),
    )

    private val loginJson =
        """{"token":"tok-123","expires_at":"2027-01-01T00:00:00Z","user":{"id":"u1","role":"ops_manager","employee_id":null,"must_change_password":false}}"""

    @Test
    fun `login posts credentials with the device fingerprint and keeps the token`() {
        val transport = FakeTransport(ApiResponse(200, loginJson))
        val client = WorkerApi("https://staging.example.workers.dev", fingerprint, transport)

        val user = client.login("Mohamed.Rady", "secret123")

        assertEquals("ops_manager", user.role)
        assertEquals("tok-123", client.token)
        val request = transport.requests.single()
        assertEquals("POST", request.method)
        assertEquals("https://staging.example.workers.dev/auth/login", request.url)
        assertEquals(fingerprint, request.headers["x-device-fingerprint"])
        assertTrue(request.body!!.contains("\"username\":\"mohamed.rady\""))
        assertTrue(request.body!!.contains("\"device_fingerprint\":\"$fingerprint\""))
    }

    @Test
    fun `login by mobile sends mobile instead of username`() {
        val transport = FakeTransport(ApiResponse(200, loginJson))
        val client = WorkerApi("https://staging.example.workers.dev", fingerprint, transport)

        client.loginWithMobile("01120739041", "secret123")

        val body = transport.requests.single().body!!
        assertTrue(body.contains("\"mobile\":\"01120739041\""))
        assertTrue(!body.contains("\"username\""))
    }

    @Test
    fun `authenticated reads carry the bearer token`() {
        val transport = FakeTransport(
            ApiResponse(200, loginJson),
            ApiResponse(200, """{"employees":[{"id":"e1","employee_code":"E2E-001","full_name":"فني تجريبي"}]}"""),
        )
        val client = WorkerApi("https://staging.example.workers.dev", fingerprint, transport)
        client.login("mohamed.rady", "secret123")

        val employees = client.employees()

        assertEquals(1, employees.size)
        assertEquals("E2E-001", employees.first().code)
        val read = transport.requests[1]
        assertEquals("GET", read.method)
        assertEquals("Bearer tok-123", read.headers["authorization"])
        assertEquals("https://staging.example.workers.dev/employees", read.url)
    }

    @Test
    fun `team attendance sends from and to`() {
        val transport = FakeTransport(
            ApiResponse(200, loginJson),
            ApiResponse(200, """{"attendance":[{"id":"a1","employee_id":"e1","work_date":"2026-12-25"}]}"""),
        )
        val client = WorkerApi("https://staging.example.workers.dev", fingerprint, transport)
        client.login("mohamed.rady", "secret123")

        val rows = client.teamAttendance(from = "2026-12-01", to = "2026-12-31")

        assertEquals("2026-12-25", rows.single().workDate)
        assertEquals(
            "https://staging.example.workers.dev/attendance/team?from=2026-12-01&to=2026-12-31",
            transport.requests[1].url,
        )
    }

    @Test
    fun `payroll reads filter by period id not month key`() {
        val transport = FakeTransport(
            ApiResponse(200, loginJson),
            ApiResponse(200, """{"snapshots":[]}"""),
        )
        val client = WorkerApi("https://staging.example.workers.dev", fingerprint, transport)
        client.login("mohamed.rady", "secret123")

        client.finalPay("period-9")

        assertTrue(transport.requests[1].url.endsWith("/admin/payroll-periods/final-pay?period_id=period-9"))
    }

    @Test
    fun `status codes map to typed failures`() {
        val cases = listOf(
            400 to ApiException.BadRequest::class.java,
            401 to ApiException.Unauthorized::class.java,
            403 to ApiException.Forbidden::class.java,
            404 to ApiException.NotFound::class.java,
            409 to ApiException.Conflict::class.java,
            429 to ApiException.RateLimited::class.java,
            500 to ApiException.Server::class.java,
        )
        for ((status, expected) in cases) {
            val client = api(ApiResponse(status, """{"error":"SOME_CODE"}"""))
            try {
                client.me()
                fail("expected failure for $status")
            } catch (error: ApiException) {
                assertEquals(expected, error.javaClass)
                assertEquals("SOME_CODE", error.code)
                assertEquals(status, error.status)
            }
        }
    }

    @Test
    fun `unknown fields in a server payload do not break parsing`() {
        val transport = FakeTransport(
            ApiResponse(200, loginJson),
            ApiResponse(
                200,
                """{"devices":[{"id":"d1","user_id":"u1","status":"approved","something_new":true}],"page":2}""",
            ),
        )
        val client = WorkerApi("https://staging.example.workers.dev", fingerprint, transport)
        client.login("mohamed.rady", "secret123")

        assertEquals("approved", client.devices().single().status)
    }
}
