package com.cnote.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

data class AutoLocationResult(
    val latitude: Double,
    val longitude: Double,
    val displayName: String
)

data class WeatherOption(
    val icon: String,
    val label: String
)

object LocationWeatherHelper {

    val WEATHER_OPTIONS: List<WeatherOption> = listOf(
        WeatherOption("☀️", "晴"),
        WeatherOption("🌤️", "多云"),
        WeatherOption("⛅", "阴"),
        WeatherOption("🌦️", "阵雨"),
        WeatherOption("🌧️", "小雨"),
        WeatherOption("⛈️", "雷雨"),
        WeatherOption("🌨️", "小雪"),
        WeatherOption("❄️", "雪"),
        WeatherOption("🌫️", "雾"),
        WeatherOption("🌬️", "大风"),
        WeatherOption("🌈", "彩虹"),
        WeatherOption("🌙", "晴夜")
    )

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): AutoLocationResult? =
        withContext(Dispatchers.IO) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return@withContext null

            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            var best: Location? = null
            for (provider in providers) {
                val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
                if (best == null || loc.time > best.time) {
                    best = loc
                }
            }
            val location = best ?: return@withContext null
            val name = reverseGeocode(context, location.latitude, location.longitude)
                ?: String.format(Locale.US, "%.4f, %.4f", location.latitude, location.longitude)
            AutoLocationResult(location.latitude, location.longitude, name)
        }

    @Suppress("DEPRECATION")
    suspend fun reverseGeocode(context: Context, lat: Double, lon: Double): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale.CHINA)
                val addresses = geocoder.getFromLocation(lat, lon, 1)
                val addr = addresses?.firstOrNull() ?: return@runCatching null
                val parts = listOfNotNull(
                    addr.locality ?: addr.adminArea,
                    addr.subLocality,
                    addr.thoroughfare ?: addr.featureName
                ).distinct().filter { it.isNotBlank() }
                if (parts.isNotEmpty()) parts.joinToString("·") else addr.getAddressLine(0)
            }.getOrNull()
        }

    suspend fun fetchWeatherByCoords(lat: Double, lon: Double): WeatherOption? =
        withContext(Dispatchers.IO) {
            runCatching {
                val urlStr =
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=weather_code,temperature_2m&timezone=auto"
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    requestMethod = "GET"
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val current = JSONObject(body).getJSONObject("current")
                val code = current.optInt("weather_code", 0)
                val temp = current.optDouble("temperature_2m", Double.NaN)
                val base = mapWmoCode(code)
                val label = if (!temp.isNaN()) "${base.label} ${temp.roundToInt()}°C" else base.label
                WeatherOption(base.icon, label)
            }.getOrNull()
        }

    private fun mapWmoCode(code: Int): WeatherOption = when (code) {
        0 -> WeatherOption("☀️", "晴")
        1, 2 -> WeatherOption("🌤️", "多云")
        3 -> WeatherOption("⛅", "阴")
        45, 48 -> WeatherOption("🌫️", "雾")
        51, 53, 55, 80, 81 -> WeatherOption("🌦️", "阵雨")
        61, 63, 65, 82 -> WeatherOption("🌧️", "雨")
        71, 73, 75, 77, 85, 86 -> WeatherOption("❄️", "雪")
        95, 96, 99 -> WeatherOption("⛈️", "雷雨")
        else -> WeatherOption("🌤️", "多云")
    }
}
