package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.PlayMode
import com.example.model.ScaleType
import com.example.model.VoicingMode
import com.example.ui.components.MotionGraphicsStage
import com.example.ui.components.PianoKeyboard
import com.example.ui.components.RepertoireSheet
import com.example.ui.components.SoundRackSheet
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioRose
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioViolet

@Composable
fun KlaviaStudioScreen(
    viewModel: StudioViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    if (state.showRepertoireSheet) {
        BackHandler { viewModel.openRepertoireSheet(false) }
    } else if (state.showSoundRackSheet) {
        BackHandler { viewModel.openSoundRackSheet(false) }
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ObsidianBg)
        ) {
            val isLandscapeOrWide = maxWidth > maxHeight
            val keyboardHeight = when {
                isLandscapeOrWide -> (maxHeight * 0.44f).coerceIn(150.dp, 220.dp)
                maxHeight > 780.dp -> 240.dp
                else -> 200.dp
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Top SaaS Transport & Sound Header
                StudioTransportBar(
                    state = state,
                    onOpenSoundRack = { viewModel.openSoundRackSheet(true) },
                    onOpenRepertoire = { viewModel.openRepertoireSheet(true) },
                    onToggleMetronome = { viewModel.toggleMetronome() },
                    onAdjustBpm = { viewModel.adjustBpm(it) },
                    onToggleRecord = { viewModel.toggleRecording() },
                    onTogglePlayPause = { viewModel.toggleTransportPlayPause() }
                )

                // 2. Reactive 60fps Motion Graphics Stage
                MotionGraphicsStage(
                    visualMode = state.settings.visualMode,
                    playMode = state.playMode,
                    activeMidis = state.activeMidis,
                    risingTrails = state.risingTrails,
                    baseOctave = state.settings.baseOctave,
                    visibleOctaves = state.settings.visibleOctaves,
                    motionIntensity = state.settings.motionIntensity,
                    currentPiece = state.currentPiece,
                    currentBeat = state.currentBeat,
                    isPlayingPiece = state.isPlayingSequence,
                    guidedScore = state.guidedScore,
                    guidedStreak = state.guidedStreak,
                    detectedChordLabel = state.detectedChordLabel,
                    telemetryProvider = viewModel::getTelemetry,
                    onSelectVisualMode = viewModel::selectVisualMode,
                    onOpenRepertoire = { viewModel.openRepertoireSheet(true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                // 3. Expressive Keybed Control Strip
                ExpressiveControlStrip(
                    baseOctave = state.settings.baseOctave,
                    visibleOctaves = state.settings.visibleOctaves,
                    sustainOn = state.settings.sustainOn,
                    scaleType = state.settings.scaleType,
                    voicingMode = state.settings.voicingMode,
                    recordedCount = state.recordedTake.size,
                    isLoopingTake = state.playMode == PlayMode.LOOP_TAKE && state.isPlayingSequence,
                    onShiftOctave = viewModel::shiftOctave,
                    onToggleSustain = viewModel::toggleSustain,
                    onCycleScale = viewModel::cycleScaleType,
                    onCycleVoicing = viewModel::cycleVoicingMode,
                    onTogglePlayTake = viewModel::toggleTransportPlayPause
                )

                // 4. Sculpted Multi-Touch Piano Keybed
                PianoKeyboard(
                    baseOctave = state.settings.baseOctave,
                    visibleOctaves = state.settings.visibleOctaves,
                    activeMidis = state.activeMidis,
                    hintMidis = state.hintMidis,
                    scaleType = state.settings.scaleType,
                    showKeyLabels = state.settings.showKeyLabels,
                    onKeyPress = { midi ->
                        if (state.settings.hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        viewModel.onKeyPress(midi)
                    },
                    onKeyRelease = viewModel::onKeyRelease,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(keyboardHeight)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }
    }

    if (state.showRepertoireSheet) {
        RepertoireSheet(
            currentPiece = state.currentPiece,
            playMode = state.playMode,
            onDismiss = { viewModel.openRepertoireSheet(false) },
            onStartPiece = viewModel::startPiece,
            onSwitchFreePlay = viewModel::switchToFreePlay
        )
    }

    if (state.showSoundRackSheet) {
        SoundRackSheet(
            settings = state.settings,
            onDismiss = { viewModel.openSoundRackSheet(false) },
            onSelectPatch = viewModel::selectSoundPatch,
            onSetVisibleOctaves = viewModel::setVisibleOctaves,
            onSetScale = viewModel::setScaleType,
            onSetMotionIntensity = viewModel::setMotionIntensity,
            onSetWarmth = viewModel::setWarmthFilter,
            onToggleLabels = viewModel::toggleKeyLabels,
            onToggleHaptics = viewModel::toggleHaptics
        )
    }
}

@Composable
private fun StudioTransportBar(
    state: StudioUiState,
    onOpenSoundRack: () -> Unit,
    onOpenRepertoire: () -> Unit,
    onToggleMetronome: () -> Unit,
    onAdjustBpm: (Int) -> Unit,
    onToggleRecord: () -> Unit,
    onTogglePlayPause: () -> Unit
) {
    val recTint by animateColorAsState(
        targetValue = if (state.isRecording) StudioRose else InkSecondary,
        label = "rec_tint"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurface)
            .border(width = 0.5.dp, color = GlassBorder.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Brand + Active Sound Patch Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.linearGradient(listOf(StudioGold, StudioCyan))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = stringResource(R.string.studio_brand),
                    tint = ObsidianBg,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenSoundRack)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("patch_selector_pill")
            ) {
                Text(
                    text = stringResource(R.string.studio_brand),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = InkPrimary
                )
                Text(
                    text = state.settings.soundPatch.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioGold
                )
            }
        }

        // Right: BPM + Metronome + Record + Play + Rack
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Metronome & BPM Pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (state.metronomeActive) StudioGold.copy(alpha = 0.16f) else StudioSurfaceElevated
                    )
                    .border(
                        1.dp,
                        if (state.metronomeActive) StudioGold.copy(alpha = 0.65f) else GlassBorder,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable(onClick = onToggleMetronome)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("metronome_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !state.metronomeActive -> InkSecondary.copy(alpha = 0.45f)
                                state.metronomeBeatIndex == 0 -> StudioGold
                                else -> StudioCyan
                            }
                        )
                )
                Text(
                    text = "${state.settings.bpm}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.metronomeActive) StudioGold else InkPrimary
                )
            }

            // Quick BPM nudge minus/plus if metronome or playback active
            if (state.metronomeActive || state.isPlayingSequence) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioSurfaceElevated)
                        .border(1.dp, GlassBorder, RoundedCornerShape(10.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clickable { onAdjustBpm(state.settings.bpm - 4) }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Slower", modifier = Modifier.size(14.dp), tint = InkSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .clickable { onAdjustBpm(state.settings.bpm + 4) }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Faster", modifier = Modifier.size(14.dp), tint = InkSecondary)
                    }
                }
            }

            // Record Take button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (state.isRecording) StudioRose.copy(alpha = 0.2f) else StudioSurfaceElevated)
                    .border(1.dp, if (state.isRecording) StudioRose else GlassBorder, CircleShape)
                    .clickable(onClick = onToggleRecord)
                    .testTag("record_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isRecording) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                    contentDescription = stringResource(R.string.cd_record),
                    tint = recTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Transport Play/Pause
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (state.isPlayingSequence) StudioCyan else StudioGold
                    )
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("play_pause_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isPlayingSequence) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = ObsidianBg,
                    modifier = Modifier.size(21.dp)
                )
            }

            // Sound Rack Button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(StudioSurfaceElevated)
                    .border(1.dp, GlassBorder, RoundedCornerShape(11.dp))
                    .clickable(onClick = onOpenSoundRack)
                    .testTag("sound_rack_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.cd_sound_rack),
                    tint = InkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpressiveControlStrip(
    baseOctave: Int,
    visibleOctaves: Int,
    sustainOn: Boolean,
    scaleType: ScaleType,
    voicingMode: VoicingMode,
    recordedCount: Int,
    isLoopingTake: Boolean,
    onShiftOctave: (Int) -> Unit,
    onToggleSustain: () -> Unit,
    onCycleScale: () -> Unit,
    onCycleVoicing: () -> Unit,
    onTogglePlayTake: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurface)
            .border(width = 0.5.dp, color = GlassBorder.copy(alpha = 0.6f))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Octave Shift Stepper
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(StudioSurfaceElevated)
                .border(1.dp, GlassBorder, RoundedCornerShape(10.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clickable(enabled = baseOctave > 2) { onShiftOctave(-1) }
                    .padding(horizontal = 9.dp, vertical = 7.dp)
                    .testTag("octave_down_button")
            ) {
                Icon(
                    Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.cd_octave_down),
                    tint = if (baseOctave > 2) InkPrimary else InkSecondary.copy(alpha = 0.35f),
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = "C$baseOctave–C${baseOctave + visibleOctaves}",
                style = MaterialTheme.typography.labelMedium,
                color = InkPrimary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Box(
                modifier = Modifier
                    .clickable(enabled = baseOctave < 5) { onShiftOctave(1) }
                    .padding(horizontal = 9.dp, vertical = 7.dp)
                    .testTag("octave_up_button")
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_octave_up),
                    tint = if (baseOctave < 5) InkPrimary else InkSecondary.copy(alpha = 0.35f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // Sustain Pedal Pill
        ControlChip(
            label = if (sustainOn) "SUS ON" else "SUS OFF",
            active = sustainOn,
            accent = StudioGold,
            tag = "sustain_toggle_chip",
            onClick = onToggleSustain
        )

        // Scale Guide Pill
        ControlChip(
            label = "Scale: ${scaleType.label}",
            active = scaleType != ScaleType.OFF,
            accent = StudioEmerald,
            tag = "scale_cycle_chip",
            onClick = onCycleScale
        )

        // Smart Voicing Pill (Single / Triad / 7th)
        ControlChip(
            label = "Voice: ${voicingMode.label}",
            active = voicingMode != VoicingMode.SINGLE,
            accent = StudioViolet,
            tag = "voicing_cycle_chip",
            onClick = onCycleVoicing
        )

        // Recorded Take Loop Pill (when a user take exists)
        if (recordedCount > 0) {
            ControlChip(
                label = if (isLoopingTake) "Looping ($recordedCount)" else "Loop Take ($recordedCount)",
                active = isLoopingTake,
                accent = StudioCyan,
                tag = "loop_take_chip",
                onClick = onTogglePlayTake
            )
        }
    }
}

@Composable
private fun ControlChip(
    label: String,
    active: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) accent.copy(alpha = 0.16f) else StudioSurfaceElevated)
            .border(1.dp, if (active) accent.copy(alpha = 0.6f) else GlassBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (active) accent else InkSecondary
        )
    }
}
