package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.WaterfallChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioTelemetry
import com.example.audio.MusicTheory
import com.example.model.PlayMode
import com.example.model.RepertoirePiece
import com.example.model.RisingTrailNote
import com.example.model.VisualEngineMode
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioRose
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioViolet
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class Particle(
    var xNorm: Float,
    var yNorm: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var alpha: Float,
    var decay: Float,
    val color: Color
)

private class Shockwave(
    val xNorm: Float,
    var radiusNorm: Float,
    var alpha: Float,
    val color: Color
)

@Composable
fun MotionGraphicsStage(
    visualMode: VisualEngineMode,
    playMode: PlayMode,
    activeMidis: Set<Int>,
    risingTrails: List<RisingTrailNote>,
    baseOctave: Int,
    visibleOctaves: Int,
    motionIntensity: Float,
    currentPiece: RepertoirePiece?,
    currentBeat: Float,
    isPlayingPiece: Boolean,
    guidedScore: Int,
    guidedStreak: Int,
    detectedChordLabel: String,
    telemetryProvider: () -> AudioTelemetry,
    onSelectVisualMode: (VisualEngineMode) -> Unit,
    onOpenRepertoire: () -> Unit,
    modifier: Modifier = Modifier
) {
    val particles = remember { mutableStateListOf<Particle>() }
    val shockwaves = remember { mutableStateListOf<Shockwave>() }
    var prevActive by remember { mutableStateOf(emptySet<Int>()) }
    var frameTimeNs by remember { mutableLongStateOf(System.nanoTime()) }
    var auroraPhase by remember { mutableFloatStateOf(0f) }
    val textMeasurer = rememberTextMeasurer()

    // Spawn particles & shockwaves when new keys are pressed
    LaunchedEffect(activeMidis, baseOctave, visibleOctaves, motionIntensity) {
        val newlyPressed = activeMidis - prevActive
        newlyPressed.forEach { midi ->
            val bounds = MusicTheory.keyHorizontalBounds(midi, baseOctave, visibleOctaves)
            if (bounds != null) {
                val (cx, _) = bounds
                val accent = noteAccentColor(midi)
                shockwaves.add(Shockwave(cx, 0.01f, 0.85f * motionIntensity, accent))
                val count = (8 + (motionIntensity * 12).toInt()).coerceAtMost(22)
                repeat(count) {
                    particles.add(
                        Particle(
                            xNorm = cx + (Random.nextFloat() - 0.5f) * 0.025f,
                            yNorm = 0.96f,
                            vx = (Random.nextFloat() - 0.5f) * 0.14f,
                            vy = -(0.22f + Random.nextFloat() * 0.42f) * (0.7f + motionIntensity * 0.5f),
                            radius = 2.5f + Random.nextFloat() * 4.5f,
                            alpha = 0.95f,
                            decay = 0.65f + Random.nextFloat() * 0.65f,
                            color = accent
                        )
                    )
                }
            }
        }
        prevActive = activeMidis
    }

    // 60-120fps physics & render clock
    LaunchedEffect(Unit) {
        var lastNs = withFrameNanos { it }
        while (true) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNs = nowNs
            frameTimeNs = nowNs
            auroraPhase += dt * 1.45f

            for (i in particles.indices.reversed()) {
                val p = particles[i]
                p.xNorm += p.vx * dt
                p.yNorm += p.vy * dt
                p.vy *= 0.985f
                p.alpha -= p.decay * dt
                if (p.alpha <= 0.02f || p.yNorm < -0.05f) {
                    particles.removeAt(i)
                }
            }
            for (i in shockwaves.indices.reversed()) {
                val s = shockwaves[i]
                s.radiusNorm += dt * 0.24f
                s.alpha -= dt * 1.35f
                if (s.alpha <= 0.02f) {
                    shockwaves.removeAt(i)
                }
            }
        }
    }

    val telemetry = telemetryProvider()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianBg, StudioSurface, Color(0xFF0A0F1B))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // 1. Ambient atmospheric glow keyed to audio RMS
            val glowAlpha = (0.08f + telemetry.rmsLevel * 0.28f * motionIntensity).coerceIn(0.05f, 0.42f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        StudioCyan.copy(alpha = glowAlpha * 0.7f),
                        StudioViolet.copy(alpha = glowAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.78f),
                    radius = size.width * 0.78f
                )
            )

            // 2. Subtle octave pitch grid lines aligned to C keys
            drawOctaveGridLines(baseOctave, visibleOctaves)

            // 3. Mode-specific flagship motion graphics
            when (visualMode) {
                VisualEngineMode.CASCADE -> {
                    drawCascadeMode(
                        playMode = playMode,
                        currentPiece = currentPiece,
                        currentBeat = currentBeat,
                        risingTrails = risingTrails,
                        frameTimeNs = frameTimeNs,
                        baseOctave = baseOctave,
                        visibleOctaves = visibleOctaves,
                        activeMidis = activeMidis,
                        textMeasurer = textMeasurer
                    )
                }
                VisualEngineMode.AURORA -> {
                    drawAuroraMode(
                        auroraPhase = auroraPhase,
                        telemetry = telemetry,
                        activeMidis = activeMidis,
                        baseOctave = baseOctave,
                        visibleOctaves = visibleOctaves,
                        motionIntensity = motionIntensity
                    )
                }
                VisualEngineMode.SPECTRUM -> {
                    drawSpectrumMode(
                        telemetry = telemetry,
                        motionIntensity = motionIntensity,
                        auroraPhase = auroraPhase
                    )
                }
            }

            // 4. Shared particle embers & key-strike shockwaves across all modes
            for (s in shockwaves) {
                val center = Offset(s.xNorm * size.width, size.height - 4f)
                drawCircle(
                    color = s.color.copy(alpha = s.alpha.coerceIn(0f, 1f)),
                    radius = s.radiusNorm * size.width * 0.5f,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
            for (p in particles) {
                val pos = Offset(p.xNorm * size.width, p.yNorm * size.height)
                val a = p.alpha.coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = a * 0.28f),
                    radius = p.radius * 2.4f,
                    center = pos
                )
                drawCircle(
                    color = Color.White.copy(alpha = a * 0.9f),
                    radius = p.radius * 0.75f,
                    center = pos
                )
            }

            // 5. Keybed strike horizon line with active key beams
            drawStrikeLine(activeMidis, baseOctave, visibleOctaves)
        }

        // Top Floating Stage Controls: Visual Engine Switcher + Repertoire / Practice Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VisualModeSwitcher(
                selected = visualMode,
                onSelect = onSelectVisualMode
            )

            RepertoireStageBadge(
                playMode = playMode,
                currentPiece = currentPiece,
                isPlaying = isPlayingPiece,
                guidedScore = guidedScore,
                guidedStreak = guidedStreak,
                onClick = onOpenRepertoire
            )
        }

        // Bottom-left Live Harmonic Telemetry HUD
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianBg.copy(alpha = 0.72f))
                    .border(1.dp, GlassBorder.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isSounding = activeMidis.isNotEmpty() || telemetry.activeVoiceCount > 0
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isSounding) StudioCyan else InkSecondary.copy(alpha = 0.4f))
                    )
                    Text(
                        text = detectedChordLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (activeMidis.isNotEmpty()) InkPrimary else InkSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            AnimatedVisibility(
                visible = playMode == PlayMode.GUIDED_PRACTICE && guidedStreak >= 2,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioEmerald.copy(alpha = 0.16f))
                        .border(1.dp, StudioEmerald.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${guidedStreak}x STREAK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = StudioEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun VisualModeSwitcher(
    selected: VisualEngineMode,
    onSelect: (VisualEngineMode) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianBg.copy(alpha = 0.76f))
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        VisualEngineMode.entries.forEach { mode ->
            val isSelected = mode == selected
            val icon = when (mode) {
                VisualEngineMode.CASCADE -> Icons.Rounded.WaterfallChart
                VisualEngineMode.AURORA -> Icons.Rounded.AutoAwesome
                VisualEngineMode.SPECTRUM -> Icons.Rounded.GraphicEq
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isSelected) StudioSurfaceElevated else Color.Transparent)
                    .border(
                        width = if (isSelected) 1.dp else 0.dp,
                        color = if (isSelected) StudioCyan.copy(alpha = 0.45f) else Color.Transparent,
                        shape = RoundedCornerShape(11.dp)
                    )
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 9.dp, vertical = 6.dp)
                    .testTag("visual_mode_${mode.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = mode.label,
                    tint = if (isSelected) StudioCyan else InkSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isSelected) InkPrimary else InkSecondary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                )
            }
        }
    }
}

