package com.example.ui

import android.graphics.BitmapFactory
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.EvaluatedBone
import com.example.engine.EvaluatedScene
import com.example.engine.SceneEvaluator
import com.example.model.BooleanOp
import com.example.model.FillStyle
import com.example.model.LayerType
import com.example.model.MeshVertexOffset
import com.example.model.ShapeKind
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
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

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
    val onionPrev = remember(scene, state.currentFrame, state.onionSkinEnabled) {
        if (state.onionSkinEnabled && state.currentFrame > 0) {
            SceneEvaluator.evaluate(scene, (state.currentFrame - 2).coerceAtLeast(0))
        } else null
    }
    val onionNext = remember(scene, state.currentFrame, state.onionSkinEnabled) {
        if (state.onionSkinEnabled && state.currentFrame < scene.totalFrames) {
            SceneEvaluator.evaluate(scene, (state.currentFrame + 2).coerceAtMost(scene.totalFrames))
        } else null
    }

    // Cache decoded local image bitmaps offline
    val decodedImages = remember(scene.layers.map { it.imageUriString }) {
        val map = mutableMapOf<String, ImageBitmap>()
        scene.layers.forEach { layer ->
            val uriStr = layer.imageUriString
            if (!uriStr.isNullOrBlank()) {
                try {
                    context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()?.let { bmp ->
                            map[layer.id] = bmp
                        }
                    }
                } catch (_: Exception) {}
            }
        }
        map
    }

    val draftPoints = remember { mutableStateListOf<VectorPoint>() }
    var draggingBoneId by remember { mutableStateOf<String?>(null) }
    var creatingBoneStart by remember { mutableStateOf<Offset?>(null) }
    var creatingBoneEnd by remember { mutableStateOf<Offset?>(null) }
    var draggingMeshCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }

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
        val totalScale = fitScale * state.stageZoom
        val stageOriginX = rulerPx + (availW - scene.stageWidth * totalScale) / 2f + state.stagePanX
        val stageOriginY = rulerPx + (availH - scene.stageHeight * totalScale) / 2f + state.stagePanY

        fun screenToStage(pt: Offset): Offset {
            return Offset(
                x = (pt.x - stageOriginX) / totalScale,
                y = (pt.y - stageOriginY) / totalScale
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(
                    state.activeTool,
                    state.selectedBoneId,
                    state.selectedLayerId,
                    state.selectedShapeKind,
                    state.stageZoom,
                    state.stagePanX,
                    state.stagePanY,
                    scene.bones,
                    scene.layers
                ) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        var currentStagePt = screenToStage(firstDown.position)
                        var prevScreenPt = firstDown.position
                        var isMultiTouch = false

                        val tool = state.activeTool
                        when (tool) {
                            ToolType.DRAW, ToolType.SHAPES -> {
                                draftPoints.clear()
                                draftPoints.add(VectorPoint(currentStagePt.x, currentStagePt.y))
                            }
                            ToolType.TEXT -> {
                                viewModel.requestTextPlacement(currentStagePt.x, currentStagePt.y)
                            }
                            ToolType.ADD_POINT -> {
                                viewModel.addPointNearStroke(currentStagePt.x, currentStagePt.y)
                            }
                            ToolType.FILL -> {
                                viewModel.applyFillNearPoint(currentStagePt.x, currentStagePt.y)
                            }
                            ToolType.EYEDROPPER -> {
                                viewModel.pickColorNearPoint(currentStagePt.x, currentStagePt.y)
                            }
                            ToolType.ERASER -> {
                                viewModel.eraseNearPoint(currentStagePt.x, currentStagePt.y)
                            }
                            ToolType.PIN_BONE -> {
                                viewModel.addBone(currentStagePt.x, currentStagePt.y, currentStagePt.x, currentStagePt.y, isPin = true)
                            }
                            ToolType.PHYSICS -> {
                                if (state.scene.physics.hasPin) {
                                    viewModel.updatePhysics(pinX = currentStagePt.x, pinY = currentStagePt.y)
                                }
                            }
                            ToolType.BONE, ToolType.REPARENT_BONE, ToolType.BONE_STRENGTH, ToolType.SMART_BONE, ToolType.SELECT -> {
                                val hitBone = evaluated.bones.values.minByOrNull { eb ->
                                    minOf(
                                        hypot(eb.worldEndX - currentStagePt.x, eb.worldEndY - currentStagePt.y),
                                        hypot((eb.worldStartX + eb.worldEndX) / 2f - currentStagePt.x, (eb.worldStartY + eb.worldEndY) / 2f - currentStagePt.y)
                                    )
                                }?.takeIf { eb ->
                                    minOf(
                                        hypot(eb.worldEndX - currentStagePt.x, eb.worldEndY - currentStagePt.y),
                                        hypot((eb.worldStartX + eb.worldEndX) / 2f - currentStagePt.x, (eb.worldStartY + eb.worldEndY) / 2f - currentStagePt.y)
                                    ) < 110f
                                }
                                if (tool == ToolType.REPARENT_BONE && hitBone != null && state.selectedBoneId != null) {
                                    viewModel.reparentBone(state.selectedBoneId, hitBone.bone.id)
                                } else if (hitBone != null) {
                                    draggingBoneId = hitBone.bone.id
                                    viewModel.selectBone(hitBone.bone.id)
                                } else if (tool == ToolType.BONE) {
                                    creatingBoneStart = currentStagePt
                                    creatingBoneEnd = currentStagePt
                                }
                            }
                            ToolType.SMART_WARP -> {
                                val selLayer = scene.layers.firstOrNull { it.id == state.selectedLayerId }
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
                            if (pressed.size >= 2) {
                                isMultiTouch = true
                                draftPoints.clear()
                                creatingBoneStart = null
                                creatingBoneEnd = null
                                draggingBoneId = null
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                viewModel.setStageTransform(
                                    zoom = state.stageZoom * zoomChange,
                                    panX = state.stagePanX + panChange.x,
                                    panY = state.stagePanY + panChange.y
                                )
                                event.changes.forEach { it.consume() }
                            } else if (pressed.size == 1 && !isMultiTouch) {
                                val change = pressed.first()
                                val deltaScreen = change.position - prevScreenPt
                                prevScreenPt = change.position
                                currentStagePt = screenToStage(change.position)

                                when (tool) {
                                    ToolType.HAND -> {
                                        viewModel.setStageTransform(
                                            zoom = state.stageZoom,
                                            panX = state.stagePanX + deltaScreen.x,
                                            panY = state.stagePanY + deltaScreen.y
                                        )
                                    }
                                    ToolType.ZOOM -> {
                                        viewModel.setStageTransform(
                                            zoom = state.stageZoom * (1f + deltaScreen.y * -0.005f),
                                            panX = state.stagePanX,
                                            panY = state.stagePanY
                                        )
                                    }
                                    ToolType.CAMERA -> {
                                        viewModel.updateCamera { cam ->
                                            cam.copy(
                                                panX = cam.panX - deltaScreen.x / totalScale,
                                                panY = cam.panY - deltaScreen.y / totalScale
                                            )
                                        }
                                    }
                                    ToolType.DRAW -> {
                                        val last = draftPoints.lastOrNull()
                                        if (last == null || hypot(currentStagePt.x - last.x, currentStagePt.y - last.y) > 8f) {
                                            draftPoints.add(VectorPoint(currentStagePt.x, currentStagePt.y))
                                        }
                                    }
                                    ToolType.SHAPES -> {
                                        if (draftPoints.size <= 1) {
                                            draftPoints.add(VectorPoint(currentStagePt.x, currentStagePt.y))
                                        } else {
                                            draftPoints[draftPoints.lastIndex] = VectorPoint(currentStagePt.x, currentStagePt.y)
                                        }
                                    }
                                    ToolType.ERASER -> {
                                        viewModel.eraseNearPoint(currentStagePt.x, currentStagePt.y)
                                    }
                                    ToolType.TRANSFORM_POINTS, ToolType.CURVATURE -> {
                                        viewModel.nudgeNearestPoint(
                                            currentStagePt.x,
                                            currentStagePt.y,
                                            deltaScreen.x / totalScale,
                                            deltaScreen.y / totalScale
                                        )
                                    }
                                    ToolType.BONE, ToolType.SELECT, ToolType.SMART_BONE -> {
                                        val bId = draggingBoneId
                                        if (bId != null) {
                                            val eb = evaluated.bones[bId]
                                            if (eb != null) {
                                                val newWorldAngle = Math.toDegrees(
                                                    atan2((currentStagePt.y - eb.worldStartY).toDouble(), (currentStagePt.x - eb.worldStartX).toDouble())
                                                ).toFloat()
                                                val parentOffset = eb.worldAngleDeg - eb.localAngleDeg
                                                viewModel.rotateBone(bId, newWorldAngle - parentOffset)
                                            }
                                        } else if (creatingBoneStart != null) {
                                            creatingBoneEnd = currentStagePt
                                        }
                                    }
                                    ToolType.SMART_WARP -> {
                                        val cell = draggingMeshCell
                                        val selLayer = scene.layers.firstOrNull { it.id == state.selectedLayerId }
                                        if (cell != null && selLayer != null) {
                                            val existingOff = selLayer.meshOffsets.firstOrNull { it.row == cell.first && it.col == cell.second }
                                            val curDx = existingOff?.dx ?: 0f
                                            val curDy = existingOff?.dy ?: 0f
                                            viewModel.updateSmartWarpVertex(
                                                selLayer.id,
                                                cell.first,
                                                cell.second,
                                                (curDx + deltaScreen.x / totalScale).coerceIn(-160f, 160f),
                                                (curDy + deltaScreen.y / totalScale).coerceIn(-160f, 160f)
                                            )
                                        }
                                    }
                                    else -> Unit
                                }
                                change.consume()
                            }
                        } while (event.changes.any { it.pressed })

                        // Commit gesture on finger up
                        if (!isMultiTouch) {
                            if (tool == ToolType.DRAW && draftPoints.size >= 2) {
                                viewModel.addVectorStroke(
                                    VectorStroke(
                                        id = UUID.randomUUID().toString(),
                                        shapeKind = ShapeKind.FREEHAND,
                                        points = draftPoints.toList(),
                                        strokeColorHex = state.strokeColorHex,
                                        fillColorHex = state.fillColorHex,
                                        fillSecondaryColorHex = state.fillSecondaryColorHex,
                                        fillStyle = state.activeFillStyle,
                                        strokeWidth = state.strokeWidth,
                                        smoothness = state.smoothness,
                                        lineCapRound = state.lineCapRound,
                                        booleanOp = state.activeBooleanOp,
                                        closed = false
                                    )
                                )
                            } else if (tool == ToolType.SHAPES && draftPoints.size >= 2) {
                                val p0 = draftPoints.first()
                                val p1 = draftPoints.last()
                                val pts = if (state.selectedShapeKind == ShapeKind.POLYGON) {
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
                                        shapeKind = state.selectedShapeKind,
                                        points = pts,
                                        strokeColorHex = state.strokeColorHex,
                                        fillColorHex = state.fillColorHex,
                                        fillSecondaryColorHex = state.fillSecondaryColorHex,
                                        fillStyle = state.activeFillStyle,
                                        strokeWidth = state.strokeWidth,
                                        smoothness = state.smoothness,
                                        lineCapRound = state.lineCapRound,
                                        booleanOp = state.activeBooleanOp,
                                        closed = state.selectedShapeKind != ShapeKind.LINE
                                    )
                                )
                            } else if (tool == ToolType.BONE && creatingBoneStart != null && creatingBoneEnd != null) {
                                val s = creatingBoneStart!!
                                val e = creatingBoneEnd!!
                                if (hypot(e.x - s.x, e.y - s.y) > 25f) {
                                    viewModel.addBone(s.x, s.y, e.x, e.y, isPin = false)
                                }
                            }
                        }
                        draftPoints.clear()
                        draggingBoneId = null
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
            val stageW = scene.stageWidth * totalScale
            val stageH = scene.stageHeight * totalScale
            drawRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(stageOriginX + 6f, stageOriginY + 8f),
                size = Size(stageW, stageH)
            )
            drawRect(
                color = Color.White,
                topLeft = Offset(stageOriginX, stageOriginY),
                size = Size(stageW, stageH)
            )

            // 3. Stage Content clipped inside stage bounds
            withTransform({
                clipRect(stageOriginX, stageOriginY, stageOriginX + stageW, stageOriginY + stageH)
                translate(stageOriginX, stageOriginY)
                scale(totalScale, totalScale, pivot = Offset.Zero)
                // Apply 3D Camera transform
                val cam = evaluated.camera
                translate(scene.stageWidth / 2f, scene.stageHeight / 2f)
                rotate(cam.rollDeg, pivot = Offset.Zero)
                val orbitScaleX = cos(Math.toRadians(cam.orbitYaw.toDouble())).toFloat().coerceAtLeast(0.35f)
                scale(cam.zoom * orbitScaleX, cam.zoom, pivot = Offset.Zero)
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

                // Onion Skin Ghosts (Prev = Blue, Next = Emerald)
                if (onionPrev != null) {
                    drawRigGhost(scene, onionPrev, VectorCyan.copy(alpha = 0.25f))
                }
                if (onionNext != null) {
                    drawRigGhost(scene, onionNext, CameraEmerald.copy(alpha = 0.25f))
                }

                // Render Layers sorted by Z-Depth
                val sortedLayers = scene.layers.sortedBy { it.zDepth }
                sortedLayers.forEach { layer ->
                    if (!layer.visible || layer.type == LayerType.GROUP || layer.type == LayerType.BONE) return@forEach
                    val (dx, dy) = evaluated.layerOffsets[layer.id] ?: (0f to 0f)
                    val alpha = evaluated.layerOpacities[layer.id] ?: layer.opacity
                    val boundBone = scene.bones.firstOrNull { it.boundLayerId == layer.id }?.let { evaluated.bones[it.id] }

                    withTransform({
                        translate(dx, dy)
                        if (boundBone != null) {
                            val deltaAngle = boundBone.worldAngleDeg - boundBone.bone.angleDeg
                            rotate(deltaAngle, pivot = Offset(boundBone.worldStartX, boundBone.worldStartY))
                        }
                    }) {
                        when (layer.type) {
                            LayerType.VECTOR -> drawComposeVectorLayer(layer, alpha, state.activeTool == ToolType.TRANSFORM_POINTS || state.activeTool == ToolType.CURVATURE, textMeasurer)
                            LayerType.IMAGE -> drawComposeImageLayer(layer, decodedImages[layer.id], alpha)
                            LayerType.SWITCH -> drawComposeSwitchLayer(layer, evaluated.activeSwitches[layer.id] ?: layer.activeSwitchOption, alpha)
                            LayerType.PARTICLE -> {
                                evaluated.particlesByLayer[layer.id].orEmpty().forEach { p ->
                                    val c = Color(p.colorHex).copy(alpha = (p.alpha * alpha).coerceIn(0f, 1f))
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

                // Draft live stroke
                if (draftPoints.size >= 2) {
                    drawLiveDraftStroke(
                        points = draftPoints,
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
                    drawMohoBone(
                        eb = eb,
                        selected = eb.bone.id == state.selectedBoneId,
                        isSmartBone = scene.smartBones.any { it.boneId == eb.bone.id },
                        showStrength = showStrength
                    )
                }

                // Creating new bone preview
                if (creatingBoneStart != null && creatingBoneEnd != null) {
                    drawLine(
                        color = ProGoldBright,
                        start = creatingBoneStart!!,
                        end = creatingBoneEnd!!,
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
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
                topLeft = Offset(stageOriginX, stageOriginY),
                size = Size(stageW, stageH),
                style = Stroke(width = 1.5f)
            )

            // 4. Top + Left Pixel Rulers (Moho Style)
            drawRect(color = StudioPanelDark, topLeft = Offset.Zero, size = Size(size.width, rulerPx))
            drawRect(color = StudioPanelDark, topLeft = Offset.Zero, size = Size(rulerPx, size.height))
            drawLine(StudioBorderSubtle, Offset(0f, rulerPx), Offset(size.width, rulerPx), 1f)
            drawLine(StudioBorderSubtle, Offset(rulerPx, 0f), Offset(rulerPx, size.height), 1f)

            for (px in 0..1920 step 240) {
                val sx = stageOriginX + px * totalScale
                if (sx in rulerPx..size.width) {
                    drawLine(TextSecondary, Offset(sx, rulerPx - 8f), Offset(sx, rulerPx), 1f)
                    drawText(
                        textMeasurer = textMeasurer,
                        text = "$px",
                        topLeft = Offset(sx + 2f, 4f),
                        style = TextStyle(color = TextSecondary, fontSize = 8.sp, fontFamily = MonoFontFamily)
                    )
                }
            }
            for (py in 0..1080 step 270) {
                val sy = stageOriginY + py * totalScale
                if (sy in rulerPx..size.height) {
                    drawLine(TextSecondary, Offset(rulerPx - 8f, sy), Offset(rulerPx, sy), 1f)
                }
            }
        }

        // Top-Left Stage Pill Controls (Zoom 100%, Grid, Onion Skin, Guides)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 32.dp, top = 32.dp, end = 8.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CanvasOverlayChip("Zoom ${(state.stageZoom * 100).toInt()}%", active = state.stageZoom != 1f) {
                viewModel.resetStageView()
            }
            CanvasOverlayChip("Grid ${if (state.gridEnabled) "ON" else "OFF"}", active = state.gridEnabled) {
                viewModel.toggleGrid()
            }
            CanvasOverlayChip("Onion ${if (state.onionSkinEnabled) "ON" else "OFF"}", active = state.onionSkinEnabled) {
                viewModel.toggleOnionSkin()
            }
            CanvasOverlayChip("Guides", active = state.guidesEnabled) {
                viewModel.toggleGuides()
            }
        }

        // Bottom-Right Stage HUD (Camera & Safe Area)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CanvasOverlayChip("Cam ${(evaluated.camera.zoom * 100).toInt()}%", active = evaluated.camera.zoom != 1f) {
                viewModel.selectTool(ToolType.CAMERA)
            }
            CanvasOverlayChip("Safe Area", active = state.safeAreaEnabled) {
                viewModel.toggleSafeArea()
            }
        }
    }
}

@Composable
private fun CanvasOverlayChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) StudioPanelElevated.copy(alpha = 0.92f) else StudioPanelDark.copy(alpha = 0.84f),
        shape = RoundedCornerShape(6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) ProGold else StudioBorderSubtle),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = if (active) ProGold else TextPrimary
            )
        }
    }
}

