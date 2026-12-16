package com.example.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.EvaluatedBone
import com.example.engine.EvaluatedScene
import com.example.engine.SceneEvaluator
import com.example.model.BoneSwitchTarget
import com.example.model.BooleanOp
import com.example.model.FillStyle
import com.example.model.GroupMaskMode
import com.example.model.LayerMaskRole
import com.example.model.LayerType
import com.example.model.MeshVertexOffset
import com.example.model.ShapeKind
import com.example.model.SmartBoneAction
import com.example.model.StrokeMaskRole
import com.example.model.StudioLayer
import com.example.model.StudioScene
import com.example.model.ToolType
import com.example.model.VectorPoint
import com.example.model.VectorStroke
import com.example.ui.theme.BoneRuby
import com.example.ui.theme.CameraEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PhysicsOrange
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldBright
import com.example.ui.theme.SmartBoneViolet
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.StudioPanelElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VectorCyan
import com.example.viewmodel.BindPointsMode
import com.example.viewmodel.SelectTargetMode
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel
import java.util.UUID
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class SelectDragKind {
    NONE,
    BONE,
    VECTOR_MOVE,
    ALL_VECTORS,
    MARQUEE,
    REF_MOVE,
    REF_SCALE,
    REF_ROTATE,
    IMAGE_MOVE,
    IMAGE_SCALE,
    IMAGE_ROTATE
}

private data class RefImageLayout(
    val centerX: Float,
    val centerY: Float,
    val baseW: Float,
    val baseH: Float,
    val scaledW: Float,
    val scaledH: Float
)