@Composable
private fun RepertoireStageBadge(
    playMode: PlayMode,
    currentPiece: RepertoirePiece?,
    isPlaying: Boolean,
    guidedScore: Int,
    guidedStreak: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianBg.copy(alpha = 0.76f))
            .border(
                1.dp,
                if (currentPiece != null && playMode != PlayMode.FREE_PLAY) StudioGold.copy(alpha = 0.5f) else GlassBorder,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("stage_repertoire_badge"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.LibraryMusic,
            contentDescription = "Repertoire",
            tint = StudioGold,
            modifier = Modifier.size(15.dp)
        )
        Column {
            Text(
                text = when {
                    playMode == PlayMode.LOOP_TAKE -> "Looping Session Take"
                    currentPiece != null && playMode != PlayMode.FREE_PLAY -> currentPiece.title
                    else -> "Repertoire"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    color = InkPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            if (playMode == PlayMode.GUIDED_PRACTICE) {
                Text(
                    text = "Score $guidedScore · ${if (isPlaying) "Active" else "Paused"}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = StudioGold,
                        fontSize = 9.sp
                    )
                )
            }
        }
    }
}

private fun DrawScope.drawOctaveGridLines(baseOctave: Int, visibleOctaves: Int) {
    val whiteKeys = MusicTheory.whiteKeysInRange(baseOctave, visibleOctaves)
    if (whiteKeys.isEmpty()) return
    val whiteWidth = size.width / whiteKeys.size.toFloat()
    whiteKeys.forEachIndexed { idx, midi ->
        val x = idx * whiteWidth
        val isC = ((midi % 12) + 12) % 12 == 0
        drawLine(
            color = if (isC) GlassBorder.copy(alpha = 0.45f) else GlassBorder.copy(alpha = 0.16f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = if (isC) 1.2.dp.toPx() else 0.7.dp.toPx()
        )
    }
}

private fun DrawScope.drawCascadeMode(
    playMode: PlayMode,
    currentPiece: RepertoirePiece?,
    currentBeat: Float,
    risingTrails: List<RisingTrailNote>,
    frameTimeNs: Long,
    baseOctave: Int,
    visibleOctaves: Int,
    activeMidis: Set<Int>,
    textMeasurer: TextMeasurer
) {
    val strikeY = size.height - 6.dp.toPx()

    // Guided Falling Notes when a piece is loaded in Listen or Practice mode
    if (currentPiece != null && (playMode == PlayMode.GUIDED_LISTEN || playMode == PlayMode.GUIDED_PRACTICE)) {
        val visibleBeatsWindow = 4.5f
        val pxPerBeat = strikeY / visibleBeatsWindow

        for (note in currentPiece.notes) {
            val beatsUntilStart = note.startBeat - currentBeat
            val beatsUntilEnd = (note.startBeat + note.durationBeats) - currentBeat
            if (beatsUntilEnd < -0.25f || beatsUntilStart > visibleBeatsWindow) continue

            val bounds = MusicTheory.keyHorizontalBounds(note.midi, baseOctave, visibleOctaves) ?: continue
            val (centerNorm, widthNorm) = bounds
            val barWidth = (widthNorm * size.width * 0.88f).coerceAtLeast(10.dp.toPx())
            val barX = centerNorm * size.width - barWidth / 2f

            val bottomY = (strikeY - beatsUntilStart * pxPerBeat).coerceAtMost(strikeY)
            val topY = (strikeY - beatsUntilEnd * pxPerBeat).coerceAtLeast(0f)
            val barHeight = (bottomY - topY).coerceAtLeast(6.dp.toPx())

            val accent = noteAccentColor(note.midi)
            val isHittingNow = beatsUntilStart <= 0.08f && beatsUntilEnd >= -0.05f
            val isBlack = MusicTheory.isBlackKey(note.midi)
            val isUserHolding = note.midi in activeMidis

            // Outer glow when near strike zone
            if (isHittingNow || isUserHolding) {
                drawRoundRect(
                    color = accent.copy(alpha = 0.28f),
                    topLeft = Offset(barX - 4.dp.toPx(), topY - 3.dp.toPx()),
                    size = Size(barWidth + 8.dp.toPx(), barHeight + 6.dp.toPx()),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
            }

            // Main sculpted note pill
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accent.copy(alpha = if (isBlack) 0.92f else 0.82f),
                        accent.copy(alpha = if (isHittingNow) 1f else 0.55f)
                    ),
                    startY = topY,
                    endY = topY + barHeight
                ),
                topLeft = Offset(barX, topY),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
            )

            // Crisp top specular highlight
            drawRoundRect(
                color = Color.White.copy(alpha = if (isHittingNow) 0.75f else 0.28f),
                topLeft = Offset(barX, topY),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                style = Stroke(width = if (isHittingNow) 1.8.dp.toPx() else 0.9.dp.toPx())
            )

            if (barHeight > 22.dp.toPx() && barWidth > 18.dp.toPx()) {
                val label = MusicTheory.midiPitchName(note.midi)
                val layout = textMeasurer.measure(
                    text = label,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianBg
                    )
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        x = barX + (barWidth - layout.size.width) / 2f,
                        y = topY + barHeight - layout.size.height - 4.dp.toPx()
                    )
                )
            }
        }
    }

    // Rising Neon Trails for every live played / looped note
    val speedPxPerSec = strikeY / 2.2f
    for (trail in risingTrails) {
        val bounds = MusicTheory.keyHorizontalBounds(trail.midi, baseOctave, visibleOctaves) ?: continue
        val (centerNorm, widthNorm) = bounds
        val barWidth = (widthNorm * size.width * 0.74f).coerceAtLeast(8.dp.toPx())
        val barX = centerNorm * size.width - barWidth / 2f

        val ageStartSec = ((frameTimeNs - trail.startTimeNs) / 1_000_000_000f).coerceAtLeast(0f)
        val ageEndSec = trail.endTimeNs?.let { ((frameTimeNs - it) / 1_000_000_000f).coerceAtLeast(0f) } ?: 0f

        val topY = (strikeY - ageStartSec * speedPxPerSec).coerceAtLeast(0f)
        val bottomY = (strikeY - ageEndSec * speedPxPerSec).coerceAtMost(strikeY)
        val height = (bottomY - topY).coerceAtLeast(4.dp.toPx())
        if (bottomY <= 0f) continue

        val fade = (1f - (ageEndSec / 2.3f)).coerceIn(0f, 1f)
        val accent = if (trail.isGuidedHit) StudioEmerald else noteAccentColor(trail.midi)

        drawRoundRect(
            color = accent.copy(alpha = fade * 0.24f),
            topLeft = Offset(barX - 4.dp.toPx(), topY - 2.dp.toPx()),
            size = Size(barWidth + 8.dp.toPx(), height + 4.dp.toPx()),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = fade * 0.95f), accent.copy(alpha = fade * 0.45f)),
                startY = topY,
                endY = topY + height
            ),
            topLeft = Offset(barX, topY),
            size = Size(barWidth, height),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
    }
}

