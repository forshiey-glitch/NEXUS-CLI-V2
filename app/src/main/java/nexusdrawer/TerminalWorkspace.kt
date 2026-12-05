package com.nexus.cli.nexusdrawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.cli.LineType
import com.nexus.cli.TerminalLine

/** Terminal satu halaman penuh: output mengambil ruang utama, input selalu berada di bawah. */
@Composable
fun TerminalWorkspace(
    lines: List<TerminalLine>,
    prompt: String,
    awaitingSecret: Boolean,
    onSubmit: (String) -> Unit,
    onBack: () -> Unit,
    fullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    var command by remember { mutableStateOf("") }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // Keluaran NEXUS-NET dikelola di halaman jaringan, bukan dicampur ke terminal.
    // Batasi tampilan ke 1.000 baris terakhir agar output panjang tidak membuat UI berat.
    val terminalLines = lines.asSequence().filterNot { line ->
        val value = line.text.lowercase()
        value.contains("nexus-net") || value.contains("[wifi]") || value.contains("[network]") || value.contains("nexus net") || value.contains("[voice]") || value.contains("[voice~]")
    }.toList().takeLast(600)
    LaunchedEffect(terminalLines.size, terminalLines.lastOrNull()) {
        if (terminalLines.isNotEmpty()) listState.scrollToItem(terminalLines.lastIndex)
    }

    Column(
        Modifier.fillMaxSize().background(scheme.background)
            .padding(if (fullscreen) 0.dp else 18.dp)
    ) {
        if (!fullscreen) {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("TERMINAL", color = scheme.onBackground, fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text("NEXUS LOCAL SHELL", color = scheme.onSurfaceVariant, fontSize = 9.sp, letterSpacing = 1.1.sp)
                }
                TextButton(onClick = onToggleFullscreen) { Text("FULLSCREEN") }
                TextButton(onClick = onBack) { Text("KEMBALI") }
            }
        } else {
            Row(Modifier.fillMaxWidth().height(30.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onToggleFullscreen, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("EXIT FULLSCREEN", fontSize = 9.sp) }
                TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("CLOSE", fontSize = 9.sp) }
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth()
                .background(scheme.surface, if (fullscreen) RoundedCornerShape(0.dp) else RoundedCornerShape(16.dp))
                .border(if (fullscreen) 0.dp else 1.dp, scheme.outline.copy(alpha = .35f), if (fullscreen) RoundedCornerShape(0.dp) else RoundedCornerShape(16.dp))
                .padding(if (fullscreen) 12.dp else 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                Box(Modifier.size(7.dp).background(scheme.primary, CircleShape))
                Text("  SESSION OUTPUT", color = scheme.onSurfaceVariant, fontSize = 9.sp, letterSpacing = 1.1.sp)
                Spacer(Modifier.weight(1f))
                Text("${terminalLines.size} lines", color = scheme.onSurfaceVariant, fontSize = 9.sp)
            }
            HorizontalDivider(color = scheme.outline.copy(alpha = .35f))
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 9.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                itemsIndexed(terminalLines, key = { index, line -> "${index}_${line.type}_${line.text.hashCode()}" }) { _, line ->
                    val color = when (line.type) {
                        LineType.INPUT -> scheme.primary
                        LineType.ERROR -> scheme.error
                        LineType.SYSTEM -> scheme.tertiary
                        LineType.OUTPUT -> scheme.onSurface
                    }
                    Text(line.text, color = color, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(
            Modifier.fillMaxWidth().background(scheme.surfaceVariant, RoundedCornerShape(if (fullscreen) 0.dp else 14.dp))
                .border(if (fullscreen) 0.dp else 1.dp, scheme.outline.copy(alpha = .35f), RoundedCornerShape(if (fullscreen) 0.dp else 14.dp)).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(prompt, color = scheme.primary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                BasicTextField(
                    value = command,
                    onValueChange = { command = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                    textStyle = TextStyle(color = scheme.onSurface, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    singleLine = true,
                    visualTransformation = if (awaitingSecret) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (command.isNotBlank()) { onSubmit(command); command = "" }
                    })
                )
            }
            Spacer(Modifier.width(10.dp))
            Button(onClick = { if (command.isNotBlank()) { onSubmit(command); command = "" } }) {
                Text(if (awaitingSecret) "KIRIM" else "JALANKAN", fontSize = 10.sp)
            }
        }
    }
}
