package com.nexus.cli.nexusdrawer

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.cli.NexusAppearance
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin


private val Palette = NexusAppearance.accents.map { colorValue: Int -> Color(colorValue) }

@Composable
fun NexusDrawer(
    state: NexusPresenceState,
    amplitude: Float,
    statusText: String,
    message: String,
    micActive: Boolean,
    accent: Color,
    glassEnabled: Boolean,
    background: Color,
    backgroundSecondary: Color,
    surface: Color,
    textPrimary: Color,
    textSecondary: Color,
    errorColor: Color,
    onAccentChange: (Int) -> Unit,
    onGlassChange: (Boolean) -> Unit,
    onMic: () -> Unit,
    onKeyboard: () -> Unit,
    onAccount: () -> Unit,
    onSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = true
) {
    val statusColor by animateColorAsState(if (state == NexusPresenceState.ERROR) errorColor else accent, label = "status")
    val panelFill = if (glassEnabled) surface.copy(alpha = 0.84f) else surface
    val robotFace = if (background.luminance() > 0.5f) textPrimary else backgroundSecondary

    Column(
        modifier = modifier
            .background(Brush.verticalGradient(listOf(backgroundSecondary, background, backgroundSecondary)))
            .drawBehind {
                drawCircle(accent.copy(alpha = if (glassEnabled) 0.10f else 0.04f), size.width * 0.62f, Offset(size.width * 0.92f, size.height * 0.18f))
                drawCircle(backgroundSecondary.copy(alpha = 0.34f), size.width * 0.48f, Offset(size.width * 0.02f, size.height * 0.78f))
            }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NEXUS", color = textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("PERSONAL COMMAND CENTER", color = textSecondary, fontSize = 9.sp, letterSpacing = 1.2.sp)
            }
            Box(Modifier.clip(CircleShape).background(accent.copy(alpha = 0.13f)).border(1.dp, accent.copy(alpha = 0.35f), CircleShape).padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text("ONLINE", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }

        Spacer(Modifier.height(18.dp))
        GlassPanel(panelFill, backgroundSecondary, accent, glassEnabled, Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 12.dp)) {
                Text("NEXUS ASSISTANT", color = textSecondary, fontSize = 10.sp, letterSpacing = 1.3.sp)
                Spacer(Modifier.height(6.dp))
                SpeechBubble(message, state, accent, textPrimary, errorColor)
                if (active) NexusRobot(state, amplitude, accent, errorColor, robotFace, Modifier.size(154.dp)) else Spacer(Modifier.size(154.dp))
                Spacer(Modifier.height(4.dp))
                // Large, easy-to-reach push-to-talk control placed directly under the robot.
                Box(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (micActive) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                        .border(1.dp, accent.copy(alpha = if (micActive) 0.75f else 0.32f), RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button, onClick = onMic)
                        .semantics { contentDescription = if (micActive) "Stop voice input" else "Start voice input" }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Canvas(Modifier.size(22.dp)) { iconMic(if (micActive) accent else textPrimary) }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                if (micActive) "SEDANG MENDENGARKAN · KETUK UNTUK BATAL" else "TEKAN UNTUK BICARA",
                                color = if (micActive) accent else textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.45.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("Push-to-talk · satu sesi perintah", color = textSecondary, fontSize = 9.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                NexusWaveMini(state, amplitude, accent, errorColor, Modifier.width(190.dp).height(30.dp))
                Spacer(Modifier.height(8.dp))
                Text(statusText, color = statusColor, fontFamily = FontFamily.Monospace, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("APPEARANCE", color = textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Spacer(Modifier.weight(1f))
            Text("SAVED AUTOMATICALLY", color = textSecondary, fontSize = 8.sp)
        }
        Spacer(Modifier.height(9.dp))
        GlassPanel(panelFill, backgroundSecondary, accent, glassEnabled, Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(13.dp)) {
                Text("Accent color", color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text("Pilih aksen yang paling nyaman dilihat", color = textSecondary, fontSize = 10.sp)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Palette.forEachIndexed { index, color ->
                        val selected = color == accent
                        Box(
                            Modifier.size(if (selected) 34.dp else 29.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(if (selected) Modifier.border(3.dp, Color.White.copy(alpha = 0.9f), CircleShape) else Modifier.border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape))
                                .clickable(role = Role.Button) { onAccentChange(index) }
                                .semantics { contentDescription = "Accent color ${index + 1}" }
                        )
                    }
                }
                Spacer(Modifier.height(15.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = 0.045f)).clickable { onGlassChange(!glassEnabled) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Glassmorphism", color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text(if (glassEnabled) "Panel transparan berlapis" else "Panel solid minimalis", color = textSecondary, fontSize = 10.sp)
                    }
                    Box(Modifier.width(38.dp).height(22.dp).clip(CircleShape).background(if (glassEnabled) accent else Color(0xFF465166)).padding(3.dp), contentAlignment = if (glassEnabled) Alignment.CenterEnd else Alignment.CenterStart) {
                        Box(Modifier.size(16.dp).clip(CircleShape).background(Color.White))
                    }
                }
            }
        }

        Spacer(Modifier.height(17.dp))
        Text("QUICK ACTIONS", color = textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.align(Alignment.Start))
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            NexusIconButton("Terminal", false, accent, textSecondary, onKeyboard) { iconKeyboard(it) }
            NexusIconButton("Akun cloud", false, accent, textSecondary, onAccount) { iconAccount(it) }
            NexusIconButton("Pengaturan", false, accent, textSecondary, onSettings) { iconSettings(it) }
            NexusIconButton("Tutup", false, accent, textSecondary, onClose) { iconClose(it) }
        }
        Spacer(Modifier.height(12.dp))
        Text("NEXUS CLI  •  CUSTOM INTERFACE", color = textSecondary.copy(alpha = 0.75f), fontSize = 8.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun GlassPanel(fill: Color, backgroundSecondary: Color, accent: Color, glass: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(modifier.clip(shape).background(if (glass) Brush.linearGradient(listOf(fill.copy(alpha = 0.96f), backgroundSecondary.copy(alpha = 0.68f))) else Brush.linearGradient(listOf(fill, fill))).border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = if (glass) 0.22f else 0.10f), accent.copy(alpha = if (glass) 0.30f else 0.12f))), shape)) {
        content()
    }
}

