package com.nexus.cli.nexusdrawer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.nexus.cli.TerminalLine
import com.nexus.cli.NexusAppearance
import com.nexus.cli.core.ThemeManager

/** Root UI: every user-facing workspace is Compose; legacy ViewPager is not mounted here. */
@Composable
fun NexusShell(
    viewModel: NexusDrawerViewModel,
    onMicClick: () -> Unit,
    onCommand: (String) -> Unit,
    onAccountAuth: (String, String, Boolean) -> Unit,
    onAccountAttach: () -> Unit,
    onAccountLogout: () -> Unit,
    accountEmail: String?,
    cloudAvailable: Boolean,
    onAssistantVisible: (Boolean) -> Unit = {},
    lines: List<TerminalLine>,
    prompt: String,
    awaitingSecret: Boolean,
    onOpenSystemSettings: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("nexus_appearance", android.content.Context.MODE_PRIVATE) }
    var glassEnabled by remember { mutableStateOf(prefs.getBoolean("glass_enabled", true)) }
    val theme by ThemeManager.themeFlow.collectAsState()
    var accentIndex by remember { mutableIntStateOf(ThemeManager.accentIndex(context)) }
    var customPalette by remember { mutableStateOf(NexusAppearance.customPalette(context)) }
    val state by viewModel.state.collectAsState()
    val amplitude by viewModel.amplitude.collectAsState()
    val status by viewModel.statusText.collectAsState()
    val message by viewModel.message.collectAsState()
    val micActive by viewModel.isMicOn.collectAsState()

    NexusWorkspace(
        theme = theme,
        accentIndex = accentIndex,
        onAccentChange = { index -> if (ThemeManager.setAccent(context, index)) accentIndex = index },
        customPalette = customPalette,
        onSaveCustomPalette = { colors ->
            if (NexusAppearance.saveCustomPalette(context, colors)) {
                customPalette = colors
                ThemeManager.setAccent(context, NexusAppearance.CUSTOM_ACCENT_INDEX)
                accentIndex = NexusAppearance.CUSTOM_ACCENT_INDEX
            }
        },
        onThemeChange = { name -> ThemeManager.setTheme(context, name) },
        onMicClick = onMicClick,
        onCommand = onCommand,
        onAccountAuth = onAccountAuth,
        onAccountAttach = onAccountAttach,
        onAccountLogout = onAccountLogout,
        accountEmail = accountEmail,
        cloudAvailable = cloudAvailable,
        lines = lines,
        prompt = prompt,
        awaitingSecret = awaitingSecret,
        assistantState = state,
        assistantAmplitude = amplitude,
        assistantStatus = status,
        assistantMessage = message,
        micActive = micActive,
        onOpenSystemSettings = onOpenSystemSettings,
        glassEnabled = glassEnabled,
        onGlassChange = { enabled -> glassEnabled = enabled; ThemeManager.setGlassEnabled(context, enabled) },
        onAssistantVisible = onAssistantVisible
    )
}
