package com.nexus.cli.core

import com.nexus.cli.LineType
import com.nexus.cli.ShellResult
import com.nexus.cli.VirtualFS

/**
 * Runs a small, line-oriented NEXUS command script.
 * It is intentionally not a general-purpose OS shell or Kotlin/Python interpreter.
 * Only explicitly allowlisted, low-risk NEXUS commands can be called by downloaded scripts.
 */
class ScriptRunner {
    suspend fun run(
        fs: VirtualFS,
        requestedPath: String,
        executeLine: suspend (String) -> ShellResult
    ): ShellResult {
        val path = resolveScriptPath(requestedPath)
        val source = fs.read(path) ?: return ShellResult.error("script: file tidak ditemukan: $path")
        if (source.length > MAX_SCRIPT_CHARS) return ShellResult.error("script: ukuran melebihi batas 64 KiB.")

        val lines = source.lines()
        if (lines.size > MAX_SCRIPT_LINES) return ShellResult.error("script: jumlah baris melebihi batas $MAX_SCRIPT_LINES.")

        val output = mutableListOf<com.nexus.cli.TerminalLine>()
        for ((index, raw) in lines.withIndex()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val validation = validateLine(line)
            if (validation != null) {
                output += com.nexus.cli.TerminalLine("script:${index + 1}: $validation", LineType.ERROR)
                return ShellResult(lines = output)
            }
            val result = try {
                executeLine(line)
            } catch (error: Exception) {
                ShellResult.error(error.message ?: error.javaClass.simpleName)
            }
            output += result.lines
            if (result.exit || result.lines.any { it.type == LineType.ERROR }) return ShellResult(lines = output.take(MAX_OUTPUT_LINES))
            if (output.size >= MAX_OUTPUT_LINES) {
                output += com.nexus.cli.TerminalLine("script: output dipotong pada $MAX_OUTPUT_LINES baris.", LineType.SYSTEM)
                break
            }
        }
        if (output.isEmpty()) output += com.nexus.cli.TerminalLine("script: selesai (tidak ada output).", LineType.SYSTEM)
        return ShellResult(lines = output.take(MAX_OUTPUT_LINES))
    }

    private fun resolveScriptPath(input: String): String {
        val clean = input.trim().removeSurrounding("\"").removeSurrounding("'")
        require(clean.isNotBlank()) { "usage: nexus script run <nama_file>" }
        require(!clean.contains("..")) { "path traversal tidak diizinkan." }
        val resolved = if (clean.startsWith("/")) clean else "${GithubFetcher.SCRIPT_DIRECTORY}/$clean"
        require(resolved.startsWith("${GithubFetcher.SCRIPT_DIRECTORY}/")) {
            "script hanya boleh dijalankan dari ${GithubFetcher.SCRIPT_DIRECTORY}."
        }
        return resolved
    }

    private fun validateLine(line: String): String? {
        if (line.length > MAX_LINE_CHARS) return "baris terlalu panjang."
        if (line.any { it == ';' || it == '|' || it == '>' || it == '<' || it == '`' || it == '$' }) {
            return "operator shell, ekspansi, dan chaining tidak diizinkan dalam script."
        }
        if (line.contains("&&") || line.contains("||") || line.contains("\\")) {
            return "operator atau escape tidak diizinkan dalam script."
        }
        val tokens = line.split(Regex("\\s+")).filter { it.isNotBlank() }
        val command = tokens.firstOrNull()?.lowercase() ?: return null
        val allowed = setOf("help", "time", "date", "ls", "cd", "pwd", "echo", "cat", "neofetch", "weather", "theme", "apps", "git")
        if (command !in allowed) return "perintah '$command' tidak diizinkan dari script."
        if (command == "git" && tokens.getOrNull(1)?.lowercase() !in setOf("help", "list")) {
            return "script hanya boleh menjalankan 'git list' atau 'git help'."
        }
        if (command == "theme" && tokens.size != 2) return "format theme <nama_tema>."
        return null
    }

    companion object {
        private const val MAX_SCRIPT_CHARS = 64 * 1024
        private const val MAX_SCRIPT_LINES = 200
        private const val MAX_LINE_CHARS = 300
        private const val MAX_OUTPUT_LINES = 300
    }
}
