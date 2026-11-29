package com.nexus.cli.nexusnet.report

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** Penyimpanan laporan lokal di direktori privat aplikasi. */
class NexusReportStore(context: Context) {
    private val reportDir = File(context.applicationContext.filesDir, "nexus-reports").apply { mkdirs() }

    data class SavedReport(val id: String, val module: String, val title: String, val timestamp: String, val textFile: File, val jsonFile: File)

    @Synchronized
    fun save(module: String, title: String, body: String): String {
        val now = Date()
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(now)
        val id = "$stamp-${UUID.randomUUID().toString().take(8)}"
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(now)
        val json = JSONObject()
            .put("id", id)
            .put("module", module)
            .put("title", title)
            .put("createdAt", iso)
            .put("content", body)
        File(reportDir, "$id.json").writeText(json.toString(2), Charsets.UTF_8)
        File(reportDir, "$id.txt").writeText("NEXUS-CLI REPORT\nID: $id\nModule: $module\nTitle: $title\nCreated: $iso\n\n$body\n", Charsets.UTF_8)
        return id
    }

    fun list(): List<SavedReport> = reportDir.listFiles { f -> f.isFile && f.extension == "json" }
        .orEmpty().mapNotNull { file ->
            runCatching {
                val obj = JSONObject(file.readText())
                val id = obj.getString("id")
                SavedReport(
                    id = id,
                    module = obj.optString("module", "unknown"),
                    title = obj.optString("title", "Untitled"),
                    timestamp = obj.optString("createdAt", "unknown"),
                    textFile = File(reportDir, "$id.txt"),
                    jsonFile = file
                )
            }.getOrNull()
        }.sortedByDescending { it.id }

    fun latest(): String {
        val item = list().firstOrNull() ?: return "Belum ada laporan. Jalankan salah satu modul terlebih dahulu."
        return show(item.id)
    }

    fun show(id: String): String {
        if (!id.matches(Regex("[A-Za-z0-9-]{8,64}"))) return "ID laporan tidak valid."
        val file = File(reportDir, "$id.txt")
        if (!file.isFile) return "Laporan tidak ditemukan: $id"
        return file.readText(Charsets.UTF_8)
    }

    fun execute(args: List<String>): String {
        return when (args.firstOrNull()?.lowercase(Locale.ROOT)) {
            null, "help" -> help()
            "list" -> {
                val reports = list()
                if (reports.isEmpty()) "Belum ada laporan tersimpan."
                else buildString {
                    appendLine("NEXUS-REPORT — ${reports.size} laporan")
                    reports.forEach { appendLine("${it.id} | ${it.module} | ${it.title} | ${it.timestamp}") }
                }.trimEnd()
            }
            "latest" -> latest()
            "show" -> if (args.size == 2) show(args[1]) else "Penggunaan: nexus-report show <id>"
            "export" -> export(args.drop(1))
            else -> "Sub-perintah tidak dikenal: ${args.first()}\n\n${help()}"
        }
    }

    private fun export(args: List<String>): String {
        if (args.size !in 1..2) return "Penggunaan: nexus-report export <id> [txt|json]"
        val id = args[0]
        if (!id.matches(Regex("[A-Za-z0-9-]{8,64}"))) return "ID laporan tidak valid."
        val format = args.getOrNull(1)?.lowercase(Locale.ROOT) ?: "txt"
        if (format !in setOf("txt", "json")) return "Format yang didukung: txt atau json"
        val file = File(reportDir, "$id.$format")
        return if (file.isFile) "File $format tersedia di penyimpanan privat aplikasi:\n${file.absolutePath}"
        else "Laporan atau format tidak ditemukan."
    }

    private fun help() = """
NEXUS-REPORT — laporan assessment lokal
  nexus-report list                 Daftar laporan
  nexus-report latest               Tampilkan laporan terbaru
  nexus-report show <id>            Tampilkan laporan berdasarkan ID
  nexus-report export <id> [txt|json] Tampilkan lokasi file ekspor
Laporan disimpan di direktori privat aplikasi; tidak diunggah.
""".trimIndent()
}
