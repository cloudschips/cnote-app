package com.cnote.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cnote.app.theme.AtmosphereState
import com.cnote.app.theme.AtmosphereWeather
import com.cnote.app.theme.DayPeriodType
import com.cnote.app.theme.SeasonType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class AtmosphericPalette(
    val zenith: Color,
    val upperMid: Color,
    val lowerMid: Color,
    val horizon: Color,
    val farMountain: Color,
    val nearMountain: Color
)

private fun resolveRealisticSky(atm: AtmosphereState): AtmosphericPalette {
    val base = when (atm.dayPeriod) {
        DayPeriodType.DAWN -> AtmosphericPalette(
            zenith = Color(0xFF0B1020),
            upperMid = Color(0xFF19223B),
            lowerMid = Color(0xFF393654),
            horizon = Color(0xFF7D5A68),
            farMountain = Color(0xFF23253D),
            nearMountain = Color(0xFF181B2E)
        )
        DayPeriodType.MORNING -> AtmosphericPalette(
            zenith = Color(0xFF4B84BA),
            upperMid = Color(0xFF8CB8DC),
            lowerMid = Color(0xFFD6E2EA),
            horizon = Color(0xFFF7E2CE),
            farMountain = Color(0xFFA7B8C8),
            nearMountain = Color(0xFF8CA0B2)
        )
        DayPeriodType.NOON -> AtmosphericPalette(
            zenith = Color(0xFF3B7EC2),
            upperMid = Color(0xFF74AFDF),
            lowerMid = Color(0xFFB7D8F0),
            horizon = Color(0xFFE7F0F7),
            farMountain = Color(0xFF9EB9CE),
            nearMountain = Color(0xFF85A3BA)
        )
        DayPeriodType.AFTERNOON -> AtmosphericPalette(
            zenith = Color(0xFF4E86BC),
            upperMid = Color(0xFF8BB6DA),
            lowerMid = Color(0xFFD2DFEA),
            horizon = Color(0xFFF3E6D4),
            farMountain = Color(0xFFA2B3C2),
            nearMountain = Color(0xFF889AA8)
        )
        DayPeriodType.DUSK -> AtmosphericPalette(
            zenith = Color(0xFF283457),
            upperMid = Color(0xFF6B536D),
            lowerMid = Color(0xFFC47A67),
            horizon = Color(0xFFF2BE8C),
            farMountain = Color(0xFF5A4958),
            nearMountain = Color(0xFF3F3443)
        )
        DayPeriodType.NIGHT -> AtmosphericPalette(
            zenith = Color(0xFF070C1A),
            upperMid = Color(0xFF0F1B33),
            lowerMid = Color(0xFF1B2C4B),
            horizon = Color(0xFF2A3E60),
            farMountain = Color(0xFF132038),
            nearMountain = Color(0xFF0D1729)
        )
    }

    // Subtle realistic seasonal atmospheric color grading (restrained, never garish)
    val seasonTone = when (atm.season) {
        SeasonType.SPRING -> if (atm.isDark) Color(0xFF251E33) else Color(0xFFF4E4EA)
        SeasonType.SUMMER -> if (atm.isDark) Color(0xFF0D232B) else Color(0xFFDCEEEB)
        SeasonType.AUTUMN -> if (atm.isDark) Color(0xFF261C1E) else Color(0xFFF2DFC8)
        SeasonType.WINTER -> if (atm.isDark) Color(0xFF111D2E) else Color(0xFFE0E8F2)
    }
    val mountainSeason = when (atm.season) {
        SeasonType.SPRING -> if (atm.isDark) Color(0xFF1E2938) else Color(0xFF8DA69B)
        SeasonType.SUMMER -> if (atm.isDark) Color(0xFF13292C) else Color(0xFF6E998B)
        SeasonType.AUTUMN -> if (atm.isDark) Color(0xFF2B2123) else Color(0xFFA68670)
        SeasonType.WINTER -> if (atm.isDark) Color(0xFF1B293D) else Color(0xFF9EB0C4)
    }

    val sb = if (atm.isDark) 0.16f else 0.14f
    var zenith = lerp(base.zenith, seasonTone, sb * 0.55f)
    var upper = lerp(base.upperMid, seasonTone, sb * 0.8f)
    var lower = lerp(base.lowerMid, seasonTone, sb)
    var horizon = lerp(base.horizon, seasonTone, sb * 1.15f)
    var farM = lerp(base.farMountain, mountainSeason, 0.42f)
    var nearM = lerp(base.nearMountain, mountainSeason, 0.50f)

    // Realistic weather atmospheric light absorption
    when (atm.weather) {
        AtmosphereWeather.OVERCAST -> {
            val tone = if (atm.isDark) Color(0xFF1D232E) else Color(0xFF9CA9B8)
            zenith = lerp(zenith, tone, 0.48f)
            upper = lerp(upper, tone, 0.54f)
            lower = lerp(lower, tone, 0.45f)
            horizon = lerp(horizon, if (atm.isDark) Color(0xFF2B323F) else Color(0xFFCED6DF), 0.52f)
            farM = lerp(farM, tone, 0.45f)
            nearM = lerp(nearM, tone, 0.35f)
        }
        AtmosphereWeather.RAIN, AtmosphereWeather.THUNDER -> {
            val stormTop = if (atm.isDark) Color(0xFF0E131D) else Color(0xFF5A6B7E)
            val stormBot = if (atm.isDark) Color(0xFF1B2433) else Color(0xFF94A3B3)
            zenith = lerp(zenith, stormTop, 0.64f)
            upper = lerp(upper, stormTop, 0.58f)
            lower = lerp(lower, stormBot, 0.56f)
            horizon = lerp(horizon, stormBot, 0.62f)
            farM = lerp(farM, stormBot, 0.55f)
            nearM = lerp(nearM, stormTop, 0.42f)
        }
        AtmosphereWeather.SNOW -> {
            val snowTop = if (atm.isDark) Color(0xFF182436) else Color(0xFFB5C4D4)
            val snowBot = if (atm.isDark) Color(0xFF2A3B52) else Color(0xFFE6EEF6)
            zenith = lerp(zenith, snowTop, 0.48f)
            upper = lerp(upper, snowTop, 0.42f)
            lower = lerp(lower, snowBot, 0.54f)
            horizon = lerp(horizon, snowBot, 0.68f)
            farM = lerp(farM, snowBot, 0.58f)
            nearM = lerp(nearM, snowTop, 0.30f)
        }
        AtmosphereWeather.FOG -> {
            val fog = if (atm.isDark) Color(0xFF283240) else Color(0xFFD4DCE4)
            zenith = lerp(zenith, fog, 0.42f)
            upper = lerp(upper, fog, 0.60f)
            lower = lerp(lower, fog, 0.76f)
            horizon = lerp(horizon, fog, 0.88f)
            farM = lerp(farM, fog, 0.82f)
            nearM = lerp(nearM, fog, 0.68f)
        }
        else -> Unit
    }

    return AtmosphericPalette(zenith, upper, lower, horizon, farM, nearM)
}

