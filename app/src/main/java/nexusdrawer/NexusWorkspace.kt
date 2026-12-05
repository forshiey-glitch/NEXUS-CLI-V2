package com.nexus.cli.nexusdrawer

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.nexus.cli.NexusLive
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

private enum class WorkspacePage(val label: String, val icon: DockIcon) {
    HOME("Home", DockIcon.HOME), TERMINAL("Terminal", DockIcon.TERMINAL), NETWORK("NEXUS-NET", DockIcon.NETWORK),
    ACCOUNT("Account", DockIcon.ACCOUNT), SETTINGS("Settings", DockIcon.SETTINGS)
}

@Composable
fun NexusWorkspace(
    theme: ThemeManager.ThemeConfig,
    accentIndex: Int,
    onAccentChange: (Int) -> Unit,
    customPalette: List<Int>,
    onSaveCustomPalette: (List<Int>) -> Unit,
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
    onGlassChange: (Boolean) -> Unit,
    onAssistantVisible: (Boolean) -> Unit = {}
) {
    val pages = remember { WorkspacePage.values().toList() }
    var page by remember { mutableStateOf(WorkspacePage.HOME) }
    var terminalFullscreen by remember { mutableStateOf(false) }
    var assistantOpen by remember { mutableStateOf(false) }
    val bg = Color(theme.background)
    val panel = Color(theme.backgroundSecondary)
    val surface = Color(theme.surface)
    val fg = Color(theme.textPrimary)
    val muted = Color(theme.textSecondary)
    val accent = Color(if (accentIndex == NexusAppearance.CUSTOM_ACCENT_INDEX) customPalette.firstOrNull() ?: theme.accent else NexusAppearance.accents.getOrElse(accentIndex) { theme.accent })
    val accentSecondary = Color(if (accentIndex == NexusAppearance.CUSTOM_ACCENT_INDEX) customPalette.getOrElse(1) { theme.accent } else theme.accent)
    val accentHighlight = Color(if (accentIndex == NexusAppearance.CUSTOM_ACCENT_INDEX) customPalette.getOrElse(2) { theme.accent } else theme.accent)
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    LaunchedEffect(assistantOpen) { onAssistantVisible(assistantOpen) }
    BackHandler(assistantOpen) { assistantOpen = false }
    BackHandler(!assistantOpen && !terminalFullscreen && page != WorkspacePage.HOME) { page = WorkspacePage.HOME }

    val fullscreen = terminalFullscreen && page == WorkspacePage.TERMINAL
    Box(
        Modifier.fillMaxSize().background(bg).drawBehind {
            drawCircle(accent.copy(alpha = .10f), size.width * .38f, Offset(size.width * .95f, size.height * .05f))
            drawCircle(accentSecondary.copy(alpha = .06f), size.width * .30f, Offset(size.width * .05f, size.height * .95f))
            drawCircle(accentHighlight.copy(alpha = .035f), size.width * .18f, Offset(size.width * .78f, size.height * .88f))
        }
    ) {
        Row(
            Modifier.fillMaxSize().padding(
                start = if (fullscreen) 0.dp else 22.dp,
                top = if (fullscreen) 0.dp else 12.dp,
                end = if (fullscreen) 0.dp else 14.dp,
                bottom = if (fullscreen) 0.dp else 12.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(if (fullscreen) 0.dp else 14.dp)
        ) {
            if (!fullscreen) {
                Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                    NexusDock(
                        icons = pages.map { it.icon }, labels = pages.map { it.label }, selected = pages.indexOf(page),
                        accent = accent, glass = if (glassEnabled) surface else panel, idle = muted,
                        onSelect = { page = pages[it] }
                    )
                }
            }
            Column(
                Modifier.weight(1f).fillMaxHeight().pointerInput(page) {
                    var drag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { drag = 0f },
                        onHorizontalDrag = { _, delta -> drag += delta },
                        onDragEnd = {
                            val i = pages.indexOf(page)
                            if (drag < -140f && i < pages.lastIndex) page = pages[i + 1]
                            else if (drag > 140f && i > 0) page = pages[i - 1]
                        }
                    )
                }
            ) {
                if (!fullscreen && page != WorkspacePage.HOME) {
                    Text(page.label.uppercase(Locale.ROOT), color = fg, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
                }
                Crossfade(page, Modifier.weight(1f), label = "page") { current ->
                    when (current) {
                        WorkspacePage.HOME -> HomeWorkspace(surface, panel, fg, muted, accent)
                        WorkspacePage.TERMINAL -> TerminalWorkspace(
                            lines = lines, prompt = prompt, awaitingSecret = awaitingSecret,
                            onSubmit = onCommand, onBack = { page = WorkspacePage.HOME },
                            fullscreen = terminalFullscreen,
                            onToggleFullscreen = { terminalFullscreen = !terminalFullscreen }
                        )
                        WorkspacePage.NETWORK -> NetworkWorkspaceHost(
                            lines, prompt, awaitingSecret, surface, panel, fg, muted, accent, onCommand
                        )
                        WorkspacePage.ACCOUNT -> AccountScreen(surface, panel, fg, muted, accent, cloudAvailable, accountEmail, email, password,
                            onEmail = { email = it }, onPassword = { password = it }, onAuth = { register -> onAccountAuth(email.trim(), password, register) },
                            onAttach = onAccountAttach, onLogout = onAccountLogout)
                        WorkspacePage.SETTINGS -> SettingsScreen(surface, panel, fg, muted, accent, theme.name, accentIndex, glassEnabled, customPalette, onThemeChange, onAccentChange, onSaveCustomPalette, onGlassChange, onOpenSystemSettings)
                    }
                }
            }
        }

        // Zona geser di tepi kiri layar: geser ke tengah untuk memunculkan Assistant.
        if (!assistantOpen) {
            Box(
                Modifier.align(Alignment.CenterStart).fillMaxHeight().width(22.dp).pointerInput(Unit) {
                    var drag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { drag = 0f },
                        onHorizontalDrag = { change, delta -> change.consume(); drag += delta; if (drag > 60.dp.toPx()) { assistantOpen = true; drag = -1e6f } }
                    )
                }
            )
        }
        AssistantPeek(
            visible = assistantOpen, state = assistantState, amplitude = assistantAmplitude, status = assistantStatus,
            message = assistantMessage, micActive = micActive, accent = accent, panel = panel, surface = surface, fg = fg, muted = muted,
            onMic = onMicClick, onClose = { assistantOpen = false }
        )
    }
}

