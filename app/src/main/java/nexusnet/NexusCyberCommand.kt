package com.nexus.cli.nexusnet

import android.content.Context
import com.nexus.cli.nexusnet.analyzer.NexusAnalyzer
import com.nexus.cli.nexusnet.auditor.NexusAuditor
import com.nexus.cli.nexusnet.report.NexusReportStore
import com.nexus.cli.nexusnet.scanner.NexusScanner
import com.nexus.cli.nexusnet.web.NexusWebInspector

/** Facade untuk lima modul cybersecurity tambahan. */
class NexusCyberCommand(context: Context) {
    private val reports = NexusReportStore(context.applicationContext)
    private val scanner = NexusScanner(reports)
    private val analyzer = NexusAnalyzer(context.applicationContext, reports)
    private val web = NexusWebInspector(reports)
    private val auditor = NexusAuditor(context.applicationContext, reports, web)

    fun execute(command: String, args: List<String>): String = when (command) {
        "nexus-scan" -> scanner.execute(args)
        "nexus-analyze" -> analyzer.execute(args)
        "nexus-web" -> web.execute(args)
        "nexus-audit" -> auditor.execute(args)
        "nexus-report" -> reports.execute(args)
        else -> help()
    }

    fun help() = """
NEXUS CYBERSECURITY TOOLKIT
  nexus-scan <discover|ports|help>       Inventarisasi jaringan privat
  nexus-analyze <traffic|pcap|help>      Statistik trafik dan PCAP offline
  nexus-web <inspect|help>               Passive HTTP inspection
  nexus-audit <local|url|help>           Pemeriksaan konfigurasi defensif
  nexus-report <list|latest|show|export>  Laporan lokal

Semua pemindaian aktif dibatasi ke alamat privat dan scope kecil. Gunakan hanya pada aset yang kamu miliki atau mendapat izin.
""".trimIndent()
}
