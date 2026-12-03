package com.nexus.cli.nexusdrawer

import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.cli.MediaRepository
import com.nexus.cli.NexusAppearance
import com.nexus.cli.core.ThemeManager
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LauncherPage { HOME, APPS, NETWORK, MUSIC }
private data class LaunchableApp(val label: String, val packageName: String)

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
    val context = LocalContext.current
    val bg = Color(theme.background)
    val panel = Color(theme.backgroundSecondary)
    val card = Color(theme.surface)
    val accent = Color(NexusAppearance.accents.getOrElse(accentIndex) { theme.accent })
    val primary = Color(theme.textPrimary)
    val secondary = Color(theme.textSecondary)
    var page by remember { mutableStateOf(LauncherPage.HOME) }
    var now by remember { mutableStateOf(Date()) }
    var showAppearance by remember { mutableStateOf(false) }
    var appQuery by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<LaunchableApp>>(emptyList()) }
    val media by MediaRepository.state.collectAsState()
    var networkLabel by remember { mutableStateOf("Memeriksa koneksi…") }
    var networkType by remember { mutableStateOf("NETWORK") }

    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            val cm = context.getSystemService(ConnectivityManager::class.java)
            val network = cm.activeNetwork
            val caps = network?.let { cm.getNetworkCapabilities(it) }
            networkLabel = when {
                caps == null -> "Tidak terhubung"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi terhubung"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Data seluler terhubung"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet terhubung"
                else -> "Terhubung"
            }
            networkType = if (caps == null) "OFFLINE" else "ONLINE"
            delay(5_000)
        }
    }
    LaunchedEffect(page) {
        if (page == LauncherPage.APPS) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            @Suppress("DEPRECATION")
            apps = context.packageManager.queryIntentActivities(intent, 0)
                .map { LaunchableApp(it.loadLabel(context.packageManager).toString(), it.activityInfo.packageName) }
                .filter { it.packageName != context.packageName }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
        }
    }
    val time = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
    val date = remember(now) { SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID")).format(now) }

    Column(Modifier.fillMaxSize().background(bg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NEXUS", color = primary, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("PERSONAL LAUNCHER", color = secondary, fontSize = 9.sp, letterSpacing = 1.5.sp)
            }
            Text("●", color = accent, modifier = Modifier.clip(CircleShape).background(panel).clickable { onAccount() }.padding(12.dp))
        }
        when (page) {
            LauncherPage.HOME -> Row(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Column(Modifier.weight(0.95f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(time, color = primary, fontSize = 52.sp, lineHeight = 56.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
                    Text(date.replaceFirstChar { it.uppercase() }, color = secondary, fontSize = 12.sp)
                    Text("Ruang kerja digital.", color = primary, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                    Text("Launcher, jaringan, terminal, dan media dalam satu workspace.", color = secondary, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        InfoTile("JARINGAN", networkLabel, networkType, accent, panel, primary, secondary, Modifier.weight(1f))
                        InfoTile("MEDIA", if (media.hasSession) media.title else "Tidak ada sesi", if (media.isPlaying) "PLAYING" else "IDLE", accent, panel, primary, secondary, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(panel).clickable { page = LauncherPage.APPS }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("⌕  Cari aplikasi", color = secondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text("OPEN APPS  ›", color = accent, fontSize = 9.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("NEXUS PERSONAL ENVIRONMENT  /  V2", color = secondary, fontSize = 9.sp, letterSpacing = 1.sp)
                }
                Column(Modifier.weight(1.2f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("WORKSPACES", color = secondary, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                    ModuleRow("NEXUS-NET", "Status koneksi dan diagnostik jaringan", "⌁", accent, panel, primary, secondary) { page = LauncherPage.NETWORK }
                    ModuleRow("Terminal", "Shell command workspace", ">_", accent, panel, primary, secondary, onTerminal)
                    ModuleRow("Music", "Kontrol sesi media Android", "♫", accent, panel, primary, secondary) { page = LauncherPage.MUSIC }
                    ModuleRow("Voice Assistant", "Aktifkan push-to-talk", "✧", accent, panel, primary, secondary, onAssistant)
                    ModuleRow("Security Console", "Perintah dan utilitas NEXUS", "◇", accent, panel, primary, secondary, onTools)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onAccount, modifier = Modifier.weight(1f)) { Text("ACCOUNT", fontSize = 10.sp) }
                        OutlinedButton(onClick = onSettings, modifier = Modifier.weight(1f)) { Text("SETTINGS", fontSize = 10.sp) }
                        OutlinedButton(onClick = { showAppearance = !showAppearance }, modifier = Modifier.weight(1f)) { Text("THEME", fontSize = 10.sp) }
                    }
                    if (showAppearance) {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(panel).padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("PILIH TEMA", color = secondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("midnight" to "Midnight", "graphite" to "Graphite", "ocean" to "Ocean", "sage" to "Sage", "plum" to "Plum", "light" to "Light").forEach { (id, label) ->
                                    Text(label, color = if (theme.name == id) accent else primary, fontSize = 9.sp, modifier = Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).background(card).clickable { onThemeChange(id) }.padding(7.dp))
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                NexusAppearance.accents.forEachIndexed { index, value ->
                                    Box(Modifier.size(22.dp).clip(CircleShape).background(Color(value)).border(if (index == accentIndex) 2.dp else 0.dp, primary, CircleShape).clickable { onAccentChange(index) })
                                }
                            }
                        }
                    }
                }
            }
            LauncherPage.APPS -> Column(Modifier.weight(1f).padding(horizontal = 18.dp)) {
                Text("App Drawer", color = primary, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                Text("Aplikasi yang memiliki launcher activity", color = secondary, fontSize = 11.sp)
                BasicTextField(value = appQuery, onValueChange = { appQuery = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).clip(RoundedCornerShape(12.dp)).background(panel).padding(14.dp),
                    textStyle = LocalTextStyle.current.copy(color = primary, fontSize = 14.sp),
                    decorationBox = { inner -> if (appQuery.isEmpty()) Text("Cari aplikasi…", color = secondary); inner() })
                val filtered = apps.filter { it.label.contains(appQuery, true) || it.packageName.contains(appQuery, true) }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(panel).clickable {
                            val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)
                            if (launch != null) context.startActivity(launch)
                        }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = .15f)), contentAlignment = Alignment.Center) { Text(app.label.take(1).uppercase(), color = accent, fontWeight = FontWeight.Bold) }
                            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                                Text(app.label, color = primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(app.packageName, color = secondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("BUKA", color = accent, fontSize = 9.sp)
                        }
                    }
                }
            }
            LauncherPage.NETWORK -> Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("NEXUS-NET", color = primary, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                Text("Status konektivitas yang dilaporkan Android", color = secondary, fontSize = 12.sp)
                InfoTile("STATUS", networkLabel, networkType, accent, panel, primary, secondary, Modifier.fillMaxWidth())
                ModuleRow("Buka pengaturan Wi-Fi", "Kelola jaringan melalui sistem Android", "⌁", accent, panel, primary, secondary) { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                ModuleRow("Buka pengaturan koneksi", "Pengaturan jaringan perangkat", "⚙", accent, panel, primary, secondary) { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
                Text("Catatan: halaman ini menampilkan status koneksi sistem. Fitur pemindaian dan diagnostik NEXUS-NET yang sudah ada tetap tersedia melalui konsol Tools.", color = secondary, fontSize = 11.sp)
                ModuleRow("Buka NEXUS Tools", "Akses panel diagnostik dan perintah NEXUS-NET", "›", accent, panel, primary, secondary, onTools)
            }
            LauncherPage.MUSIC -> Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Music Player", color = primary, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                Text("Kontrol sesi media aktif dari aplikasi musik lain", color = secondary, fontSize = 12.sp)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(panel).padding(20.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(116.dp).clip(RoundedCornerShape(18.dp)).background(accent.copy(alpha = .15f)), contentAlignment = Alignment.Center) { Text("♫", color = accent, fontSize = 54.sp) }
                        Spacer(Modifier.height(16.dp))
                        Text(media.title, color = primary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(media.artist, color = secondary, fontSize = 12.sp)
                        Text(if (media.hasSession) media.source else "Tidak ada sesi media aktif", color = secondary, fontSize = 10.sp)
                        Spacer(Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("|◀", color = primary, fontSize = 25.sp, modifier = Modifier.clickable { MediaRepository.previous() }.padding(8.dp))
                            Text(if (media.isPlaying) "Ⅱ" else "▶", color = accent, fontSize = 32.sp, modifier = Modifier.clickable { MediaRepository.playPause() }.padding(8.dp))
                            Text("▶|", color = primary, fontSize = 25.sp, modifier = Modifier.clickable { MediaRepository.next() }.padding(8.dp))
                        }
                    }
                }
                if (!media.hasAccess) {
                    Text("Aktifkan akses notifikasi NEXUS agar aplikasi dapat membaca sesi media aktif.", color = secondary, fontSize = 11.sp)
                    ModuleRow("Pengaturan akses notifikasi", "Izinkan NEXUS Media", "⚙", accent, panel, primary, secondary) { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                }
                Text("NEXUS mengontrol sesi media Android yang tersedia. Pemutaran file lokal mandiri belum diimplementasikan pada modul ini.", color = secondary, fontSize = 11.sp)
            }
        }
        NavigationBar(containerColor = panel, contentColor = primary, tonalElevation = 0.dp) {
            NavigationBarItem(selected = page == LauncherPage.HOME, onClick = { page = LauncherPage.HOME }, icon = { Text("⌂") }, label = { Text("Home") })
            NavigationBarItem(selected = page == LauncherPage.APPS, onClick = { page = LauncherPage.APPS }, icon = { Text("▦") }, label = { Text("Apps") })
            NavigationBarItem(selected = page == LauncherPage.NETWORK, onClick = { page = LauncherPage.NETWORK }, icon = { Text("⌁") }, label = { Text("Net") })
            NavigationBarItem(selected = page == LauncherPage.MUSIC, onClick = { page = LauncherPage.MUSIC }, icon = { Text("♫") }, label = { Text("Music") })
        }
    }
}

@Composable
private fun InfoTile(label: String, value: String, status: String, accent: Color, panel: Color, primary: Color, secondary: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(panel).padding(13.dp)) {
        Text(label, color = secondary, fontSize = 9.sp, letterSpacing = 1.sp)
        Text(value, color = primary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(status, color = accent, fontSize = 9.sp)
    }
}

@Composable
private fun ModuleRow(title: String, subtitle: String, glyph: String, accent: Color, panel: Color, primary: Color, secondary: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(panel).clickable { onClick() }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(accent.copy(alpha = .13f)), contentAlignment = Alignment.Center) { Text(glyph, color = accent, fontSize = 19.sp) }
        Column(Modifier.padding(start = 11.dp).weight(1f)) {
            Text(title, color = primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = secondary, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text("›", color = accent, fontSize = 22.sp)
    }
}
