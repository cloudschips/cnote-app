package com.cnote.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.cnote.app.R
import kotlinx.coroutines.launch
import java.io.File

val AVATAR_EMOJI_OPTIONS = listOf(
    "🦊", "🐱", "🐻", "🐼", "🐰", "🦁",
    "🐸", "🐙", "🦋", "🌸", "🌿", "🌙",
    "⭐", "🎧", "📷", "☕", "🎮", "✨"
)

val PEN_EMOJI_OPTIONS = listOf("🖋️", "✏️", "🖊️", "🖌️", "🖍️", "🪶")

@Composable
fun UserAvatarView(
    avatarFile: File?,
    avatarEmoji: String?,
    sizeDp: Int,
    modifier: Modifier = Modifier
) {
    if (avatarFile != null && avatarFile.exists()) {
        AsyncImage(
            model = avatarFile,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
        )
    } else {
        Box(
            modifier = modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = avatarEmoji?.ifBlank { "🦊" } ?: "🦊",
                fontSize = (sizeDp * 0.52f).sp
            )
        }
    }
}

/**
 * Transparent C-Suite Brand Mark for Cnote:
 * - Decoupled two-tone split geometric 'C' (top blue, bottom green)
 * - "note" letterforms (Red · Blue · Yellow · White) with matching color underline bars
 * - Renders directly from @drawable/ic_cnote_brand_mark on a transparent background
 *   for 1:1 visual parity with the Android launcher icon.
 */
@Composable
fun InteractiveCnoteAppIcon(
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    @Suppress("UNUSED_PARAMETER")
    accentBarColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val rotation = remember { Animatable(0f) }
    val interactionSource = remember { MutableInteractionSource() }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null
        ) {
            onClick()
            scope.launch {
                launch {
                    scale.snapTo(0.88f)
                    scale.animateTo(
                        1f,
                        spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                launch {
                    rotation.snapTo(-4.5f)
                    rotation.animateTo(
                        0f,
                        spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
            }
        }
    } else {
        Modifier
    }

    Image(
        painter = painterResource(id = R.drawable.ic_cnote_brand_mark),
        contentDescription = "Cnote",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(
                width = if (compact) 68.dp else 132.dp,
                height = if (compact) 52.dp else 100.dp
            )
            .scale(scale.value)
            .rotate(rotation.value)
            .then(clickModifier)
    )
}

/**
 * Animated Sun ☀️ <-> Moon 🌙 Day/Night toggle switch!
 */
@Composable
fun SunMoonModeToggle(
    isDarkMode: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (isDarkMode) Color(0xFF1E293B) else Color(0xFFBAE6FD),
        animationSpec = tween(320),
        label = "sunMoonTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (isDarkMode) 30.dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "sunMoonThumb"
    )

    Box(
        modifier = modifier
            .width(62.dp)
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor)
            .clickable { onToggle(!isDarkMode) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        // Subtle opposite sky indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (isDarkMode) "✨" else "", fontSize = 11.sp)
            Text(if (!isDarkMode) "☁️" else "", fontSize = 11.sp)
        }

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isDarkMode) Color(0xFF334155) else Color(0xFFFFFBEB)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isDarkMode) "🌙" else "☀️",
                fontSize = 15.sp
            )
        }
    }
}

@Composable
fun EmojiAvatarPickerGrid(
    selectedEmoji: String?,
    onSelectEmoji: (String) -> Unit
) {
    val rows = AVATAR_EMOJI_OPTIONS.chunked(6)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { emoji ->
                    val selected = emoji == selectedEmoji
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            )
                            .border(
                                width = if (selected) 2.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { onSelectEmoji(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 22.sp)
                    }
                }
            }
        }
    }
}
