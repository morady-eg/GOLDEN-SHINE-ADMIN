package com.goldenshine.employee.core

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import kotlinx.coroutines.delay

/**
 * The one HTTP door to Supabase (PostgREST, GoTrue and Storage all sit behind it).
 *
 * It carries the three things the Flutter client already relies on and that a rewrite must not lose:
 *  - the publishable key plus the signed-in bearer token on every call,
 *  - the per-device id header the server uses to approve a phone (`x-device-id`),
 *  - the server's `Date` header, which becomes the app's clock (see [GsClock]).
 *
 * Retries: timeouts, dropped connections, 408, 429 and 5xx are retried; a 4xx refusal is not, because
 * retrying a refusal is how a "no" turns into a duplicate write later.
 */
class GsHttp(
    val baseUrl: String,
    val anonKey: String,
) {
    private val client = HttpClient(OkHttp) {
        install(HttpTimeout) {
            connectTimeoutMillis = 20_000
            socketTimeoutMillis = 40_000
            requestTimeoutMillis = 40_000
        }
    }

    @Volatile
    var accessToken: String? = null

    @Volatile
    var deviceId: String = ""

    /** Short deadlines while the splash screen is up, so a weak network cannot hold the app hostage. */
    @Volatile
    var bootMode: Boolean = false

    /** Called once per 401 to obtain a fresh access token. Returns true when the retry may proceed. */
    var onUnauthorized: (suspend () -> Boolean)? = null

    suspend fun call(
        method: HttpMethod,
        path: String,
        body: String? = null,
        auth: Boolean = true,
        retries: Int = 3,
        /** A call that legitimately takes longer than the app's shared 30s (Gold's model call). */
        timeoutMillis: Long? = null,
    ): String {
        var attempt = 0
        var refreshed = false
        while (true) {
            attempt++
            try {
                val response = client.request("$baseUrl/$path") {
                    this.method = method
                    header("apikey", anonKey)
                    header("Accept", "application/json")
                    if (deviceId.isNotEmpty()) header("x-device-id", deviceId)
                    if (auth) accessToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                    if (body != null) {
                        contentType(ContentType.Application.Json)
                        setBody(body)
                    }
                    timeout {
                        val cap = timeoutMillis ?: if (bootMode) 8_000 else 30_000
                        requestTimeoutMillis = cap
                        connectTimeoutMillis = if (bootMode) 8_000 else 20_000
                        socketTimeoutMillis = cap
                    }
                }
                GsClock.learnFromServerDate(response.headers[HttpHeaders.Date])
                val code = response.status.value
                val text = response.bodyAsText()
                if (code in 200..299) return text
                if (code == 401 && auth && !refreshed) {
                    refreshed = true
                    val renewed = onUnauthorized?.invoke() ?: false
                    if (renewed) continue
                }
                if (code == 401) throw GsError("انتهت الجلسة. سجّل دخولك من جديد", permanent = true, status = code)
                // Never English, never a status code: a technician reads a sentence about what to do.
                if (code >= 500) throw GsError("السيرفر مشغول دلوقتي. جرّب تاني بعد شوية", status = code)
                if (code == 408) throw GsError("السيرفر اتأخر في الرد. جرّب تاني", status = code)
                if (code == 429) throw GsError("طلبات كتير في وقت قصير. استنى شوية وجرّب تاني", status = code)
                // A refused call reaches a screen, so it is mapped to one Arabic sentence here and
                // the server body is never passed on (build 92 printed raw PostgREST JSON).
                throw GsError(
                    serverSentence(code, text),
                    permanent = true,
                    status = code,
                    raw = text,
                    reason = refusalReason(code, text),
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: GsError) {
                if (e.permanent) throw e
                if (attempt >= retries) throw e
            } catch (e: Exception) {
                if (attempt >= retries) {
                    // A slow server and a dead network are not the same thing, and telling a technician
                    // his internet is down when the answer was merely late is a lie about his own phone.
                    val slow = e is java.io.InterruptedIOException ||
                        e is java.net.SocketTimeoutException ||
                        e is java.util.concurrent.TimeoutException ||
                        e::class.java.simpleName.contains("Timeout", ignoreCase = true)
                    throw if (slow) GsError("الرد اتأخر", status = -1)
                    else GsError("تعذر الاتصال بالسيرفر. تأكد من الإنترنت", status = 0)
                }
            }
            delay(700L * attempt)
        }
    }

    /**
     * A raw byte upload to Supabase Storage, the same call the Flutter app makes for a machine photo:
     * `storage/v1/object/machines/<uid>/<ref>.jpg` with x-upsert. A 4xx is a permanent refusal, a 5xx
     * is worth retrying.
     */
    suspend fun uploadObject(path: String, bytes: ByteArray, contentType: String = "image/jpeg") {
        var attempt = 0
        var refreshed = false
        while (true) {
            attempt++
            try {
                val response = client.request("$baseUrl/$path") {
                    method = HttpMethod.Post
                    header("apikey", anonKey)
                    if (deviceId.isNotEmpty()) header("x-device-id", deviceId)
                    accessToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                    header("x-upsert", "true")
                    contentType(ContentType.parse(contentType))
                    setBody(bytes)
                    timeout { requestTimeoutMillis = 90_000; socketTimeoutMillis = 90_000 }
                }
                GsClock.learnFromServerDate(response.headers[HttpHeaders.Date])
                val code = response.status.value
                if (code in 200..299) return
                if (code == 401 && !refreshed) {
                    refreshed = true
                    if (onUnauthorized?.invoke() == true) continue
                }
                if (code == 401) throw GsError("انتهت الجلسة. سجّل دخولك من جديد", permanent = true, status = code)
                if (code >= 500 || code == 408 || code == 429) throw GsError("server $code", status = code)
                throw GsError("photo $code", permanent = true, status = code)
            } catch (e: GsError) {
                if (e.permanent) throw e
                if (attempt >= 3) throw e
            } catch (e: Exception) {
                if (attempt >= 3) throw GsError("تعذر رفع الصورة. جرّب تاني", status = 0)
            }
            delay(700L * attempt)
        }
    }

    suspend fun get(path: String, auth: Boolean = true): String = call(HttpMethod.Get, path, auth = auth)

    suspend fun post(path: String, body: String, auth: Boolean = true): String =
        call(HttpMethod.Post, path, body = body, auth = auth, retries = 1)

    fun close() = client.close()
}
