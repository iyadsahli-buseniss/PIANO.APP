package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MusicTheory
import com.example.model.ScaleType
import com.example.ui.theme.EbonyBottom
import com.example.ui.theme.EbonyPressedBottom
import com.example.ui.theme.EbonyPressedTop
import com.example.ui.theme.EbonyTop
import com.example.ui.theme.IvoryBottom
import com.example.ui.theme.IvoryPressedBottom
import com.example.ui.theme.IvoryPressedTop
import com.example.ui.theme.IvoryTop
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioGold

@Composable
fun PianoKeyboard(
    baseOctave: Int,
    visibleOctaves: Int,
    activeMidis: Set<Int>,
    hintMidis: Set<Int>,
    scaleType: ScaleType,
    showKeyLabels: Boolean,
    onKeyPress: (Int) -> Unit,
    onKeyRelease: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val whiteKeys = remember(baseOctave, visibleOctaves) {
        MusicTheory.whiteKeysInRange(baseOctave, visibleOctaves)
    }
    val blackKeys = remember(baseOctave, visibleOctaves) {
        MusicTheory.blackKeysInRange(baseOctave, visibleOctaves)
    }
    val pointerToKey = remember { mutableStateMapOf<PointerId, Int>() }
    val textMeasurer = rememberTextMeasurer()

    val currentOnPress by rememberUpdatedState(onKeyPress)
    val currentOnRelease by rememberUpdatedState(onKeyRelease)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBg)
            .testTag("piano_keyboard")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(whiteKeys, blackKeys) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val width = size.width.toFloat()
                            val height = size.height.toFloat()
                            if (width <= 0f || height <= 0f) continue

                            event.changes.forEach { change ->
                                val pid = change.id
                                if (!change.pressed) {
                                    val prevMidi = pointerToKey.remove(pid)
                                    if (prevMidi != null && !pointerToKey.containsValue(prevMidi)) {
                                        currentOnRelease(prevMidi)
                                    }
                                    change.consume()
                                } else {
                                    val hitMidi = hitTestKey(
                                        pos = change.position,
                                        width = width,
                                        height = height,
                                        whiteKeys = whiteKeys,
                                        blackKeys = blackKeys,
                                        baseOctave = baseOctave,
                                        visibleOctaves = visibleOctaves
                                    )
                                    val prevMidi = pointerToKey[pid]
                                    if (hitMidi != prevMidi) {
                                        if (prevMidi != null) {
                                            pointerToKey.remove(pid)
                                            if (!pointerToKey.containsValue(prevMidi)) {
                                                currentOnRelease(prevMidi)
                                            }
                                        }
                                        if (hitMidi != null) {
                                            pointerToKey[pid] = hitMidi
                                            currentOnPress(hitMidi)
                                        }
                                    }
                                    change.consume()
                                }
                            }
                        }
                    }
                }
        ) {
            if (whiteKeys.isEmpty()) return@Canvas
            val whiteWidth = size.width / whiteKeys.size.toFloat()
            val keyGap = 2.dp.toPx()

            // 1. Render sculpted Ivory White Keys
            whiteKeys.forEachIndexed { idx, midi ->
                val left = idx * whiteWidth + keyGap * 0.5f
                val w = (whiteWidth - keyGap).coerceAtLeast(4f)
                val isPressed = midi in activeMidis
                val isHint = midi in hintMidis
                val inScale = MusicTheory.isInScale(midi, scaleType)
                val accent = noteAccentColor(midi)

                drawWhiteKey(
                    rect = Rect(left, 0f, left + w, size.height - 2.dp.toPx()),
                    midi = midi,
                    isPressed = isPressed,
                    isHint = isHint,
                    inScale = inScale,
                    scaleActive = scaleType != ScaleType.OFF,
                    accent = accent,
                    showLabel = showKeyLabels,
                    textMeasurer = textMeasurer
                )
            }

            // 2. Render raised Ebony Black Keys
            val blackHeight = size.height * 0.61f
            blackKeys.forEach { midi ->
                val bounds = MusicTheory.keyHorizontalBounds(midi, baseOctave, visibleOctaves) ?: return@forEach
                val (centerNorm, widthNorm) = bounds
                val bw = widthNorm * size.width
                val left = centerNorm * size.width - bw / 2f
                val isPressed = midi in activeMidis
                val isHint = midi in hintMidis
                val inScale = MusicTheory.isInScale(midi, scaleType)
                val accent = noteAccentColor(midi)

                drawBlackKey(
                    rect = Rect(left, 0f, left + bw, blackHeight),
                    isPressed = isPressed,
                    isHint = isHint,
                    inScale = inScale,
                    scaleActive = scaleType != ScaleType.OFF,
                    accent = accent
                )
            }
        }
    }
}