private data class ParticleSeed(
    val x0: Float,
    val y0: Float,
    val depth: Float, // 0f = far background, 1f = close foreground
    val speed: Float,
    val phase: Float,
    val sway: Float,
    val tintIdx: Int
)

private fun buildDepthParticleSeeds(count: Int): List<ParticleSeed> = List(count) { i ->
    val h1 = ((i * 73 + 19) % 997) / 997f
    val h2 = ((i * 191 + 47) % 991) / 991f
    val h3 = ((i * 313 + 83) % 983) / 983f
    val h4 = ((i * 457 + 29) % 977) / 977f
    ParticleSeed(
        x0 = h1,
        y0 = h2,
        depth = h4,
        speed = 0.45f + h3 * 0.85f,
        phase = h1 * 6.283f + h3 * 3.14f,
        sway = 0.45f + h2 * 0.95f,
        tintIdx = i % 3
    )
}

/**
 * Photorealistic atmospheric Four-Seasons backdrop:
 * - 4-stop scattering sky + optical sun god-rays / lunar-maria moon + hierarchical starfield
 * - Volumetric feathered gradient clouds (no flat circle clipart)
 * - Soft distant mountain atmospheric perspective silhouettes
 * - 3-depth-layer bokeh snow, multi-depth silver rain streaks, 3D-tumbling petals/leaves, warm fireflies
 */
