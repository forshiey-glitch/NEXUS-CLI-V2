package com.nexus.cli.nexusdrawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.cli.NexusAppearance
import com.nexus.cli.core.ThemeManager
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LauncherAction(val title: String, val subtitle: String, val glyph: String)

@Composable
fun LauncherHome(
    theme: ThemeManager.ThemeConfig,
    accentIndex: Int,
    onAccentChange: (Int) -> Unit,
    onThemeChange: (String) -> Unit,
    onTerminal: () -> Unit,
    onAssistant: () -> Unit,
    onTools: () -> Unit,
    onAccount: () -> Unit,
    onSettings: () -> Unit
) {
    val bg = Color(theme.background)
    val panel = Color(theme.backgroundSecondary)
    val card = Color(theme.surface)
    val accent = Color(NexusAppearance.accents.getOrElse(accentIndex) { theme.accent })
    val primary = Color(theme.textPrimary)
    val secondary = Color(theme.textSecondary)
    var now by remember { mutableStateOf(Date()) }
    var showAppearance by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(30_000) } }
    val time = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
    val date = remember(now) { SimpleDateFormat("EEEE, d MMMM", Locale("id", "ID")).format(now) }

    Column(
        Modifier.fillMaxSize().background(bg).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NEXUS", color = primary, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("PERSONAL LAUNCHER", color = secondary, fontSize = 9.sp, letterSpacing = 1.5.sp)
            }
            Box(Modifier.clip(CircleShape).background(panel).clickable { onAccount() }.padding(11.dp)) {
                Text("●", color = accent, fontSize = 15.sp)
            }
        }

        Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Text(time, color = primary, fontSize = 58.sp, lineHeight = 62.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
            Text(date.replaceFirstChar { it.uppercase() }, color = secondary, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            Text("Ruang kerja digitalmu.", color = primary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Text("Semua yang kamu butuhkan, dalam satu tempat.", color = secondary, fontSize = 12.sp)
        }

        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(panel).border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(16.dp)).clickable { onTerminal() }.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("⌕", color = secondary, fontSize = 22.sp)
            Spacer(Modifier.width(10.dp))
            Text("Cari aplikasi atau fitur…", color = secondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("⌘ K", color = secondary.copy(alpha = .8f), fontSize = 10.sp)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatusTile("PERANGKAT", "Android", "◈", accent, panel, primary, secondary, Modifier.weight(1f))
            StatusTile("SISTEM", "Siap digunakan", "✓", accent, panel, primary, secondary, Modifier.weight(1f))
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Akses cepat", color = primary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Semua fitur  ›", color = accent, fontSize = 11.sp, modifier = Modifier.clickable { onTools() })
        }
        val actions = listOf(
            LauncherAction("Assistant", "Bicara dengan NEXUS", "✧"),
            LauncherAction("Terminal", "Perintah dan shell", "›_"),
            LauncherAction("Security Tools", "Alat keamanan", "◇"),
            LauncherAction("Memori", "Catatan tersimpan", "▤")
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionCard(actions[0], accent, panel, primary, secondary, Modifier.weight(1f)) { onAssistant() }
                ActionCard(actions[1], accent, panel, primary, secondary, Modifier.weight(1f)) { onTerminal() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionCard(actions[2], accent, panel, primary, secondary, Modifier.weight(1f)) { onTools() }
                ActionCard(actions[3], accent, panel, primary, secondary, Modifier.weight(1f)) { onAccount() }
            }
        }

        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(panel).clickable { showAppearance = !showAppearance }.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tampilan & tema", color = primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Atur warna aksen dan suasana launcher", color = secondary, fontSize = 11.sp)
            }
            Text(if (showAppearance) "⌃" else "⌄", color = accent, fontSize = 20.sp)
        }
        if (showAppearance) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(panel).padding(15.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Text("PILIH TEMA", color = secondary, fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                val themes = listOf("midnight" to "Midnight", "graphite" to "Graphite", "ocean" to "Ocean", "sage" to "Sage", "plum" to "Plum", "light" to "Light")
                themes.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (id, label) ->
                            val selected = theme.name == id || (id == "midnight" && theme.name == "cyberpunk")
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (selected) accent.copy(alpha = .17f) else card).border(1.dp, if (selected) accent else Color.White.copy(alpha = .07f), RoundedCornerShape(11.dp)).clickable { onThemeChange(id) }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(label, color = if (selected) accent else primary, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                            }
                        }
                    }
                }
                Text("WARNA AKSEN", color = secondary, fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    NexusAppearance.accents.forEachIndexed { index, value ->
                        val color = Color(value)
                        Box(Modifier.size(28.dp).clip(CircleShape).background(color).border(if (index == accentIndex) 3.dp else 1.dp, if (index == accentIndex) primary else Color.White.copy(alpha = .25f), CircleShape).clickable { onAccentChange(index) })
                    }
                }
                Text("Pilihan tema dan aksen disimpan otomatis.", color = secondary, fontSize = 10.sp)
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            BottomItem("⌂", "Beranda", accent, primary) {}
            BottomItem("▦", "Tools", secondary, secondary) { onTools() }
            BottomItem("✧", "Assistant", secondary, secondary) { onAssistant() }
            BottomItem("⚙", "Pengaturan", secondary, secondary) { onSettings() }
        }
        Text("NEXUS-CLI V2  •  ANDROID LAUNCHER", color = secondary.copy(alpha = .65f), fontSize = 9.sp, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun StatusTile(label: String, value: String, glyph: String, accent: Color, panel: Color, primary: Color, secondary: Color, modifier: Modifier) {
    Row(modifier.clip(RoundedCornerShape(15.dp)).background(panel).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(glyph, color = accent, fontSize = 18.sp)
        Spacer(Modifier.width(9.dp))
        Column {
            Text(label, color = secondary, fontSize = 8.sp, letterSpacing = .8.sp)
            Text(value, color = primary, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ActionCard(action: LauncherAction, accent: Color, panel: Color, primary: Color, secondary: Color, modifier: Modifier, onClick: () -> Unit) {
    Row(modifier.clip(RoundedCornerShape(16.dp)).background(panel).clickable { onClick() }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
            Text(action.glyph, color = accent, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(action.title, color = primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(action.subtitle, color = secondary, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BottomItem(glyph: String, label: String, tint: Color, text: Color, onClick: () -> Unit) {
    Column(Modifier.clickable { onClick() }.padding(horizontal = 8.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(glyph, color = tint, fontSize = 20.sp)
        Text(label, color = text, fontSize = 9.sp)
    }
}
