package com.cnote.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ChineseCalendarHelperTest {

    @Test
    fun recognizesMajor2026SolarAndLunarHolidays() {
        assertEquals("元旦", ChineseCalendarHelper.getBadgeForDate(LocalDate.of(2026, 1, 1)).label)
        assertEquals("除夕", ChineseCalendarHelper.getBadgeForDate(LocalDate.of(2026, 2, 16)).label)
        assertEquals("春节", ChineseCalendarHelper.getBadgeForDate(LocalDate.of(2026, 2, 17)).label)
        assertEquals("端午节", ChineseCalendarHelper.getBadgeForDate(LocalDate.of(2026, 6, 19)).label)
        assertEquals("中秋节", ChineseCalendarHelper.getBadgeForDate(LocalDate.of(2026, 9, 25)).label)
        assertEquals("国庆节", ChineseCalendarHelper.getBadgeForDate(LocalDate.of(2026, 10, 1)).label)
        assertEquals("圣诞节", ChineseCalendarHelper.getBadgeForDate(LocalDate.of(2026, 12, 25)).label)
    }

    @Test
    fun recognizes2026SolarTerms() {
        assertEquals("清明", ChineseCalendarHelper.getSolarTerm(LocalDate.of(2026, 4, 5)))
        val decSolstice = ChineseCalendarHelper.getSolarTerm(LocalDate.of(2026, 12, 22))
            ?: ChineseCalendarHelper.getSolarTerm(LocalDate.of(2026, 12, 21))
        assertEquals("冬至", decSolstice)
        assertTrue(ChineseCalendarHelper.getBadgeForDate(LocalDate.of(2026, 4, 5)).isSpecial)
    }
}
