package com.nexus.cli.nexusnet

import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.security.MessageDigest
import java.security.cert.X509Certificate
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * NEXUS-SEC: pemeriksaan keamanan defensif untuk host/URL yang dimiliki atau
 * secara eksplisit diizinkan pengguna. Tidak melakukan eksploitasi, brute force,
 * enumerasi massal, atau pemindaian rentang jaringan.
 */
class NexusSecurityCommand {

    fun execute(args: List<String>): String = when (args.firstOrNull()?.lowercase()) {
        null, "help" -> help()
        "headers" -> inspectHeaders(args.drop(1))
        "tls" -> inspectTls(args.drop(1))
        "sha256" -> sha256(args.drop(1))
        "subnet" -> subnet(args.drop(1))
        else -> "Sub-perintah tidak dikenal: ${args.first()}\n\n${help()}"
    }

    private fun help() = """
NEXUS-SEC — defensive security toolkit
  nexus-sec headers <http(s)-url>   Periksa header keamanan HTTP
  nexus-sec tls <hostname> [port]   Periksa sertifikat dan parameter TLS
  nexus-sec sha256 <teks>           Hitung SHA-256 teks
  nexus-sec subnet <IPv4>/<prefix>  Hitung informasi subnet IPv4

Gunakan hanya pada aset milik sendiri atau yang telah memberi izin.
Pemeriksaan bersifat observasional; hasil bukan jaminan bahwa sistem aman.
""".trimIndent()

    private fun inspectHeaders(args: List<String>): String {
        if (args.size != 1) return "Penggunaan: nexus-sec headers <http(s)-url>"
        val url = try { URL(args[0]) } catch (_: Exception) {
            return "URL tidak valid. Gunakan URL lengkap, misalnya https://example.com"
        }
        if (url.protocol !in setOf("http", "https") || url.host.isBlank() || url.userInfo != null) {
            return "Hanya URL HTTP/HTTPS yang valid tanpa user-info yang didukung."
        }
        return try {
            val connection = (url.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = NETWORK_TIMEOUT_MS
                readTimeout = NETWORK_TIMEOUT_MS
                setRequestProperty("User-Agent", "NEXUS-CLI-Security-Audit/1.0")
                setRequestProperty("Range", "bytes=0-0")
            }
            try {
                val code = connection.responseCode
                val headers = connection.headerFields.entries
                    .filter { it.key != null }
                    .associate { it.key.lowercase() to (it.value?.joinToString(", ") ?: "") }
                val checks = listOf(
                    "strict-transport-security" to "HSTS",
                    "content-security-policy" to "Content-Security-Policy",
                    "x-content-type-options" to "X-Content-Type-Options",
                    "x-frame-options" to "X-Frame-Options",
                    "referrer-policy" to "Referrer-Policy",
                    "permissions-policy" to "Permissions-Policy"
                )
                val output = mutableListOf(
                    "URL: ${connection.url}",
                    "HTTP status: $code",
                    "Transport: ${if (connection.url.protocol == "https") "HTTPS" else "HTTP (tidak terenkripsi)"}",
                    "",
                    "Security headers:"
                )
                var present = 0
                checks.forEach { (key, label) ->
                    val value = headers[key]
                    if (!value.isNullOrBlank()) {
                        present++
                        output += "[FOUND] $label: $value"
                    } else {
                        output += "[MISSING] $label"
                    }
                }
                output += ""
                output += "Ringkasan: $present/${checks.size} header terdeteksi."
                output += "Catatan: header yang hilang perlu ditinjau sesuai jenis aplikasi; bukan bukti kerentanan secara otomatis."
                output.joinToString("\n")
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            "Pemeriksaan HTTP gagal: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun inspectTls(args: List<String>): String {
        if (args.size !in 1..2 || !validHost(args[0])) {
            return "Penggunaan: nexus-sec tls <hostname> [port]"
        }
        val port = if (args.size == 2) args[1].toIntOrNull() else 443
        if (port == null || port !in 1..65535) return "Port harus berada pada rentang 1-65535."
        return try {
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            val socket = factory.createSocket() as SSLSocket
            socket.use { ssl ->
                ssl.soTimeout = NETWORK_TIMEOUT_MS
                ssl.sslParameters = ssl.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
                ssl.connect(InetSocketAddress(args[0], port), NETWORK_TIMEOUT_MS)
                ssl.startHandshake()
                val session = ssl.session
                val cert = session.peerCertificates.firstOrNull() as? X509Certificate
                val rows = mutableListOf(
                    "TLS target: ${args[0]}:$port",
                    "Protocol: ${session.protocol}",
                    "Cipher suite: ${session.cipherSuite}"
                )
                if (cert != null) {
                    rows += "Certificate subject: ${cert.subjectX500Principal.name}"
                    rows += "Certificate issuer: ${cert.issuerX500Principal.name}"
                    rows += "Valid from: ${cert.notBefore}"
                    rows += "Valid until: ${cert.notAfter}"
                    rows += "Certificate status: ${try { cert.checkValidity(); "VALID" } catch (_: Exception) { "EXPIRED OR NOT YET VALID" }}"
                } else {
                    rows += "Peer did not provide an X.509 certificate."
                }
                rows.joinToString("\n")
            }
        } catch (e: Exception) {
            "Pemeriksaan TLS gagal: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun sha256(args: List<String>): String {
        if (args.isEmpty()) return "Penggunaan: nexus-sec sha256 <teks>"
        val input = args.joinToString(" ")
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "SHA-256: $digest\nInput length: ${input.toByteArray(Charsets.UTF_8).size} bytes"
    }

    private fun subnet(args: List<String>): String {
        if (args.size != 1 || !args[0].contains('/')) {
            return "Penggunaan: nexus-sec subnet <IPv4>/<prefix>, contoh 192.168.1.10/24"
        }
        val parts = args[0].split('/')
        if (parts.size != 2) return "Format subnet tidak valid."
        val octets = parts[0].split('.').map { it.toIntOrNull() }
        val prefix = parts[1].toIntOrNull()
        if (octets.size != 4 || octets.any { it == null || it < 0 || it > 255 } || prefix == null || prefix !in 0..32) {
            return "IPv4 atau prefix tidak valid."
        }
        val ip = octets.fold(0L) { acc, value -> (acc shl 8) or value!!.toLong() }
        val mask = if (prefix == 0) 0L else (0xFFFF_FFFFL shl (32 - prefix)) and 0xFFFF_FFFFL
        val network = ip and mask
        val broadcast = network or (mask xor 0xFFFF_FFFFL)
        fun format(value: Long): String = listOf(24, 16, 8, 0)
            .joinToString(".") { ((value shr it) and 255).toString() }
        val usable = when (prefix) {
            32 -> 1L
            31 -> 2L
            else -> (1L shl (32 - prefix)) - 2L
        }
        val first = if (prefix >= 31) network else network + 1
        val last = if (prefix >= 31) broadcast else broadcast - 1
        return listOf(
            "Address: ${parts[0]}/$prefix",
            "Subnet mask: ${format(mask)}",
            "Network: ${format(network)}",
            "Broadcast: ${format(broadcast)}",
            "First usable: ${format(first)}",
            "Last usable: ${format(last)}",
            "Usable address count: $usable"
        ).joinToString("\n")
    }

    private fun validHost(host: String): Boolean =
        host.length <= 253 && host.matches(Regex("[A-Za-z0-9.-]+")) &&
                !host.startsWith('.') && !host.endsWith('.') && !host.contains("..")

    private companion object {
        const val NETWORK_TIMEOUT_MS = 4_000
    }
}