private fun DrawScope.drawRigGhost(scene: StudioScene, eval: EvaluatedScene, tint: Color) {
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

private fun DrawScope.drawComposeVectorLayer(
    layer: StudioLayer,
    alpha: Float,
    showControlPoints: Boolean,
    textMeasurer: TextMeasurer
) {
    val meshMap = if (layer.smartWarpEnabled) {
        layer.meshOffsets.associateBy { it.row to it.col }
    } else emptyMap()

    fun warpPt(pt: VectorPoint): Offset {
        if (meshMap.isEmpty()) return Offset(pt.x, pt.y)
        val col = ((pt.x - 460f) / (1000f / 8f)).toInt().coerceIn(0, 8)
        val row = ((pt.y - 180f) / (720f / 8f)).toInt().coerceIn(0, 8)
        val off = meshMap[row to col]
        return Offset(pt.x + (off?.dx ?: 0f), pt.y + (off?.dy ?: 0f))
    }

    layer.strokes.forEach { stroke ->
        if (stroke.points.isEmpty()) return@forEach
        if (stroke.shapeKind == ShapeKind.TEXT) {
            val p = warpPt(stroke.points.first())
            drawText(
                textMeasurer = textMeasurer,
                text = stroke.textContent.ifBlank { "Toonzity" },
                topLeft = p,
                style = TextStyle(
                    color = Color(stroke.strokeColorHex).copy(alpha = alpha),
                    fontSize = (stroke.strokeWidth * 6f).coerceIn(28f, 100f).sp
                )
            )
            return@forEach
        }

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

        if (stroke.closed && stroke.booleanOp != BooleanOp.SUBTRACT) {
            val fillC1 = Color(stroke.fillColorHex).copy(alpha = alpha)
            val fillC2 = Color(stroke.fillSecondaryColorHex).copy(alpha = alpha)
            when (stroke.fillStyle) {
                FillStyle.SOLID -> drawPath(path = path, color = fillC1)
                FillStyle.GRADIENT -> drawPath(
                    path = path,
                    brush = Brush.linearGradient(listOf(fillC1, fillC2))
                )
                FillStyle.PATTERN -> drawPath(
                    path = path,
                    brush = Brush.radialGradient(listOf(fillC2, fillC1, fillC2))
                )
            }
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

        if (showControlPoints) {
            stroke.points.forEach { pt ->
                val wp = warpPt(pt)
                drawCircle(VectorCyan, radius = 9f, center = wp)
                drawCircle(Color.White, radius = 4f, center = wp)
            }
        }
    }
}

private fun DrawScope.drawComposeImageLayer(
    layer: StudioLayer,
    bitmap: ImageBitmap?,
    alpha: Float
) {
    val destOffset = IntOffset(660, 240)
    val destSize = IntSize(600, 600)
    if (bitmap != null) {
        drawImage(
            image = bitmap,
            dstOffset = destOffset,
            dstSize = destSize,
            alpha = alpha
        )
    } else {
        drawRoundRect(
            color = Color(0xFFCBD5E1).copy(alpha = alpha),
            topLeft = Offset(destOffset.x.toFloat(), destOffset.y.toFloat()),
            size = Size(destSize.width.toFloat(), destSize.height.toFloat())
        )
    }
}

private fun DrawScope.drawComposeSwitchLayer(
    layer: StudioLayer,
    activeOption: String,
    alpha: Float
) {
    if (layer.name.contains("mouth", ignoreCase = true)) {
        val cx = 960f
        val cy = 368f
        val fill = Color(0xFF991B1B).copy(alpha = alpha)
        val outline = Color(0xFF0F172A).copy(alpha = alpha)
        when (activeOption) {
            "A", "I", "Mouth_A" -> {
                drawOval(fill, topLeft = Offset(cx - 28f, cy - 12f), size = Size(56f, 32f))
                drawOval(outline, topLeft = Offset(cx - 28f, cy - 12f), size = Size(56f, 32f), style = Stroke(5f))
            }
            "O", "U", "W", "Mouth_O" -> {
                drawOval(fill, topLeft = Offset(cx - 18f, cy - 15f), size = Size(36f, 32f))
                drawOval(outline, topLeft = Offset(cx - 18f, cy - 15f), size = Size(36f, 32f), style = Stroke(5f))
            }
            "E", "L", "F" -> {
                drawRoundRect(fill, topLeft = Offset(cx - 30f, cy - 8f), size = Size(60f, 18f))
                drawRoundRect(outline, topLeft = Offset(cx - 30f, cy - 8f), size = Size(60f, 18f), style = Stroke(5f))
            }
            else -> {
                drawLine(outline, Offset(cx - 24f, cy), Offset(cx + 24f, cy), strokeWidth = 6f, cap = StrokeCap.Round)
            }
        }
    } else {
        val hx = 1235f
        val hy = 505f
        val r = if (activeOption.contains("Closed", true)) 18f else 28f
        drawCircle(Color(0xFFFDE68A).copy(alpha = alpha), radius = r, center = Offset(hx, hy))
        drawCircle(Color(0xFF0F172A).copy(alpha = alpha), radius = r, center = Offset(hx, hy), style = Stroke(5f))
        if (activeOption.contains("Point", true)) {
            drawLine(Color(0xFF0F172A).copy(alpha = alpha), Offset(hx + r, hy), Offset(hx + r + 26f, hy - 8f), strokeWidth = 8f, cap = StrokeCap.Round)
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
    val path = Path()
    when (shapeKind) {
        ShapeKind.RECT -> {
            val p0 = points.first(); val p1 = points.last()
            path.addRect(Rect(minOf(p0.x, p1.x), minOf(p0.y, p1.y), maxOf(p0.x, p1.x), maxOf(p0.y, p1.y)))
        }
        ShapeKind.ELLIPSE -> {
            val p0 = points.first(); val p1 = points.last()
            path.addOval(Rect(minOf(p0.x, p1.x), minOf(p0.y, p1.y), maxOf(p0.x, p1.x), maxOf(p0.y, p1.y)))
        }
        else -> {
            path.moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { path.lineTo(it.x, it.y) }
        }
    }
    if (shapeKind != ShapeKind.FREEHAND && shapeKind != ShapeKind.LINE) {
        drawPath(path, fillColor.copy(alpha = 0.45f))
    }
    drawPath(path, strokeColor, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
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
    showStrength: Boolean
) {
    val start = Offset(eb.worldStartX, eb.worldStartY)
    val end = Offset(eb.worldEndX, eb.worldEndY)
    val baseColor = when {
        eb.bone.isPin -> ProGold
        selected -> BoneRuby
        isSmartBone -> SmartBoneViolet
        else -> Color(0xFF475569)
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
    drawPath(bonePath, baseColor.copy(alpha = if (selected) 0.48f else 0.26f))
    drawPath(bonePath, baseColor, style = Stroke(width = if (selected) 4f else 2.5f))
    drawCircle(baseColor, radius = 9f, center = start)
    drawCircle(Color.White, radius = 4f, center = start)
    drawCircle(if (selected) ProGold else baseColor, radius = 6f, center = end)

    if (eb.bone.constraintEnabled) {
        drawCircle(CameraEmerald, radius = 13f, center = start, style = Stroke(2.5f))
    }
}
