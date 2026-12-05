package com.nexus.cli.nexusdrawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.cli.LineType
import com.nexus.cli.TerminalLine
import com.nexus.cli.nexusnet.LabUiState
import com.nexus.cli.nexusnet.NexusNetPresenter
import com.nexus.cli.nexusnet.WifiSnapshot
import com.nexus.cli.nexusnet.WifiTarget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * NEXUS-NET: daftar Wi-Fi sekitar muncul otomatis (dibaca terus di latar belakang, tanpa tombol scan),
 * ditambah aksi cepat dan konsol yang menjalankan semua perintah terminal.
 */
@Composable
fun NexusNetworkScreen(
    wifi: WifiSnapshot, lab: LabUiState, lines: List<TerminalLine>, prompt: String, awaitingSecret: Boolean,
    surface: Color, panel: Color, fg: Color, muted: Color, accent: Color,
    onCommand: (String) -> Unit, modifier: Modifier = Modifier
) {
    // Gunakan hasil yang timestamp-nya paling baru: snapshot Activity atau hasil foreground service.
    val networks = remember(wifi, lab.targets, lab.lastScanAt) {
        val labIsNewer = lab.lastScanAt > wifi.updatedAtMs
        (if (labIsNewer) lab.targets else wifi.networks).sortedByDescending { it.signalDbm }
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(
            Modifier.weight(1.15f).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(surface)
                .border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(22.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(if (networks.isEmpty()) muted else accent, CircleShape))
                Text("  WI-FI SEKITAR", color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.weight(1f))
                Text("${networks.size} jaringan · live", color = accent, fontSize = 10.sp)
            }
            if (networks.isEmpty()) {
                Text(wifi.note ?: "Mencari jaringan…", color = muted, fontSize = 12.sp)
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(networks, key = { it.bssid }) { t ->
                    val selected = lab.selected?.bssid == t.bssid
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent.copy(alpha = .16f) else panel)
                            .border(1.dp, if (selected) accent.copy(alpha = .6f) else Color.Transparent, RoundedCornerShape(14.dp))
                            .clickable { NexusNetPresenter.selectTarget(t) }.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SignalBars(t.signalDbm, accent, muted.copy(alpha = .3f), Modifier.size(22.dp, 18.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.ssid.ifBlank { "‹tersembunyi›" }, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${t.encryption} · CH ${t.channel} · ${t.signalDbm} dBm", color = muted, fontSize = 9.sp)
                        }
                        if (selected) Text("TARGET", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            val age = if (wifi.dataAgeSec >= 0) "data ${wifi.dataAgeSec} dtk lalu" else (wifi.note ?: "")
            Text(age, color = muted, fontSize = 9.sp)
        }

        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(surface)
                    .border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(22.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val target = lab.selected
                Text(target?.let { "TARGET: ${NexusNetPresenter.label(it)}" } ?: "PILIH JARINGAN DI KIRI", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val actions = buildList {
                    add("UJI JARINGAN" to listOf("nexus-diag interfaces", "nexus-diag ping 1.1.1.1", "nexus-diag dns example.com"))
                    if (target != null) add("SAMBUNGKAN" to listOf("nexus-net connect"))
                    add("PING" to listOf("nexus-diag ping 1.1.1.1"))
                    add("DNS" to listOf("nexus-diag dns example.com"))
                    add("INTERFACE" to listOf("nexus-diag interfaces"))
                    add("INVENTORI" to listOf("nexus-scan help"))
                    add("AUDIT" to listOf("nexus-audit help"))
                    add("WEB" to listOf("nexus-web help"))
                    add("ANALISIS" to listOf("nexus-analyze help"))
                    add("RIWAYAT" to listOf("nexus-net db"))
                    add("LAPORAN" to listOf("nexus-report list"))
                    add("LOG" to listOf("nexus-net log"))
                }
                FlowChips(actions.map { it.first }, accent, panel, fg) { index -> actions[index].second.forEach(onCommand) }
            }
            Console(lines, prompt, awaitingSecret, surface, fg, muted, accent, onCommand, Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowChips(labels: List<String>, accent: Color, panel: Color, fg: Color, onClick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { i, label ->
            Text(
                label, color = if (i == 0) Color.White else fg, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .6.sp,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(if (i == 0) Brush.linearGradient(listOf(accent, accent.copy(alpha = .6f))) else Brush.linearGradient(listOf(panel, panel)))
                    .clickable { onClick(i) }.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun Console(
    lines: List<TerminalLine>, prompt: String, awaitingSecret: Boolean, surface: Color, fg: Color, muted: Color, accent: Color,
    onCommand: (String) -> Unit, modifier: Modifier
) {
    var text by remember { mutableStateOf("") }
    val state = rememberLazyListState()
    val tail = lines.takeLast(80)
    LaunchedEffect(tail.size, tail.lastOrNull()) { if (tail.isNotEmpty()) state.scrollToItem(tail.lastIndex) }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(surface).border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(22.dp)).padding(12.dp)) {
        LazyColumn(Modifier.weight(1f), state = state, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            items(tail.size) { i ->
                val l = tail[i]
                val c = when (l.type) { LineType.INPUT -> Color(0xFF8CC8FF); LineType.ERROR -> Color(0xFFFF8585); LineType.SYSTEM -> Color(0xFF9BD6B1); LineType.OUTPUT -> Color(0xFFD6DEE8) }
                Text(l.text, color = c, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("›", color = accent, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
            BasicTextField(
                text, { text = it }, Modifier.weight(1f).padding(start = 8.dp), singleLine = true,
                textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                visualTransformation = if (awaitingSecret) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (text.isNotBlank()) { onCommand(text); text = "" } }),
                decorationBox = { inner -> Box { if (text.isEmpty()) Text(if (awaitingSecret) "kata sandi Wi-Fi…" else "perintah apa pun (help, nexus-net …)", color = muted, fontSize = 11.sp); inner() } }
            )
        }
    }
}
