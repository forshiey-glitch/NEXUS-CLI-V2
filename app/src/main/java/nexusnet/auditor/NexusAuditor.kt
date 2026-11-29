package com.nexus.cli.nexusnet.auditor

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import com.nexus.cli.nexusnet.report.NexusReportStore
import com.nexus.cli.nexusnet.web.NexusWebInspector
import java.net.URL

/** Rule-based configuration review; findings are indicators, not proof of exploitability. */
class NexusAuditor(
    context: Context,
    private val reports: NexusReportStore,
    private val webInspector: NexusWebInspector
) {
    private val app = context.applicationContext

    fun execute(args: List<String>): String = when (args.firstOrNull()?.lowercase()) {
        null, "help" -> help()
        "local" -> auditLocalApp()
        "url" -> auditUrl(args.getOrNull(1))
        else -> "Sub-perintah tidak dikenal: ${args.first()}\n\n${help()}"
    }

    private fun auditLocalApp(): String {
        val info = app.applicationInfo
        val findings = mutableListOf<Pair<String, String>>()
        val debuggable = info.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        val backupAllowed = info.flags and ApplicationInfo.FLAG_ALLOW_BACKUP != 0
        val cleartext = if (Build.VERSION.SDK_INT >= 23) android.security.NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted() else false
        if (debuggable) findings += "HIGH" to "Application debuggable flag is enabled. Disable for production builds."
        else findings += "PASS" to "Application debuggable flag is disabled."
        if (backupAllowed) findings += "REVIEW" to "Application backup is enabled; review data extraction and backup rules."
        else findings += "PASS" to "Application backup is disabled."
        if (cleartext) findings += "HIGH" to "Cleartext traffic is allowed; prefer HTTPS and a restrictive network security config."
        else findings += "PASS" to "Cleartext traffic is not explicitly allowed by the application flag."
        val score = findings.fold(0) { total, finding -> total + when (finding.first) { "HIGH" -> 25; "REVIEW" -> 10; else -> 0 } }.coerceAtMost(100)
        val body = buildString {
            appendLine("NEXUS-AUDITOR — local application configuration")
            appendLine("Package: ${app.packageName}")
            appendLine("Target SDK: ${app.applicationInfo.targetSdkVersion}")
            appendLine("Android API: ${Build.VERSION.SDK_INT}")
            appendLine("Indicative risk score: $score/100 (higher means more review items)")
            findings.forEach { (severity, detail) -> appendLine("[$severity] $detail") }
            append("\nThis checks selected app manifest flags only; it is not a complete mobile security assessment.")
        }
        val id = reports.save("auditor", "Local app configuration", body)
        return "$body\nReport ID: $id"
    }

    private fun auditUrl(rawUrl: String?): String {
        if (rawUrl.isNullOrBlank()) return "Penggunaan: nexus-audit url <http(s)-url>"
        val parsed = runCatching { URL(rawUrl) }.getOrNull() ?: return "URL tidak valid."
        if (parsed.protocol !in setOf("http", "https") || parsed.host.isBlank() || parsed.userInfo != null) return "Hanya URL HTTP/HTTPS tanpa user-info yang didukung."
        val inspection = webInspector.inspect(rawUrl)
        val missing = Regex("(?m)^\\[MISSING\\] .+$").findAll(inspection).count()
        val transportRisk = parsed.protocol != "https"
        val score = (missing * 8 + if (transportRisk) 35 else 0).coerceAtMost(100)
        val body = "NEXUS-AUDITOR — URL configuration review\nTarget: $rawUrl\nIndicative review score: $score/100\nMissing observed security headers: $missing\n\n$inspection\n\nScore is heuristic and must not be interpreted as a vulnerability verdict."
        val id = reports.save("auditor", "URL review ${parsed.host}", body)
        return "$body\nAudit report ID: $id"
    }

    private fun help() = """
NEXUS-AUDITOR — defensive configuration review
  nexus-audit local          Review selected local app manifest flags
  nexus-audit url <url>      Passive HTTP/TLS-related configuration review
Scores are heuristic, not CVSS and not proof of exploitability.
""".trimIndent()
}
