package com.nexus.cli

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.nexus.cli.nexusnet.WifiSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Locale

/** State hidup yang dibaca UI Compose: cuaca berbasis lokasi dan daftar Wi-Fi latar belakang. */
object NexusLive {
    private val _weather = MutableStateFlow<WeatherInfo?>(null)
    val weather: StateFlow<WeatherInfo?> = _weather.asStateFlow()

    private val _weatherError = MutableStateFlow<String?>(null)
    val weatherError: StateFlow<String?> = _weatherError.asStateFlow()

    private val _wifi = MutableStateFlow(WifiSnapshot())
    val wifi: StateFlow<WifiSnapshot> = _wifi.asStateFlow()

    fun setWeather(info: WeatherInfo?, error: String?) {
        _weather.value = info
        _weatherError.value = error
    }

    fun setWifi(snapshot: WifiSnapshot) {
        _wifi.value = snapshot
    }
}

/** Titik lokasi + nama kota terbaru. Jika izin/lokasi tidak ada, jatuh ke default Jakarta. */
data class NexusPlace(val city: String, val lat: Double, val lon: Double, val isDefault: Boolean)

object NexusLocation {
    private var lastPlace: NexusPlace? = null

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    suspend fun resolve(context: Context): NexusPlace = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val granted = ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val fallback = lastPlace ?: NexusPlace(WeatherRepository.DEFAULT_CITY, WeatherRepository.DEFAULT_LAT, WeatherRepository.DEFAULT_LON, true)
        if (!granted) return@withContext fallback

        val lm = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val best: Location? = runCatching {
            lm.getProviders(true)
                .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.time }
        }.getOrNull()
        best ?: return@withContext fallback

        val previous = lastPlace
        // Lokasi bergeser < 3 km: pakai nama kota lama agar tidak geocode berulang.
        if (previous != null && !previous.isDefault) {
            val result = FloatArray(1)
            Location.distanceBetween(previous.lat, previous.lon, best.latitude, best.longitude, result)
            if (result[0] < 3_000f) return@withContext previous
        }
        val city = runCatching {
            Geocoder(app, Locale.getDefault()).getFromLocation(best.latitude, best.longitude, 1)
                ?.firstOrNull()
                ?.let { it.subAdminArea ?: it.locality ?: it.adminArea }
        }.getOrNull() ?: "Lokasi saya"
        NexusPlace(city, best.latitude, best.longitude, false).also { lastPlace = it }
    }
}
