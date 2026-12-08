package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RepertoireLibrary
import com.example.data.StudioSettings
import com.example.model.PlayMode
import com.example.model.RepertoirePiece
import com.example.model.ScaleType
import com.example.model.SoundPatch
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepertoireSheet(
    currentPiece: RepertoirePiece?,
    playMode: PlayMode,
    onDismiss: () -> Unit,
    onStartPiece: (RepertoirePiece, PlayMode) -> Unit,
    onSwitchFreePlay: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.repertoire_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Listen to falling-note demos or practice live with score tracking",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_repertoire_sheet")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close_sheet))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hero Studio Banner Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_grand_acoustic),
                    contentDescription = stringResource(R.string.cd_grand_acoustic),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(ObsidianBg.copy(alpha = 0.92f), ObsidianBg.copy(alpha = 0.45f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FREE IMPROVISATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioCyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Open Studio Canvas",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = "Play freely with rising trails, aurora ribbons, or live loop takes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedButton(
                        onClick = {
                            onSwitchFreePlay()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("free_play_mode_button")
                    ) {
                        Text(
                            text = if (playMode == PlayMode.FREE_PLAY) "Active" else "Free Play",
                            color = StudioCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(RepertoireLibrary.pieces, key = { it.id }) { piece ->
                    val isCurrent = currentPiece?.id == piece.id && playMode != PlayMode.FREE_PLAY
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isCurrent) StudioSurfaceElevated else ObsidianBg.copy(alpha = 0.65f))
                            .border(
                                1.dp,
                                if (isCurrent) StudioGold.copy(alpha = 0.6f) else GlassBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = piece.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "${piece.keyLabel} · ${piece.bpm} BPM · ${piece.difficulty}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioGold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioSurfaceElevated)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = piece.recommendedPatch.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioCyan
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = piece.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onStartPiece(piece, PlayMode.GUIDED_LISTEN) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("listen_${piece.id}")
                            ) {
                                Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Listen Demo")
                            }
                            Button(
                                onClick = { onStartPiece(piece, PlayMode.GUIDED_PRACTICE) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioGold,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("practice_${piece.id}")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Practice", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundRackSheet(
    settings: StudioSettings,
    onDismiss: () -> Unit,
    onSelectPatch: (SoundPatch) -> Unit,
    onSetVisibleOctaves: (Int) -> Unit,
    onSetScale: (ScaleType) -> Unit,
    onSetMotionIntensity: (Float) -> Unit,
    onSetWarmth: (Float) -> Unit,
    onToggleLabels: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = InkPrimary
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.sound_rack_title),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Synthesizer voice architecture, keybed span, and motion graphics tuning",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_sound_rack_sheet")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close_sheet))
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_backdrop),
                        contentDescription = stringResource(R.string.cd_studio_backdrop),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(ObsidianBg.copy(alpha = 0.62f))
                    )
                    Row(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "ACTIVE ENGINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioGold
                            )
                            Text(
                                text = settings.soundPatch.displayName,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = settings.soundPatch.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = StudioCyan,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            item {
                Text("INSTRUMENT PATCHES", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoundPatch.entries.forEach { patch ->
                        val selected = patch == settings.soundPatch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) StudioSurfaceElevated else ObsidianBg.copy(alpha = 0.6f))
                                .border(
                                    1.dp,
                                    if (selected) StudioGold.copy(alpha = 0.65f) else GlassBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectPatch(patch) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("patch_${patch.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) StudioGold.copy(alpha = 0.2f) else StudioSurfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Piano,
                                        contentDescription = null,
                                        tint = if (selected) StudioGold else InkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(patch.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(patch.subtitle, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                                }
                            }
                            Text(
                                text = patch.tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) StudioGold else InkSecondary
                            )
                        }
                    }
                }
            }

            item {
                Text("KEYBED SPAN", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(1 to "1 Octave", 2 to "2 Octaves", 3 to "3 Octaves").forEach { (count, label) ->
                        val active = settings.visibleOctaves == count
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) StudioCyan.copy(alpha = 0.18f) else ObsidianBg.copy(alpha = 0.6f))
                                .border(1.dp, if (active) StudioCyan else GlassBorder, RoundedCornerShape(12.dp))
                                .clickable { onSetVisibleOctaves(count) }
                                .padding(vertical = 10.dp)
                                .testTag("span_$count"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) StudioCyan else InkSecondary
                            )
                        }
                    }
                }
            }

            item {
                Text("SCALE LOCK GUIDE", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ScaleType.entries.take(3).forEach { scale ->
                        ScaleChoiceChip(scale, settings.scaleType == scale, Modifier.weight(1f)) { onSetScale(scale) }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ScaleType.entries.drop(3).forEach { scale ->
                        ScaleChoiceChip(scale, settings.scaleType == scale, Modifier.weight(1f)) { onSetScale(scale) }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianBg.copy(alpha = 0.6f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Harmonic Brilliance", style = MaterialTheme.typography.titleMedium)
                        Text("${(settings.warmthFilter * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = StudioGold)
                    }
                    Slider(
                        value = settings.warmthFilter,
                        onValueChange = onSetWarmth,
                        valueRange = 0.15f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = StudioGold, activeTrackColor = StudioGold)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Motion Graphics Intensity", style = MaterialTheme.typography.titleMedium)
                        Text("${(settings.motionIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = StudioCyan)
                    }
                    Slider(
                        value = settings.motionIntensity,
                        onValueChange = onSetMotionIntensity,
                        valueRange = 0.2f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioCyan)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToggleTile(
                        title = "Key Labels",
                        checked = settings.showKeyLabels,
                        onToggle = onToggleLabels,
                        modifier = Modifier.weight(1f)
                    )
                    ToggleTile(
                        title = "Key Haptics",
                        checked = settings.hapticsEnabled,
                        onToggle = onToggleHaptics,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScaleChoiceChip(
    scale: ScaleType,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) StudioViolet.copy(alpha = 0.2f) else ObsidianBg.copy(alpha = 0.6f))
            .border(1.dp, if (selected) StudioViolet else GlassBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = scale.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) StudioViolet else InkSecondary
        )
    }
}

@Composable
private fun ToggleTile(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianBg.copy(alpha = 0.6f))
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = StudioGold)
        )
    }
}
