package com.cnote.app.util

import com.cnote.app.theme.SeasonType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class CalendarDayBadge(
    val label: String,
    val isSpecial: Boolean // true for holidays & 24 solar terms
)

data class LunarDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val isLeap: Boolean
)

/**
 * 100% offline Chinese Lunar Calendar, Traditional Holidays, Solar Holidays,
 * and 24 Solar Terms calculator (1900 - 2100).
 */
object ChineseCalendarHelper {

    // Standard compressed lunar table for years 1900..2100
    private val LUNAR_INFO = intArrayOf(
        0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2,
        0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977,
        0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970,
        0x06566, 0x0d4a0, 0x0ea50, 0x06e95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950,
        0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557,
        0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5b0, 0x14573, 0x052b0, 0x0a9a8, 0x0e950, 0x06aa0,
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0,
        0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b6a0, 0x195a6,
        0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570,
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x05ac0, 0x0ab60, 0x096d5, 0x092e0,
        0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5,
        0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930,
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530,
        0x05aa0, 0x076a3, 0x096d0, 0x04afb, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45,
        0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0,
        0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6, 0x0ea50, 0x06b20, 0x1a6c4, 0x0aae0,
        0x0a2e0, 0x0d2e3, 0x0c960, 0x0d557, 0x0d4a0, 0x0da50, 0x05d55, 0x056a0, 0x0a6d0, 0x055d4,
        0x052d0, 0x0a9b8, 0x0a950, 0x0b4a0, 0x0b6a6, 0x0ad50, 0x055a0, 0x0aba4, 0x0a5b0, 0x052b0,
        0x0b273, 0x06930, 0x07337, 0x06aa0, 0x0ad50, 0x14b55, 0x04b60, 0x0a570, 0x054e4, 0x0d160,
        0x0e968, 0x0d520, 0x0daa0, 0x16aa6, 0x056d0, 0x04ae0, 0x0a9d4, 0x0a2d0, 0x0d150, 0x0f252,
        0x0d520
    )

    private val SOLAR_TERMS = arrayOf(
        "小寒", "大寒", "立春", "雨水", "惊蛰", "春分",
        "清明", "谷雨", "立夏", "小满", "芒种", "夏至",
        "小暑", "大暑", "立秋", "处暑", "白露", "秋分",
        "寒露", "霜降", "立冬", "小雪", "大雪", "冬至"
    )

    // Minutes from 1900-01-06 02:05 UTC for each of the 24 solar terms
    private val SOLAR_TERM_INFO = longArrayOf(
        0L, 21208L, 42467L, 63836L, 85337L, 107014L,
        128867L, 150921L, 173149L, 195551L, 218072L, 240693L,
        263343L, 285989L, 308563L, 331033L, 353350L, 375494L,
        397447L, 419210L, 440795L, 462224L, 483532L, 504758L
    )

    private val LUNAR_MONTH_NAMES = arrayOf(
        "", "正月", "二月", "三月", "四月", "五月", "六月",
        "七月", "八月", "九月", "十月", "冬月", "腊月"
    )

    private val LUNAR_DAY_NAMES = arrayOf(
        "", "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
    )

    private val SOLAR_HOLIDAYS = mapOf(
        "01-01" to "元旦",
        "02-14" to "情人节",
        "03-08" to "妇女节",
        "03-12" to "植树节",
        "04-01" to "愚人节",
        "05-01" to "劳动节",
        "05-04" to "青年节",
        "06-01" to "儿童节",
        "07-01" to "建党节",
        "08-01" to "建军节",
        "09-10" to "教师节",
        "10-01" to "国庆节",
        "10-31" to "万圣夜",
        "12-24" to "平安夜",
        "12-25" to "圣诞节"
    )

