package com.cnote.app.theme

import com.cnote.app.data.model.PaperStyleId
import com.cnote.app.data.model.StickerPresetId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