@Composable
fun StageCanvas(
    state: StudioUiState,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val textMeasurer = rememberTextMeasurer()
    val scene = state.scene
    val activeActionName = remember(state.playingActionId, scene.actions) {
        scene.actions.firstOrNull { it.id == state.playingActionId }?.name
    }
    val evaluated = remember(scene, state.currentFrame, activeActionName, state.physicsTick) {
        SceneEvaluator.evaluate(scene, state.currentFrame, activeActionName, state.physicsTick)
    }
    val onionPrev = remember(scene, state.currentFrame, state.onionSkinEnabled, state.isPlaying) {
        if (state.onionSkinEnabled && !state.isPlaying && state.currentFrame > scene.startFrame) {
            SceneEvaluator.evaluate(scene, (state.currentFrame - 2).coerceAtLeast(scene.startFrame))
        } else null
    }
    val onionNext = remember(scene, state.currentFrame, state.onionSkinEnabled, state.isPlaying) {
        if (state.onionSkinEnabled && !state.isPlaying && state.currentFrame < scene.totalFrames) {
            SceneEvaluator.evaluate(scene, (state.currentFrame + 2).coerceAtMost(scene.totalFrames))
        } else null
    }

    // Zero-permission Photo Picker for offline Reference Picture
    val refPicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setReferenceImage(uri)
        }
    }

    // Cache decoded local image bitmaps offline
    val decodedImages = remember(scene.layers.map { it.imageUriString }) {
        val map = mutableMapOf<String, ImageBitmap>()
        scene.layers.forEach { layer ->
            val uriStr = layer.imageUriString
            if (!uriStr.isNullOrBlank()) {
                decodeOfflineImageBitmap(context, uriStr)?.let { bmp ->
                    map[layer.id] = bmp
                }
            }
        }
        map
    }

    val referenceBitmap = remember(state.referenceImageUri) {
        state.referenceImageUri?.let { uriStr ->
            decodeOfflineImageBitmap(context, uriStr)
        }
    }

    val draftPoints = remember { mutableStateListOf<VectorPoint>() }
    var draggingBoneId by remember { mutableStateOf<String?>(null) }
    var creatingBoneStart by remember { mutableStateOf<Offset?>(null) }
    var creatingBoneEnd by remember { mutableStateOf<Offset?>(null) }
    var draggingMeshCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var draggingImageLayerId by remember { mutableStateOf<String?>(null) }
    var marqueeStart by remember { mutableStateOf<Offset?>(null) }
    var marqueeEnd by remember { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .background(StudioObsidian)
            .clipToBounds()
            .testTag("stage_canvas_container")
    ) {
        val viewW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val viewH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val rulerPx = 26f
        val availW = (viewW - rulerPx).coerceAtLeast(1f)
        val availH = (viewH - rulerPx).coerceAtLeast(1f)
        val fitScale = minOf(availW / scene.stageWidth, availH / scene.stageHeight) * 0.90f
        val totalScale = (fitScale * state.stageZoom).coerceAtLeast(0.01f)
        val stageOriginX = rulerPx + (availW - scene.stageWidth * totalScale) / 2f + state.stagePanX
        val stageOriginY = rulerPx + (availH - scene.stageHeight * totalScale) / 2f + state.stagePanY

        // Always read live state inside pointerInput(Unit) so gestures never cancel/restart on zoom/pan/edit
        val latestState by rememberUpdatedState(state)
        val latestEvaluated by rememberUpdatedState(evaluated)
        val latestTotalScale by rememberUpdatedState(totalScale)
        val latestStageOriginX by rememberUpdatedState(stageOriginX)
        val latestStageOriginY by rememberUpdatedState(stageOriginY)
        val latestRefBitmap by rememberUpdatedState(referenceBitmap)
        val latestDecodedImages by rememberUpdatedState(decodedImages)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        fun toStage(pt: Offset): Offset {
                            val sc = latestTotalScale.coerceAtLeast(0.01f)
                            val sx = (pt.x - latestStageOriginX) / sc
                            val sy = (pt.y - latestStageOriginY) / sc
                            return Offset(
                                x = if (sx.isFinite()) sx else 0f,
                                y = if (sy.isFinite()) sy else 0f
                            )
                        }

                        var isMultiTouch = false
                        var selectDragKind = SelectDragKind.NONE
                        var didDragZoom = false
                        var tappedMultiPointKey: Pair<String, Int>? = null
                        var wasMultiPointAlreadySelected = false
                        var didMoveBeyondTap = false
                        var undoSnapshotTaken = false

                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        var currentStagePt = toStage(firstDown.position)
                        val downStartStagePt = currentStagePt
                        var prevScreenPt = firstDown.position

                        val downState = latestState
                        val downEval = latestEvaluated
                        val downRefBmp = latestRefBitmap
                        val downImages = latestDecodedImages
                        val tool = downState.activeTool

                        when (tool) {
                            ToolType.DRAW, ToolType.SHAPES -> {
                                draftPoints.clear()
                                if (currentStagePt.x.isFinite() && currentStagePt.y.isFinite()) {
                                    draftPoints.add(VectorPoint(currentStagePt.x, currentStagePt.y))
                                }
                            }
                            ToolType.TEXT -> {
                                viewModel.requestTextPlacement(currentStagePt.x, currentStagePt.y)
                            }
                            ToolType.ADD_POINT -> {
                                viewModel.addPoint(currentStagePt)
                            }
                            ToolType.FILL -> {
                                viewModel.applyFillNearPoint(currentStagePt.x, currentStagePt.y)
                            }
                            ToolType.EYEDROPPER -> {
                                viewModel.pickColorNearPoint(currentStagePt.x, currentStagePt.y)
                            }
                            ToolType.ERASER -> {
                                viewModel.beginGestureSnapshot()
                                undoSnapshotTaken = true
                                viewModel.eraseNearPoint(currentStagePt.x, currentStagePt.y)
                            }
                            ToolType.PIN_BONE -> {
                                viewModel.addBone(
                                    currentStagePt.x,
                                    currentStagePt.y,
                                    currentStagePt.x,
                                    currentStagePt.y,
                                    isPin = true
                                )
                            }
                            ToolType.PHYSICS -> {
                                if (downState.scene.physics.hasPin) {
                                    viewModel.updatePhysics(pinX = currentStagePt.x, pinY = currentStagePt.y)
                                }
                            }
                            ToolType.TRANSFORM_POINTS, ToolType.CURVATURE -> {
                                viewModel.beginGestureSnapshot()
                            }
                            ToolType.BONE -> {
                                creatingBoneStart = currentStagePt
                                creatingBoneEnd = currentStagePt
                            }
                            ToolType.SELECT -> {
                                val refHit = if (downRefBmp != null && downState.showReferenceImage) {
                                    hitTestReferencePicture(currentStagePt, downRefBmp, downState)
                                } else SelectDragKind.NONE

                                val selImgLayer = downState.scene.layers.firstOrNull {
                                    it.id == downState.selectedLayerId && it.type == LayerType.IMAGE && it.visible && !it.locked
                                }
                                val selImgHit = if (selImgLayer != null) {
                                    val (dx, dy) = downEval.layerOffsets[selImgLayer.id] ?: (selImgLayer.translateX to selImgLayer.translateY)
                                    hitTestImageLayer(currentStagePt, selImgLayer, downImages[selImgLayer.id], downState.scene, dx, dy)
                                } else SelectDragKind.NONE

                                val isMultiPtActive = downState.selectMode == SelectTargetMode.MULTI_POINT || downState.multiPointSelect
                                if (downState.selectAllActive && !isMultiPtActive) {
                                    viewModel.beginGestureSnapshot()
                                    undoSnapshotTaken = true
                                    selectDragKind = SelectDragKind.ALL_VECTORS
                                } else if ((downState.referenceSelected || downState.selectMode == SelectTargetMode.REF_PIC) &&
                                    downRefBmp != null && downState.showReferenceImage && refHit != SelectDragKind.NONE
                                ) {
                                    viewModel.selectReferenceImage(true)
                                    selectDragKind = refHit
                                } else if (downState.selectMode == SelectTargetMode.REF_PIC &&
                                    downRefBmp != null && downState.showReferenceImage
                                ) {
                                    viewModel.selectReferenceImage(true)
                                    selectDragKind = SelectDragKind.REF_MOVE
                                } else if (selImgLayer != null && (selImgHit == SelectDragKind.IMAGE_SCALE || selImgHit == SelectDragKind.IMAGE_ROTATE)) {
                                    viewModel.beginGestureSnapshot()
                                    undoSnapshotTaken = true
                                    draggingImageLayerId = selImgLayer.id
                                    selectDragKind = selImgHit
                                } else if (isMultiPtActive) {
                                    val hit = viewModel.findNearestPointAt(currentStagePt.x, currentStagePt.y, maxDist = 64f)
                                    if (hit != null) {
                                        val key = hit.second to hit.third
                                        tappedMultiPointKey = key
                                        wasMultiPointAlreadySelected = key in downState.selectedPoints ||
                                            (downState.selectedStrokeId == hit.second && downState.selectedPointIndex == hit.third)
                                        if (!wasMultiPointAlreadySelected) {
                                            viewModel.selectPointAdditive(hit.first, hit.second, hit.third)
                                        }
                                        selectDragKind = SelectDragKind.VECTOR_MOVE
                                    } else {
                                        marqueeStart = currentStagePt
                                        marqueeEnd = currentStagePt
                                        selectDragKind = SelectDragKind.MARQUEE
                                    }
                                } else if (downState.selectMode == SelectTargetMode.POINT) {
                                    val hitSel = if (downState.selectedPoints.size > 1) {
                                        viewModel.findNearestPointAt(currentStagePt.x, currentStagePt.y, maxDist = 64f)
                                            ?.takeIf { (it.second to it.third) in downState.selectedPoints }
                                    } else null
                                    if (hitSel != null) {
                                        viewModel.beginGestureSnapshot()
                                        undoSnapshotTaken = true
                                        selectDragKind = SelectDragKind.VECTOR_MOVE
                                    } else if (viewModel.selectNearestPoint(currentStagePt.x, currentStagePt.y, maxDist = 85f)) {
                                        viewModel.beginGestureSnapshot()
                                        undoSnapshotTaken = true
                                        selectDragKind = SelectDragKind.VECTOR_MOVE
                                    } else {
                                        marqueeStart = currentStagePt
                                        marqueeEnd = currentStagePt
                                        selectDragKind = SelectDragKind.MARQUEE
                                    }
                                } else if (downState.selectMode == SelectTargetMode.SHAPE) {
                                    if (viewModel.selectStrokeOrPoint(currentStagePt.x, currentStagePt.y, SelectTargetMode.SHAPE)) {
                                        viewModel.beginGestureSnapshot()
                                        undoSnapshotTaken = true
                                        selectDragKind = SelectDragKind.VECTOR_MOVE
                                    } else {
                                        val hitImg = findTopmostImageLayerHit(currentStagePt, downState.scene, downEval, downImages)
                                        if (hitImg != null) {
                                            viewModel.beginGestureSnapshot()
                                            undoSnapshotTaken = true
                                            viewModel.selectLayer(hitImg.first.id)
                                            draggingImageLayerId = hitImg.first.id
                                            selectDragKind = hitImg.second
                                        } else {
                                            marqueeStart = currentStagePt
                                            marqueeEnd = currentStagePt
                                            selectDragKind = SelectDragKind.MARQUEE
                                        }
                                    }
                                } else {
                                    // AUTO mode:
                                    // 1. Multi-point or multi-stroke selection drag
                                    // 2. Exact nearest vector point (< 52f)
                                    // 3. Nearest bone (< 75f)
                                    // 4. Vector shape / stroke / wider point
                                    // 5. Image layer (selected or topmost visible unlocked)
                                    // 6. Reference picture
                                    // 7. Marquee box selection
                                    val multiPointHit = if (downState.selectedPoints.size > 1) {
                                        viewModel.findNearestPointAt(currentStagePt.x, currentStagePt.y, maxDist = 64f)
                                            ?.takeIf { (it.second to it.third) in downState.selectedPoints }
                                    } else null
                                    val multiMove = downState.selectedPoints.isEmpty() &&
                                        downState.selectedStrokeIds.size > 1 &&
                                        viewModel.selectStrokeOrPoint(currentStagePt.x, currentStagePt.y, SelectTargetMode.SHAPE)
                                    if (multiPointHit != null || multiMove) {
                                        viewModel.beginGestureSnapshot()
                                        undoSnapshotTaken = true
                                        selectDragKind = SelectDragKind.VECTOR_MOVE
                                    } else if (viewModel.selectNearestPoint(currentStagePt.x, currentStagePt.y, maxDist = 52f)) {
                                        viewModel.beginGestureSnapshot()
                                        undoSnapshotTaken = true
                                        selectDragKind = SelectDragKind.VECTOR_MOVE
                                    } else {
                                        val hitBone = findNearestBone(downEval, currentStagePt, maxDist = 75f)
                                        if (hitBone != null) {
                                            viewModel.beginGestureSnapshot()
                                            undoSnapshotTaken = true
                                            draggingBoneId = hitBone.bone.id
                                            viewModel.selectBone(hitBone.bone.id, preservePointSelection = downState.multiPointSelect)
                                            selectDragKind = SelectDragKind.BONE
                                        } else if (viewModel.selectStrokeOrPoint(currentStagePt.x, currentStagePt.y, SelectTargetMode.AUTO)) {
                                            viewModel.beginGestureSnapshot()
                                            undoSnapshotTaken = true
                                            selectDragKind = SelectDragKind.VECTOR_MOVE
                                        } else {
                                            val hitImg = findTopmostImageLayerHit(currentStagePt, downState.scene, downEval, downImages)
                                            if (hitImg != null) {
                                                viewModel.beginGestureSnapshot()
                                                undoSnapshotTaken = true
                                                viewModel.selectLayer(hitImg.first.id)
                                                draggingImageLayerId = hitImg.first.id
                                                selectDragKind = hitImg.second
                                            } else if (refHit != SelectDragKind.NONE) {
                                                viewModel.selectReferenceImage(true)
                                                selectDragKind = refHit
                                            } else {
                                                marqueeStart = currentStagePt
                                                marqueeEnd = currentStagePt
                                                selectDragKind = SelectDragKind.MARQUEE
                                            }
                                        }
                                    }
                                }
                            }
                            ToolType.BIND_POINTS -> {
                                when (downState.bindPointsMode) {
                                    BindPointsMode.SELECT -> {
                                        val toggled = viewModel.togglePointSelectionAt(currentStagePt.x, currentStagePt.y, maxDist = 64f)
                                        if (!toggled) {
                                            val hitBone = findNearestBone(downEval, currentStagePt, maxDist = 85f)
                                            if (hitBone != null) {
                                                viewModel.selectBone(hitBone.bone.id, preservePointSelection = true)
                                            } else {
                                                marqueeStart = currentStagePt
                                                marqueeEnd = currentStagePt
                                                selectDragKind = SelectDragKind.MARQUEE
                                            }
                                        }
                                    }
                                    BindPointsMode.BIND -> {
                                        val hitPt = viewModel.bindNearestPointToBone(currentStagePt.x, currentStagePt.y, maxDist = 56f)
                                        if (!hitPt) {
                                            val hitBone = findNearestBone(downEval, currentStagePt, maxDist = 85f)
                                            if (hitBone != null) {
                                                viewModel.selectBone(hitBone.bone.id, preservePointSelection = true)
                                            } else {
                                                marqueeStart = currentStagePt
                                                marqueeEnd = currentStagePt
                                                selectDragKind = SelectDragKind.MARQUEE
                                            }
                                        }
                                    }
                                    BindPointsMode.UNBIND -> {
                                        val hitPt = viewModel.unbindNearestPoint(currentStagePt.x, currentStagePt.y, maxDist = 56f)
                                        if (!hitPt) {
                                            val hitBone = findNearestBone(downEval, currentStagePt, maxDist = 85f)
                                            if (hitBone != null) {
                                                viewModel.selectBone(hitBone.bone.id, preservePointSelection = true)
                                            } else {
                                                marqueeStart = currentStagePt
                                                marqueeEnd = currentStagePt
                                                selectDragKind = SelectDragKind.MARQUEE
                                            }
                                        }
                                    }
                                }
                            }
                            ToolType.REPARENT_BONE, ToolType.BONE_STRENGTH, ToolType.SMART_BONE -> {
                                val hitBone = findNearestBone(downEval, currentStagePt, maxDist = 110f)
                                if (tool == ToolType.REPARENT_BONE && hitBone != null && downState.selectedBoneId != null) {
                                    viewModel.reparentBone(downState.selectedBoneId, hitBone.bone.id)
                                } else if (hitBone != null) {
                                    viewModel.beginGestureSnapshot()
                                    draggingBoneId = hitBone.bone.id
                                    viewModel.selectBone(hitBone.bone.id)
                                }
                            }
                            ToolType.SMART_WARP -> {
                                val selLayer = downState.scene.layers.firstOrNull { it.id == downState.selectedLayerId }
                                if (selLayer != null && selLayer.smartWarpEnabled) {
                                    val cellW = 1000f / 8f
                                    val cellH = 720f / 8f
                                    val col = ((currentStagePt.x - 460f) / cellW).toInt().coerceIn(0, 8)
                                    val row = ((currentStagePt.y - 180f) / cellH).toInt().coerceIn(0, 8)
                                    draggingMeshCell = row to col
                                }
                            }
                            else -> Unit
                        }

                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            val liveState = latestState
                            val liveEval = latestEvaluated
                            val liveScale = latestTotalScale
                            val liveRefBmp = latestRefBitmap
                            val liveImages = latestDecodedImages

                            if (pressed.size >= 2) {
                                isMultiTouch = true
                                selectDragKind = SelectDragKind.NONE
                                tappedMultiPointKey = null
                                wasMultiPointAlreadySelected = false
                                didMoveBeyondTap = false
                                undoSnapshotTaken = false
                                marqueeStart = null
                                marqueeEnd = null
                                draftPoints.clear()
                                creatingBoneStart = null
                                creatingBoneEnd = null
                                draggingBoneId = null
                                draggingImageLayerId = null
                                draggingMeshCell = null

                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val safeZoom = if (zoomChange.isFinite() && zoomChange > 0f) {
                                    liveState.stageZoom * zoomChange
                                } else {
                                    liveState.stageZoom
                                }
                                val safePanX = if (panChange.x.isFinite()) liveState.stagePanX + panChange.x else liveState.stagePanX
                                val safePanY = if (panChange.y.isFinite()) liveState.stagePanY + panChange.y else liveState.stagePanY
                                viewModel.setStageTransform(
                                    zoom = safeZoom,
                                    panX = safePanX,
                                    panY = safePanY
                                )
                                event.changes.forEach { it.consume() }
                            } else if (pressed.size == 1 && !isMultiTouch) {
                                val change = pressed.first()
                                val deltaScreen = change.position - prevScreenPt
                                prevScreenPt = change.position
                                currentStagePt = toStage(change.position)
                                if (!didMoveBeyondTap && hypot(currentStagePt.x - downStartStagePt.x, currentStagePt.y - downStartStagePt.y) > 10f) {
                                    didMoveBeyondTap = true
                                }

                                when (tool) {
                                    ToolType.HAND -> {
                                        viewModel.setStageTransform(
                                            zoom = liveState.stageZoom,
                                            panX = liveState.stagePanX + deltaScreen.x,
                                            panY = liveState.stagePanY + deltaScreen.y
                                        )
                                    }
                                    ToolType.ZOOM -> {
                                        if (hypot(deltaScreen.x, deltaScreen.y) > 1.5f) {
                                            didDragZoom = true
                                        }
                                        val zoomFactor = (1f - deltaScreen.y * 0.005f).coerceIn(0.85f, 1.15f)
                                        viewModel.setStageTransform(
                                            zoom = liveState.stageZoom * zoomFactor,
                                            panX = liveState.stagePanX,
                                            panY = liveState.stagePanY
                                        )
                                    }
                                    ToolType.CAMERA -> {
                                        viewModel.updateCamera { cam ->
                                            cam.copy(
                                                panX = cam.panX - deltaScreen.x / liveScale,
                                                panY = cam.panY - deltaScreen.y / liveScale
                                            )
                                        }
                                    }
                                    ToolType.DRAW -> {
                                        if (currentStagePt.x.isFinite() && currentStagePt.y.isFinite()) {
                                            val last = draftPoints.lastOrNull()
                                            if (last == null || hypot(currentStagePt.x - last.x, currentStagePt.y - last.y) > 8f) {
                                                draftPoints.add(VectorPoint(currentStagePt.x, currentStagePt.y))
                                            }
                                        }
                                    }
                                    ToolType.SHAPES -> {
                                        if (currentStagePt.x.isFinite() && currentStagePt.y.isFinite()) {
                                            if (draftPoints.size <= 1) {
                                                draftPoints.add(VectorPoint(currentStagePt.x, currentStagePt.y))
                                            } else {
                                                draftPoints[draftPoints.lastIndex] = VectorPoint(currentStagePt.x, currentStagePt.y)
                                            }
                                        }
                                    }
                                    ToolType.ERASER -> {
                                        viewModel.eraseNearPoint(currentStagePt.x, currentStagePt.y)
                                    }
                                    ToolType.TRANSFORM_POINTS, ToolType.CURVATURE -> {
                                        viewModel.nudgeNearestPoint(
                                            currentStagePt.x,
                                            currentStagePt.y,
                                            deltaScreen.x / liveScale,
                                            deltaScreen.y / liveScale
                                        )
                                    }
                                    ToolType.SELECT -> {
                                        when (selectDragKind) {
                                            SelectDragKind.ALL_VECTORS -> {
                                                viewModel.moveAllVectors(
                                                    deltaScreen.x / liveScale,
                                                    deltaScreen.y / liveScale
                                                )
                                            }
                                            SelectDragKind.VECTOR_MOVE -> {
                                                if (tappedMultiPointKey == null || didMoveBeyondTap) {
                                                    if (!undoSnapshotTaken) {
                                                        viewModel.beginGestureSnapshot()
                                                        undoSnapshotTaken = true
                                                    }
                                                    viewModel.moveSelectedStrokeOrPoint(
                                                        deltaScreen.x / liveScale,
                                                        deltaScreen.y / liveScale
                                                    )
                                                }
                                            }
                                            SelectDragKind.BONE -> {
                                                val bId = draggingBoneId
                                                if (bId != null) {
                                                    val eb = liveEval.bones[bId]
                                                    if (eb != null) {
                                                        val newWorldAngle = Math.toDegrees(
                                                            atan2((currentStagePt.y - eb.worldStartY).toDouble(), (currentStagePt.x - eb.worldStartX).toDouble())
                                                        ).toFloat()
                                                        val parentOffset = eb.worldAngleDeg - eb.localAngleDeg
                                                        viewModel.rotateBone(bId, newWorldAngle - parentOffset)
                                                    }
                                                }
                                            }
                                            SelectDragKind.REF_MOVE -> {
                                                viewModel.moveReferenceImage(
                                                    deltaScreen.x / liveScale,
                                                    deltaScreen.y / liveScale
                                                )
                                            }
                                            SelectDragKind.REF_SCALE -> {
                                                if (liveRefBmp != null) {
                                                    val layout = computeRefLayout(liveRefBmp, liveState.scene, liveState)
                                                    val baseRadius = hypot(layout.baseW / 2f, layout.baseH / 2f).coerceAtLeast(10f)
                                                    val curRadius = hypot(currentStagePt.x - layout.centerX, currentStagePt.y - layout.centerY)
                                                    viewModel.setReferenceScale(curRadius / baseRadius)
                                                }
                                            }
                                            SelectDragKind.REF_ROTATE -> {
                                                if (liveRefBmp != null) {
                                                    val layout = computeRefLayout(liveRefBmp, liveState.scene, liveState)
                                                    val ang = Math.toDegrees(
                                                        atan2((currentStagePt.y - layout.centerY).toDouble(), (currentStagePt.x - layout.centerX).toDouble())
                                                    ).toFloat() + 90f
                                                    viewModel.setReferenceRotation(ang)
                                                }
                                            }
                                            SelectDragKind.IMAGE_MOVE -> {
                                                draggingImageLayerId?.let { imgId ->
                                                    viewModel.moveLayer(imgId, deltaScreen.x / liveScale, deltaScreen.y / liveScale)
                                                }
                                            }
                                            SelectDragKind.IMAGE_SCALE -> {
                                                val imgId = draggingImageLayerId
                                                val imgLayer = liveState.scene.layers.firstOrNull { it.id == imgId }
                                                if (imgLayer != null) {
                                                    val (dx, dy) = liveEval.layerOffsets[imgLayer.id] ?: (imgLayer.translateX to imgLayer.translateY)
                                                    val layout = computeImageLayerLayout(imgLayer, liveImages[imgLayer.id], liveState.scene, dx, dy)
                                                    val baseRadius = hypot(layout.baseW / 2f, layout.baseH / 2f).coerceAtLeast(10f)
                                                    val curRadius = hypot(currentStagePt.x - layout.centerX, currentStagePt.y - layout.centerY)
                                                    val uniform = (curRadius / baseRadius).coerceIn(0.15f, 4.0f)
                                                    viewModel.setImageLayerScaleLive(imgLayer.id, uniform, uniform)
                                                }
                                            }
                                            SelectDragKind.IMAGE_ROTATE -> {
                                                val imgId = draggingImageLayerId
                                                val imgLayer = liveState.scene.layers.firstOrNull { it.id == imgId }
                                                if (imgLayer != null) {
                                                    val (dx, dy) = liveEval.layerOffsets[imgLayer.id] ?: (imgLayer.translateX to imgLayer.translateY)
                                                    val layout = computeImageLayerLayout(imgLayer, liveImages[imgLayer.id], liveState.scene, dx, dy)
                                                    val ang = Math.toDegrees(
                                                        atan2((currentStagePt.y - layout.centerY).toDouble(), (currentStagePt.x - layout.centerX).toDouble())
                                                    ).toFloat() + 90f
                                                    viewModel.setImageLayerRotationLive(imgLayer.id, ang)
                                                }
                                            }
                                            SelectDragKind.MARQUEE -> {
                                                marqueeEnd = currentStagePt
                                            }
                                            SelectDragKind.NONE -> Unit
                                        }
                                    }
                                    ToolType.BONE -> {
                                        if (creatingBoneStart != null) {
                                            creatingBoneEnd = currentStagePt
                                        }
                                    }
                                    ToolType.BIND_POINTS -> {
                                        if (marqueeStart != null) {
                                            marqueeEnd = currentStagePt
                                        }
                                    }
                                    ToolType.SMART_BONE, ToolType.BONE_STRENGTH -> {
                                        val bId = draggingBoneId
                                        if (bId != null) {
                                            val eb = liveEval.bones[bId]
                                            if (eb != null) {
                                                val newWorldAngle = Math.toDegrees(
                                                    atan2((currentStagePt.y - eb.worldStartY).toDouble(), (currentStagePt.x - eb.worldStartX).toDouble())
                                                ).toFloat()
                                                val parentOffset = eb.worldAngleDeg - eb.localAngleDeg
                                                viewModel.rotateBone(bId, newWorldAngle - parentOffset)
                                            }
                                        }
                                    }
                                    ToolType.SMART_WARP -> {
                                        val cell = draggingMeshCell
                                        val selLayer = liveState.scene.layers.firstOrNull { it.id == liveState.selectedLayerId }
                                        if (cell != null && selLayer != null) {
                                            val existingOff = selLayer.meshOffsets.firstOrNull { it.row == cell.first && it.col == cell.second }
                                            val curDx = existingOff?.dx ?: 0f
                                            val curDy = existingOff?.dy ?: 0f
                                            viewModel.updateSmartWarpVertex(
                                                selLayer.id,
                                                cell.first,
                                                cell.second,
                                                (curDx + deltaScreen.x / liveScale).coerceIn(-160f, 160f),
                                                (curDy + deltaScreen.y / liveScale).coerceIn(-160f, 160f)
                                            )
                                        }
                                    }
                                    else -> Unit
                                }
                                change.consume()
                            }
                        } while (event.changes.any { it.pressed })

                        // Commit gesture on finger up
                        val upState = latestState
                        val upEval = latestEvaluated
                        if (!isMultiTouch) {
                            if (tool == ToolType.DRAW && draftPoints.size >= 2) {
                                viewModel.addVectorStroke(
                                    VectorStroke(
                                        id = UUID.randomUUID().toString(),
                                        shapeKind = ShapeKind.FREEHAND,
                                        points = draftPoints.toList(),
                                        strokeColorHex = upState.strokeColorHex,
                                        fillColorHex = upState.fillColorHex,
                                        fillSecondaryColorHex = upState.fillSecondaryColorHex,
                                        fillStyle = upState.activeFillStyle,
                                        strokeWidth = upState.strokeWidth,
                                        smoothness = upState.smoothness,
                                        lineCapRound = upState.lineCapRound,
                                        booleanOp = upState.activeBooleanOp,
                                        maskRole = upState.activeStrokeMaskRole,
                                        closed = upState.activeStrokeMaskRole != StrokeMaskRole.NORMAL
                                    )
                                )
                            } else if (tool == ToolType.SHAPES && draftPoints.size >= 2) {
                                val p0 = draftPoints.first()
                                val p1 = draftPoints.last()
                                val pts = if (upState.selectedShapeKind == ShapeKind.POLYGON) {
                                    listOf(
                                        VectorPoint(p0.x, p0.y),
                                        VectorPoint(p1.x, p0.y),
                                        VectorPoint(p1.x, p1.y),
                                        VectorPoint((p0.x + p1.x) / 2f, p1.y + 40f),
                                        VectorPoint(p0.x, p1.y)
                                    )
                                } else listOf(p0, p1)
                                viewModel.addVectorStroke(
                                    VectorStroke(
                                        id = UUID.randomUUID().toString(),
                                        shapeKind = upState.selectedShapeKind,
                                        points = pts,
                                        strokeColorHex = upState.strokeColorHex,
                                        fillColorHex = upState.fillColorHex,
                                        fillSecondaryColorHex = upState.fillSecondaryColorHex,
                                        fillStyle = upState.activeFillStyle,
                                        strokeWidth = upState.strokeWidth,
                                        smoothness = upState.smoothness,
                                        lineCapRound = upState.lineCapRound,
                                        booleanOp = upState.activeBooleanOp,
                                        maskRole = upState.activeStrokeMaskRole,
                                        closed = upState.selectedShapeKind != ShapeKind.LINE || upState.activeStrokeMaskRole != StrokeMaskRole.NORMAL
                                    )
                                )
                            } else if (tool == ToolType.BONE && creatingBoneStart != null && creatingBoneEnd != null) {
                                val s = creatingBoneStart!!
                                val e = creatingBoneEnd!!
                                if (hypot(e.x - s.x, e.y - s.y) > 10f) {
                                    viewModel.createBone(s, e)
                                } else {
                                    findNearestBone(upEval, s, maxDist = 90f)?.let { tappedBone ->
                                        viewModel.selectBone(tappedBone.bone.id)
                                    }
                                }
                            } else if (tool == ToolType.SELECT &&
                                tappedMultiPointKey != null &&
                                !didMoveBeyondTap &&
                                wasMultiPointAlreadySelected
                            ) {
                                viewModel.deselectPoint(tappedMultiPointKey!!.first, tappedMultiPointKey!!.second)
                            } else if (tool == ToolType.SELECT && selectDragKind == SelectDragKind.MARQUEE &&
                                marqueeStart != null && marqueeEnd != null
                            ) {
                                val s = marqueeStart!!
                                val e = marqueeEnd!!
                                val isMultiPt = upState.selectMode == SelectTargetMode.MULTI_POINT || upState.multiPointSelect
                                if (hypot(e.x - s.x, e.y - s.y) > 20f) {
                                    val minX = minOf(s.x, e.x)
                                    val minY = minOf(s.y, e.y)
                                    val maxX = maxOf(s.x, e.x)
                                    val maxY = maxOf(s.y, e.y)
                                    if (isMultiPt) {
                                        viewModel.selectPointsInMarquee(minX, minY, maxX, maxY, additive = true)
                                    } else if (upState.selectMode == SelectTargetMode.POINT) {
                                        viewModel.selectPointsInMarquee(minX, minY, maxX, maxY, additive = false)
                                    } else {
                                        viewModel.selectStrokesInMarquee(minX, minY, maxX, maxY)
                                    }
                                } else if (!isMultiPt) {
                                    viewModel.clearSelection()
                                }
                            } else if (tool == ToolType.BIND_POINTS && marqueeStart != null && marqueeEnd != null) {
                                val s = marqueeStart!!
                                val e = marqueeEnd!!
                                if (hypot(e.x - s.x, e.y - s.y) > 20f) {
                                    val minX = minOf(s.x, e.x)
                                    val minY = minOf(s.y, e.y)
                                    val maxX = maxOf(s.x, e.x)
                                    val maxY = maxOf(s.y, e.y)
                                    when (upState.bindPointsMode) {
                                        BindPointsMode.SELECT -> viewModel.selectPointsInMarquee(minX, minY, maxX, maxY)
                                        BindPointsMode.BIND -> viewModel.bindPointsInMarqueeToBone(minX, minY, maxX, maxY)
                                        BindPointsMode.UNBIND -> viewModel.unbindPointsInMarquee(minX, minY, maxX, maxY)
                                    }
                                }
                            } else if (tool == ToolType.ZOOM && !didDragZoom) {
                                viewModel.zoomBy(1.25f)
                            }
                        }

                        // Reset all gesture flags cleanly on pointer-up
                        isMultiTouch = false
                        selectDragKind = SelectDragKind.NONE
                        didDragZoom = false
                        tappedMultiPointKey = null
                        wasMultiPointAlreadySelected = false
                        didMoveBeyondTap = false
                        undoSnapshotTaken = false
                        marqueeStart = null
                        marqueeEnd = null
                        draftPoints.clear()
                        draggingBoneId = null
                        draggingImageLayerId = null
                        creatingBoneStart = null
                        creatingBoneEnd = null
                        draggingMeshCell = null
                    }
                }
        ) {
            // 1. Dark #141416 Workspace Background + Dotted Grid
            drawRect(color = StudioObsidian, size = size)
            if (state.gridEnabled) {
                val step = 36f
                var gx = rulerPx
                while (gx < size.width) {
                    var gy = rulerPx
                    while (gy < size.height) {
                        drawCircle(Color(0xFF2B2B33), radius = 1.4f, center = Offset(gx, gy))
                        gy += step
                    }
                    gx += step
                }
            }

            // 2. White 1920x1080 Stage with Shadow
            val safeTotalScale = if (totalScale.isFinite() && totalScale > 0f) totalScale else 0.1f
            val stageW = (scene.stageWidth * safeTotalScale).coerceAtLeast(1f)
            val stageH = (scene.stageHeight * safeTotalScale).coerceAtLeast(1f)
            val safeOriginX = if (stageOriginX.isFinite()) stageOriginX else 0f
            val safeOriginY = if (stageOriginY.isFinite()) stageOriginY else 0f
            drawRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(safeOriginX + 6f, safeOriginY + 8f),
                size = Size(stageW, stageH)
            )
            drawRect(
                color = Color.White,
                topLeft = Offset(safeOriginX, safeOriginY),
                size = Size(stageW, stageH)
            )

            // 3. Stage Content clipped inside stage bounds
            withTransform({
                clipRect(safeOriginX, safeOriginY, safeOriginX + stageW, safeOriginY + stageH)
                translate(safeOriginX, safeOriginY)
                scale(safeTotalScale, safeTotalScale, pivot = Offset.Zero)
                // Apply 3D Camera transform
                val cam = evaluated.camera
                translate(scene.stageWidth / 2f, scene.stageHeight / 2f)
                rotate(if (cam.rollDeg.isFinite()) cam.rollDeg else 0f, pivot = Offset.Zero)
                val orbitScaleX = cos(Math.toRadians(cam.orbitYaw.toDouble())).toFloat().coerceAtLeast(0.35f)
                val camZoom = if (cam.zoom.isFinite() && cam.zoom > 0.05f) cam.zoom else 1f
                scale(camZoom * orbitScaleX, camZoom, pivot = Offset.Zero)
                translate(-scene.stageWidth / 2f - cam.panX, -scene.stageHeight / 2f - cam.panY)
            }) {
                // Stage grid guides if enabled
                if (state.guidesEnabled) {
                    drawLine(
                        Color(0xFFE2E8F0),
                        Offset(scene.stageWidth / 2f, 0f),
                        Offset(scene.stageWidth / 2f, scene.stageHeight.toFloat()),
                        strokeWidth = 2f
                    )
                    drawLine(
                        Color(0xFFE2E8F0),
                        Offset(0f, scene.stageHeight / 2f),
                        Offset(scene.stageWidth.toFloat(), scene.stageHeight / 2f),
                        strokeWidth = 2f
                    )
                }

                // Offline Reference Picture for Tracing
                if (state.showReferenceImage && referenceBitmap != null) {
                    drawReferenceImageOnStage(
                        bitmap = referenceBitmap,
                        scene = scene,
                        state = state
                    )
                }

                // Onion Skin Ghosts (Prev = Blue, Next = Emerald)
                if (onionPrev != null) {
                    drawRigGhost(onionPrev, VectorCyan.copy(alpha = 0.25f))
                }
                if (onionNext != null) {
                    drawRigGhost(onionNext, CameraEmerald.copy(alpha = 0.25f))
                }

                // Render Layers & Masking Groups sorted by Z-Depth
                val showPointsForTool = state.activeTool == ToolType.TRANSFORM_POINTS ||
                    state.activeTool == ToolType.CURVATURE ||
                    state.activeTool == ToolType.ADD_POINT ||
                    state.activeTool == ToolType.SELECT ||
                    state.activeTool == ToolType.BIND_POINTS ||
                    state.activeTool == ToolType.BONE

                renderStageLayersAndGroups(
                    scene = scene,
                    state = state,
                    evaluated = evaluated,
                    decodedImages = decodedImages,
                    showPointsForTool = showPointsForTool,
                    textMeasurer = textMeasurer
                )

                // Selected Image Layer Adjustment Handles Overlay
                val selImgLayer = scene.layers.firstOrNull {
                    it.id == state.selectedLayerId && it.type == LayerType.IMAGE && it.visible
                }
                if (selImgLayer != null && (state.activeTool == ToolType.SELECT || draggingImageLayerId == selImgLayer.id)) {
                    val (idx, idy) = evaluated.layerOffsets[selImgLayer.id] ?: (selImgLayer.translateX to selImgLayer.translateY)
                    drawImageLayerSelectionHandles(
                        layer = selImgLayer,
                        bitmap = decodedImages[selImgLayer.id],
                        scene = scene,
                        dx = idx,
                        dy = idy
                    )
                }

                // Reference Picture Selection Handles Overlay
                if (state.showReferenceImage && state.referenceSelected && referenceBitmap != null) {
                    drawReferenceSelectionHandles(
                        bitmap = referenceBitmap,
                        scene = scene,
                        state = state
                    )
                }

                // Marquee Selection Box
                if (marqueeStart != null && marqueeEnd != null) {
                    val s = marqueeStart!!
                    val e = marqueeEnd!!
                    val left = minOf(s.x, e.x)
                    val top = minOf(s.y, e.y)
                    val boxW = abs(e.x - s.x)
                    val boxH = abs(e.y - s.y)
                    drawRect(
                        color = ProGold.copy(alpha = 0.14f),
                        topLeft = Offset(left, top),
                        size = Size(boxW, boxH)
                    )
                    drawRect(
                        color = ProGoldBright,
                        topLeft = Offset(left, top),
                        size = Size(boxW, boxH),
                        style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
                    )
                }

                // Draft live stroke (snapshot list avoids concurrent modification during pinch zoom)
                val draftSnapshot = draftPoints.toList()
                if (draftSnapshot.size >= 2) {
                    drawLiveDraftStroke(
                        points = draftSnapshot,
                        shapeKind = if (state.activeTool == ToolType.SHAPES) state.selectedShapeKind else ShapeKind.FREEHAND,
                        strokeColor = Color(state.strokeColorHex),
                        fillColor = Color(state.fillColorHex),
                        strokeWidth = state.strokeWidth
                    )
                }

                // Smart Warp 8x8 Grid Overlay
                val selLayer = scene.layers.firstOrNull { it.id == state.selectedLayerId }
                if (selLayer != null && (selLayer.smartWarpEnabled || state.activeTool == ToolType.SMART_WARP)) {
                    drawSmartWarpGrid(selLayer.meshOffsets)
                }

                // Physics Pin Point Indicator
                if (scene.physics.enabled && scene.physics.hasPin) {
                    drawCircle(PhysicsOrange, radius = 16f, center = Offset(scene.physics.pinX, scene.physics.pinY))
                    drawCircle(Color.White, radius = 6f, center = Offset(scene.physics.pinX, scene.physics.pinY))
                }

                // Articulated Moho Bone Overlay
                val showStrength = state.activeTool == ToolType.BONE_STRENGTH
                evaluated.bones.values.forEach { eb ->
                    val switchSb = scene.smartBones.firstOrNull {
                        it.boneId == eb.bone.id && it.switchTarget != BoneSwitchTarget.NONE
                    }
                    val switchLabel = switchSb?.let { evaluated.smartBoneSwitchStates[it.id] }
                    drawMohoBone(
                        eb = eb,
                        selected = eb.bone.id == state.selectedBoneId,
                        isSmartBone = scene.smartBones.any { it.boneId == eb.bone.id },
                        showStrength = showStrength,
                        switchSmartBone = switchSb,
                        switchStateLabel = switchLabel,
                        scene = scene,
                        textMeasurer = textMeasurer
                    )
                }

                // Creating new bone preview
                if (creatingBoneStart != null && creatingBoneEnd != null) {
                    val s = creatingBoneStart!!
                    val e = creatingBoneEnd!!
                    drawLine(
                        color = ProGoldBright,
                        start = s,
                        end = e,
                        strokeWidth = 7f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(ProGoldBright, radius = 10f, center = s)
                    drawCircle(Color.White, radius = 5f, center = e)
                }

                // Broadcast Safe Area Overlay (Title/Action Safe)
                if (state.safeAreaEnabled) {
                    drawRect(
                        color = CameraEmerald.copy(alpha = 0.75f),
                        topLeft = Offset(scene.stageWidth * 0.05f, scene.stageHeight * 0.05f),
                        size = Size(scene.stageWidth * 0.90f, scene.stageHeight * 0.90f),
                        style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
                    )
                    drawRect(
                        color = ProGold.copy(alpha = 0.75f),
                        topLeft = Offset(scene.stageWidth * 0.10f, scene.stageHeight * 0.10f),
                        size = Size(scene.stageWidth * 0.80f, scene.stageHeight * 0.80f),
                        style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
                    )
                }
            }

            // Stage Frame Border
            drawRect(
                color = ProGold.copy(alpha = 0.55f),
                topLeft = Offset(safeOriginX, safeOriginY),
                size = Size(stageW, stageH),
                style = Stroke(width = 1.5f)
            )

            // 4. Top + Left Pixel Rulers (Moho Style)
            drawRect(color = StudioPanelDark, topLeft = Offset.Zero, size = Size(size.width, rulerPx))
            drawRect(color = StudioPanelDark, topLeft = Offset.Zero, size = Size(rulerPx, size.height))
            drawLine(StudioBorderSubtle, Offset(0f, rulerPx), Offset(size.width, rulerPx), 1f)
            drawLine(StudioBorderSubtle, Offset(rulerPx, 0f), Offset(rulerPx, size.height), 1f)

            for (px in 0..1920 step 240) {
                val sx = safeOriginX + px * safeTotalScale
                if (sx.isFinite() && sx >= rulerPx && sx <= size.width) {
                    drawLine(TextSecondary, Offset(sx, rulerPx - 8f), Offset(sx, rulerPx), 1f)
                    val measured = textMeasurer.measure(
                        text = "$px",
                        style = TextStyle(color = TextSecondary, fontSize = 8.sp, fontFamily = MonoFontFamily)
                    )
                    if (sx + 2f + measured.size.width <= size.width) {
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(sx + 2f, 4f)
                        )
                    }
                }
            }
            for (py in 0..1080 step 270) {
                val sy = safeOriginY + py * safeTotalScale
                if (sy.isFinite() && sy >= rulerPx && sy <= size.height) {
                    drawLine(TextSecondary, Offset(rulerPx - 8f, sy), Offset(rulerPx, sy), 1f)
                }
            }
        }

        // Top-Left Stage Pill Controls (Zoom -, Zoom %, Zoom +, Grid, Onion, Guides, Sel All, Ref Pic)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 32.dp, top = 32.dp, end = 8.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CanvasOverlayChip(
                label = "-",
                active = false,
                testTag = "zoom_out_button"
            ) {
                viewModel.zoomBy(0.8f)
            }
            CanvasOverlayChip(
                label = "Zoom ${(state.stageZoom * 100).toInt()}%",
                active = state.stageZoom != 1f,
                testTag = "zoom_reset_button"
            ) {
                viewModel.resetStageView()
            }
            CanvasOverlayChip(
                label = "+",
                active = false,
                testTag = "zoom_in_button"
            ) {
                viewModel.zoomBy(1.25f)
            }
            CanvasOverlayChip(
                label = "Grid ${if (state.gridEnabled) "ON" else "OFF"}",
                active = state.gridEnabled,
                testTag = "grid_toggle_button"
            ) {
                viewModel.toggleGrid()
            }
            CanvasOverlayChip(
                label = "Onion ${if (state.onionSkinEnabled) "ON" else "OFF"}",
                active = state.onionSkinEnabled,
                testTag = "onion_toggle_button"
            ) {
                viewModel.toggleOnionSkin()
            }
            CanvasOverlayChip(
                label = "Guides",
                active = state.guidesEnabled,
                testTag = "guides_toggle_button"
            ) {
                viewModel.toggleGuides()
            }
            CanvasOverlayChip(
                label = if (state.selectAllActive) "All Selected" else "Sel All",
                active = state.selectAllActive,
                testTag = "canvas_select_all_button"
            ) {
                viewModel.toggleSelectAll()
            }
            CanvasOverlayChip(
                label = if (state.referenceImageUri != null) "Change Ref" else "Ref Pic",
                active = state.referenceImageUri != null && state.showReferenceImage,
                testTag = "ref_pic_button"
            ) {
                refPicLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }

        // Bottom-Left Reference Picture Selection & Adjustment HUD (when loaded)
        if (state.referenceImageUri != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 32.dp, bottom = 8.dp, end = 140.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CanvasOverlayChip(
                    label = if (state.referenceSelected) "Ref Selected" else "Select Ref",
                    active = state.referenceSelected,
                    testTag = "ref_pic_select_button"
                ) {
                    viewModel.selectReferenceImage(!state.referenceSelected)
                }
                CanvasOverlayChip(
                    label = if (state.showReferenceImage) "Ref ON" else "Ref OFF",
                    active = state.showReferenceImage,
                    testTag = "ref_pic_toggle_button"
                ) {
                    viewModel.toggleReferenceImage()
                }
                if (state.referenceSelected) {
                    CanvasOverlayChip(
                        label = "Size -",
                        active = false,
                        testTag = "ref_pic_scale_down_button"
                    ) {
                        viewModel.scaleReferenceImage(0.85f)
                    }
                    CanvasOverlayChip(
                        label = "${(state.referenceScale * 100).toInt()}%",
                        active = true,
                        testTag = "ref_pic_scale_label"
                    ) {
                        viewModel.setReferenceScale(1f)
                    }
                    CanvasOverlayChip(
                        label = "Size +",
                        active = false,
                        testTag = "ref_pic_scale_up_button"
                    ) {
                        viewModel.scaleReferenceImage(1.15f)
                    }
                    CanvasOverlayChip(
                        label = "Rot -15°",
                        active = false,
                        testTag = "ref_pic_rot_left_button"
                    ) {
                        viewModel.rotateReferenceImage(-15f)
                    }
                    CanvasOverlayChip(
                        label = "Rot +15°",
                        active = false,
                        testTag = "ref_pic_rot_right_button"
                    ) {
                        viewModel.rotateReferenceImage(15f)
                    }
                    Surface(
                        color = StudioPanelElevated.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(6.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ProGold),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Alpha ${(state.referenceOpacity * 100).toInt()}%",
                                fontSize = 12.sp,
                                color = ProGoldBright
                            )
                            Slider(
                                value = state.referenceOpacity,
                                onValueChange = { viewModel.setReferenceOpacity(it) },
                                valueRange = 0.08f..1.0f,
                                modifier = Modifier
                                    .width(96.dp)
                                    .testTag("ref_pic_opacity_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = ProGold,
                                    activeTrackColor = ProGold
                                )
                            )
                        }
                    }
                    CanvasOverlayChip(
                        label = "Reset Ref",
                        active = false,
                        testTag = "ref_pic_reset_button"
                    ) {
                        viewModel.resetReferenceTransform()
                    }
                } else {
                    CanvasOverlayChip(
                        label = "Alpha ${(state.referenceOpacity * 100).toInt()}%",
                        active = true,
                        testTag = "ref_pic_opacity_button"
                    ) {
                        viewModel.cycleReferenceOpacity()
                    }
                }
                CanvasOverlayChip(
                    label = "Clear Ref",
                    active = false,
                    testTag = "ref_pic_clear_button"
                ) {
                    viewModel.clearReferenceImage()
                }
            }
        }

        // Bottom-Right Stage HUD (Camera & Safe Area)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CanvasOverlayChip(
                label = "Cam ${(evaluated.camera.zoom * 100).toInt()}%",
                active = evaluated.camera.zoom != 1f,
                testTag = "camera_hud_button"
            ) {
                viewModel.selectTool(ToolType.CAMERA)
            }
            CanvasOverlayChip(
                label = "Safe Area",
                active = state.safeAreaEnabled,
                testTag = "safe_area_button"
            ) {
                viewModel.toggleSafeArea()
            }
        }
    }
}

