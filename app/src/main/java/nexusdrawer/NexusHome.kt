package com.nexus.cli.nexusdrawer

import android.graphics.drawable.Drawable
import android.os.SystemClock
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.nexus.cli.MediaState
import com.nexus.cli.WeatherInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Indo = Locale("id", "ID")

// ======================= JAM 12 JAM + CUACA =======================

@Composable
fun ClockWeatherCard(
    now: Date, weather: WeatherInfo?, weatherError: String?,
    surface: Color, fg: Color, muted: Color, accent: Color, modifier: Modifier = Modifier
) {
    val hour = SimpleDateFormat("h:mm", Locale.US).format(now)
    val ampm = SimpleDateFormat("a", Locale.US).format(now).uppercase(Locale.US)
    val seconds = SimpleDateFormat("ss", Locale.US).format(now)
    val date = SimpleDateFormat("EEEE, d MMMM yyyy", Indo).format(now)
    Row(
        modifier.clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(accent.copy(alpha = .22f), surface, surface)))
            .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(22.dp))
            .padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1.1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(hour, color = fg, fontSize = 54.sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp)
                Column(Modifier.padding(start = 6.dp, bottom = 10.dp)) {
                    Text(ampm, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(seconds, color = muted, fontSize = 11.sp)
                }
            }
            Text(date, color = muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.width(1.dp).fillMaxHeight(.7f).background(Color.White.copy(alpha = .10f)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (weather == null) {
                Text(weatherError ?: "Mengambil cuaca…", color = muted, fontSize = 11.sp)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WeatherGlyph(weather.condition, accent, Modifier.size(38.dp))
                    Text("${weather.tempC}°", color = fg, fontSize = 34.sp, fontWeight = FontWeight.Light)
                }
                Text(weather.condition, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("📍 ${weather.city} · angin ${weather.windKmh} km/j", color = muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    weather.daily.drop(1).take(3).forEach { d ->
                        Text("${d.label} ${d.maxC}°/${d.minC}°", color = muted, fontSize = 9.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherGlyph(condition: String, accent: Color, modifier: Modifier) {
    val c = condition.lowercase()
    val sunny = c.contains("cerah") && !c.contains("berawan")
    val rain = c.contains("hujan") || c.contains("gerimis") || c.contains("badai")
    val cloud = c.contains("berawan") || c.contains("mendung") || c.contains("kabut") || rain
    val sun = Color(0xFFFFC857)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (sunny || (c.contains("cerah berawan"))) {
            val center = if (cloud) Offset(w * .36f, h * .36f) else Offset(w / 2, h / 2)
            val r = w * if (cloud) .17f else .22f
            drawCircle(sun, r, center)
            repeat(8) { n ->
                val a = Math.toRadians(n * 45.0)
                drawLine(sun, Offset(center.x + (r * 1.45f * Math.cos(a)).toFloat(), center.y + (r * 1.45f * Math.sin(a)).toFloat()),
                    Offset(center.x + (r * 1.9f * Math.cos(a)).toFloat(), center.y + (r * 1.9f * Math.sin(a)).toFloat()),
                    strokeWidth = w * .045f, cap = StrokeCap.Round)
            }
        }
        if (cloud) {
            val col = Color.White.copy(alpha = .92f)
            drawCircle(col, w * .17f, Offset(w * .42f, h * .55f))
            drawCircle(col, w * .21f, Offset(w * .62f, h * .5f))
            drawCircle(col, w * .15f, Offset(w * .8f, h * .6f))
            drawRoundRect(col, Offset(w * .25f, h * .55f), Size(w * .6f, h * .2f), androidx.compose.ui.geometry.CornerRadius(w * .1f))
        }
        if (rain) repeat(3) { n ->
            val x = w * (.4f + n * .16f)
            drawLine(accent, Offset(x, h * .8f), Offset(x - w * .05f, h * .95f), strokeWidth = w * .04f, cap = StrokeCap.Round)
        }
        if (!sunny && !cloud) drawCircle(accent, w * .2f, Offset(w / 2, h / 2), style = Stroke(w * .05f))
    }
}

// ======================= NOW PLAYING =======================

@Composable
fun NowPlayingCard(
    media: MediaState, surface: Color, fg: Color, muted: Color, accent: Color,
    onPrev: () -> Unit, onToggle: () -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier
) {
    var tick by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(media.isPlaying) {
        while (media.isPlaying) { tick = SystemClock.elapsedRealtime(); kotlinx.coroutines.delay(500) }
    }
    val art: ImageBitmap? = remember(media.albumArt) { media.albumArt?.asImageBitmap() }
    val position = if (media.isPlaying) media.positionMs + ((tick - media.updatedAtMs) * media.speed).toLong() else media.positionMs
    val progress = if (media.durationMs > 0) (position.toFloat() / media.durationMs).coerceIn(0f, 1f) else 0f
    val spin by rememberInfiniteTransition(label = "np").animateFloat(
        .55f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "pulse"
    )
    Box(modifier.clip(RoundedCornerShape(22.dp)).background(surface).border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(22.dp))) {
        if (art != null) {
            Image(art, null, Modifier.matchParentSize().alpha(.55f), contentScale = ContentScale.Crop)
        }
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(surface.copy(alpha = .94f), surface.copy(alpha = .55f), surface.copy(alpha = .86f)))))
        Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(104.dp).clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = .5f), accent.copy(alpha = .12f))))
                    .border(1.dp, accent.copy(alpha = .5f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (art != null) Image(art, "Cover ${media.title}", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Text("♪", color = Color.White, fontSize = 40.sp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(7.dp).alpha(if (media.isPlaying) spin else .4f).background(accent, CircleShape))
                    Text(if (media.isPlaying) "SEDANG DIPUTAR · ${media.source}" else if (media.hasSession) "DIJEDA · ${media.source}" else "NOW PLAYING",
                        color = muted, fontSize = 9.sp, letterSpacing = 1.2.sp, maxLines = 1)
                }
                Text(media.title, color = fg, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(media.artist, color = muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = .12f))) {
                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent, CircleShape))
                }
                Row(Modifier.fillMaxWidth()) {
                    Text(fmt(position), color = muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                    if (media.durationMs > 0) Text(fmt(media.durationMs), color = muted, fontSize = 9.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    TransportButton(Transport.PREV, 38.dp, Color.White.copy(alpha = .10f), fg, onPrev)
                    TransportButton(if (media.isPlaying) Transport.PAUSE else Transport.PLAY, 50.dp, accent, Color.White, onToggle)
                    TransportButton(Transport.NEXT, 38.dp, Color.White.copy(alpha = .10f), fg, onNext)
                }
            }
        }
    }
}