@Composable
fun AtmosphereBackdrop(
    atmosphere: AtmosphereState,
    modifier: Modifier = Modifier,
    burstTrigger: Int = 0,
    subtleMode: Boolean = false
) {
    if (!atmosphere.isActive) return

    val target = remember(atmosphere.season, atmosphere.dayPeriod, atmosphere.weather) {
        resolveRealisticSky(atmosphere)
    }
    val anim = tween<Color>(durationMillis = 700)
    val zenith by animateColorAsState(target.zenith, anim, label = "skyZenith")
    val upperMid by animateColorAsState(target.upperMid, anim, label = "skyUpper")
    val lowerMid by animateColorAsState(target.lowerMid, anim, label = "skyLower")
    val horizon by animateColorAsState(target.horizon, anim, label = "skyHorizon")
    val farMountain by animateColorAsState(target.farMountain, anim, label = "farMtn")
    val nearMountain by animateColorAsState(target.nearMountain, anim, label = "nearMtn")

    val seeds = remember { buildDepthParticleSeeds(64) }
    val starSeeds = remember { buildDepthParticleSeeds(48) }

    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var burstAgeSec by remember { mutableFloatStateOf(99f) }

    LaunchedEffect(burstTrigger) {
        if (burstTrigger > 0) burstAgeSec = 0f
    }

    LaunchedEffect(atmosphere.isActive, subtleMode) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    val speedMul = if (subtleMode) 0.50f else 1.0f
                    elapsedSec = (elapsedSec + dt * speedMul) % 3600f
                    if (burstAgeSec < 3.0f) burstAgeSec += dt
                }
                lastNs = frameNs
            }
        }
    }

    val intensityAlpha = if (subtleMode) 0.52f else 1.0f
    val activeCount = if (subtleMode) 24 else 58

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = elapsedSec

        // 1. Multi-stop realistic sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to zenith,
                    0.34f to upperMid,
                    0.70f to lowerMid,
                    1.00f to horizon
                )
            )
        )

        val visibility = when (atmosphere.weather) {
            AtmosphereWeather.CLEAR -> 1.0f
            AtmosphereWeather.WINDY -> 0.86f
            AtmosphereWeather.CLOUDY -> 0.62f
            AtmosphereWeather.FOG -> 0.28f
            AtmosphereWeather.OVERCAST -> 0.16f
            AtmosphereWeather.SNOW -> 0.20f
            AtmosphereWeather.RAIN, AtmosphereWeather.THUNDER -> 0.10f
        } * intensityAlpha

        // 2. Celestial Layer (Optical Sun + God-Rays OR Realistic Lunar-Maria Moon + Multi-Magnitude Stars)
        if (atmosphere.isDark) {
            // Subtle nocturnal atmospheric glow band (Milky Way / faint skylight)
            if (visibility > 0.2f) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF4C6899).copy(alpha = 0.12f * visibility),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.45f, h * 0.22f),
                        radius = w * 0.72f
                    ),
                    topLeft = Offset(-w * 0.2f, 0f),
                    size = Size(w * 1.4f, h * 0.48f)
                )

                // Hierarchical stars with realistic color temperatures (blue-white / pure-white / warm-gold)
                starSeeds.forEach { s ->
                    val sx = s.x0 * w
                    val sy = s.y0 * h * 0.60f + h * 0.015f
                    val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * (0.9f + s.speed * 1.4f) + s.phase))
                    val starCol = when (s.tintIdx) {
                        0 -> Color(0xFFD8E8FF)
                        1 -> Color(0xFFFFFDF7)
                        else -> Color(0xFFFFECC4)
                    }
                    val r = 0.75f + s.depth * 1.35f
                    val starAlpha = twinkle * visibility * (0.40f + 0.55f * s.depth)
                    drawCircle(starCol.copy(alpha = starAlpha), r, Offset(sx, sy))
                    // Brightest stars get delicate 4-point optical diffraction cross glint
                    if (s.depth > 0.84f && !subtleMode) {
                        val ray = r * 3.1f
                        drawLine(
                            starCol.copy(alpha = starAlpha * 0.55f),
                            Offset(sx - ray, sy),
                            Offset(sx + ray, sy),
                            strokeWidth = 0.8f
                        )
                        drawLine(
                            starCol.copy(alpha = starAlpha * 0.55f),
                            Offset(sx, sy - ray),
                            Offset(sx, sy + ray),
                            strokeWidth = 0.8f
                        )
                    }
                }

                // Rare delicate shooting star across clear dark sky
                val meteorCycle = t % 13.5f
                if (!subtleMode && atmosphere.weather == AtmosphereWeather.CLEAR && meteorCycle < 0.65f) {
                    val mp = meteorCycle / 0.65f
                    val mx = w * 0.82f - w * 0.44f * mp
                    val my = h * 0.07f + h * 0.13f * mp
                    val fade = sin(mp * PI).toFloat()
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFFFFBE8).copy(alpha = 0.82f * fade), Color.Transparent),
                            start = Offset(mx, my),
                            end = Offset(mx + w * 0.13f, my - h * 0.038f)
                        ),
                        start = Offset(mx, my),
                        end = Offset(mx + w * 0.13f, my - h * 0.038f),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Photorealistic Moon with subtle lunar maria & clean clipped terminator shadow
            if (visibility > 0.12f) {
                val mp = atmosphere.celestialProgress
                val mx = w * (0.16f + 0.68f * mp)
                val my = h * (0.19f - 0.10f * sin(mp * PI).toFloat())
                val mr = w * 0.044f

                // Wide cool silver atmospheric ice halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF7DC).copy(alpha = 0.24f * visibility),
                            Color(0xFF9AC0F0).copy(alpha = 0.08f * visibility),
                            Color.Transparent
                        ),
                        center = Offset(mx, my),
                        radius = mr * 5.2f
                    ),
                    radius = mr * 5.2f,
                    center = Offset(mx, my)
                )

                val moonClip = Path().apply {
                    addOval(Rect(mx - mr, my - mr, mx + mr, my + mr))
                }
                clipPath(moonClip) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFFDF4), Color(0xFFF0E4C3), Color(0xFFD5C6A1)),
                            center = Offset(mx - mr * 0.2f, my - mr * 0.2f),
                            radius = mr * 1.4f
                        ),
                        radius = mr,
                        center = Offset(mx, my),
                        alpha = 0.94f * visibility
                    )
                    // Subtle soft lunar maria shading spots
                    val maria = Color(0xFFA89C82).copy(alpha = 0.24f * visibility)
                    drawCircle(maria, mr * 0.32f, Offset(mx - mr * 0.26f, my - mr * 0.18f))
                    drawCircle(maria, mr * 0.24f, Offset(mx + mr * 0.22f, my + mr * 0.14f))
                    drawCircle(maria, mr * 0.18f, Offset(mx - mr * 0.06f, my + mr * 0.34f))

                    // Soft clipped lunar phase shadow (never protrudes outside moon circle!)
                    val distFromFull = abs(atmosphere.lunarDay - 15) / 15f
                    if (distFromFull > 0.10f) {
                        val waxSign = if (atmosphere.lunarDay < 15) -1f else 1f
                        val shift = mr * (1.82f - 1.42f * distFromFull) * waxSign
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    lerp(zenith, upperMid, 0.35f).copy(alpha = 0.96f),
                                    lerp(zenith, upperMid, 0.35f).copy(alpha = 0.92f),
                                    Color.Transparent
                                ),
                                center = Offset(mx + shift, my - mr * 0.04f),
                                radius = mr * 1.06f
                            ),
                            radius = mr * 1.06f,
                            center = Offset(mx + shift, my - mr * 0.04f)
                        )
                    }
                }
            }
        } else {
            // Optical Daytime Sun with wide Rayleigh scattering + subtle diagonal sunbeams
            if (visibility > 0.16f) {
                val sp = atmosphere.celestialProgress
                val sx = w * (0.14f + 0.72f * sp)
                val sy = h * (0.20f - 0.12f * sin(sp * PI).toFloat())
                val sr = w * (if (atmosphere.dayPeriod == DayPeriodType.DUSK) 0.056f else 0.044f)

                val scatterCol = when (atmosphere.dayPeriod) {
                    DayPeriodType.DUSK -> Color(0xFFFF8652)
                    DayPeriodType.MORNING -> Color(0xFFFFCC80)
                    else -> Color(0xFFFFF3C4)
                }
                // Huge atmospheric bloom lighting up surrounding sky
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFDF0).copy(alpha = 0.45f * visibility),
                            scatterCol.copy(alpha = 0.24f * visibility),
                            scatterCol.copy(alpha = 0.06f * visibility),
                            Color.Transparent
                        ),
                        center = Offset(sx, sy),
                        radius = w * 0.56f
                    ),
                    radius = w * 0.56f,
                    center = Offset(sx, sy)
                )

                // Soft diagonal sunlit crepuscular rays fanning subtly from sun
                if (!subtleMode && atmosphere.weather == AtmosphereWeather.CLEAR) {
                    for (rIdx in 0..2) {
                        val rayStart = Offset(sx, sy)
                        val spread = (rIdx - 1) * w * 0.22f
                        val rayEnd = Offset(sx + spread + (w * 0.5f - sx) * 0.4f, h * 0.62f)
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFFFFAE0).copy(alpha = 0.10f * visibility),
                                    Color.Transparent
                                ),
                                start = rayStart,
                                end = rayEnd
                            ),
                            start = rayStart,
                            end = rayEnd,
                            strokeWidth = w * (0.09f + rIdx * 0.02f),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // White-hot optical solar disc
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f * visibility),
                            scatterCol.copy(alpha = 0.85f * visibility),
                            Color.Transparent
                        ),
                        center = Offset(sx, sy),
                        radius = sr * 1.45f
                    ),
                    radius = sr * 1.45f,
                    center = Offset(sx, sy)
                )
            }
        }

        // 3. Soft Volumetric Layered Clouds (tailored vividly per weather condition)
        val cloudCount = when (atmosphere.weather) {
            AtmosphereWeather.OVERCAST -> 8
            AtmosphereWeather.RAIN, AtmosphereWeather.THUNDER -> 7
            AtmosphereWeather.CLOUDY -> 6
            AtmosphereWeather.SNOW -> 5
            AtmosphereWeather.FOG, AtmosphereWeather.WINDY -> 4
            AtmosphereWeather.CLEAR -> 2
        }
        val (cloudTopCol, cloudShadowCol) = when {
            atmosphere.weather == AtmosphereWeather.THUNDER ->
                if (atmosphere.isDark) Color(0xFF324159) to Color(0xFF0E1524)
                else Color(0xFF64748B) to Color(0xFF2B3748)
            atmosphere.weather == AtmosphereWeather.RAIN ->
                if (atmosphere.isDark) Color(0xFF425470) to Color(0xFF182233)
                else Color(0xFF8899AD) to Color(0xFF445368)
            atmosphere.weather == AtmosphereWeather.OVERCAST ->
                if (atmosphere.isDark) Color(0xFF4B5B73) to Color(0xFF242D3B)
                else Color(0xFFB5C0CD) to Color(0xFF7B899B)
            atmosphere.isDark -> Color(0xFF53698C) to Color(0xFF1F2B42)
            atmosphere.dayPeriod == DayPeriodType.DUSK -> Color(0xFFFFD8BA) to Color(0xFF8C6372)
            atmosphere.dayPeriod == DayPeriodType.MORNING -> Color(0xFFFFF5EB) to Color(0xFFBAC8D8)
            else -> Color(0xFFFFFFFF) to Color(0xFFC2D2E2)
        }
        val cloudAlpha = when (atmosphere.weather) {
            AtmosphereWeather.OVERCAST -> 0.72f
            AtmosphereWeather.RAIN, AtmosphereWeather.THUNDER -> 0.68f
            AtmosphereWeather.CLOUDY -> 0.56f
            AtmosphereWeather.SNOW -> 0.46f
            AtmosphereWeather.WINDY -> 0.36f
            AtmosphereWeather.FOG -> 0.34f
            AtmosphereWeather.CLEAR -> 0.22f
        } * intensityAlpha
        val cloudSpeedMul = when (atmosphere.weather) {
            AtmosphereWeather.WINDY -> 3.6f
            AtmosphereWeather.THUNDER, AtmosphereWeather.RAIN -> 1.8f
            AtmosphereWeather.CLOUDY -> 1.35f
            else -> 1.0f
        }

        // Overcast heavy upper stratus deck veil across the ceiling
        if (atmosphere.weather == AtmosphereWeather.OVERCAST ||
            atmosphere.weather == AtmosphereWeather.RAIN ||
            atmosphere.weather == AtmosphereWeather.THUNDER
        ) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        cloudShadowCol.copy(alpha = 0.42f * intensityAlpha),
                        cloudTopCol.copy(alpha = 0.20f * intensityAlpha),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.42f
                ),
                size = Size(w, h * 0.42f)
            )
        }

        for (c in 0 until cloudCount) {
            val speed = (0.005f + (c % 3) * 0.0032f) * cloudSpeedMul
            val cx = (((c * (1.38f / cloudCount) + t * speed) % 1.48f) - 0.24f) * w
            val cy = h * (0.055f + (c % 4) * 0.068f)
            val cw = w * (if (atmosphere.weather == AtmosphereWeather.OVERCAST) 0.48f else 0.36f + (c % 3) * 0.11f)
            drawVolumetricCloud(cx, cy, cw, cloudTopCol, cloudShadowCol, cloudAlpha)
        }

        // 4. Distant Atmospheric Perspective Mountain Ridges (grounds the sky in real depth)
        val ridgeAlpha = (if (subtleMode) 0.24f else 0.36f)
        val farRidge = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.78f)
            cubicTo(w * 0.18f, h * 0.71f, w * 0.34f, h * 0.76f, w * 0.52f, h * 0.70f)
            cubicTo(w * 0.72f, h * 0.64f, w * 0.86f, h * 0.74f, w, h * 0.72f)
            lineTo(w, h)
            close()
        }
        drawPath(
            farRidge,
            brush = Brush.verticalGradient(
                colors = listOf(farMountain.copy(alpha = ridgeAlpha), farMountain.copy(alpha = 0.05f)),
                startY = h * 0.64f,
                endY = h
            )
        )

        val nearRidge = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.84f)
            cubicTo(w * 0.24f, h * 0.78f, w * 0.46f, h * 0.86f, w * 0.70f, h * 0.80f)
            cubicTo(w * 0.84f, h * 0.77f, w * 0.94f, h * 0.82f, w, h * 0.80f)
            lineTo(w, h)
            close()
        }
        drawPath(
            nearRidge,
            brush = Brush.verticalGradient(
                colors = listOf(nearMountain.copy(alpha = ridgeAlpha * 1.15f), nearMountain.copy(alpha = 0.10f)),
                startY = h * 0.76f,
                endY = h
            )
        )

        // 5. Realistic Multi-Depth Weather & Seasonal Particle System (tailored for all 8 weathers!)
        when (atmosphere.weather) {
            AtmosphereWeather.RAIN, AtmosphereWeather.THUNDER -> {
                val isStorm = atmosphere.weather == AtmosphereWeather.THUNDER
                val baseRain = if (atmosphere.isDark) Color(0xFFC8E0FA) else Color(0xFFF0F7FF)
                val darkRain = if (atmosphere.isDark) Color(0xFF7FA6CF) else Color(0xFF5A7898)
                val rainCount = if (isStorm) activeCount else (activeCount * 0.88f).toInt()
                val windSlant = if (isStorm) 0.25f else 0.17f
                for (i in 0 until rainCount) {
                    val s = seeds[i]
                    val depthScale = 0.45f + s.depth * 1.05f
                    val speedBase = if (isStorm) 0.82f else 0.64f
                    val prog = (s.y0 + t * (speedBase + s.speed * 0.58f) * depthScale) % 1.08f - 0.04f
                    val y = prog * h
                    val x = ((s.x0 - prog * windSlant + 1.4f) % 1.0f) * w
                    val len = (16f + s.depth * 28f) * (if (subtleMode) 0.72f else 1f)
                    val dx = -len * windSlant
                    val col = lerp(darkRain, baseRain, s.depth).copy(alpha = (0.18f + s.depth * 0.42f) * intensityAlpha)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, col),
                            start = Offset(x, y),
                            end = Offset(x + dx, y + len)
                        ),
                        start = Offset(x, y),
                        end = Offset(x + dx, y + len),
                        strokeWidth = 0.85f + s.depth * 1.05f,
                        cap = StrokeCap.Round
                    )
                }

                // Soft raindrop splash ripples shimmering near the lower misty horizon
                if (!subtleMode) {
                    val splashCol = if (atmosphere.isDark) Color(0xFFB8D8F8) else Color(0xFFEAF4FF)
                    for (rIdx in 0..7) {
                        val sp = ((t * (1.25f + (rIdx % 3) * 0.35f) + rIdx * 0.37f) % 1.0f)
                        val rx = w * (0.08f + ((rIdx * 13 + 5) % 84) / 100f)
                        val ry = h * (0.83f + (rIdx % 4) * 0.036f)
                        val radX = (5f + sp * 18f)
                        val radY = radX * 0.28f
                        val fade = (1f - sp) * (1f - sp) * 0.42f * intensityAlpha
                        drawOval(
                            color = splashCol.copy(alpha = fade),
                            topLeft = Offset(rx - radX, ry - radY),
                            size = Size(radX * 2f, radY * 2f),
                            style = Stroke(width = 1.1f)
                        )
                    }
                }

                // Realistic forked lightning + sheet cloud flash during Thunderstorms
                if (isStorm) {
                    val cycle = t % 6.4f
                    val pulse = when {
                        cycle < 0.16f -> sin((cycle / 0.16f) * PI).toFloat()
                        cycle in 0.24f..0.44f -> sin(((cycle - 0.24f) / 0.20f) * PI).toFloat() * 0.72f
                        else -> 0f
                    }
                    if (pulse > 0.02f) {
                        val flashOriginX = w * (if ((t / 6.4f).toInt() % 2 == 0) 0.72f else 0.30f)
                        val flashOriginY = h * 0.13f
                        // Wide sheet-lightning sky & cloud illumination
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFEEF6FF).copy(alpha = 0.42f * pulse * intensityAlpha),
                                    Color(0xFF93C5FD).copy(alpha = 0.14f * pulse * intensityAlpha),
                                    Color.Transparent
                                ),
                                center = Offset(flashOriginX, flashOriginY),
                                radius = w * 1.05f
                            ),
                            radius = w * 1.05f,
                            center = Offset(flashOriginX, flashOriginY)
                        )
                        // Branching forked lightning bolt (drawn cleanly in non-subtle mode)
                        if (!subtleMode) {
                            val bolt = Path().apply {
                                moveTo(flashOriginX, flashOriginY)
                                lineTo(flashOriginX - w * 0.05f, h * 0.22f)
                                lineTo(flashOriginX + w * 0.02f, h * 0.27f)
                                lineTo(flashOriginX - w * 0.07f, h * 0.38f)
                                lineTo(flashOriginX - w * 0.03f, h * 0.44f)
                                lineTo(flashOriginX - w * 0.09f, h * 0.56f)
                            }
                            val branch = Path().apply {
                                moveTo(flashOriginX + w * 0.02f, h * 0.27f)
                                lineTo(flashOriginX + w * 0.09f, h * 0.35f)
                                lineTo(flashOriginX + w * 0.06f, h * 0.42f)
                            }
                            drawPath(
                                bolt,
                                color = Color(0xFF93C5FD).copy(alpha = 0.48f * pulse),
                                style = Stroke(width = 7.5f, cap = StrokeCap.Round)
                            )
                            drawPath(
                                bolt,
                                color = Color(0xFFF8FAFF).copy(alpha = 0.92f * pulse),
                                style = Stroke(width = 2.1f, cap = StrokeCap.Round)
                            )
                            drawPath(
                                branch,
                                color = Color(0xFFE0F2FE).copy(alpha = 0.72f * pulse),
                                style = Stroke(width = 1.4f, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
            }

            AtmosphereWeather.SNOW -> {
                // 3-depth-layer bokeh snowflakes + foreground delicate 6-branch crystalline flakes
                for (i in 0 until activeCount) {
                    val s = seeds[i]
                    val depthSpeed = 0.045f + s.depth * 0.085f + s.speed * 0.03f
                    val prog = (s.y0 + t * depthSpeed) % 1.08f - 0.04f
                    val y = prog * h
                    val driftAmp = 14f + s.depth * 26f
                    val x = ((s.x0 * w) + sin(t * s.sway + s.phase) * driftAmp + t * (6f + s.depth * 10f) + w * 4f) % w
                    val r = (2.0f + s.depth * 4.8f) * (if (subtleMode) 0.78f else 1f)
                    val a = (0.30f + s.depth * 0.58f) * intensityAlpha
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = a),
                                Color(0xFFEAF4FF).copy(alpha = a * 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(x, y),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(x, y)
                    )
                    // Foreground large flakes show crisp rotating 6-point crystal star
                    if (s.depth > 0.76f && !subtleMode) {
                        val cr = r * 1.15f
                        val rot = t * (16f + s.speed * 20f) + s.phase * 40f
                        rotate(rot, Offset(x, y)) {
                            for (arm in 0..2) {
                                val ang = (arm * 60.0) * PI / 180.0
                                val dx = cos(ang).toFloat() * cr
                                val dy = sin(ang).toFloat() * cr
                                drawLine(
                                    color = Color.White.copy(alpha = a * 0.78f),
                                    start = Offset(x - dx, y - dy),
                                    end = Offset(x + dx, y + dy),
                                    strokeWidth = 1.0f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }

            AtmosphereWeather.FOG -> {
                val fogBase = if (atmosphere.isDark) Color(0xFFA2B5CA) else Color(0xFFF7FAFD)
                // Multi-depth rolling volumetric fog banks veiling upper, mid, and lower horizon
                for (band in 0..4) {
                    val drift = sin(t * (0.14f + band * 0.055f) + band * 1.55f) * w * 0.16f
                    val y = h * (0.24f + band * 0.16f)
                    val bandAlpha = (0.22f + band * 0.055f) * intensityAlpha
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                fogBase.copy(alpha = bandAlpha),
                                fogBase.copy(alpha = bandAlpha * 0.42f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f + drift, y),
                            radius = w * 0.92f
                        ),
                        topLeft = Offset(-w * 0.42f + drift, y - h * 0.17f),
                        size = Size(w * 1.84f, h * 0.34f)
                    )
                }
                // Floating backlit micro-mist haze motes
                val moteCount = (activeCount * 0.35f).toInt()
                for (i in 0 until moteCount) {
                    val s = seeds[i]
                    val mx = ((s.x0 * w) + t * (5f + s.speed * 6f) + sin(t * 0.6f + s.phase) * 14f) % w
                    val my = h * (0.15f + s.y0 * 0.78f) + cos(t * 0.4f + s.phase) * 10f
                    drawCircle(
                        color = fogBase.copy(alpha = (0.16f + s.depth * 0.22f) * intensityAlpha),
                        radius = 1.5f + s.depth * 2.5f,
                        center = Offset(mx, my)
                    )
                }
            }

            AtmosphereWeather.WINDY -> {
                val airCol = (if (atmosphere.isDark) Color(0xFFD6E6F7) else Color.White)
                    .copy(alpha = 0.34f * intensityAlpha)
                // Graceful layered wind-current ribbons with curling gust spirals
                for (k in 0..5) {
                    val speed = 0.28f + (k % 3) * 0.10f
                    val prog = ((t * speed + k * 0.21f) % 1.48f) - 0.24f
                    val wx = prog * w
                    val wy = h * (0.12f + k * 0.145f)
                    val span = w * (0.28f + (k % 2) * 0.12f)
                    val path = Path().apply {
                        moveTo(wx - span, wy + 8f)
                        cubicTo(wx - span * 0.45f, wy - 18f, wx + span * 0.15f, wy + 14f, wx + span * 0.65f, wy - 6f)
                        // Delicate upward curling gust tail on alternating streams
                        if (k % 2 == 0) {
                            cubicTo(wx + span * 0.85f, wy - 14f, wx + span * 0.72f, wy - 28f, wx + span * 0.56f, wy - 20f)
                        }
                    }
                    drawPath(
                        path,
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, airCol, airCol.copy(alpha = airCol.alpha * 0.55f), Color.Transparent),
                            startX = wx - span,
                            endX = wx + span * 0.90f
                        ),
                        style = Stroke(width = 1.3f + (k % 2) * 0.7f, cap = StrokeCap.Round)
                    )
                }
                drawRealisticSeasonalDrift(
                    atmosphere = atmosphere,
                    seeds = seeds,
                    count = (activeCount * 0.72f).toInt(),
                    t = t * 2.2f,
                    windBoost = 3.2f,
                    alphaScale = intensityAlpha
                )
            }

            AtmosphereWeather.OVERCAST -> {
                // Soft moody overcast light shafts peeking gently from behind heavy cloud decks
                if (!subtleMode) {
                    val beamCol = (if (atmosphere.isDark) Color(0xFF7B93B8) else Color(0xFFE6EEF6))
                        .copy(alpha = 0.12f * intensityAlpha)
                    for (b in 0..1) {
                        val bx = w * (0.28f + b * 0.42f) + sin(t * 0.12f + b) * w * 0.04f
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(beamCol, Color.Transparent),
                                start = Offset(bx, h * 0.18f),
                                end = Offset(bx - w * 0.12f, h * 0.68f)
                            ),
                            start = Offset(bx, h * 0.18f),
                            end = Offset(bx - w * 0.12f, h * 0.68f),
                            strokeWidth = w * 0.15f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                drawRealisticSeasonalDrift(
                    atmosphere = atmosphere,
                    seeds = seeds,
                    count = (activeCount * 0.26f).toInt(),
                    t = t * 0.85f,
                    windBoost = 0.35f,
                    alphaScale = intensityAlpha * 0.85f
                )
            }

            AtmosphereWeather.CLOUDY -> {
                // Sunlit / moonlit warm glow softly diffusing between drifting clouds
                if (!subtleMode) {
                    val glowCol = if (atmosphere.isDark) Color(0xFF9AC0F0) else Color(0xFFFFF6D6)
                    val gx = w * (0.5f + 0.12f * sin(t * 0.15f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowCol.copy(alpha = 0.16f * intensityAlpha), Color.Transparent),
                            center = Offset(gx, h * 0.22f),
                            radius = w * 0.44f
                        ),
                        radius = w * 0.44f,
                        center = Offset(gx, h * 0.22f)
                    )
                }
                drawRealisticSeasonalDrift(
                    atmosphere = atmosphere,
                    seeds = seeds,
                    count = (activeCount * 0.36f).toInt(),
                    t = t,
                    windBoost = 0.55f,
                    alphaScale = intensityAlpha
                )
            }

            AtmosphereWeather.CLEAR -> {
                // Warm floating sunlit bokeh motes in daytime Clear skies
                if (!atmosphere.isDark && !subtleMode) {
                    val moteCol = when (atmosphere.dayPeriod) {
                        DayPeriodType.DUSK -> Color(0xFFFFD8A8)
                        DayPeriodType.MORNING -> Color(0xFFFFEED2)
                        else -> Color(0xFFFFFBE6)
                    }
                    for (i in 0 until 12) {
                        val s = seeds[i]
                        val bx = ((s.x0 * w) + sin(t * 0.35f + s.phase) * 20f + w) % w
                        val by = h * (0.14f + s.y0 * 0.62f) + cos(t * 0.28f + s.phase) * 14f
                        val pulse = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * 0.9f + s.phase))
                        val br = 4f + s.depth * 9f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(moteCol.copy(alpha = 0.24f * pulse * intensityAlpha), Color.Transparent),
                                center = Offset(bx, by),
                                radius = br
                            ),
                            radius = br,
                            center = Offset(bx, by)
                        )
                    }
                }
                drawRealisticSeasonalDrift(
                    atmosphere = atmosphere,
                    seeds = seeds,
                    count = (activeCount * 0.40f).toInt(),
                    t = t,
                    windBoost = 0.45f,
                    alphaScale = intensityAlpha
                )
            }
        }

        // 6. Interactive seasonal burst triggered by tapping Cnote icon
        if (burstAgeSec < 2.5f) {
            val bp = burstAgeSec / 2.5f
            val fade = (1f - bp * bp).coerceIn(0f, 1f)
            val ox = w * 0.22f
            val oy = h * 0.09f
            for (i in 0 until 22) {
                val s = seeds[i]
                val ang = -0.25f + s.x0 * 2.1f
                val dist = (35f + s.speed * 250f) * bp
                val px = ox + cos(ang) * dist + sin(bp * 6f + s.phase) * 16f
                val py = oy + sin(ang) * dist + bp * bp * 165f
                drawRealisticBotanicalParticle(
                    season = atmosphere.season,
                    isDark = atmosphere.isDark,
                    x = px,
                    y = py,
                    size = 4.5f + s.depth * 5.5f,
                    angleDeg = bp * 240f + s.phase * 50f,
                    flipPhase = bp * 6f + s.phase,
                    tintIdx = s.tintIdx,
                    alpha = fade * 0.85f
                )
            }
        }
    }
}

