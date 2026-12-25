package com.goldenshine.admin.api

import java.net.HttpURLConnection
import java.net.URL

/** One HTTP request as the Worker client builds it. Kept data-only so tests can assert on it. */
data class ApiRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String>,
    val body: String? = null,
)

data class ApiResponse(val status: Int, val body: String)

/** Transport seam: production uses [JvmHttpTransport], tests use a recording fake. */
interface Transport {
    fun send(request: ApiRequest): ApiResponse
}

class JvmHttpTransport(private val timeoutMs: Int = 30_000) : Transport {
    override fun send(request: ApiRequest): ApiResponse {
        val connection = (URL(request.url).openConnection() as HttpURLConnection).apply {
            requestMethod = request.method
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            request.headers.forEach { (name, value) -> setRequestProperty(name, value) }
            if (request.body != null) doOutput = true
        }
        try {
            request.body?.let { payload ->
                connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val stream = if (status >= 400) connection.errorStream else connection.inputStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            return ApiResponse(status, text)
        } finally {
            connection.disconnect()
        }
    }
}
