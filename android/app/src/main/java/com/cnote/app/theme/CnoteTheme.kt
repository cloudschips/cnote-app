package com.cnote.app.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDateTime

@Serializable
data class PaperThemeBridgePayload(
    val paperBackground: String,
    val paperInk: String,
    val paperSecondaryInk: String,
    val canvasBackground: String,
    val accentColor: String,
    val isDark: Boolean
)

data class MultiColorPalette(
    val id: String,
    val emoji: String,
    val displayName: String,
    val primaryLight: Color,
    val primaryContainerLight: Color,
    val onPrimaryContainerLight: Color,
    val backgroundLight: Color,
    val surfaceLight: Color,
    val surfaceVariantLight: Color,
    val primaryDark: Color,
    val primaryContainerDark: Color,
    val onPrimaryContainerDark: Color,
    val accentHexLight: String,
    val accentHexDark: String,
    val canvasHexLight: String,
    val canvasHexDark: String
)

data class CnoteThemeSpec(
    val themeId: String,
    val paletteIndex: Int,
    val paletteName: String,
    val paletteEmoji: String,
    val isDark: Boolean,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val onBackground: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val canvasBackgroundHex: String,
    val accentHex: String
) {
    fun toPaperThemeJson(): String = Json.encodeToString(
        PaperThemeBridgePayload(
            paperBackground = "#FDFDFB",
            paperInk = "#1F2328",
            paperSecondaryInk = "#8A9099",
            canvasBackground = canvasBackgroundHex,
            accentColor = accentHex,
            isDark = isDark
        )
    )
}

/**
 * Extension point for future themes (e.g., Four-Seasons Real-Time Theme).
 */
interface CnoteThemeProvider {
    fun resolveTheme(
        themeId: String,
        paletteIndex: Int = 0,
        darkMode: Boolean = false,
        now: LocalDateTime = LocalDateTime.now()
    ): CnoteThemeSpec
}

object CnoteThemes : CnoteThemeProvider {

    val MULTI_COLOR_PALETTES: List<MultiColorPalette> = listOf(
        MultiColorPalette(
            id = "cobalt",
            emoji = "🔵",
            displayName = "钴蓝",
            primaryLight = Color(0xFF006FCD),
            primaryContainerLight = Color(0xFFDCEEFF),
            onPrimaryContainerLight = Color(0xFF002F5C),
            backgroundLight = Color(0xFFF3F4F7),
            surfaceLight = Color(0xFFFAFBFD),
            surfaceVariantLight = Color(0xFFE7ECF2),
            primaryDark = Color(0xFF60A5FA),
            primaryContainerDark = Color(0xFF1A365D),
            onPrimaryContainerDark = Color(0xFFDBEAFE),
            accentHexLight = "#006FCD",
            accentHexDark = "#60A5FA",
            canvasHexLight = "#ECEFF4",
            canvasHexDark = "#14171F"
        ),
        MultiColorPalette(
            id = "forest",
            emoji = "🟢",
            displayName = "森绿",
            primaryLight = Color(0xFF2D6A4F),
            primaryContainerLight = Color(0xFFD8F3DC),
            onPrimaryContainerLight = Color(0xFF1B4332),
            backgroundLight = Color(0xFFEEF3EE),
            surfaceLight = Color(0xFFF8FBF7),
            surfaceVariantLight = Color(0xFFE1ECE2),
            primaryDark = Color(0xFF52B788),
            primaryContainerDark = Color(0xFF1B4332),
            onPrimaryContainerDark = Color(0xFFD8F3DC),
            accentHexLight = "#2D6A4F",
            accentHexDark = "#52B788",
            canvasHexLight = "#E8F0E8",
            canvasHexDark = "#121A16"
        ),
        MultiColorPalette(
            id = "terracotta",
            emoji = "🟠",
            displayName = "暖橘",
            primaryLight = Color(0xFFC85A32),
            primaryContainerLight = Color(0xFFFDE4D8),
            onPrimaryContainerLight = Color(0xFF5C210E),
            backgroundLight = Color(0xFFF5EFE9),
            surfaceLight = Color(0xFFFDF9F4),
            surfaceVariantLight = Color(0xFFEDE2D8),
            primaryDark = Color(0xFFF28B5E),
            primaryContainerDark = Color(0xFF5C2816),
            onPrimaryContainerDark = Color(0xFFFDE4D8),
            accentHexLight = "#C85A32",
            accentHexDark = "#F28B5E",
            canvasHexLight = "#EFE7DF",
            canvasHexDark = "#1B1513"
        ),
        MultiColorPalette(
            id = "sakura",
            emoji = "🩷",
            displayName = "樱粉",
            primaryLight = Color(0xFFC4496D),
            primaryContainerLight = Color(0xFFFCE0E8),
            onPrimaryContainerLight = Color(0xFF5B1B2E),
            backgroundLight = Color(0xFFF7EFF2),
            surfaceLight = Color(0xFFFDF8FA),
            surfaceVariantLight = Color(0xFFF0E2E8),
            primaryDark = Color(0xFFF4729A),
            primaryContainerDark = Color(0xFF591D32),
            onPrimaryContainerDark = Color(0xFFFCE0E8),
            accentHexLight = "#C4496D",
            accentHexDark = "#F4729A",
            canvasHexLight = "#F2E7EC",
            canvasHexDark = "#1B1418"
        ),
        MultiColorPalette(
            id = "violet",
            emoji = "🟣",
            displayName = "晴紫",
            primaryLight = Color(0xFF7348D8),
            primaryContainerLight = Color(0xFFECE3FF),
            onPrimaryContainerLight = Color(0xFF331875),
            backgroundLight = Color(0xFFF3F0F9),
            surfaceLight = Color(0xFFFAF8FE),
            surfaceVariantLight = Color(0xFFE7E1F4),
            primaryDark = Color(0xFFA78BFA),
            primaryContainerDark = Color(0xFF342066),
            onPrimaryContainerDark = Color(0xFFECE3FF),
            accentHexLight = "#7348D8",
            accentHexDark = "#A78BFA",
            canvasHexLight = "#ECE7F5",
            canvasHexDark = "#16141E"
        ),
        MultiColorPalette(
            id = "amber",
            emoji = "🟡",
            displayName = "琥珀",
            primaryLight = Color(0xFFB87B14),
            primaryContainerLight = Color(0xFFFEF0C7),
            onPrimaryContainerLight = Color(0xFF4F3200),
            backgroundLight = Color(0xFFF6F2E8),
            surfaceLight = Color(0xFFFDFBF5),
            surfaceVariantLight = Color(0xFFEEE7D6),
            primaryDark = Color(0xFFF5B841),
            primaryContainerDark = Color(0xFF543A0A),
            onPrimaryContainerDark = Color(0xFFFEF0C7),
            accentHexLight = "#B87B14",
            accentHexDark = "#F5B841",
            canvasHexLight = "#F0EAE0",
            canvasHexDark = "#1A1711"
        )
    )