    fun getBadgeForDate(date: LocalDate): CalendarDayBadge {
        // 1. Lunar traditional holiday
        val lunar = solarToLunar(date)
        if (lunar != null) {
            val lunarFestival = getLunarFestival(date, lunar)
            if (lunarFestival != null) {
                return CalendarDayBadge(lunarFestival, isSpecial = true)
            }
        }

        // 2. Solar holiday (fixed & nth weekday)
        val solarFestival = getSolarFestival(date)
        if (solarFestival != null) {
            return CalendarDayBadge(solarFestival, isSpecial = true)
        }

        // 3. 24 Solar Terms
        val term = getSolarTerm(date)
        if (term != null) {
            return CalendarDayBadge(term, isSpecial = true)
        }

        // 4. Regular Lunar day (shows month name on 初一)
        if (lunar != null) {
            val text = if (lunar.day == 1) {
                (if (lunar.isLeap) "闰" else "") + LUNAR_MONTH_NAMES[lunar.month]
            } else {
                LUNAR_DAY_NAMES[lunar.day]
            }
            return CalendarDayBadge(text, isSpecial = false)
        }

        return CalendarDayBadge("", isSpecial = false)
    }

    fun getSolarTerm(date: LocalDate): String? {
        val year = date.year
        if (year !in 1900..2100) return null
        val monthIdx = date.monthValue - 1
        val firstTermIdx = monthIdx * 2
        val secondTermIdx = firstTermIdx + 1

        if (solarTermDayOfMonth(year, firstTermIdx) == date.dayOfMonth) {
            return SOLAR_TERMS[firstTermIdx]
        }
        if (solarTermDayOfMonth(year, secondTermIdx) == date.dayOfMonth) {
            return SOLAR_TERMS[secondTermIdx]
        }
        return null
    }

    fun getSolarTermDate(year: Int, termIndex: Int): LocalDate {
        val safeYear = year.coerceIn(1900, 2100)
        val month = (termIndex / 2) + 1
        val day = solarTermDayOfMonth(safeYear, termIndex)
        return LocalDate.of(safeYear, month, day)
    }

    /**
     * Resolves astronomical Chinese season strictly by the 24 Solar Terms:
     * 立春..立夏 = SPRING, 立夏..立秋 = SUMMER, 立秋..立冬 = AUTUMN, 立冬..next 立春 = WINTER.
     */
    fun getSeasonBySolarTerm(date: LocalDate): SeasonType {
        val year = date.year.coerceIn(1900, 2100)
        val liChun = getSolarTermDate(year, 2)  // 立春
        val liXia = getSolarTermDate(year, 8)   // 立夏
        val liQiu = getSolarTermDate(year, 14)  // 立秋
        val liDong = getSolarTermDate(year, 20) // 立冬
        return when {
            date.isBefore(liChun) -> SeasonType.WINTER
            date.isBefore(liXia) -> SeasonType.SPRING
            date.isBefore(liQiu) -> SeasonType.SUMMER
            date.isBefore(liDong) -> SeasonType.AUTUMN
            else -> SeasonType.WINTER
        }
    }

    /**
     * Returns the most recent (current) 24 Solar Term name for the given date.
     */
    fun getCurrentSolarTermName(date: LocalDate): String {
        val year = date.year.coerceIn(1900, 2100)
        for (i in SOLAR_TERMS.lastIndex downTo 0) {
            if (!date.isBefore(getSolarTermDate(year, i))) {
                return SOLAR_TERMS[i]
            }
        }
        return SOLAR_TERMS.last() // 冬至 from previous December
    }

    fun getLunarDayOfMonth(date: LocalDate): Int = solarToLunar(date)?.day ?: 15

    private fun solarTermDayOfMonth(year: Int, termIndex: Int): Int {
        // Base epoch: 1900-01-06 02:05 UTC in milliseconds = -2208549300000L
        val millis = (31556925974.7 * (year - 1900)).toLong() +
            SOLAR_TERM_INFO[termIndex] * 60_000L - 2208549300000L
        // Shift to UTC+8 (Beijing Time)
        val beijingEpochDay = Math.floorDiv(millis + 8L * 3600_000L, 86_400_000L)
        return LocalDate.ofEpochDay(beijingEpochDay).dayOfMonth
    }

