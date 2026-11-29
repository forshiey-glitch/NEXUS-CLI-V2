package com.nexus.cli.nexusnet.web

import com.nexus.cli.nexusnet.report.NexusReportStore
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URL
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Passive HTTP response review: no credentials, payloads, crawling, or fuzzing. */
class NexusWebInspector(private val reports: NexusReportStore) {
    fun execute(args: List<String>): String = when (args.firstOrNull()?.lowercase(Locale.ROOT)) {
        null, "help" -> help()
        "inspect" -> inspect(args.getOrNull(1))
        else -> "Sub-perintah tidak dikenal: ${args.first()}\n\n${help()}"
    }

    fun inspect(rawUrl: String?): String {
        if (rawUrl.isNullOrBlank()) return "Penggunaan: nexus-web inspect <http(s)-url>"
        val url = runCatching { URL(rawUrl) }.getOrNull()
            ?: return "URL tidak valid."
        if (url.protocol !in setOf("http", "https") || url.host.isBlank() || url.userInfo != null) {
            return "Hanya URL HTTP/HTTPS tanpa user-info yang didukung."
        }
        return try {
            val client = OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "NEXUS-CLI-Passive-Inspector/1.0")
                .header("Range", "bytes=0-0")
                .get()
                .build()
            val body = client.newCall(request).execute().use { response ->
                val code = response.code
                val headers = response.headers.toMultimap()
                    .mapKeys { it.key.lowercase(Locale.ROOT) }
                    .mapValues { it.value.joinToString(", ") }
                val cookies = response.headers.values("Set-Cookie")
                val checks = listOf(
                    "strict-transport-security" to "HSTS",
                    "content-security-policy" to "CSP",
                    "x-content-type-options" to "X-Content-Type-Options",
                    "x-frame-options" to "X-Frame-Options",
                    "referrer-policy" to "Referrer-Policy",
                    "permissions-policy" to "Permissions-Policy"
                )
                val rows = mutableListOf(
                    "NEXUS-WEB — passive response inspection",
                    "URL: $url",
                    "HTTP status: $code",
                    "HTTPS: ${url.protocol == "https"}",
                    "Redirect location: ${headers["location"] ?: "none"}",
                    "Server header: ${headers["server"] ?: "not disclosed"}",
                    "\nSecurity headers:"
                )
                checks.forEach { (key, label) -> rows += "${if (headers[key].isNullOrBlank()) "[MISSING]" else "[FOUND]"} $label" }
                rows += "\nSet-Cookie review:"
                if (cookies.isEmpty()) rows += "No Set-Cookie headers observed."
                else cookies.take(10).forEachIndexed { index, cookie ->
                    val lower = cookie.lowercase(Locale.ROOT)
                    rows += "Cookie #${index + 1}: Secure=${lower.contains("; secure") || lower.endsWith(";secure")}, HttpOnly=${lower.contains("httponly")}, SameSite=${Regex("(?i)samesite=(lax|strict|none)").containsMatchIn(cookie)}"
                }
                rows += "\nReview is passive and based on one HTTP response; it is not a full web application test."
                rows.joinToString("\n")
            }
            val id = reports.save("web", "HTTP inspection ${url.host}", body)
            "$body\nReport ID: $id"
        } catch (e: Exception) {
            "Pemeriksaan web gagal: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun help() = """
NEXUS-WEB — passive HTTP security inspection
  nexus-web inspect <http(s)-url>  Periksa response headers, redirect, dan atribut cookie
Tidak melakukan crawling, login, fuzzing, brute force, atau eksploitasi.
Gunakan pada website milik sendiri atau yang telah memberi izin.
""".trimIndent()
}