    override fun resolveTheme(
        themeId: String,
        paletteIndex: Int,
        darkMode: Boolean,
        now: LocalDateTime
    ): CnoteThemeSpec {
        val safeIdx = ((paletteIndex % MULTI_COLOR_PALETTES.size) + MULTI_COLOR_PALETTES.size) %
            MULTI_COLOR_PALETTES.size
        val p = MULTI_COLOR_PALETTES[safeIdx]

        return if (themeId == AtmosphereEngine.THEME_ID_FOUR_SEASONS) {
            val atm = AtmosphereEngine.resolve(
                themeId = themeId,
                seasonOverride = null,
                periodOverride = null,
                weatherOverride = null,
                cachedWeatherWireId = null,
                now = now
            )
            resolveFourSeasonsTheme(atm)
        } else if (darkMode) {
            CnoteThemeSpec(
                themeId = "multi_color",
                paletteIndex = safeIdx,
                paletteName = p.displayName,
                paletteEmoji = p.emoji,
                isDark = true,
                primary = p.primaryDark,
                onPrimary = Color(0xFF101319),
                primaryContainer = p.primaryContainerDark,
                onPrimaryContainer = p.onPrimaryContainerDark,
                background = Color(0xFF12151B),
                surface = Color(0xFF1B1F27),
                surfaceVariant = Color(0xFF252A35),
                onBackground = Color(0xFFE9EDF5),
                onSurface = Color(0xFFE9EDF5),
                onSurfaceVariant = Color(0xFF9BA4B5),
                outline = Color(0xFF363D4C),
                canvasBackgroundHex = p.canvasHexDark,
                accentHex = p.accentHexDark
            )
        } else {
            CnoteThemeSpec(
                themeId = "multi_color",
                paletteIndex = safeIdx,
                paletteName = p.displayName,
                paletteEmoji = p.emoji,
                isDark = false,
                primary = p.primaryLight,
                onPrimary = Color.White,
                primaryContainer = p.primaryContainerLight,
                onPrimaryContainer = p.onPrimaryContainerLight,
                background = p.backgroundLight,
                surface = p.surfaceLight,
                surfaceVariant = p.surfaceVariantLight,
                onBackground = Color(0xFF202328),
                onSurface = Color(0xFF202328),
                onSurfaceVariant = Color(0xFF69707D),
                outline = Color(0xFFD6DAE2),
                canvasBackgroundHex = p.canvasHexLight,
                accentHex = p.accentHexLight
            )
        }
    }