private fun computeRefLayout(
    bitmap: ImageBitmap,
    scene: StudioScene,
    state: StudioUiState
): RefImageLayout {
    val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
    val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)
    val fit = minOf(scene.stageWidth / bmpW, scene.stageHeight / bmpH)
    val baseW = bmpW * fit
    val baseH = bmpH * fit
    return RefImageLayout(
        centerX = scene.stageWidth / 2f + state.referenceOffsetX,
        centerY = scene.stageHeight / 2f + state.referenceOffsetY,
        baseW = baseW,
        baseH = baseH,
        scaledW = baseW * state.referenceScale,
        scaledH = baseH * state.referenceScale
    )
}

private fun hitTestReferencePicture(
    stagePt: Offset,
    bitmap: ImageBitmap,
    state: StudioUiState
): SelectDragKind {
    val layout = computeRefLayout(bitmap, state.scene, state)
    val dx = stagePt.x - layout.centerX
    val dy = stagePt.y - layout.centerY
    val rad = Math.toRadians(-state.referenceRotationDeg.toDouble())
    val localX = (dx * cos(rad) - dy * sin(rad)).toFloat()
    val localY = (dx * sin(rad) + dy * cos(rad)).toFloat()
    val halfW = layout.scaledW / 2f
    val halfH = layout.scaledH / 2f

    // 1. Top rotation handle
    if (hypot(localX, localY - (-halfH - 72f)) < 68f) {
        return SelectDragKind.REF_ROTATE
    }
    // 2. Corner scale handles
    val corners = listOf(
        Offset(-halfW, -halfH),
        Offset(halfW, -halfH),
        Offset(halfW, halfH),
        Offset(-halfW, halfH)
    )
    if (corners.any { c -> hypot(localX - c.x, localY - c.y) < 68f }) {
        return SelectDragKind.REF_SCALE
    }
    // 3. Inside reference bounds -> drag/move
    if (abs(localX) <= halfW + 20f && abs(localY) <= halfH + 20f) {
        return SelectDragKind.REF_MOVE
    }
    return SelectDragKind.NONE
}

