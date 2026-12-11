package com.cnote.app.theme

import androidx.compose.runtime.staticCompositionLocalOf
import com.cnote.app.util.ChineseCalendarHelper
import java.time.LocalDateTime

enum class SeasonType(val wireId: String, val displayName: String, val emoji: String) {
    SPRING("spring", "春", "🌸"),
    SUMMER("summer", "夏", "🌿"),
    AUTUMN("autumn", "秋", "🍁"),
    WINTER("winter", "冬", "❄️");

    companion object {
        fun fromWireId(raw: String?): SeasonType? =
            entries.firstOrNull { it.wireId == raw }
    }
}

enum class DayPeriodType(
    val wireId: String,
    val displayName: String,
    val emoji: String,
    val isDarkSky: Boolean,
    val representativeHour: Float
) {
    MORNING("morning", "早晨", "🌅", false, 7.5f),
    NOON("noon", "中午", "☀️", false, 12.0f),
    AFTERNOON("afternoon", "下午", "🌤️", false, 15.5f),
    DUSK("dusk", "傍晚", "🌇", false, 18.4f),
    NIGHT("night", "夜间", "🌙", true, 21.8f),
    DAWN("dawn", "凌晨", "🌌", true, 3.2f);

    companion object {
        fun fromWireId(raw: String?): DayPeriodType? =
            entries.firstOrNull { it.wireId == raw }

        fun fromHour(hour: Int): DayPeriodType = when (hour) {
            in 0..4 -> DAWN
            in 5..9 -> MORNING
            in 10..13 -> NOON
            in 14..16 -> AFTERNOON
            in 17..19 -> DUSK
            else -> NIGHT
        }
    }
}

enum class AtmosphereWeather(val wireId: String, val displayName: String, val emoji: String) {
    CLEAR("clear", "晴", "☀️"),
    CLOUDY("cloudy", "多云", "⛅"),
    OVERCAST("overcast", "阴", "☁️"),
    RAIN("rain", "雨", "🌧️"),
    THUNDER("thunder", "雷雨", "⛈️"),
    SNOW("snow", "雪", "🌨️"),
    FOG("fog", "雾", "🌫️"),
    WINDY("windy", "风", "🌬️");

    companion object {
        fun fromWireId(raw: String?): AtmosphereWeather? =
            entries.firstOrNull { it.wireId == raw }
    }
}

data class AtmosphereState(
    val isActive: Boolean = false,
    val season: SeasonType = SeasonType.SPRING,
    val solarTermName: String = "",
    val dayPeriod: DayPeriodType = DayPeriodType.MORNING,
    val weather: AtmosphereWeather = AtmosphereWeather.CLEAR,
    val celestialProgress: Float = 0.5f, // 0f..1f across visible sky arc (sun in day, moon in night/dawn)
    val lunarDay: Int = 15,
    val isDark: Boolean = false,
    val isOverridden: Boolean = false
) {
    val isSnowy: Boolean
        get() = isActive && (weather == AtmosphereWeather.SNOW)

    val hasSnowAccumulation: Boolean
        get() = isActive && (season == SeasonType.WINTER || weather == AtmosphereWeather.SNOW)

    val isRainy: Boolean
        get() = isActive && (weather == AtmosphereWeather.RAIN || weather == AtmosphereWeather.THUNDER)
}

val LocalCnoteAtmosphere = staticCompositionLocalOf { AtmosphereState() }

object AtmosphereEngine {
    const val THEME_ID_FOUR_SEASONS = "four_seasons"
    const val THEME_ID_MULTI_COLOR = "multi_color"

    fun resolve(
        themeId: String,
        seasonOverride: String?,
        periodOverride: String?,
        weatherOverride: String?,
        cachedWeatherWireId: String?,
        now: LocalDateTime = LocalDateTime.now()
    ): AtmosphereState {
        val active = themeId == THEME_ID_FOUR_SEASONS
        val date = now.toLocalDate()
        val liveSeason = ChineseCalendarHelper.getSeasonBySolarTerm(date)
        val solarTermName = ChineseCalendarHelper.getCurrentSolarTermName(date)
        val lunarDay = ChineseCalendarHelper.getLunarDayOfMonth(date)

        val ovSeason = SeasonType.fromWireId(seasonOverride)
        val ovPeriod = DayPeriodType.fromWireId(periodOverride)
        val ovWeather = AtmosphereWeather.fromWireId(weatherOverride)

        val season = ovSeason ?: liveSeason
        val period = ovPeriod ?: DayPeriodType.fromHour(now.hour)
        val weather = ovWeather ?: AtmosphereWeather.fromWireId(cachedWeatherWireId) ?: AtmosphereWeather.CLEAR

        val effectiveHour = if (ovPeriod != null) {
            ovPeriod.representativeHour
        } else {
            now.hour + now.minute / 60f
        }

        // Compute normalized arc position (0..1 left-to-right across sky)
        val celestialProgress = if (!period.isDarkSky) {
            // Daytime sun arc: 05:00 (0.0) -> 12:30 (0.5) -> 20:00 (1.0)
            ((effectiveHour - 5.0f) / 15.0f).coerceIn(0.06f, 0.94f)
        } else {
            // Night/Dawn moon arc: 20:00 (0.0) -> 00:30 (0.5) -> 05:00 (1.0)
            val shifted = if (effectiveHour >= 20f) effectiveHour - 20f else effectiveHour + 4f
            (shifted / 9.0f).coerceIn(0.08f, 0.92f)
        }

        val isDark = period.isDarkSky

        return AtmosphereState(
            isActive = active,
            season = season,
            solarTermName = solarTermName,
            dayPeriod = period,
            weather = weather,
            celestialProgress = celestialProgress,
            lunarDay = lunarDay,
            isDark = isDark,
            isOverridden = ovSeason != null || ovPeriod != null || ovWeather != null
        )
    }
}
