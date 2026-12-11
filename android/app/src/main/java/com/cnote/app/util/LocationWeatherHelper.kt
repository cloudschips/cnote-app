package com.cnote.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import com.cnote.app.theme.AtmosphereWeather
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

    const val CHENGDU_LAT = 30.5728
    const val CHENGDU_LON = 104.0668

    /**
     * Extracts concise city name for compact title-bar display while preserving full detail in DB.
     */
    fun extractCityDisplay(fullLocation: String): String {
        val trimmed = fullLocation.trim()
        if (trimmed.isEmpty()) return ""
        val parts = trimmed.split("·", " ", ",", "，").map { it.trim() }.filter { it.isNotEmpty() }
        // Prefer segment ending in 市 / 州 / 盟 / 地区
        parts.firstOrNull {
            it.endsWith("市") || it.endsWith("自治州") || it.endsWith("地区")
        }?.let { return it }
        // Regex match for XX市 inside full address string
        Regex("""[\u4e00-\u9fa5]{2,8}市""").find(trimmed)?.value?.let { return it }
        return parts.firstOrNull()?.take(6) ?: trimmed.take(6)
    }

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

    suspend fun fetchAtmosphereWeatherByCoords(lat: Double, lon: Double): AtmosphereWeather? =
        withContext(Dispatchers.IO) {
            runCatching {
                val urlStr =
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=weather_code,wind_speed_10m&timezone=auto"
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    requestMethod = "GET"
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val current = JSONObject(body).getJSONObject("current")
                val code = current.optInt("weather_code", 0)
                val windSpeed = current.optDouble("wind_speed_10m", 0.0)
                mapWmoToAtmosphereWeather(code, windSpeed)
            }.getOrNull()
        }

    fun mapWmoToAtmosphereWeather(code: Int, windSpeedKmh: Double = 0.0): AtmosphereWeather = when (code) {
        95, 96, 99 -> AtmosphereWeather.THUNDER
        71, 73, 75, 77, 85, 86 -> AtmosphereWeather.SNOW
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> AtmosphereWeather.RAIN
        45, 48 -> AtmosphereWeather.FOG
        3 -> if (windSpeedKmh >= 26.0) AtmosphereWeather.WINDY else AtmosphereWeather.OVERCAST
        1, 2 -> if (windSpeedKmh >= 26.0) AtmosphereWeather.WINDY else AtmosphereWeather.CLOUDY
        0 -> if (windSpeedKmh >= 28.0) AtmosphereWeather.WINDY else AtmosphereWeather.CLEAR
        else -> AtmosphereWeather.CLOUDY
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
