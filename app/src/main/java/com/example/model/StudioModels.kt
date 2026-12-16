package com.example.model

enum class ToolType(val label: String, val group: String) {
    SELECT("Select", "Transform"),
    TRANSFORM_POINTS("Points", "Transform"),
    BONE("Bone", "Rigging"),
    REPARENT_BONE("Reparent", "Rigging"),
    BONE_STRENGTH("Strength", "Rigging"),
    PIN_BONE("Pin Bone", "Rigging"),
    SMART_BONE("Smart Bone", "Rigging"),
    BIND_POINTS("Bind Pts", "Rigging"),
    DRAW("Draw", "Vector"),
    ADD_POINT("Add Pt", "Vector"),
    CURVATURE("Curve", "Vector"),
    FILL("Fill", "Vector"),
    ERASER("Eraser", "Vector"),
    SHAPES("Shapes", "Vector"),
    TEXT("Text", "Vector"),
    SMART_WARP("Warp 8x8", "Mesh"),
    CAMERA("Camera", "3D"),
    PHYSICS("Physics", "Sim"),
    PARTICLES("Particles", "Sim"),
    AUDIO("Audio", "Sound"),
    LAYERS("Layers", "Panel"),
    HAND("Hand", "View"),
    ZOOM("Zoom", "View"),
    EYEDROPPER("Picker", "Color")
}

enum class LayerType(val badge: String) {
    VECTOR("V"),
    IMAGE("IMG"),
    BONE("B"),
    GROUP("GRP"),
    SWITCH("SW"),
    PARTICLE("PRT")
}

enum class FillStyle(val label: String) {
    SOLID("Solid"),
    GRADIENT("Gradient"),
    PATTERN("Pattern")
}

enum class ShapeKind(val label: String) {
    FREEHAND("Freehand"),
    LINE("Line"),
    RECT("Rect"),
    ELLIPSE("Ellipse"),
    STAR("Star"),
    POLYGON("Polygon"),
    TEXT("Text")
}

enum class BooleanOp(val label: String) {
    NONE("Normal"),
    ADD("Add"),
    SUBTRACT("Subtract"),
    INTERSECT("Intersect")
}

enum class GroupMaskMode(val label: String) {
    NONE("No Masking"),
    HIDE_ALL("Hide All"),
    REVEAL_ALL("Reveal All")
}

enum class LayerMaskRole(val label: String) {
    NORMAL("Mask This"),
    ADD_TO_MASK("+ Add Mask"),
    SUBTRACT_FROM_MASK("- Cutout"),
    IGNORE_MASK("Don't Mask")
}

enum class StrokeMaskRole(val label: String) {
    NORMAL("Normal"),
    MASK_ADD("Mask Reveal"),
    MASK_SUBTRACT("Mask Cutout")
}

enum class ParticlePreset(val label: String, val defaultColorHex: Long) {
    RAIN("Rain", 0xFF60A5FA),
    FIRE("Fire", 0xFFF97316),
    SMOKE("Smoke", 0xFF9CA3AF),
    MAGIC("Magic", 0xFFC084FC),
    CONFETTI("Confetti", 0xFFE5B84B),
    LEAVES("Leaves", 0xFF34D399)
}

enum class TrackKind(val label: String) {
    BONE("Bone"),
    LAYER("Layer"),
    CAMERA("Camera"),
    SWITCH("Switch"),
    AUDIO("Audio")
}

enum class EasingType(val label: String) {
    LINEAR("Linear"),
    EASE_IN_OUT("Ease In/Out"),
    HOLD("Hold")
}

enum class Phoneme(val code: String) {
    REST("Rest"),
    A("A"),
    E("E"),
    I("I"),
    O("O"),
    U("U"),
    M("M"),
    L("L"),
    F("F"),
    W("W")
}

enum class InspectorTab(val label: String) {
    LAYERS("Layers"),
    BONES("Bones"),
    STYLES("Styles"),
    ACTIONS("Actions")
}

enum class OfflineSfx(val label: String, val durationMs: Int) {
    POP("Pop", 110),
    JUMP("Jump", 220),
    COIN("Coin", 260),
    WHOOSH("Whoosh", 320),
    HIT("Hit", 160),
    LASER("Laser", 240),
    EXPLOSION("Explosion", 480),
    STEP("Step", 90),
    BELL("Bell", 420),
    SUCCESS("Success", 380),
    FAIL("Fail", 340)
}

data class VectorPoint(
    val x: Float,
    val y: Float,
    val curvature: Float = 0.5f,
    val boundBoneId: String? = null,
    val bindLocalX: Float? = null,
    val bindLocalY: Float? = null
)

data class VectorStroke(
    val id: String,
    val shapeKind: ShapeKind = ShapeKind.FREEHAND,
    val points: List<VectorPoint>,
    val strokeColorHex: Long = 0xFF18181B,
    val fillColorHex: Long = 0xFF38BDF8,
    val fillSecondaryColorHex: Long = 0xFFE5B84B,
    val fillStyle: FillStyle = FillStyle.SOLID,
    val strokeWidth: Float = 6f,
    val smoothness: Float = 4f,
    val lineCapRound: Boolean = true,
    val booleanOp: BooleanOp = BooleanOp.NONE,
    val maskRole: StrokeMaskRole = StrokeMaskRole.NORMAL,
    val textContent: String = "",
    val closed: Boolean = false
)