/** Assistant kecil: hanya muncul saat digeser dari tepi kiri; robot + gelembung ucapan. */
@Composable
private fun AssistantPeek(
    visible: Boolean, state: NexusPresenceState, amplitude: Float, status: String, message: String, micActive: Boolean,
    accent: Color, panel: Color, surface: Color, fg: Color, muted: Color, onMic: () -> Unit, onClose: () -> Unit
) {
    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .35f)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { onClose() })
    }
    AnimatedVisibility(
        visible, enter = slideInHorizontally { -it } + fadeIn(), exit = slideOutHorizontally { -it } + fadeOut()
    ) {
        Box(Modifier.fillMaxHeight().padding(vertical = 14.dp, horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
            Column(
                Modifier.width(236.dp).clip(RoundedCornerShape(28.dp))
                    .background(Brush.verticalGradient(listOf(surface.copy(alpha = .92f), panel.copy(alpha = .88f))))
                    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .3f), accent.copy(alpha = .2f))), RoundedCornerShape(28.dp))
                    .pointerInput(Unit) {
                        var drag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { drag = 0f },
                            onHorizontalDrag = { _, d -> drag += d },
                            onDragEnd = { if (drag < -60f) onClose() }
                        )
                    }
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NexusRobot(state = state, amplitude = amplitude, accentColor = accent, faceColor = panel, modifier = Modifier.size(96.dp))
                Text(
                    when (state) {
                        NexusPresenceState.LISTENING -> "Mendengarkan…"
                        NexusPresenceState.THINKING, NexusPresenceState.EXECUTING -> "Memproses…"
                        NexusPresenceState.SPEAKING -> "Menjawab"
                        NexusPresenceState.ERROR -> "Ada kendala"
                        else -> "Ucapkan “Nexus”"
                    }, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold
                )
                Text(message.ifBlank { status }, color = muted, fontSize = 11.sp, maxLines = 4, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Text(
                    if (micActive) "● MENDENGARKAN" else "○ KETUK UNTUK BICARA", color = if (micActive) accent else muted, fontSize = 9.sp, letterSpacing = 1.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(accent.copy(alpha = if (micActive) .2f else .08f)).clickable { onMic() }.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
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
private fun SettingsScreen(surface: Color, panel: Color, fg: Color, muted: Color, accent: Color, activeTheme: String, accentIndex: Int, glassEnabled: Boolean, customPalette: List<Int>, onTheme: (String) -> Unit, onAccent: (Int) -> Unit, onSaveCustomPalette: (List<Int>) -> Unit, onGlass: (Boolean) -> Unit, onSystem: () -> Unit) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        PanelCard(surface, Modifier.weight(1f)) {
            Text("APPEARANCE", color = muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Text("Theme presets", color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                ThemeManager.availableThemes().distinct().forEach { name ->
                    Row(Modifier.fillMaxWidth().background(if (name == activeTheme) accent.copy(alpha = .15f) else panel, RoundedCornerShape(9.dp)).clickable { onTheme(name) }.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(name.replaceFirstChar { it.uppercase() }, color = fg, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        if (name == activeTheme) Text("ACTIVE", color = accent, fontSize = 9.sp)
                    }
                }
            }
        }
        PanelCard(surface, Modifier.weight(1f)) {
            Text("ACCENT COLOR", color = muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                NexusAppearance.accents.forEachIndexed { index, color ->
                    Row(Modifier.fillMaxWidth().clickable { onAccent(index) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(18.dp).background(Color(color), RoundedCornerShape(6.dp)))
                        Text("Accent ${index + 1}", color = fg, fontSize = 11.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
                        if (index == accentIndex) Text("ACTIVE", color = accent, fontSize = 9.sp)
                    }
                }
                var customOne by remember(customPalette) { mutableStateOf(NexusAppearance.toHex(customPalette.getOrElse(0) { 0xFF8798C9.toInt() })) }
                var customTwo by remember(customPalette) { mutableStateOf(NexusAppearance.toHex(customPalette.getOrElse(1) { 0xFF78A9A2.toInt() })) }
                var customThree by remember(customPalette) { mutableStateOf(NexusAppearance.toHex(customPalette.getOrElse(2) { 0xFFB49A78.toInt() })) }
                Text("CUSTOM PALETTE · 3 COLORS", color = muted, fontSize = 9.sp, letterSpacing = 1.sp, modifier = Modifier.padding(top = 8.dp))
                ColorHexField("Primary", customOne, { customOne = it }, fg, muted)
                ColorHexField("Secondary", customTwo, { customTwo = it }, fg, muted)
                ColorHexField("Highlight", customThree, { customThree = it }, fg, muted)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(customOne, customTwo, customThree).forEach { value ->
                        val color = NexusAppearance.parseHexColor(value)
                        Box(Modifier.weight(1f).height(12.dp).background(color?.let { Color(it) } ?: panel, RoundedCornerShape(6.dp)))
                    }
                }
                Button(
                    onClick = {
                        val colors = listOf(customOne, customTwo, customThree).mapNotNull { NexusAppearance.parseHexColor(it) }
                        if (colors.size == 3) onSaveCustomPalette(colors)
                    },
                    enabled = listOf(customOne, customTwo, customThree).all { NexusAppearance.parseHexColor(it) != null },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (accentIndex == NexusAppearance.CUSTOM_ACCENT_INDEX) "APPLY CUSTOM COLORS" else "SAVE & APPLY CUSTOM COLORS") }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Glass surfaces", color = fg, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    Switch(checked = glassEnabled, onCheckedChange = onGlass)
                }
                OutlinedButton(onClick = onSystem, modifier = Modifier.fillMaxWidth()) { Text("ANDROID SYSTEM SETTINGS") }
            }
        }
    }
}