private fun DrawScope.drawAuroraMode(
    auroraPhase: Float,
    telemetry: AudioTelemetry,
    activeMidis: Set<Int>,
    baseOctave: Int,
    visibleOctaves: Int,
    motionIntensity: Float
) {
    val energy = (0.18f + telemetry.rmsLevel * 1.45f * motionIntensity).coerceIn(0.15f, 1.4f)
    val layers = listOf(
        Triple(StudioCyan, 0.36f, 1.0f),
        Triple(StudioViolet, 0.50f, 1.35f),
        Triple(StudioGold, 0.64f, 0.85f)
    )

    layers.forEachIndexed { idx, (color, baseYFrac, freqMult) ->
        val path = Path()
        val steps = 40
        val centerY = size.height * baseYFrac
        for (i in 0..steps) {
            val xFrac = i / steps.toFloat()
            val x = xFrac * size.width
            val wave1 = sin(xFrac * 2f * PI.toFloat() * freqMult + auroraPhase + idx * 1.1f)
            val wave2 = sin(xFrac * 5f * PI.toFloat() - auroraPhase * 1.3f + idx)
            val specIdx = ((xFrac * 23f).toInt()).coerceIn(0, 23)
            val specBoost = telemetry.spectrum[specIdx] * 48.dp.toPx() * motionIntensity
            val amp = (18.dp.toPx() * energy) + specBoost
            val y = centerY + (wave1 * 0.65f + wave2 * 0.35f) * amp
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color.copy(alpha = 0.22f * motionIntensity),
            style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = color.copy(alpha = 0.85f),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Vertical luminous aurora columns above active keys
    activeMidis.forEach { midi ->
        val bounds = MusicTheory.keyHorizontalBounds(midi, baseOctave, visibleOctaves) ?: return@forEach
        val (cx, wNorm) = bounds
        val colW = (wNorm * size.width * 1.35f).coerceAtLeast(18.dp.toPx())
        val colX = cx * size.width - colW / 2f
        val accent = noteAccentColor(midi)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = 0.36f * motionIntensity), accent.copy(alpha = 0.75f))
            ),
            topLeft = Offset(colX, 0f),
            size = Size(colW, size.height)
        )
    }
}

