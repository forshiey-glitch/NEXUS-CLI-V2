package com.nexus.cli.nexusdrawer

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.cli.LineType
import com.nexus.cli.MediaRepository
import com.nexus.cli.NexusAppearance
import com.nexus.cli.TerminalLine
import com.nexus.cli.core.ThemeManager
import com.nexus.cli.nexusnet.NexusNetPresenter
import com.nexus.cli.nexusnet.WifiTarget
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class WorkspacePage(val label: String, val mark: String) {
    HOME("Home", "⌂"), TERMINAL("Terminal", ">_"), ASSISTANT("Assistant", "✳"),
    NETWORK("NEXUS-NET", "⌁"), ACCOUNT("Account", "◎"), SETTINGS("Settings", "⚙")
}

@Composable
fun NexusWorkspace(
    theme: ThemeManager.ThemeConfig,
    accentIndex: Int,
    onAccentChange: (Int) -> Unit,
    onThemeChange: (String) -> Unit,
    onMicClick: () -> Unit,
    onCommand: (String) -> Unit,
    onAccountAuth: (String, String, Boolean) -> Unit,
    onAccountAttach: () -> Unit,
    onAccountLogout: () -> Unit,
    accountEmail: String?,
    cloudAvailable: Boolean,
    lines: List<TerminalLine>,
    prompt: String,
    awaitingSecret: Boolean,
    assistantState: NexusPresenceState,
    assistantAmplitude: Float,
    assistantStatus: String,
    assistantMessage: String,
    micActive: Boolean,
    onOpenSystemSettings: () -> Unit,
    glassEnabled: Boolean,
    onGlassChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var page by remember { mutableStateOf(WorkspacePage.HOME) }
    val bg = Color(theme.background)
    val panel = Color(theme.backgroundSecondary)
    val surface = Color(theme.surface)
    val fg = Color(theme.textPrimary)
    val muted = Color(theme.textSecondary)
    val accent = Color(NexusAppearance.accents.getOrElse(accentIndex) { theme.accent })
    val network by NexusNetPresenter.state.collectAsState()
    val media by MediaRepository.state.collectAsState()
    var now by remember { mutableStateOf(Date()) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var appQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000)
        }
    }
    LaunchedEffect(page) {
        if (page == WorkspacePage.HOME) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            @Suppress("DEPRECATION")
            installedApps = context.packageManager.queryIntentActivities(intent, 0)
                .map { it.loadLabel(context.packageManager).toString() to it.activityInfo.packageName }
                .filter { it.second != context.packageName }
                .distinctBy { it.second }
                .sortedBy { it.first.lowercase(Locale.getDefault()) }
        }
    }
    BackHandler(page != WorkspacePage.HOME) { page = WorkspacePage.HOME }

    Row(Modifier.fillMaxSize().background(bg).padding(18.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        // Narrow navigation rail leaves most landscape width for the active workspace.
        Column(
            Modifier.width(174.dp).fillMaxHeight().background(panel, RoundedCornerShape(22.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text("NEXUS", color = fg, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp, modifier = Modifier.padding(10.dp))
            Text("PERSONAL SYSTEM", color = muted, fontSize = 9.sp, letterSpacing = 1.3.sp, modifier = Modifier.padding(start = 10.dp, bottom = 10.dp))
            WorkspacePage.values().forEach { item ->
                val selected = page == item
                Row(
                    Modifier.fillMaxWidth().background(if (selected) accent.copy(alpha = .16f) else Color.Transparent, RoundedCornerShape(13.dp))
                        .clickable { page = item }.padding(horizontal = 11.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.mark, color = if (selected) accent else muted, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                    Text(item.label, color = if (selected) fg else muted, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("NEXUS-CLI V2", color = muted, fontSize = 9.sp, modifier = Modifier.padding(10.dp))
        }

        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(page.label.uppercase(Locale.ROOT), color = fg, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text("${SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID")).format(now)}  ·  ${SimpleDateFormat("HH:mm:ss", Locale.US).format(now)}", color = muted, fontSize = 10.sp)
                }
                Text("● SYSTEM READY", color = Color(0xFF82B99A), fontSize = 9.sp, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(14.dp))
            when (page) {
                WorkspacePage.HOME -> HomeScreen(
                    surface, panel, fg, muted, accent, now, installedApps, appQuery,
                    onQuery = { appQuery = it },
                    onLaunch = { pkg -> context.packageManager.getLaunchIntentForPackage(pkg)?.let { launchIntent -> context.startActivity(launchIntent) } },
                    onNavigate = { page = it },
                    mediaTitle = media.title, mediaArtist = media.artist, mediaPlaying = media.isPlaying,
                    assistantState = assistantState, assistantAmplitude = assistantAmplitude,
                    onMediaToggle = {
                        if (!media.hasAccess) {
                            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                        } else {
                            MediaRepository.onPlayPressed { pkg ->
                                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                                if (launch != null) { context.startActivity(launch); true } else false
                            }
                        }
                    }
                )
                WorkspacePage.TERMINAL -> TerminalWorkspace(
                    lines = lines, prompt = prompt, awaitingSecret = awaitingSecret,
                    onSubmit = onCommand, onBack = { page = WorkspacePage.HOME }
                )
                WorkspacePage.ASSISTANT -> AssistantScreen(surface, panel, fg, muted, accent, assistantState, assistantAmplitude, assistantStatus, assistantMessage, micActive, onMicClick)
                WorkspacePage.NETWORK -> NetworkScreen(surface, panel, fg, muted, accent, network.targets, network.scanning, network.scanStatus, network.connectStatus, network.selected, onCommand) { target ->
                    val index = network.targets.indexOfFirst { it.bssid == target.bssid } + 1
                    if (index > 0) onCommand("nexus-net select $index")
                }
                WorkspacePage.ACCOUNT -> AccountScreen(surface, panel, fg, muted, accent, cloudAvailable, accountEmail, email, password,
                    onEmail = { email = it }, onPassword = { password = it }, onAuth = { register -> onAccountAuth(email.trim(), password, register) },
                    onAttach = onAccountAttach, onLogout = onAccountLogout)
                WorkspacePage.SETTINGS -> SettingsScreen(surface, panel, fg, muted, accent, theme.name, accentIndex, glassEnabled, onThemeChange, onAccentChange, onGlassChange, onOpenSystemSettings)
            }
        }
    }
}

@Composable
private fun HomeScreen(
    surface: Color, panel: Color, fg: Color, muted: Color, accent: Color, now: Date,
    apps: List<Pair<String, String>>, query: String, onQuery: (String) -> Unit, onLaunch: (String) -> Unit,
    onNavigate: (WorkspacePage) -> Unit, mediaTitle: String, mediaArtist: String, mediaPlaying: Boolean,
    assistantState: NexusPresenceState, assistantAmplitude: Float, onMediaToggle: () -> Unit
) {
    val filtered = apps.filter { it.first.contains(query, true) || it.second.contains(query, true) }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1.05f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PanelCard(surface, Modifier.weight(1f)) {
                Text("GOOD ${if (java.time.LocalTime.now().hour < 12) "MORNING" else if (java.time.LocalTime.now().hour < 18) "AFTERNOON" else "EVENING"}", color = muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                Text(SimpleDateFormat("HH:mm", Locale.US).format(now), color = fg, fontSize = 48.sp, fontWeight = FontWeight.Light)
                Text("NEXUS siap menemanimu.", color = muted, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NexusRobot(state = assistantState, amplitude = assistantAmplitude, accentColor = accent, faceColor = panel, modifier = Modifier.size(92.dp))
                    Column(Modifier.weight(1f)) {
                        Text(when (assistantState) {
                            NexusPresenceState.LISTENING -> "Aku mendengarkan…"
                            NexusPresenceState.THINKING, NexusPresenceState.EXECUTING -> "Sedang memproses…"
                            NexusPresenceState.SPEAKING -> "Ini jawabanku!"
                            NexusPresenceState.ERROR -> "Ada yang perlu diperiksa."
                            else -> "Hai! Ada yang bisa kubantu?"
                        }, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Tekan Assistant untuk mulai bicara denganku.", color = muted, fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction("Terminal", ">_", accent) { onNavigate(WorkspacePage.TERMINAL) }
                    SmallAction("Assistant", "✳", accent) { onNavigate(WorkspacePage.ASSISTANT) }
                    SmallAction("Network", "⌁", accent) { onNavigate(WorkspacePage.NETWORK) }
                }
            }
            PanelCard(surface, Modifier.weight(1f)) {
                Text("NOW PLAYING", color = muted, fontSize = 10.sp, letterSpacing = 1.3.sp)
                Text(mediaTitle, color = fg, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(mediaArtist, color = muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (mediaPlaying) "PLAYING" else "PAUSED / IDLE", color = accent, fontSize = 9.sp)
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = onMediaToggle) { Text(if (mediaPlaying) "PAUSE" else "PLAY") }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("APPLICATIONS", color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
            BasicTextField(query, onQuery, Modifier.fillMaxWidth().background(panel, RoundedCornerShape(12.dp)).padding(12.dp), singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = 12.sp), decorationBox = { inner -> Box { if (query.isEmpty()) Text("Search installed apps…", color = muted, fontSize = 12.sp); inner() } })
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(filtered.take(60)) { _, app ->
                    Row(Modifier.fillMaxWidth().background(surface, RoundedCornerShape(11.dp)).clickable { onLaunch(app.second) }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(app.first, color = fg, fontSize = 11.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("OPEN  ›", color = accent, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantScreen(surface: Color, panel: Color, fg: Color, muted: Color, accent: Color, state: NexusPresenceState, amplitude: Float, status: String, message: String, mic: Boolean, onMic: () -> Unit) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        PanelCard(surface, Modifier.weight(.8f)) {
            Text("ASSISTANT STATUS", color = muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(20.dp))
            NexusRobot(state = state, amplitude = amplitude, accentColor = accent, faceColor = panel, modifier = Modifier.fillMaxWidth().height(210.dp))
            Text(when (state) {
                NexusPresenceState.LISTENING -> "Aku sedang mendengarkan"
                NexusPresenceState.THINKING, NexusPresenceState.EXECUTING -> "Sedang berpikir…"
                NexusPresenceState.SPEAKING -> "Aku punya jawaban!"
                NexusPresenceState.ERROR -> "Ada kendala"
                else -> "Halo! Aku Nexus."
            }, color = fg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(status, color = muted, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Button(onClick = onMic, modifier = Modifier.fillMaxWidth()) { Text(if (mic) "STOP LISTENING" else "PUSH TO TALK") }
            Text("Mikrofon hanya aktif setelah tombol ditekan. Terminal tidak perlu dibuka.", color = muted, fontSize = 9.sp)
        }
        PanelCard(surface, Modifier.weight(1.4f)) {
            Text("LATEST RESPONSE", color = muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(12.dp))
            Text(message.ifBlank { "Assistant siap menerima perintah." }, color = fg, fontSize = 15.sp)
            Spacer(Modifier.weight(1f))
            Text("VOICE / LOCAL COMMAND BRIDGE", color = accent, fontSize = 9.sp, letterSpacing = 1.sp)
        }
    }
}

@Composable
private fun NetworkScreen(surface: Color, panel: Color, fg: Color, muted: Color, accent: Color, targets: List<WifiTarget>, scanning: Boolean, status: String, connect: String, selected: WifiTarget?, onCommand: (String) -> Unit, onSelect: (WifiTarget) -> Unit) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        PanelCard(surface, Modifier.weight(1f)) {
            Text("NETWORK LAB", color = muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Text(if (scanning) "SCANNING" else "STANDBY", color = accent, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(status, color = fg, fontSize = 12.sp)
            Text("Connection: $connect", color = muted, fontSize = 10.sp)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onCommand("nexus-net scan") }) { Text("START SCAN") }
                OutlinedButton(onClick = { onCommand("nexus-net stop") }) { Text("STOP") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onCommand("nexus-net db") }) { Text("HISTORY") }
                OutlinedButton(onClick = { onCommand("nexus-net log") }) { Text("LAB LOG") }
                OutlinedButton(onClick = { onCommand("nexus-net help") }) { Text("HELP") }
            }
            Text("DEFENSIVE TOOLKIT", color = accent, fontSize = 9.sp, letterSpacing = 1.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onCommand("nexus-diag interfaces") }) { Text("INTERFACES") }
                OutlinedButton(onClick = { onCommand("nexus-scan help") }) { Text("INVENTORY") }
                OutlinedButton(onClick = { onCommand("nexus-audit help") }) { Text("AUDIT") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onCommand("nexus-report list") }) { Text("REPORTS") }
                OutlinedButton(onClick = { onCommand("nexus-web help") }) { Text("WEB INSPECT") }
                OutlinedButton(onClick = { onCommand("nexus-analyze help") }) { Text("ANALYSIS") }
            }
            Text("Gunakan modul hanya pada perangkat, jaringan, atau sistem yang kamu miliki atau mendapat izin untuk diuji. Pemindaian Wi-Fi tidak melakukan cracking.", color = muted, fontSize = 9.sp)
        }
        PanelCard(surface, Modifier.weight(1.4f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("DISCOVERED NETWORKS", color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${targets.size} FOUND", color = accent, fontSize = 9.sp)
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(targets) { index, target ->
                    val isSelected = selected?.bssid == target.bssid
                    Row(Modifier.fillMaxWidth().background(if (isSelected) accent.copy(alpha = .12f) else panel, RoundedCornerShape(10.dp)).clickable { onSelect(target) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(target.ssid.ifBlank { "<hidden>" }, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("${target.encryption} · CH ${target.channel} · ${target.signalDbm} dBm", color = muted, fontSize = 9.sp)
                        }
                        Text(if (isSelected) "SELECTED" else "SELECT", color = accent, fontSize = 9.sp)
                    }
                }
            }
            Text("Pilih jaringan hanya menetapkan target. Proses koneksi meminta kata sandi manual melalui Terminal.", color = muted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun AccountScreen(surface: Color, panel: Color, fg: Color, muted: Color, accent: Color, available: Boolean, currentEmail: String?, email: String, password: String, onEmail: (String) -> Unit, onPassword: (String) -> Unit, onAuth: (Boolean) -> Unit, onAttach: () -> Unit, onLogout: () -> Unit) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        PanelCard(surface, Modifier.weight(1f)) {
            Text("NEXUS CLOUD", color = muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Text(if (!available) "NOT CONFIGURED" else if (currentEmail != null) "CONNECTED" else "NOT SIGNED IN", color = accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(currentEmail ?: "Login untuk mengaktifkan sinkronisasi memori yang dipilih.", color = fg, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            if (currentEmail != null) {
                Button(onClick = onAttach, modifier = Modifier.fillMaxWidth()) { Text("LINK LOCAL MEMORIES") }
                OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("SIGN OUT") }
            } else Text("Password hanya digunakan untuk Firebase Authentication dan tidak disimpan oleh NEXUS.", color = muted, fontSize = 9.sp)
        }
        PanelCard(surface, Modifier.weight(1.2f)) {
            Text("ACCOUNT ACCESS", color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (!available) Text("Firebase belum dikonfigurasi. Periksa local.properties dan konfigurasi Firebase.", color = muted, fontSize = 12.sp)
            else if (currentEmail == null) {
                Field("Email", email, onEmail, fg, muted)
                Field("Password (min. 8 karakter)", password, onPassword, fg, muted, secret = true)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onAuth(false) }, modifier = Modifier.weight(1f)) { Text("LOGIN") }
                    OutlinedButton(onClick = { onAuth(true) }, modifier = Modifier.weight(1f)) { Text("REGISTER") }
                }
            } else Text("Memori lokal tetap tersimpan di perangkat. Gunakan tombol Link Local Memories untuk menautkan data yang dipilih ke akun.", color = muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SettingsScreen(surface: Color, panel: Color, fg: Color, muted: Color, accent: Color, activeTheme: String, accentIndex: Int, glassEnabled: Boolean, onTheme: (String) -> Unit, onAccent: (Int) -> Unit, onGlass: (Boolean) -> Unit, onSystem: () -> Unit) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        PanelCard(surface, Modifier.weight(1f)) {
            Text("APPEARANCE", color = muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Text("Theme presets", color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            listOf("midnight", "graphite", "ocean", "sage", "plum", "light").forEach { name ->
                Row(Modifier.fillMaxWidth().background(if (name == activeTheme) accent.copy(alpha = .15f) else panel, RoundedCornerShape(9.dp)).clickable { onTheme(name) }.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name.replaceFirstChar { it.uppercase() }, color = fg, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    if (name == activeTheme) Text("ACTIVE", color = accent, fontSize = 9.sp)
                }
            }
        }
        PanelCard(surface, Modifier.weight(1f)) {
            Text("ACCENT COLOR", color = muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            NexusAppearance.accents.forEachIndexed { index, color ->
                Row(Modifier.fillMaxWidth().clickable { onAccent(index) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(18.dp).background(Color(color), RoundedCornerShape(6.dp)))
                    Text("Accent ${index + 1}", color = fg, fontSize = 11.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
                    if (index == accentIndex) Text("ACTIVE", color = accent, fontSize = 9.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Glass surfaces", color = fg, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Switch(checked = glassEnabled, onCheckedChange = onGlass)
            }
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = onSystem, modifier = Modifier.fillMaxWidth()) { Text("ANDROID SYSTEM SETTINGS") }
        }
    }
}

@Composable
private fun PanelCard(color: Color, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.background(color, RoundedCornerShape(18.dp)).border(1.dp, Color.White.copy(alpha = .045f), RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp), content = content)
}

@Composable
private fun SmallAction(label: String, icon: String, accent: Color, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
        Text("$icon  $label", color = accent, fontSize = 10.sp)
    }
}

@Composable
private fun Field(label: String, value: String, onValue: (String) -> Unit, fg: Color, muted: Color, secret: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = muted, fontSize = 10.sp)
        BasicTextField(value, onValue, Modifier.fillMaxWidth().background(Color.Black.copy(alpha = .08f), RoundedCornerShape(10.dp)).padding(12.dp), singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = 12.sp, fontFamily = FontFamily.SansSerif),
            visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else KeyboardType.Email),
            decorationBox = { inner -> Box { if (value.isEmpty()) Text(if (secret) "••••••••" else "name@example.com", color = muted); inner() } })
    }
}
