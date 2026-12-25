package com.goldenshine.admin

import com.goldenshine.admin.api.ApiException
import com.goldenshine.admin.api.WorkerApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The roles this app lets in. Everyone else is refused with a sentence, not a half-empty screen. */
enum class AdminRole(val serverKey: String, val labelAr: String) {
    OPS_MANAGER("ops_manager", "مدير التشغيل"),
    GENERAL_MANAGER("gm", "المدير العام"),
    DEPUTY("deputy_accounts", "نائب المدير العام");

    companion object {
        fun from(server: String?): AdminRole? = entries.firstOrNull { it.serverKey == server }
    }
}

data class AdminProfile(
    val id: String,
    val name: String,
    val username: String,
    val role: AdminRole,
)

/** One row of the deductions ledger waiting on an Ops decision. */
data class ApprovalRow(
    val id: String,
    val employeeName: String,
    val kind: String,
    val amountPiasters: Long?,
    val detail: String,
    val stage: Int,
    val createdAt: String,
)

/** What one decision tap actually achieved, as the server reported it. */
enum class DecisionOutcome { APPLIED, ALREADY_DECIDED, NOT_FOUND, REFUSED }

/**
 * The admin app's only data path: the payroll Worker.
 *
 * Supabase is gone from this app by the user's decision (25 December 2026): no GoTrue sign-in and no
 * PostgREST reads. A screen whose route does not exist on the Worker waits for the route instead of
 * reading somewhere else.
 */
class AdminRepository(private val api: WorkerApi) {

    suspend fun signIn(usernameOrMobile: String, password: String): AdminProfile = withContext(Dispatchers.IO) {
        val identity = usernameOrMobile.trim()
        val session = if (MOBILE.matches(identity)) {
            api.loginWithMobile(identity, password)
        } else {
            api.login(identity, password)
        }
        val role = AdminRole.from(session.role)
            ?: throw ApiException.Forbidden(403, "ROLE_NOT_ALLOWED")
        val name = runCatching {
            api.employees().firstOrNull { it.id == session.employeeId }?.name
        }.getOrNull().orEmpty()
        AdminProfile(
            id = session.id,
            name = name.ifBlank { identity },
            username = identity,
            role = role,
        )
    }

    suspend fun signOut() = withContext(Dispatchers.IO) { runCatching { api.logout() } }

    /**
     * Requests waiting for Ops. The ledger is the only approvals surface the Worker has: an expense or
     * penalty sits at `pending_supervisor` until the supervisor hands it on, then `pending_ops`.
     */
    suspend fun pendingApprovals(): List<ApprovalRow> = withContext(Dispatchers.IO) {
        api.deductions()
            .filter { it.status == "pending_ops" || it.status == "pending_supervisor" }
            .map { row ->
                ApprovalRow(
                    id = row.deductionId,
                    employeeName = row.fullName.ifBlank { row.employeeCode },
                    kind = if (row.category == "penalty") "جزاء" else "مصروف",
                    amountPiasters = row.amountPiasters,
                    detail = row.description.orEmpty(),
                    stage = if (row.status == "pending_ops") 1 else 0,
                    createdAt = row.monthKey,
                )
            }
    }

    /** Ops decides; the outcome is read from the server's own response, never assumed. */
    suspend fun decide(id: String, approve: Boolean): DecisionOutcome = withContext(Dispatchers.IO) {
        try {
            val status = api.decideDeduction(
                deductionId = id,
                decision = if (approve) "approve" else "reject",
                reason = if (approve) null else "رفض من تطبيق الإدارة",
            )
            if (status == "approved" || status == "rejected") DecisionOutcome.APPLIED else DecisionOutcome.REFUSED
        } catch (error: ApiException.NotFound) {
            DecisionOutcome.NOT_FOUND
        } catch (error: ApiException.Conflict) {
            DecisionOutcome.ALREADY_DECIDED
        } catch (error: ApiException.Forbidden) {
            DecisionOutcome.REFUSED
        }
    }

    companion object {
        private val MOBILE = Regex("^01[0-9]{9}$")

        /** Built from the app's build config; the base URL is the Worker, nothing else. */
        fun fromBuild(deviceFingerprint: String): AdminRepository =
            AdminRepository(WorkerApi(BuildConfig.WORKER_BASE_URL, deviceFingerprint))
    }
}