    private fun getSolarFestival(date: LocalDate): String? {
        val mmdd = String.format("%02d-%02d", date.monthValue, date.dayOfMonth)
        SOLAR_HOLIDAYS[mmdd]?.let { return it }

        // Mother's Day: 2nd Sunday of May
        if (date.monthValue == 5 && date.dayOfWeek == DayOfWeek.SUNDAY && date.dayOfMonth in 8..14) {
            return "母亲节"
        }
        // Father's Day: 3rd Sunday of June
        if (date.monthValue == 6 && date.dayOfWeek == DayOfWeek.SUNDAY && date.dayOfMonth in 15..21) {
            return "父亲节"
        }
        // Thanksgiving: 4th Thursday of November
        if (date.monthValue == 11 && date.dayOfWeek == DayOfWeek.THURSDAY && date.dayOfMonth in 22..28) {
            return "感恩节"
        }
        return null
    }

    private fun getLunarFestival(date: LocalDate, lunar: LunarDate): String? {
        if (lunar.isLeap) return null
        // Eve of Chinese New Year (除夕): tomorrow is 正月初一
        val tomorrowLunar = solarToLunar(date.plusDays(1))
        if (tomorrowLunar != null && !tomorrowLunar.isLeap && tomorrowLunar.month == 1 && tomorrowLunar.day == 1) {
            return "除夕"
        }
        return when (lunar.month to lunar.day) {
            1 to 1 -> "春节"
            1 to 15 -> "元宵节"
            2 to 2 -> "龙抬头"
            5 to 5 -> "端午节"
            7 to 7 -> "七夕"
            7 to 15 -> "中元节"
            8 to 15 -> "中秋节"
            9 to 9 -> "重阳节"
            12 to 8 -> "腊八节"
            12 to 23 -> "小年"
            else -> null
        }
    }

    fun solarToLunar(date: LocalDate): LunarDate? {
        if (date.year !in 1900..2100) return null
        val baseDate = LocalDate.of(1900, 1, 31)
        var offset = ChronoUnit.DAYS.between(baseDate, date).toInt()
        if (offset < 0) return null

        var year = 1900
        while (year <= 2100) {
            val yearDays = lunarYearDays(year)
            if (offset < yearDays) break
            offset -= yearDays
            year++
        }
        if (year > 2100) return null

        val leapMonth = leapMonthOfYear(year)
        var isLeap = false
        var month = 1
        while (month <= 12) {
            val monthDays = if (isLeap) leapMonthDays(year) else lunarMonthDays(year, month)
            if (offset < monthDays) break
            offset -= monthDays
            if (leapMonth > 0 && month == leapMonth && !isLeap) {
                isLeap = true
            } else {
                if (isLeap) isLeap = false
                month++
            }
        }
        return LunarDate(year = year, month = month, day = offset + 1, isLeap = isLeap)
    }

    private fun lunarYearDays(year: Int): Int {
        var sum = 348
        val info = LUNAR_INFO[year - 1900]
        var mask = 0x8000
        while (mask > 0x8) {
            if ((info and mask) != 0) sum += 1
            mask = mask shr 1
        }
        return sum + leapMonthDays(year)
    }

    private fun leapMonthOfYear(year: Int): Int = LUNAR_INFO[year - 1900] and 0xf

    private fun leapMonthDays(year: Int): Int {
        return if (leapMonthOfYear(year) != 0) {
            if ((LUNAR_INFO[year - 1900] and 0x10000) != 0) 30 else 29
        } else {
            0
        }
    }

    private fun lunarMonthDays(year: Int, month: Int): Int =
        if ((LUNAR_INFO[year - 1900] and (0x10000 shr month)) != 0) 30 else 29
}