@Composable
private fun SpeechBubble(message: String, state: NexusPresenceState, accent: Color, textPrimary: Color, errorColor: Color) {
    var shown by remember { mutableStateOf("") }
    var typing by remember { mutableStateOf(false) }
    LaunchedEffect(message) {
        shown = ""
        typing = message.isNotEmpty()
        for (i in 1..message.length) { shown = message.substring(0, i); delay(18) }
        typing = false
    }
    val textColor = if (state == NexusPresenceState.ERROR) errorColor else textPrimary
    Box(Modifier.fillMaxWidth().heightIn(min = 42.dp).padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
        if (message.isNotEmpty()) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.055f)).border(1.dp, accent.copy(alpha = 0.20f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(shown + if (typing) " ▍" else "", color = textColor, fontSize = 11.sp, lineHeight = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun NexusIconButton(label: String, active: Boolean, accent: Color, textSecondary: Color, onClick: () -> Unit, icon: DrawScope.(Color) -> Unit) {
    val bg by animateColorAsState(if (active) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.055f), label = "btnBg")
    Box(Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)).background(bg).border(1.dp, if (active) accent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.12f), RoundedCornerShape(17.dp)).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(22.dp)) { icon(if (active) accent else textSecondary) }
    }
}

// ---------- Ikon (ruang 24x24) ----------

private val IconStroke = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun DrawScope.iconMic(c: Color) = scale(size.minDimension / 24f, Offset.Zero) {
    drawRoundRect(c, Offset(9f, 3f), Size(6f, 11f), CornerRadius(3f), style = IconStroke)
    drawArc(c, 0f, 180f, false, Offset(6f, 7f), Size(12f, 10f), style = IconStroke)
    drawLine(c, Offset(12f, 17f), Offset(12f, 21f), 2f, StrokeCap.Round)
    drawLine(c, Offset(8.5f, 21f), Offset(15.5f, 21f), 2f, StrokeCap.Round)
}

private fun DrawScope.iconKeyboard(c: Color) = scale(size.minDimension / 24f, Offset.Zero) {
    drawRoundRect(c, Offset(2.5f, 6f), Size(19f, 12f), CornerRadius(2.5f), style = IconStroke)
    for (x in floatArrayOf(6.5f, 9.8f, 13.2f, 16.5f)) drawCircle(c, 0.9f, Offset(x, 10f))
    drawLine(c, Offset(8f, 14.2f), Offset(16f, 14.2f), 1.8f, StrokeCap.Round)
}

private fun DrawScope.iconAccount(c: Color) = scale(size.minDimension / 24f, Offset.Zero) {
    drawCircle(c, 3.8f, Offset(12f, 8f), style = IconStroke)
    drawArc(c, 0f, 180f, false, Offset(4f, 12f), Size(16f, 10f), style = IconStroke)
}

private fun DrawScope.iconSettings(c: Color) = scale(size.minDimension / 24f, Offset.Zero) {
    drawCircle(c, 5.5f, Offset(12f, 12f), style = IconStroke)
    drawCircle(c, 2f, Offset(12f, 12f))
    for (i in 0 until 8) {
        val a = (i * PI / 4).toFloat()
        drawLine(
            c,
            Offset(12f + 7.2f * cos(a), 12f + 7.2f * sin(a)),
            Offset(12f + 10f * cos(a), 12f + 10f * sin(a)),
            2.6f, StrokeCap.Round
        )
    }
}

private fun DrawScope.iconClose(c: Color) = scale(size.minDimension / 24f, Offset.Zero) {
    drawLine(c, Offset(6f, 6f), Offset(18f, 18f), 2.4f, StrokeCap.Round)
    drawLine(c, Offset(18f, 6f), Offset(6f, 18f), 2.4f, StrokeCap.Round)
}