private fun hitTestKey(
    pos: Offset,
    width: Float,
    height: Float,
    whiteKeys: List<Int>,
    blackKeys: List<Int>,
    baseOctave: Int,
    visibleOctaves: Int
): Int? {
    if (pos.x < 0f || pos.x > width || pos.y < 0f || pos.y > height) return null
    val blackHeight = height * 0.62f

    // Test black keys first when pointer is in upper 62% of keyboard
    if (pos.y <= blackHeight) {
        for (midi in blackKeys) {
            val bounds = MusicTheory.keyHorizontalBounds(midi, baseOctave, visibleOctaves) ?: continue
            val (centerNorm, widthNorm) = bounds
            val bw = widthNorm * width * 1.12f // generous touch tolerance
            val left = centerNorm * width - bw / 2f
            if (pos.x in left..(left + bw)) {
                return midi
            }
        }
    }

    val whiteIdx = ((pos.x / width) * whiteKeys.size).toInt().coerceIn(0, whiteKeys.lastIndex)
    return whiteKeys[whiteIdx]
}

private fun DrawScope.drawWhiteKey(
    rect: Rect,
    midi: Int,
    isPressed: Boolean,
    isHint: Boolean,
    inScale: Boolean,
    scaleActive: Boolean,
    accent: Color,
    showLabel: Boolean,
    textMeasurer: TextMeasurer
) {
    val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    val topOffset = if (isPressed) 3.dp.toPx() else 0f

    // Key shadow/lip at bottom
    drawRoundRect(
        color = Color(0xFF0A0D14),
        topLeft = Offset(rect.left, rect.top),
        size = Size(rect.width, rect.height + 2.dp.toPx()),
        cornerRadius = corner
    )

    val topCol = if (isPressed) IvoryPressedTop else IvoryTop
    val botCol = if (isPressed) IvoryPressedBottom else IvoryBottom

    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(topCol, botCol),
            startY = rect.top + topOffset,
            endY = rect.bottom
        ),
        topLeft = Offset(rect.left, rect.top + topOffset),
        size = Size(rect.width, rect.height - topOffset),
        cornerRadius = corner
    )

    // Luminous top LED wash when pressed or hinted
    if (isPressed) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.12f), Color.Transparent),
                startY = rect.top + topOffset,
                endY = rect.bottom
            ),
            topLeft = Offset(rect.left, rect.top + topOffset),
            size = Size(rect.width, rect.height - topOffset),
            cornerRadius = corner
        )
    } else if (isHint) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(StudioGold.copy(alpha = 0.42f), StudioGold.copy(alpha = 0.10f)),
                startY = rect.top,
                endY = rect.bottom
            ),
            topLeft = Offset(rect.left, rect.top),
            size = Size(rect.width, rect.height),
            cornerRadius = corner
        )
        drawRoundRect(
            color = StudioGold,
            topLeft = Offset(rect.left + 1.dp.toPx(), rect.top + 1.dp.toPx()),
            size = Size(rect.width - 2.dp.toPx(), rect.height - 2.dp.toPx()),
            cornerRadius = corner,
            style = Stroke(width = 1.6.dp.toPx())
        )
    }

    // Scale guide dot near bottom of key
    if (scaleActive && inScale) {
        val isRoot = ((midi % 12) + 12) % 12 == 0
        drawCircle(
            color = if (isRoot) StudioGold else StudioEmerald,
            radius = if (isRoot) 4.dp.toPx() else 3.dp.toPx(),
            center = Offset(rect.center.x, rect.bottom - 24.dp.toPx())
        )
    }

    if (showLabel && rect.width > 18.dp.toPx()) {
        val isC = ((midi % 12) + 12) % 12 == 0
        val label = MusicTheory.midiToName(midi)
        val alpha = if (scaleActive && !inScale) 0.28f else 1f
        val textLayout = textMeasurer.measure(
            text = label,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = if (rect.width < 28.dp.toPx()) 8.sp else 10.sp,
                fontWeight = if (isC) FontWeight.Bold else FontWeight.Medium,
                color = (if (isC) Color(0xFF0E172A) else Color(0xFF475569)).copy(alpha = alpha)
            )
        )
        drawText(
            textLayoutResult = textLayout,
            topLeft = Offset(
                x = rect.center.x - textLayout.size.width / 2f,
                y = rect.bottom - textLayout.size.height - 6.dp.toPx()
            )
        )
    }
}

