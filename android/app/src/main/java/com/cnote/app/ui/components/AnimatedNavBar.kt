package com.cnote.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.cnote.app.theme.AtmosphereState
import com.cnote.app.theme.LocalCnoteAtmosphere
import com.cnote.app.theme.LocalCnoteThemeSpec
import com.cnote.app.theme.SeasonType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Low-profile, text-free custom bottom navigation bar with 3 richly colored animated Canvas illustrations:
 * 0: Cozy Cottage (unselected: calm outline house -> selected: terracotta roof, cream wall, green hill, drifting clouds + glowing lit window)
 * 1: Diary Notebook (unselected: closed hardcover -> selected: opens ivory pages + colorful pen writing a live ink trail)
 * 2: Happy Face (unselected: calm bowed resting face -> selected: glossy golden face lifts up with smiling crescent eyes, rosy cheeks, wide beaming smile + glowing lightbulb)
 */
@Composable
fun CnoteAnimatedBottomBar(
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    val atmosphere = LocalCnoteAtmosphere.current
    val surfaceCol = if (atmosphere.isActive) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = surfaceCol,
        tonalElevation = if (atmosphere.isActive) 0.dp else 2.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (atmosphere.isActive) 56.dp else 50.dp)
            ) {
                // Miniature Four-Seasons bottom meadow, trees, flowers, or snowdrifts
                if (atmosphere.isActive) {
                    NavBarSeasonalEcologyStrip(
                        atmosphere = atmosphere,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(22.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 3.dp, bottom = if (atmosphere.isActive) 5.dp else 0.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavIconSlot(onClick = { onSelectIndex(0) }) {
                        AnimatedHouseNavIcon(selected = selectedIndex == 0, atmosphere = atmosphere)
                    }
                    NavIconSlot(onClick = { onSelectIndex(1) }) {
                        AnimatedDiaryBookNavIcon(selected = selectedIndex == 1)
                    }
                    NavIconSlot(onClick = { onSelectIndex(2) }) {
                        AnimatedThinkingFaceNavIcon(selected = selectedIndex == 2)
                    }
                }
            }
        }
    }
}

/**
 * Painterly realistic miniature Four-Seasons ground horizon along the bottom of the nav bar:
 * gradient-shaded rolling hills, tapered branching seasonal trees (tiered snow pines, shaded
 * sakura/lush canopies/maple clusters), fine swaying grass blades, and delicate botanical accents.
 */
