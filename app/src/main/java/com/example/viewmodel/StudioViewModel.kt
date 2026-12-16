package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.OfflineAudioEngine
import com.example.data.LeaderboardEntity
import com.example.data.OfflineStudioRepository
import com.example.data.ProjectEntity
import com.example.engine.EvaluatedBone
import com.example.engine.EvaluatedScene
import com.example.engine.SceneEvaluator
import com.example.export.ExportConfig
import com.example.export.OfflineExportEngine
import com.example.model.AudioClip
import com.example.model.BoneItem
import com.example.model.BoneSwitchTarget
import com.example.model.BooleanOp
import com.example.model.CameraState
import com.example.model.EasingType
import com.example.model.FillStyle
import com.example.model.GroupMaskMode
import com.example.model.InspectorTab
import com.example.model.Keyframe
import com.example.model.LayerMaskRole
import com.example.model.LayerType
import com.example.model.MeshVertexOffset
import com.example.model.OfflineSfx
import com.example.model.ParticleConfig
import com.example.model.ParticlePreset
import com.example.model.Phoneme
import com.example.model.SceneSerializer
import com.example.model.ShapeKind
import com.example.model.SmartBoneAction
import com.example.model.StrokeMaskRole
import com.example.model.StudioAction
import com.example.model.StudioLayer
import com.example.model.StudioScene
import com.example.model.ToolType
import com.example.model.TrackKind
import com.example.model.VectorPoint
import com.example.model.VectorStroke
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.hypot

enum class StudioDialog {
    NONE,
    PROJECTS,
    LEADERBOARD,
    EXPORT,
    ABOUT,
    CREATE_SMART_BONE,
    ADD_ACTION,
    TEXT_TOOL,
    TIMELINE_RANGE,
    COLOR_PICKER
}

enum class ColorPickerTarget(val label: String) {
    FILL("Fill Color"),
    STROKE("Stroke Color"),
    FILL_SECONDARY("Gradient 2nd")
}

enum class SelectTargetMode(val label: String) {
    AUTO("Auto"),
    SHAPE("Shape"),
    POINT("Nearest Pt"),
    MULTI_POINT("Multi-Pt"),
    ALL("Select All"),
    REF_PIC("Ref Pic")
}

enum class BindPointsMode(val label: String) {
    SELECT("Select Pt"),
    BIND("Bind Pt"),
    UNBIND("Unbind Pt")
}

enum class SelectHitResult {
    NONE,
    BONE,
    POINT,
    SHAPE,
    ALL,
    REF_PIC
}

data class StudioUiState(
    val scene: StudioScene = SceneSerializer.createStarterScene("hero_rig"),
    val showSplash: Boolean = true,
    val activeTool: ToolType = ToolType.BONE,
    val activeInspectorTab: InspectorTab = InspectorTab.LAYERS,
    val inspectorOpen: Boolean = false,
    val timelineExpanded: Boolean = true,
    val selectedLayerId: String? = "layer_head",
    val selectedBoneId: String? = "bone_arm_l",
    val selectedShapeKind: ShapeKind = ShapeKind.RECT,
    val activeFillStyle: FillStyle = FillStyle.SOLID,
    val activeBooleanOp: BooleanOp = BooleanOp.NONE,
    val activeStrokeMaskRole: StrokeMaskRole = StrokeMaskRole.NORMAL,
    val strokeColorHex: Long = 0xFF0F172A,
    val fillColorHex: Long = 0xFF38BDF8,
    val fillSecondaryColorHex: Long = 0xFFE5B84B,
    val colorPickerTarget: ColorPickerTarget = ColorPickerTarget.FILL,
    val recentColors: List<Long> = listOf(
        0xFF38BDF8, 0xFFE5B84B, 0xFFEF4444, 0xFF10B981,
        0xFFA855F7, 0xFFF97316, 0xFFEC4899, 0xFF0F172A, 0xFFFFFFFF
    ),
    val strokeWidth: Float = 8f,
    val smoothness: Float = 5f,
    val lineCapRound: Boolean = true,
    val autoParentBone: Boolean = true,
    val currentFrame: Int = 0,
    val timelineZoom: Float = 1f,
    val isPlaying: Boolean = false,
    val isLooping: Boolean = true,
    val playbackSpeed: Float = 1f,
    val onionSkinEnabled: Boolean = true,
    val gridEnabled: Boolean = true,
    val guidesEnabled: Boolean = true,
    val safeAreaEnabled: Boolean = false,
    val autoKeyframeEnabled: Boolean = true,
    val stageZoom: Float = 1f,
    val stagePanX: Float = 0f,
    val stagePanY: Float = 0f,
    val playingActionId: String? = null,
    val physicsTick: Int = 0,
    val copiedKeyframe: Keyframe? = null,
    val selectedKeyframeId: String? = null,
    val layerSearchQuery: String = "",
    val activeDialog: StudioDialog = StudioDialog.NONE,
    val exportProgress: Float? = null,
    val statusMessage: String? = null,
    val isRecordingMic: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val lastAutoSaveLabel: String = "Local Auto-Save Ready",
    val pendingTextPos: Pair<Float, Float>? = null,
    val selectedStrokeId: String? = null,
    val selectedStrokeIds: Set<String> = emptySet(),
    val selectedPointIndex: Int? = null,
    val selectedPoints: Set<Pair<String, Int>> = emptySet(),
    val multiPointSelect: Boolean = false,
    val selectAllActive: Boolean = false,
    val selectMode: SelectTargetMode = SelectTargetMode.AUTO,
    val bindPointsMode: BindPointsMode = BindPointsMode.SELECT,
    val referenceImageUri: String? = null,
    val referenceOpacity: Float = 0.35f,
    val showReferenceImage: Boolean = true,
    val referenceSelected: Boolean = false,
    val referenceOffsetX: Float = 0f,
    val referenceOffsetY: Float = 0f,
    val referenceScale: Float = 1f,
    val referenceRotationDeg: Float = 0f
)