private fun fmt(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%d:%02d", s / 60, s % 60)
}

private enum class Transport { PREV, PLAY, PAUSE, NEXT }

@Composable
private fun TransportButton(kind: Transport, size: androidx.compose.ui.unit.Dp, bg: Color, tint: Color, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .88f else 1f, label = "tb")
    Box(Modifier.size(size).scale(scale).clip(CircleShape).background(bg).clickable(source, null, onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size * .42f)) {
            val w = this.size.width
            val h = this.size.height
            when (kind) {
                Transport.PLAY -> drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(w * .15f, 0f); lineTo(w, h / 2); lineTo(w * .15f, h); close() }, tint)
                Transport.PAUSE -> { drawRect(tint, Offset(w * .1f, 0f), Size(w * .28f, h)); drawRect(tint, Offset(w * .62f, 0f), Size(w * .28f, h)) }
                Transport.NEXT -> { drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(0f, 0f); lineTo(w * .78f, h / 2); lineTo(0f, h); close() }, tint); drawRect(tint, Offset(w * .82f, 0f), Size(w * .16f, h)) }
                Transport.PREV -> { drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(w, 0f); lineTo(w * .22f, h / 2); lineTo(w, h); close() }, tint); drawRect(tint, Offset(0f, 0f), Size(w * .16f, h)) }
            }
        }
    }
}

// ======================= APLIKASI: "AURORA INDEX" =======================

/**
 * Konsep seni "Aurora Index": katalog aplikasi bergaya editorial.
 * Setiap huruf menjadi judul bagian bergaya majalah, tiap ikon duduk di atas ubin kaca
 * dengan cahaya aurora yang hue-nya bergeser mengikuti aksen tema, dan memantul saat ditekan.
 */
@Composable
fun AuroraApps(
    apps: List<Pair<String, String>>, query: String, onQuery: (String) -> Unit, onLaunch: (String) -> Unit,
    surface: Color, panel: Color, fg: Color, muted: Color, accent: Color, modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val icons = remember { mutableStateMapOf<String, ImageBitmap>() }
    LaunchedEffect(apps) {
        withContextIo {
            apps.forEach { (_, pkg) ->
                if (pkg !in icons) runCatching {
                    val d: Drawable = context.packageManager.getApplicationIcon(pkg)
                    icons[pkg] = d.toBitmap(96, 96).asImageBitmap()
                }
            }
        }
    }
    val filtered = remember(apps, query) { apps.filter { it.first.contains(query, true) || it.second.contains(query, true) } }
    val grouped = remember(filtered) { filtered.groupBy { it.first.firstOrNull()?.uppercaseChar()?.takeIf { c -> c.isLetter() } ?: '#' }.toSortedMap() }
    val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(accent.toArgb(), it) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Aurora", color = fg, fontSize = 20.sp, fontWeight = FontWeight.Light)
            Text(" Index", color = accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("${filtered.size} aplikasi", color = muted, fontSize = 10.sp)
        }
        BasicTextField(
            query, onQuery,
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = .07f)).border(1.dp, Color.White.copy(alpha = .10f), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 11.dp),
            singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = 12.sp),
            cursorBrush = Brush.verticalGradient(listOf(accent, accent)),
            decorationBox = { inner -> Box { if (query.isEmpty()) Text("Cari aplikasi…", color = muted, fontSize = 12.sp); inner() } }
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(84.dp), modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            grouped.forEach { (letter, list) ->
                item(span = { GridItemSpan(maxLineSpan) }, key = "h$letter") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(letter.toString(), color = accent, fontSize = 26.sp, fontWeight = FontWeight.Black)
                        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(accent.copy(alpha = .5f), Color.Transparent))))
                    }
                }
                items(list, key = { it.second }) { app ->
                    val i = (app.first.hashCode() and 0x7fffffff) % 5
                    val hue = (hsv[0] + i * 28f) % 360f
                    val glow = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, .55f.coerceAtLeast(hsv[1] * .8f), .95f)))
                    AuroraTile(app.first, icons[app.second], glow, fg) { onLaunch(app.second) }
                }
            }
        }
    }
}

@Composable
private fun AuroraTile(label: String, icon: ImageBitmap?, glow: Color, fg: Color, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .9f else 1f, label = "tile")
    Column(Modifier.scale(scale).clickable(source, null, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(66.dp).clip(RoundedCornerShape(22.dp))
                .background(Brush.radialGradient(listOf(glow.copy(alpha = .42f), glow.copy(alpha = .08f), Color.White.copy(alpha = .04f))))
                .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = .35f), glow.copy(alpha = .15f))), RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) Image(icon, label, Modifier.size(44.dp))
            else Text(label.take(1), color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, color = fg, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

private suspend fun <T> withContextIo(block: suspend () -> T): T =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { block() }
