package com.nexus.cli.core

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Mengelola snapshot ZIP repository publik GitHub.
 * Repository disimpan sebagai arsip di filesDir/nexus-repositories dan TIDAK dieksekusi.
 */
class NexusGitHubManager(context: Context) {
    private val repositoryDir = File(context.applicationContext.filesDir, "nexus-repositories")
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun execute(args: List<String>): String {
        val subcommand = args.firstOrNull()?.lowercase() ?: "help"
        return when (subcommand) {
            "help" -> helpText()
            "list" -> listRepositories()
            "clone" -> cloneRepository(args.drop(1))
            "remove", "rm" -> removeRepository(args.drop(1))
            else -> "git: subcommand '$subcommand' tidak dikenal.\n${helpText()}"
        }
    }

    private fun helpText(): String = listOf(
        "GitHub repository manager:",
        "  git clone <owner/repo> [branch]  Unduh snapshot ZIP repository publik",
        "  git list                         Daftar snapshot lokal",
        "  git remove <owner_repo>          Hapus snapshot lokal",
        "  git help                         Tampilkan bantuan",
        "Catatan: arsip hanya disimpan, tidak diekstrak atau dieksekusi."
    ).joinToString("\n")

    private fun listRepositories(): String {
        if (!repositoryDir.exists()) return "Belum ada repository yang diunduh."
        val files = repositoryDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("zip", ignoreCase = true) }
            ?.sortedBy { it.name }
            .orEmpty()
        if (files.isEmpty()) return "Belum ada repository yang diunduh."
        return (listOf("Snapshot repository lokal:") + files.map {
            "  ${it.name} (${it.length()} bytes)"
        }).joinToString("\n")
    }

    private fun removeRepository(args: List<String>): String {
        val requested = args.firstOrNull()?.trim().orEmpty()
        if (requested.isBlank() || args.size != 1) return "usage: git remove <owner_repo>"
        val safeName = requested.removeSuffix(".zip")
        require(safeName.matches(Regex("[A-Za-z0-9_.-]{1,120}"))) { "Nama repository tidak valid." }
        val target = File(repositoryDir, "$safeName.zip")
        if (!target.canonicalFile.parentFile.equals(repositoryDir.canonicalFile)) {
            return "git: path tidak valid."
        }
        return if (target.exists() && target.isFile && target.delete()) {
            "Snapshot '$safeName' berhasil dihapus."
        } else {
            "Snapshot '$safeName' tidak ditemukan atau gagal dihapus."
        }
    }

    private fun cloneRepository(args: List<String>): String {
        val repoInput = args.firstOrNull()?.trim().orEmpty()
        if (repoInput.isBlank() || args.size > 2) return "usage: git clone <owner/repo> [branch]"
        val parts = repoInput.removePrefix("https://github.com/").removeSuffix(".git")
            .trim('/').split('/')
        require(parts.size == 2 && parts.all { it.matches(Regex("[A-Za-z0-9_.-]{1,100}")) }) {
            "Masukkan repository publik dengan format owner/repo."
        }
        val owner = parts[0]
        val repo = parts[1]
        val branch = args.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() } ?: "HEAD"
        require(branch.length <= 200 && branch.none { it == '/' || it == '\\' || it == '\u0000' }) {
            "Nama branch tidak valid."
        }

        if (!repositoryDir.exists() && !repositoryDir.mkdirs()) {
            throw IOException("Tidak bisa membuat direktori repository.")
        }
        val safeName = "${owner}_${repo}".take(180)
        val destination = File(repositoryDir, "$safeName.zip")
        val temporary = File(repositoryDir, "$safeName.download")
        val url = if (branch == "HEAD") {
            "https://api.github.com/repos/$owner/$repo/zipball"
        } else {
            "https://codeload.github.com/$owner/$repo/zip/refs/heads/${encodePathSegment(branch)}"
        }

        try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "NEXUS-CLI-Android")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code in 300..399) {
                    val location = response.header("Location") ?: throw IOException("GitHub memberi redirect tanpa lokasi.")
                    val redirect = URI(url).resolve(location)
                    require(redirect.scheme == "https" && redirect.host == "codeload.github.com") {
                        "Redirect GitHub ditolak karena host tidak diizinkan."
                    }
                    downloadArchive(redirect.toASCIIString(), temporary)
                } else {
                    if (!response.isSuccessful) throw IOException("GitHub HTTP ${response.code}: ${response.message}")
                    writeResponseBody(response.body?.byteStream() ?: throw IOException("Respons GitHub kosong."), temporary)
                }
            }
            if (!temporary.renameTo(destination)) {
                destination.delete()
                if (!temporary.renameTo(destination)) throw IOException("Gagal menyimpan arsip repository.")
            }
            return "Repository $owner/$repo berhasil diunduh.\nDisimpan: ${destination.name}\nUkuran: ${destination.length()} bytes\nArsip tidak dieksekusi."
        } catch (error: Exception) {
            temporary.delete()
            throw error
        }
    }

    private fun downloadArchive(url: String, destination: File) {
        val uri = URI(url)
        require(uri.scheme == "https" && uri.host == "codeload.github.com") {
            "Host unduhan tidak diizinkan."
        }
        val request = Request.Builder().url(url).header("User-Agent", "NEXUS-CLI-Android").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("GitHub archive HTTP ${response.code}.")
            writeResponseBody(response.body?.byteStream() ?: throw IOException("Arsip kosong."), destination)
        }
    }

    private fun writeResponseBody(input: java.io.InputStream, destination: File) {
        input.use { source ->
            destination.outputStream().buffered().use { output ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = source.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_ARCHIVE_BYTES) throw IOException("Arsip melebihi batas 20 MiB.")
                    output.write(buffer, 0, count)
                }
                if (total == 0L) throw IOException("Arsip GitHub kosong.")
            }
        }
    }

    private fun encodePathSegment(value: String): String =
        java.net.URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

    companion object {
        private const val MAX_ARCHIVE_BYTES = 20L * 1024L * 1024L
    }
}