    private fun Color.toHexRgb(): String = String.format("#%06X", 0xFFFFFF and this.toArgb())

    fun resolveFourSeasonsTheme(atm: AtmosphereState): CnoteThemeSpec {
        val isDark = atm.isDark

        // 1. Season base palette (restrained, natural editorial tones)
        var primary: Color
        var primaryContainer: Color
        var onPrimaryContainer: Color
        var background: Color
        var surface: Color
        var surfaceVariant: Color
        var outline: Color

        when (atm.season) {
            SeasonType.SPRING -> if (isDark) {
                primary = Color(0xFFF098B8)
                primaryContainer = Color(0xFF3E2438)
                onPrimaryContainer = Color(0xFFFFDCE8)
                background = Color(0xFF141827)
                surface = Color(0xFF1D2234)
                surfaceVariant = Color(0xFF282E44)
                outline = Color(0xFF3F4660)
            } else {
                primary = Color(0xFFB85174)
                primaryContainer = Color(0xFFF8E0EA)
                onPrimaryContainer = Color(0xFF521D32)
                background = Color(0xFFF6F1F4)
                surface = Color(0xFFFDF9FB)
                surfaceVariant = Color(0xFFEDE2E8)
                outline = Color(0xFFDCCCD5)
            }

            SeasonType.SUMMER -> if (isDark) {
                primary = Color(0xFF56D4B8)
                primaryContainer = Color(0xFF163B38)
                onPrimaryContainer = Color(0xFFCCF5EB)
                background = Color(0xFF0E1B24)
                surface = Color(0xFF162632)
                surfaceVariant = Color(0xFF203443)
                outline = Color(0xFF344E60)
            } else {
                primary = Color(0xFF147D6A)
                primaryContainer = Color(0xFFD6EFE8)
                onPrimaryContainer = Color(0xFF0D4036)
                background = Color(0xFFEDF5F3)
                surface = Color(0xFFF8FCFB)
                surfaceVariant = Color(0xFFDFECE8)
                outline = Color(0xFFC5DBD5)
            }

            SeasonType.AUTUMN -> if (isDark) {
                primary = Color(0xFFF0A468)
                primaryContainer = Color(0xFF472B1E)
                onPrimaryContainer = Color(0xFFFCE2CD)
                background = Color(0xFF17151E)
                surface = Color(0xFF221E29)
                surfaceVariant = Color(0xFF302A37)
                outline = Color(0xFF4A404F)
            } else {
                primary = Color(0xFFB85A2B)
                primaryContainer = Color(0xFFF8E3D2)
                onPrimaryContainer = Color(0xFF54220C)
                background = Color(0xFFF6F0E9)
                surface = Color(0xFFFDF9F3)
                surfaceVariant = Color(0xFFECE0D3)
                outline = Color(0xFFDBCAB8)
            }

            SeasonType.WINTER -> if (isDark) {
                primary = Color(0xFF7CC4F8)
                primaryContainer = Color(0xFF1B3450)
                onPrimaryContainer = Color(0xFFDCF0FF)
                background = Color(0xFF0F1726)
                surface = Color(0xFF172233)
                surfaceVariant = Color(0xFF223045)
                outline = Color(0xFF354863)
            } else {
                primary = Color(0xFF2C6299)
                primaryContainer = Color(0xFFDDECF9)
                onPrimaryContainer = Color(0xFF133152)
                background = Color(0xFFEDF2F8)
                surface = Color(0xFFF9FBFE)
                surfaceVariant = Color(0xFFE0E9F3)
                outline = Color(0xFFC8D6E6)
            }
        }

        // 2. DayPeriod lighting color grading (早晨 / 中午 / 下午 / 傍晚 / 夜间 / 凌晨)
        when (atm.dayPeriod) {
            DayPeriodType.MORNING -> {
                // Soft rosy-peach sunrise warmth
                surface = lerp(surface, Color(0xFFFFF5EC), 0.28f)
                primaryContainer = lerp(primaryContainer, Color(0xFFFDE8D8), 0.24f)
                primary = lerp(primary, Color(0xFFC86D4B), 0.16f)
            }
            DayPeriodType.NOON -> {
                // Clean airy daylight clarity
                surface = lerp(surface, Color(0xFFFAFDFF), 0.25f)
                primaryContainer = lerp(primaryContainer, Color(0xFFE3F0FC), 0.16f)
            }
            DayPeriodType.AFTERNOON -> {
                // Gentle golden sunlit warmth
                surface = lerp(surface, Color(0xFFFBF3E4), 0.30f)
                primaryContainer = lerp(primaryContainer, Color(0xFFF7E7CE), 0.22f)
                primary = lerp(primary, Color(0xFFB9792E), 0.14f)
            }
            DayPeriodType.DUSK -> {
                // Atmospheric sunset terracotta-plum harmony
                surface = lerp(surface, Color(0xFFF6E7DF), 0.48f)
                surfaceVariant = lerp(surfaceVariant, Color(0xFFEAD4CA), 0.42f)
                background = lerp(background, Color(0xFFEDD8CE), 0.45f)
                primaryContainer = lerp(primaryContainer, Color(0xFFF3D2C6), 0.48f)
                onPrimaryContainer = Color(0xFF4F221C)
                primary = lerp(primary, Color(0xFFC05343), 0.46f)
                outline = lerp(outline, Color(0xFFD6B9AE), 0.45f)
            }
            DayPeriodType.NIGHT -> {
                // Serene midnight indigo depth
                surface = lerp(surface, Color(0xFF141E30), 0.32f)
                background = lerp(background, Color(0xFF0C1424), 0.32f)
            }
            DayPeriodType.DAWN -> {
                // Pre-dawn cool violet-indigo mist
                surface = lerp(surface, Color(0xFF1B1E34), 0.38f)
                surfaceVariant = lerp(surfaceVariant, Color(0xFF282B45), 0.35f)
                background = lerp(background, Color(0xFF121526), 0.36f)
                primary = lerp(primary, Color(0xFFB39DDB), 0.26f)
                primaryContainer = lerp(primaryContainer, Color(0xFF2F2A4A), 0.35f)
            }
        }

        // Note: Weather changes apply strictly to the atmospheric sky/background effects,
        // keeping tab/card UI colors consistently anchored to Season x DayPeriod.

        val onBg = if (isDark) Color(0xFFEDF2FA) else Color(0xFF1F242B)
        val onSurfVar = if (isDark) Color(0xFFA6B2C6) else Color(0xFF5F6B7A)

        return CnoteThemeSpec(
            themeId = AtmosphereEngine.THEME_ID_FOUR_SEASONS,
            paletteIndex = atm.season.ordinal,
            paletteName = "四季·${atm.season.displayName}",
            paletteEmoji = atm.season.emoji,
            isDark = isDark,
            primary = primary,
            onPrimary = if (isDark) Color(0xFF0E1420) else Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            background = background,
            surface = surface,
            surfaceVariant = surfaceVariant,
            onBackground = onBg,
            onSurface = onBg,
            onSurfaceVariant = onSurfVar,
            outline = outline,
            canvasBackgroundHex = "transparent",
            accentHex = primary.toHexRgb()
        )
    }
}

