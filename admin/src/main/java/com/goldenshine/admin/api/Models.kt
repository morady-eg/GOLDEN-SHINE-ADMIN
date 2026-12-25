package com.goldenshine.admin.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val username: String? = null,
    val mobile: String? = null,
    val password: String,
    @SerialName("device_fingerprint") val deviceFingerprint: String,
)

@Serializable
data class SessionUser(
    val id: String,
    val role: String,
    @SerialName("employee_id") val employeeId: String? = null,
    @SerialName("must_change_password") val mustChangePassword: Boolean = false,
)

@Serializable
data class LoginResponse(
    val token: String,
    @SerialName("expires_at") val expiresAt: String? = null,
    val user: SessionUser,
)

@Serializable
data class MeResponse(val user: SessionUser)

@Serializable
data class PermissionsResponse(val permissions: List<String> = emptyList())

@Serializable
data class Employee(
    val id: String,
    @SerialName("employee_code") val code: String = "",
    @SerialName("full_name") val name: String = "",
    @SerialName("job_id") val jobId: String? = null,
    @SerialName("job_title") val jobTitle: String? = null,
    @SerialName("site_id") val siteId: String? = null,
    @SerialName("site_name") val siteName: String? = null,
    @SerialName("supervisor_employee_id") val supervisorEmployeeId: String? = null,
    @SerialName("employment_status") val employmentStatus: String? = null,
    @SerialName("hired_at") val hiredAt: String? = null,
    @SerialName("terminated_at") val terminatedAt: String? = null,
)

@Serializable
data class EmployeesResponse(val employees: List<Employee> = emptyList())

@Serializable
data class Site(val id: String, val code: String = "", val name: String = "", @SerialName("is_active") val isActive: Int = 1)

@Serializable
data class SitesResponse(val sites: List<Site> = emptyList())

@Serializable
data class Job(val id: String, val code: String = "", val title: String = "", @SerialName("is_active") val isActive: Int = 1)

@Serializable
data class JobsResponse(val jobs: List<Job> = emptyList())

@Serializable
data class Shift(
    val id: String,
    val code: String = "",
    val name: String = "",
    @SerialName("start_time") val startTime: String? = null,
    @SerialName("end_time") val endTime: String? = null,
    @SerialName("grace_minutes") val graceMinutes: Int? = null,
    @SerialName("is_active") val isActive: Int = 1,
)

@Serializable
data class ShiftsResponse(val shifts: List<Shift> = emptyList())

@Serializable
data class AttendanceRow(
    val id: String,
    @SerialName("employee_id") val employeeId: String,
    @SerialName("employee_code") val employeeCode: String = "",
    @SerialName("full_name") val fullName: String = "",
    @SerialName("work_date") val workDate: String,
    @SerialName("shift_start_snapshot") val shiftStart: String? = null,
    @SerialName("shift_end_snapshot") val shiftEnd: String? = null,
    @SerialName("clock_in_at") val clockInAt: String? = null,
    @SerialName("clock_out_at") val clockOutAt: String? = null,
    val status: String? = null,
)

@Serializable
data class AttendanceResponse(val attendance: List<AttendanceRow> = emptyList())

@Serializable
data class DeductionRow(
    @SerialName("deduction_id") val deductionId: String,
    @SerialName("employee_id") val employeeId: String,
    @SerialName("employee_code") val employeeCode: String = "",
    @SerialName("full_name") val fullName: String = "",
    @SerialName("month_key") val monthKey: String = "",
    val category: String = "",
    @SerialName("amount_piasters") val amountPiasters: Long = 0,
    val description: String? = null,
    val status: String? = null,
)

@Serializable
data class DeductionsResponse(val deductions: List<DeductionRow> = emptyList())

@Serializable
data class PayrollPeriod(
    val id: String,
    @SerialName("month_key") val monthKey: String,
    val status: String,
    @SerialName("roster_employee_count") val rosterEmployeeCount: Int? = null,
    @SerialName("roster_frozen_at") val rosterFrozenAt: String? = null,
    @SerialName("approved_at") val approvedAt: String? = null,
    @SerialName("closed_at") val closedAt: String? = null,
)

@Serializable
data class PayrollPeriodsResponse(val periods: List<PayrollPeriod> = emptyList())

@Serializable
data class DeviceRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    val username: String? = null,
    val status: String,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("approved_at") val approvedAt: String? = null,
    @SerialName("blocked_at") val blockedAt: String? = null,
)

@Serializable
data class DevicesResponse(val devices: List<DeviceRow> = emptyList())

@Serializable
data class UserRow(
    val id: String,
    val username: String,
    val role: String,
    @SerialName("employee_id") val employeeId: String? = null,
    @SerialName("is_active") val isActive: Int = 1,
    @SerialName("must_change_password") val mustChangePassword: Int = 0,
)

@Serializable
data class UsersResponse(val users: List<UserRow> = emptyList())

@Serializable
data class PermissionCatalogResponse(val permissions: List<String> = emptyList())

@Serializable
data class SupervisorAssignment(
    val id: String,
    @SerialName("supervisor_user_id") val supervisorUserId: String,
    @SerialName("supervisor_username") val supervisorUsername: String? = null,
    @SerialName("employee_id") val employeeId: String,
    @SerialName("employee_code") val employeeCode: String = "",
    @SerialName("full_name") val fullName: String = "",
)

@Serializable
data class SupervisorAssignmentsResponse(val assignments: List<SupervisorAssignment> = emptyList())

@Serializable
data class AuditEvent(
    val id: String,
    @SerialName("actor_role") val actorRole: String? = null,
    @SerialName("actor_label") val actorLabel: String? = null,
    val action: String,
    @SerialName("target_type") val targetType: String? = null,
    @SerialName("target_id") val targetId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class AuditResponse(val events: List<AuditEvent> = emptyList())

@Serializable
data class ErrorBody(val error: String? = null, val message: String? = null)

@Serializable
data class DeductionDecisionResponse(
    val ok: Boolean = false,
    @SerialName("deduction_id") val deductionId: String? = null,
    val status: String? = null,
    @SerialName("request_id") val requestId: String? = null,
)