private fun DrawScope.drawBlackKey(
    rect: Rect,
    isPressed: Boolean,
    isHint: Boolean,
    inScale: Boolean,
    scaleActive: Boolean,
    accent: Color
) {
    val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    val pressOffset = if (isPressed) 2.5.dp.toPx() else 0f

    // Cast shadow onto adjacent white keys
    drawRoundRect(
        color = Color.Black.copy(alpha = if (isPressed) 0.35f else 0.58f),
        topLeft = Offset(rect.left + 1.dp.toPx(), rect.top),
        size = Size(rect.width + 2.dp.toPx(), rect.height + 4.dp.toPx()),
        cornerRadius = corner
    )

    // Outer casing
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = if (isPressed) listOf(EbonyPressedTop, EbonyPressedBottom) else listOf(EbonyTop, EbonyBottom),
            startY = rect.top + pressOffset,
            endY = rect.bottom
        ),
        topLeft = Offset(rect.left, rect.top + pressOffset),
        size = Size(rect.width, rect.height - pressOffset),
        cornerRadius = corner
    )

    // Inner beveled face
    val inset = 2.5.dp.toPx()
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF364056).copy(alpha = 0.7f), Color(0xFF101420)),
            startY = rect.top + pressOffset + inset,
            endY = rect.bottom - 6.dp.toPx()
        ),
        topLeft = Offset(rect.left + inset, rect.top + pressOffset + 1.dp.toPx()),
        size = Size((rect.width - inset * 2).coerceAtLeast(2f), (rect.height - pressOffset - 8.dp.toPx()).coerceAtLeast(4f)),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )

    if (isPressed) {
        drawRoundRect(
            color = accent.copy(alpha = 0.65f),
            topLeft = Offset(rect.left, rect.top + pressOffset),
            size = Size(rect.width, rect.height - pressOffset),
            cornerRadius = corner
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.65f),
            topLeft = Offset(rect.left, rect.top + pressOffset),
            size = Size(rect.width, rect.height - pressOffset),
            cornerRadius = corner,
            style = Stroke(width = 1.2.dp.toPx())
        )
    } else if (isHint) {
        drawRoundRect(
            color = StudioCyan.copy(alpha = 0.45f),
            topLeft = Offset(rect.left, rect.top),
            size = Size(rect.width, rect.height),
            cornerRadius = corner
        )
        drawRoundRect(
            color = StudioCyan,
            topLeft = Offset(rect.left, rect.top),
            size = Size(rect.width, rect.height),
            cornerRadius = corner,
            style = Stroke(width = 1.5.dp.toPx())
        )
    } else if (scaleActive && inScale) {
        drawCircle(
            color = StudioEmerald,
            radius = 2.6.dp.toPx(),
            center = Offset(rect.center.x, rect.bottom - 12.dp.toPx())
        )
    }
}
