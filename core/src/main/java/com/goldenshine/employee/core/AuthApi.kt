package com.goldenshine.employee.core

import io.ktor.http.HttpMethod
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
)

/**
 * Sign-in through the same Supabase auth the Flutter app uses.
 *
 * Identity is the phone number mapped to `<digits>@gs.local`, never an email address. The server's
 * device rule (`register_device`) still decides whether a phone may use an account, so this client
 * does not weaken anything: it asks the same question in the same order.
 */
class AuthApi(private val http: GsHttp) {

    /**
     * The passwords to try, in the Flutter app's order: exactly as typed first, then without stray
     * spaces and with Latin digits (keyboard suggestions add a trailing space; Arabic keyboards type
     * Arabic digits). A password that already works is never changed by this.
     */
    private fun variants(password: String): List<String> = listOf(
        password,
        password.trim(),
        GsText.latinDigits(password),
        GsText.latinDigits(password.trim()),
    ).filter { it.isNotEmpty() }.distinct()

    suspend fun signIn(phone: String, password: String): AuthSession {
        var last: GsError? = null
        // One tap, at most two requests. Four real sign-in attempts per tap invited GoTrue's rate
        // limiting, which then locked a technician out for a reason that had nothing to do with his
        // password. The first attempt is what he typed; the second is only tried when normalising it
        // actually changes something (a trailing space, Arabic-Indic digits).
        val attempts = variants(password).let { list ->
            if (list.size <= 1) list else listOf(list.first(), list.drop(1).first())
        }
        for (variant in attempts) {
            val body = buildJsonObject {
                put("email", GsText.phoneToEmail(phone))
                put("password", variant)
            }
            try {
                val text = http.post("auth/v1/token?grant_type=password", body.toString(), auth = false)
                return parseSession(text)
            } catch (e: GsError) {
                if (e.status == 400 || e.status == 401) {
                    last = GsError(
                        "رقم الموبايل أو كلمة المرور غير صحيحة. لو غيّرت كلمة المرور قبل كده اكتب الجديدة (مش المؤقتة)، أو اضغط \"نسيت كلمة المرور\"",
                        permanent = true,
                        status = e.status,
                    )
                    continue
                }
                throw e
            }
        }
        throw last ?: GsError("تعذر الاتصال بالسيرفر، حاول مرة أخرى", permanent = true)
    }

    suspend fun refresh(refreshToken: String): AuthSession {
        val body = buildJsonObject { put("refresh_token", refreshToken) }
        val text = http.post("auth/v1/token?grant_type=refresh_token", body.toString(), auth = false)
        return parseSession(text)
    }

    /** GoTrue's own password update; the server ends every other session by itself. */
    suspend fun updatePassword(newPassword: String) {
        val body = buildJsonObject { put("password", newPassword) }
        http.call(HttpMethod.Put, "auth/v1/user", body = body.toString())
    }

    private fun parseSession(text: String): AuthSession {
        val root = GsJson.parseToJsonElement(text).jsonObject
        val access = root["access_token"]?.jsonPrimitive?.content
            ?: throw GsError("رد غير متوقع من السيرفر", permanent = true)
        val refresh = root["refresh_token"]?.jsonPrimitive?.content ?: ""
        val user = root["user"] as? JsonObject
        val id = user?.get("id")?.jsonPrimitive?.content ?: ""
        return AuthSession(access, refresh, id)
    }
}