/**
 * Painterly volumetric cloud built from overlapping feathered radial gradients
 * with sunlit upper crest and softly shaded cloud base.
 */
private fun DrawScope.drawVolumetricCloud(
    cx: Float,
    cy: Float,
    cw: Float,
    topColor: Color,
    shadowColor: Color,
    alpha: Float
) {
    val puffs = listOf(
        Triple(-0.34f, 0.06f, 0.26f),
        Triple(-0.14f, -0.05f, 0.34f),
        Triple(0.10f, -0.08f, 0.38f),
        Triple(0.32f, 0.04f, 0.28f),
        Triple(0.02f, 0.08f, 0.34f)
    )
    // Soft cloud shadow base
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(shadowColor.copy(alpha = alpha * 0.72f), Color.Transparent),
            center = Offset(cx, cy + cw * 0.08f),
            radius = cw * 0.56f
        ),
        topLeft = Offset(cx - cw * 0.54f, cy - cw * 0.08f),
        size = Size(cw * 1.08f, cw * 0.32f)
    )
    // Feathered sunlit upper puffs
    puffs.forEach { (ox, oy, rad) ->
        val px = cx + ox * cw
        val py = cy + oy * cw
        val r = rad * cw
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    topColor.copy(alpha = alpha * 0.92f),
                    lerp(topColor, shadowColor, 0.38f).copy(alpha = alpha * 0.45f),
                    Color.Transparent
                ),
                center = Offset(px, py - r * 0.18f),
                radius = r
            ),
            radius = r,
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawRealisticSeasonalDrift(
    atmosphere: AtmosphereState,
    seeds: List<ParticleSeed>,
    count: Int,
    t: Float,
    windBoost: Float,
    alphaScale: Float
) {
    val w = size.width
    val h = size.height
    for (i in 0 until count.coerceAtMost(seeds.size)) {
        val s = seeds[i]
        if (atmosphere.season == SeasonType.SUMMER && atmosphere.isDark) {
            // Organic glowing summer night fireflies with soft bokeh bloom
            val fx = ((s.x0 * w) + sin(t * (0.35f + s.speed * 0.35f) + s.phase) * 32f + w) % w
            val fy = h * (0.25f + s.y0 * 0.68f) + cos(t * 0.5f + s.phase) * 20f
            val blink = (0.5f + 0.5f * sin(t * (1.4f + s.speed) + s.phase)).let { it * it }
            val r = 2.0f + s.depth * 2.2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFD9FF6E).copy(alpha = 0.58f * blink * alphaScale),
                        Color(0xFF9AE63E).copy(alpha = 0.16f * blink * alphaScale),
                        Color.Transparent
                    ),
                    center = Offset(fx, fy),
                    radius = r * 4.5f
                ),
                radius = r * 4.5f,
                center = Offset(fx, fy)
            )
            drawCircle(
                color = Color(0xFFFFFDE6).copy(alpha = 0.92f * blink * alphaScale),
                radius = r * 0.48f,
                center = Offset(fx, fy)
            )
        } else {
            val fallRate = when (atmosphere.season) {
                SeasonType.WINTER -> 0.042f + s.depth * 0.055f
                SeasonType.SUMMER -> 0.025f + s.depth * 0.030f
                else -> 0.048f + s.depth * 0.062f
            }
            val prog = (s.y0 + t * fallRate) % 1.08f - 0.04f
            val y = prog * h
            val x = ((s.x0 * w) + t * (12f + s.depth * 14f) * windBoost + sin(t * s.sway + s.phase) * (18f + s.depth * 18f) + w * 4f) % w
            val pSize = 3.6f + s.depth * 5.2f
            val rot = t * (22f + s.speed * 24f) + s.phase * 57f
            drawRealisticBotanicalParticle(
                season = atmosphere.season,
                isDark = atmosphere.isDark,
                x = x,
                y = y,
                size = pSize,
                angleDeg = rot,
                flipPhase = t * (1.5f + s.speed) + s.phase,
                tintIdx = s.tintIdx,
                alpha = (0.30f + s.depth * 0.48f) * alphaScale
            )
        }
    }
}