@Composable
private fun NavBarSeasonalEcologyStrip(
    atmosphere: AtmosphereState,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "ecoSway")
    val sway by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "treeSway"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "fireflyBlink"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val darkDim = if (atmosphere.isDark) 0.45f else 1.0f
        val swayPx = sway * 1.15f
        val isWinter = atmosphere.season == SeasonType.WINTER

        // 1. Atmospheric gradient-shaded rolling hills (strictly seasonal, unaffected by weather)
        val (backTop, backBot, frontTop, frontBot) = when {
            isWinter -> if (atmosphere.isDark) {
                listOf(Color(0xFF7B95B5).copy(alpha = 0.36f), Color(0xFF283A52).copy(alpha = 0.50f), Color(0xFFC5D8EC).copy(alpha = 0.56f), Color(0xFF47607E).copy(alpha = 0.62f))
            } else {
                listOf(Color(0xFFD5E3F0).copy(alpha = 0.72f), Color(0xFFB5CADF).copy(alpha = 0.65f), Color(0xFFFFFFFF).copy(alpha = 0.94f), Color(0xFFDDE9F5).copy(alpha = 0.88f))
            }
            atmosphere.season == SeasonType.SPRING -> listOf(
                lerp(Color(0xFF243D37), Color(0xFFA7D9B4), darkDim).copy(alpha = 0.44f),
                lerp(Color(0xFF162925), Color(0xFF78B88C), darkDim).copy(alpha = 0.36f),
                lerp(Color(0xFF2B4D3E), Color(0xFF7EC88B), darkDim).copy(alpha = 0.64f),
                lerp(Color(0xFF1A3329), Color(0xFF4E9C66), darkDim).copy(alpha = 0.58f)
            )
            atmosphere.season == SeasonType.SUMMER -> listOf(
                lerp(Color(0xFF16332D), Color(0xFF56A884), darkDim).copy(alpha = 0.44f),
                lerp(Color(0xFF0E2420), Color(0xFF2F7D5B), darkDim).copy(alpha = 0.38f),
                lerp(Color(0xFF1B4536), Color(0xFF3E9C6B), darkDim).copy(alpha = 0.66f),
                lerp(Color(0xFF102E24), Color(0xFF236E49), darkDim).copy(alpha = 0.62f)
            )
            else -> listOf( // AUTUMN
                lerp(Color(0xFF402E24), Color(0xFFDDB67D), darkDim).copy(alpha = 0.44f),
                lerp(Color(0xFF2B1E18), Color(0xFFB38650), darkDim).copy(alpha = 0.38f),
                lerp(Color(0xFF543624), Color(0xFFD18E4B), darkDim).copy(alpha = 0.62f),
                lerp(Color(0xFF362217), Color(0xFF9C5E2D), darkDim).copy(alpha = 0.58f)
            )
        }

        val backHill = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.58f)
            cubicTo(w * 0.20f, h * 0.28f, w * 0.44f, h * 0.72f, w * 0.68f, h * 0.38f)
            cubicTo(w * 0.84f, h * 0.18f, w * 0.94f, h * 0.52f, w, h * 0.44f)
            lineTo(w, h)
            close()
        }
        drawPath(backHill, Brush.verticalGradient(listOf(backTop, backBot), h * 0.20f, h))

        val frontHill = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.70f)
            cubicTo(w * 0.18f, h * 0.48f, w * 0.38f, h * 0.84f, w * 0.56f, h * 0.58f)
            cubicTo(w * 0.76f, h * 0.34f, w * 0.88f, h * 0.80f, w, h * 0.64f)
            lineTo(w, h)
            close()
        }
        drawPath(frontHill, Brush.verticalGradient(listOf(frontTop, frontBot), h * 0.36f, h))

        // 2. Delicate fine grass blades leaning organically in the breeze (Spring / Summer / Autumn)
        if (!isWinter) {
            val bladeCol = lerp(frontBot, frontTop, 0.35f).copy(alpha = 0.65f)
            for (g in 0 until 24) {
                val gx = w * ((g + 0.4f) / 24f)
                val baseY = h * (0.76f + (g % 3) * 0.05f)
                val bh = h * (0.18f + (g % 4) * 0.04f)
                val lean = ((g % 3) - 1) * 1.6f + swayPx * 0.65f
                val blade = Path().apply {
                    moveTo(gx, baseY)
                    quadraticTo(gx + lean * 0.5f, baseY - bh * 0.55f, gx + lean, baseY - bh)
                }
                drawPath(blade, bladeCol, style = Stroke(width = 1.0f, cap = StrokeCap.Round))
            }
        }

        // 3. Layered botanical trees tucked gracefully along the left/between/right margins
        val treeSpots = listOf(0.05f to 1.05f, 0.335f to 0.78f, 0.665f to 0.82f, 0.95f to 1.08f)
        val trunkDark = if (atmosphere.isDark) Color(0xFF36271E) else Color(0xFF5D4030)

        treeSpots.forEach { (xf, scale) ->
            val tx = w * xf
            val baseY = h * 0.84f
            val treeH = h * 0.72f * scale

            // Tapered organic trunk + subtle side bough
            val trunkPath = Path().apply {
                moveTo(tx - 1.5f * scale, baseY)
                lineTo(tx - 0.6f * scale + swayPx * 0.35f, baseY - treeH * 0.56f)
                lineTo(tx + 0.6f * scale + swayPx * 0.35f, baseY - treeH * 0.56f)
                lineTo(tx + 1.5f * scale, baseY)
                close()
            }
            drawPath(trunkPath, trunkDark.copy(alpha = 0.82f))

            val cx = tx + swayPx * 0.8f
            val cy = baseY - treeH * 0.68f

            when {
                isWinter -> {
                    // Multi-tiered evergreen conifer with shaded pine needles & feathered snow dusting
                    val pineShade = if (atmosphere.isDark) Color(0xFF1F3C3B) else Color(0xFF285549)
                    val pineLit = if (atmosphere.isDark) Color(0xFF335B57) else Color(0xFF3D7765)
                    for (tier in 0..2) {
                        val ty = cy - treeH * (0.36f - tier * 0.22f)
                        val tw = treeH * (0.18f + tier * 0.11f)
                        val th = treeH * 0.30f
                        val tierPath = Path().apply {
                            moveTo(cx, ty)
                            lineTo(cx - tw, ty + th)
                            quadraticTo(cx, ty + th * 0.84f, cx + tw, ty + th)
                            close()
                        }
                        drawPath(tierPath, Brush.verticalGradient(listOf(pineLit, pineShade), ty, ty + th))
                        // Soft snow dusting along top slope of each pine tier
                        val dust = Path().apply {
                            moveTo(cx, ty)
                            lineTo(cx - tw * 0.62f, ty + th * 0.48f)
                            quadraticTo(cx, ty + th * 0.28f, cx + tw * 0.62f, ty + th * 0.48f)
                            close()
                        }
                        drawPath(dust, Color.White.copy(alpha = if (atmosphere.isDark) 0.72f else 0.90f))
                    }
                }
                else -> {
                    // Feathered painterly multi-puff foliage (shaded underside + sunlit upper crown)
                    val (shadeCol, litCol) = when (atmosphere.season) {
                        SeasonType.SPRING -> lerp(Color(0xFF5A3349), Color(0xFFE088AC), darkDim) to
                            lerp(Color(0xFF8C5370), Color(0xFFFFDCE9), darkDim)
                        SeasonType.SUMMER -> lerp(Color(0xFF12382B), Color(0xFF1F6E4B), darkDim) to
                            lerp(Color(0xFF225944), Color(0xFF66BA7E), darkDim)
                        else -> {
                            val warm = if (xf < 0.5f) Color(0xFFC85428) else Color(0xFFDB9632)
                            lerp(Color(0xFF4A251B), warm, darkDim) to
                                lerp(Color(0xFF703A28), Color(0xFFF5C968), darkDim)
                        }
                    }
                    val clusters = listOf(
                        Triple(-0.22f, 0.08f, 0.24f),
                        Triple(0.22f, 0.06f, 0.23f),
                        Triple(0f, -0.08f, 0.30f),
                        Triple(-0.08f, -0.14f, 0.22f)
                    )
                    clusters.forEach { (ox, oy, rr) ->
                        val px = cx + ox * treeH
                        val py = cy + oy * treeH
                        val rad = rr * treeH
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(litCol.copy(alpha = 0.88f), shadeCol.copy(alpha = 0.78f), Color.Transparent),
                                center = Offset(px - rad * 0.2f, py - rad * 0.25f),
                                radius = rad
                            ),
                            radius = rad,
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }

        // 4. Subtle realistic ground highlights (petals, bokeh fireflies, fallen leaves, snow shimmer)
        when {
            isWinter -> {
                listOf(0.16f, 0.45f, 0.78f).forEach { xf ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.75f * glowPulse), Color.Transparent),
                            center = Offset(w * xf, h * 0.74f),
                            radius = 3.2f
                        ),
                        radius = 3.2f,
                        center = Offset(w * xf, h * 0.74f)
                    )
                }
            }
            atmosphere.season == SeasonType.SPRING -> {
                listOf(0.15f to Color(0xFFFFC2DA), 0.25f to Color(0xFFFFF0F6), 0.47f to Color(0xFFFFD8E8), 0.79f to Color(0xFFFFF0F6)).forEach { (xf, col) ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(col.copy(alpha = 0.85f * darkDim), Color.Transparent),
                            center = Offset(w * xf, h * 0.77f),
                            radius = 3.0f
                        ),
                        radius = 3.0f,
                        center = Offset(w * xf, h * 0.77f)
                    )
                }
            }
            atmosphere.season == SeasonType.SUMMER -> {
                if (atmosphere.isDark) {
                    listOf(0.22f, 0.51f, 0.82f).forEachIndexed { idx, xf ->
                        val p = if (idx % 2 == 0) glowPulse else (1.25f - glowPulse).coerceIn(0.2f, 1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFD9FF70).copy(alpha = 0.78f * p), Color.Transparent),
                                center = Offset(w * xf, h * 0.48f),
                                radius = 5.2f
                            ),
                            radius = 5.2f,
                            center = Offset(w * xf, h * 0.48f)
                        )
                    }
                } else {
                    listOf(0.18f, 0.46f, 0.80f).forEach { xf ->
                        drawCircle(Color(0xFFFFF8D6).copy(alpha = 0.78f), 1.8f, Offset(w * xf, h * 0.79f))
                    }
                }
            }
            else -> {
                listOf(0.15f to Color(0xFFC85428), 0.43f to Color(0xFFDB9632), 0.82f to Color(0xFFC85428)).forEach { (xf, col) ->
                    drawOval(
                        color = col.copy(alpha = 0.72f * darkDim),
                        topLeft = Offset(w * xf, h * 0.76f),
                        size = Size(5.0f, 2.2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavIconSlot(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 88.dp, height = 46.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun AnimatedHouseNavIcon(
    selected: Boolean,
    atmosphere: AtmosphereState = AtmosphereState()
) {
    val outlineMuted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)

    val progress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "houseProgress"
    )
    val infinite = rememberInfiniteTransition(label = "houseDrift")
    val drift by infinite.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cloudDrift"
    )

    Canvas(modifier = Modifier.size(38.dp)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.055f

        // Soft sky glow & drifting fluffy clouds when selected
        if (progress > 0.05f) {
            val a = progress.coerceIn(0f, 1f)
            drawCircle(
                color = Color(0xFF93C5FD).copy(alpha = 0.22f * a),
                radius = w * 0.42f * a,
                center = Offset(w * 0.50f, h * 0.50f)
            )
            // Left fluffy cloud
            val cx = w * (0.24f - (1f - progress) * 0.36f) + drift * a
            val cy = h * 0.22f
            val cloudFill = Color(0xFF60A5FA).copy(alpha = 0.55f * a)
            val cloudHi = Color.White.copy(alpha = 0.92f * a)
            drawCircle(cloudFill, w * 0.085f, Offset(cx - w * 0.06f, cy + h * 0.02f))
            drawCircle(cloudFill, w * 0.105f, Offset(cx + w * 0.01f, cy - h * 0.01f))
            drawCircle(cloudFill, w * 0.08f, Offset(cx + w * 0.08f, cy + h * 0.02f))
            drawCircle(cloudHi, w * 0.075f, Offset(cx + w * 0.01f, cy - h * 0.015f))

            // Right smaller cloud
            val cx2 = w * (0.80f + (1f - progress) * 0.30f) - drift * 0.8f * a
            val cy2 = h * 0.25f
            drawCircle(cloudFill, w * 0.06f, Offset(cx2 - w * 0.05f, cy2 + h * 0.01f))
            drawCircle(cloudFill, w * 0.08f, Offset(cx2 + w * 0.01f, cy2 - h * 0.01f))
            drawCircle(cloudFill, w * 0.06f, Offset(cx2 + w * 0.07f, cy2 + h * 0.01f))
            drawCircle(cloudHi, w * 0.055f, Offset(cx2 + w * 0.01f, cy2 - h * 0.015f))
        }

        // Little chimney on right roof slope (+ cozy smoke in Autumn & Winter!)
        if (progress > 0.1f) {
            val a = progress.coerceIn(0f, 1f)
            drawRoundRect(
                color = Color(0xFFC85A32).copy(alpha = a),
                topLeft = Offset(w * 0.65f, h * 0.28f),
                size = Size(w * 0.10f, h * 0.18f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            if (atmosphere.isActive && (atmosphere.season == SeasonType.WINTER || atmosphere.season == SeasonType.AUTUMN)) {
                val smokeCol = (if (atmosphere.isDark) Color(0xFFCBD5E1) else Color(0xFFE2E8F0)).copy(alpha = 0.75f * a)
                drawCircle(smokeCol, w * 0.045f, Offset(w * 0.70f + drift * 0.4f, h * 0.21f))
                drawCircle(smokeCol.copy(alpha = 0.50f * a), w * 0.06f, Offset(w * 0.73f + drift * 0.8f, h * 0.13f))
            }
        }

        // Seasonal side tree/foliage peeking beside cottage when Four-Seasons theme is active
        if (atmosphere.isActive && progress > 0.08f) {
            val a = progress.coerceIn(0f, 1f)
            val foliageCol = when (atmosphere.season) {
                SeasonType.WINTER -> Color(0xFF2D6A5B)
                SeasonType.SPRING -> Color(0xFFF9A8C9)
                SeasonType.SUMMER -> Color(0xFF16A34A)
                SeasonType.AUTUMN -> Color(0xFFE06432)
            }
            drawCircle(foliageCol.copy(alpha = 0.88f * a), w * 0.11f, Offset(w * 0.14f, h * 0.68f))
            if (atmosphere.season == SeasonType.WINTER) {
                drawCircle(Color.White.copy(alpha = 0.9f * a), w * 0.065f, Offset(w * 0.14f, h * 0.62f))
            } else if (atmosphere.season == SeasonType.SPRING) {
                drawCircle(Color(0xFFFFE4F0).copy(alpha = 0.9f * a), w * 0.055f, Offset(w * 0.12f, h * 0.65f))
            }
        }

        // House walls
        val bodyLeft = w * 0.23f
        val bodyTop = h * 0.49f
        val bodyW = w * 0.54f
        val bodyH = h * 0.38f

        if (progress > 0.05f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFF6E3).copy(alpha = progress.coerceIn(0f, 1f)),
                        Color(0xFFFDE2B8).copy(alpha = progress.coerceIn(0f, 1f))
                    ),
                    startY = bodyTop,
                    endY = bodyTop + bodyH
                ),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
        drawRoundRect(
            color = if (selected) Color(0xFFD97745) else outlineMuted,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )

        // Seasonal hill base when selected (snow bank in Winter, golden in Autumn, vibrant green in Spring/Summer)
        if (progress > 0.08f) {
            val a = progress.coerceIn(0f, 1f)
            val hillColor = when {
                !atmosphere.isActive -> Color(0xFF4CAF50)
                atmosphere.season == SeasonType.WINTER -> Color(0xFFF0F7FF)
                atmosphere.season == SeasonType.SPRING -> Color(0xFF6DD47E)
                atmosphere.season == SeasonType.SUMMER -> Color(0xFF16A34A)
                else -> Color(0xFFD98B3B)
            }
            drawRoundRect(
                color = hillColor.copy(alpha = 0.90f * a),
                topLeft = Offset(w * 0.14f, h * 0.84f),
                size = Size(w * 0.72f, h * 0.08f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            if (atmosphere.isActive && atmosphere.season == SeasonType.SPRING) {
                drawCircle(Color(0xFFFF8BB5).copy(alpha = a), w * 0.032f, Offset(w * 0.24f, h * 0.85f))
                drawCircle(Color.White.copy(alpha = a), w * 0.028f, Offset(w * 0.76f, h * 0.85f))
            }
        }

        // Pitched Roof (adapts by season in Four-Seasons theme + snowy blanket in Winter!)
        val roofFill = Path().apply {
            moveTo(w * 0.14f, h * 0.53f)
            lineTo(w * 0.50f, h * 0.23f)
            lineTo(w * 0.86f, h * 0.53f)
            close()
        }
        val (roofTopCol, roofBotCol, roofLineCol) = when {
            !atmosphere.isActive -> Triple(Color(0xFFF27457), Color(0xFFD94E34), Color(0xFFB83B24))
            atmosphere.season == SeasonType.WINTER -> Triple(Color(0xFF6B8BB8), Color(0xFF4A6894), Color(0xFF355078))
            atmosphere.season == SeasonType.SPRING -> Triple(Color(0xFFF48FB1), Color(0xFFD85B84), Color(0xFFA93B62))
            atmosphere.season == SeasonType.SUMMER -> Triple(Color(0xFF2EA887), Color(0xFF1B7D63), Color(0xFF135E4A))
            else -> Triple(Color(0xFFE87A3E), Color(0xFFC24D22), Color(0xFF8F3412))
        }
        if (progress > 0.05f) {
            drawPath(
                path = roofFill,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        roofTopCol.copy(alpha = progress.coerceIn(0f, 1f)),
                        roofBotCol.copy(alpha = progress.coerceIn(0f, 1f))
                    ),
                    startY = h * 0.23f,
                    endY = h * 0.53f
                )
            )
        }
        val roofOutline = Path().apply {
            moveTo(w * 0.15f, h * 0.53f)
            lineTo(w * 0.50f, h * 0.24f)
            lineTo(w * 0.85f, h * 0.53f)
        }
        drawPath(
            path = roofOutline,
            color = if (selected) roofLineCol else outlineMuted,
            style = Stroke(width = stroke * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Thick snow cap over roof ridge in Winter
        if (atmosphere.isActive && atmosphere.season == SeasonType.WINTER) {
            val snowAlpha = 0.72f + 0.28f * progress.coerceIn(0f, 1f)
            val snowRidge = Path().apply {
                moveTo(w * 0.16f, h * 0.51f)
                lineTo(w * 0.50f, h * 0.23f)
                lineTo(w * 0.84f, h * 0.51f)
            }
            drawPath(
                path = snowRidge,
                color = Color.White.copy(alpha = snowAlpha),
                style = Stroke(width = stroke * 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Center Window (unlit outline when unselected -> radiant glowing amber lamp window when selected!)
        val winW = w * 0.20f
        val winH = h * 0.19f
        val winLeft = w * 0.50f - winW / 2f
        val winTop = h * 0.58f

        if (progress > 0.05f) {
            val a = progress.coerceIn(0f, 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFE066).copy(alpha = 0.65f * a), Color.Transparent),
                    center = Offset(w * 0.50f, winTop + winH / 2f),
                    radius = w * 0.22f
                ),
                radius = w * 0.22f,
                center = Offset(w * 0.50f, winTop + winH / 2f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFF3A1), Color(0xFFFFBE0B))),
                topLeft = Offset(winLeft, winTop),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Warm wooden window cross mullions
            drawLine(
                color = Color(0xFFB45309).copy(alpha = 0.7f * a),
                start = Offset(w * 0.50f, winTop),
                end = Offset(w * 0.50f, winTop + winH),
                strokeWidth = stroke * 0.45f
            )
            drawLine(
                color = Color(0xFFB45309).copy(alpha = 0.7f * a),
                start = Offset(winLeft, winTop + winH / 2f),
                end = Offset(winLeft + winW, winTop + winH / 2f),
                strokeWidth = stroke * 0.45f
            )
        }

        drawRoundRect(
            color = if (selected) Color(0xFFB45309) else outlineMuted,
            topLeft = Offset(winLeft, winTop),
            size = Size(winW, winH),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = stroke * 0.68f)
        )
    }
}

@Composable
private fun AnimatedDiaryBookNavIcon(selected: Boolean) {
    val outlineMuted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)

    val openProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "bookOpen"
    )
    val infinite = rememberInfiniteTransition(label = "penWrite")
    val writeSwing by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(880, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "penSwing"
    )

    Canvas(modifier = Modifier.size(38.dp)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.055f

        if (openProgress < 0.35f) {
            // Closed notebook with muted tint + subtle coral ribbon peek
            val scaleX = 1f - openProgress * 0.25f
            val bookW = w * 0.50f * scaleX
            val left = w * 0.50f - bookW / 2f
            val top = h * 0.18f
            val bookH = h * 0.64f

            drawRoundRect(
                color = outlineMuted.copy(alpha = 0.12f),
                topLeft = Offset(left, top),
                size = Size(bookW, bookH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = outlineMuted,
                topLeft = Offset(left, top),
                size = Size(bookW, bookH),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = stroke)
            )
            drawLine(
                color = outlineMuted,
                start = Offset(left + bookW * 0.24f, top),
                end = Offset(left + bookW * 0.24f, top + bookH),
                strokeWidth = stroke * 0.85f
            )
            // Tiny coral bookmark peeking out
            drawLine(
                color = Color(0xFFEF5350).copy(alpha = 0.72f),
                start = Offset(left + bookW * 0.66f, top + bookH),
                end = Offset(left + bookW * 0.66f, top + bookH + h * 0.08f),
                strokeWidth = stroke * 1.15f,
                cap = StrokeCap.Round
            )
        } else {
            // Opened colorful hardcover journal with ivory pages + animated coral/gold pen!
            val spread = ((openProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)
            val midX = w * 0.50f
            val halfW = w * (0.20f + 0.19f * spread)
            val topY = h * 0.28f
            val botY = h * 0.79f

            // Vivid cobalt-teal outer book cover backing
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF2563EB), Color(0xFF0EA5E9))),
                topLeft = Offset(midX - halfW - w * 0.04f, topY + h * 0.03f),
                size = Size((halfW + w * 0.04f) * 2f, botY - topY + h * 0.04f),
                cornerRadius = CornerRadius(7f, 7f)
            )

            // Crisp warm ivory pages
            val leftFill = Path().apply {
                moveTo(midX, topY + h * 0.05f)
                quadraticTo(midX - halfW * 0.5f, topY - h * 0.03f, midX - halfW, topY + h * 0.03f)
                lineTo(midX - halfW, botY)
                quadraticTo(midX - halfW * 0.5f, botY - h * 0.04f, midX, botY + h * 0.02f)
                close()
            }
            val rightFill = Path().apply {
                moveTo(midX, topY + h * 0.05f)
                quadraticTo(midX + halfW * 0.5f, topY - h * 0.03f, midX + halfW, topY + h * 0.03f)
                lineTo(midX + halfW, botY)
                quadraticTo(midX + halfW * 0.5f, botY - h * 0.04f, midX, botY + h * 0.02f)
                close()
            }
            drawPath(leftFill, Color(0xFFFFFBF2))
            drawPath(rightFill, Color(0xFFFFF7E6))
            drawPath(leftFill, Color(0xFF1D4ED8), style = Stroke(stroke * 0.78f, join = StrokeJoin.Round))
            drawPath(rightFill, Color(0xFF1D4ED8), style = Stroke(stroke * 0.78f, join = StrokeJoin.Round))

            // Coral bookmark ribbon hanging at spine
            drawLine(
                color = Color(0xFFF43F5E),
                start = Offset(midX, botY),
                end = Offset(midX, botY + h * 0.11f),
                strokeWidth = stroke * 1.15f,
                cap = StrokeCap.Round
            )

            // Colorful text lines on left page
            drawLine(
                Color(0xFF60A5FA).copy(alpha = 0.85f * spread),
                Offset(midX - halfW * 0.76f, topY + h * 0.18f),
                Offset(midX - halfW * 0.22f, topY + h * 0.18f),
                strokeWidth = stroke * 0.65f,
                cap = StrokeCap.Round
            )
            drawLine(
                Color(0xFFF472B6).copy(alpha = 0.75f * spread),
                Offset(midX - halfW * 0.76f, topY + h * 0.30f),
                Offset(midX - halfW * 0.30f, topY + h * 0.30f),
                strokeWidth = stroke * 0.65f,
                cap = StrokeCap.Round
            )

            // Animated writing pen on right page!
            val tipX = midX + halfW * (0.24f + 0.40f * writeSwing)
            val tipY = topY + h * (0.28f + 0.05f * sin(writeSwing * Math.PI).toFloat())
            // Live blue ink trail
            drawLine(
                color = Color(0xFF2563EB).copy(alpha = 0.85f * spread),
                start = Offset(midX + halfW * 0.18f, topY + h * 0.29f),
                end = Offset(tipX, topY + h * 0.29f),
                strokeWidth = stroke * 0.75f,
                cap = StrokeCap.Round
            )
            // Bright coral-amber fountain pen body
            drawLine(
                color = Color(0xFFFF9800),
                start = Offset(tipX + w * 0.03f, tipY - h * 0.03f),
                end = Offset(tipX + w * 0.22f, tipY - h * 0.26f),
                strokeWidth = stroke * 1.65f,
                cap = StrokeCap.Round
            )
            // Pen eraser / cap tip in coral pink
            drawCircle(
                color = Color(0xFFF43F5E),
                radius = stroke * 0.85f,
                center = Offset(tipX + w * 0.22f, tipY - h * 0.26f)
            )
            // Metallic nib tip
            drawCircle(color = Color(0xFF1E3A8A), radius = stroke * 0.58f, center = Offset(tipX, tipY))
        }
    }
}