data class MeshVertexOffset(
    val row: Int,
    val col: Int,
    val dx: Float,
    val dy: Float
)

data class BoneItem(
    val id: String,
    val name: String,
    val parentId: String? = null,
    val startX: Float,
    val startY: Float,
    val length: Float,
    val angleDeg: Float,
    val strength: Float = 1.0f,
    val isPin: Boolean = false,
    val constraintEnabled: Boolean = false,
    val minAngleDeg: Float = -180f,
    val maxAngleDeg: Float = 180f,
    val boundLayerId: String? = null
)

enum class BoneSwitchTarget(val label: String) {
    NONE("Morph Only"),
    ACTION("Action Switch"),
    HEAD_TURN("Head Turn"),
    MOUTH_SYNC("Mouth Sync"),
    EYE("Eye Switch"),
    SWITCH_LAYER("Switch Layer")
}

data class SmartBoneAction(
    val id: String,
    val name: String,
    val boneId: String,
    val minAngleDeg: Float = -45f,
    val maxAngleDeg: Float = 90f,
    val currentValue: Float = 0f,
    val targetDescription: String = "Point Morph + Mouth Shape",
    val switchTarget: BoneSwitchTarget = BoneSwitchTarget.NONE,
    val targetLayerId: String? = null,
    val switchStates: List<String> = emptyList()
)

data class StudioAction(
    val id: String,
    val name: String,
    val durationFrames: Int = 24,
    val loop: Boolean = true,
    val presetType: String = "CUSTOM"
)

data class Keyframe(
    val id: String,
    val frame: Int,
    val trackKind: TrackKind,
    val targetId: String,
    val easing: EasingType = EasingType.EASE_IN_OUT,
    val angleDeg: Float? = null,
    val posX: Float? = null,
    val posY: Float? = null,
    val opacity: Float? = null,
    val switchValue: String? = null,
    val cameraZoom: Float? = null,
    val cameraPanX: Float? = null,
    val cameraPanY: Float? = null,
    val cameraOrbit: Float? = null,
    val cameraRoll: Float? = null,
    val warpActive: Boolean? = null
)

data class CameraState(
    val panX: Float = 0f,
    val panY: Float = 0f,
    val zoom: Float = 1f,
    val orbitYaw: Float = 0f,
    val rollDeg: Float = 0f
)

data class PhysicsConfig(
    val enabled: Boolean = false,
    val gravity: Float = 9.8f,
    val wind: Float = 0f,
    val bounce: Float = 0.5f,
    val friction: Float = 0.25f,
    val pinX: Float = 960f,
    val pinY: Float = 260f,
    val hasPin: Boolean = false
)

data class ParticleConfig(
    val preset: ParticlePreset = ParticlePreset.MAGIC,
    val count: Int = 100,
    val speed: Float = 1.0f,
    val size: Float = 8f,
    val life: Float = 1.0f,
    val gravity: Float = 0.35f,
    val wind: Float = 0.1f,
    val colorHex: Long = ParticlePreset.MAGIC.defaultColorHex
)

data class AudioClip(
    val id: String,
    val name: String,
    val startFrame: Int = 0,
    val durationFrames: Int = 36,
    val waveform: List<Float> = emptyList(),
    val sfxType: String? = null
)

data class LipSyncSegment(
    val frame: Int,
    val phoneme: Phoneme
)

data class StudioLayer(
    val id: String,
    val name: String,
    val type: LayerType,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val opacity: Float = 1.0f,
    val zDepth: Float = 0f,
    val parentGroupId: String? = null,
    val expanded: Boolean = true,
    val translateX: Float = 0f,
    val translateY: Float = 0f,
    val strokes: List<VectorStroke> = emptyList(),
    val imageUriString: String? = null,
    val imageScaleX: Float = 1.0f,
    val imageScaleY: Float = 1.0f,
    val imageRotationDeg: Float = 0f,
    val imageFlipX: Boolean = false,
    val imageFlipY: Boolean = false,
    val imageTintHex: Long = 0xFFFFFFFF,
    val imageCornerRadius: Float = 0f,
    val switchOptions: List<String> = emptyList(),
    val activeSwitchOption: String = "",
    val dynamicPhysics: Boolean = false,
    val smartWarpEnabled: Boolean = false,
    val groupMaskMode: GroupMaskMode = GroupMaskMode.NONE,
    val maskRole: LayerMaskRole = LayerMaskRole.NORMAL,
    val meshOffsets: List<MeshVertexOffset> = emptyList(),
    val particleConfig: ParticleConfig = ParticleConfig()
)

data class StudioScene(
    val projectId: String,
    val title: String,
    val fps: Int = 24,
    val stageWidth: Int = 1920,
    val stageHeight: Int = 1080,
    val startFrame: Int = 0,
    val totalFrames: Int = 120,
    val infiniteExtend: Boolean = false,
    val templateId: String = "hero_rig",
    val layers: List<StudioLayer> = emptyList(),
    val bones: List<BoneItem> = emptyList(),
    val smartBones: List<SmartBoneAction> = emptyList(),
    val actions: List<StudioAction> = emptyList(),
    val keyframes: List<Keyframe> = emptyList(),
    val camera: CameraState = CameraState(),
    val physics: PhysicsConfig = PhysicsConfig(),
    val audioClips: List<AudioClip> = emptyList(),
    val lipSyncSegments: List<LipSyncSegment> = emptyList()
)