private fun DrawScope.drawRealisticBotanicalParticle(
    season: SeasonType,
    isDark: Boolean,
    x: Float,
    y: Float,
    size: Float,
    angleDeg: Float,
    flipPhase: Float,
    tintIdx: Int,
    alpha: Float
) {
    // Realistic 3D tumble foreshortening as petals/leaves rotate in air
    val tiltScale = 0.35f + 0.65f * abs(cos(flipPhase))
    when (season) {
        SeasonType.SPRING -> {
            val tipCol = when (tintIdx) {
                0 -> Color(0xFFFFD8E8)
                1 -> Color(0xFFFFE8F1)
                else -> Color(0xFFF9BED6)
            }.copy(alpha = alpha)
            val baseCol = Color(0xFFE88FB4).copy(alpha = alpha * 0.85f)
            rotate(angleDeg, Offset(x, y)) {
                val hw = size * 0.56f * tiltScale
                val hh = size * 0.72f
                val p = Path().apply {
                    moveTo(x, y - hh)
                    cubicTo(x + hw * 1.1f, y - hh * 0.5f, x + hw * 0.85f, y + hh * 0.5f, x, y + hh)
                    cubicTo(x - hw * 0.85f, y + hh * 0.5f, x - hw * 1.1f, y - hh * 0.5f, x, y - hh)
                    close()
                }
                drawPath(p, brush = Brush.verticalGradient(listOf(tipCol, baseCol), y - hh, y + hh))
            }
        }

        SeasonType.SUMMER -> {
            val col = if (isDark) Color(0xFFD9FF70) else Color(0xFFFFFBE0)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(col.copy(alpha = alpha * 0.85f), Color.Transparent),
                    center = Offset(x, y),
                    radius = size * 0.65f
                ),
                radius = size * 0.65f,
                center = Offset(x, y)
            )
        }

        SeasonType.AUTUMN -> {
            val colTop = when (tintIdx) {
                0 -> Color(0xFFD96432)
                1 -> Color(0xFFE8A43C)
                else -> Color(0xFFB54128)
            }.copy(alpha = alpha)
            val colBot = Color(0xFF7D2E18).copy(alpha = alpha * 0.82f)
            rotate(angleDeg, Offset(x, y)) {
                val hw = size * 0.64f * tiltScale
                val hh = size * 0.82f
                val p = Path().apply {
                    moveTo(x, y - hh)
                    quadraticTo(x + hw * 1.15f, y - hh * 0.1f, x, y + hh)
                    quadraticTo(x - hw * 1.15f, y - hh * 0.1f, x, y - hh)
                    close()
                }
                drawPath(p, brush = Brush.verticalGradient(listOf(colTop, colBot), y - hh, y + hh))
                drawLine(
                    color = colBot.copy(alpha = alpha * 0.65f),
                    start = Offset(x, y - hh * 0.65f),
                    end = Offset(x, y + hh * 0.72f),
                    strokeWidth = 0.75f
                )
            }
        }

        SeasonType.WINTER -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = alpha * 0.90f), Color.Transparent),
                    center = Offset(x, y),
                    radius = size * 0.58f
                ),
                radius = size * 0.58f,
                center = Offset(x, y)
            )
        }
    }
}

