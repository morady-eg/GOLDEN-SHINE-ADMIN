package com.goldenshine.admin

import com.goldenshine.employee.core.AuthApi
import com.goldenshine.employee.core.GsError
import com.goldenshine.employee.core.GsHttp
import com.goldenshine.employee.core.GsText
import com.goldenshine.employee.core.Postgrest
import com.goldenshine.employee.core.bool
import com.goldenshine.employee.core.int
import com.goldenshine.employee.core.str
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** The admin roles slice 1 lets in. Everything else is refused with a plain sentence. */
enum class AdminRole(val serverKey: String, val labelAr: String) {
    OPS_MANAGER("ops_manager", "مدير التشغيل"),
    GENERAL_MANAGER("general_manager", "المدير العام");

    companion object {
        fun from(server: String?): AdminRole? = entries.firstOrNull { it.serverKey == server }
    }
}

data class AdminProfile(
    val id: String,
    val name: String,
    val phone: String,
    val role: AdminRole,
)

/** What one approval row is, as the approvals screen shows it. */
data class ApprovalRow(
    val id: String,
    val employeeName: String,
    val kind: String,
    val amount: Double?,
    val detail: String,
    val stage: Int,
    val createdAt: String,
)

/** The outcome of one decision tap. Never "applied" unless the server's own row says so. */
enum class DecisionOutcome { APPLIED, ALREADY_DECIDED, NOT_FOUND, REFUSED }

class AdminRepository(
    private val http: GsHttp,
    private val auth: AuthApi,
    private val rest: Postgrest,
) {
    /** Signs in with the same GoTrue call the other apps use and then reads the person's row. */
    suspend fun signIn(phone: String, password: String): AdminProfile {
        val session = auth.signIn(phone, password)
        http.accessToken = session.accessToken
        val rows = rest.rows(
            "profiles?select=id,name,phone,role,active&id=eq.${session.userId}",
        )
        val row = rows.firstOrNull() ?: throw GsError("الحساب غير مفعل. تواصل مع مدير التشغيل", permanent = true)
        if (!row.bool("active")) throw GsError("الحساب موقوف أو محذوف. تواصل مع مدير التشغيل", permanent = true)
        val role = AdminRole.from(row.str("role"))
            ?: throw GsError("التطبيق ده لمدير التشغيل والمدير العام بس.", permanent = true)
        return AdminProfile(row.str("id"), row.str("name"), row.str("phone"), role)
    }

    /** Pending advance/materials requests waiting on a decision, newest first. */
    suspend fun pendingApprovals(): List<ApprovalRow> {
        val rows = rest.rows(
            "chain_requests?select=id,employee_id,kind,amount,detail,stage,created_at,employee:profiles(name)" +
                "&stage=in.(0,1)&order=created_at.desc&limit=100",
        )
        return rows.mapNotNull { row ->
            val id = row.str("id").ifBlank { return@mapNotNull null }
            ApprovalRow(
                id = id,
                employeeName = row.str("employee_name").ifBlank {
                    (row["employee"] as? JsonObject)?.str("name").orEmpty()
                },
                kind = row.str("kind"),
                amount = row["amount"]?.toString()?.trim('"')?.toDoubleOrNull(),
                detail = row.str("detail"),
                stage = row.int("stage"),
                createdAt = row.str("created_at"),
            )
        }
    }

    /**
     * One decision tap. The server function `decide_chain` returns nothing, so the outcome is read
     * back from the row: a row that moved to the stage this tap asked for is APPLIED, a row that
     * carries someone else's decision is ALREADY_DECIDED, and a row that is gone is NOT_FOUND.
     * Nothing here invents a return contract the server does not have.
     */
    suspend fun decide(id: String, approve: Boolean): DecisionOutcome {
        val wanted = if (approve) 2 else 3
        return try {
            rest.rpc("decide_chain", buildJsonObject { put("p_id", id); put("p_ok", approve) })
            val after = rest.rows("chain_requests?select=id,stage,decided_by&id=eq.$id")
            val row = after.firstOrNull() ?: return DecisionOutcome.NOT_FOUND
            val stage = row.int("stage")
            when {
                stage == wanted -> DecisionOutcome.APPLIED
                stage == 2 || stage == 3 -> DecisionOutcome.ALREADY_DECIDED
                else -> DecisionOutcome.REFUSED
            }
        } catch (e: GsError) {
            if (e.permanent) DecisionOutcome.REFUSED else throw e
        }
    }

    /** The notifications inbox, newest first. */
    suspend fun inbox(): List<InboxRow> = rest.rows(
        "inbox?select=id,title,body,kind,ref,created_at,read_at&order=created_at.desc&limit=100",
    ).mapNotNull { row ->
        val id = row.str("id").ifBlank { return@mapNotNull null }
        InboxRow(
            id = id,
            title = row.str("title"),
            body = row.str("body"),
            createdAt = row.str("created_at"),
            unread = row.str("read_at").isBlank(),
        )
    }

    suspend fun markInboxRead(id: String) {
        rest.rpc("inbox_mark_read", buildJsonObject { put("p_id", id) })
    }

    companion object {
        fun fromBuild(): AdminRepository {
            val http = GsHttp(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY)
            return AdminRepository(http, AuthApi(http), Postgrest(http))
        }
    }
}

/** Phone digits only, so the field never carries spaces or Arabic-Indic digits into the call. */
fun cleanPhone(raw: String): String = GsText.latinDigits(raw.trim())
