package com.nexus.cli.nexusnet.scanner

import com.nexus.cli.nexusnet.report.NexusReportStore
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Discovery terbatas untuk subnet privat kecil; tidak memindai jaringan publik. */
internal object NexusScanScope {
    fun parsePrivateCidr(value: String): Pair<Long, Int>? {
        val parts = value.split('/')
        if (parts.size != 2) return null
        val ip = ipv4ToLong(parts[0]) ?: return null
        val prefix = parts[1].toIntOrNull() ?: return null
        if (prefix !in 24..30 || !isPrivateIpv4(parts[0])) return null
        val mask = (0xFFFF_FFFFL shl (32 - prefix)) and 0xFFFF_FFFFL
        return (ip and mask) to prefix
    }

    fun isPrivateIpv4(value: String): Boolean {
        val n = ipv4ToLong(value) ?: return false
        val a = (n shr 24).toInt()
        val b = ((n shr 16) and 255).toInt()
        return a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168)
    }

    fun ipv4ToLong(value: String): Long? {
        val octets = value.split('.').map { it.toIntOrNull() }
        if (octets.size != 4 || octets.any { it == null || it !in 0..255 }) return null
        return octets.fold(0L) { acc, octet -> (acc shl 8) or octet!!.toLong() }
    }

    fun formatIpv4(value: Long): String = listOf(24, 16, 8, 0)
        .joinToString(".") { ((value shr it) and 255).toString() }
}

class NexusScanner(private val reports: NexusReportStore) {
    private val commonPorts = listOf(22, 53, 80, 443, 445, 8080, 8443)

    fun execute(args: List<String>): String = when (args.firstOrNull()?.lowercase()) {
        null, "help" -> help()
        "discover" -> discover(args.getOrNull(1))
        "ports" -> inspectCommonPorts(args.getOrNull(1))
        else -> "Sub-perintah tidak dikenal: ${args.first()}\n\n${help()}"
    }

    private fun discover(cidr: String?): String {
        if (cidr == null) return "Penggunaan: nexus-scan discover <subnet-privat-IPv4/prefix>"
        val range = NexusScanScope.parsePrivateCidr(cidr) ?: return "Subnet tidak valid atau tidak diizinkan. Gunakan subnet privat /24 sampai /30, misalnya 192.168.1.0/24."
        val (network, prefix) = range
        val hostCount = (1 shl (32 - prefix)) - 2
        val executor = Executors.newFixedThreadPool(16)
        return try {
            val tasks = (1..hostCount).map { offset -> Callable {
                val address = NexusScanScope.formatIpv4(network + offset)
                runCatching {
                    val host = InetAddress.getByAddress(address.split(".").map { it.toInt().toByte() }.toByteArray())
                    if (host.isReachable(450)) host.hostAddress else null
                }.getOrNull()
            } }
            val found = executor.invokeAll(tasks, 7, TimeUnit.SECONDS)
                .mapNotNull { future -> runCatching { future.get() }.getOrNull() }
                .distinct().sortedBy { NexusScanScope.ipv4ToLong(it) ?: Long.MAX_VALUE }
            val body = buildString {
                appendLine("NEXUS-SCANNER — private network discovery")
                appendLine("Subnet: $cidr")
                appendLine("Responding hosts: ${found.size}")
                if (found.isEmpty()) append("No responding hosts detected (ICMP/permission filtering may affect results).")
                else found.forEach { appendLine("[RESPONDING] $it") }
                append("\nScope: one private subnet, maximum 254 hosts; no service exploitation.")
            }
            val id = reports.save("scanner", "Network discovery $cidr", body)
            "$body\nReport ID: $id"
        } catch (e: Exception) {
            "Discovery gagal: ${e.message ?: e.javaClass.simpleName}"
        } finally {
            executor.shutdownNow()
        }
    }

    private fun inspectCommonPorts(host: String?): String {
        if (host == null || !NexusScanScope.isPrivateIpv4(host)) return "Penggunaan: nexus-scan ports <IPv4-privat>\nTarget harus berupa alamat IPv4 privat."
        val results = commonPorts.map { port ->
            val open = runCatching {
                Socket().use { socket -> socket.connect(InetSocketAddress(host, port), 450); true }
            }.getOrDefault(false)
            port to open
        }
        val body = buildString {
            appendLine("NEXUS-SCANNER — limited common-port check")
            appendLine("Target: $host")
            results.forEach { (port, open) -> appendLine("${port}/tcp ${if (open) "OPEN" else "NOT RESPONDING"}") }
            append("\nOnly a fixed list of common TCP ports was checked. This is not a vulnerability test.")
        }
        val id = reports.save("scanner", "Common ports $host", body)
        return "$body\nReport ID: $id"
    }

    private fun help() = """
NEXUS-SCANNER — local network inventory
  nexus-scan discover <private-CIDR>  Discovery satu subnet privat /24-/30
  nexus-scan ports <private-IPv4>     Cek 7 port TCP umum pada satu host privat
Batas: tidak menerima target publik, tidak melakukan exploit/brute force, dan discovery dibatasi maksimal 254 host.
Gunakan hanya pada jaringan yang kamu miliki atau mendapat izin.
""".trimIndent()
}
