package com.nexus.cli.core

import com.nexus.cli.VirtualFS
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

/** Downloads one public text file from GitHub Raw and stores it in VirtualFS. */
class GithubFetcher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    data class FetchResult(val path: String, val bytes: Int)

    fun fetch(rawUrl: String, fs: VirtualFS): FetchResult {
        val normalized = normalizeUrl(rawUrl)
        val uri = URI(normalized)
        require(uri.scheme == "https" && uri.host == "raw.githubusercontent.com" && uri.userInfo == null && uri.query == null && uri.fragment == null) {
            "URL harus berasal dari https://raw.githubusercontent.com atau URL file GitHub yang valid."
        }
        require(uri.port == -1 || uri.port == 443) { "Port URL tidak diizinkan." }

        val segments = uri.path.split('/').filter { it.isNotBlank() }
        require(segments.size >= 4) { "URL raw tidak lengkap: owner/repo/branch/file diperlukan." }
        val filename = segments.last().replace(Regex("[^A-Za-z0-9._-]"), "_")
        require(filename.isNotBlank() && filename != "." && filename != "..") { "Nama file tidak valid." }

        val request = Request.Builder()
            .url(normalized)
            .header("User-Agent", "NEXUS-CLI/2.0")
            .header("Accept", "text/plain, text/*;q=0.9, application/octet-stream;q=0.5")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("GitHub mengembalikan HTTP ${response.code}.")
            val body = response.body ?: throw IllegalStateException("Respons GitHub kosong.")
            val contentType = body.contentType()?.toString().orEmpty()
            if (contentType.isNotBlank() && !(contentType.startsWith("text/") || contentType.contains("octet-stream"))) {
                throw IllegalStateException("Konten bukan file teks (Content-Type: $contentType).")
            }
            val declared = body.contentLength()
            if (declared > MAX_BYTES) throw IllegalStateException("File melewati batas 1 MiB.")
            val bytes = body.byteStream().use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_BYTES) throw IllegalStateException("File melewati batas 1 MiB.")
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
            val text = bytes.toString(Charsets.UTF_8)
            require(!text.contains('\u0000')) { "File terlihat seperti data biner, bukan teks." }
            check(fs.mkdirs(SCRIPT_DIRECTORY)) { "VirtualFS gagal membuat direktori script." }
            val destination = "$SCRIPT_DIRECTORY/$filename"
            check(fs.writeChecked(destination, text, append = false, createParents = true)) {
                "VirtualFS gagal menyimpan file."
            }
            return FetchResult(destination, bytes.size)
        }
    }

    private fun normalizeUrl(input: String): String {
        val trimmed = input.trim()
        require(trimmed.length <= 2048) { "URL terlalu panjang." }
        val uri = runCatching { URI(trimmed) }.getOrElse { throw IllegalArgumentException("URL tidak valid.") }
        require(uri.scheme == "https" && uri.userInfo == null) { "Hanya URL HTTPS yang didukung." }
        return when (uri.host?.lowercase()) {
            "raw.githubusercontent.com" -> uri.toASCIIString()
            "github.com" -> {
                val parts = uri.path.split('/').filter { it.isNotBlank() }
                require(parts.size >= 5 && parts[2] == "blob") {
                    "Gunakan URL file GitHub dengan format /owner/repo/blob/branch/path atau URL raw."
                }
                val rawPath = "/${parts[0]}/${parts[1]}/${parts.drop(3).joinToString("/")}"
                URI("https", null, "raw.githubusercontent.com", -1, rawPath, null, null).toASCIIString()
            }
            else -> throw IllegalArgumentException("Host tidak diizinkan. Hanya GitHub Raw yang didukung.")
        }
    }

    companion object {
        const val SCRIPT_DIRECTORY = "/nexus/scripts"
        private const val MAX_BYTES = 1024 * 1024
    }
}
