package com.nexus.cli.nexusdrawer

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue

/** Ikon dock digambar sendiri (tanpa dependensi icon pack). */
enum class DockIcon { HOME, TERMINAL, NETWORK, ACCOUNT, SETTINGS }

private val ItemSize = 40.dp
private val ItemGap = 6.dp

/**
 * Dock vertikal kecil bergaya glassmorphism: hanya ikon, tanpa teks.
 * - Ketuk ikon untuk pindah halaman.
 * - Geser (scroll) vertikal pada dock untuk pindah halaman satu per satu.
 * - Pil bercahaya meluncur (animasi pegas) menandai halaman aktif.
 */
@Composable
fun NexusDock(
    icons: List<DockIcon>,
    labels: List<String>,
    selected: Int,
    accent: Color,
    glass: Color,
    idle: Color,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val step = ItemSize + ItemGap
    val indicatorY by animateDpAsState(
        targetValue = step * selected,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "dock-indicator"
    )
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .width(56.dp)
            .height(step * icons.size - ItemGap + 16.dp)
            .shadow(14.dp, shape, ambientColor = accent.copy(alpha = .35f), spotColor = accent.copy(alpha = .35f))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(glass.copy(alpha = .62f), glass.copy(alpha = .38f))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .28f), accent.copy(alpha = .10f))), shape)
            .padding(8.dp)
            .pointerInput(icons.size, selected) {
                var acc = 0f
                detectVerticalDragGestures(
                    onDragStart = { acc = 0f },
                    onVerticalDrag = { change, delta ->
                        change.consume()
                        acc += delta
                        val threshold = 36.dp.toPx()
                        if (acc > threshold && selected < icons.lastIndex) { onSelect(selected + 1); acc = 0f }
                        else if (acc < -threshold && selected > 0) { onSelect(selected - 1); acc = 0f }
                    }
                )
            }
    ) {
        Box(
            Modifier.offset(y = indicatorY).size(ItemSize)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(accent.copy(alpha = .55f), accent.copy(alpha = .16f))))
                .border(1.dp, accent.copy(alpha = .6f), CircleShape)
        )
        icons.forEachIndexed { i, icon ->
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier.offset(y = step * i).size(ItemSize).clip(CircleShape)
                    .semantics { contentDescription = labels.getOrElse(i) { "" } }
                    .clickable(interactionSource = interaction, indication = null) { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                DockGlyph(icon, if (i == selected) Color.White else idle, Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun DockGlyph(icon: DockIcon, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val s = Stroke(width = size.minDimension * .10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        when (icon) {
            DockIcon.HOME -> {
                val p = Path().apply {
                    moveTo(w * .08f, h * .48f); lineTo(w * .5f, h * .12f); lineTo(w * .92f, h * .48f)
                    moveTo(w * .2f, h * .42f); lineTo(w * .2f, h * .88f); lineTo(w * .8f, h * .88f); lineTo(w * .8f, h * .42f)
                }
                drawPath(p, color, style = s)
                drawRect(color, Offset(w * .43f, h * .62f), Size(w * .14f, h * .26f))
            }
            DockIcon.TERMINAL -> {
                val p = Path().apply {
                    moveTo(w * .12f, h * .24f); lineTo(w * .42f, h * .5f); lineTo(w * .12f, h * .76f)
                    moveTo(w * .54f, h * .78f); lineTo(w * .9f, h * .78f)
                }
                drawPath(p, color, style = s)
            }
            DockIcon.NETWORK -> wifiGlyph(color, s)
            DockIcon.ACCOUNT -> {
                drawCircle(color, w * .2f, Offset(w * .5f, h * .32f), style = s)
                val p = Path().apply {
                    moveTo(w * .14f, h * .9f)
                    cubicTo(w * .14f, h * .55f, w * .86f, h * .55f, w * .86f, h * .9f)
                }
                drawPath(p, color, style = s)
            }
            DockIcon.SETTINGS -> {
                val c = Offset(w / 2, h / 2)
                drawCircle(color, w * .17f, c, style = s)
                repeat(8) { n ->
                    val a = Math.toRadians(n * 45.0)
                    val inner = w * .30f
                    val outer = w * .43f
                    drawLine(
                        color,
                        Offset(c.x + (inner * Math.cos(a)).toFloat(), c.y + (inner * Math.sin(a)).toFloat()),
                        Offset(c.x + (outer * Math.cos(a)).toFloat(), c.y + (outer * Math.sin(a)).toFloat()),
                        strokeWidth = size.minDimension * .12f, cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

private fun DrawScope.wifiGlyph(color: Color, stroke: Stroke) {
    val cx = size.width / 2
    val base = size.height * .82f
    listOf(.78f, .52f, .26f).forEach { r ->
        val rad = size.width * r * .62f
        drawArc(
            color, startAngle = 225f, sweepAngle = 90f, useCenter = false,
            topLeft = Offset(cx - rad, base - rad), size = Size(rad * 2, rad * 2), style = stroke
        )
    }
    drawCircle(color, size.width * .06f, Offset(cx, base))
}

/** Dipakai di halaman lain (daftar Wi-Fi) untuk menggambar batang sinyal. */
@Composable
fun SignalBars(dbm: Int, color: Color, dim: Color, modifier: Modifier = Modifier) {
    val level = when { dbm >= -55 -> 4; dbm >= -67 -> 3; dbm >= -78 -> 2; dbm >= -88 -> 1; else -> 0 }
    Canvas(modifier) {
        val barW = size.width / 7f
        repeat(4) { i ->
            val bh = size.height * (i + 1) / 4f
            drawRoundRect(
                if (i < level) color else dim,
                Offset(i * barW * 1.8f, size.height - bh), Size(barW, bh),
                androidx.compose.ui.geometry.CornerRadius(barW / 2)
            )
        }
    }
}
