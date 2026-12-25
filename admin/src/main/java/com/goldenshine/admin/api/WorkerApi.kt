package com.goldenshine.admin.api

import kotlinx.serialization.json.Json

/** Typed failure from the Worker, carrying the HTTP status and the server's own error code. */
sealed class ApiException(val status: Int, val code: String?, message: String) : Exception(message) {
    class BadRequest(status: Int, code: String?) : ApiException(status, code, "طلب غير صالح ($code)")
    class Unauthorized(status: Int, code: String?) : ApiException(status, code, "الجلسة انتهت ($code)")
    class Forbidden(status: Int, code: String?) : ApiException(status, code, "مالكش صلاحية ($code)")
    class NotFound(status: Int, code: String?) : ApiException(status, code, "مش موجود ($code)")
    class Conflict(status: Int, code: String?) : ApiException(status, code, "حصل تعارض ($code)")
    class RateLimited(status: Int, code: String?) : ApiException(status, code, "محاولات كتير ($code)")
    class Server(status: Int, code: String?) : ApiException(status, code, "خطأ على السيرفر ($code)")
}

/**
 * Client for the staging payroll Worker.
 *
 * Everything it sends is explicit: the bearer token goes in `Authorization`, the device identity in
 * `X-Device-Fingerprint`, and every list call passes the filters the server actually validates
 * (`from`/`to` for attendance and leave, `period_id` for payroll reads).
 */
