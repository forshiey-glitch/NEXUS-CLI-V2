package com.nexus.cli.nexusnet.analyzer

import android.content.Context
import android.net.TrafficStats
import com.nexus.cli.nexusnet.report.NexusReportStore
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Analisis statistik trafik perangkat dan ringkasan PCAP offline di storage privat aplikasi. */
class NexusAnalyzer(context: Context, private val reports: NexusReportStore) {
    private val app = context.applicationContext

    fun execute(args: List<String>): String = when (args.firstOrNull()?.lowercase()) {
        null, "help" -> help()
        "traffic" -> traffic()
        "pcap" -> pcap(args.getOrNull(1))
        else -> "Sub-perintah tidak dikenal: ${args.first()}\n\n${help()}"
    }

    private fun traffic(): String {
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        val body = buildString {
            appendLine("NEXUS-ANALYZER — device traffic counters")
            appendLine("Received: ${formatBytes(rx)}")
            appendLine("Transmitted: ${formatBytes(tx)}")
            appendLine("Mobile received: ${formatBytes(TrafficStats.getMobileRxBytes())}")
            append("Mobile transmitted: ${formatBytes(TrafficStats.getMobileTxBytes())}")
            append("\nNote: cumulative OS counters; not packet contents and not per-application attribution.")
        }
        val id = reports.save("analyzer", "Device traffic counters", body)
        return "$body\nReport ID: $id"
    }

    private fun pcap(name: String?): String {
        if (name.isNullOrBlank() || name.contains('/') || name.contains('\\') || name == "." || name == "..") {
            return "Penggunaan: nexus-analyze pcap <nama-file>\nLetakkan file PCAP di files/nexus-pcap/ dalam storage privat aplikasi."
        }
        val dir = File(app.filesDir, "nexus-pcap").apply { mkdirs() }
        val file = File(dir, name).canonicalFile
        if (!file.toPath().startsWith(dir.canonicalFile.toPath()) || !file.isFile) return "File PCAP tidak ditemukan di direktori privat aplikasi."
        if (file.length() > 64L * 1024 * 1024) return "Batas ukuran PCAP adalah 64 MiB."
        return try {
            val summary = parseClassicPcap(file)
            val body = """NEXUS-ANALYZER — offline PCAP summary
File: ${file.name}
Packets: ${summary.total}
IPv4: ${summary.ipv4}
TCP: ${summary.tcp}
UDP: ${summary.udp}
ICMP: ${summary.icmp}
Other / non-IPv4: ${summary.other}

Only packet counts are parsed; payloads and credentials are never displayed."""
            val id = reports.save("analyzer", "PCAP summary ${file.name}", body)
            "$body\nReport ID: $id"
        } catch (e: Exception) {
            "PCAP tidak dapat dibaca: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private data class PcapSummary(val total: Long, val ipv4: Long, val tcp: Long, val udp: Long, val icmp: Long, val other: Long)

    private fun parseClassicPcap(file: File): PcapSummary {
        DataInputStream(FileInputStream(file)).use { input ->
            val header = ByteArray(24)
            input.readFully(header)
            val magic = header.take(4).map { it.toInt() and 255 }
            val order = when (magic) {
                listOf(0xd4, 0xc3, 0xb2, 0xa1), listOf(0x4d, 0x3c, 0xb2, 0xa1) -> ByteOrder.LITTLE_ENDIAN
                listOf(0xa1, 0xb2, 0xc3, 0xd4), listOf(0xa1, 0xb2, 0x3c, 0x4d) -> ByteOrder.BIG_ENDIAN
                else -> error("Format classic PCAP tidak dikenali (PCAP-NG belum didukung).")
            }
            val linkType = ByteBuffer.wrap(header, 20, 4).order(order).int
            require(linkType == 1) { "Hanya Ethernet link type yang didukung." }
            var total = 0L; var ipv4 = 0L; var tcp = 0L; var udp = 0L; var icmp = 0L; var other = 0L
            val packetHeader = ByteArray(16)
            while (true) {
                val first = input.read()
                if (first < 0) break
                packetHeader[0] = first.toByte()
                input.readFully(packetHeader, 1, 15)
                val packet = ByteBuffer.wrap(packetHeader).order(order)
                packet.int; packet.int
                val captured = packet.int
                packet.int
                require(captured in 0..1_048_576) { "Ukuran paket tidak valid atau terlalu besar." }
                val frame = ByteArray(captured)
                input.readFully(frame)
                total++
                if (frame.size >= 34 && (frame[12].toInt() and 255) == 0x08 && (frame[13].toInt() and 255) == 0x00 && ((frame[14].toInt() and 0xF0) ushr 4) == 4) {
                    ipv4++
                    when (frame[23].toInt() and 255) { 6 -> tcp++; 17 -> udp++; 1 -> icmp++; else -> other++ }
                } else other++
                require(total <= 2_000_000) { "Batas 2 juta paket tercapai." }
            }
            return PcapSummary(total, ipv4, tcp, udp, icmp, other)
        }
    }

    private fun formatBytes(bytes: Long): String = if (bytes < 0) "unavailable" else when {
        bytes >= 1L shl 30 -> "%.2f GiB".format(bytes.toDouble() / (1L shl 30))
        bytes >= 1L shl 20 -> "%.2f MiB".format(bytes.toDouble() / (1L shl 20))
        bytes >= 1L shl 10 -> "%.2f KiB".format(bytes.toDouble() / (1L shl 10))
        else -> "$bytes B"
    }

    private fun help() = """
NEXUS-ANALYZER — traffic statistics and offline PCAP
  nexus-analyze traffic             Statistik byte trafik perangkat
  nexus-analyze pcap <nama-file>    Ringkasan jumlah paket PCAP klasik offline
PCAP: simpan file di files/nexus-pcap/ pada direktori privat aplikasi. Payload tidak ditampilkan.
""".trimIndent()
}
