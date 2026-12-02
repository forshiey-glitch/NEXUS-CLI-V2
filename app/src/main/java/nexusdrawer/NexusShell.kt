package com.nexus.cli.nexusdrawer

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.nexus.cli.NexusAppearance
import com.nexus.cli.core.ThemeManager
import androidx.compose.foundation.layout.fillMaxWidth

private val AccentPalette = NexusAppearance.accents.map { colorValue: Int -> Color(colorValue) }

@Composable
fun NexusShell(
    viewModel: NexusDrawerViewModel,
    onMicClick: () -> Unit,
    onKeyboardClick: () -> Unit,
    onAccountClick: () -> Unit,
    onSettingsClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("nexus_appearance", android.content.Context.MODE_PRIVATE)
    }
    val theme by ThemeManager.themeFlow.collectAsState()
    var accentIndex by remember { mutableIntStateOf(ThemeManager.accentIndex(context)) }
    var glassEnabled by remember { mutableStateOf(prefs.getBoolean("glass_enabled", true)) }
    val accent = if (accentIndex in AccentPalette.indices) AccentPalette[accentIndex] else Color(theme.accent.toLong() and 0xFFFFFFFFL)
    val background = Color(theme.background.toLong() and 0xFFFFFFFFL)
    val backgroundSecondary = Color(theme.backgroundSecondary.toLong() and 0xFFFFFFFFL)
    val surface = Color(theme.surface.toLong() and 0xFFFFFFFFL)
    val textPrimary = Color(theme.textPrimary.toLong() and 0xFFFFFFFFL)
    val textSecondary = Color(theme.textSecondary.toLong() and 0xFFFFFFFFL)
    val errorColor = Color(theme.error.toLong() and 0xFFFFFFFFL)

    val state by viewModel.state.collectAsState()
    val amplitude by viewModel.amplitude.collectAsState()
    val statusText by viewModel.statusText.collectAsState()
    val message by viewModel.message.collectAsState()
    val isOpen by viewModel.isOpen.collectAsState()
    val micOn by viewModel.isMicOn.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var showSystemPanel by remember { mutableStateOf(false) }

    LaunchedEffect(isOpen) { if (isOpen) drawerState.open() else drawerState.close() }
    LaunchedEffect(drawerState.currentValue) {
        viewModel.setOpen(drawerState.currentValue == DrawerValue.Open)
    }
    LaunchedEffect(theme.name) {
        accentIndex = ThemeManager.accentIndex(context)
    }

    val visible = drawerState.currentValue != DrawerValue.Closed || drawerState.targetValue != DrawerValue.Closed
    val scheme = if (theme.isLight) {
        lightColorScheme(
            primary = accent,
            secondary = accent,
            background = background,
            surface = surface,
            onBackground = textPrimary,
            onSurface = textPrimary,
            error = errorColor
        )
    } else {
        darkColorScheme(
            primary = accent,
            secondary = accent,
            background = background,
            surface = surface,
            onBackground = textPrimary,
            onSurface = textPrimary,
            error = errorColor
        )
    }

    MaterialTheme(colorScheme = scheme) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.currentValue != DrawerValue.Closed,
            scrimColor = Color.Black.copy(alpha = if (theme.isLight) 0.28f else 0.72f),
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.width(326.dp),
                    drawerShape = androidx.compose.foundation.shape.RoundedCornerShape(
                        topEnd = 28.dp,
                        bottomEnd = 28.dp
                    ),
                    drawerContainerColor = background,
                    drawerContentColor = textPrimary,
                    drawerTonalElevation = 0.dp
                ) {
                    NexusDrawer(
                        state = state,
                        amplitude = amplitude,
                        statusText = statusText,
                        message = message,
                        micActive = micOn,
                        accent = accent,
                        glassEnabled = glassEnabled,
                        background = background,
                        backgroundSecondary = backgroundSecondary,
                        surface = surface,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        errorColor = errorColor,
                        onAccentChange = { index ->
                            if (ThemeManager.setAccent(context, index)) accentIndex = index
                        },
                        onGlassChange = {
                            glassEnabled = it
                            ThemeManager.setGlassEnabled(context, it)
                        },
                        onMic = onMicClick,
                        onKeyboard = onKeyboardClick,
                        onAccount = onAccountClick,
                        onSettings = onSettingsClick,
                        onClose = { viewModel.close() },
                        active = visible,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        ) {
            Box(Modifier.fillMaxSize()) {
                if (showSystemPanel) {
                    Column(Modifier.fillMaxSize().background(background)) {
                        Row(Modifier.fillMaxWidth().clickable { showSystemPanel = false }.padding(horizontal = 18.dp, vertical = 12.dp)) {
                            Text("‹  Kembali ke NEXUS Home", color = accent, style = MaterialTheme.typography.labelLarge)
                        }
                        Box(Modifier.weight(1f)) { content() }
                    }
                } else {
                    LauncherHome(
                        theme = theme,
                        accentIndex = accentIndex,
                        onAccentChange = { index -> if (ThemeManager.setAccent(context, index)) accentIndex = index },
                        onThemeChange = { name -> ThemeManager.setTheme(context, name) },
                        onTerminal = onKeyboardClick,
                        onAssistant = onMicClick,
                        onTools = { showSystemPanel = true },
                        onAccount = onAccountClick,
                        onSettings = onSettingsClick
                    )
                }
                EdgeSwipeZone(
                    onOpen = { viewModel.open() },
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }
        }
    }
}

@Composable
private fun EdgeSwipeZone(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val trigger = with(LocalDensity.current) { 36.dp.toPx() }
    Box(
        modifier.fillMaxHeight().width(28.dp).systemGestureExclusion()
            .pointerInput(trigger) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { total = 0f },
                    onDragCancel = { total = 0f }
                ) { change, dx ->
                    total += dx
                    if (total > trigger) {
                        change.consume()
                        onOpen()
                        total = 0f
                    }
                }
            }
    )
}