private fun computeImageLayerLayout(
    layer: StudioLayer,
    bitmap: ImageBitmap?,
    scene: StudioScene,
    dx: Float,
    dy: Float
): RefImageLayout {
    val bmpW = (bitmap?.width ?: 640).toFloat().coerceAtLeast(1f)
    val bmpH = (bitmap?.height ?: 640).toFloat().coerceAtLeast(1f)
    val fit = minOf(820f / bmpW, 640f / bmpH)
    val baseW = bmpW * fit
    val baseH = bmpH * fit
    return RefImageLayout(
        centerX = scene.stageWidth / 2f + dx,
        centerY = scene.stageHeight / 2f + dy,
        baseW = baseW,
        baseH = baseH,
        scaledW = baseW * layer.imageScaleX,
        scaledH = baseH * layer.imageScaleY
    )
}

private fun hitTestImageLayer(
    stagePt: Offset,
    layer: StudioLayer,
    bitmap: ImageBitmap?,
    scene: StudioScene,
    dx: Float,
    dy: Float
): SelectDragKind {
    val layout = computeImageLayerLayout(layer, bitmap, scene, dx, dy)
    val offX = stagePt.x - layout.centerX
    val offY = stagePt.y - layout.centerY
    val rad = Math.toRadians(-layer.imageRotationDeg.toDouble())
    val localX = (offX * cos(rad) - offY * sin(rad)).toFloat()
    val localY = (offX * sin(rad) + offY * cos(rad)).toFloat()
    val halfW = layout.scaledW / 2f
    val halfH = layout.scaledH / 2f

    if (hypot(localX, localY - (-halfH - 72f)) < 68f) {
        return SelectDragKind.IMAGE_ROTATE
    }
    val corners = listOf(
        Offset(-halfW, -halfH),
        Offset(halfW, -halfH),
        Offset(halfW, halfH),
        Offset(-halfW, halfH)
    )
    if (corners.any { c -> hypot(localX - c.x, localY - c.y) < 68f }) {
        return SelectDragKind.IMAGE_SCALE
    }
    if (abs(localX) <= halfW + 24f && abs(localY) <= halfH + 24f) {
        return SelectDragKind.IMAGE_MOVE
    }
    return SelectDragKind.NONE
}