/**
 * Right nav icon ("我的" / Profile): big-eyed golden thinking face with slightly enlarged smooth chin-hand.
 * Independent of theme/weather:
 * - Unselected: muted dim gray head bowed slightly down with peacefully closed eyelids (低头闭目思考)
 * - Selected: glossy golden face lifts upright, big white oval eyes open with asymmetric brow,
 *   and a glowing lightbulb blooms directly overhead (抬头睁眼灵光一现).
 */
@Composable
private fun AnimatedThinkingFaceNavIcon(selected: Boolean) {
    val isDark = LocalCnoteThemeSpec.current.isDark
    val progress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "thinkProgress"
    )
    val p = progress.coerceIn(0f, 1.15f)
    val pClamped = progress.coerceIn(0f, 1f)

    val infinite = rememberInfiniteTransition(label = "ahaPulse")
    val rayPulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bulbPulse"
    )

    Canvas(modifier = Modifier.size(44.dp).offset(y = (-1).dp)) {
        val w = size.width
        val h = size.height

        // 1. Clean diagonal upper-right "aha!" sparkle burst when selected (replaces overhead lightbulb)
        if (pClamped > 0.08f) {
            val spScale = ((p - 0.08f) / 0.92f).coerceIn(0f, 1.14f)
            val spAlpha = ((pClamped - 0.08f) / 0.62f).coerceIn(0f, 1f)
            val spCx = w * (0.76f + 0.06f * spScale)
            val spCy = h * (0.27f - 0.06f * spScale)
            val starR = w * 0.102f * spScale * (0.94f + 0.08f * rayPulse)

            // Soft golden radial glow at upper-right diagonal
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF59D).copy(alpha = 0.65f * spAlpha),
                        Color(0xFFFFCA28).copy(alpha = 0.18f * spAlpha),
                        Color.Transparent
                    ),
                    center = Offset(spCx, spCy),
                    radius = w * 0.18f * spScale * rayPulse
                ),
                radius = w * 0.18f * spScale * rayPulse,
                center = Offset(spCx, spCy)
            )

            // Crisp 4-point sparkle star tilted playfully along the upper-right diagonal
            rotate(degrees = 14f, pivot = Offset(spCx, spCy)) {
                val innerR = starR * 0.28f
                val starPath = Path().apply {
                    moveTo(spCx, spCy - starR)
                    quadraticTo(spCx + innerR * 0.45f, spCy - innerR * 0.45f, spCx + starR, spCy)
                    quadraticTo(spCx + innerR * 0.45f, spCy + innerR * 0.45f, spCx, spCy + starR)
                    quadraticTo(spCx - innerR * 0.45f, spCy + innerR * 0.45f, spCx - starR, spCy)
                    quadraticTo(spCx - innerR * 0.45f, spCy - innerR * 0.45f, spCx, spCy - starR)
                    close()
                }
                drawPath(
                    starPath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFEF0), Color(0xFFFFD54F), Color(0xFFFFA000)),
                        center = Offset(spCx, spCy),
                        radius = starR
                    ),
                    alpha = spAlpha
                )
            }

            // 3 simple angled inspiration ticks fanning outward at upper-right (~-68°, -40°, -12°)
            val tickAngles = listOf(-72.0, -42.0, -12.0)
            tickAngles.forEachIndexed { idx, deg ->
                val rad = deg * PI / 180.0
                val rIn = starR * 1.05f
                val rOut = starR * (if (idx == 1) 1.62f else 1.44f) * rayPulse
                drawLine(
                    color = Color(0xFFFFB300).copy(alpha = 0.90f * spAlpha),
                    start = Offset(spCx + (cos(rad) * rIn).toFloat(), spCy + (sin(rad) * rIn).toFloat()),
                    end = Offset(spCx + (cos(rad) * rOut).toFloat(), spCy + (sin(rad) * rOut).toFloat()),
                    strokeWidth = w * 0.028f,
                    cap = StrokeCap.Round
                )
            }

            // Tiny companion twinkle dot
            drawCircle(
                color = Color(0xFFFFD54F).copy(alpha = 0.85f * spAlpha),
                radius = w * 0.022f * spScale,
                center = Offset(spCx - w * 0.13f, spCy - h * 0.07f)
            )
        }

        // 2. Head posture: bowed down-left (-7.5°) when unselected -> lifts & tilts slightly (+4.5°) toward diagonal sparkle
        val headR = w * 0.305f
        val headCx = w * 0.45f
        val headCy = h * (0.555f - 0.030f * pClamped)
        val tiltDeg = -7.5f + 12.0f * pClamped
        val faceShiftY = headR * (0.14f - 0.19f * pClamped)

        rotate(degrees = tiltDeg, pivot = Offset(headCx, headCy)) {
            if (pClamped > 0.05f) {
                drawCircle(
                    color = Color(0xFFFFD54F).copy(alpha = 0.20f * pClamped),
                    radius = headR * 1.18f,
                    center = Offset(headCx, headCy)
                )
            }

            // Head gradient: calm muted dim gray when unselected -> glossy golden-yellow when selected
            val dimTop = if (isDark) Color(0xFF777E8A) else Color(0xFFC7CBD3)
            val dimMid = if (isDark) Color(0xFF5D636F) else Color(0xFFA5AAB5)
            val dimBot = if (isDark) Color(0xFF464C57) else Color(0xFF878D9A)

            val topLight = lerp(dimTop, Color(0xFFFFF37A), pClamped)
            val midGold = lerp(dimMid, Color(0xFFFFC826), pClamped)
            val botAmber = lerp(dimBot, Color(0xFFF07818), pClamped)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(topLight, midGold, botAmber),
                    center = Offset(headCx + headR * 0.24f, headCy - headR * 0.34f),
                    radius = headR * 1.48f
                ),
                radius = headR,
                center = Offset(headCx, headCy),
                alpha = 0.84f + 0.16f * pClamped
            )

            if (pClamped > 0.05f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF26430).copy(alpha = 0.34f * pClamped), Color.Transparent),
                        center = Offset(headCx - headR * 0.45f, headCy + headR * 0.38f),
                        radius = headR * 0.55f
                    ),
                    radius = headR * 0.55f,
                    center = Offset(headCx - headR * 0.45f, headCy + headR * 0.38f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFEA5840).copy(alpha = 0.28f * pClamped), Color.Transparent),
                        center = Offset(headCx + headR * 0.10f, headCy + headR * 0.74f),
                        radius = headR * 0.42f
                    ),
                    radius = headR * 0.42f,
                    center = Offset(headCx + headR * 0.10f, headCy + headR * 0.74f)
                )
            }

            val outlineCol = lerp(
                if (isDark) Color(0xFF94A3B8).copy(alpha = 0.45f) else Color(0xFF64748B).copy(alpha = 0.55f),
                Color(0xFFB46212).copy(alpha = 0.58f),
                pClamped
            )
            drawCircle(
                color = outlineCol,
                radius = headR,
                center = Offset(headCx, headCy),
                style = Stroke(width = w * 0.022f)
            )

            // 3. Eyes: peacefully closed eyelids -> big white oval eyes with sparkling pupils
            val eyeY = headCy - headR * 0.10f + faceShiftY
            val leftEyeX = headCx - headR * 0.33f
            val rightEyeX = headCx + headR * 0.33f
            val eyeRx = headR * 0.245f
            val eyeRyMax = headR * 0.305f
            val darkInk = lerp(
                if (isDark) Color(0xFF2A2F38) else Color(0xFF475569),
                Color(0xFF3A1D12),
                pClamped
            )

            val eyeOpen = ((pClamped - 0.18f) / 0.82f).coerceIn(0f, 1f)
            if (eyeOpen < 0.12f) {
                val lidW = eyeRx * 1.45f
                val lidDrop = headR * 0.11f
                listOf(leftEyeX, rightEyeX).forEach { ex ->
                    val lidPath = Path().apply {
                        moveTo(ex - lidW * 0.5f, eyeY - lidDrop * 0.15f)
                        quadraticTo(ex, eyeY + lidDrop, ex + lidW * 0.5f, eyeY - lidDrop * 0.15f)
                    }
                    drawPath(
                        path = lidPath,
                        color = darkInk.copy(alpha = 0.85f),
                        style = Stroke(width = headR * 0.11f, cap = StrokeCap.Round)
                    )
                }
            } else {
                val currentRy = eyeRyMax * eyeOpen
                listOf(leftEyeX, rightEyeX).forEach { ex ->
                    drawOval(
                        color = Color.White,
                        topLeft = Offset(ex - eyeRx, eyeY - currentRy),
                        size = Size(eyeRx * 2f, currentRy * 2f)
                    )
                    drawOval(
                        color = Color(0xFFD99A3B).copy(alpha = 0.45f),
                        topLeft = Offset(ex - eyeRx, eyeY - currentRy),
                        size = Size(eyeRx * 2f, currentRy * 2f),
                        style = Stroke(width = headR * 0.045f)
                    )
                    val pupilR = headR * 0.145f * eyeOpen.coerceAtLeast(0.45f)
                    val pupilCx = ex + headR * 0.045f * eyeOpen
                    val pupilCy = eyeY - currentRy * 0.13f
                    drawCircle(color = darkInk, radius = pupilR, center = Offset(pupilCx, pupilCy))
                    if (eyeOpen > 0.45f) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.92f),
                            radius = pupilR * 0.34f,
                            center = Offset(pupilCx - pupilR * 0.32f, pupilCy - pupilR * 0.32f)
                        )
                    }
                }
            }

            // Asymmetric eyebrows
            val browColor = lerp(
                if (isDark) Color(0xFF333944) else Color(0xFF525E70),
                Color(0xFF7C4410),
                pClamped
            ).copy(alpha = 0.82f)
            val browLift = headR * 0.12f * pClamped
            val leftBrow = Path().apply {
                moveTo(leftEyeX - eyeRx * 0.85f, eyeY - eyeRyMax * 1.05f - browLift * 0.4f)
                quadraticTo(
                    leftEyeX,
                    eyeY - eyeRyMax * 1.18f - browLift * 0.6f,
                    leftEyeX + eyeRx * 0.72f,
                    eyeY - eyeRyMax * 0.92f - browLift * 0.3f
                )
            }
            val rightBrow = Path().apply {
                moveTo(rightEyeX - eyeRx * 0.72f, eyeY - eyeRyMax * 0.98f - browLift * 0.7f)
                quadraticTo(
                    rightEyeX,
                    eyeY - eyeRyMax * 1.38f - browLift * 1.1f,
                    rightEyeX + eyeRx * 0.88f,
                    eyeY - eyeRyMax * 1.04f - browLift * 0.7f
                )
            }
            drawPath(leftBrow, color = browColor, style = Stroke(width = headR * 0.085f, cap = StrokeCap.Round))
            drawPath(rightBrow, color = browColor, style = Stroke(width = headR * 0.085f, cap = StrokeCap.Round))

            // 4. Cute little mouth
            val mouthY = headCy + headR * 0.37f + faceShiftY * 0.65f
            val mPath = Path().apply {
                moveTo(headCx - headR * 0.18f, mouthY + headR * 0.05f)
                quadraticTo(
                    headCx,
                    mouthY - headR * (0.14f - 0.04f * pClamped),
                    headCx + headR * 0.18f,
                    mouthY + headR * (0.09f - 0.02f * pClamped)
                )
            }
            drawPath(mPath, color = darkInk.copy(alpha = 0.88f), style = Stroke(width = headR * 0.105f, cap = StrokeCap.Round))

            // 5. Enlarged unified single-path thinking hand under chin (no theme props)
            val hx = headCx - headR * 0.44f
            val hy = headCy + headR * 0.62f
            val u = headR * 1.18f
            val handPath = Path().apply {
                moveTo(hx - 0.19f * u, hy - 0.28f * u)
                cubicTo(
                    hx - 0.19f * u, hy - 0.42f * u,
                    hx - 0.01f * u, hy - 0.42f * u,
                    hx - 0.01f * u, hy - 0.26f * u
                )
                lineTo(hx + 0.01f * u, hy - 0.07f * u)
                lineTo(hx + 0.43f * u, hy - 0.09f * u)
                cubicTo(
                    hx + 0.56f * u, hy - 0.09f * u,
                    hx + 0.56f * u, hy + 0.08f * u,
                    hx + 0.42f * u, hy + 0.09f * u
                )
                lineTo(hx + 0.14f * u, hy + 0.10f * u)
                cubicTo(
                    hx + 0.18f * u, hy + 0.28f * u,
                    hx - 0.16f * u, hy + 0.30f * u,
                    hx - 0.22f * u, hy + 0.10f * u
                )
                cubicTo(
                    hx - 0.24f * u, hy - 0.04f * u,
                    hx - 0.21f * u, hy - 0.16f * u,
                    hx - 0.19f * u, hy - 0.28f * u
                )
                close()
            }

            val handDimTop = if (isDark) Color(0xFF6B7280) else Color(0xFFBBC0C9)
            val handDimBot = if (isDark) Color(0xFF4B525E) else Color(0xFF949AA6)
            val handTopColor = lerp(handDimTop, Color(0xFFFFDA55), pClamped)
            val handBotColor = lerp(handDimBot, Color(0xFFF39C12), pClamped)
            val handOutlineColor = lerp(
                if (isDark) Color(0xFF94A3B8).copy(alpha = 0.55f) else Color(0xFF64748B).copy(alpha = 0.65f),
                Color(0xFFB46212).copy(alpha = 0.80f),
                pClamped
            )

            drawPath(
                path = handPath,
                brush = Brush.verticalGradient(
                    colors = listOf(handTopColor, handBotColor),
                    startY = hy - 0.42f * u,
                    endY = hy + 0.30f * u
                )
            )
            drawPath(
                path = handPath,
                color = handOutlineColor,
                style = Stroke(width = u * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}