/**
 * Refined, realistic glassmorphic seasonal & weather card edge treatment.
 * Combines subtle sculpted TOP rim accents + BOTTOM interior accumulation
 * (soft shaded snowdrifts & frosted corners, realistic windowpane raindrops, dappled sunlight,
 * delicate shaded petals/leaves) while maintaining high legibility and glass depth.
 */
fun Modifier.seasonalCardDecoration(
    atmosphere: AtmosphereState,
    cornerRadius: Dp = 18.dp,
    isHeroCard: Boolean = false,
    showTopDecoration: Boolean = false
): Modifier = composed {
    if (!atmosphere.isActive) return@composed this

    this.drawWithContent {
        drawContent()

        val w = size.width
        val h = size.height
        val rPx = cornerRadius.toPx()
        val clip = Path().apply {
            addRoundRect(RoundRect(Rect(0f, 0f, w, h), CornerRadius(rPx, rPx)))
        }

        clipPath(clip) {
            // Subtle glass top specular rim & delicate border sheen
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (atmosphere.isDark) 0.18f else 0.55f),
                        Color.White.copy(alpha = if (atmosphere.isDark) 0.04f else 0.14f)
                    )
                ),
                cornerRadius = CornerRadius(rPx, rPx),
                style = Stroke(width = 0.85.dp.toPx())
            )

            // Strictly seasonal card/tab decorations (weather changes do NOT alter tabs or cards)
            when (atmosphere.season) {
                SeasonType.WINTER -> {
                    val snowHighlight = if (atmosphere.isDark) Color(0xFFEAF3FC).copy(alpha = 0.82f)
                    else Color(0xFFFFFFFF).copy(alpha = 0.95f)
                    val snowShade = if (atmosphere.isDark) Color(0xFF9DB8D6).copy(alpha = 0.68f)
                    else Color(0xFFD6E5F4).copy(alpha = 0.88f)
                    val contactShadow = Color(0xFF5D7FA3).copy(alpha = if (atmosphere.isDark) 0.26f else 0.16f)

                    if (showTopDecoration) {
                        // Subtle frosted corner ice sheen
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFDCEEFF).copy(alpha = if (atmosphere.isDark) 0.12f else 0.28f), Color.Transparent),
                                center = Offset(0f, 0f),
                                radius = 38.dp.toPx()
                            ),
                            radius = 38.dp.toPx(),
                            center = Offset(0f, 0f)
                        )

                        // TOP sculpted snow cap with realistic sunlit crest -> blue-ice under-shadow
                        val topThick = (if (isHeroCard) 8.dp else 4.8.dp).toPx()
                        val topSnow = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w, 0f)
                            lineTo(w, topThick * 0.72f)
                            cubicTo(w * 0.78f, topThick * 1.38f, w * 0.62f, topThick * 0.42f, w * 0.44f, topThick * 1.08f)
                            cubicTo(w * 0.26f, topThick * 1.50f, w * 0.12f, topThick * 0.50f, 0f, topThick * 0.88f)
                            close()
                        }
                        drawPath(
                            topSnow,
                            color = contactShadow,
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                        drawPath(
                            topSnow,
                            brush = Brush.verticalGradient(
                                colors = listOf(snowHighlight, snowShade),
                                startY = 0f,
                                endY = topThick * 1.45f
                            )
                        )

                        // Delicate translucent tapered icicles ONLY when top decoration is enabled
                        if (isHeroCard) {
                            val icicleSpots = listOf(0.11f to 1.0f, 0.15f to 0.62f, 0.88f to 0.85f)
                            icicleSpots.forEach { (xf, scale) ->
                                val ix = w * xf
                                val topY = topThick * 0.55f
                                val iLen = 9.dp.toPx() * scale
                                val halfW = 2.0.dp.toPx() * scale
                                val icicle = Path().apply {
                                    moveTo(ix - halfW, topY)
                                    lineTo(ix + halfW, topY)
                                    lineTo(ix, topY + iLen)
                                    close()
                                }
                                drawPath(
                                    icicle,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFFE0F2FE).copy(alpha = 0.78f),
                                            Color.White.copy(alpha = 0.28f)
                                        ),
                                        startY = topY,
                                        endY = topY + iLen
                                    )
                                )
                            }
                        }
                    }

                    // BOTTOM interior soft accumulated snowdrift along card floor
                    val botThick = (if (isHeroCard) 10.5.dp else 5.8.dp).toPx()
                    val botSnow = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, h - botThick * 0.68f)
                        cubicTo(w * 0.18f, h - botThick * 1.24f, w * 0.36f, h - botThick * 0.36f, w * 0.58f, h - botThick * 0.96f)
                        cubicTo(w * 0.76f, h - botThick * 1.32f, w * 0.88f, h - botThick * 0.48f, w, h - botThick * 0.76f)
                        lineTo(w, h)
                        close()
                    }
                    drawPath(botSnow, color = contactShadow, style = Stroke(width = 2.dp.toPx()))
                    drawPath(
                        botSnow,
                        brush = Brush.verticalGradient(
                            colors = listOf(snowHighlight, snowShade),
                            startY = h - botThick * 1.25f,
                            endY = h
                        )
                    )
                }

                SeasonType.SPRING -> {
                    if (showTopDecoration) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFBCFE8).copy(alpha = if (atmosphere.isDark) 0.12f else 0.28f), Color.Transparent),
                                center = Offset(w * 0.04f, 0f),
                                radius = 46.dp.toPx()
                            ),
                            radius = 46.dp.toPx(),
                            center = Offset(w * 0.04f, 0f)
                        )
                        if (isHeroCard) {
                            drawRealisticBotanicalParticle(SeasonType.SPRING, atmosphere.isDark, w * 0.06f, 8.dp.toPx(), 6.5.dp.toPx(), -22f, 0.3f, 0, 0.78f)
                        }
                    }
                    // Soft sunlit spring mist along bottom edge
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xFF86EFAC).copy(alpha = if (atmosphere.isDark) 0.10f else 0.14f)),
                            startY = h - 10.dp.toPx(),
                            endY = h
                        ),
                        topLeft = Offset(0f, h - 10.dp.toPx()),
                        size = Size(w, 10.dp.toPx())
                    )
                    if (isHeroCard) {
                        drawRealisticBotanicalParticle(SeasonType.SPRING, atmosphere.isDark, w * 0.86f, h - 6.dp.toPx(), 5.5.dp.toPx(), 42f, 0.6f, 2, 0.72f)
                    } else {
                        drawRealisticBotanicalParticle(SeasonType.SPRING, atmosphere.isDark, w * 0.90f, h - 5.dp.toPx(), 4.8.dp.toPx(), 35f, 0.5f, 1, 0.58f)
                    }
                }

                SeasonType.SUMMER -> {
                    if (showTopDecoration) {
                        val sunCol = if (atmosphere.isDark) Color(0xFF9AE63E) else Color(0xFFFFF8C5)
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(sunCol.copy(alpha = if (atmosphere.isDark) 0.12f else 0.30f), Color.Transparent),
                                center = Offset(w * 0.12f, 4.dp.toPx()),
                                radius = 44.dp.toPx()
                            ),
                            topLeft = Offset(w * 0.12f - 44.dp.toPx(), -36.dp.toPx()),
                            size = Size(88.dp.toPx(), 68.dp.toPx())
                        )
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xFF10B981).copy(alpha = if (atmosphere.isDark) 0.12f else 0.12f)),
                            startY = h - 9.dp.toPx(),
                            endY = h
                        ),
                        topLeft = Offset(0f, h - 9.dp.toPx()),
                        size = Size(w, 9.dp.toPx())
                    )
                }

                SeasonType.AUTUMN -> {
                    if (showTopDecoration) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFBD38D).copy(alpha = if (atmosphere.isDark) 0.11f else 0.24f), Color.Transparent),
                                center = Offset(w * 0.05f, 0f),
                                radius = 44.dp.toPx()
                            ),
                            radius = 44.dp.toPx(),
                            center = Offset(w * 0.05f, 0f)
                        )
                        if (isHeroCard) {
                            drawRealisticBotanicalParticle(SeasonType.AUTUMN, atmosphere.isDark, w * 0.07f, 8.dp.toPx(), 6.8.dp.toPx(), -34f, 0.2f, 0, 0.76f)
                        }
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xFFD97706).copy(alpha = if (atmosphere.isDark) 0.12f else 0.13f)),
                            startY = h - 10.dp.toPx(),
                            endY = h
                        ),
                        topLeft = Offset(0f, h - 10.dp.toPx()),
                        size = Size(w, 10.dp.toPx())
                    )
                    if (isHeroCard) {
                        drawRealisticBotanicalParticle(SeasonType.AUTUMN, atmosphere.isDark, w * 0.84f, h - 6.dp.toPx(), 6.dp.toPx(), 55f, 0.4f, 1, 0.72f)
                    } else {
                        drawRealisticBotanicalParticle(SeasonType.AUTUMN, atmosphere.isDark, w * 0.90f, h - 5.dp.toPx(), 5.dp.toPx(), 48f, 0.4f, 0, 0.56f)
                    }
                }
            }
        }
    }
}
