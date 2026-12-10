package com.cnote.app.ui.lock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.hypot

@Composable
fun PatternLockCanvas(
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    onPatternComplete: (String) -> Unit
) {
    val primaryColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.outline
    val activeHalo = primaryColor.copy(alpha = 0.2f)

    val selectedDots = remember { mutableStateListOf<Int>() }
    var currentFinger by remember { mutableStateOf<Offset?>(null) }
    var dotCenters by remember { mutableStateOf<List<Offset>>(emptyList()) }

    fun findHitDot(pos: Offset, hitRadius: Float): Int? {
        dotCenters.forEachIndexed { index, center ->
            if (hypot(pos.x - center.x, pos.y - center.y) <= hitRadius) {
                return index
            }
        }
        return null
    }

    fun addDotWithMidpoint(nextIndex: Int) {
        if (selectedDots.contains(nextIndex)) return
        val last = selectedDots.lastOrNull()
        if (last != null) {
            val r1 = last / 3
            val c1 = last % 3
            val r2 = nextIndex / 3
            val c2 = nextIndex % 3
            if ((r1 + r2) % 2 == 0 && (c1 + c2) % 2 == 0) {
                val mid = ((r1 + r2) / 2) * 3 + ((c1 + c2) / 2)
                if (!selectedDots.contains(mid)) {
                    selectedDots.add(mid)
                }
            }
        }
        selectedDots.add(nextIndex)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        selectedDots.clear()
                        currentFinger = offset
                        val hitRadius = size.width / 8.5f
                        findHitDot(offset, hitRadius)?.let { addDotWithMidpoint(it) }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val pos = change.position
                        currentFinger = pos
                        val hitRadius = size.width / 8.5f
                        findHitDot(pos, hitRadius)?.let { addDotWithMidpoint(it) }
                    },
                    onDragEnd = {
                        currentFinger = null
                        if (selectedDots.isNotEmpty()) {
                            val encoded = selectedDots.joinToString("-")
                            selectedDots.clear()
                            onPatternComplete(encoded)
                        }
                    },
                    onDragCancel = {
                        currentFinger = null
                        selectedDots.clear()
                    }
                )
            }
    ) {
        val cell = size.width / 3f
        val centers = buildList {
            for (row in 0 until 3) {
                for (col in 0 until 3) {
                    add(Offset(cell * col + cell / 2f, cell * row + cell / 2f))
                }
            }
        }
        dotCenters = centers

        // Connecting lines
        for (i in 0 until selectedDots.size - 1) {
            val start = centers[selectedDots[i]]
            val end = centers[selectedDots[i + 1]]
            drawLine(
                color = primaryColor,
                start = start,
                end = end,
                strokeWidth = 9f,
                cap = StrokeCap.Round
            )
        }

        val lastIdx = selectedDots.lastOrNull()
        val finger = currentFinger
        if (lastIdx != null && finger != null) {
            drawLine(
                color = primaryColor.copy(alpha = 0.6f),
                start = centers[lastIdx],
                end = finger,
                strokeWidth = 8f,
                cap = StrokeCap.Round
            )
        }

        // 9 dots
        centers.forEachIndexed { idx, center ->
            val isSelected = selectedDots.contains(idx)
            if (isSelected) {
                drawCircle(color = activeHalo, radius = 34f, center = center)
            }
            drawCircle(
                color = if (isSelected) primaryColor else Color.Transparent,
                radius = 12f,
                center = center
            )
            drawCircle(
                color = if (isSelected) primaryColor else inactiveColor,
                radius = 14f,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (isSelected) 4f else 3f)
            )
        }
    }
}
