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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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
import com.example.viewmodel.StudioDialog
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TimelinePanel(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val scene = state.scene
    val startFrame = scene.startFrame.coerceAtLeast(0)
    val endFrame = scene.totalFrames.coerceAtLeast(startFrame + 1)
    val spanFrames = (endFrame - startFrame).coerceAtLeast(1)
    val fps = scene.fps.coerceAtLeast(1)
    val currentSec = state.currentFrame / fps.toFloat()
    val endSec = endFrame / fps.toFloat()
    val selectedKf = scene.keyframes.firstOrNull { it.id == state.selectedKeyframeId }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioPanelDark)
            .border(1.dp, StudioBorderSubtle)
            .testTag("timeline_panel")
    ) {
        // Transport & Controls Row (Play/Pause pinned left so it is always visible & tappable)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioPanelSurface)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = { viewModel.toggleTimeline() }, modifier = Modifier.size(48.dp)) {
                Icon(
                    if (state.timelineExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                    contentDescription = "Collapse/Expand Timeline",
                    tint = TextSecondary
                )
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

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = StudioObsidian,
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ProGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { viewModel.openDialog(StudioDialog.TIMELINE_RANGE) }
                        .testTag("tl_range_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "Set Start and End Time",
                            tint = ProGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "F%03d [%d..%d] • %.1fs/%.1fs • %dfps",
                                state.currentFrame,
                                startFrame,
                                endFrame,
                                currentSec,
                                endSec,
                                fps
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontFamily = MonoFontFamily),
                            color = ProGoldBright
                        )
                    }
                }

                TimelineTextPill(
                    label = "Start/End",
                    active = startFrame > 0 || endFrame != 120,
                    testTag = "tl_start_end_button"
                ) {
                    viewModel.openDialog(StudioDialog.TIMELINE_RANGE)
                }

                TimelineTextPill(
                    label = "∞",
                    active = scene.infiniteExtend,
                    testTag = "tl_infinite_toggle"
                ) {
                    viewModel.toggleInfiniteTimeline()
                }

                IconButton(onClick = { viewModel.firstFrame() }, modifier = Modifier.size(48.dp).testTag("tl_first")) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "First Frame", tint = TextPrimary)
                }
                IconButton(onClick = { viewModel.prevKey() }, modifier = Modifier.size(48.dp).testTag("tl_prev_key")) {
                    Icon(Icons.Default.FastRewind, contentDescription = "Prev Key", tint = TextPrimary)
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
                TimelineTextPill("-", active = false, testTag = "tl_zoom_out") {
                    viewModel.zoomTimelineBy(0.6f)
                }
                TimelineTextPill(
                    label = if (state.timelineZoom <= 1.01f) "Fit" else "${state.timelineZoom.roundToInt()}x",
                    active = state.timelineZoom > 1.01f,
                    testTag = "tl_zoom_fit"
                ) {
                    viewModel.resetTimelineZoom()
                }
                TimelineTextPill("+", active = false, testTag = "tl_zoom_in") {
                    viewModel.zoomTimelineBy(1.65f)
                }
                IconButton(onClick = { viewModel.addManualKeyframeAtCurrentFrame() }, modifier = Modifier.size(48.dp).testTag("tl_add_key")) {
                    Icon(Icons.Default.Add, contentDescription = "Add Keyframe", tint = VectorCyan)
                }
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
                            .height(26.dp)
                            .background(StudioObsidian),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = if (scene.infiniteExtend) " TRACKS ∞" else " TRACKS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (scene.infiniteExtend) ProGoldBright else TextSecondary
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

                // Right Scrubbable & Zoomable Ruler + Keyframe Tracks + Red Playhead
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(StudioObsidian)
                ) {
                    val viewportWidthDp = maxWidth
                    val zoomedWidthDp = (viewportWidthDp * state.timelineZoom).coerceAtMost(12000.dp)
                    val timelineScroll = rememberScrollState()
                    val isZoomed = state.timelineZoom > 1.01f

                    val latestCurrentFrame by rememberUpdatedState(state.currentFrame)
                    val latestStartFrame by rememberUpdatedState(startFrame)
                    val latestSpanFrames by rememberUpdatedState(spanFrames)

                    LaunchedEffect(isZoomed, state.isPlaying, zoomedWidthDp) {
                        if (isZoomed && state.isPlaying) {
                            snapshotFlow { latestCurrentFrame }.collect { frame ->
                                if (timelineScroll.maxValue > 0) {
                                    val progress = ((frame - latestStartFrame).toFloat() / latestSpanFrames.toFloat()).coerceIn(0f, 1f)
                                    val totalPx = with(density) { zoomedWidthDp.toPx() }
                                    val viewportPx = with(density) { viewportWidthDp.toPx() }
                                    val playX = progress * totalPx
                                    val targetScroll = (playX - viewportPx * 0.5f).roundToInt().coerceIn(0, timelineScroll.maxValue)
                                    if (playX < timelineScroll.value || playX > timelineScroll.value + viewportPx) {
                                        timelineScroll.scrollTo(targetScroll)
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(timelineScroll, enabled = isZoomed)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(zoomedWidthDp)
                                .fillMaxHeight()
                        ) {
                            // Top Ruler Canvas (always scrubs playhead on tap or drag)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                                    .background(StudioPanelDark)
                                    .pointerInput(startFrame, endFrame, zoomedWidthDp) {
                                        detectTapGestures { offset ->
                                            val f = (startFrame + ((offset.x / size.width.coerceAtLeast(1)) * spanFrames).roundToInt())
                                                .coerceIn(startFrame, endFrame)
                                            viewModel.setCurrentFrame(f)
                                        }
                                    }
                                    .pointerInput(startFrame, endFrame, zoomedWidthDp) {
                                        detectDragGestures { change, _ ->
                                            val f = (startFrame + ((change.position.x / size.width.coerceAtLeast(1)) * spanFrames).roundToInt())
                                                .coerceIn(startFrame, endFrame)
                                            viewModel.setCurrentFrame(f)
                                            change.consume()
                                        }
                                    }
                            ) {
                                val minLabelSpacingPx = 64.dp.toPx()
                                val tickStep = computeTimelineTickStep(spanFrames, size.width, minLabelSpacingPx)
                                val firstTick = if (startFrame % tickStep == 0) startFrame else ((startFrame / tickStep) + 1) * tickStep

                                drawRect(StudioPanelDark, topLeft = Offset.Zero, size = size)

                                // Draw Start tick
                                val startMeasured = textMeasurer.measure(
                                    text = formatTickLabel(startFrame),
                                    style = TextStyle(color = TextSecondary, fontSize = 9.sp, fontFamily = MonoFontFamily)
                                )
                                if (size.width > startMeasured.size.width + 6f) {
                                    drawText(textLayoutResult = startMeasured, topLeft = Offset(3f, 5f))
                                }

                                var fTick = firstTick
                                while (fTick <= endFrame) {
                                    val x = ((fTick - startFrame) / spanFrames.toFloat()) * size.width
                                    drawLine(StudioBorderSubtle, Offset(x, size.height * 0.45f), Offset(x, size.height), strokeWidth = 1f)
                                    if (x > 34.dp.toPx() && x < size.width - 42.dp.toPx()) {
                                        val tickMeasured = textMeasurer.measure(
                                            text = formatTickLabel(fTick),
                                            style = TextStyle(color = TextSecondary, fontSize = 9.sp, fontFamily = MonoFontFamily)
                                        )
                                        val tx = (x + 3f).coerceAtMost((size.width - tickMeasured.size.width - 2f).coerceAtLeast(0f))
                                        if (tx + tickMeasured.size.width <= size.width) {
                                            drawText(textLayoutResult = tickMeasured, topLeft = Offset(tx, 5f))
                                        }
                                    }
                                    fTick += tickStep
                                }

                                // Draw End tick label on far right
                                val endLabel = if (scene.infiniteExtend) "${formatTickLabel(endFrame)}+" else formatTickLabel(endFrame)
                                val endMeasured = textMeasurer.measure(
                                    text = endLabel,
                                    style = TextStyle(color = ProGold, fontSize = 9.sp, fontFamily = MonoFontFamily)
                                )
                                val endTx = (size.width - endMeasured.size.width - 4f).coerceAtLeast(0f)
                                if (endTx + endMeasured.size.width <= size.width) {
                                    drawText(textLayoutResult = endMeasured, topLeft = Offset(endTx, 5f))
                                }

                                // Red Playhead Triangle
                                val playX = (((state.currentFrame - startFrame) / spanFrames.toFloat()) * size.width)
                                    .coerceIn(0f, size.width)
                                val head = Path().apply {
                                    moveTo(playX - 7.dp.toPx(), 0f)
                                    lineTo(playX + 7.dp.toPx(), 0f)
                                    lineTo(playX, 12.dp.toPx())
                                    close()
                                }
                                drawPath(head, BoneRuby)
                            }

                            // Tracks Canvas (tap to select keyframe / jump; drag to scrub when Fit, pan when zoomed)
                            val tracksBaseModifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .background(StudioObsidian)
                                .pointerInput(startFrame, endFrame, scene.keyframes, zoomedWidthDp) {
                                    detectTapGestures { offset ->
                                        val tappedFrame = (startFrame + ((offset.x / size.width.coerceAtLeast(1)) * spanFrames).roundToInt())
                                            .coerceIn(startFrame, endFrame)
                                        val trackIdx = ((offset.y / size.height.coerceAtLeast(1)) * tracks.size)
                                            .toInt()
                                            .coerceIn(0, tracks.lastIndex)
                                        val kind = tracks[trackIdx].third
                                        val hitTolerance = ((22.dp.toPx() / size.width.toFloat().coerceAtLeast(1f)) * spanFrames).roundToInt().coerceAtLeast(2)
                                        val hit = scene.keyframes
                                            .filter { it.trackKind == kind && abs(it.frame - tappedFrame) <= hitTolerance }
                                            .minByOrNull { abs(it.frame - tappedFrame) }
                                        viewModel.selectKeyframe(hit?.id)
                                        viewModel.setCurrentFrame(hit?.frame ?: tappedFrame)
                                    }
                                }

                            val tracksModifier = if (!isZoomed) {
                                tracksBaseModifier.pointerInput(startFrame, endFrame) {
                                    detectDragGestures { change, _ ->
                                        val f = (startFrame + ((change.position.x / size.width.coerceAtLeast(1)) * spanFrames).roundToInt())
                                            .coerceIn(startFrame, endFrame)
                                        viewModel.setCurrentFrame(f)
                                        change.consume()
                                    }
                                }
                            } else {
                                tracksBaseModifier
                            }

                            Canvas(modifier = tracksModifier) {
                                val trackH = size.height / tracks.size
                                val minLabelSpacingPx = 64.dp.toPx()
                                val tickStep = computeTimelineTickStep(spanFrames, size.width, minLabelSpacingPx)
                                val firstTick = if (startFrame % tickStep == 0) startFrame else ((startFrame / tickStep) + 1) * tickStep

                                // Vertical grid lines synced to ruler ticks
                                var fTick = firstTick
                                while (fTick <= endFrame) {
                                    val x = ((fTick - startFrame) / spanFrames.toFloat()) * size.width
                                    drawLine(StudioBorderSubtle.copy(alpha = 0.6f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                                    fTick += tickStep
                                }

                                // Track rows + keyframe diamonds + audio waveform
                                tracks.forEachIndexed { idx, (_, color, kind) ->
                                    val topY = idx * trackH
                                    val midY = topY + trackH / 2f
                                    drawLine(StudioBorderSubtle, Offset(0f, topY), Offset(size.width, topY), 1f)

                                    if (kind == TrackKind.AUDIO) {
                                        scene.audioClips.forEach { clip ->
                                            val clipEnd = clip.startFrame + clip.durationFrames
                                            if (clipEnd < startFrame || clip.startFrame > endFrame) return@forEach
                                            val startX = ((clip.startFrame - startFrame) / spanFrames.toFloat()) * size.width
                                            val clipW = ((clip.durationFrames / spanFrames.toFloat()) * size.width).coerceAtLeast(18f)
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
                                        scene.keyframes.filter { it.trackKind == kind && it.frame in startFrame..endFrame }.forEach { kf ->
                                            val kx = ((kf.frame - startFrame) / spanFrames.toFloat()) * size.width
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
                                val playX = (((state.currentFrame - startFrame) / spanFrames.toFloat()) * size.width)
                                    .coerceIn(0f, size.width)
                                drawLine(BoneRuby, Offset(playX, 0f), Offset(playX, size.height), strokeWidth = 2.5.dp.toPx())
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun computeTimelineTickStep(spanFrames: Int, widthPx: Float, minSpacingPx: Float): Int {
    val maxLabels = (widthPx / minSpacingPx).coerceAtLeast(3f)
    val candidates = intArrayOf(
        1, 2, 4, 6, 12, 24, 48, 60, 120, 240, 360, 600,
        1200, 2400, 3600, 6000, 12000, 24000, 60000, 120000,
        300000, 600000, 1200000
    )
    for (step in candidates) {
        if (spanFrames / step.toFloat() <= maxLabels) {
            return step
        }
    }
    var dynamicStep = 2400000
    while (spanFrames / dynamicStep.toFloat() > maxLabels && dynamicStep < Int.MAX_VALUE / 2) {
        dynamicStep *= 2
    }
    return dynamicStep
}

private fun formatTickLabel(frame: Int): String {
    return when {
        frame >= 1_000_000 -> String.format(Locale.US, "%.1fM", frame / 1_000_000f)
        frame >= 10_000 -> String.format(Locale.US, "%.1fk", frame / 1_000f)
        else -> "$frame"
    }
}

@Composable
private fun TimelineTextPill(
    label: String,
    active: Boolean,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) ProGold.copy(alpha = 0.22f) else StudioPanelElevated,
        shape = RoundedCornerShape(6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) ProGold else StudioBorderSubtle),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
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