private fun findTopmostImageLayerHit(
    stagePt: Offset,
    scene: StudioScene,
    eval: EvaluatedScene,
    decodedImages: Map<String, ImageBitmap>
): Pair<StudioLayer, SelectDragKind>? {
    val imageLayers = scene.layers
        .filter { it.type == LayerType.IMAGE && it.visible && !it.locked }
        .sortedByDescending { it.zDepth }
    for (layer in imageLayers) {
        val (dx, dy) = eval.layerOffsets[layer.id] ?: (layer.translateX to layer.translateY)
        val hit = hitTestImageLayer(stagePt, layer, decodedImages[layer.id], scene, dx, dy)
        if (hit != SelectDragKind.NONE) return layer to hit
    }
    return null
}

private fun decodeOfflineImageBitmap(context: Context, uriStr: String): ImageBitmap? {
    return try {
        val uri = Uri.parse(uriStr)
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        var sampleSize = 1
        val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        while (maxSide / sampleSize > 1920) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)?.asImageBitmap()
        }
    } catch (_: Exception) {
        null
    }
}

private fun findNearestBone(
    eval: EvaluatedScene,
    pt: Offset,
    maxDist: Float
): EvaluatedBone? {
    return eval.bones.values
        .map { eb ->
            val d = if (eb.bone.isPin) {
                hypot(eb.worldStartX - pt.x, eb.worldStartY - pt.y)
            } else {
                distanceToSegment(pt.x, pt.y, eb.worldStartX, eb.worldStartY, eb.worldEndX, eb.worldEndY)
            }
            eb to d
        }
        .minByOrNull { it.second }
        ?.takeIf { it.second < maxDist }
        ?.first
}

private fun distanceToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val dx = x2 - x1
    val dy = y2 - y1
    val lenSq = dx * dx + dy * dy
    if (lenSq < 0.0001f) return hypot(px - x1, py - y1)
    val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
}

@Composable
private fun CanvasOverlayChip(
    label: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) StudioPanelElevated.copy(alpha = 0.92f) else StudioPanelDark.copy(alpha = 0.84f),
        shape = RoundedCornerShape(6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) ProGold else StudioBorderSubtle),
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = if (active) ProGold else TextPrimary
            )
        }
    }
}

private fun DrawScope.drawReferenceImageOnStage(
    bitmap: ImageBitmap,
    scene: StudioScene,
    state: StudioUiState
) {
    val layout = computeRefLayout(bitmap, scene, state)
    val drawW = layout.scaledW.roundToInt().coerceAtLeast(1)
    val drawH = layout.scaledH.roundToInt().coerceAtLeast(1)
    withTransform({
        translate(layout.centerX, layout.centerY)
        rotate(state.referenceRotationDeg, pivot = Offset.Zero)
        translate(-layout.scaledW / 2f, -layout.scaledH / 2f)
    }) {
        drawImage(
            image = bitmap,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(drawW, drawH),
            alpha = state.referenceOpacity.coerceIn(0.08f, 1f)
        )
    }
}

private fun DrawScope.drawReferenceSelectionHandles(
    bitmap: ImageBitmap,
    scene: StudioScene,
    state: StudioUiState
) {
    val layout = computeRefLayout(bitmap, scene, state)
    val halfW = layout.scaledW / 2f
    val halfH = layout.scaledH / 2f
    withTransform({
        translate(layout.centerX, layout.centerY)
        rotate(state.referenceRotationDeg, pivot = Offset.Zero)
    }) {
        drawRect(
            color = ProGoldBright,
            topLeft = Offset(-halfW, -halfH),
            size = Size(layout.scaledW, layout.scaledH),
            style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
        )
        // Top rotation stem & knob
        drawLine(ProGoldBright, Offset(0f, -halfH), Offset(0f, -halfH - 72f), strokeWidth = 4f)
        drawCircle(ProGoldBright, radius = 18f, center = Offset(0f, -halfH - 72f))
        drawCircle(Color.White, radius = 8f, center = Offset(0f, -halfH - 72f))

        // 4 Corner scale handles
        listOf(
            Offset(-halfW, -halfH),
            Offset(halfW, -halfH),
            Offset(halfW, halfH),
            Offset(-halfW, halfH)
        ).forEach { corner ->
            drawCircle(ProGoldBright, radius = 18f, center = corner)
            drawCircle(Color.White, radius = 8f, center = corner)
        }
    }
}