class WorkerApi(
    baseUrl: String,
    private val deviceFingerprint: String,
    private val transport: Transport = JvmHttpTransport(),
) {
    val baseUrl: String = baseUrl.trimEnd('/')
    var token: String? = null

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = false }

    fun login(username: String, password: String): SessionUser =
        loginWith(LoginRequest(username = username.trim().lowercase(), password = password, deviceFingerprint = deviceFingerprint))

    fun loginWithMobile(mobile: String, password: String): SessionUser =
        loginWith(LoginRequest(mobile = mobile.trim(), password = password, deviceFingerprint = deviceFingerprint))

    private fun loginWith(body: LoginRequest): SessionUser {
        val response = send("POST", "/auth/login", body = json.encodeToString(LoginRequest.serializer(), body), authenticated = false)
        val parsed = json.decodeFromString(LoginResponse.serializer(), response)
        token = parsed.token
        return parsed.user
    }

    fun logout() {
        send("POST", "/auth/logout")
        token = null
    }

    fun me(): SessionUser = get("/auth/me", MeResponse.serializer()).user

    fun permissions(): List<String> = get("/auth/permissions", PermissionsResponse.serializer()).permissions

    fun employees(
        query: String? = null,
        siteId: String? = null,
        limit: Int? = null,
        offset: Int? = null,
    ): List<Employee> = get(
        "/employees",
        EmployeesResponse.serializer(),
        params = buildMap {
            query?.takeIf { it.isNotBlank() }?.let { put("q", it) }
            siteId?.let { put("site_id", it) }
            limit?.let { put("limit", it.toString()) }
            offset?.let { put("offset", it.toString()) }
        },
    ).employees

    fun sites(): List<Site> = get("/sites", SitesResponse.serializer()).sites
    fun jobs(): List<Job> = get("/jobs", JobsResponse.serializer()).jobs
    fun shifts(): List<Shift> = get("/shifts", ShiftsResponse.serializer()).shifts

    /** `/attendance/team` rejects a call without both dates, so they are required here. */
    fun teamAttendance(from: String, to: String, employeeId: String? = null): List<AttendanceRow> =
        get(
            "/attendance/team",
            AttendanceResponse.serializer(),
            params = buildMap {
                put("from", from); put("to", to)
                employeeId?.let { put("employee_id", it) }
            },
        ).attendance

    fun teamLeave(from: String, to: String): String =
        get("/leave/team", kotlinx.serialization.json.JsonElement.serializer(), params = mapOf("from" to from, "to" to to)).toString()

    fun deductions(monthKey: String? = null): List<DeductionRow> =
        get(
            "/finance/deductions",
            DeductionsResponse.serializer(),
            params = monthKey?.let { mapOf("month_key" to it) } ?: emptyMap(),
        ).deductions

    fun payrollPeriods(monthKey: String? = null, status: String? = null): List<PayrollPeriod> =
        get(
            "/admin/payroll-periods",
            PayrollPeriodsResponse.serializer(),
            params = buildMap {
                monthKey?.let { put("month_key", it) }
                status?.let { put("status", it) }
            },
        ).periods

    /** Payroll reads filter by period id, not month key: `month_key` returns INVALID_FILTER. */
    fun finalPay(periodId: String): String =
        get(
            "/admin/payroll-periods/final-pay",
            kotlinx.serialization.json.JsonElement.serializer(),
            params = mapOf("period_id" to periodId),
        ).toString()

    fun devices(): List<DeviceRow> = get("/admin/devices", DevicesResponse.serializer()).devices
    fun users(): List<UserRow> = get("/admin/users", UsersResponse.serializer()).users
    fun permissionCatalog(): List<String> = get("/admin/permissions/catalog", PermissionCatalogResponse.serializer()).permissions
    fun supervisorAssignments(): List<SupervisorAssignment> =
        get("/admin/general-supervisor-assignments", SupervisorAssignmentsResponse.serializer()).assignments

    fun audit(limit: Int? = null): List<AuditEvent> =
        get("/finance/audit", AuditResponse.serializer(), params = limit?.let { mapOf("limit" to it.toString()) } ?: emptyMap()).events

    fun employeeWeeklyRest(employeeId: String): String =
        get(
            "/admin/employee-weekly-rest",
            kotlinx.serialization.json.JsonElement.serializer(),
            params = mapOf("employee_id" to employeeId),
        ).toString()

    /** Ops decision on a deduction (expense or penalty). Returns the server's resulting status. */
    fun decideDeduction(deductionId: String, decision: String, reason: String? = null): String {
        val body = buildString {
            append("{\"deduction_id\":\"").append(deductionId).append("\",")
            append("\"decision\":\"").append(decision).append("\"")
            if (reason != null) append(",\"reason\":\"").append(reason.replace("\"", "\\\"")).append("\"")
            append("}")
        }
        val response = send("POST", "/finance/deductions/decision", body = body)
        return json.decodeFromString(DeductionDecisionResponse.serializer(), response).status.orEmpty()
    }

    private fun <T> get(path: String, serializer: kotlinx.serialization.DeserializationStrategy<T>, params: Map<String, String> = emptyMap()): T {
        val query = if (params.isEmpty()) "" else params.entries.joinToString("&", prefix = "?") { (k, v) -> "$k=${encode(v)}" }
        return json.decodeFromString(serializer, send("GET", path + query))
    }

    private fun send(method: String, path: String, body: String? = null, authenticated: Boolean = true): String {
        val headers = buildMap {
            put("accept", "application/json")
            if (body != null) put("content-type", "application/json; charset=utf-8")
            put("x-device-fingerprint", deviceFingerprint)
            if (authenticated) token?.let { put("authorization", "Bearer $it") }
        }
        val response = transport.send(ApiRequest(method = method, url = baseUrl + path, headers = headers, body = body))
        if (response.status in 200..299) return response.body
        val code = runCatching { json.decodeFromString(ErrorBody.serializer(), response.body).error }.getOrNull()
            ?: runCatching { json.decodeFromString(ErrorBody.serializer(), response.body).message }.getOrNull()
        throw when (response.status) {
            400 -> ApiException.BadRequest(response.status, code)
            401 -> ApiException.Unauthorized(response.status, code)
            403 -> ApiException.Forbidden(response.status, code)
            404 -> ApiException.NotFound(response.status, code)
            409 -> ApiException.Conflict(response.status, code)
            429 -> ApiException.RateLimited(response.status, code)
            else -> ApiException.Server(response.status, code)
        }
    }

    private fun encode(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