@Composable
private fun ColorHexField(label: String, value: String, onValue: (String) -> Unit, fg: Color, muted: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = muted, fontSize = 10.sp, modifier = Modifier.width(66.dp))
        BasicTextField(
            value = value,
            onValueChange = { onValue(it.take(9)) },
            modifier = Modifier.weight(1f).background(Color.Black.copy(alpha = .10f), RoundedCornerShape(7.dp)).padding(horizontal = 9.dp, vertical = 7.dp),
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        )
        val parsed = NexusAppearance.parseHexColor(value)
        Box(Modifier.size(18.dp).background(parsed?.let { Color(it) } ?: muted.copy(alpha = .25f), RoundedCornerShape(5.dp)))
    }
}

@Composable
private fun HomeWorkspace(surface: Color, panel: Color, fg: Color, muted: Color, accent: Color) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) { now = Date(); delay(1_000L) }
    }
    val weather by NexusLive.weather.collectAsState()
    val weatherError by NexusLive.weatherError.collectAsState()
    val media by MediaRepository.state.collectAsState()
    var appQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(Unit) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        installedApps = context.packageManager.queryIntentActivities(intent, 0)
            .map { it.loadLabel(context.packageManager).toString() to it.activityInfo.packageName }
            .filter { it.second != context.packageName }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase(Locale.getDefault()) }
    }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1.1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ClockWeatherCard(now, weather, weatherError, surface, fg, muted, accent, Modifier.fillMaxWidth().weight(.85f))
            NowPlayingCard(
                media, surface, fg, muted, accent,
                onPrev = { MediaRepository.previous() }, onNext = { MediaRepository.next() },
                onToggle = {
                    if (!media.hasAccess) runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    else MediaRepository.onPlayPressed { pkg ->
                        val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                        if (launch != null) { context.startActivity(launch); true } else false
                    }
                },
                modifier = Modifier.fillMaxWidth().weight(1.15f)
            )
        }
        AuroraApps(
            installedApps, appQuery, { appQuery = it },
            { pkg -> context.packageManager.getLaunchIntentForPackage(pkg)?.let { context.startActivity(it) } },
            surface, panel, fg, muted, accent,
            Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(surface.copy(alpha = .55f)).padding(14.dp)
        )
    }
}

@Composable
private fun NetworkWorkspaceHost(
    lines: List<TerminalLine>, prompt: String, awaitingSecret: Boolean,
    surface: Color, panel: Color, fg: Color, muted: Color, accent: Color, onCommand: (String) -> Unit
) {
    val lab by NexusNetPresenter.state.collectAsState()
    val wifi by NexusLive.wifi.collectAsState()
    NexusNetworkScreen(wifi, lab, lines, prompt, awaitingSecret, surface, panel, fg, muted, accent, onCommand, Modifier.fillMaxSize())
}

@Composable
private fun PanelCard(color: Color, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.background(color, RoundedCornerShape(18.dp)).border(1.dp, Color.White.copy(alpha = .045f), RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp), content = content)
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