private fun DrawScope.drawRigGhost(eval: EvaluatedScene, tint: Color) {
    eval.bones.values.forEach { eb ->
        drawLine(
            color = tint,
            start = Offset(eb.worldStartX, eb.worldStartY),
            end = Offset(eb.worldEndX, eb.worldEndY),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.renderStageLayersAndGroups(
    scene: StudioScene,
    state: StudioUiState,
    evaluated: EvaluatedScene,
    decodedImages: Map<String, ImageBitmap>,
    showPointsForTool: Boolean,
    textMeasurer: TextMeasurer
) {
    val groupsById = scene.layers.filter { it.type == LayerType.GROUP }.associateBy { it.id }
    val childrenByGroup = scene.layers
        .filter { it.parentGroupId != null && it.parentGroupId in groupsById && it.type != LayerType.GROUP && it.type != LayerType.BONE }
        .groupBy { it.parentGroupId!! }
        .mapValues { (_, list) -> list.sortedBy { it.zDepth } }

    val topLevelNodes = scene.layers
        .filter { it.type != LayerType.BONE && (it.type == LayerType.GROUP || it.parentGroupId == null || it.parentGroupId !in groupsById) }
        .sortedBy { it.zDepth }

    val maskBounds = Rect(-400f, -400f, scene.stageWidth + 400f, scene.stageHeight + 400f)
    val hasVisibleEyeSwitch = scene.layers.any {
        it.visible && it.type == LayerType.SWITCH && it.name.contains("eye", ignoreCase = true)
    }

    fun drawChildLayer(
        layer: StudioLayer,
        groupOpacityMultiplier: Float,
        forceOpaqueMask: Boolean,
        asMaskGeometry: Boolean,
        wireframesOnly: Boolean
    ) {
        if (!layer.visible) return
        val (dx, dy) = evaluated.layerOffsets[layer.id] ?: (0f to 0f)
        val rawAlpha = evaluated.layerOpacities[layer.id] ?: layer.opacity
        val effectiveAlpha = if (forceOpaqueMask) 1f else (rawAlpha * groupOpacityMultiplier).coerceIn(0f, 1f)
        val boundBone = scene.bones.firstOrNull { it.boundLayerId == layer.id }?.let { evaluated.bones[it.id] }
            ?: if (layer.type == LayerType.SWITCH && (layer.name.contains("mouth", true) || layer.name.contains("eye", true))) {
                evaluated.bones["bone_head"] ?: evaluated.bones.values.firstOrNull { it.bone.name.contains("head", true) }
            } else null

        withTransform({
            translate(dx, dy)
            if (boundBone != null && layer.type != LayerType.VECTOR) {
                val deltaAngle = boundBone.worldAngleDeg - boundBone.bone.angleDeg
                rotate(deltaAngle, pivot = Offset(boundBone.worldStartX, boundBone.worldStartY))
            }
        }) {
            if (wireframesOnly) {
                if (layer.type == LayerType.VECTOR) {
                    drawComposeVectorMaskWireframes(
                        layer = layer,
                        showControlPoints = showPointsForTool || state.guidesEnabled || layer.id == state.selectedLayerId,
                        selectAll = state.selectAllActive,
                        selectedStrokeId = if (layer.id == state.selectedLayerId) state.selectedStrokeId else null,
                        selectedStrokeIds = state.selectedStrokeIds,
                        selectedPointIndex = if (layer.id == state.selectedLayerId) state.selectedPointIndex else null,
                        selectedPoints = state.selectedPoints,
                        selectedBoneId = state.selectedBoneId,
                        evaluatedBones = evaluated.bones,
                        layerBoundBone = boundBone,
                        roleHint = layer.maskRole
                    )
                }
                return@withTransform
            }

            when (layer.type) {
                LayerType.VECTOR -> drawComposeVectorLayer(
                    layer = layer,
                    alpha = effectiveAlpha,
                    showControlPoints = showPointsForTool,
                    showGuides = state.guidesEnabled,
                    selectAll = state.selectAllActive,
                    selectedStrokeId = if (layer.id == state.selectedLayerId) state.selectedStrokeId else null,
                    selectedStrokeIds = state.selectedStrokeIds,
                    selectedPointIndex = if (layer.id == state.selectedLayerId) state.selectedPointIndex else null,
                    selectedPoints = state.selectedPoints,
                    selectedBoneId = state.selectedBoneId,
                    evaluatedBones = evaluated.bones,
                    layerBoundBone = boundBone,
                    textMeasurer = textMeasurer,
                    asMaskGeometry = asMaskGeometry,
                    maskBounds = maskBounds,
                    skipStaticEyes = hasVisibleEyeSwitch,
                    headTurnFactor = evaluated.headTurnFactor
                )
                LayerType.IMAGE -> drawComposeImageLayer(layer, decodedImages[layer.id], scene, effectiveAlpha)
                LayerType.SWITCH -> drawComposeSwitchLayer(
                    layer = layer,
                    activeOption = evaluated.activeSwitches[layer.id] ?: layer.activeSwitchOption,
                    alpha = effectiveAlpha,
                    headTurnFactor = evaluated.headTurnFactor
                )
                LayerType.PARTICLE -> {
                    evaluated.particlesByLayer[layer.id].orEmpty().forEach { p ->
                        val c = Color(p.colorHex).copy(alpha = (p.alpha * effectiveAlpha).coerceIn(0f, 1f))
                        if (layer.particleConfig.preset == com.example.model.ParticlePreset.CONFETTI) {
                            rotate(p.rotationDeg, pivot = Offset(p.x, p.y)) {
                                drawRect(c, topLeft = Offset(p.x - p.radius, p.y - p.radius * 0.5f), size = Size(p.radius * 2f, p.radius))
                            }
                        } else {
                            drawCircle(c, radius = p.radius, center = Offset(p.x, p.y))
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    topLevelNodes.forEach { node ->
        if (!node.visible) return@forEach
        if (node.type != LayerType.GROUP) {
            drawChildLayer(
                layer = node,
                groupOpacityMultiplier = 1f,
                forceOpaqueMask = false,
                asMaskGeometry = false,
                wireframesOnly = false
            )
            return@forEach
        }

        val children = childrenByGroup[node.id].orEmpty().filter { it.visible }
        val (gdx, gdy) = evaluated.layerOffsets[node.id] ?: (node.translateX to node.translateY)
        val groupAlpha = (evaluated.layerOpacities[node.id] ?: node.opacity).coerceIn(0f, 1f)

        withTransform({
            translate(gdx, gdy)
        }) {
            when (node.groupMaskMode) {
                GroupMaskMode.NONE -> {
                    children.forEach { child ->
                        drawChildLayer(child, groupAlpha, forceOpaqueMask = false, asMaskGeometry = false, wireframesOnly = false)
                    }
                }
                GroupMaskMode.HIDE_ALL -> {
                    val normalChildren = children.filter { it.maskRole == LayerMaskRole.NORMAL }
                    val addMaskChildren = children.filter { it.maskRole == LayerMaskRole.ADD_TO_MASK }
                    val subMaskChildren = children.filter { it.maskRole == LayerMaskRole.SUBTRACT_FROM_MASK }
                    val ignoreChildren = children.filter { it.maskRole == LayerMaskRole.IGNORE_MASK }

                    drawIntoCanvas { canvas ->
                        val outerPaint = Paint().apply { alpha = groupAlpha }
                        canvas.saveLayer(maskBounds, outerPaint)
                        normalChildren.forEach { child ->
                            drawChildLayer(child, 1f, forceOpaqueMask = false, asMaskGeometry = false, wireframesOnly = false)
                        }
                        if (addMaskChildren.isNotEmpty() || subMaskChildren.isNotEmpty()) {
                            val maskPaint = Paint().apply { blendMode = BlendMode.DstIn }
                            canvas.saveLayer(maskBounds, maskPaint)
                            addMaskChildren.forEach { child ->
                                drawChildLayer(child, 1f, forceOpaqueMask = true, asMaskGeometry = true, wireframesOnly = false)
                            }
                            if (subMaskChildren.isNotEmpty()) {
                                val cutPaint = Paint().apply { blendMode = BlendMode.DstOut }
                                canvas.saveLayer(maskBounds, cutPaint)
                                subMaskChildren.forEach { child ->
                                    drawChildLayer(child, 1f, forceOpaqueMask = true, asMaskGeometry = true, wireframesOnly = false)
                                }
                                canvas.restore()
                            }
                            canvas.restore()
                        }
                        canvas.restore()
                    }
                    ignoreChildren.forEach { child ->
                        drawChildLayer(child, groupAlpha, forceOpaqueMask = false, asMaskGeometry = false, wireframesOnly = false)
                    }
                    (addMaskChildren + subMaskChildren).forEach { maskChild ->
                        drawChildLayer(maskChild, 1f, forceOpaqueMask = false, asMaskGeometry = false, wireframesOnly = true)
                    }
                }
                GroupMaskMode.REVEAL_ALL -> {
                    val revealedChildren = children.filter { it.maskRole == LayerMaskRole.NORMAL || it.maskRole == LayerMaskRole.ADD_TO_MASK }
                    val subMaskChildren = children.filter { it.maskRole == LayerMaskRole.SUBTRACT_FROM_MASK }
                    val ignoreChildren = children.filter { it.maskRole == LayerMaskRole.IGNORE_MASK }

                    drawIntoCanvas { canvas ->
                        val outerPaint = Paint().apply { alpha = groupAlpha }
                        canvas.saveLayer(maskBounds, outerPaint)
                        revealedChildren.forEach { child ->
                            drawChildLayer(child, 1f, forceOpaqueMask = false, asMaskGeometry = false, wireframesOnly = false)
                        }
                        if (subMaskChildren.isNotEmpty()) {
                            val cutPaint = Paint().apply { blendMode = BlendMode.DstOut }
                            canvas.saveLayer(maskBounds, cutPaint)
                            subMaskChildren.forEach { child ->
                                drawChildLayer(child, 1f, forceOpaqueMask = true, asMaskGeometry = true, wireframesOnly = false)
                            }
                            canvas.restore()
                        }
                        canvas.restore()
                    }
                    ignoreChildren.forEach { child ->
                        drawChildLayer(child, groupAlpha, forceOpaqueMask = false, asMaskGeometry = false, wireframesOnly = false)
                    }
                    subMaskChildren.forEach { maskChild ->
                        drawChildLayer(maskChild, 1f, forceOpaqueMask = false, asMaskGeometry = false, wireframesOnly = true)
                    }
                }
            }
        }
    }
}

private fun buildComposeStrokePath(
    stroke: VectorStroke,
    warpPt: (VectorPoint) -> Offset
): Path {
    val path = Path()
    when (stroke.shapeKind) {
        ShapeKind.RECT -> if (stroke.points.size >= 2) {
            val p0 = warpPt(stroke.points.first())
            val p1 = warpPt(stroke.points.last())
            path.addRect(Rect(minOf(p0.x, p1.x), minOf(p0.y, p1.y), maxOf(p0.x, p1.x), maxOf(p0.y, p1.y)))
        }
        ShapeKind.ELLIPSE -> if (stroke.points.size >= 2) {
            val p0 = warpPt(stroke.points.first())
            val p1 = warpPt(stroke.points.last())
            path.addOval(Rect(minOf(p0.x, p1.x), minOf(p0.y, p1.y), maxOf(p0.x, p1.x), maxOf(p0.y, p1.y)))
        }
        ShapeKind.STAR -> if (stroke.points.size >= 2) {
            val c = warpPt(stroke.points.first())
            val edge = warpPt(stroke.points.last())
            val r = hypot(edge.x - c.x, edge.y - c.y).coerceAtLeast(24f)
            for (i in 0 until 10) {
                val rad = if (i % 2 == 0) r else r * 0.45f
                val ang = Math.toRadians(i * 36.0 - 90.0)
                val px = c.x + (cos(ang) * rad).toFloat()
                val py = c.y + (sin(ang) * rad).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
        }
        else -> {
            val first = warpPt(stroke.points.first())
            path.moveTo(first.x, first.y)
            for (i in 1 until stroke.points.size) {
                val pt = warpPt(stroke.points[i])
                path.lineTo(pt.x, pt.y)
            }
            if (stroke.closed) path.close()
        }
    }
    return path
}

private fun DrawScope.drawVectorWarpResolver(
    layer: StudioLayer,
    evaluatedBones: Map<String, EvaluatedBone>,
    layerBoundBone: EvaluatedBone?
): (VectorPoint) -> Offset {
    val meshMap = if (layer.smartWarpEnabled) {
        layer.meshOffsets.associateBy { it.row to it.col }
    } else emptyMap()
    return { pt ->
        val (rx, ry) = SceneEvaluator.resolveVectorPoint(pt, evaluatedBones, layerBoundBone)
        if (meshMap.isEmpty()) Offset(rx, ry)
        else {
            val col = ((rx - 460f) / (1000f / 8f)).toInt().coerceIn(0, 8)
            val row = ((ry - 180f) / (720f / 8f)).toInt().coerceIn(0, 8)
            val off = meshMap[row to col]
            Offset(rx + (off?.dx ?: 0f), ry + (off?.dy ?: 0f))
        }
    }
}

private fun DrawScope.drawComposeVectorMaskWireframes(
    layer: StudioLayer,
    showControlPoints: Boolean,
    selectAll: Boolean,
    selectedStrokeId: String?,
    selectedStrokeIds: Set<String>,
    selectedPointIndex: Int?,
    selectedPoints: Set<Pair<String, Int>>,
    selectedBoneId: String?,
    evaluatedBones: Map<String, EvaluatedBone>,
    layerBoundBone: EvaluatedBone?,
    roleHint: LayerMaskRole
) {
    val warpPt = drawVectorWarpResolver(layer, evaluatedBones, layerBoundBone)
    val wireColor = if (roleHint == LayerMaskRole.SUBTRACT_FROM_MASK) PhysicsOrange else SmartBoneViolet
    layer.strokes.forEach { stroke ->
        if (stroke.points.isEmpty() || stroke.shapeKind == ShapeKind.TEXT) return@forEach
        val isStrokeSelected = selectAll || stroke.id == selectedStrokeId || stroke.id in selectedStrokeIds
        if (stroke.points.size >= 2) {
            val path = buildComposeStrokePath(stroke, warpPt)
            drawPath(
                path = path,
                color = if (isStrokeSelected) ProGoldBright else wireColor.copy(alpha = 0.85f),
                style = Stroke(
                    width = if (isStrokeSelected) 5f else 3.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f))
                )
            )
        }
        if (showControlPoints || isStrokeSelected) {
            stroke.points.forEachIndexed { idx, pt ->
                val wp = warpPt(pt)
                val isPtSelected = selectAll ||
                    (stroke.id to idx) in selectedPoints ||
                    (stroke.id == selectedStrokeId && selectedPointIndex == idx)
                val isBoundToSel = pt.boundBoneId != null && pt.boundBoneId == selectedBoneId
                if (pt.boundBoneId != null) {
                    drawCircle(
                        color = if (isBoundToSel) BoneRuby else BoneRuby.copy(alpha = 0.65f),
                        radius = if (isBoundToSel) 17f else 13f,
                        center = wp,
                        style = Stroke(width = 3.5f)
                    )
                }
                if (isPtSelected) {
                    drawCircle(
                        color = ProGoldBright,
                        radius = 20f,
                        center = wp,
                        style = Stroke(width = 3.5f)
                    )
                }
                drawCircle(
                    color = if (isPtSelected) ProGoldBright else if (isStrokeSelected) ProGold else wireColor,
                    radius = if (isPtSelected) 13f else 9f,
                    center = wp
                )
                drawCircle(Color.White, radius = if (isPtSelected) 5.5f else 4f, center = wp)
            }
        }
    }
}

private fun DrawScope.drawComposeVectorLayer(
    layer: StudioLayer,
    alpha: Float,
    showControlPoints: Boolean,
    showGuides: Boolean,
    selectAll: Boolean,
    selectedStrokeId: String?,
    selectedStrokeIds: Set<String>,
    selectedPointIndex: Int?,
    selectedPoints: Set<Pair<String, Int>>,
    selectedBoneId: String?,
    evaluatedBones: Map<String, EvaluatedBone>,
    layerBoundBone: EvaluatedBone?,
    textMeasurer: TextMeasurer,
    asMaskGeometry: Boolean = false,
    maskBounds: Rect = Rect(-400f, -400f, 2320f, 1480f),
    skipStaticEyes: Boolean = false,
    headTurnFactor: Float = 0f
) {
    val baseWarpPt = drawVectorWarpResolver(layer, evaluatedBones, layerBoundBone)
    val clampedTurn = headTurnFactor.coerceIn(-1f, 1f)

    fun headTurnStrokeResolver(stroke: VectorStroke): (VectorPoint) -> Offset {
        if (abs(clampedTurn) < 0.01f) return baseWarpPt
        val dxTurn = when (stroke.id) {
            "st_eye_l", "st_eye_r", "st_cheek_l", "st_cheek_r" -> clampedTurn * 42f
            "st_nose" -> clampedTurn * 54f
            "st_hair" -> clampedTurn * 14f
            "st_ear_l", "st_ear_r" -> -clampedTurn * 10f
            else -> 0f
        }
        if (dxTurn == 0f) return baseWarpPt
        return { pt ->
            val p = baseWarpPt(pt)
            Offset(p.x + dxTurn, p.y)
        }
    }

    fun drawStrokeNormal(stroke: VectorStroke, drawEditorHandles: Boolean) {
        if (stroke.points.isEmpty()) return
        if (skipStaticEyes && (stroke.id == "st_eye_l" || stroke.id == "st_eye_r")) return
        if (stroke.id == "st_ear_l" && clampedTurn > 0.65f) return
        if (stroke.id == "st_ear_r" && clampedTurn < -0.65f) return
        val warpPt = headTurnStrokeResolver(stroke)
        val isStrokeSelected = selectAll || stroke.id == selectedStrokeId || stroke.id in selectedStrokeIds

        if (stroke.shapeKind == ShapeKind.TEXT) {
            val p = warpPt(stroke.points.first())
            if (p.x.isFinite() && p.y.isFinite()) {
                val measured = textMeasurer.measure(
                    text = stroke.textContent.ifBlank { "Toonzity" },
                    style = TextStyle(
                        color = Color(stroke.strokeColorHex).copy(alpha = alpha),
                        fontSize = (stroke.strokeWidth * 6f).coerceIn(28f, 100f).sp
                    )
                )
                drawText(textLayoutResult = measured, topLeft = p)
                if (drawEditorHandles && isStrokeSelected) {
                    drawCircle(ProGoldBright, radius = 14f, center = p, style = Stroke(3f))
                }
            }
            return
        }

        if (stroke.points.size == 1) {
            val pt = stroke.points.first()
            val p = warpPt(pt)
            val isBoundToSel = pt.boundBoneId != null && pt.boundBoneId == selectedBoneId
            drawCircle(
                color = Color(stroke.strokeColorHex).copy(alpha = alpha),
                radius = maxOf(stroke.strokeWidth * 0.65f, 7f),
                center = p
            )
            if (drawEditorHandles && (showControlPoints || isStrokeSelected || pt.boundBoneId != null)) {
                if (pt.boundBoneId != null) {
                    drawCircle(
                        color = if (isBoundToSel) BoneRuby else BoneRuby.copy(alpha = 0.65f),
                        radius = if (isBoundToSel) 18f else 15f,
                        center = p,
                        style = Stroke(width = 3.5f)
                    )
                }
                val isPtSel = selectAll || (stroke.id to 0) in selectedPoints || (stroke.id == selectedStrokeId && selectedPointIndex == 0)
                drawCircle(if (isPtSel) ProGoldBright else if (isStrokeSelected) ProGold else VectorCyan, radius = 12f, center = p)
                drawCircle(Color.White, radius = 5f, center = p)
            }
            return
        }

        val path = buildComposeStrokePath(stroke, warpPt)

        if (stroke.closed && stroke.booleanOp != BooleanOp.SUBTRACT) {
            val fillC1 = Color(stroke.fillColorHex).copy(alpha = alpha)
            val fillC2 = Color(stroke.fillSecondaryColorHex).copy(alpha = alpha)
            val bounds = path.getBounds()
            val hasValidBounds = (bounds.width > 1f || bounds.height > 1f) &&
                bounds.left.isFinite() && bounds.top.isFinite() &&
                bounds.right.isFinite() && bounds.bottom.isFinite()
            when {
                stroke.fillStyle == FillStyle.GRADIENT && hasValidBounds -> drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(fillC1, fillC2),
                        start = Offset(bounds.left, bounds.top),
                        end = Offset(bounds.right, bounds.bottom)
                    )
                )
                stroke.fillStyle == FillStyle.PATTERN && hasValidBounds -> drawPath(
                    path = path,
                    brush = Brush.radialGradient(
                        colors = listOf(fillC2, fillC1, fillC2),
                        center = bounds.center,
                        radius = (maxOf(bounds.width, bounds.height) * 0.6f).coerceAtLeast(1f)
                    )
                )
                else -> drawPath(path = path, color = fillC1)
            }
        }

        if (drawEditorHandles && isStrokeSelected) {
            drawPath(
                path = path,
                color = ProGold.copy(alpha = 0.72f),
                style = Stroke(
                    width = stroke.strokeWidth + 9f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        drawPath(
            path = path,
            color = if (stroke.booleanOp == BooleanOp.SUBTRACT) Color.White else Color(stroke.strokeColorHex).copy(alpha = alpha),
            style = Stroke(
                width = stroke.strokeWidth,
                cap = if (stroke.lineCapRound) StrokeCap.Round else StrokeCap.Square,
                join = StrokeJoin.Round
            )
        )

        if (drawEditorHandles && (showControlPoints || isStrokeSelected || stroke.points.any { it.boundBoneId != null })) {
            stroke.points.forEachIndexed { idx, pt ->
                val wp = warpPt(pt)
                val isPtSelected = selectAll ||
                    (stroke.id to idx) in selectedPoints ||
                    (stroke.id == selectedStrokeId && selectedPointIndex == idx)
                val isBoundToSel = pt.boundBoneId != null && pt.boundBoneId == selectedBoneId
                if (pt.boundBoneId != null) {
                    drawCircle(
                        color = if (isBoundToSel) BoneRuby else BoneRuby.copy(alpha = 0.65f),
                        radius = if (isBoundToSel) 17f else 13f,
                        center = wp,
                        style = Stroke(width = 3.5f)
                    )
                }
                if (isPtSelected) {
                    drawCircle(
                        color = ProGoldBright,
                        radius = 20f,
                        center = wp,
                        style = Stroke(width = 3.5f)
                    )
                }
                drawCircle(
                    color = if (isPtSelected) ProGoldBright else if (isStrokeSelected) ProGold else VectorCyan,
                    radius = if (isPtSelected) 13f else 9f,
                    center = wp
                )
                drawCircle(Color.White, radius = if (isPtSelected) 5.5f else 4f, center = wp)
            }
        }
    }

    fun drawStrokeAsMask(stroke: VectorStroke) {
        if (stroke.points.size < 2 || stroke.shapeKind == ShapeKind.TEXT) return
        val path = buildComposeStrokePath(stroke, baseWarpPt)
        drawPath(path = path, color = Color.Black)
    }

    if (asMaskGeometry) {
        layer.strokes.forEach { drawStrokeAsMask(it) }
        return
    }

    val normalStrokes = layer.strokes.filter { it.maskRole == StrokeMaskRole.NORMAL }
    val addMaskStrokes = layer.strokes.filter { it.maskRole == StrokeMaskRole.MASK_ADD }
    val subMaskStrokes = layer.strokes.filter { it.maskRole == StrokeMaskRole.MASK_SUBTRACT }

    if (addMaskStrokes.isEmpty() && subMaskStrokes.isEmpty()) {
        normalStrokes.forEach { drawStrokeNormal(it, drawEditorHandles = true) }
        return
    }

    drawIntoCanvas { canvas ->
        canvas.saveLayer(maskBounds, Paint())
        normalStrokes.forEach { drawStrokeNormal(it, drawEditorHandles = true) }
        if (addMaskStrokes.isNotEmpty()) {
            canvas.saveLayer(maskBounds, Paint().apply { blendMode = BlendMode.DstIn })
            addMaskStrokes.forEach { drawStrokeAsMask(it) }
            if (subMaskStrokes.isNotEmpty()) {
                canvas.saveLayer(maskBounds, Paint().apply { blendMode = BlendMode.DstOut })
                subMaskStrokes.forEach { drawStrokeAsMask(it) }
                canvas.restore()
            }
            canvas.restore()
        } else if (subMaskStrokes.isNotEmpty()) {
            canvas.saveLayer(maskBounds, Paint().apply { blendMode = BlendMode.DstOut })
            subMaskStrokes.forEach { drawStrokeAsMask(it) }
            canvas.restore()
        }
        canvas.restore()
    }

    // Draw dashed mask shape outlines & editable handles outside mask clipping
    (addMaskStrokes + subMaskStrokes).forEach { stroke ->
        if (stroke.points.isEmpty()) return@forEach
        val isStrokeSelected = selectAll || stroke.id == selectedStrokeId || stroke.id in selectedStrokeIds
        val maskColor = if (stroke.maskRole == StrokeMaskRole.MASK_SUBTRACT) PhysicsOrange else SmartBoneViolet
        if ((showGuides || showControlPoints || isStrokeSelected) && stroke.points.size >= 2) {
            val path = buildComposeStrokePath(stroke, baseWarpPt)
            drawPath(
                path = path,
                color = if (isStrokeSelected) ProGoldBright else maskColor.copy(alpha = 0.88f),
                style = Stroke(
                    width = if (isStrokeSelected) 5f else 3.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f))
                )
            )
        }
        if (showControlPoints || isStrokeSelected || stroke.points.any { it.boundBoneId != null }) {
            stroke.points.forEachIndexed { idx, pt ->
                val wp = baseWarpPt(pt)
                val isPtSelected = selectAll ||
                    (stroke.id to idx) in selectedPoints ||
                    (stroke.id == selectedStrokeId && selectedPointIndex == idx)
                val isBoundToSel = pt.boundBoneId != null && pt.boundBoneId == selectedBoneId
                if (pt.boundBoneId != null) {
                    drawCircle(
                        color = if (isBoundToSel) BoneRuby else BoneRuby.copy(alpha = 0.65f),
                        radius = if (isBoundToSel) 17f else 13f,
                        center = wp,
                        style = Stroke(width = 3.5f)
                    )
                }
                if (isPtSelected) {
                    drawCircle(
                        color = ProGoldBright,
                        radius = 20f,
                        center = wp,
                        style = Stroke(width = 3.5f)
                    )
                }
                drawCircle(
                    color = if (isPtSelected) ProGoldBright else if (isStrokeSelected) ProGold else maskColor,
                    radius = if (isPtSelected) 13f else 9f,
                    center = wp
                )
                drawCircle(Color.White, radius = if (isPtSelected) 5.5f else 4f, center = wp)
            }
        }
    }
}

private fun DrawScope.drawImageLayerSelectionHandles(
    layer: StudioLayer,
    bitmap: ImageBitmap?,
    scene: StudioScene,
    dx: Float,
    dy: Float
) {
    val layout = computeImageLayerLayout(layer, bitmap, scene, dx, dy)
    val halfW = layout.scaledW / 2f
    val halfH = layout.scaledH / 2f
    withTransform({
        translate(layout.centerX, layout.centerY)
        rotate(layer.imageRotationDeg, pivot = Offset.Zero)
    }) {
        drawRect(
            color = CameraEmerald,
            topLeft = Offset(-halfW, -halfH),
            size = Size(layout.scaledW, layout.scaledH),
            style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
        )
        drawLine(CameraEmerald, Offset(0f, -halfH), Offset(0f, -halfH - 72f), strokeWidth = 4f)
        drawCircle(CameraEmerald, radius = 18f, center = Offset(0f, -halfH - 72f))
        drawCircle(Color.White, radius = 8f, center = Offset(0f, -halfH - 72f))

        listOf(
            Offset(-halfW, -halfH),
            Offset(halfW, -halfH),
            Offset(halfW, halfH),
            Offset(-halfW, halfH)
        ).forEach { corner ->
            drawCircle(CameraEmerald, radius = 18f, center = corner)
            drawCircle(Color.White, radius = 8f, center = corner)
        }
    }
}

private fun DrawScope.drawComposeImageLayer(
    layer: StudioLayer,
    bitmap: ImageBitmap?,
    scene: StudioScene,
    alpha: Float
) {
    val layout = computeImageLayerLayout(layer, bitmap, scene, 0f, 0f)
    val halfW = layout.scaledW / 2f
    val halfH = layout.scaledH / 2f
    val drawW = layout.scaledW.roundToInt().coerceAtLeast(1)
    val drawH = layout.scaledH.roundToInt().coerceAtLeast(1)
    val tintFilter = if (layer.imageTintHex != 0xFFFFFFFF) {
        ColorFilter.tint(Color(layer.imageTintHex), BlendMode.Modulate)
    } else null

    withTransform({
        translate(layout.centerX, layout.centerY)
        rotate(layer.imageRotationDeg, pivot = Offset.Zero)
        scale(
            scaleX = if (layer.imageFlipX) -1f else 1f,
            scaleY = if (layer.imageFlipY) -1f else 1f,
            pivot = Offset.Zero
        )
    }) {
        val clip = if (layer.imageCornerRadius > 0f) {
            Path().apply {
                addRoundRect(
                    RoundRect(
                        left = -halfW,
                        top = -halfH,
                        right = halfW,
                        bottom = halfH,
                        cornerRadius = CornerRadius(layer.imageCornerRadius, layer.imageCornerRadius)
                    )
                )
            }
        } else null

        val drawBody: DrawScope.() -> Unit = {
            if (bitmap != null) {
                drawImage(
                    image = bitmap,
                    dstOffset = IntOffset((-halfW).roundToInt(), (-halfH).roundToInt()),
                    dstSize = IntSize(drawW, drawH),
                    alpha = alpha,
                    colorFilter = tintFilter
                )
            } else {
                drawRoundRect(
                    color = Color(0xFFCBD5E1).copy(alpha = alpha),
                    topLeft = Offset(-halfW, -halfH),
                    size = Size(layout.scaledW, layout.scaledH),
                    cornerRadius = CornerRadius(layer.imageCornerRadius, layer.imageCornerRadius)
                )
            }
        }

        if (clip != null) {
            clipPath(clip) { drawBody() }
        } else {
            drawBody()
        }
    }
}

private fun DrawScope.drawComposeSwitchLayer(
    layer: StudioLayer,
    activeOption: String,
    alpha: Float,
    headTurnFactor: Float = 0f
) {
    val hTurn = headTurnFactor.coerceIn(-1f, 1f)
    val outline = Color(0xFF0F172A).copy(alpha = alpha)
    if (layer.name.contains("eye", ignoreCase = true)) {
        val leftCx = 925f + hTurn * 42f
        val rightCx = 1000f + hTurn * 42f
        val cy = 305f
        val scleraColor = Color.White.copy(alpha = alpha)
        val pupilColor = Color(0xFF0F172A).copy(alpha = alpha)
        val shineColor = Color.White.copy(alpha = alpha)
        val xScale = (1f - abs(hTurn) * 0.24f).coerceIn(0.65f, 1f)

        fun drawOpenEye(cx: Float, rx: Float = 15f, ry: Float = 20f, pupilR: Float = 10f) {
            val erx = rx * xScale
            val ep = pupilR * xScale
            drawOval(scleraColor, topLeft = Offset(cx - erx, cy - ry), size = Size(erx * 2f, ry * 2f))
            drawOval(outline, topLeft = Offset(cx - erx, cy - ry), size = Size(erx * 2f, ry * 2f), style = Stroke(4f))
            drawOval(pupilColor, topLeft = Offset(cx - ep, cy - pupilR * 1.1f), size = Size(ep * 2f, pupilR * 2.2f))
            drawCircle(shineColor, radius = 3.6f, center = Offset(cx + 3f * xScale, cy - 5f))
        }

        fun drawClosedLid(cx: Float, curveDown: Boolean = true) {
            val w = 16f * xScale
            val path = Path().apply {
                moveTo(cx - w, cy + if (curveDown) -2f else 5f)
                quadraticTo(cx, cy + if (curveDown) 14f else -13f, cx + w, cy + if (curveDown) -2f else 5f)
            }
            drawPath(path, outline, style = Stroke(width = 6f, cap = StrokeCap.Round))
        }

        when {
            activeOption.equals("Blink", ignoreCase = true) -> {
                drawClosedLid(leftCx, curveDown = true)
                drawClosedLid(rightCx, curveDown = true)
            }
            activeOption.equals("Half", ignoreCase = true) -> {
                val halfW = 15f * xScale
                val pW = 8f * xScale
                listOf(leftCx, rightCx).forEach { cx ->
                    drawOval(scleraColor, topLeft = Offset(cx - halfW, cy - 12f), size = Size(halfW * 2f, 24f))
                    drawOval(pupilColor, topLeft = Offset(cx - pW, cy - 4f), size = Size(pW * 2f, 16f))
                    drawOval(outline, topLeft = Offset(cx - halfW, cy - 12f), size = Size(halfW * 2f, 24f), style = Stroke(4f))
                    drawLine(outline, Offset(cx - halfW - 2f, cy - 5f), Offset(cx + halfW + 2f, cy - 5f), strokeWidth = 5f, cap = StrokeCap.Round)
                }
            }
            activeOption.equals("Wide", ignoreCase = true) -> {
                drawOpenEye(leftCx, rx = 19f, ry = 24f, pupilR = 7.5f)
                drawOpenEye(rightCx, rx = 19f, ry = 24f, pupilR = 7.5f)
            }
            activeOption.equals("Wink_L", ignoreCase = true) -> {
                drawClosedLid(leftCx, curveDown = false)
                drawOpenEye(rightCx, rx = 15f, ry = 20f, pupilR = 10f)
            }
            activeOption.equals("Happy", ignoreCase = true) -> {
                drawClosedLid(leftCx, curveDown = false)
                drawClosedLid(rightCx, curveDown = false)
            }
            activeOption.equals("Angry", ignoreCase = true) -> {
                drawOpenEye(leftCx, rx = 14f, ry = 17f, pupilR = 9f)
                drawOpenEye(rightCx, rx = 14f, ry = 17f, pupilR = 9f)
                drawLine(outline, Offset(leftCx - 16f * xScale, cy - 23f), Offset(leftCx + 15f * xScale, cy - 12f), strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(outline, Offset(rightCx - 15f * xScale, cy - 12f), Offset(rightCx + 16f * xScale, cy - 23f), strokeWidth = 6f, cap = StrokeCap.Round)
            }
            else -> {
                // Default "Open"
                drawOpenEye(leftCx)
                drawOpenEye(rightCx)
            }
        }
    } else if (layer.name.contains("mouth", ignoreCase = true)) {
        val cx = 962f + hTurn * 44f
        val cy = 368f
        val mScale = (1f - abs(hTurn) * 0.25f).coerceIn(0.65f, 1f)
        val fill = Color(0xFF991B1B).copy(alpha = alpha)
        val tongue = Color(0xFFFB7185).copy(alpha = alpha)
        val teeth = Color.White.copy(alpha = alpha)
        when (activeOption) {
            "A", "Mouth_A" -> {
                val mw = 28f * mScale
                drawOval(fill, topLeft = Offset(cx - mw, cy - 12f), size = Size(mw * 2f, 34f))
                drawOval(tongue, topLeft = Offset(cx - 14f * mScale, cy + 4f), size = Size(28f * mScale, 14f))
                drawOval(outline, topLeft = Offset(cx - mw, cy - 12f), size = Size(mw * 2f, 34f), style = Stroke(5f))
            }
            "I" -> {
                val mw = 28f * mScale
                drawRoundRect(teeth, topLeft = Offset(cx - mw, cy - 10f), size = Size(mw * 2f, 20f), cornerRadius = CornerRadius(10f, 10f))
                drawRoundRect(outline, topLeft = Offset(cx - mw, cy - 10f), size = Size(mw * 2f, 20f), cornerRadius = CornerRadius(10f, 10f), style = Stroke(5f))
            }
            "O", "Mouth_O" -> {
                val mw = 18f * mScale
                drawOval(fill, topLeft = Offset(cx - mw, cy - 16f), size = Size(mw * 2f, 34f))
                drawOval(outline, topLeft = Offset(cx - mw, cy - 16f), size = Size(mw * 2f, 34f), style = Stroke(5f))
            }
            "U", "W" -> {
                val mw = 12f * mScale
                drawOval(fill, topLeft = Offset(cx - mw, cy - 11f), size = Size(mw * 2f, 24f))
                drawOval(outline, topLeft = Offset(cx - mw, cy - 11f), size = Size(mw * 2f, 24f), style = Stroke(5f))
            }
            "E", "L" -> {
                val mw = 30f * mScale
                drawRoundRect(fill, topLeft = Offset(cx - mw, cy - 9f), size = Size(mw * 2f, 20f), cornerRadius = CornerRadius(8f, 8f))
                drawLine(teeth, Offset(cx - 22f * mScale, cy - 4f), Offset(cx + 22f * mScale, cy - 4f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawRoundRect(outline, topLeft = Offset(cx - mw, cy - 9f), size = Size(mw * 2f, 20f), cornerRadius = CornerRadius(8f, 8f), style = Stroke(5f))
            }
            "F" -> {
                val mw = 22f * mScale
                drawRoundRect(teeth, topLeft = Offset(cx - mw, cy - 8f), size = Size(mw * 2f, 11f), cornerRadius = CornerRadius(4f, 4f))
                drawLine(outline, Offset(cx - 26f * mScale, cy + 5f), Offset(cx + 26f * mScale, cy + 5f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawRoundRect(outline, topLeft = Offset(cx - mw, cy - 8f), size = Size(mw * 2f, 11f), cornerRadius = CornerRadius(4f, 4f), style = Stroke(4f))
            }
            "M" -> {
                drawLine(outline, Offset(cx - 26f * mScale, cy), Offset(cx + 26f * mScale, cy), strokeWidth = 7f, cap = StrokeCap.Round)
            }
            else -> {
                // Rest
                val restPath = Path().apply {
                    moveTo(cx - 24f * mScale, cy - 2f)
                    quadraticTo(cx, cy + 6f, cx + 24f * mScale, cy - 2f)
                }
                drawPath(restPath, outline, style = Stroke(width = 6f, cap = StrokeCap.Round))
            }
        }
    } else {
        val hx = 1235f
        val hy = 505f
        val r = if (activeOption.contains("Closed", true)) 18f else 28f
        drawCircle(Color(0xFFFDE68A).copy(alpha = alpha), radius = r, center = Offset(hx, hy))
        drawCircle(outline, radius = r, center = Offset(hx, hy), style = Stroke(5f))
        if (activeOption.contains("Point", true)) {
            drawLine(outline, Offset(hx + r, hy), Offset(hx + r + 26f, hy - 8f), strokeWidth = 8f, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawLiveDraftStroke(
    points: List<VectorPoint>,
    shapeKind: ShapeKind,
    strokeColor: Color,
    fillColor: Color,
    strokeWidth: Float
) {
    val safePoints = points.filter { it.x.isFinite() && it.y.isFinite() }
    if (safePoints.size < 2) return
    val path = Path()
    when (shapeKind) {
        ShapeKind.RECT -> {
            val p0 = safePoints.first(); val p1 = safePoints.last()
            path.addRect(Rect(minOf(p0.x, p1.x), minOf(p0.y, p1.y), maxOf(p0.x, p1.x), maxOf(p0.y, p1.y)))
        }
        ShapeKind.ELLIPSE -> {
            val p0 = safePoints.first(); val p1 = safePoints.last()
            path.addOval(Rect(minOf(p0.x, p1.x), minOf(p0.y, p1.y), maxOf(p0.x, p1.x), maxOf(p0.y, p1.y)))
        }
        ShapeKind.STAR -> {
            val c = safePoints.first(); val edge = safePoints.last()
            val r = hypot(edge.x - c.x, edge.y - c.y).coerceAtLeast(24f)
            for (i in 0 until 10) {
                val rad = if (i % 2 == 0) r else r * 0.45f
                val ang = Math.toRadians(i * 36.0 - 90.0)
                val px = c.x + (cos(ang) * rad).toFloat()
                val py = c.y + (sin(ang) * rad).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
        }
        else -> {
            path.moveTo(safePoints.first().x, safePoints.first().y)
            safePoints.drop(1).forEach { path.lineTo(it.x, it.y) }
        }
    }
    if (shapeKind != ShapeKind.FREEHAND && shapeKind != ShapeKind.LINE) {
        drawPath(path, fillColor.copy(alpha = 0.45f))
    }
    drawPath(path, strokeColor, style = Stroke(width = strokeWidth.coerceIn(1f, 80f), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawSmartWarpGrid(offsets: List<MeshVertexOffset>) {
    val offMap = offsets.associateBy { it.row to it.col }
    val originX = 460f
    val originY = 180f
    val cellW = 1000f / 8f
    val cellH = 720f / 8f

    fun vertex(r: Int, c: Int): Offset {
        val o = offMap[r to c]
        return Offset(originX + c * cellW + (o?.dx ?: 0f), originY + r * cellH + (o?.dy ?: 0f))
    }

    for (r in 0..8) {
        for (c in 0..8) {
            val pt = vertex(r, c)
            if (c < 8) {
                drawLine(SmartBoneViolet.copy(alpha = 0.7f), pt, vertex(r, c + 1), strokeWidth = 2.5f)
            }
            if (r < 8) {
                drawLine(SmartBoneViolet.copy(alpha = 0.7f), pt, vertex(r + 1, c), strokeWidth = 2.5f)
            }
            drawCircle(SmartBoneViolet, radius = 7f, center = pt)
            drawCircle(Color.White, radius = 3f, center = pt)
        }
    }
}

private fun DrawScope.drawMohoBone(
    eb: EvaluatedBone,
    selected: Boolean,
    isSmartBone: Boolean,
    showStrength: Boolean,
    switchSmartBone: SmartBoneAction? = null,
    switchStateLabel: String? = null,
    scene: StudioScene? = null,
    textMeasurer: TextMeasurer? = null
) {
    val start = Offset(eb.worldStartX, eb.worldStartY)
    val end = Offset(eb.worldEndX, eb.worldEndY)
    val switchAccent = when (switchSmartBone?.switchTarget) {
        BoneSwitchTarget.ACTION -> ProGold
        BoneSwitchTarget.HEAD_TURN -> VectorCyan
        BoneSwitchTarget.MOUTH_SYNC -> Color(0xFFF472B6)
        BoneSwitchTarget.EYE -> CameraEmerald
        BoneSwitchTarget.SWITCH_LAYER -> SmartBoneViolet
        else -> null
    }
    val baseColor = when {
        eb.bone.isPin -> ProGold
        selected -> BoneRuby
        switchAccent != null -> switchAccent
        isSmartBone -> SmartBoneViolet
        else -> Color(0xFF475569)
    }

    if (switchSmartBone != null && scene != null && !eb.bone.isPin) {
        val dialR = eb.bone.length.coerceAtLeast(70f)
        val sweep = (switchSmartBone.maxAngleDeg - switchSmartBone.minAngleDeg).coerceIn(-360f, 360f)
        drawArc(
            color = (switchAccent ?: SmartBoneViolet).copy(alpha = 0.42f),
            startAngle = switchSmartBone.minAngleDeg,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(start.x - dialR, start.y - dialR),
            size = Size(dialR * 2f, dialR * 2f),
            style = Stroke(width = 3.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        )
        val states = SceneEvaluator.resolveSwitchStates(switchSmartBone, scene)
        if (states.size >= 2) {
            states.forEachIndexed { idx, stName ->
                val frac = idx / (states.size - 1f)
                val deg = switchSmartBone.minAngleDeg + sweep * frac
                val rad = Math.toRadians(deg.toDouble())
                val tickPos = Offset(
                    start.x + (cos(rad) * dialR).toFloat(),
                    start.y + (sin(rad) * dialR).toFloat()
                )
                val isCur = stName == switchStateLabel
                drawCircle(
                    color = if (isCur) ProGoldBright else (switchAccent ?: SmartBoneViolet).copy(alpha = 0.7f),
                    radius = if (isCur) 7.5f else 4.5f,
                    center = tickPos
                )
            }
        }
    }

    if (showStrength && !eb.bone.isPin) {
        val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
        val rx = eb.bone.length * 0.65f
        val ry = 36f * eb.bone.strength
        rotate(eb.worldAngleDeg, pivot = mid) {
            drawOval(
                color = ProGold.copy(alpha = 0.18f),
                topLeft = Offset(mid.x - rx, mid.y - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            drawOval(
                color = ProGold.copy(alpha = 0.65f),
                topLeft = Offset(mid.x - rx, mid.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(2f)
            )
        }
    }

    if (eb.bone.isPin) {
        drawCircle(baseColor.copy(alpha = 0.35f), radius = 22f, center = start)
        drawCircle(baseColor, radius = 12f, center = start)
        drawCircle(Color.White, radius = 5f, center = start)
        return
    }

    // Moho-style tapered bone diamond
    val angleRad = Math.toRadians(eb.worldAngleDeg.toDouble())
    val perpX = (-sin(angleRad) * 14f).toFloat()
    val perpY = (cos(angleRad) * 14f).toFloat()
    val shoulder = Offset(
        start.x + (cos(angleRad) * (eb.bone.length * 0.2f)).toFloat(),
        start.y + (sin(angleRad) * (eb.bone.length * 0.2f)).toFloat()
    )

    val bonePath = Path().apply {
        moveTo(start.x, start.y)
        lineTo(shoulder.x + perpX, shoulder.y + perpY)
        lineTo(end.x, end.y)
        lineTo(shoulder.x - perpX, shoulder.y - perpY)
        close()
    }
    drawPath(bonePath, baseColor.copy(alpha = if (selected) 0.48f else 0.28f))
    drawPath(bonePath, baseColor, style = Stroke(width = if (selected) 4f else 2.5f))
    drawCircle(baseColor, radius = 9f, center = start)
    drawCircle(Color.White, radius = 4f, center = start)
    drawCircle(if (selected) ProGold else baseColor, radius = 6f, center = end)

    if (eb.bone.constraintEnabled) {
        drawCircle(CameraEmerald, radius = 13f, center = start, style = Stroke(2.5f))
    }

    if (switchSmartBone != null && textMeasurer != null) {
        val shortName = switchSmartBone.name.removeSuffix(" Switch").removeSuffix("Switch").trim()
        val labelText = "$shortName: ${switchStateLabel ?: ""}"
        val measured = textMeasurer.measure(
            text = labelText,
            style = TextStyle(
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MonoFontFamily
            )
        )
        val badgeLeft = start.x - 20f
        val badgeTop = start.y - eb.bone.length * 0.55f - measured.size.height
        if (badgeLeft.isFinite() && badgeTop.isFinite()) {
            val padX = 12f
            val padY = 6f
            val badgeRect = Rect(
                badgeLeft - padX,
                badgeTop - padY,
                badgeLeft + measured.size.width + padX,
                badgeTop + measured.size.height + padY
            )
            drawRoundRect(
                color = Color(0xFF141416).copy(alpha = 0.88f),
                topLeft = badgeRect.topLeft,
                size = badgeRect.size,
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = switchAccent ?: SmartBoneViolet,
                topLeft = badgeRect.topLeft,
                size = badgeRect.size,
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(2.5f)
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(badgeLeft, badgeTop)
            )
        }
    }
}