class StudioViewModel(
    private val repository: OfflineStudioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val projects: StateFlow<List<ProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val leaderboard: StateFlow<List<LeaderboardEntity>> = repository.leaderboard
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val undoStack = ArrayDeque<StudioScene>()
    private val redoStack = ArrayDeque<StudioScene>()
    private var playbackJob: Job? = null
    private var autoSaveJob: Job? = null

    init {
        viewModelScope.launch {
            val rawLoaded = repository.ensureSeeded()
            val upgraded = if (SceneSerializer.isLegacyStarterRig(rawLoaded)) {
                val remade = SceneSerializer.createStarterScene(
                    templateId = rawLoaded.templateId,
                    title = rawLoaded.title
                ).copy(
                    projectId = rawLoaded.projectId,
                    startFrame = rawLoaded.startFrame,
                    totalFrames = rawLoaded.totalFrames,
                    fps = rawLoaded.fps,
                    infiniteExtend = rawLoaded.infiniteExtend
                )
                repository.saveScene(remade)
                remade
            } else rawLoaded
            val loaded = if (upgraded.templateId != "blank" && upgraded.bones.isNotEmpty()) {
                ensureCharacterBoneSwitches(upgraded)
            } else upgraded
            _uiState.update {
                it.copy(
                    scene = loaded,
                    currentFrame = loaded.startFrame.coerceAtLeast(0),
                    selectedLayerId = loaded.layers.firstOrNull { l -> l.type != LayerType.GROUP }?.id ?: loaded.layers.firstOrNull()?.id,
                    selectedBoneId = loaded.bones.firstOrNull()?.id
                )
            }
            delay(2000)
            _uiState.update { it.copy(showSplash = false) }
        }
    }

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun beginGestureSnapshot() {
        val current = _uiState.value.scene
        if (undoStack.lastOrNull() != current) {
            undoStack.addLast(current)
            if (undoStack.size > 30) undoStack.removeFirst()
            redoStack.clear()
            _uiState.update {
                it.copy(
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        }
    }

    private fun updateSceneLive(toast: String? = null, transform: (StudioScene) -> StudioScene) {
        val next = transform(_uiState.value.scene)
        _uiState.update {
            it.copy(
                scene = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = toast ?: it.statusMessage
            )
        }
        scheduleAutoSave(next)
    }

    private fun pushSceneUpdate(toast: String? = null, transform: (StudioScene) -> StudioScene) {
        val current = _uiState.value.scene
        val next = transform(current)
        if (next != current) {
            undoStack.addLast(current)
            if (undoStack.size > 30) undoStack.removeFirst()
            redoStack.clear()
        }
        _uiState.update {
            it.copy(
                scene = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = toast ?: it.statusMessage
            )
        }
        scheduleAutoSave(next)
    }

    private fun scheduleAutoSave(scene: StudioScene) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(850)
            repository.saveScene(scene)
            repository.updateLocalScore(
                projectTitle = scene.title,
                keyframesCount = scene.keyframes.size,
                bonesCount = scene.bones.size,
                smartBoneCount = scene.smartBones.size
            )
            _uiState.update { it.copy(lastAutoSaveLabel = "Auto-saved locally") }
        }
    }

    fun saveProjectNow() {
        val scene = _uiState.value.scene
        viewModelScope.launch {
            repository.saveScene(scene)
            repository.updateLocalScore(
                projectTitle = scene.title,
                keyframesCount = scene.keyframes.size,
                bonesCount = scene.bones.size,
                smartBoneCount = scene.smartBones.size
            )
            _uiState.update {
                it.copy(
                    lastAutoSaveLabel = "Saved on phone",
                    statusMessage = "Saved '${scene.title}' locally"
                )
            }
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _uiState.value.scene
        val prev = undoStack.removeLast()
        redoStack.addLast(current)
        _uiState.update {
            it.copy(
                scene = prev,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = "Undo"
            )
        }
        scheduleAutoSave(prev)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value.scene
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        _uiState.update {
            it.copy(
                scene = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = "Redo"
            )
        }
        scheduleAutoSave(next)
    }

    fun selectTool(tool: ToolType) {
        _uiState.update { state ->
            val openInspector = when (tool) {
                ToolType.LAYERS -> true
                ToolType.PARTICLES, ToolType.PHYSICS, ToolType.AUDIO, ToolType.SMART_BONE -> true
                else -> state.inspectorOpen
            }
            val nextTab = when (tool) {
                ToolType.LAYERS -> InspectorTab.LAYERS
                ToolType.BONE, ToolType.PIN_BONE, ToolType.REPARENT_BONE, ToolType.BONE_STRENGTH, ToolType.SMART_BONE, ToolType.BIND_POINTS -> InspectorTab.BONES
                ToolType.PHYSICS, ToolType.PARTICLES, ToolType.CAMERA, ToolType.SHAPES, ToolType.FILL -> InspectorTab.STYLES
                ToolType.AUDIO -> InspectorTab.ACTIONS
                else -> state.activeInspectorTab
            }
            state.copy(
                activeTool = tool,
                activeInspectorTab = nextTab,
                inspectorOpen = openInspector
            )
        }
    }

    fun setInspectorTab(tab: InspectorTab) {
        _uiState.update { it.copy(activeInspectorTab = tab, inspectorOpen = true) }
    }

    fun toggleInspector(force: Boolean? = null) {
        _uiState.update { it.copy(inspectorOpen = force ?: !it.inspectorOpen) }
    }

    fun toggleTimeline() {
        _uiState.update { it.copy(timelineExpanded = !it.timelineExpanded) }
    }

    fun openDialog(dialog: StudioDialog) {
        _uiState.update { it.copy(activeDialog = dialog) }
    }

    fun closeDialog() {
        _uiState.update { it.copy(activeDialog = StudioDialog.NONE, pendingTextPos = null) }
    }

    fun setLayerSearchQuery(q: String) {
        _uiState.update { it.copy(layerSearchQuery = q) }
    }

    fun selectLayer(id: String) {
        _uiState.update { it.copy(selectedLayerId = id) }
    }

    fun selectBone(id: String, preservePointSelection: Boolean = false) {
        _uiState.update {
            if (preservePointSelection) {
                it.copy(
                    selectedBoneId = id,
                    referenceSelected = false
                )
            } else {
                it.copy(
                    selectedBoneId = id,
                    selectedStrokeId = null,
                    selectedStrokeIds = emptySet(),
                    selectedPointIndex = null,
                    selectedPoints = emptySet(),
                    selectAllActive = false,
                    referenceSelected = false
                )
            }
        }
    }

    fun clearSelection() {
        _uiState.update {
            it.copy(
                selectedBoneId = null,
                selectedStrokeId = null,
                selectedStrokeIds = emptySet(),
                selectedPointIndex = null,
                selectedPoints = emptySet(),
                selectAllActive = false,
                referenceSelected = false,
                selectMode = if (it.selectMode == SelectTargetMode.ALL) SelectTargetMode.AUTO else it.selectMode
            )
        }
    }

    fun clearPointSelection() {
        _uiState.update {
            it.copy(
                selectedStrokeId = null,
                selectedStrokeIds = emptySet(),
                selectedPointIndex = null,
                selectedPoints = emptySet(),
                selectAllActive = false,
                statusMessage = "Cleared point selection"
            )
        }
    }

    fun setBindPointsMode(mode: BindPointsMode) {
        _uiState.update {
            it.copy(
                bindPointsMode = mode,
                statusMessage = when (mode) {
                    BindPointsMode.SELECT -> "Tap points or drag box to select points, then tap Bind Sel Pt"
                    BindPointsMode.BIND -> "Tap point or drag box to bind directly to selected bone"
                    BindPointsMode.UNBIND -> "Tap point or drag box to unbind from bone"
                }
            )
        }
    }

    fun toggleMultiPointSelect() {
        _uiState.update {
            val next = !it.multiPointSelect
            val seededPts = if (next) {
                buildSet {
                    addAll(it.selectedPoints)
                    if (it.selectedStrokeId != null && it.selectedPointIndex != null) {
                        add(it.selectedStrokeId to it.selectedPointIndex)
                    }
                }
            } else it.selectedPoints
            it.copy(
                multiPointSelect = next,
                selectMode = if (next) SelectTargetMode.MULTI_POINT else if (it.selectMode == SelectTargetMode.MULTI_POINT) SelectTargetMode.POINT else it.selectMode,
                selectedPoints = seededPts,
                selectAllActive = false,
                statusMessage = if (next) "Multi-Point Select ON — tap points to toggle or drag box" else "Multi-Point Select OFF"
            )
        }
    }

    fun selectAllPointsForBinding() {
        val st = _uiState.value
        val allIds = st.scene.layers
            .filter { it.visible && !it.locked && it.type == LayerType.VECTOR }
            .flatMap { it.strokes }
            .map { it.id }
            .toSet()
        val allPoints = st.scene.layers
            .filter { it.visible && !it.locked && it.type == LayerType.VECTOR }
            .flatMap { layer ->
                layer.strokes.flatMap { stroke ->
                    stroke.points.indices.map { idx -> stroke.id to idx }
                }
            }
            .toSet()
        _uiState.update {
            it.copy(
                selectAllActive = true,
                selectedStrokeIds = allIds,
                selectedStrokeId = allIds.firstOrNull(),
                selectedPointIndex = null,
                selectedPoints = allPoints,
                referenceSelected = false,
                statusMessage = "Selected all ${allPoints.size} points — pick a bone & tap Bind Sel Pt"
            )
        }
    }

    fun togglePointSelectionAt(stageX: Float, stageY: Float, maxDist: Float = 64f): Boolean {
        val st = _uiState.value
        val eval = currentEvaluatedScene(st)
        val candidateLayers = candidateVectorLayers(st)
        var bestDist = maxDist
        var bestLayerId: String? = null
        var bestStrokeId: String? = null
        var bestPointIndex: Int? = null

        candidateLayers.forEach { layer ->
            layer.strokes.forEach { stroke ->
                stroke.points.forEachIndexed { idx, pt ->
                    val (px, py) = resolvedPointStageCoords(pt, layer, eval)
                    val d = hypot(px - stageX, py - stageY)
                    if (d < bestDist) {
                        bestDist = d
                        bestLayerId = layer.id
                        bestStrokeId = stroke.id
                        bestPointIndex = idx
                    }
                }
            }
        }

        val hitStroke = bestStrokeId ?: return false
        val hitIdx = bestPointIndex ?: return false
        val key = hitStroke to hitIdx
        val currentPts = buildSet {
            addAll(st.selectedPoints)
            if (st.selectedStrokeId != null && st.selectedPointIndex != null) {
                add(st.selectedStrokeId to st.selectedPointIndex)
            }
        }
        val nextPts = if (key in currentPts) currentPts - key else currentPts + key
        val nextStrokeIds = nextPts.map { it.first }.toSet()
        _uiState.update {
            it.copy(
                selectedLayerId = bestLayerId ?: it.selectedLayerId,
                selectedPoints = nextPts,
                selectedStrokeIds = nextStrokeIds,
                selectedStrokeId = nextPts.firstOrNull()?.first,
                selectedPointIndex = if (nextPts.size == 1) nextPts.first().second else null,
                selectAllActive = false,
                referenceSelected = false,
                statusMessage = if (nextPts.isEmpty()) "No points selected" else "${nextPts.size} point(s) selected"
            )
        }
        return true
    }

    fun setSelectMode(mode: SelectTargetMode) {
        if (mode == SelectTargetMode.ALL) {
            selectAllVectors()
            return
        }
        _uiState.update { st ->
            val refAvail = st.referenceImageUri != null && st.showReferenceImage
            val isMultiPt = mode == SelectTargetMode.MULTI_POINT
            val seededPts = if (isMultiPt) {
                buildSet {
                    addAll(st.selectedPoints)
                    if (st.selectedStrokeId != null && st.selectedPointIndex != null) {
                        add(st.selectedStrokeId to st.selectedPointIndex)
                    }
                }
            } else st.selectedPoints
            st.copy(
                selectMode = mode,
                multiPointSelect = isMultiPt,
                selectAllActive = false,
                referenceSelected = if (mode == SelectTargetMode.REF_PIC) refAvail else false,
                selectedBoneId = if (mode == SelectTargetMode.REF_PIC) null else st.selectedBoneId,
                selectedStrokeId = if (mode == SelectTargetMode.REF_PIC) null else st.selectedStrokeId,
                selectedStrokeIds = if (mode == SelectTargetMode.REF_PIC) emptySet() else st.selectedStrokeIds,
                selectedPointIndex = if (mode == SelectTargetMode.REF_PIC) null else st.selectedPointIndex,
                selectedPoints = if (mode == SelectTargetMode.REF_PIC) emptySet() else seededPts,
                statusMessage = when (mode) {
                    SelectTargetMode.SHAPE -> "Select Shape mode — tap & drag any shape"
                    SelectTargetMode.POINT -> "Nearest Point mode — tap point or drag box"
                    SelectTargetMode.MULTI_POINT -> "Multi-Pt mode — tap points to add/remove, drag box to add, or drag selected points"
                    SelectTargetMode.REF_PIC -> if (refAvail) "Reference Picture selected — drag, scale, rotate" else "Load a Ref Pic first"
                    else -> null
                }
            )
        }
    }

    fun selectAllVectors() {
        val st = _uiState.value
        val allIds = st.scene.layers
            .filter { it.visible && !it.locked && it.type == LayerType.VECTOR }
            .flatMap { it.strokes }
            .map { it.id }
            .toSet()
        val allPoints = st.scene.layers
            .filter { it.visible && !it.locked && it.type == LayerType.VECTOR }
            .flatMap { layer ->
                layer.strokes.flatMap { stroke ->
                    stroke.points.indices.map { idx -> stroke.id to idx }
                }
            }
            .toSet()
        _uiState.update {
            it.copy(
                activeTool = ToolType.SELECT,
                selectMode = SelectTargetMode.ALL,
                selectAllActive = true,
                selectedStrokeIds = allIds,
                selectedStrokeId = allIds.firstOrNull(),
                selectedPointIndex = null,
                selectedPoints = allPoints,
                selectedBoneId = null,
                referenceSelected = false,
                statusMessage = "Selected all (${allPoints.size} points) — drag or bind to bone"
            )
        }
    }

    fun toggleSelectAll() {
        if (_uiState.value.selectAllActive) {
            clearSelection()
        } else {
            selectAllVectors()
        }
    }

    // View & Stage Toggles
    fun setStageTransform(zoom: Float, panX: Float, panY: Float) {
        if (!zoom.isFinite() || !panX.isFinite() || !panY.isFinite()) return
        _uiState.update {
            it.copy(
                stageZoom = zoom.coerceIn(0.35f, 4.0f),
                stagePanX = panX.coerceIn(-1200f, 1200f),
                stagePanY = panY.coerceIn(-900f, 900f)
            )
        }
    }

    fun zoomBy(factor: Float) {
        if (!factor.isFinite() || factor <= 0f) return
        _uiState.update {
            it.copy(stageZoom = (it.stageZoom * factor).coerceIn(0.35f, 4.0f))
        }
    }

    fun resetStageView() {
        _uiState.update { it.copy(stageZoom = 1f, stagePanX = 0f, stagePanY = 0f) }
    }

    fun setReferenceImage(uri: Uri?) {
        _uiState.update {
            it.copy(
                referenceImageUri = uri?.toString(),
                showReferenceImage = uri != null,
                referenceSelected = uri != null,
                referenceOffsetX = 0f,
                referenceOffsetY = 0f,
                referenceScale = 1f,
                referenceRotationDeg = 0f,
                statusMessage = if (uri != null) "Reference picture loaded — drag or use handles to adjust" else "Reference picture cleared"
            )
        }
    }

    fun selectReferenceImage(selected: Boolean = true) {
        _uiState.update { st ->
            if (st.referenceImageUri == null) return@update st
            st.copy(
                showReferenceImage = if (selected) true else st.showReferenceImage,
                referenceSelected = selected,
                selectAllActive = false,
                selectedBoneId = if (selected) null else st.selectedBoneId,
                selectedStrokeId = if (selected) null else st.selectedStrokeId,
                selectedStrokeIds = if (selected) emptySet() else st.selectedStrokeIds,
                selectedPointIndex = if (selected) null else st.selectedPointIndex
            )
        }
    }

    fun moveReferenceImage(dx: Float, dy: Float) {
        _uiState.update {
            it.copy(
                referenceOffsetX = (it.referenceOffsetX + dx).coerceIn(-1600f, 1600f),
                referenceOffsetY = (it.referenceOffsetY + dy).coerceIn(-1000f, 1000f)
            )
        }
    }

    fun setReferenceScale(scale: Float) {
        _uiState.update { it.copy(referenceScale = scale.coerceIn(0.15f, 4.0f)) }
    }

    fun scaleReferenceImage(factor: Float) {
        _uiState.update { it.copy(referenceScale = (it.referenceScale * factor).coerceIn(0.15f, 4.0f)) }
    }

    fun setReferenceRotation(deg: Float) {
        val norm = ((deg + 180f) % 360f + 360f) % 360f - 180f
        _uiState.update { it.copy(referenceRotationDeg = norm) }
    }

    fun rotateReferenceImage(deltaDeg: Float) {
        setReferenceRotation(_uiState.value.referenceRotationDeg + deltaDeg)
    }

    fun resetReferenceTransform() {
        _uiState.update {
            it.copy(
                referenceOffsetX = 0f,
                referenceOffsetY = 0f,
                referenceScale = 1f,
                referenceRotationDeg = 0f,
                referenceOpacity = 0.35f,
                statusMessage = "Reset reference picture"
            )
        }
    }

    fun toggleReferenceImage() {
        _uiState.update {
            if (it.referenceImageUri == null) it
            else {
                val nextShow = !it.showReferenceImage
                it.copy(
                    showReferenceImage = nextShow,
                    referenceSelected = if (!nextShow) false else it.referenceSelected
                )
            }
        }
    }

    fun setReferenceOpacity(opacity: Float) {
        _uiState.update { it.copy(referenceOpacity = opacity.coerceIn(0.08f, 1.0f)) }
    }

    fun cycleReferenceOpacity() {
        _uiState.update {
            val next = when {
                it.referenceOpacity < 0.30f -> 0.45f
                it.referenceOpacity < 0.60f -> 0.70f
                it.referenceOpacity < 0.85f -> 0.90f
                else -> 0.25f
            }
            it.copy(referenceOpacity = next)
        }
    }

    fun clearReferenceImage() {
        _uiState.update {
            it.copy(
                referenceImageUri = null,
                showReferenceImage = false,
                referenceSelected = false,
                referenceOffsetX = 0f,
                referenceOffsetY = 0f,
                referenceScale = 1f,
                referenceRotationDeg = 0f,
                selectMode = if (it.selectMode == SelectTargetMode.REF_PIC) SelectTargetMode.AUTO else it.selectMode,
                statusMessage = "Removed reference picture"
            )
        }
    }

    fun toggleGrid() = _uiState.update { it.copy(gridEnabled = !it.gridEnabled) }
    fun toggleOnionSkin() = _uiState.update { it.copy(onionSkinEnabled = !it.onionSkinEnabled) }
    fun toggleGuides() = _uiState.update { it.copy(guidesEnabled = !it.guidesEnabled) }
    fun toggleSafeArea() = _uiState.update { it.copy(safeAreaEnabled = !it.safeAreaEnabled) }
    fun toggleAutoKeyframe() = _uiState.update { it.copy(autoKeyframeEnabled = !it.autoKeyframeEnabled) }
    fun toggleAutoParentBone() = _uiState.update { it.copy(autoParentBone = !it.autoParentBone) }

    // Styles & Drawing options
    fun setShapeKind(kind: ShapeKind) = _uiState.update { it.copy(selectedShapeKind = kind) }
    fun setFillStyle(style: FillStyle) = _uiState.update { it.copy(activeFillStyle = style) }
    fun setBooleanOp(op: BooleanOp) = _uiState.update { it.copy(activeBooleanOp = op) }
    fun setActiveStrokeMaskRole(role: StrokeMaskRole) = _uiState.update {
        it.copy(
            activeStrokeMaskRole = role,
            statusMessage = "New shapes set to: ${role.label}"
        )
    }

    fun setSelectedStrokesMaskRole(role: StrokeMaskRole) {
        val st = _uiState.value
        val targetIds = st.selectedStrokeIds.ifEmpty { listOfNotNull(st.selectedStrokeId).toSet() }
        if (targetIds.isEmpty()) {
            setActiveStrokeMaskRole(role)
            return
        }
        pushSceneUpdate("Shape masking: ${role.label}") { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (l.locked || l.type != LayerType.VECTOR) l
                else l.copy(strokes = l.strokes.map { s ->
                    if (s.id !in targetIds) s
                    else s.copy(
                        maskRole = role,
                        closed = if (role != StrokeMaskRole.NORMAL) true else s.closed
                    )
                })
            })
        }
    }
    fun setStrokeColor(hex: Long) = _uiState.update {
        val nextRecent = (listOf(hex) + it.recentColors.filterNot { c -> c == hex }).take(16)
        it.copy(strokeColorHex = hex, recentColors = nextRecent)
    }
    fun setFillColor(hex: Long) = _uiState.update {
        val nextRecent = (listOf(hex) + it.recentColors.filterNot { c -> c == hex }).take(16)
        it.copy(fillColorHex = hex, recentColors = nextRecent)
    }
    fun setFillSecondaryColor(hex: Long) = _uiState.update {
        val nextRecent = (listOf(hex) + it.recentColors.filterNot { c -> c == hex }).take(16)
        it.copy(fillSecondaryColorHex = hex, recentColors = nextRecent)
    }

    fun openColorPicker(target: ColorPickerTarget = ColorPickerTarget.FILL) {
        _uiState.update { it.copy(colorPickerTarget = target, activeDialog = StudioDialog.COLOR_PICKER) }
    }

    fun applyPickedColor(target: ColorPickerTarget, hex: Long, applyToSelectedShapes: Boolean = false) {
        _uiState.update { st ->
            val nextRecent = (listOf(hex) + st.recentColors.filterNot { c -> c == hex }).take(16)
            when (target) {
                ColorPickerTarget.FILL -> st.copy(fillColorHex = hex, recentColors = nextRecent)
                ColorPickerTarget.STROKE -> st.copy(strokeColorHex = hex, recentColors = nextRecent)
                ColorPickerTarget.FILL_SECONDARY -> st.copy(fillSecondaryColorHex = hex, recentColors = nextRecent)
            }
        }
        if (applyToSelectedShapes) {
            val st = _uiState.value
            val targetIds = st.selectedStrokeIds.ifEmpty { listOfNotNull(st.selectedStrokeId).toSet() }
            if (targetIds.isNotEmpty()) {
                pushSceneUpdate("Updated ${target.label}") { sc ->
                    sc.copy(layers = sc.layers.map { l ->
                        if (l.locked || l.type != LayerType.VECTOR) l
                        else l.copy(strokes = l.strokes.map { s ->
                            if (s.id !in targetIds) s
                            else when (target) {
                                ColorPickerTarget.FILL -> s.copy(fillColorHex = hex)
                                ColorPickerTarget.STROKE -> s.copy(strokeColorHex = hex)
                                ColorPickerTarget.FILL_SECONDARY -> s.copy(fillSecondaryColorHex = hex)
                            }
                        })
                    })
                }
            }
        }
    }

    fun setStrokeWidth(w: Float) = _uiState.update { it.copy(strokeWidth = w.coerceIn(1f, 50f)) }
    fun setSmoothness(s: Float) = _uiState.update { it.copy(smoothness = s.coerceIn(0f, 10f)) }
    fun toggleLineCapRound() = _uiState.update { it.copy(lineCapRound = !it.lineCapRound) }

    fun addVectorStroke(stroke: VectorStroke) {
        val cleanPoints = stroke.points.filter { it.x.isFinite() && it.y.isFinite() }
        if (cleanPoints.isEmpty()) return
        val safeStroke = stroke.copy(
            points = cleanPoints,
            strokeWidth = stroke.strokeWidth.coerceIn(1f, 80f)
        )
        val layerId = _uiState.value.selectedLayerId
        val targetLayer = layerId?.let { id -> _uiState.value.scene.layers.firstOrNull { it.id == id } }
        if (targetLayer == null || targetLayer.locked || targetLayer.type != LayerType.VECTOR) {
            // Auto-create or pick first unlocked vector layer
            val unlocked = _uiState.value.scene.layers.firstOrNull { !it.locked && it.type == LayerType.VECTOR }
            if (unlocked == null) {
                val newLayer = StudioLayer(id = UUID.randomUUID().toString(), name = "Vector Layer", type = LayerType.VECTOR, strokes = listOf(safeStroke))
                pushSceneUpdate("Created Vector Layer") { sc -> sc.copy(layers = sc.layers + newLayer) }
                _uiState.update { it.copy(selectedLayerId = newLayer.id) }
            } else {
                pushSceneUpdate { sc ->
                    sc.copy(layers = sc.layers.map { if (it.id == unlocked.id) it.copy(strokes = it.strokes + safeStroke) else it })
                }
                _uiState.update { it.copy(selectedLayerId = unlocked.id) }
            }
            return
        }
        pushSceneUpdate { sc ->
            sc.copy(layers = sc.layers.map { if (it.id == layerId) it.copy(strokes = it.strokes + safeStroke) else it })
        }
    }

    fun requestTextPlacement(x: Float, y: Float) {
        if (!x.isFinite() || !y.isFinite()) return
        _uiState.update { it.copy(pendingTextPos = x to y, activeDialog = StudioDialog.TEXT_TOOL) }
    }

    fun commitTextStroke(text: String) {
        val pos = _uiState.value.pendingTextPos ?: (760f to 540f)
        val st = _uiState.value
        addVectorStroke(
            VectorStroke(
                id = UUID.randomUUID().toString(),
                shapeKind = ShapeKind.TEXT,
                points = listOf(VectorPoint(pos.first, pos.second)),
                strokeColorHex = st.strokeColorHex,
                fillColorHex = st.fillColorHex,
                strokeWidth = st.strokeWidth,
                textContent = text
            )
        )
        closeDialog()
    }

    fun eraseNearPoint(stageX: Float, stageY: Float) {
        if (!stageX.isFinite() || !stageY.isFinite()) return
        val layerId = _uiState.value.selectedLayerId ?: return
        val layer = _uiState.value.scene.layers.firstOrNull { it.id == layerId } ?: return
        if (layer.locked) return
        val remaining = layer.strokes.filterNot { stroke ->
            stroke.points.any { hypot(it.x - stageX, it.y - stageY) < 42f }
        }
        if (remaining.size != layer.strokes.size) {
            updateSceneLive("Erased stroke") { sc ->
                sc.copy(layers = sc.layers.map { if (it.id == layerId) it.copy(strokes = remaining) else it })
            }
        }
    }

    fun addPoint(stagePt: Offset) {
        val st = _uiState.value
        val currentLayer = st.scene.layers.firstOrNull { it.id == st.selectedLayerId }
        val targetLayer = if (currentLayer != null && !currentLayer.locked && currentLayer.type == LayerType.VECTOR) {
            currentLayer
        } else {
            st.scene.layers.firstOrNull { !it.locked && it.type == LayerType.VECTOR }
        }

        val newPt = VectorPoint(stagePt.x, stagePt.y, curvature = 0.6f)
        if (targetLayer == null) {
            val newStroke = VectorStroke(
                id = UUID.randomUUID().toString(),
                shapeKind = ShapeKind.FREEHAND,
                points = listOf(newPt),
                strokeColorHex = st.strokeColorHex,
                fillColorHex = st.fillColorHex,
                fillSecondaryColorHex = st.fillSecondaryColorHex,
                fillStyle = st.activeFillStyle,
                strokeWidth = st.strokeWidth,
                smoothness = st.smoothness,
                lineCapRound = st.lineCapRound,
                booleanOp = st.activeBooleanOp,
                closed = false
            )
            val newLayer = StudioLayer(
                id = UUID.randomUUID().toString(),
                name = "Vector ${st.scene.layers.size + 1}",
                type = LayerType.VECTOR,
                strokes = listOf(newStroke)
            )
            pushSceneUpdate("Added point in new Vector Layer") { sc ->
                sc.copy(layers = sc.layers + newLayer)
            }
            _uiState.update {
                it.copy(
                    selectedLayerId = newLayer.id,
                    selectedStrokeId = newStroke.id,
                    selectedPointIndex = 0,
                    selectedBoneId = null
                )
            }
            return
        }

        val selectedStroke = targetLayer.strokes.firstOrNull {
            it.id == st.selectedStrokeId &&
                (it.shapeKind == ShapeKind.FREEHAND || it.shapeKind == ShapeKind.LINE)
        }
        val appendTarget = selectedStroke ?: targetLayer.strokes.lastOrNull {
            it.shapeKind == ShapeKind.FREEHAND || it.shapeKind == ShapeKind.LINE
        }

        if (appendTarget != null) {
            val updatedStroke = appendTarget.copy(points = appendTarget.points + newPt)
            val newPointIdx = updatedStroke.points.lastIndex
            pushSceneUpdate("Added vector point") { sc ->
                sc.copy(layers = sc.layers.map { l ->
                    if (l.id == targetLayer.id) {
                        l.copy(strokes = l.strokes.map { s -> if (s.id == appendTarget.id) updatedStroke else s })
                    } else l
                })
            }
            _uiState.update {
                it.copy(
                    selectedLayerId = targetLayer.id,
                    selectedStrokeId = updatedStroke.id,
                    selectedPointIndex = newPointIdx,
                    selectedBoneId = null
                )
            }
        } else {
            val newStroke = VectorStroke(
                id = UUID.randomUUID().toString(),
                shapeKind = ShapeKind.FREEHAND,
                points = listOf(newPt),
                strokeColorHex = st.strokeColorHex,
                fillColorHex = st.fillColorHex,
                fillSecondaryColorHex = st.fillSecondaryColorHex,
                fillStyle = st.activeFillStyle,
                strokeWidth = st.strokeWidth,
                smoothness = st.smoothness,
                lineCapRound = st.lineCapRound,
                booleanOp = st.activeBooleanOp,
                closed = false
            )
            pushSceneUpdate("Added vector point") { sc ->
                sc.copy(layers = sc.layers.map { l ->
                    if (l.id == targetLayer.id) l.copy(strokes = l.strokes + newStroke) else l
                })
            }
            _uiState.update {
                it.copy(
                    selectedLayerId = targetLayer.id,
                    selectedStrokeId = newStroke.id,
                    selectedPointIndex = 0,
                    selectedBoneId = null
                )
            }
        }
    }

    fun addPointNearStroke(stageX: Float, stageY: Float) {
        addPoint(Offset(stageX, stageY))
    }

    private fun currentEvaluatedScene(st: StudioUiState = _uiState.value): EvaluatedScene {
        val actionName = st.playingActionId?.let { id -> st.scene.actions.firstOrNull { it.id == id }?.name }
        return SceneEvaluator.evaluate(st.scene, st.currentFrame, actionName, st.physicsTick)
    }

    private fun resolvedPointStageCoords(
        pt: VectorPoint,
        layer: StudioLayer,
        eval: EvaluatedScene
    ): Pair<Float, Float> {
        val (dx, dy) = eval.layerOffsets[layer.id] ?: (layer.translateX to layer.translateY)
        val boundBone = eval.bones.values.firstOrNull { it.bone.boundLayerId == layer.id }
        val (rx, ry) = SceneEvaluator.resolveVectorPoint(pt, eval.bones, boundBone)
        return (rx + dx) to (ry + dy)
    }

    private fun shiftPoint(
        pt: VectorPoint,
        dx: Float,
        dy: Float,
        eval: EvaluatedScene,
        layerBoundBone: EvaluatedBone?
    ): VectorPoint {
        val boneId = pt.boundBoneId
        if (boneId != null) {
            val eb = eval.bones[boneId]
            if (eb != null) {
                val (wx, wy) = SceneEvaluator.resolveVectorPoint(pt, eval.bones, layerBoundBone)
                val newWx = wx + dx
                val newWy = wy + dy
                val (lx, ly) = SceneEvaluator.toBoneLocalCoords(newWx, newWy, eb)
                return pt.copy(x = newWx, y = newWy, bindLocalX = lx, bindLocalY = ly)
            }
        }
        return pt.copy(x = pt.x + dx, y = pt.y + dy)
    }

    fun findNearestPointAt(stageX: Float, stageY: Float, maxDist: Float = 64f): Triple<String, String, Int>? {
        val st = _uiState.value
        val eval = currentEvaluatedScene(st)
        val candidateLayers = candidateVectorLayers(st)
        var bestDist = maxDist
        var bestLayerId: String? = null
        var bestStrokeId: String? = null
        var bestPointIndex: Int? = null

        candidateLayers.forEach { layer ->
            layer.strokes.forEach { stroke ->
                stroke.points.forEachIndexed { idx, pt ->
                    val (px, py) = resolvedPointStageCoords(pt, layer, eval)
                    val d = hypot(px - stageX, py - stageY)
                    if (d < bestDist) {
                        bestDist = d
                        bestLayerId = layer.id
                        bestStrokeId = stroke.id
                        bestPointIndex = idx
                    }
                }
            }
        }
        val lid = bestLayerId ?: return null
        val sid = bestStrokeId ?: return null
        val pidx = bestPointIndex ?: return null
        return Triple(lid, sid, pidx)
    }

    fun selectPointAdditive(layerId: String, strokeId: String, pointIndex: Int) {
        val key = strokeId to pointIndex
        _uiState.update { st ->
            val nextPts = buildSet {
                addAll(st.selectedPoints)
                if (st.selectedStrokeId != null && st.selectedPointIndex != null) {
                    add(st.selectedStrokeId to st.selectedPointIndex)
                }
                add(key)
            }
            val nextStrokeIds = nextPts.map { it.first }.toSet()
            st.copy(
                selectedLayerId = layerId,
                selectedPoints = nextPts,
                selectedStrokeIds = nextStrokeIds,
                selectedStrokeId = strokeId,
                selectedPointIndex = if (nextPts.size == 1) pointIndex else null,
                selectAllActive = false,
                referenceSelected = false,
                statusMessage = "${nextPts.size} point(s) selected"
            )
        }
    }

    fun deselectPoint(strokeId: String, pointIndex: Int) {
        val key = strokeId to pointIndex
        _uiState.update { st ->
            val currentPts = buildSet {
                addAll(st.selectedPoints)
                if (st.selectedStrokeId != null && st.selectedPointIndex != null) {
                    add(st.selectedStrokeId to st.selectedPointIndex)
                }
            }
            val nextPts = currentPts - key
            val nextStrokeIds = nextPts.map { it.first }.toSet()
            st.copy(
                selectedPoints = nextPts,
                selectedStrokeIds = nextStrokeIds,
                selectedStrokeId = nextPts.firstOrNull()?.first,
                selectedPointIndex = if (nextPts.size == 1) nextPts.first().second else null,
                selectAllActive = false,
                referenceSelected = false,
                statusMessage = if (nextPts.isEmpty()) "No points selected" else "${nextPts.size} point(s) selected"
            )
        }
    }

    fun selectNearestPoint(stageX: Float, stageY: Float, maxDist: Float = 220f): Boolean {
        val hit = findNearestPointAt(stageX, stageY, maxDist) ?: return false
        val (bestLayerId, bestStrokeId, bestPointIndex) = hit
        val key = bestStrokeId to bestPointIndex
        _uiState.update {
            val nextPts = if (it.multiPointSelect || it.selectMode == SelectTargetMode.MULTI_POINT) {
                buildSet {
                    addAll(it.selectedPoints)
                    if (it.selectedStrokeId != null && it.selectedPointIndex != null) {
                        add(it.selectedStrokeId to it.selectedPointIndex)
                    }
                    add(key)
                }
            } else setOf(key)
            val nextStrokeIds = nextPts.map { p -> p.first }.toSet()
            it.copy(
                selectedLayerId = bestLayerId,
                selectedStrokeId = bestStrokeId,
                selectedStrokeIds = nextStrokeIds,
                selectedPointIndex = if (nextPts.size == 1) bestPointIndex else null,
                selectedPoints = nextPts,
                selectAllActive = false,
                referenceSelected = false
            )
        }
        return true
    }

    fun selectStrokeOrPoint(
        stageX: Float,
        stageY: Float,
        mode: SelectTargetMode = _uiState.value.selectMode
    ): Boolean {
        val st = _uiState.value
        val eval = currentEvaluatedScene(st)
        val candidateLayers = candidateVectorLayers(st)

        // If user already has multi-point selection and taps near one of them, keep it for dragging
        if (st.selectedPoints.size > 1 && mode != SelectTargetMode.SHAPE) {
            val tappedSelectedPt = candidateLayers.any { layer ->
                layer.strokes.any { s ->
                    s.points.withIndex().any { (idx, pt) ->
                        (s.id to idx) in st.selectedPoints && run {
                            val (px, py) = resolvedPointStageCoords(pt, layer, eval)
                            hypot(px - stageX, py - stageY) < 64f
                        }
                    }
                }
            }
            if (tappedSelectedPt) return true
        }

        // If user already has multi-selection and taps inside one of the selected strokes, keep group selection for dragging
        if (st.selectedStrokeIds.size > 1 && mode != SelectTargetMode.POINT && mode != SelectTargetMode.MULTI_POINT) {
            val tappedInGroup = candidateLayers.any { layer ->
                layer.strokes.any { s -> s.id in st.selectedStrokeIds && distanceToStroke(s, layer, eval, stageX, stageY) < 65f }
            }
            if (tappedInGroup) return true
        }

        if (mode == SelectTargetMode.POINT || mode == SelectTargetMode.MULTI_POINT) {
            return selectNearestPoint(stageX, stageY, maxDist = if (mode == SelectTargetMode.MULTI_POINT) 64f else 90f)
        }

        // 1. Check exact nearest vector control point (skip if explicitly in SHAPE mode)
        if (mode != SelectTargetMode.SHAPE) {
            val pointRadius = if (st.selectedStrokeId != null) 70f else 55f
            if (selectNearestPoint(stageX, stageY, maxDist = pointRadius)) {
                return true
            }
        }

        // 2. Check shapes / stroke segments & closed shape interiors
        var bestStrokeDist = 85f
        var bestLayerId: String? = null
        var bestStrokeId: String? = null
        candidateLayers.forEach { layer ->
            layer.strokes.forEach { stroke ->
                val d = distanceToStroke(stroke, layer, eval, stageX, stageY)
                if (d < bestStrokeDist) {
                    bestStrokeDist = d
                    bestLayerId = layer.id
                    bestStrokeId = stroke.id
                }
            }
        }

        if (bestLayerId != null && bestStrokeId != null) {
            _uiState.update {
                it.copy(
                    selectedLayerId = bestLayerId,
                    selectedStrokeId = bestStrokeId,
                    selectedStrokeIds = setOf(bestStrokeId!!),
                    selectedPointIndex = null,
                    selectedPoints = emptySet(),
                    selectAllActive = false,
                    referenceSelected = false
                )
            }
            return true
        }

        // 3. Fallback: grab nearest point within wider radius in AUTO mode
        if (mode == SelectTargetMode.AUTO) {
            return selectNearestPoint(stageX, stageY, maxDist = 150f)
        }

        return false
    }

    fun selectPointsInMarquee(minX: Float, minY: Float, maxX: Float, maxY: Float, additive: Boolean = false) {
        val st = _uiState.value
        val eval = currentEvaluatedScene(st)
        val candidateLayers = candidateVectorLayers(st)
        val hitPoints = mutableSetOf<Pair<String, Int>>()
        var firstHitLayerId: String? = null

        candidateLayers.forEach { layer ->
            layer.strokes.forEach { stroke ->
                stroke.points.forEachIndexed { idx, pt ->
                    val (px, py) = resolvedPointStageCoords(pt, layer, eval)
                    if (px in minX..maxX && py in minY..maxY) {
                        hitPoints.add(stroke.id to idx)
                        if (firstHitLayerId == null) firstHitLayerId = layer.id
                    }
                }
            }
        }

        _uiState.update {
            val nextPts = if (additive) {
                buildSet {
                    addAll(it.selectedPoints)
                    if (it.selectedStrokeId != null && it.selectedPointIndex != null) {
                        add(it.selectedStrokeId to it.selectedPointIndex)
                    }
                    addAll(hitPoints)
                }
            } else {
                hitPoints
            }
            val nextStrokes = nextPts.map { p -> p.first }.toSet()
            it.copy(
                selectedLayerId = firstHitLayerId ?: it.selectedLayerId,
                selectedStrokeIds = nextStrokes,
                selectedStrokeId = nextPts.firstOrNull()?.first,
                selectedPointIndex = if (nextPts.size == 1) nextPts.first().second else null,
                selectedPoints = nextPts,
                selectAllActive = false,
                referenceSelected = false,
                statusMessage = if (nextPts.isNotEmpty()) "${nextPts.size} point(s) selected" else "No points in box"
            )
        }
    }

    fun selectStrokesInMarquee(minX: Float, minY: Float, maxX: Float, maxY: Float) {
        val st = _uiState.value
        val eval = currentEvaluatedScene(st)
        val candidateLayers = candidateVectorLayers(st)
        val hitIds = mutableSetOf<String>()
        var firstHitLayerId: String? = null

        candidateLayers.forEach { layer ->
            layer.strokes.forEach { stroke ->
                val resolved = stroke.points.map { resolvedPointStageCoords(it, layer, eval) }
                val intersects = resolved.any { (px, py) ->
                    px in minX..maxX && py in minY..maxY
                } || run {
                    if (resolved.isEmpty()) false
                    else {
                        val sMinX = resolved.minOf { it.first }
                        val sMaxX = resolved.maxOf { it.first }
                        val sMinY = resolved.minOf { it.second }
                        val sMaxY = resolved.maxOf { it.second }
                        sMaxX >= minX && sMinX <= maxX && sMaxY >= minY && sMinY <= maxY
                    }
                }
                if (intersects) {
                    hitIds.add(stroke.id)
                    if (firstHitLayerId == null) firstHitLayerId = layer.id
                }
            }
        }

        _uiState.update {
            it.copy(
                selectedLayerId = firstHitLayerId ?: it.selectedLayerId,
                selectedStrokeIds = hitIds,
                selectedStrokeId = hitIds.firstOrNull(),
                selectedPointIndex = null,
                selectedPoints = emptySet(),
                selectAllActive = false,
                referenceSelected = false,
                statusMessage = if (hitIds.isNotEmpty()) "Selected ${hitIds.size} shapes" else it.statusMessage
            )
        }
    }

    fun moveSelectedStrokeOrPoint(dx: Float, dy: Float) {
        val st = _uiState.value
        if (st.selectAllActive) {
            moveAllVectors(dx, dy)
            return
        }
        val eval = currentEvaluatedScene(st)
        if (st.selectedPoints.isNotEmpty()) {
            updateSceneLive { sc ->
                sc.copy(layers = sc.layers.map { l ->
                    if (l.locked || l.type != LayerType.VECTOR) l
                    else {
                        val boundBone = eval.bones.values.firstOrNull { it.bone.boundLayerId == l.id }
                        l.copy(strokes = l.strokes.map { s ->
                            s.copy(points = s.points.mapIndexed { idx, p ->
                                if ((s.id to idx) in st.selectedPoints) shiftPoint(p, dx, dy, eval, boundBone) else p
                            })
                        })
                    }
                })
            }
            return
        }

        val ptIndex = st.selectedPointIndex
        val primaryStrokeId = st.selectedStrokeId
        if (ptIndex != null && primaryStrokeId != null) {
            val layerId = st.selectedLayerId ?: return
            val layer = st.scene.layers.firstOrNull { it.id == layerId } ?: return
            if (layer.locked) return
            val boundBone = eval.bones.values.firstOrNull { it.bone.boundLayerId == layer.id }
            updateSceneLive { sc ->
                sc.copy(layers = sc.layers.map { l ->
                    if (l.id != layerId) l
                    else l.copy(strokes = l.strokes.map { s ->
                        if (s.id != primaryStrokeId || ptIndex !in s.points.indices) s
                        else {
                            val pts = s.points.toMutableList()
                            pts[ptIndex] = shiftPoint(pts[ptIndex], dx, dy, eval, boundBone)
                            s.copy(points = pts)
                        }
                    })
                })
            }
            return
        }

        val targetIds = st.selectedStrokeIds.ifEmpty {
            listOfNotNull(primaryStrokeId).toSet()
        }
        if (targetIds.isEmpty()) return

        updateSceneLive { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (l.locked || l.type != LayerType.VECTOR) l
                else {
                    val boundBone = eval.bones.values.firstOrNull { it.bone.boundLayerId == l.id }
                    l.copy(strokes = l.strokes.map { s ->
                        if (s.id !in targetIds) s
                        else s.copy(points = s.points.map { p -> shiftPoint(p, dx, dy, eval, boundBone) })
                    })
                }
            })
        }
    }

    fun moveAllVectors(dx: Float, dy: Float) {
        val eval = currentEvaluatedScene()
        updateSceneLive { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (!l.visible || l.locked || l.type != LayerType.VECTOR) l
                else {
                    val boundBone = eval.bones.values.firstOrNull { it.bone.boundLayerId == l.id }
                    l.copy(strokes = l.strokes.map { s ->
                        s.copy(points = s.points.map { p -> shiftPoint(p, dx, dy, eval, boundBone) })
                    })
                }
            })
        }
    }

    private fun candidateVectorLayers(st: StudioUiState): List<StudioLayer> {
        return buildList {
            st.scene.layers.firstOrNull {
                it.id == st.selectedLayerId && it.visible && !it.locked && it.type == LayerType.VECTOR
            }?.let { add(it) }
            st.scene.layers.forEach { layer ->
                if (layer.id != st.selectedLayerId && layer.visible && !layer.locked && layer.type == LayerType.VECTOR) {
                    add(layer)
                }
            }
        }
    }

    private fun distanceToStroke(stroke: VectorStroke, layer: StudioLayer, eval: EvaluatedScene, px: Float, py: Float): Float {
        if (stroke.points.isEmpty()) return Float.MAX_VALUE
        val pts = stroke.points.map { resolvedPointStageCoords(it, layer, eval) }
        if (stroke.shapeKind == ShapeKind.TEXT) {
            val (tx, ty) = pts.first()
            val fontSize = (stroke.strokeWidth * 6f).coerceIn(28f, 100f)
            val estW = (stroke.textContent.ifBlank { "Toonzity" }.length * fontSize * 0.62f).coerceAtLeast(80f)
            val estH = fontSize * 1.35f
            if (px in (tx - 24f)..(tx + estW + 24f) && py in (ty - 24f)..(ty + estH + 24f)) {
                return 0f
            }
            return hypot(tx - px, ty - py)
        }
        if (pts.size == 1) {
            val (sx, sy) = pts.first()
            return hypot(sx - px, sy - py)
        }
        if (stroke.closed || stroke.shapeKind == ShapeKind.RECT || stroke.shapeKind == ShapeKind.ELLIPSE ||
            stroke.shapeKind == ShapeKind.STAR || stroke.shapeKind == ShapeKind.POLYGON
        ) {
            val minX = pts.minOf { it.first } - 28f
            val maxX = pts.maxOf { it.first } + 28f
            val minY = pts.minOf { it.second } - 28f
            val maxY = pts.maxOf { it.second } + 28f
            if (px in minX..maxX && py in minY..maxY) return 0f
        }
        var minDist = Float.MAX_VALUE
        for (i in 0 until pts.lastIndex) {
            val a = pts[i]
            val b = pts[i + 1]
            minDist = minOf(minDist, pointToSegmentDist(px, py, a.first, a.second, b.first, b.second))
        }
        if (stroke.closed && pts.size > 2) {
            val a = pts.last()
            val b = pts.first()
            minDist = minOf(minDist, pointToSegmentDist(px, py, a.first, a.second, b.first, b.second))
        }
        return minDist
    }

    private fun pointToSegmentDist(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq < 0.0001f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }

    fun nudgeNearestPoint(stageX: Float, stageY: Float, dx: Float, dy: Float) {
        val st = _uiState.value
        val eval = currentEvaluatedScene(st)
        val candidateLayers = candidateVectorLayers(st)
        var bestDist = 140f
        var bestLayerId: String? = null
        var bestStrokeId: String? = null
        var bestIdx = -1

        candidateLayers.forEach { layer ->
            layer.strokes.forEach { stroke ->
                stroke.points.forEachIndexed { idx, pt ->
                    val (px, py) = resolvedPointStageCoords(pt, layer, eval)
                    val d = hypot(px - stageX, py - stageY)
                    if (d < bestDist) {
                        bestDist = d
                        bestLayerId = layer.id
                        bestStrokeId = stroke.id
                        bestIdx = idx
                    }
                }
            }
        }

        if (bestLayerId != null && bestStrokeId != null && bestIdx >= 0) {
            updateSceneLive { sc ->
                sc.copy(layers = sc.layers.map { l ->
                    if (l.id != bestLayerId) l
                    else {
                        val boundBone = eval.bones.values.firstOrNull { it.bone.boundLayerId == l.id }
                        l.copy(strokes = l.strokes.map { s ->
                            if (s.id != bestStrokeId) s
                            else {
                                val pts = s.points.toMutableList()
                                pts[bestIdx] = shiftPoint(pts[bestIdx], dx, dy, eval, boundBone)
                                s.copy(points = pts)
                            }
                        })
                    }
                })
            }
        }
    }

    fun applyFillNearPoint(stageX: Float, stageY: Float) {
        val layerId = _uiState.value.selectedLayerId ?: return
        val st = _uiState.value
        val layer = st.scene.layers.firstOrNull { it.id == layerId } ?: return
        if (layer.locked) return
        val updated = layer.strokes.map { stroke ->
            if (stroke.points.any { hypot(it.x - stageX, it.y - stageY) < 120f }) {
                stroke.copy(
                    fillColorHex = st.fillColorHex,
                    fillSecondaryColorHex = st.fillSecondaryColorHex,
                    fillStyle = st.activeFillStyle,
                    closed = true
                )
            } else stroke
        }
        pushSceneUpdate("Applied fill") { sc ->
            sc.copy(layers = sc.layers.map { if (it.id == layerId) it.copy(strokes = updated) else it })
        }
    }

    fun pickColorNearPoint(stageX: Float, stageY: Float) {
        val strokes = _uiState.value.scene.layers.flatMap { it.strokes }
        val hit = strokes.firstOrNull { s -> s.points.any { hypot(it.x - stageX, it.y - stageY) < 110f } }
        if (hit != null) {
            _uiState.update {
                it.copy(
                    fillColorHex = hit.fillColorHex,
                    strokeColorHex = hit.strokeColorHex,
                    statusMessage = "Eyedropper picked color"
                )
            }
        }
    }

    // Layer Operations
    fun addLayer(type: LayerType, imageUri: Uri? = null) {
        val count = _uiState.value.scene.layers.size + 1
        val newLayer = when (type) {
            LayerType.VECTOR -> StudioLayer(id = UUID.randomUUID().toString(), name = "Vector $count", type = LayerType.VECTOR)
            LayerType.IMAGE -> StudioLayer(
                id = UUID.randomUUID().toString(),
                name = "Image $count",
                type = LayerType.IMAGE,
                imageUriString = imageUri?.toString(),
                smartWarpEnabled = false
            )
            LayerType.BONE -> StudioLayer(id = UUID.randomUUID().toString(), name = "Bone Rig $count", type = LayerType.BONE)
            LayerType.GROUP -> StudioLayer(id = UUID.randomUUID().toString(), name = "Group $count", type = LayerType.GROUP, expanded = true)
            LayerType.SWITCH -> StudioLayer(
                id = UUID.randomUUID().toString(),
                name = "Switch Mouth/Hand $count",
                type = LayerType.SWITCH,
                switchOptions = listOf("Hand_Open", "Hand_Closed", "Mouth_A", "Mouth_O"),
                activeSwitchOption = "Hand_Open"
            )
            LayerType.PARTICLE -> StudioLayer(
                id = UUID.randomUUID().toString(),
                name = "Particles $count",
                type = LayerType.PARTICLE,
                particleConfig = ParticleConfig()
            )
        }
        pushSceneUpdate("Added ${newLayer.name}") { sc ->
            sc.copy(layers = sc.layers + newLayer)
        }
        _uiState.update { it.copy(selectedLayerId = newLayer.id) }
    }

    fun toggleLayerVisibility(id: String) {
        pushSceneUpdate { sc ->
            sc.copy(layers = sc.layers.map { if (it.id == id) it.copy(visible = !it.visible) else it })
        }
    }

    fun toggleLayerLock(id: String) {
        pushSceneUpdate { sc ->
            sc.copy(layers = sc.layers.map { if (it.id == id) it.copy(locked = !it.locked) else it })
        }
    }

    fun toggleGroupExpanded(id: String) {
        pushSceneUpdate { sc ->
            sc.copy(layers = sc.layers.map { if (it.id == id) it.copy(expanded = !it.expanded) else it })
        }
    }

    fun setLayerOpacity(id: String, opacity: Float) {
        val clamped = opacity.coerceIn(0f, 1f)
        pushSceneUpdate { sc ->
            val layers = sc.layers.map { if (it.id == id) it.copy(opacity = clamped) else it }
            val kfs = if (_uiState.value.autoKeyframeEnabled) {
                upsertKeyframe(sc.keyframes, _uiState.value.currentFrame, TrackKind.LAYER, id) {
                    it.copy(opacity = clamped)
                }
            } else sc.keyframes
            sc.copy(layers = layers, keyframes = kfs)
        }
    }

    fun setLayerZDepth(id: String, z: Float) {
        pushSceneUpdate { sc ->
            sc.copy(layers = sc.layers.map { if (it.id == id) it.copy(zDepth = z.coerceIn(-5f, 5f)) else it })
        }
    }

    fun setLayerImageUri(id: String, uri: Uri) {
        pushSceneUpdate("Updated layer image") { sc ->
            sc.copy(layers = sc.layers.map {
                if (it.id == id) it.copy(imageUriString = uri.toString()) else it
            })
        }
    }

    fun moveLayer(id: String, dx: Float, dy: Float) {
        val frame = _uiState.value.currentFrame
        updateSceneLive { sc ->
            var updatedLayer: StudioLayer? = null
            val layers = sc.layers.map { l ->
                if (l.id != id || l.locked) l
                else {
                    val moved = l.copy(
                        translateX = (l.translateX + dx).coerceIn(-1600f, 1600f),
                        translateY = (l.translateY + dy).coerceIn(-1000f, 1000f)
                    )
                    updatedLayer = moved
                    moved
                }
            }
            val ul = updatedLayer
            val kfs = if (_uiState.value.autoKeyframeEnabled && ul != null) {
                upsertKeyframe(sc.keyframes, frame, TrackKind.LAYER, id) {
                    it.copy(posX = ul.translateX, posY = ul.translateY)
                }
            } else sc.keyframes
            sc.copy(layers = layers, keyframes = kfs)
        }
    }

    fun setImageLayerScaleLive(id: String, scaleX: Float, scaleY: Float) {
        updateSceneLive { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (l.id != id || l.locked) l
                else l.copy(
                    imageScaleX = scaleX.coerceIn(0.15f, 4.0f),
                    imageScaleY = scaleY.coerceIn(0.15f, 4.0f)
                )
            })
        }
    }

    fun setImageLayerRotationLive(id: String, rotationDeg: Float) {
        val norm = ((rotationDeg + 180f) % 360f + 360f) % 360f - 180f
        updateSceneLive { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (l.id != id || l.locked) l else l.copy(imageRotationDeg = norm)
            })
        }
    }

    fun updateImageLayerProps(
        id: String,
        scaleX: Float? = null,
        scaleY: Float? = null,
        rotationDeg: Float? = null,
        flipX: Boolean? = null,
        flipY: Boolean? = null,
        tintHex: Long? = null,
        cornerRadius: Float? = null
    ) {
        pushSceneUpdate { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (l.id != id || l.locked) l
                else {
                    val nextRot = rotationDeg?.let { ((it + 180f) % 360f + 360f) % 360f - 180f } ?: l.imageRotationDeg
                    l.copy(
                        imageScaleX = (scaleX ?: l.imageScaleX).coerceIn(0.15f, 4.0f),
                        imageScaleY = (scaleY ?: l.imageScaleY).coerceIn(0.15f, 4.0f),
                        imageRotationDeg = nextRot,
                        imageFlipX = flipX ?: l.imageFlipX,
                        imageFlipY = flipY ?: l.imageFlipY,
                        imageTintHex = tintHex ?: l.imageTintHex,
                        imageCornerRadius = (cornerRadius ?: l.imageCornerRadius).coerceIn(0f, 180f)
                    )
                }
            })
        }
    }

    fun resetImageLayerTransform(id: String) {
        pushSceneUpdate("Reset image layer adjustments") { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (l.id != id) l
                else l.copy(
                    translateX = 0f,
                    translateY = 0f,
                    imageScaleX = 1f,
                    imageScaleY = 1f,
                    imageRotationDeg = 0f,
                    imageFlipX = false,
                    imageFlipY = false,
                    imageTintHex = 0xFFFFFFFF,
                    imageCornerRadius = 0f
                )
            })
        }
    }

    fun moveLayerUp(id: String) {
        val list = _uiState.value.scene.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx > 0) {
            val item = list.removeAt(idx)
            list.add(idx - 1, item)
            pushSceneUpdate { it.copy(layers = list) }
        }
    }

    fun moveLayerDown(id: String) {
        val list = _uiState.value.scene.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx in 0 until list.lastIndex) {
            val item = list.removeAt(idx)
            list.add(idx + 1, item)
            pushSceneUpdate { it.copy(layers = list) }
        }
    }

    fun duplicateLayer(id: String) {
        val src = _uiState.value.scene.layers.firstOrNull { it.id == id } ?: return
        val copy = src.copy(
            id = UUID.randomUUID().toString(),
            name = "${src.name} Copy",
            translateX = src.translateX + 28f,
            translateY = src.translateY + 18f
        )
        pushSceneUpdate("Duplicated ${src.name}") { sc -> sc.copy(layers = sc.layers + copy) }
        _uiState.update { it.copy(selectedLayerId = copy.id) }
    }

    fun deleteLayer(id: String) {
        if (_uiState.value.scene.layers.size <= 1) return
        pushSceneUpdate("Deleted layer") { sc ->
            sc.copy(layers = sc.layers.filterNot { it.id == id })
        }
        val remaining = _uiState.value.scene.layers.firstOrNull()?.id
        _uiState.update { it.copy(selectedLayerId = remaining) }
    }

    fun groupSelectedLayer() {
        val selId = _uiState.value.selectedLayerId ?: return
        val group = StudioLayer(
            id = UUID.randomUUID().toString(),
            name = "Group Folder",
            type = LayerType.GROUP,
            expanded = true
        )
        pushSceneUpdate("Grouped into Group Folder") { sc ->
            val updated = sc.layers.map { if (it.id == selId && it.type != LayerType.GROUP) it.copy(parentGroupId = group.id) else it }
            sc.copy(layers = listOf(group) + updated)
        }
    }

    fun setLayerGroupMaskMode(groupId: String, mode: GroupMaskMode) {
        pushSceneUpdate("Group Masking: ${mode.label}") { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (l.id == groupId && l.type == LayerType.GROUP) l.copy(groupMaskMode = mode) else l
            })
        }
    }

    fun setLayerMaskRole(layerId: String, role: LayerMaskRole) {
        pushSceneUpdate("Layer Mask Role: ${role.label}") { sc ->
            val target = sc.layers.firstOrNull { it.id == layerId }
            val parentId = target?.parentGroupId
            sc.copy(layers = sc.layers.map { l ->
                when {
                    l.id == layerId -> l.copy(maskRole = role)
                    l.id == parentId && l.type == LayerType.GROUP &&
                        l.groupMaskMode == GroupMaskMode.NONE &&
                        (role == LayerMaskRole.ADD_TO_MASK || role == LayerMaskRole.SUBTRACT_FROM_MASK) -> {
                        l.copy(groupMaskMode = if (role == LayerMaskRole.ADD_TO_MASK) GroupMaskMode.HIDE_ALL else GroupMaskMode.REVEAL_ALL)
                    }
                    else -> l
                }
            })
        }
    }

    fun assignLayerToGroup(layerId: String, groupId: String?) {
        if (layerId == groupId) return
        pushSceneUpdate(if (groupId != null) "Moved layer into group" else "Removed layer from group") { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (l.id == layerId && l.type != LayerType.GROUP) l.copy(parentGroupId = groupId) else l
            })
        }
    }

    fun createMaskGroupFromSelectedLayer() {
        val st = _uiState.value
        val sel = st.scene.layers.firstOrNull { it.id == st.selectedLayerId }
        val maskStroke = VectorStroke(
            id = UUID.randomUUID().toString(),
            shapeKind = ShapeKind.ELLIPSE,
            points = listOf(VectorPoint(710f, 300f), VectorPoint(1210f, 780f)),
            strokeColorHex = 0xFFA855F7,
            fillColorHex = 0xFFA855F7,
            strokeWidth = 6f,
            closed = true
        )

        if (sel != null && sel.type == LayerType.GROUP) {
            val hasMaskChild = st.scene.layers.any {
                it.parentGroupId == sel.id && (it.maskRole == LayerMaskRole.ADD_TO_MASK || it.maskRole == LayerMaskRole.SUBTRACT_FROM_MASK)
            }
            if (hasMaskChild) {
                setLayerGroupMaskMode(sel.id, GroupMaskMode.HIDE_ALL)
                return
            }
            val maskLayer = StudioLayer(
                id = UUID.randomUUID().toString(),
                name = "Mask Reveal Shape",
                type = LayerType.VECTOR,
                parentGroupId = sel.id,
                zDepth = sel.zDepth + 0.1f,
                maskRole = LayerMaskRole.ADD_TO_MASK,
                strokes = listOf(maskStroke)
            )
            pushSceneUpdate("Enabled Hide All Masking on ${sel.name}") { sc ->
                sc.copy(layers = sc.layers.map {
                    if (it.id == sel.id) it.copy(groupMaskMode = GroupMaskMode.HIDE_ALL, expanded = true) else it
                } + maskLayer)
            }
            _uiState.update {
                it.copy(
                    selectedLayerId = maskLayer.id,
                    selectedStrokeId = maskStroke.id,
                    selectedStrokeIds = setOf(maskStroke.id)
                )
            }
            return
        }

        val groupId = UUID.randomUUID().toString()
        val group = StudioLayer(
            id = groupId,
            name = "Mask Group",
            type = LayerType.GROUP,
            expanded = true,
            groupMaskMode = GroupMaskMode.HIDE_ALL
        )
        val maskLayer = StudioLayer(
            id = UUID.randomUUID().toString(),
            name = "Mask Reveal Shape",
            type = LayerType.VECTOR,
            parentGroupId = groupId,
            zDepth = (sel?.zDepth ?: 0f) + 0.2f,
            maskRole = LayerMaskRole.ADD_TO_MASK,
            strokes = listOf(maskStroke)
        )
        if (sel != null && sel.type != LayerType.BONE) {
            pushSceneUpdate("Created Mask Group with ${sel.name}") { sc ->
                val updated = sc.layers.map {
                    if (it.id == sel.id) it.copy(parentGroupId = groupId, maskRole = LayerMaskRole.NORMAL) else it
                }
                sc.copy(layers = listOf(group) + updated + maskLayer)
            }
        } else {
            val contentStroke = VectorStroke(
                id = UUID.randomUUID().toString(),
                shapeKind = ShapeKind.RECT,
                points = listOf(VectorPoint(640f, 240f), VectorPoint(1280f, 840f)),
                strokeColorHex = st.strokeColorHex,
                fillColorHex = st.fillColorHex,
                strokeWidth = 8f,
                closed = true
            )
            val contentLayer = StudioLayer(
                id = UUID.randomUUID().toString(),
                name = "Masked Artwork",
                type = LayerType.VECTOR,
                parentGroupId = groupId,
                maskRole = LayerMaskRole.NORMAL,
                strokes = listOf(contentStroke)
            )
            pushSceneUpdate("Created Mask Group (Hide All)") { sc ->
                sc.copy(layers = listOf(group) + sc.layers + listOf(contentLayer, maskLayer))
            }
        }
        _uiState.update {
            it.copy(
                selectedLayerId = maskLayer.id,
                selectedStrokeId = maskStroke.id,
                selectedStrokeIds = setOf(maskStroke.id)
            )
        }
    }

    fun addMaskLayerToGroup(groupId: String? = null, subtract: Boolean = false) {
        val st = _uiState.value
        val sel = st.scene.layers.firstOrNull { it.id == st.selectedLayerId }
        val resolvedGroupId = groupId
            ?: sel?.takeIf { it.type == LayerType.GROUP }?.id
            ?: sel?.parentGroupId
            ?: st.scene.layers.firstOrNull { it.type == LayerType.GROUP }?.id

        if (resolvedGroupId == null) {
            createMaskGroupFromSelectedLayer()
            return
        }

        val role = if (subtract) LayerMaskRole.SUBTRACT_FROM_MASK else LayerMaskRole.ADD_TO_MASK
        val maskStroke = VectorStroke(
            id = UUID.randomUUID().toString(),
            shapeKind = if (subtract) ShapeKind.RECT else ShapeKind.ELLIPSE,
            points = if (subtract) {
                listOf(VectorPoint(860f, 440f), VectorPoint(1060f, 640f))
            } else {
                listOf(VectorPoint(710f, 300f), VectorPoint(1210f, 780f))
            },
            strokeColorHex = if (subtract) 0xFFF97316 else 0xFFA855F7,
            fillColorHex = if (subtract) 0xFFF97316 else 0xFFA855F7,
            strokeWidth = 6f,
            closed = true
        )
        val maskLayer = StudioLayer(
            id = UUID.randomUUID().toString(),
            name = if (subtract) "Cutout Mask" else "Add Mask",
            type = LayerType.VECTOR,
            parentGroupId = resolvedGroupId,
            maskRole = role,
            strokes = listOf(maskStroke)
        )
        pushSceneUpdate("Added ${role.label} layer") { sc ->
            val updated = sc.layers.map { l ->
                if (l.id == resolvedGroupId && l.type == LayerType.GROUP) {
                    val nextMode = if (l.groupMaskMode == GroupMaskMode.NONE) {
                        if (subtract) GroupMaskMode.REVEAL_ALL else GroupMaskMode.HIDE_ALL
                    } else l.groupMaskMode
                    l.copy(groupMaskMode = nextMode, expanded = true)
                } else l
            }
            sc.copy(layers = updated + maskLayer)
        }
        _uiState.update {
            it.copy(
                selectedLayerId = maskLayer.id,
                selectedStrokeId = maskStroke.id,
                selectedStrokeIds = setOf(maskStroke.id)
            )
        }
    }

    fun addMaskShapeToActiveLayer(subtract: Boolean = false) {
        val st = _uiState.value
        val role = if (subtract) StrokeMaskRole.MASK_SUBTRACT else StrokeMaskRole.MASK_ADD
        val current = st.scene.layers.firstOrNull { it.id == st.selectedLayerId }
        val target = if (current != null && !current.locked && current.type == LayerType.VECTOR) {
            current
        } else {
            st.scene.layers.firstOrNull { !it.locked && it.type == LayerType.VECTOR }
        }
        val maskStroke = VectorStroke(
            id = UUID.randomUUID().toString(),
            shapeKind = if (subtract) ShapeKind.RECT else ShapeKind.ELLIPSE,
            points = if (subtract) {
                listOf(VectorPoint(860f, 440f), VectorPoint(1060f, 640f))
            } else {
                listOf(VectorPoint(720f, 310f), VectorPoint(1200f, 770f))
            },
            strokeColorHex = if (subtract) 0xFFF97316 else 0xFFA855F7,
            fillColorHex = if (subtract) 0xFFF97316 else 0xFFA855F7,
            strokeWidth = 6f,
            maskRole = role,
            closed = true
        )
        if (target == null) {
            val layer = StudioLayer(
                id = UUID.randomUUID().toString(),
                name = "Masked Vector",
                type = LayerType.VECTOR,
                strokes = listOf(maskStroke)
            )
            pushSceneUpdate("Added ${role.label} shape") { sc -> sc.copy(layers = sc.layers + layer) }
            _uiState.update {
                it.copy(
                    selectedLayerId = layer.id,
                    selectedStrokeId = maskStroke.id,
                    selectedStrokeIds = setOf(maskStroke.id),
                    activeTool = ToolType.SELECT
                )
            }
        } else {
            pushSceneUpdate("Added ${role.label} shape to ${target.name}") { sc ->
                sc.copy(layers = sc.layers.map { l ->
                    if (l.id == target.id) l.copy(strokes = l.strokes + maskStroke) else l
                })
            }
            _uiState.update {
                it.copy(
                    selectedLayerId = target.id,
                    selectedStrokeId = maskStroke.id,
                    selectedStrokeIds = setOf(maskStroke.id),
                    activeTool = ToolType.SELECT
                )
            }
        }
    }

    // Switch Layer
    fun setSwitchOption(layerId: String, option: String) {
        val frame = _uiState.value.currentFrame
        pushSceneUpdate("Switched to $option") { sc ->
            val layers = sc.layers.map { if (it.id == layerId) it.copy(activeSwitchOption = option) else it }
            val kfs = upsertKeyframe(sc.keyframes, frame, TrackKind.SWITCH, layerId, EasingType.HOLD) {
                it.copy(switchValue = option)
            }
            sc.copy(layers = layers, keyframes = kfs)
        }
    }

    fun addSwitchSubOption(layerId: String, optionName: String) {
        if (optionName.isBlank()) return
        pushSceneUpdate("Added switch option $optionName") { sc ->
            sc.copy(layers = sc.layers.map {
                if (it.id == layerId && !it.switchOptions.contains(optionName)) {
                    it.copy(switchOptions = it.switchOptions + optionName, activeSwitchOption = optionName)
                } else it
            })
        }
    }

    // Smart Warp 8x8
    fun toggleSmartWarp(layerId: String) {
        val frame = _uiState.value.currentFrame
        pushSceneUpdate("Toggled 8x8 Smart Warp") { sc ->
            val layers = sc.layers.map {
                if (it.id == layerId) it.copy(smartWarpEnabled = !it.smartWarpEnabled) else it
            }
            val kfs = upsertKeyframe(sc.keyframes, frame, TrackKind.LAYER, layerId) {
                it.copy(warpActive = true)
            }
            sc.copy(layers = layers, keyframes = kfs)
        }
    }

    fun updateSmartWarpVertex(layerId: String, row: Int, col: Int, dx: Float, dy: Float) {
        val frame = _uiState.value.currentFrame
        pushSceneUpdate { sc ->
            val layers = sc.layers.map { l ->
                if (l.id != layerId) l else {
                    val filtered = l.meshOffsets.filterNot { it.row == row && it.col == col }
                    l.copy(meshOffsets = filtered + MeshVertexOffset(row, col, dx, dy))
                }
            }
            val kfs = if (_uiState.value.autoKeyframeEnabled) {
                upsertKeyframe(sc.keyframes, frame, TrackKind.LAYER, layerId) { it.copy(warpActive = true) }
            } else sc.keyframes
            sc.copy(layers = layers, keyframes = kfs)
        }
    }

    fun resetSmartWarp(layerId: String) {
        pushSceneUpdate("Reset 8x8 Smart Warp mesh") { sc ->
            sc.copy(layers = sc.layers.map { if (it.id == layerId) it.copy(meshOffsets = emptyList()) else it })
        }
    }

    // Bones, Constraints & Smart Bones
    fun createBone(start: Offset, end: Offset) {
        addBone(start.x, start.y, end.x, end.y, isPin = false)
    }

    fun addBone(startX: Float, startY: Float, endX: Float, endY: Float, isPin: Boolean = false) {
        val length = if (isPin) 32f else hypot(endX - startX, endY - startY).coerceIn(24f, 480f)
        val angleDeg = Math.toDegrees(atan2((endY - startY).toDouble(), (endX - startX).toDouble())).toFloat()
        val parentId = if (_uiState.value.autoParentBone) _uiState.value.selectedBoneId else null
        val idx = _uiState.value.scene.bones.size + 1
        val bone = BoneItem(
            id = UUID.randomUUID().toString(),
            name = if (isPin) "Pin_$idx" else "Bone_$idx",
            parentId = parentId,
            startX = startX,
            startY = startY,
            length = length,
            angleDeg = angleDeg,
            isPin = isPin
        )
        pushSceneUpdate("Added ${bone.name}") { sc -> sc.copy(bones = sc.bones + bone) }
        _uiState.update { it.copy(selectedBoneId = bone.id, selectedStrokeId = null, selectedPointIndex = null) }
    }

    fun createPinBone() {
        addBone(960f, 540f, 960f, 540f, isPin = true)
    }

    fun rotateBone(boneId: String, newAngleDeg: Float) {
        val frame = _uiState.value.currentFrame
        var touchedActionSwitch = false
        var liveSwitchMsg: String? = null
        updateSceneLive { sc ->
            val bones = sc.bones.map { b ->
                if (b.id != boneId) b else {
                    val clamped = if (b.constraintEnabled) {
                        newAngleDeg.coerceIn(b.minAngleDeg, b.maxAngleDeg)
                    } else newAngleDeg
                    b.copy(angleDeg = clamped)
                }
            }
            val updatedBone = bones.firstOrNull { it.id == boneId }
            val updatedAngle = updatedBone?.angleDeg ?: newAngleDeg

            val smartBones = sc.smartBones.map { sb ->
                if (sb.boneId != boneId) sb else {
                    val span = (sb.maxAngleDeg - sb.minAngleDeg).coerceAtLeast(1f)
                    val norm = ((updatedAngle - sb.minAngleDeg) / span).coerceIn(0f, 1f)
                    sb.copy(currentValue = norm)
                }
            }

            val switchSb = smartBones.firstOrNull { it.boneId == boneId && it.switchTarget != BoneSwitchTarget.NONE }
            var updatedLayers = sc.layers
            if (switchSb != null) {
                val activeState = SceneEvaluator.resolveSwitchStateValue(switchSb, updatedAngle, sc)
                if (activeState.isNotEmpty()) {
                    liveSwitchMsg = "${switchSb.name}: $activeState"
                }
                if (switchSb.switchTarget == BoneSwitchTarget.ACTION) {
                    touchedActionSwitch = true
                } else if (!activeState.equals("Auto", ignoreCase = true) && activeState.isNotEmpty()) {
                    val targetLayerId = resolveTargetSwitchLayerId(switchSb, sc)
                    if (targetLayerId != null) {
                        updatedLayers = sc.layers.map { l ->
                            if (l.id == targetLayerId) l.copy(activeSwitchOption = activeState) else l
                        }
                    }
                }
            }

            val kfs = if (_uiState.value.autoKeyframeEnabled && updatedBone != null) {
                upsertKeyframe(sc.keyframes, frame, TrackKind.BONE, boneId) {
                    it.copy(angleDeg = updatedBone.angleDeg)
                }
            } else sc.keyframes
            sc.copy(bones = bones, smartBones = smartBones, layers = updatedLayers, keyframes = kfs)
        }
        if (touchedActionSwitch || liveSwitchMsg != null) {
            _uiState.update { st ->
                st.copy(
                    playingActionId = if (touchedActionSwitch) null else st.playingActionId,
                    statusMessage = liveSwitchMsg ?: st.statusMessage
                )
            }
        }
    }

    fun setBoneStrength(boneId: String, strength: Float) {
        pushSceneUpdate { sc ->
            sc.copy(bones = sc.bones.map { if (it.id == boneId) it.copy(strength = strength.coerceIn(0.2f, 3.0f)) else it })
        }
    }

    fun updateBoneConstraint(boneId: String, enabled: Boolean, minDeg: Float, maxDeg: Float) {
        pushSceneUpdate("Updated Bone Constraints") { sc ->
            sc.copy(bones = sc.bones.map { b ->
                if (b.id != boneId) b else {
                    val safeMin = minOf(minDeg, maxDeg)
                    val safeMax = maxOf(minDeg, maxDeg).coerceAtLeast(safeMin + 1f)
                    val clampedAngle = if (enabled) b.angleDeg.coerceIn(safeMin, safeMax) else b.angleDeg
                    b.copy(constraintEnabled = enabled, minAngleDeg = safeMin, maxAngleDeg = safeMax, angleDeg = clampedAngle)
                }
            })
        }
    }

    fun reparentBone(boneId: String, newParentId: String?) {
        if (boneId == newParentId) return
        val bonesById = _uiState.value.scene.bones.associateBy { it.id }
        var cursor = newParentId
        val visited = mutableSetOf<String>()
        while (cursor != null && cursor !in visited) {
            if (cursor == boneId) {
                _uiState.update { it.copy(statusMessage = "Cannot reparent bone to its own descendant") }
                return
            }
            visited.add(cursor)
            cursor = bonesById[cursor]?.parentId
        }
        pushSceneUpdate("Reparented bone") { sc ->
            sc.copy(bones = sc.bones.map { if (it.id == boneId) it.copy(parentId = newParentId) else it })
        }
    }

    fun bindSelectedLayerToBone() {
        val boneId = _uiState.value.selectedBoneId ?: return
        val layerId = _uiState.value.selectedLayerId ?: return
        pushSceneUpdate("Bound layer to bone") { sc ->
            sc.copy(bones = sc.bones.map { if (it.id == boneId) it.copy(boundLayerId = layerId) else it })
        }
    }

    fun unbindBone(boneId: String) {
        val eval = currentEvaluatedScene()
        pushSceneUpdate("Unbound bone") { sc ->
            sc.copy(
                bones = sc.bones.map { if (it.id == boneId) it.copy(boundLayerId = null) else it },
                layers = sc.layers.map { l ->
                    if (l.type != LayerType.VECTOR) l
                    else {
                        val layerBoundBone = eval.bones.values.firstOrNull { it.bone.boundLayerId == l.id }
                        l.copy(strokes = l.strokes.map { s ->
                            s.copy(points = s.points.map { pt ->
                                if (pt.boundBoneId == boneId) {
                                    val (wx, wy) = SceneEvaluator.resolveVectorPoint(pt, eval.bones, layerBoundBone)
                                    pt.copy(x = wx, y = wy, boundBoneId = null, bindLocalX = null, bindLocalY = null)
                                } else pt
                            })
                        })
                    }
                }
            )
        }
    }

    private fun bindPointsMatching(
        boneId: String,
        toastBuilder: (boneName: String, count: Int) -> String,
        predicate: (layer: StudioLayer, stroke: VectorStroke, idx: Int, pt: VectorPoint, eval: EvaluatedScene) -> Boolean
    ) {
        val st = _uiState.value
        val bone = st.scene.bones.firstOrNull { it.id == boneId } ?: return
        val eval = currentEvaluatedScene(st)
        val eb = eval.bones[boneId] ?: return
        var boundCount = 0

        pushSceneUpdate { sc ->
            val updatedLayers = sc.layers.map { l ->
                if (!l.visible || l.locked || l.type != LayerType.VECTOR) l
                else {
                    val layerBoundBone = eval.bones.values.firstOrNull { it.bone.boundLayerId == l.id }
                    l.copy(strokes = l.strokes.map { s ->
                        s.copy(points = s.points.mapIndexed { idx, pt ->
                            if (!predicate(l, s, idx, pt, eval)) pt
                            else {
                                val (wx, wy) = SceneEvaluator.resolveVectorPoint(pt, eval.bones, layerBoundBone)
                                val (lx, ly) = SceneEvaluator.toBoneLocalCoords(wx, wy, eb)
                                boundCount++
                                pt.copy(
                                    x = wx,
                                    y = wy,
                                    boundBoneId = boneId,
                                    bindLocalX = lx,
                                    bindLocalY = ly
                                )
                            }
                        })
                    })
                }
            }
            sc.copy(layers = updatedLayers)
        }
        _uiState.update {
            it.copy(
                statusMessage = if (boundCount > 0) toastBuilder(bone.name, boundCount) else "No points found to bind"
            )
        }
    }

    fun bindSelectedPointsToBone() {
        val st = _uiState.value
        val boneId = st.selectedBoneId ?: st.scene.bones.firstOrNull()?.id
        if (boneId == null) {
            _uiState.update { it.copy(statusMessage = "Create or select a bone first") }
            return
        }
        if (st.selectedBoneId == null) {
            _uiState.update { it.copy(selectedBoneId = boneId) }
        }
        if (st.selectAllActive) {
            bindAllPointsToBone(allVisibleLayers = true)
            return
        }
        val selectedPairs = buildSet {
            addAll(st.selectedPoints)
            if (st.selectedStrokeId != null && st.selectedPointIndex != null) {
                add(st.selectedStrokeId to st.selectedPointIndex)
            }
        }
        if (selectedPairs.isNotEmpty()) {
            bindPointsMatching(boneId, { name, count -> "Bound $count point(s) to $name" }) { _, s, idx, _, _ ->
                (s.id to idx) in selectedPairs
            }
            return
        }
        val targetStrokeIds = st.selectedStrokeIds.ifEmpty { listOfNotNull(st.selectedStrokeId).toSet() }
        if (targetStrokeIds.isNotEmpty()) {
            bindPointsMatching(boneId, { name, count -> "Bound $count shape point(s) to $name" }) { _, s, _, _, _ ->
                s.id in targetStrokeIds
            }
            return
        }
        _uiState.update {
            it.copy(statusMessage = "Select point(s) or shapes first, or tap Bind All Pts")
        }
    }

    fun bindAllPointsToBone(allVisibleLayers: Boolean = false) {
        val st = _uiState.value
        val boneId = st.selectedBoneId ?: st.scene.bones.firstOrNull()?.id
        if (boneId == null) {
            _uiState.update { it.copy(statusMessage = "Create or select a bone first") }
            return
        }
        if (st.selectedBoneId == null) {
            _uiState.update { it.copy(selectedBoneId = boneId) }
        }
        val activeVectorLayerId = if (!allVisibleLayers) {
            st.scene.layers.firstOrNull {
                it.id == st.selectedLayerId && it.visible && !it.locked && it.type == LayerType.VECTOR && it.strokes.isNotEmpty()
            }?.id
        } else null

        bindPointsMatching(
            boneId = boneId,
            toastBuilder = { name, count -> "Bound all $count points to $name" }
        ) { layer, _, _, _, _ ->
            activeVectorLayerId == null || layer.id == activeVectorLayerId
        }
    }

    fun bindNearestPointToBone(stageX: Float, stageY: Float, maxDist: Float = 85f): Boolean {
        val st = _uiState.value
        val boneId = st.selectedBoneId ?: st.scene.bones.firstOrNull()?.id ?: return false
        val eval = currentEvaluatedScene(st)
        val candidateLayers = candidateVectorLayers(st)
        var bestDist = maxDist
        var bestLayerId: String? = null
        var bestStrokeId: String? = null
        var bestIdx = -1

        candidateLayers.forEach { layer ->
            layer.strokes.forEach { stroke ->
                stroke.points.forEachIndexed { idx, pt ->
                    val (px, py) = resolvedPointStageCoords(pt, layer, eval)
                    val d = hypot(px - stageX, py - stageY)
                    if (d < bestDist) {
                        bestDist = d
                        bestLayerId = layer.id
                        bestStrokeId = stroke.id
                        bestIdx = idx
                    }
                }
            }
        }

        if (bestLayerId == null || bestStrokeId == null || bestIdx < 0) return false
        _uiState.update {
            it.copy(
                selectedBoneId = boneId,
                selectedLayerId = bestLayerId,
                selectedStrokeId = bestStrokeId,
                selectedStrokeIds = setOf(bestStrokeId!!),
                selectedPointIndex = bestIdx,
                selectedPoints = setOf(bestStrokeId!! to bestIdx)
            )
        }
        bindPointsMatching(boneId, { name, _ -> "Bound point to $name" }) { _, s, idx, _, _ ->
            s.id == bestStrokeId && idx == bestIdx
        }
        return true
    }

    fun bindPointsInMarqueeToBone(minX: Float, minY: Float, maxX: Float, maxY: Float) {
        val st = _uiState.value
        val boneId = st.selectedBoneId ?: st.scene.bones.firstOrNull()?.id
        if (boneId == null) {
            _uiState.update { it.copy(statusMessage = "Create or select a bone first") }
            return
        }
        if (st.selectedBoneId == null) {
            _uiState.update { it.copy(selectedBoneId = boneId) }
        }
        val eval = currentEvaluatedScene(st)
        val hitPairs = mutableSetOf<Pair<String, Int>>()
        candidateVectorLayers(st).forEach { layer ->
            layer.strokes.forEach { stroke ->
                stroke.points.forEachIndexed { idx, pt ->
                    val (px, py) = resolvedPointStageCoords(pt, layer, eval)
                    if (px in minX..maxX && py in minY..maxY) {
                        hitPairs.add(stroke.id to idx)
                    }
                }
            }
        }
        if (hitPairs.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "No points inside box") }
            return
        }
        _uiState.update {
            it.copy(
                selectedPoints = hitPairs,
                selectedStrokeIds = hitPairs.map { p -> p.first }.toSet(),
                selectedStrokeId = hitPairs.firstOrNull()?.first,
                selectedPointIndex = if (hitPairs.size == 1) hitPairs.first().second else null
            )
        }
        bindPointsMatching(boneId, { name, count -> "Bound $count point(s) to $name" }) { _, s, idx, _, _ ->
            (s.id to idx) in hitPairs
        }
    }

    fun unbindNearestPoint(stageX: Float, stageY: Float, maxDist: Float = 85f): Boolean {
        val st = _uiState.value
        val eval = currentEvaluatedScene(st)
        val candidateLayers = candidateVectorLayers(st)
        var bestDist = maxDist
        var bestStrokeId: String? = null
        var bestIdx = -1

        candidateLayers.forEach { layer ->
            layer.strokes.forEach { stroke ->
                stroke.points.forEachIndexed { idx, pt ->
                    if (pt.boundBoneId != null) {
                        val (px, py) = resolvedPointStageCoords(pt, layer, eval)
                        val d = hypot(px - stageX, py - stageY)
                        if (d < bestDist) {
                            bestDist = d
                            bestStrokeId = stroke.id
                            bestIdx = idx
                        }
                    }
                }
            }
        }
        if (bestStrokeId == null || bestIdx < 0) return false
        pushSceneUpdate("Unbound point") { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (l.type != LayerType.VECTOR) l
                else {
                    val layerBoundBone = eval.bones.values.firstOrNull { it.bone.boundLayerId == l.id }
                    l.copy(strokes = l.strokes.map { s ->
                        if (s.id != bestStrokeId) s
                        else s.copy(points = s.points.mapIndexed { idx, pt ->
                            if (idx == bestIdx) {
                                val (wx, wy) = SceneEvaluator.resolveVectorPoint(pt, eval.bones, layerBoundBone)
                                pt.copy(x = wx, y = wy, boundBoneId = null, bindLocalX = null, bindLocalY = null)
                            } else pt
                        })
                    })
                }
            })
        }
        return true
    }

    fun unbindPointsInMarquee(minX: Float, minY: Float, maxX: Float, maxY: Float) {
        val st = _uiState.value
        val eval = currentEvaluatedScene(st)
        var unboundCount = 0
        pushSceneUpdate { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (!l.visible || l.locked || l.type != LayerType.VECTOR) l
                else {
                    val layerBoundBone = eval.bones.values.firstOrNull { it.bone.boundLayerId == l.id }
                    l.copy(strokes = l.strokes.map { s ->
                        s.copy(points = s.points.map { pt ->
                            if (pt.boundBoneId != null) {
                                val (px, py) = resolvedPointStageCoords(pt, l, eval)
                                if (px in minX..maxX && py in minY..maxY) {
                                    unboundCount++
                                    val (wx, wy) = SceneEvaluator.resolveVectorPoint(pt, eval.bones, layerBoundBone)
                                    pt.copy(x = wx, y = wy, boundBoneId = null, bindLocalX = null, bindLocalY = null)
                                } else pt
                            } else pt
                        })
                    })
                }
            })
        }
        _uiState.update {
            it.copy(statusMessage = if (unboundCount > 0) "Unbound $unboundCount point(s)" else "No bound points in box")
        }
    }

    fun unbindPointsFromSelectedBone() {
        val st = _uiState.value
        val eval = currentEvaluatedScene(st)
        val selectedPairs = buildSet {
            addAll(st.selectedPoints)
            if (st.selectedStrokeId != null && st.selectedPointIndex != null) {
                add(st.selectedStrokeId to st.selectedPointIndex)
            }
        }
        val boneId = st.selectedBoneId
        var count = 0
        pushSceneUpdate { sc ->
            sc.copy(layers = sc.layers.map { l ->
                if (l.type != LayerType.VECTOR) l
                else {
                    val layerBoundBone = eval.bones.values.firstOrNull { it.bone.boundLayerId == l.id }
                    l.copy(strokes = l.strokes.map { s ->
                        s.copy(points = s.points.mapIndexed { idx, pt ->
                            val shouldUnbind = if (selectedPairs.isNotEmpty()) {
                                (s.id to idx) in selectedPairs && pt.boundBoneId != null
                            } else {
                                boneId != null && pt.boundBoneId == boneId
                            }
                            if (shouldUnbind) {
                                count++
                                val (wx, wy) = SceneEvaluator.resolveVectorPoint(pt, eval.bones, layerBoundBone)
                                pt.copy(x = wx, y = wy, boundBoneId = null, bindLocalX = null, bindLocalY = null)
                            } else pt
                        })
                    })
                }
            })
        }
        _uiState.update {
            it.copy(statusMessage = if (count > 0) "Unbound $count point(s)" else "No bound points to unbind")
        }
    }

    private fun resolveTargetSwitchLayerId(sb: SmartBoneAction, sc: StudioScene): String? {
        if (sb.targetLayerId != null && sc.layers.any { it.id == sb.targetLayerId }) {
            return sb.targetLayerId
        }
        return when (sb.switchTarget) {
            BoneSwitchTarget.MOUTH_SYNC -> sc.layers.firstOrNull { it.type == LayerType.SWITCH && it.name.contains("mouth", true) }?.id
            BoneSwitchTarget.EYE -> sc.layers.firstOrNull { it.type == LayerType.SWITCH && it.name.contains("eye", true) }?.id
            BoneSwitchTarget.SWITCH_LAYER -> sc.layers.firstOrNull { it.type == LayerType.SWITCH }?.id
            else -> null
        }
    }

    fun ensureCharacterBoneSwitches(sc: StudioScene): StudioScene {
        val charGroupId = sc.layers.firstOrNull { it.type == LayerType.GROUP }?.id
        var layers = sc.layers
        var mouthLayer = layers.firstOrNull { it.type == LayerType.SWITCH && it.name.contains("mouth", true) }
        if (mouthLayer == null) {
            mouthLayer = StudioLayer(
                id = "layer_mouth_sw",
                name = "Mouth Switch (LipSync)",
                type = LayerType.SWITCH,
                parentGroupId = charGroupId,
                zDepth = 0.7f,
                switchOptions = Phoneme.entries.map { it.code },
                activeSwitchOption = Phoneme.REST.code
            )
            layers = layers + mouthLayer
        }
        var eyeLayer = layers.firstOrNull { it.type == LayerType.SWITCH && it.name.contains("eye", true) }
        if (eyeLayer == null) {
            eyeLayer = StudioLayer(
                id = "layer_eye_sw",
                name = "Eye Switch",
                type = LayerType.SWITCH,
                parentGroupId = charGroupId,
                zDepth = 0.72f,
                switchOptions = listOf("Open", "Half", "Blink", "Wide", "Wink_L", "Happy", "Angry"),
                activeSwitchOption = "Open"
            )
            layers = layers + eyeLayer
        }

        var bones = sc.bones
        var smartBones = sc.smartBones

        if (smartBones.none { it.switchTarget == BoneSwitchTarget.ACTION }) {
            val actionBone = bones.firstOrNull { it.id == "bone_sw_action" } ?: BoneItem(
                id = "bone_sw_action",
                name = "SW_Action",
                parentId = null,
                startX = 1380f,
                startY = 210f,
                length = 100f,
                angleDeg = 0f,
                strength = 1.0f,
                constraintEnabled = true,
                minAngleDeg = 0f,
                maxAngleDeg = 180f
            ).also { bones = bones + it }
            val actionStates = listOf("Off") + sc.actions.map { it.name }.distinct()
            smartBones = smartBones + SmartBoneAction(
                id = "sb_sw_action",
                name = "Action Switch",
                boneId = actionBone.id,
                minAngleDeg = 0f,
                maxAngleDeg = 180f,
                currentValue = 0f,
                targetDescription = "Rotate bone to switch Action (Off/Idle/Walk/Run/Jump/Talk/Blink)",
                switchTarget = BoneSwitchTarget.ACTION,
                switchStates = actionStates
            )
        }

        if (smartBones.none { it.switchTarget == BoneSwitchTarget.HEAD_TURN }) {
            val headTurnBone = bones.firstOrNull { it.id == "bone_sw_head_turn" } ?: BoneItem(
                id = "bone_sw_head_turn",
                name = "SW_HeadTurn",
                parentId = null,
                startX = 1380f,
                startY = 380f,
                length = 100f,
                angleDeg = 90f,
                strength = 1.0f,
                constraintEnabled = true,
                minAngleDeg = 0f,
                maxAngleDeg = 180f
            ).also { bones = bones + it }
            smartBones = smartBones + SmartBoneAction(
                id = "sb_sw_head_turn",
                name = "Head Turn Switch",
                boneId = headTurnBone.id,
                minAngleDeg = 0f,
                maxAngleDeg = 180f,
                currentValue = 0.5f,
                targetDescription = "Rotate bone to turn head (Left_90 / Left_45 / Center / Right_45 / Right_90)",
                switchTarget = BoneSwitchTarget.HEAD_TURN,
                switchStates = listOf("Left_90", "Left_45", "Center", "Right_45", "Right_90")
            )
        }

        if (smartBones.none { it.switchTarget == BoneSwitchTarget.MOUTH_SYNC }) {
            val mouthBone = bones.firstOrNull { it.id == "bone_sw_mouth" } ?: BoneItem(
                id = "bone_sw_mouth",
                name = "SW_Mouth",
                parentId = null,
                startX = 1380f,
                startY = 550f,
                length = 100f,
                angleDeg = 0f,
                strength = 1.0f,
                constraintEnabled = true,
                minAngleDeg = 0f,
                maxAngleDeg = 180f
            ).also { bones = bones + it }
            smartBones = smartBones + SmartBoneAction(
                id = "sb_sw_mouth",
                name = "Mouth Sync Switch",
                boneId = mouthBone.id,
                minAngleDeg = 0f,
                maxAngleDeg = 180f,
                currentValue = 0f,
                targetDescription = "Rotate bone to control Mouth Sync (Auto/Rest/A/E/I/O/U/M/L/F/W)",
                switchTarget = BoneSwitchTarget.MOUTH_SYNC,
                targetLayerId = mouthLayer.id,
                switchStates = listOf("Auto") + Phoneme.entries.map { it.code }
            )
        }

        if (smartBones.none { it.switchTarget == BoneSwitchTarget.EYE }) {
            val eyeBone = bones.firstOrNull { it.id == "bone_sw_eye" } ?: BoneItem(
                id = "bone_sw_eye",
                name = "SW_Eye",
                parentId = null,
                startX = 1380f,
                startY = 720f,
                length = 100f,
                angleDeg = 0f,
                strength = 1.0f,
                constraintEnabled = true,
                minAngleDeg = 0f,
                maxAngleDeg = 180f
            ).also { bones = bones + it }
            smartBones = smartBones + SmartBoneAction(
                id = "sb_sw_eye",
                name = "Eye Switch",
                boneId = eyeBone.id,
                minAngleDeg = 0f,
                maxAngleDeg = 180f,
                currentValue = 0f,
                targetDescription = "Rotate bone to switch Eye state (Open/Half/Blink/Wide/Wink_L/Happy/Angry)",
                switchTarget = BoneSwitchTarget.EYE,
                targetLayerId = eyeLayer.id,
                switchStates = listOf("Open", "Half", "Blink", "Wide", "Wink_L", "Happy", "Angry")
            )
        }

        return sc.copy(layers = layers, bones = bones, smartBones = smartBones)
    }

    fun setupCharacterBoneSwitches() {
        pushSceneUpdate("Action, Head Turn, Mouth & Eye Switches Ready") { sc ->
            ensureCharacterBoneSwitches(sc)
        }
    }

    fun remakeHeroRig() {
        val cur = _uiState.value.scene
        val fresh = SceneSerializer.createStarterScene(
            templateId = if (cur.templateId == "blank") "hero_rig" else cur.templateId,
            title = cur.title
        ).copy(
            projectId = cur.projectId,
            startFrame = cur.startFrame,
            totalFrames = cur.totalFrames,
            fps = cur.fps,
            infiniteExtend = cur.infiniteExtend
        )
        pushSceneUpdate("Remade Hero Character Rig with Head Turn Switch") { fresh }
        _uiState.update {
            it.copy(
                selectedLayerId = "layer_head",
                selectedBoneId = "bone_sw_head_turn"
            )
        }
    }

    fun createSmartBoneAction(
        name: String,
        minDeg: Float,
        maxDeg: Float,
        switchTarget: BoneSwitchTarget = BoneSwitchTarget.NONE,
        targetLayerId: String? = null
    ) {
        val scNow = _uiState.value.scene
        val boneId = _uiState.value.selectedBoneId ?: scNow.bones.firstOrNull()?.id ?: return
        val safeMin = minOf(minDeg, maxDeg)
        val safeMax = maxOf(minDeg, maxDeg).coerceAtLeast(safeMin + 1f)
        val resolvedTargetLayer = when (switchTarget) {
            BoneSwitchTarget.MOUTH_SYNC -> targetLayerId ?: scNow.layers.firstOrNull { it.type == LayerType.SWITCH && it.name.contains("mouth", true) }?.id
            BoneSwitchTarget.EYE -> targetLayerId ?: scNow.layers.firstOrNull { it.type == LayerType.SWITCH && it.name.contains("eye", true) }?.id
            BoneSwitchTarget.SWITCH_LAYER -> targetLayerId ?: scNow.layers.firstOrNull { it.type == LayerType.SWITCH }?.id
            else -> targetLayerId
        }
        val baseSb = SmartBoneAction(
            id = UUID.randomUUID().toString(),
            name = name.ifBlank {
                if (switchTarget != BoneSwitchTarget.NONE) switchTarget.label else "Smart Action"
            },
            boneId = boneId,
            minAngleDeg = safeMin,
            maxAngleDeg = safeMax,
            currentValue = if (switchTarget == BoneSwitchTarget.HEAD_TURN) 0.5f else 0f,
            targetDescription = when (switchTarget) {
                BoneSwitchTarget.NONE -> "Point movement + Layer visibility + Mouth shape"
                BoneSwitchTarget.ACTION -> "Bone Switch controlling character Action"
                BoneSwitchTarget.HEAD_TURN -> "Bone Switch controlling 2.5D Head Turn"
                BoneSwitchTarget.MOUTH_SYNC -> "Bone Switch controlling Mouth Sync phonemes"
                BoneSwitchTarget.EYE -> "Bone Switch controlling Eye state & blink"
                BoneSwitchTarget.SWITCH_LAYER -> "Bone Switch controlling Switch Layer"
            },
            switchTarget = switchTarget,
            targetLayerId = resolvedTargetLayer
        )
        val states = SceneEvaluator.resolveSwitchStates(baseSb, scNow)
        val sb = baseSb.copy(switchStates = states)
        pushSceneUpdate("Created ${if (switchTarget == BoneSwitchTarget.NONE) "Smart Bone" else "Bone Switch"} '${sb.name}'") { sc ->
            val updatedBones = if (switchTarget != BoneSwitchTarget.NONE) {
                sc.bones.map { b ->
                    if (b.id == boneId) b.copy(
                        constraintEnabled = true,
                        minAngleDeg = safeMin,
                        maxAngleDeg = safeMax,
                        angleDeg = b.angleDeg.coerceIn(safeMin, safeMax),
                        boundLayerId = null
                    ) else b
                }
            } else sc.bones
            sc.copy(bones = updatedBones, smartBones = sc.smartBones + sb)
        }
        closeDialog()
    }

    fun dialSmartBone(smartBoneId: String, progress: Float) {
        val p = progress.coerceIn(0f, 1f)
        val scNow = _uiState.value.scene
        val sb = scNow.smartBones.firstOrNull { it.id == smartBoneId } ?: return
        val angle = sb.minAngleDeg + (sb.maxAngleDeg - sb.minAngleDeg) * p
        val frame = _uiState.value.currentFrame
        val stateLabel = if (sb.switchTarget != BoneSwitchTarget.NONE) {
            SceneEvaluator.resolveSwitchStateValue(sb, angle, scNow)
        } else ""
        pushSceneUpdate { sc ->
            val sbs = sc.smartBones.map { if (it.id == smartBoneId) it.copy(currentValue = p) else it }
            val bones = sc.bones.map { if (it.id == sb.boneId) it.copy(angleDeg = angle) else it }
            var layers = sc.layers
            if (sb.switchTarget != BoneSwitchTarget.NONE &&
                sb.switchTarget != BoneSwitchTarget.ACTION &&
                stateLabel.isNotEmpty() &&
                !stateLabel.equals("Auto", ignoreCase = true)
            ) {
                val targetId = resolveTargetSwitchLayerId(sb, sc)
                if (targetId != null) {
                    layers = sc.layers.map { l -> if (l.id == targetId) l.copy(activeSwitchOption = stateLabel) else l }
                }
            }
            val kfs = if (_uiState.value.autoKeyframeEnabled) {
                upsertKeyframe(sc.keyframes, frame, TrackKind.BONE, sb.boneId) { it.copy(angleDeg = angle) }
            } else sc.keyframes
            sc.copy(smartBones = sbs, bones = bones, layers = layers, keyframes = kfs)
        }
        if (stateLabel.isNotEmpty()) {
            _uiState.update { st ->
                st.copy(
                    playingActionId = if (sb.switchTarget == BoneSwitchTarget.ACTION) null else st.playingActionId,
                    statusMessage = "${sb.name}: $stateLabel"
                )
            }
        }
    }

    fun selectSmartBoneSwitchState(smartBoneId: String, stateIndex: Int) {
        val sc = _uiState.value.scene
        val sb = sc.smartBones.firstOrNull { it.id == smartBoneId } ?: return
        val states = SceneEvaluator.resolveSwitchStates(sb, sc)
        if (states.isEmpty()) return
        val idx = stateIndex.coerceIn(0, states.lastIndex)
        val p = if (states.size <= 1) 0f else idx / (states.size - 1f)
        dialSmartBone(smartBoneId, p)
    }

    // Physics
    fun updatePhysics(
        enabled: Boolean? = null,
        gravity: Float? = null,
        wind: Float? = null,
        bounce: Float? = null,
        friction: Float? = null,
        hasPin: Boolean? = null,
        pinX: Float? = null,
        pinY: Float? = null
    ) {
        pushSceneUpdate { sc ->
            val p = sc.physics
            sc.copy(
                physics = p.copy(
                    enabled = enabled ?: p.enabled,
                    gravity = gravity ?: p.gravity,
                    wind = wind ?: p.wind,
                    bounce = bounce ?: p.bounce,
                    friction = friction ?: p.friction,
                    hasPin = hasPin ?: p.hasPin,
                    pinX = pinX ?: p.pinX,
                    pinY = pinY ?: p.pinY
                )
            )
        }
    }

    fun toggleLayerDynamicPhysics(layerId: String) {
        pushSceneUpdate("Toggled Dynamic Physics on layer") { sc ->
            sc.copy(
                physics = sc.physics.copy(enabled = true),
                layers = sc.layers.map { if (it.id == layerId) it.copy(dynamicPhysics = !it.dynamicPhysics) else it }
            )
        }
    }

    // Particles
    fun updateSelectedParticleConfig(transform: (ParticleConfig) -> ParticleConfig) {
        val sel = _uiState.value.scene.layers.firstOrNull { it.id == _uiState.value.selectedLayerId && it.type == LayerType.PARTICLE }
            ?: _uiState.value.scene.layers.firstOrNull { it.type == LayerType.PARTICLE }
        if (sel == null) {
            val newParticle = StudioLayer(
                id = UUID.randomUUID().toString(),
                name = "Particles FX",
                type = LayerType.PARTICLE,
                particleConfig = transform(ParticleConfig())
            )
            pushSceneUpdate("Created Particle Layer") { sc -> sc.copy(layers = sc.layers + newParticle) }
            _uiState.update { it.copy(selectedLayerId = newParticle.id) }
            return
        }
        pushSceneUpdate { sc ->
            sc.copy(layers = sc.layers.map {
                if (it.id == sel.id) it.copy(visible = true, particleConfig = transform(it.particleConfig)) else it
            })
        }
    }

    fun selectParticlePreset(preset: ParticlePreset) {
        updateSelectedParticleConfig { it.copy(preset = preset, colorHex = preset.defaultColorHex) }
    }

    // 3D Camera
    fun updateCamera(transform: (CameraState) -> CameraState) {
        val frame = _uiState.value.currentFrame
        pushSceneUpdate { sc ->
            val nextCam = transform(sc.camera)
            val kfs = if (_uiState.value.autoKeyframeEnabled) {
                upsertKeyframe(sc.keyframes, frame, TrackKind.CAMERA, "camera") {
                    it.copy(
                        cameraPanX = nextCam.panX,
                        cameraPanY = nextCam.panY,
                        cameraZoom = nextCam.zoom,
                        cameraOrbit = nextCam.orbitYaw,
                        cameraRoll = nextCam.rollDeg
                    )
                }
            } else sc.keyframes
            sc.copy(camera = nextCam, keyframes = kfs)
        }
    }

    fun addCameraKeyframe() {
        val frame = _uiState.value.currentFrame
        val cam = _uiState.value.scene.camera
        pushSceneUpdate("Keyframed 3D Camera at Frame $frame") { sc ->
            val kfs = upsertKeyframe(sc.keyframes, frame, TrackKind.CAMERA, "camera") {
                it.copy(
                    cameraPanX = cam.panX,
                    cameraPanY = cam.panY,
                    cameraZoom = cam.zoom,
                    cameraOrbit = cam.orbitYaw,
                    cameraRoll = cam.rollDeg
                )
            }
            sc.copy(keyframes = kfs)
        }
    }

    // Actions
    fun addCustomAction(name: String, durationFrames: Int = 24) {
        val action = StudioAction(UUID.randomUUID().toString(), name.ifBlank { "Custom Action" }, durationFrames, true, "CUSTOM")
        pushSceneUpdate("Added Action '${action.name}'") { sc ->
            val updatedSmartBones = sc.smartBones.map { sb ->
                if (sb.switchTarget == BoneSwitchTarget.ACTION && action.name !in sb.switchStates) {
                    val base = sb.switchStates.ifEmpty { listOf("Off") + sc.actions.map { it.name }.distinct() }
                    sb.copy(switchStates = base + action.name)
                } else sb
            }
            sc.copy(actions = sc.actions + action, smartBones = updatedSmartBones)
        }
        closeDialog()
    }

    fun playAction(action: StudioAction) {
        _uiState.update { it.copy(playingActionId = action.id, statusMessage = "Playing Action: ${action.name}") }
        if (!_uiState.value.isPlaying) togglePlayPause()
    }

    fun stopAction() {
        _uiState.update { it.copy(playingActionId = null, isPlaying = false) }
        playbackJob?.cancel()
    }

    // Offline Audio & Papagayo Lip Sync
    fun playAndAddOfflineSfx(sfx: OfflineSfx) {
        val startFrame = _uiState.value.currentFrame
        viewModelScope.launch {
            OfflineAudioEngine.playSfx(sfx)
            val clip = OfflineAudioEngine.buildClipForSfx(sfx, startFrame)
            pushSceneUpdate("Added offline SFX: ${sfx.label} at F$startFrame") { sc ->
                sc.copy(audioClips = sc.audioClips + clip)
            }
        }
    }

    fun recordMicAndLipSync() {
        if (_uiState.value.isRecordingMic) return
        _uiState.update { it.copy(isRecordingMic = true, statusMessage = "Recording mic offline...") }
        viewModelScope.launch {
            val (clip, segments) = OfflineAudioEngine.recordMicSnippet(2000)
            applyAudioAndLipSync(clip, segments, "Recorded Mic + Auto Lip Sync ready!")
            _uiState.update { it.copy(isRecordingMic = false) }
        }
    }

    fun importAudioAndLipSync(context: Context, uri: Uri, label: String) {
        viewModelScope.launch {
            val (clip, segments) = OfflineAudioEngine.importAudioFromUri(context, uri, label)
            applyAudioAndLipSync(clip, segments, "Imported audio + Auto Lip Sync generated!")
        }
    }

    fun runAutoLipSync() {
        val latestClip = _uiState.value.scene.audioClips.lastOrNull()
        val segments = OfflineAudioEngine.generateLipSyncFromWaveform(
            waveform = latestClip?.waveform ?: emptyList(),
            startFrame = latestClip?.startFrame ?: 0,
            durationFrames = latestClip?.durationFrames ?: 48
        )
        applyAudioAndLipSync(null, segments, "Generated Papagayo Lip Sync Switch Layer (A,E,I,O,U,M,Rest,L,F,W)!")
    }

    private fun applyAudioAndLipSync(
        newClip: AudioClip?,
        segments: List<com.example.model.LipSyncSegment>,
        toast: String
    ) {
        pushSceneUpdate(toast) { sc ->
            val existingMouth = sc.layers.firstOrNull { it.name.contains("mouth", true) && it.type == LayerType.SWITCH }
            val mouthLayer = existingMouth ?: StudioLayer(
                id = "layer_mouth_sw",
                name = "Mouth Switch (LipSync)",
                type = LayerType.SWITCH,
                switchOptions = com.example.model.Phoneme.entries.map { it.code },
                activeSwitchOption = "Rest"
            )
            val updatedLayers = if (existingMouth == null) sc.layers + mouthLayer else sc.layers
            var kfs = sc.keyframes.filterNot { it.trackKind == TrackKind.SWITCH && it.targetId == mouthLayer.id }
            segments.forEach { seg ->
                kfs = kfs + Keyframe(
                    id = UUID.randomUUID().toString(),
                    frame = seg.frame.coerceIn(sc.startFrame.coerceAtLeast(0), sc.totalFrames.coerceAtLeast(sc.startFrame + 1)),
                    trackKind = TrackKind.SWITCH,
                    targetId = mouthLayer.id,
                    easing = EasingType.HOLD,
                    switchValue = seg.phoneme.code
                )
            }
            sc.copy(
                layers = updatedLayers,
                audioClips = if (newClip != null) sc.audioClips + newClip else sc.audioClips,
                lipSyncSegments = segments,
                keyframes = kfs
            )
        }
    }

    // Timeline & Keyframe Editing
    fun setTimelineRange(
        startFrame: Int,
        endFrame: Int,
        fps: Int = _uiState.value.scene.fps,
        infiniteExtend: Boolean = _uiState.value.scene.infiniteExtend
    ) {
        val safeStart = startFrame.coerceAtLeast(0)
        val safeEnd = endFrame.coerceAtLeast(safeStart + 1)
        val safeFps = fps.coerceIn(1, 120)
        val durationSec = (safeEnd - safeStart) / safeFps.toFloat()
        val durationLabel = String.format(java.util.Locale.US, "%.2fs", durationSec)
        pushSceneUpdate("Timeline: F$safeStart – F$safeEnd ($durationLabel @ ${safeFps}fps)") { sc ->
            sc.copy(
                startFrame = safeStart,
                totalFrames = safeEnd,
                fps = safeFps,
                infiniteExtend = infiniteExtend
            )
        }
        _uiState.update {
            it.copy(
                currentFrame = it.currentFrame.coerceIn(safeStart, safeEnd),
                activeDialog = StudioDialog.NONE
            )
        }
    }

    fun toggleInfiniteTimeline() {
        val next = !_uiState.value.scene.infiniteExtend
        pushSceneUpdate(
            if (next) "Infinite Timeline ON (∞) — auto-extends past end" else "Infinite Timeline OFF — stops/loops at End"
        ) { sc ->
            sc.copy(infiniteExtend = next)
        }
    }

    fun setTimelineZoom(zoom: Float) {
        _uiState.update { it.copy(timelineZoom = zoom.coerceIn(1f, 64f)) }
    }

    fun zoomTimelineBy(factor: Float) {
        val next = (_uiState.value.timelineZoom * factor).coerceIn(1f, 64f)
        setTimelineZoom(next)
    }

    fun resetTimelineZoom() = setTimelineZoom(1f)

    fun setCurrentFrame(frame: Int) {
        val sc = _uiState.value.scene
        val minF = sc.startFrame.coerceAtLeast(0)
        val maxF = sc.totalFrames.coerceAtLeast(minF + 1)
        if (sc.infiniteExtend && frame > maxF) {
            updateSceneLive { it.copy(totalFrames = frame) }
            _uiState.update { it.copy(currentFrame = frame.coerceAtLeast(minF)) }
        } else {
            _uiState.update { it.copy(currentFrame = frame.coerceIn(minF, maxF)) }
        }
    }

    fun firstFrame() = setCurrentFrame(_uiState.value.scene.startFrame.coerceAtLeast(0))
    fun lastFrame() = setCurrentFrame(_uiState.value.scene.totalFrames)

    fun prevKey() {
        val sc = _uiState.value.scene
        val minF = sc.startFrame.coerceAtLeast(0)
        val cur = _uiState.value.currentFrame
        val prev = sc.keyframes.map { it.frame }.filter { it in minF until cur }.maxOrNull() ?: minF
        setCurrentFrame(prev)
    }

    fun nextKey() {
        val sc = _uiState.value.scene
        val maxF = sc.totalFrames
        val cur = _uiState.value.currentFrame
        val next = sc.keyframes.map { it.frame }.filter { it > cur && it <= maxF }.minOrNull() ?: maxF
        setCurrentFrame(next)
    }

    fun toggleLoop() = _uiState.update { it.copy(isLooping = !it.isLooping) }

    fun cyclePlaybackSpeed() {
        _uiState.update {
            val next = when (it.playbackSpeed) {
                0.5f -> 1f
                1f -> 2f
                else -> 0.5f
            }
            it.copy(playbackSpeed = next)
        }
    }

    fun togglePlayPause() {
        val nextPlaying = !_uiState.value.isPlaying
        playbackJob?.cancel()
        if (nextPlaying) {
            val st = _uiState.value
            val startF = st.scene.startFrame.coerceAtLeast(0)
            val endF = st.scene.totalFrames.coerceAtLeast(startF + 1)
            val startAt = if (st.currentFrame < startF || (!st.scene.infiniteExtend && st.currentFrame >= endF)) {
                startF
            } else {
                st.currentFrame
            }
            _uiState.update { it.copy(isPlaying = true, currentFrame = startAt) }
            playbackJob = viewModelScope.launch {
                var lastNano = System.nanoTime()
                var accumMs = 0.0
                while (isActive && _uiState.value.isPlaying) {
                    val curState = _uiState.value
                    val fps = curState.scene.fps.coerceIn(1, 120)
                    val speed = curState.playbackSpeed.coerceIn(0.25f, 4f)
                    val frameStepMs = (1000.0 / fps) / speed

                    delay(16L)
                    if (!isActive || !_uiState.value.isPlaying) break

                    val nowNano = System.nanoTime()
                    val elapsedMs = ((nowNano - lastNano) / 1_000_000.0).coerceIn(0.0, 250.0)
                    lastNano = nowNano
                    accumMs += elapsedMs

                    val steps = (accumMs / frameStepMs).toInt().coerceAtMost(8)
                    if (steps <= 0) continue
                    accumMs -= steps * frameStepMs

                    val liveState = _uiState.value
                    val cur = liveState.currentFrame
                    val sStart = liveState.scene.startFrame.coerceAtLeast(0)
                    val sEnd = liveState.scene.totalFrames.coerceAtLeast(sStart + 1)
                    var nextF = cur + steps
                    var stopNow = false

                    if (nextF > sEnd) {
                        if (liveState.scene.infiniteExtend) {
                            // Keep extending timeline seamlessly
                        } else if (liveState.isLooping) {
                            val span = (sEnd - sStart + 1).coerceAtLeast(1)
                            nextF = sStart + ((nextF - sStart) % span)
                        } else {
                            nextF = sEnd
                            stopNow = true
                        }
                    }

                    // Fire any audio SFX clips crossed during playback
                    liveState.scene.audioClips.forEach { clip ->
                        val sfx = clip.sfxType?.let { runCatching { OfflineSfx.valueOf(it) }.getOrNull() }
                        if (sfx != null && clip.startFrame in (cur + 1)..nextF) {
                            launch { OfflineAudioEngine.playSfx(sfx) }
                        }
                    }

                    _uiState.update { stNow ->
                        val updatedScene = if (stNow.scene.infiniteExtend && nextF > stNow.scene.totalFrames) {
                            stNow.scene.copy(totalFrames = nextF)
                        } else stNow.scene
                        stNow.copy(
                            scene = updatedScene,
                            currentFrame = nextF.coerceAtLeast(sStart),
                            physicsTick = stNow.physicsTick + steps,
                            isPlaying = if (stopNow) false else stNow.isPlaying,
                            playingActionId = if (stopNow) null else stNow.playingActionId
                        )
                    }
                    if (stopNow) break
                }
            }
        } else {
            _uiState.update { it.copy(isPlaying = false) }
            scheduleAutoSave(_uiState.value.scene)
        }
    }

    fun selectKeyframe(id: String?) {
        _uiState.update { it.copy(selectedKeyframeId = id) }
    }

    fun copySelectedKeyframe() {
        val id = _uiState.value.selectedKeyframeId ?: return
        val kf = _uiState.value.scene.keyframes.firstOrNull { it.id == id } ?: return
        _uiState.update { it.copy(copiedKeyframe = kf, statusMessage = "Copied keyframe at F${kf.frame}") }
    }

    fun pasteKeyframeAtCurrentFrame() {
        val copied = _uiState.value.copiedKeyframe ?: return
        val frame = _uiState.value.currentFrame
        val pasted = copied.copy(id = UUID.randomUUID().toString(), frame = frame)
        pushSceneUpdate("Pasted keyframe at F$frame") { sc ->
            val filtered = sc.keyframes.filterNot { it.frame == frame && it.trackKind == pasted.trackKind && it.targetId == pasted.targetId }
            sc.copy(keyframes = filtered + pasted)
        }
    }

    fun deleteKeyframe(id: String) {
        pushSceneUpdate("Deleted keyframe") { sc ->
            sc.copy(keyframes = sc.keyframes.filterNot { it.id == id })
        }
        _uiState.update { it.copy(selectedKeyframeId = null) }
    }

    fun setKeyframeEasing(id: String, easing: EasingType) {
        pushSceneUpdate("Easing set to ${easing.label}") { sc ->
            sc.copy(keyframes = sc.keyframes.map { if (it.id == id) it.copy(easing = easing) else it })
        }
    }

    fun addManualKeyframeAtCurrentFrame() {
        val st = _uiState.value
        val frame = st.currentFrame
        val bone = st.scene.bones.firstOrNull { it.id == st.selectedBoneId }
        val layer = st.scene.layers.firstOrNull { it.id == st.selectedLayerId }
        pushSceneUpdate("Keyframed F$frame") { sc ->
            var kfs = sc.keyframes
            if (bone != null) {
                kfs = upsertKeyframe(kfs, frame, TrackKind.BONE, bone.id) { it.copy(angleDeg = bone.angleDeg) }
            }
            if (layer != null) {
                kfs = upsertKeyframe(kfs, frame, TrackKind.LAYER, layer.id) { it.copy(opacity = layer.opacity, posX = layer.translateX, posY = layer.translateY) }
            }
            sc.copy(keyframes = kfs)
        }
    }

    private fun upsertKeyframe(
        list: List<Keyframe>,
        frame: Int,
        track: TrackKind,
        targetId: String,
        defaultEasing: EasingType = EasingType.EASE_IN_OUT,
        update: (Keyframe) -> Keyframe
    ): List<Keyframe> {
        val idx = list.indexOfFirst { it.frame == frame && it.trackKind == track && it.targetId == targetId }
        return if (idx >= 0) {
            list.toMutableList().apply { this[idx] = update(this[idx]) }
        } else {
            val base = Keyframe(
                id = UUID.randomUUID().toString(),
                frame = frame,
                trackKind = track,
                targetId = targetId,
                easing = defaultEasing
            )
            list + update(base)
        }
    }

    // Projects & Export
    fun createNewProject(templateId: String, title: String) {
        val next = SceneSerializer.createStarterScene(templateId, title)
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
            it.copy(
                scene = next,
                currentFrame = next.startFrame.coerceAtLeast(0),
                timelineZoom = 1f,
                selectedLayerId = next.layers.firstOrNull()?.id,
                selectedBoneId = next.bones.firstOrNull()?.id,
                activeDialog = StudioDialog.NONE,
                statusMessage = "Created '$title' offline"
            )
        }
        viewModelScope.launch { repository.saveScene(next) }
    }

    fun loadProject(id: String) {
        viewModelScope.launch {
            val rawLoaded = repository.loadSceneById(id) ?: return@launch
            val loaded = if (rawLoaded.templateId != "blank" && rawLoaded.bones.isNotEmpty()) {
                ensureCharacterBoneSwitches(rawLoaded)
            } else rawLoaded
            undoStack.clear()
            redoStack.clear()
            _uiState.update {
                it.copy(
                    scene = loaded,
                    currentFrame = loaded.startFrame.coerceAtLeast(0),
                    timelineZoom = 1f,
                    selectedLayerId = loaded.layers.firstOrNull()?.id,
                    selectedBoneId = loaded.bones.firstOrNull()?.id,
                    activeDialog = StudioDialog.NONE,
                    statusMessage = "Loaded '${loaded.title}'"
                )
            }
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteProject(id)
            _uiState.update { it.copy(statusMessage = "Deleted local project") }
        }
    }

    fun renameCurrentProject(newTitle: String) {
        if (newTitle.isBlank()) return
        pushSceneUpdate("Renamed project") { sc -> sc.copy(title = newTitle.take(60)) }
    }

    fun exportProjectOffline(context: Context, config: ExportConfig, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(exportProgress = 0.02f) }
            val result = OfflineExportEngine.exportToUri(
                context = context,
                scene = _uiState.value.scene,
                config = config,
                targetUri = uri
            ) { progress ->
                _uiState.update { it.copy(exportProgress = progress) }
            }
            val msg = result.fold(
                onSuccess = {
                    val sc = _uiState.value.scene
                    repository.updateLocalScore(
                        projectTitle = sc.title,
                        keyframesCount = sc.keyframes.size,
                        bonesCount = sc.bones.size,
                        smartBoneCount = sc.smartBones.size,
                        incrementExport = true
                    )
                    it
                },
                onFailure = { "Export error: ${it.localizedMessage ?: "Unsupported codec"}" }
            )
            _uiState.update {
                it.copy(
                    exportProgress = null,
                    activeDialog = StudioDialog.NONE,
                    statusMessage = msg
                )
            }
        }
    }
}
