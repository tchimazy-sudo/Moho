package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EasingType
import com.example.model.TrackKind
import com.example.ui.theme.AudioAmber
import com.example.ui.theme.BoneRuby
import com.example.ui.theme.CameraEmerald
import com.example.ui.theme.LayerBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldBright
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.StudioPanelElevated
import com.example.ui.theme.StudioPanelSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VectorCyan
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel
import kotlin.math.abs

@Composable
fun TimelinePanel(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val textMeasurer = rememberTextMeasurer()
    val scene = state.scene
    val selectedKf = scene.keyframes.firstOrNull { it.id == state.selectedKeyframeId }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioPanelDark)
            .border(1.dp, StudioBorderSubtle)
            .testTag("timeline_panel")
    ) {
        // Transport & Controls Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioPanelSurface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(onClick = { viewModel.toggleTimeline() }, modifier = Modifier.size(48.dp)) {
                Icon(
                    if (state.timelineExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                    contentDescription = "Collapse/Expand Timeline",
                    tint = TextSecondary
                )
            }

            Surface(color = StudioObsidian, shape = RoundedCornerShape(4.dp)) {
                Text(
                    text = "F${state.currentFrame.toString().padStart(3, '0')}/${scene.totalFrames} • ${scene.fps}fps",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, fontFamily = MonoFontFamily),
                    color = ProGold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }

            IconButton(onClick = { viewModel.firstFrame() }, modifier = Modifier.size(48.dp).testTag("tl_first")) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "First Frame", tint = TextPrimary)
            }
            IconButton(onClick = { viewModel.prevKey() }, modifier = Modifier.size(48.dp).testTag("tl_prev_key")) {
                Icon(Icons.Default.FastRewind, contentDescription = "Prev Key", tint = TextPrimary)
            }
            IconButton(
                onClick = { viewModel.togglePlayPause() },
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (state.isPlaying) BoneRuby else ProGold)
                    .testTag("tl_play")
            ) {
                Icon(
                    if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    tint = if (state.isPlaying) Color.White else StudioObsidian
                )
            }
            IconButton(onClick = { viewModel.nextKey() }, modifier = Modifier.size(48.dp).testTag("tl_next_key")) {
                Icon(Icons.Default.FastForward, contentDescription = "Next Key", tint = TextPrimary)
            }
            IconButton(onClick = { viewModel.lastFrame() }, modifier = Modifier.size(48.dp).testTag("tl_last")) {
                Icon(Icons.Default.SkipNext, contentDescription = "Last Frame", tint = TextPrimary)
            }
            IconButton(onClick = { viewModel.toggleLoop() }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Loop, contentDescription = "Loop", tint = if (state.isLooping) ProGold else TextSecondary)
            }

            TimelineTextPill("${state.playbackSpeed}x", active = state.playbackSpeed != 1f) {
                viewModel.cyclePlaybackSpeed()
            }
            TimelineTextPill("Onion", active = state.onionSkinEnabled) {
                viewModel.toggleOnionSkin()
            }
            TimelineTextPill("AutoKey", active = state.autoKeyframeEnabled) {
                viewModel.toggleAutoKeyframe()
            }
            IconButton(onClick = { viewModel.addManualKeyframeAtCurrentFrame() }, modifier = Modifier.size(48.dp).testTag("tl_add_key")) {
                Icon(Icons.Default.Add, contentDescription = "Add Keyframe", tint = VectorCyan)
            }
        }

        // Touch Keyframe Context Strip (replaces desktop right-click)
        if (selectedKf != null || state.copiedKeyframe != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioPanelElevated)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selectedKf != null) {
                    Text(
                        text = "${selectedKf.trackKind.label} Key @ F${selectedKf.frame}",
                        fontSize = 13.sp,
                        color = ProGold,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { viewModel.copySelectedKeyframe() }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Keyframe", tint = VectorCyan)
                    }
                    IconButton(onClick = { viewModel.deleteKeyframe(selectedKf.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Keyframe", tint = BoneRuby)
                    }
                    EasingType.entries.forEach { ease ->
                        FilterChip(
                            selected = selectedKf.easing == ease,
                            onClick = { viewModel.setKeyframeEasing(selectedKf.id, ease) },
                            label = { Text(ease.label, fontSize = 13.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                if (state.copiedKeyframe != null) {
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.pasteKeyframeAtCurrentFrame() },
                        leadingIcon = { Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Paste @ F${state.currentFrame}", fontSize = 13.sp) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (state.timelineExpanded) {
            HorizontalDivider(color = StudioBorderSubtle)
            val totalFrames = scene.totalFrames.coerceAtLeast(24)
            val tracks = listOf(
                Triple("Bones", BoneRuby, TrackKind.BONE),
                Triple("Layers", LayerBlue, TrackKind.LAYER),
                Triple("Camera", CameraEmerald, TrackKind.CAMERA),
                Triple("Switch/Lip", ProGold, TrackKind.SWITCH),
                Triple("Audio", AudioAmber, TrackKind.AUDIO)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                // Left Track Names Column
                Column(
                    modifier = Modifier
                        .width(86.dp)
                        .background(StudioPanelSurface)
                        .border(1.dp, StudioBorderSubtle)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .background(StudioObsidian),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = " TRACKS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextSecondary
                        )
                    }
                    tracks.forEach { (name, color, _) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .border(0.5.dp, StudioBorderSubtle)
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(color, RoundedCornerShape(2.dp))
                            )
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Right Scrubbable Keyframe Tracks + Red Playhead
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(StudioObsidian)
                        .pointerInput(totalFrames, scene.keyframes) {
                            detectTapGestures { offset ->
                                val tappedFrame = ((offset.x / size.width.coerceAtLeast(1)) * totalFrames)
                                    .toInt()
                                    .coerceIn(0, totalFrames)
                                // Check if user tapped near an existing keyframe diamond
                                val rulerH = 24.dp.toPx()
                                if (offset.y > rulerH) {
                                    val trackIdx = (((offset.y - rulerH) / (size.height - rulerH)) * tracks.size).toInt().coerceIn(0, tracks.lastIndex)
                                    val kind = tracks[trackIdx].third
                                    val hit = scene.keyframes.firstOrNull { kf ->
                                        kf.trackKind == kind && abs(kf.frame - tappedFrame) <= 3
                                    }
                                    viewModel.selectKeyframe(hit?.id)
                                }
                                viewModel.setCurrentFrame(tappedFrame)
                            }
                        }
                        .pointerInput(totalFrames) {
                            detectDragGestures { change, _ ->
                                val f = ((change.position.x / size.width.coerceAtLeast(1)) * totalFrames)
                                    .toInt()
                                    .coerceIn(0, totalFrames)
                                viewModel.setCurrentFrame(f)
                                change.consume()
                            }
                        }
                ) {
                    val rulerH = 24.dp.toPx()
                    val trackH = (size.height - rulerH) / tracks.size

                    // Ruler background & 12-frame ticks (0, 12, 24, ..., 120)
                    drawRect(StudioPanelDark, topLeft = Offset.Zero, size = Size(size.width, rulerH))
                    for (f in 0..totalFrames step 12) {
                        val x = (f / totalFrames.toFloat()) * size.width
                        drawLine(StudioBorderSubtle, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        drawText(
                            textMeasurer = textMeasurer,
                            text = "$f",
                            topLeft = Offset((x + 3f).coerceAtMost(size.width - 26f), 4f),
                            style = TextStyle(color = TextSecondary, fontSize = 9.sp, fontFamily = MonoFontFamily)
                        )
                    }

                    // Track rows + keyframe diamonds + audio waveform
                    tracks.forEachIndexed { idx, (_, color, kind) ->
                        val topY = rulerH + idx * trackH
                        val midY = topY + trackH / 2f
                        drawLine(StudioBorderSubtle, Offset(0f, topY), Offset(size.width, topY), 1f)

                        if (kind == TrackKind.AUDIO) {
                            scene.audioClips.forEach { clip ->
                                val startX = (clip.startFrame / totalFrames.toFloat()) * size.width
                                val clipW = ((clip.durationFrames / totalFrames.toFloat()) * size.width).coerceAtLeast(18f)
                                drawRect(
                                    color = AudioAmber.copy(alpha = 0.18f),
                                    topLeft = Offset(startX, topY + 2f),
                                    size = Size(clipW, trackH - 4f)
                                )
                                val wf = clip.waveform
                                if (wf.isNotEmpty()) {
                                    val barW = clipW / wf.size
                                    wf.forEachIndexed { bi, amp ->
                                        val bh = (trackH - 6f) * amp.coerceIn(0.1f, 1f)
                                        drawLine(
                                            color = AudioAmber,
                                            start = Offset(startX + bi * barW, midY - bh / 2f),
                                            end = Offset(startX + bi * barW, midY + bh / 2f),
                                            strokeWidth = maxOf(1.5f, barW * 0.6f)
                                        )
                                    }
                                }
                            }
                        } else {
                            scene.keyframes.filter { it.trackKind == kind }.forEach { kf ->
                                val kx = (kf.frame / totalFrames.toFloat()) * size.width
                                val r = if (kf.id == state.selectedKeyframeId) 9.dp.toPx() else 6.dp.toPx()
                                val diamond = Path().apply {
                                    moveTo(kx, midY - r)
                                    lineTo(kx + r, midY)
                                    lineTo(kx, midY + r)
                                    lineTo(kx - r, midY)
                                    close()
                                }
                                drawPath(diamond, if (kf.id == state.selectedKeyframeId) ProGoldBright else color)
                            }
                        }
                    }

                    // Red Playhead Line
                    val playX = (state.currentFrame / totalFrames.toFloat()) * size.width
                    drawLine(BoneRuby, Offset(playX, 0f), Offset(playX, size.height), strokeWidth = 2.5.dp.toPx())
                    val head = Path().apply {
                        moveTo(playX - 7.dp.toPx(), 0f)
                        lineTo(playX + 7.dp.toPx(), 0f)
                        lineTo(playX, 11.dp.toPx())
                        close()
                    }
                    drawPath(head, BoneRuby)
                }
            }
        }
    }
}

@Composable
private fun TimelineTextPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) ProGold.copy(alpha = 0.22f) else StudioPanelElevated,
        shape = RoundedCornerShape(6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) ProGold else StudioBorderSubtle),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                color = if (active) ProGoldBright else TextPrimary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
