package com.cnote.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File

val AVATAR_EMOJI_OPTIONS = listOf(
    "🦊", "🐱", "🐻", "🐼", "🐰", "🦁",
    "🐸", "🐙", "🦋", "🌸", "🌿", "🌙",
    "⭐", "🎧", "📷", "☕", "🎮", "✨"
)

val PEN_EMOJI_OPTIONS = listOf("🖋️", "✏️", "🖊️", "🖌️", "🖍️", "🪶")

val MOOD_EMOJI_OPTIONS = listOf(
    "😊", "😄", "🥰", "😌", "🥳", "🤔",
    "😴", "😮‍💨", "😢", "😭", "😤", "🤯",
    "🤒", "🌧️", "✨", "🔥", "🍀", "🎵",
    "☕", "🌙"
)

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
 * PlayStation 30th-inspired matte-grey Cnote App Icon badge with Blue/Yellow/White/White/White bars.
 * Tapping triggers a playful spring bounce & subtle tilt animation + cycles theme palette!
 */
@Composable
fun InteractiveCnoteAppIcon(
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    accentBarColor: Color = Color(0xFF006FCD),
    onClick: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val rotation = remember { Animatable(0f) }

    Surface(
        modifier = modifier
            .scale(scale.value)
            .rotate(rotation.value)
            .clip(RoundedCornerShape(if (compact) 12.dp else 18.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        onClick()
                        scope.launch {
                            launch {
                                scale.snapTo(0.84f)
                                scale.animateTo(
                                    1f,
                                    spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                            launch {
                                rotation.snapTo(-8f)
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
            ),
        shape = RoundedCornerShape(if (compact) 12.dp else 18.dp),
        color = Color(0xFFB8B9BD),
        shadowElevation = if (compact) 2.dp else 4.dp
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 20.dp,
                vertical = if (compact) 6.dp else 12.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Cnote",
                fontSize = if (compact) 13.sp else 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = Color(0xFF222428)
            )
            Spacer(modifier = Modifier.height(if (compact) 3.dp else 5.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 4.dp)) {
                val barColors = listOf(
                    accentBarColor,
                    Color(0xFFF3C300),
                    Color.White,
                    Color.White,
                    Color.White
                )
                barColors.forEach { barColor ->
                    Box(
                        modifier = Modifier
                            .width(if (compact) 7.dp else 12.dp)
                            .height(if (compact) 2.8.dp else 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(barColor)
                    )
                }
            }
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
