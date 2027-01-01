package com.jootaanim.kidsvideoenglish.ai

import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

/** Minimal HTTP result for a POST request. */
data class HttpResult(val code: Int, val body: String, val error: String? = null)

/** Replaceable transport so AI requests can be unit-tested without network access. */
fun interface HttpTransport {
    fun post(url: String, headers: Map<String, String>, body: String, timeoutMs: Int): HttpResult

    /**
     * v1.1.2: binary POST used by multipart audio uploads (OpenAI transcription). The default
     * implementation keeps simple lambda transports working by sending the bytes as an
     * ISO-8859-1 string; [UrlConnectionTransport] overrides it to write the raw bytes.
     */
    fun postBytes(url: String, headers: Map<String, String>, body: ByteArray, timeoutMs: Int): HttpResult =
        post(url, headers, String(body, Charsets.ISO_8859_1), timeoutMs)
}

/**
 * HTTPS-only transport built on HttpURLConnection (no extra dependencies).
 * Never logs headers or bodies, so API keys cannot leak into logcat.
 */
class UrlConnectionTransport : HttpTransport {

    override fun post(url: String, headers: Map<String, String>, body: String, timeoutMs: Int): HttpResult =
        send(url, headers, timeoutMs) { it.write(body.toByteArray(Charsets.UTF_8)) }

    override fun postBytes(url: String, headers: Map<String, String>, body: ByteArray, timeoutMs: Int): HttpResult =
        send(url, headers, timeoutMs) { it.write(body) }

    private fun send(
        url: String,
        headers: Map<String, String>,
        timeoutMs: Int,
        writeBody: (OutputStream) -> Unit
    ): HttpResult {
        if (!url.startsWith("https://")) {
            return HttpResult(0, "", "insecure_endpoint")
        }
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                doOutput = true
                useCaches = false
                setRequestProperty("Accept", "application/json")
                for ((name, value) in headers) setRequestProperty(name, value)
            }
            conn.outputStream.use { writeBody(it) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResult(code, text, null)
        } catch (e: Exception) {
            HttpResult(0, "", describeException(e))
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Exception) {
            }
        }
    }

    private fun describeException(e: Exception): String = when (e) {
        is java.net.SocketTimeoutException -> "timeout"
        is java.net.UnknownHostException -> "no internet connection"
        is java.net.ConnectException -> "cannot connect"
        else -> e.javaClass.simpleName
    }
}