private fun DrawScope.drawSpectrumMode(
    telemetry: AudioTelemetry,
    motionIntensity: Float,
    auroraPhase: Float
) {
    val bands = telemetry.spectrum.size
    val gap = 5.dp.toPx()
    val totalGap = gap * (bands + 1)
    val barWidth = ((size.width - totalGap) / bands).coerceAtLeast(4.dp.toPx())
    val maxBarHeight = size.height * 0.62f
    val baseLineY = size.height - 16.dp.toPx()

    for (i in 0 until bands) {
        val level = (telemetry.spectrum[i] * (0.85f + motionIntensity * 0.55f)).coerceIn(0.03f, 1f)
        val barH = (level * maxBarHeight).coerceAtLeast(6.dp.toPx())
        val x = gap + i * (barWidth + gap)
        val y = baseLineY - barH
        val color = noteAccentColor(48 + (i * 36 / bands))

        drawRoundRect(
            color = color.copy(alpha = 0.22f),
            topLeft = Offset(x - 2.dp.toPx(), y - 2.dp.toPx()),
            size = Size(barWidth + 4.dp.toPx(), barH + 4.dp.toPx()),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(color, color.copy(alpha = 0.35f)),
                startY = y,
                endY = baseLineY
            ),
            topLeft = Offset(x, y),
            size = Size(barWidth, barH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
    }

    // Live Oscilloscope Waveform Trace across upper stage
    val wave = telemetry.waveform
    if (wave.isNotEmpty()) {
        val path = Path()
        val waveCenterY = size.height * 0.34f
        val waveAmp = size.height * 0.22f * (0.7f + motionIntensity * 0.6f)
        wave.forEachIndexed { idx, sample ->
            val x = (idx / (wave.size - 1).toFloat()) * size.width
            val subtleIdle = sin(auroraPhase * 2f + idx * 0.25f) * 0.015f
            val y = waveCenterY - (sample + subtleIdle) * waveAmp
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = StudioCyan.copy(alpha = 0.24f),
            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = StudioGold,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawStrikeLine(
    activeMidis: Set<Int>,
    baseOctave: Int,
    visibleOctaves: Int
) {
    val y = size.height - 2.dp.toPx()
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                GlassBorder.copy(alpha = 0.3f),
                StudioCyan.copy(alpha = 0.55f),
                StudioGold.copy(alpha = 0.55f),
                GlassBorder.copy(alpha = 0.3f)
            )
        ),
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = 2.dp.toPx()
    )

    activeMidis.forEach { midi ->
        val bounds = MusicTheory.keyHorizontalBounds(midi, baseOctave, visibleOctaves) ?: return@forEach
        val (cx, wNorm) = bounds
        val w = wNorm * size.width
        val x = cx * size.width - w / 2f
        val accent = noteAccentColor(midi)
        drawRoundRect(
            color = accent,
            topLeft = Offset(x, y - 3.dp.toPx()),
            size = Size(w, 5.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}
