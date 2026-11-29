package com.nexus.cli.nexusnet

import java.net.InetAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.InetSocketAddress
import java.util.Collections

/**
 * Diagnostik jaringan satu-target untuk jaringan/perangkat yang dimiliki atau diizinkan.
 * Tidak melakukan pemindaian rentang alamat, brute force, atau eksploitasi.
 */
class NexusDiagCommand {

    fun execute(args: List<String>): String {
        return when (args.firstOrNull()?.lowercase()) {
            null, "help" -> help()
            "interfaces" -> interfaces()
            "dns" -> dns(args.getOrNull(1), args.size)
            "ping" -> ping(args.getOrNull(1), args.size)
            "tcp" -> tcp(args.getOrNull(1), args.getOrNull(2), args.size)
            else -> "Sub-perintah tidak dikenal: ${args.first()}\n\n${help()}"
        }
    }

    private fun help() = """
NEXUS-DIAG — diagnostik jaringan
  nexus-diag interfaces          Tampilkan interface dan alamat IP lokal
  nexus-diag dns <hostname>       Resolusi DNS
  nexus-diag ping <host>          Uji keterjangkauan satu host (1 percobaan)
  nexus-diag tcp <host> <port>    Uji koneksi TCP ke satu port
Gunakan hanya pada perangkat/jaringan milik sendiri atau yang memiliki izin.
""".trimIndent()

    private fun interfaces(): String {
        return try {
            val rows = Collections.list(NetworkInterface.getNetworkInterfaces())
                .filter { it.isUp && !it.isLoopback }
                .flatMap { network ->
                    Collections.list(network.inetAddresses).map { address ->
                        "${network.name}: ${address.hostAddress}"
                    }
                }
            if (rows.isEmpty()) "Tidak ada interface jaringan aktif."
            else rows.joinToString("\n")
        } catch (e: Exception) {
            "Gagal membaca interface: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun dns(host: String?, size: Int): String {
        if (size != 2 || !validHost(host)) return "Penggunaan: nexus-diag dns <hostname>"
        return try {
            val addresses = InetAddress.getAllByName(host!!)
                .map { it.hostAddress }
                .distinct()
            if (addresses.isEmpty()) "Tidak ada alamat IP untuk $host"
            else "$host\n" + addresses.joinToString("\n")
        } catch (e: Exception) {
            "DNS gagal untuk $host: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun ping(host: String?, size: Int): String {
        if (size != 2 || !validHost(host)) return "Penggunaan: nexus-diag ping <host>"
        return try {
            val address = InetAddress.getByName(host!!)
            val reachable = address.isReachable(PING_TIMEOUT_MS)
            "${address.hostAddress}: ${if (reachable) "reachable" else "no response"} " +
                    "(${PING_TIMEOUT_MS} ms timeout; hasil dapat dipengaruhi firewall Android/jaringan)"
        } catch (e: Exception) {
            "Ping gagal: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun tcp(host: String?, portText: String?, size: Int): String {
        if (size != 3 || !validHost(host)) return "Penggunaan: nexus-diag tcp <host> <port>"
        val port = portText?.toIntOrNull()
            ?: return "Port harus berupa angka antara 1 dan 65535."
        if (port !in 1..65535) return "Port harus berada pada rentang 1-65535."

        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host!!, port), TCP_TIMEOUT_MS)
            }
            "TCP $host:$port menerima koneksi."
        } catch (e: Exception) {
            "TCP $host:$port tidak dapat dihubungi: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun validHost(host: String?): Boolean {
        if (host.isNullOrBlank() || host.length > 253) return false
        // Hostname, IPv4, dan literal IPv6 sederhana; tanpa URL/path/opsi shell.
        return host.matches(Regex("[A-Za-z0-9.:-]+"))
    }

    private companion object {
        const val PING_TIMEOUT_MS = 1_000
        const val TCP_TIMEOUT_MS = 1_500
    }
}