val LocalCnoteThemeSpec = staticCompositionLocalOf { CnoteThemes.resolveTheme("multi_color", 0, false) }

@Composable
fun CnoteTheme(
    themeId: String,
    paletteIndex: Int,
    darkMode: Boolean,
    atmosphere: AtmosphereState = AtmosphereState(),
    content: @Composable () -> Unit
) {
    val spec = if (atmosphere.isActive) {
        CnoteThemes.resolveFourSeasonsTheme(atmosphere)
    } else {
        CnoteThemes.resolveTheme(themeId, paletteIndex, darkMode)
    }
    val animSpec = tween<Color>(durationMillis = 480)

    val primary by animateColorAsState(spec.primary, animSpec, label = "primary")
    val onPrimary by animateColorAsState(spec.onPrimary, animSpec, label = "onPrimary")
    val primaryContainer by animateColorAsState(spec.primaryContainer, animSpec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(spec.onPrimaryContainer, animSpec, label = "onPrimaryContainer")
    val background by animateColorAsState(spec.background, animSpec, label = "background")
    val surface by animateColorAsState(spec.surface, animSpec, label = "surface")
    val surfaceVariant by animateColorAsState(spec.surfaceVariant, animSpec, label = "surfaceVariant")
    val onBackground by animateColorAsState(spec.onBackground, animSpec, label = "onBackground")
    val onSurface by animateColorAsState(spec.onSurface, animSpec, label = "onSurface")
    val onSurfaceVariant by animateColorAsState(spec.onSurfaceVariant, animSpec, label = "onSurfaceVariant")
    val outline by animateColorAsState(spec.outline, animSpec, label = "outline")

    val colorScheme: ColorScheme = if (spec.isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            background = background,
            surface = surface,
            surfaceVariant = surfaceVariant,
            onBackground = onBackground,
            onSurface = onSurface,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            background = background,
            surface = surface,
            surfaceVariant = surfaceVariant,
            onBackground = onBackground,
            onSurface = onSurface,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline
        )
    }

    CompositionLocalProvider(
        LocalCnoteThemeSpec provides spec,
        LocalCnoteAtmosphere provides atmosphere
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
