package com.nexus.cli

import android.content.Context
import com.nexus.cli.nexusdrawer.NexusDrawerViewModel
import com.nexus.cli.core.GithubFetcher
import com.nexus.cli.core.NexusGitHubManager
import com.nexus.cli.core.ScriptRunner
import com.nexus.cli.nexusnet.NexusNetCommand
import com.nexus.cli.nexusnet.NexusDiagCommand
import com.nexus.cli.nexusnet.NexusSecurityCommand
import com.nexus.cli.nexusnet.NexusCyberCommand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Jembatan antar komponen. MainActivity mengisi terminalPrinter, terminalClearer, dan micToggle.
 */
object NexusBus {
    @Volatile
    var terminalPrinter: ((String) -> Unit)? = null

    @Volatile
    var terminalClearer: (() -> Unit)? = null

    @Volatile
    var micToggle: ((Boolean) -> Unit)? = null

    fun print(text: String) {
        terminalPrinter?.invoke(text)
    }

    fun clear() {
        terminalClearer?.invoke()
    }
}

class ShellEngine(
    context: Context,
    private val registry: CommandRegistry,
    private val shellContext: ShellContext,
    cpuProvider: () -> Float,
    /** Opsional: ringkasan hasil perintah dikirim ke balon dialog Nexus Drawer. Output terminal tidak berubah. */
    private val presence: NexusDrawerViewModel? = null
) {

    private val appContext = context.applicationContext
    private val sensorCommand = SensorCommand(appContext)
    private val chartCommand = ChartCommand(cpuProvider)
    private val githubManager = NexusGitHubManager(appContext)
    private val githubFetcher = GithubFetcher()
    private val scriptRunner = ScriptRunner()

    /** Modul Wi-Fi lab (legal, tanpa cracking). MainActivity mengisi onNeedLocationPermission. */
    val nexusNet = NexusNetCommand(appContext)
    /** Diagnostik jaringan satu-target; tidak melakukan scanning rentang atau eksploitasi. */
    private val nexusDiag = NexusDiagCommand()
    /** Toolkit pemeriksaan keamanan defensif: HTTP headers, TLS, hash, dan subnet. */
    private val nexusSecurity = NexusSecurityCommand()
    /** Lima modul cybersecurity tambahan: scanner, analyzer, web, auditor, report. */
    private val nexusCyber = NexusCyberCommand(appContext)

    /** True saat terminal menunggu password Wi-Fi: echo harus disamarkan, baris tidak boleh di-parse. */
    val isAwaitingSecret: Boolean get() = nexusNet.isAwaitingPassword

    /** Harus dipanggil dari main thread (sensor, chart, dan media memakai main thread). */
    suspend fun execute(rawLine: String): ShellResult {
        val secret = nexusNet.isAwaitingPassword
        // Password tidak pernah dikirim ke drawer.
        val shown = if (secret) null else rawLine.trim().ifEmpty { null }
        val report = secret || shown != null

        if (report) presence?.onCommandStart(shown)
        val result = try {
            executeInternal(rawLine)
        } catch (e: Exception) {
            if (report) presence?.onCommandResult("shell: ${e.message ?: e.javaClass.simpleName}".toBubble(), true)
            throw e
        }
        if (report) {
            val (text, isError) = summarize(shown.orEmpty(), result, secret)
            presence?.onCommandResult(text, isError)
        }
        return result
    }

    private suspend fun executeInternal(rawLine: String): ShellResult {
        // Baris password langsung ke NexusNetCommand: tanpa trim/tokenize/alias/pipe/redirect.
        if (nexusNet.isAwaitingPassword) return nexusNetSecretInput(rawLine)

        val line = rawLine.trim()
        if (line.isEmpty()) return ShellResult()

        // Redirect: ">" (timpa) atau ">>" (tambah)
        var commandPart = line
        var redirectTarget: String? = null
        var append = false
        val redirectIdx = line.lastIndexOf('>')
        if (redirectIdx >= 0) {
            append = redirectIdx > 0 && line[redirectIdx - 1] == '>'
            redirectTarget = line.substring(redirectIdx + 1).trim()
            commandPart = line.substring(0, if (append) redirectIdx - 1 else redirectIdx).trim()
            if (redirectTarget.isEmpty()) {
                return ShellResult.error("shell: syntax error, target redirect kosong")
            }
        }

        // Pipe: "a | b | c"
        val segments = commandPart.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        if (segments.isEmpty()) return ShellResult.error("shell: syntax error")

        val allowAsync = segments.size == 1 && redirectTarget == null
        var stdin: String? = null
        var last = ShellResult()

        for (segment in segments) {
            last = runSegment(segment, stdin, allowAsync)
            val hasError = last.lines.any { it.type == LineType.ERROR }
            if (hasError || last.exit) return last
            stdin = last.lines.joinToString("\n") { it.text }
        }

        if (redirectTarget != null) {
            return try {
                shellContext.fs.write(redirectTarget, stdin.orEmpty(), append)
                ShellResult()
            } catch (e: Exception) {
                ShellResult.error("shell: gagal menulis ke $redirectTarget: ${e.message}")
            }
        }
        return last
    }

    /** Ringkasan singkat untuk balon dialog. Mengembalikan (teks, isError). */
    private fun summarize(command: String, result: ShellResult, secret: Boolean): Pair<String, Boolean> {
        val hasError = result.lines.any { it.type == LineType.ERROR }
        if (secret) {
            return (if (hasError) "Gagal menyambung Wi-Fi." else "Perintah Wi-Fi sudah diproses.") to hasError
        }
        result.lines.firstOrNull { it.type == LineType.ERROR }?.let { return it.text.toBubble() to true }
        if (result.exit) return "Sampai jumpa!" to false
        val real = result.lines.filter { it.text.isNotBlank() }
        if (real.isEmpty()) {
            return (if (result.clear) "Terminal dibersihkan." else "Perintah \"${command.take(30)}\" dijalankan.") to false
        }
        val head = real.first().text.toBubble()
        return (if (real.size > 1) "$head (+${real.size - 1} baris lagi)" else head) to false
    }

    private fun String.toBubble(max: Int = 90): String {
        val t = trim().replace(Regex("\\s+"), " ")
        return if (t.length > max) t.take(max - 1) + "…" else t
    }

    private suspend fun runSegment(segment: String, stdin: String?, allowAsync: Boolean): ShellResult {
        val tokens = expandAlias(segment).split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return ShellResult()
        val name = tokens.first()
        val cmd = name.lowercase(Locale.ROOT)
        val args = tokens.drop(1)

        // Filter pipe
        if (stdin != null) {
            when (cmd) {
                "grep" -> {
                    val needle = args.firstOrNull().orEmpty()
                    return ShellResult.out(stdin.lines().filter { it.contains(needle, ignoreCase = true) })
                }
                "head" -> {
                    val n = args.firstOrNull()?.toIntOrNull() ?: 10
                    return ShellResult.out(stdin.lines().take(n))
                }
                "tail" -> {
                    val n = args.firstOrNull()?.toIntOrNull() ?: 10
                    return ShellResult.out(stdin.lines().takeLast(n))
                }
                "wc" -> {
                    val lines = stdin.lines()
                    val words = stdin.split(Regex("\\s+")).count { it.isNotEmpty() }
                    return ShellResult.out("${lines.size} lines, $words words")
                }
            }
        }

        return when (cmd) {
            "sensor" -> {
                if (!allowAsync) return asyncNotPipeable("sensor")
                sensorCommand.execute(args) { NexusBus.print(it) }
                ShellResult()
            }
            "chart" -> {
                if (!allowAsync) return asyncNotPipeable("chart")
                chartCommand.execute(args) { NexusBus.print(it) }
                ShellResult()
            }
            "voice-on" -> toggleVoice(true)
            "voice-off" -> toggleVoice(false)
            "media" -> mediaCommand(args)
            "nexus-diag" -> nexusDiagCommand(args)
            "nexus-sec" -> nexusSecurityCommand(args)
            "nexus-scan", "nexus-analyze", "nexus-web", "nexus-audit", "nexus-report" -> nexusCyberCommand(cmd, args)
            "git" -> githubCommand(args)
            "fetch" -> fetchGitHubFile(args)
            "nexus-net" -> nexusNetCommand(args)
            "nexus" -> nexusCommand(args)
            else -> runRegistry(cmd, args)
        }
    }


    /** Download one raw text file directly into VirtualFS. */
    private suspend fun fetchGitHubFile(args: List<String>): ShellResult {
        val url = args.firstOrNull() ?: return ShellResult.error("usage: fetch <github-raw-url>")
        return try {
            val result = withContext(Dispatchers.IO) { githubFetcher.fetch(url, shellContext.fs) }
            ShellResult.out("[github] tersimpan: ${result.path}", "[github] ${result.bytes} bytes")
        } catch (error: Exception) {
            ShellResult.error("fetch: ${error.message ?: "gagal mengunduh file"}")
        }
    }

    /** `nexus script run <file>` executes a bounded allowlisted NEXUS command script. */
    private suspend fun nexusCommand(args: List<String>): ShellResult {
        if (args.firstOrNull()?.lowercase(Locale.ROOT) != "script" || args.getOrNull(1)?.lowercase(Locale.ROOT) != "run") {
            return ShellResult.error("usage: nexus script run <nama_file>")
        }
        val file = args.getOrNull(2) ?: return ShellResult.error("usage: nexus script run <nama_file>")
        if (args.size > 3) return ShellResult.error("nexus script run: gunakan satu nama file.")
        return try {
            scriptRunner.run(shellContext.fs, file) { line: String -> executeScriptLine(line) }
        } catch (error: Exception) {
            ShellResult.error("script: ${error.message ?: "gagal menjalankan script"}")
        }
    }

    /** Executes only the script allowlist, bypassing aliases, pipes, redirects and special routers. */
    private suspend fun executeScriptLine(line: String): ShellResult {
        val tokens = line.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val command = tokens.firstOrNull()?.lowercase(Locale.ROOT) ?: return ShellResult()
        val args = tokens.drop(1)
        return when (command) {
            "git" -> {
                if (args.firstOrNull()?.lowercase(Locale.ROOT) !in setOf("help", "list")) {
                    ShellResult.error("script: hanya 'git list' dan 'git help' yang diizinkan.")
                } else githubCommand(args)
            }
            else -> runRegistry(command, args)
        }
    }

    /** Download arsip repository publik GitHub ke penyimpanan privat aplikasi; tidak mengeksekusi source code. */
    private suspend fun githubCommand(args: List<String>): ShellResult {
        val output = withContext(Dispatchers.IO) { githubManager.execute(args) }
        return ShellResult.out(output.lines())
    }

    /** Router lima modul cybersecurity tambahan; seluruh I/O berjalan di dispatcher IO. */
    private suspend fun nexusCyberCommand(command: String, args: List<String>): ShellResult {
        val text = withContext(Dispatchers.IO) { nexusCyber.execute(command, args) }
        return ShellResult.out(text.lines())
    }

    /** `nexus-sec` menjalankan pemeriksaan keamanan defensif pada satu URL/host atau input lokal. */
    private suspend fun nexusSecurityCommand(args: List<String>): ShellResult {
        val text = withContext(Dispatchers.IO) { nexusSecurity.execute(args) }
        return ShellResult.out(text.lines())
    }

    /** `nexus-diag` menjalankan pemeriksaan diagnostik jaringan satu-target. */
    private suspend fun nexusDiagCommand(args: List<String>): ShellResult {
        val text = withContext(Dispatchers.IO) { nexusDiag.execute(args) }
        return ShellResult.out(text.lines())
    }

    /** `nexus-net <scan|stop|select|connect|db|log|help>` -> NexusNetCommand. */
    private suspend fun nexusNetCommand(args: List<String>): ShellResult {
        if (args.firstOrNull()?.lowercase(Locale.ROOT) == "pull") {
            return fetchGitHubFile(args.drop(1))
        }
        val text = withContext(Dispatchers.Default) { nexusNet.execute(args) }
        return ShellResult.out(text.lines())
    }

    private suspend fun nexusNetSecretInput(raw: String): ShellResult {
        val text = withContext(Dispatchers.Default) {
            nexusNet.handleInput(raw.trimEnd('\r', '\n'))
        }
        return ShellResult.out(text.lines())
    }

    private suspend fun runRegistry(cmd: String, args: List<String>): ShellResult {
        val command = registry.find(cmd)
            ?: return ShellResult.error("$cmd: command not found (ketik 'help')")
        val result = withContext(Dispatchers.Default) { command.run(shellContext, args) }
        if (cmd != "help") return result
        return result.copy(lines = result.lines + EXTRA_HELP.map { TerminalLine(it, LineType.OUTPUT) })
    }

    private fun expandAlias(segment: String): String {
        val first = segment.substringBefore(' ')
        val value = shellContext.fs.aliasOf(first) ?: return segment
        return value + segment.removePrefix(first)
    }

    private fun asyncNotPipeable(name: String): ShellResult =
        ShellResult.error("$name: perintah ini tidak bisa dipakai dengan pipe/redirect.")

    private fun toggleVoice(enable: Boolean): ShellResult {
        val toggle = NexusBus.micToggle
            ?: return ShellResult.error("[voice] UI belum siap, coba lagi.")
        toggle(enable)
        return ShellResult()
    }

    private fun mediaCommand(args: List<String>): ShellResult {
        MediaRepository.attach(appContext)
        val sub = args.firstOrNull()?.lowercase(Locale.ROOT)
        when (sub) {
            "skip", "next" -> MediaRepository.next()
            "prev", "previous", "back" -> MediaRepository.previous()
            "play" -> MediaRepository.play()
            "pause" -> MediaRepository.pause()
            "toggle", "playpause" -> MediaRepository.playPause()
            else -> return ShellResult.error("usage: media <skip|prev|play|pause|toggle>")
        }
        return ShellResult.out("[media] $sub")
    }

    fun close() {
        sensorCommand.stop()
        chartCommand.close()
    }

    private companion object {
        val EXTRA_HELP = listOf(
            "  sensor <list|light|accel|stop>  Baca sensor perangkat",
            "  chart cpu        Grafik batang CPU (10 data terakhir)",
            "  voice-on         Aktifkan mikrofon (Hey Nexus)",
            "  voice-off        Matikan mikrofon",
            "  media <skip|prev|play|pause|toggle>  Kontrol media",
            "  nexus-net <scan|stop|select|connect|db|log|help>  Wi-Fi Lab",
            "  nexus-diag <interfaces|dns|ping|tcp|help>  Diagnostik jaringan",
            "  nexus-sec <headers|tls|sha256|subnet|help>  Security toolkit",
            "  nexus-scan <discover|ports|help>             Network inventory",
            "  nexus-analyze <traffic|pcap|help>            Traffic analysis",
            "  nexus-web <inspect|help>                     Passive web inspection",
            "  nexus-audit <local|url|help>                 Security assessment",
            "  nexus-report <list|latest|show|export>      Report manager",
            "  theme <cyberpunk|debian|matrix|light>       Tema global aplikasi",
            "  nexus-net pull <raw-url> / fetch <url>     Unduh file ke /nexus/scripts/",
            "  nexus script run <file>                    Jalankan script NEXUS terbatas",
            "  Pipe: cmd | grep|head|tail|wc   Redirect: cmd > file, cmd >> file"
        )
    }
}