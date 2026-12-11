package com.cnote.app.theme

import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.data.model.PaperStyleId
import com.cnote.app.data.model.QuickFontShortcut
import com.cnote.app.data.model.StickerPresetId
import com.cnote.app.data.model.TagBoxStyleId
import com.cnote.app.data.model.TagCatalog
import com.cnote.app.util.DiarySearchHelper
import com.cnote.app.util.LocationWeatherHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class ThemeAndStickerModelTest {

    @Test
    fun allSixStickerPresets_haveEmojiSampleTextAndDefaults() {
        assertEquals(6, StickerPresetId.entries.size)
        StickerPresetId.entries.forEach { preset ->
            assertEquals(preset, StickerPresetId.fromWireId(preset.wireId))
            assertTrue(preset.emoji.isNotBlank())
            assertTrue(preset.sampleText.isNotBlank())
            val style = preset.defaultStyle()
            assertEquals(preset.wireId, style.preset)
            assertTrue(style.fontFamily.isNotBlank())
            assertTrue(style.fontSize > 0f)
        }
    }

    @Test
    fun usedTags_derivedFromSavedDiariesOnly_andLegacyDecodeCompatible() {
        val d1 = TagCatalog.encodeTags(listOf("日常", "旅行")) to 100L
        val d2 = TagCatalog.encodeTags(listOf("美食")) to 300L
        val d3 = TagCatalog.encodeTags(listOf("日常")) to 400L
        // Legacy object format from earlier DB rows still decodes cleanly
        val d4 = """[{"name":"旅行","colorHex":"#10B981"}]""" to 500L

        val used = TagCatalog.deriveUsedTagsFromDiaries(listOf(d1, d2, d3, d4))

        // 旅行 (2, 500) > 日常 (2, 400) > 美食 (1, 300)
        assertEquals(listOf("旅行", "日常", "美食"), used.map { it.name })
        assertEquals(2, used[0].useCount)

        // When d2 is deleted, "美食" is no longer present in saved diaries
        val afterDelete = TagCatalog.deriveUsedTagsFromDiaries(listOf(d1, d3, d4))
        assertEquals(listOf("旅行", "日常"), afterDelete.map { it.name })

        assertEquals(6, TagBoxStyleId.entries.size)
        TagBoxStyleId.entries.forEach { st ->
            assertEquals(st, TagBoxStyleId.fromWireId(st.wireId))
        }
        assertEquals("", TagCatalog.normalizeOptionalHex("bad"))
        assertEquals("#10B981", TagCatalog.normalizeOptionalHex("10b981"))
    }

    @Test
    fun cityExtraction_returnsCityOnlyWhileKeepingFullStorage() {
        assertEquals("成都市", LocationWeatherHelper.extractCityDisplay("四川省·成都市·武侯区·锦里"))
        assertEquals("上海市", LocationWeatherHelper.extractCityDisplay("上海市·静安区·南京西路"))
        assertEquals("咖啡馆", LocationWeatherHelper.extractCityDisplay("咖啡馆"))
        assertEquals("", LocationWeatherHelper.extractCityDisplay("   "))
    }

    @Test
    fun quickFontShortcut_carriesFullStyleConfig() {
        val defaultQf = QuickFontShortcut(
            fontCssFamily = "CnoteHei",
            fontDisplayName = "黑体",
            emojiIcon = "✏️"
        )
        assertFalse(defaultQf.bold)
        assertFalse(defaultQf.italic)

        val qf = QuickFontShortcut(
            fontCssFamily = "CnoteKai",
            fontDisplayName = "楷体",
            emojiIcon = "🖋️",
            fontSize = 19,
            textColor = "#FF3B6B",
            highlightColor = "#FFF2AD",
            bold = true,
            italic = true
        )
        assertEquals(19, qf.fontSize)
        assertEquals("#FF3B6B", qf.textColor)
        assertEquals("#FFF2AD", qf.highlightColor)
        assertTrue(qf.bold)
        assertTrue(qf.italic)
    }

    @Test
    fun allFivePaperStyles_mapRoundTrip() {
        assertEquals(5, PaperStyleId.entries.size)
        PaperStyleId.entries.forEach { style ->
            assertEquals(style, PaperStyleId.fromWireId(style.wireId))
        }
    }

    @Test
    fun multiColorTheme_cyclesPalettesAndSupportsLightDark() {
        assertEquals(6, CnoteThemes.MULTI_COLOR_PALETTES.size)
        val first = CnoteThemes.resolveTheme("multi_color", paletteIndex = 0, darkMode = false)
        assertFalse(first.isDark)
        assertEquals(0, first.paletteIndex)

        val wrapped = CnoteThemes.resolveTheme("multi_color", paletteIndex = 6, darkMode = false)
        assertEquals(0, wrapped.paletteIndex)

        val dark = CnoteThemes.resolveTheme("multi_color", paletteIndex = 1, darkMode = true)
        assertTrue(dark.isDark)
        assertEquals(1, dark.paletteIndex)
        assertTrue(dark.toPaperThemeJson().contains("\"isDark\":true"))
    }

    @Test
    fun fourSeasonsAtmosphere_resolvesRealTimeAndOverridesCleanly() {
        val liveWinterAfternoon = AtmosphereEngine.resolve(
            themeId = AtmosphereEngine.THEME_ID_FOUR_SEASONS,
            seasonOverride = null,
            periodOverride = null,
            weatherOverride = null,
            cachedWeatherWireId = "snow",
            now = LocalDateTime.of(2026, 12, 11, 15, 30)
        )
        assertTrue(liveWinterAfternoon.isActive)
        assertEquals(SeasonType.WINTER, liveWinterAfternoon.season)
        assertEquals(DayPeriodType.AFTERNOON, liveWinterAfternoon.dayPeriod)
        assertEquals(AtmosphereWeather.SNOW, liveWinterAfternoon.weather)
        assertTrue(liveWinterAfternoon.hasSnowAccumulation)
        assertFalse(liveWinterAfternoon.isDark)
        assertFalse(liveWinterAfternoon.isOverridden)

        val overridden = AtmosphereEngine.resolve(
            themeId = AtmosphereEngine.THEME_ID_FOUR_SEASONS,
            seasonOverride = "spring",
            periodOverride = "night",
            weatherOverride = "rain",
            cachedWeatherWireId = "snow",
            now = LocalDateTime.of(2026, 12, 11, 15, 30)
        )
        assertEquals(SeasonType.SPRING, overridden.season)
        assertEquals(DayPeriodType.NIGHT, overridden.dayPeriod)
        assertEquals(AtmosphereWeather.RAIN, overridden.weather)
        assertTrue(overridden.isDark)
        assertTrue(overridden.isRainy)
        assertTrue(overridden.isOverridden)

        val spec = CnoteThemes.resolveFourSeasonsTheme(overridden)
        assertTrue(spec.isDark)
        assertEquals("transparent", spec.canvasBackgroundHex)
        assertEquals(AtmosphereWeather.THUNDER, LocationWeatherHelper.mapWmoToAtmosphereWeather(95))
        assertEquals(AtmosphereWeather.WINDY, LocationWeatherHelper.mapWmoToAtmosphereWeather(0, 32.0))

        // Verify UI palette adapts across DayPeriod (noon vs dusk) while staying decoupled from Weather
        val springNoonClear = CnoteThemes.resolveFourSeasonsTheme(
            AtmosphereEngine.resolve(AtmosphereEngine.THEME_ID_FOUR_SEASONS, "spring", "noon", "clear", null)
        )
        val springDuskClear = CnoteThemes.resolveFourSeasonsTheme(
            AtmosphereEngine.resolve(AtmosphereEngine.THEME_ID_FOUR_SEASONS, "spring", "dusk", "clear", null)
        )
        val springNoonRain = CnoteThemes.resolveFourSeasonsTheme(
            AtmosphereEngine.resolve(AtmosphereEngine.THEME_ID_FOUR_SEASONS, "spring", "noon", "rain", null)
        )
        assertFalse(springNoonClear.surface == springDuskClear.surface)
        assertEquals(springNoonClear.primary, springNoonRain.primary)
        assertEquals(springNoonClear.surface, springNoonRain.surface)
    }

    @Test
    fun diarySearchHelper_filtersByFullContentAndTags() {
        val d1 = DiaryEntity(
            id = "1",
            entryDate = "2026-12-10",
            title = "周末散步",
            contentJson = """{"type":"doc","content":[{"type":"paragraph","content":[{"type":"text","text":"在玉林路喝了手冲咖啡"}]}]}""",
            plainTextPreview = "短预览",
            wordCount = 10,
            tagsJson = TagCatalog.encodeTags(listOf("日常", "咖啡")),
            createdAt = 100L,
            updatedAt = 100L
        )
        val d2 = DiaryEntity(
            id = "2",
            entryDate = "2026-12-11",
            title = "春熙路夜游",
            contentJson = """{"type":"doc","content":[{"type":"paragraph","content":[{"type":"text","text":"吃了火锅"}]}]}""",
            plainTextPreview = "吃了火锅",
            wordCount = 4,
            tagsJson = TagCatalog.encodeTags(listOf("美食", "日常")),
            createdAt = 200L,
            updatedAt = 200L
        )
        val all = listOf(d1, d2)

        // Matches deep text inside contentJson even if not in plainTextPreview
        assertEquals(listOf("1"), DiarySearchHelper.filterDiaries(all, "玉林路", emptySet()).map { it.id })
        // Tag-only filter returns newest date first
        assertEquals(listOf("2", "1"), DiarySearchHelper.filterDiaries(all, "", setOf("日常")).map { it.id })
        // Combined multi-tag + keyword filter
        assertEquals(listOf("1"), DiarySearchHelper.filterDiaries(all, "咖啡", setOf("日常", "咖啡")).map { it.id })
        assertTrue(DiarySearchHelper.filterDiaries(all, "火锅", setOf("咖啡")).isEmpty())
    }
}
