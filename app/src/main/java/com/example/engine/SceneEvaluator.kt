package com.example.engine

import com.example.model.BoneItem
import com.example.model.BoneSwitchTarget
import com.example.model.CameraState
import com.example.model.EasingType
import com.example.model.Keyframe
import com.example.model.LayerType
import com.example.model.ParticlePreset
import com.example.model.Phoneme
import com.example.model.SmartBoneAction
import com.example.model.StudioLayer
import com.example.model.StudioScene
import com.example.model.TrackKind
import com.example.model.VectorPoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

data class EvaluatedBone(
    val bone: BoneItem,
    val worldStartX: Float,
    val worldStartY: Float,
    val worldEndX: Float,
    val worldEndY: Float,
    val worldAngleDeg: Float,
    val localAngleDeg: Float
)

data class EvaluatedParticle(
    val x: Float,
    val y: Float,
    val radius: Float,
    val alpha: Float,
    val colorHex: Long,
    val rotationDeg: Float
)

data class EvaluatedScene(
    val frame: Int,
    val camera: CameraState,
    val bones: Map<String, EvaluatedBone>,
    val smartBoneProgress: Map<String, Float>,
    val smartBoneSwitchStates: Map<String, String> = emptyMap(),
    val headTurnFactor: Float = 0f,
    val activeActionLabel: String? = null,
    val layerOffsets: Map<String, Pair<Float, Float>>,
    val layerOpacities: Map<String, Float>,
    val activeSwitches: Map<String, String>,
    val particlesByLayer: Map<String, List<EvaluatedParticle>>
)

object SceneEvaluator {

    fun resolveSwitchStates(sb: SmartBoneAction, scene: StudioScene): List<String> {
        if (sb.switchStates.isNotEmpty()) return sb.switchStates
        return when (sb.switchTarget) {
            BoneSwitchTarget.NONE -> emptyList()
            BoneSwitchTarget.ACTION -> listOf("Off") + scene.actions.map { it.name }.distinct()
            BoneSwitchTarget.HEAD_TURN -> listOf("Left_90", "Left_45", "Center", "Right_45", "Right_90")
            BoneSwitchTarget.MOUTH_SYNC -> listOf("Auto") + Phoneme.entries.map { it.code }
            BoneSwitchTarget.EYE -> listOf("Open", "Half", "Blink", "Wide", "Wink_L", "Happy", "Angry")
            BoneSwitchTarget.SWITCH_LAYER -> {
                val targetOpts = sb.targetLayerId?.let { lid ->
                    scene.layers.firstOrNull { it.id == lid }?.switchOptions
                }?.takeIf { it.isNotEmpty() }
                targetOpts ?: listOf("State 1", "State 2", "State 3")
            }
        }
    }

    fun resolveSwitchStateValue(sb: SmartBoneAction, localAngleDeg: Float, scene: StudioScene): String {
        val states = resolveSwitchStates(sb, scene)
        if (states.isEmpty()) return ""
        val span = (sb.maxAngleDeg - sb.minAngleDeg).coerceAtLeast(1f)
        val norm = ((localAngleDeg - sb.minAngleDeg) / span).coerceIn(0f, 1f)
        val idx = (norm * (states.size - 1)).roundToInt().coerceIn(0, states.lastIndex)
        return states[idx]
    }

    fun evaluate(
        scene: StudioScene,
        frame: Int,
        activeActionName: String? = null,
        physicsTick: Int = 0
    ): EvaluatedScene {
        val camera = evaluateCamera(scene, frame)

        // Resolve Action Bone Switch first so its angle can drive Actions when playing normally
        val actionSwitchSb = scene.smartBones.firstOrNull { it.switchTarget == BoneSwitchTarget.ACTION }
        val boneDrivenActionName = actionSwitchSb?.let { sb ->
            val bone = scene.bones.firstOrNull { it.id == sb.boneId } ?: return@let null
            val kfs = scene.keyframes
                .filter { it.trackKind == TrackKind.BONE && it.targetId == bone.id && it.angleDeg != null }
                .sortedBy { it.frame }
            val rawAngle = interpolateFloat(kfs, frame) { it.angleDeg } ?: bone.angleDeg
            val clamped = if (bone.constraintEnabled) rawAngle.coerceIn(minOf(bone.minAngleDeg, bone.maxAngleDeg), maxOf(bone.minAngleDeg, bone.maxAngleDeg)) else rawAngle
            resolveSwitchStateValue(sb, clamped, scene)
                .takeIf { !it.equals("Off", ignoreCase = true) && !it.equals("None", ignoreCase = true) }
        }
        val effectiveActionName = activeActionName ?: boneDrivenActionName
        val switchControlBoneIds = scene.smartBones
            .filter { it.switchTarget != BoneSwitchTarget.NONE }
            .map { it.boneId }
            .toSet()

        val evaluatedBones = evaluateBones(scene, frame, effectiveActionName, switchControlBoneIds)

        // Smart bone normalized progress (0f..1f) + discrete switch state resolution
        val sbProgress = mutableMapOf<String, Float>()
        val sbSwitchStates = mutableMapOf<String, String>()
        scene.smartBones.forEach { sb ->
            val bone = evaluatedBones[sb.boneId]
            val span = (sb.maxAngleDeg - sb.minAngleDeg).coerceAtLeast(1f)
            val norm = if (bone != null) {
                ((bone.localAngleDeg - sb.minAngleDeg) / span).coerceIn(0f, 1f)
            } else {
                sb.currentValue.coerceIn(0f, 1f)
            }
            sbProgress[sb.id] = norm
            if (sb.switchTarget != BoneSwitchTarget.NONE) {
                val angle = bone?.localAngleDeg ?: (sb.minAngleDeg + span * norm)
                val stateLabel = resolveSwitchStateValue(sb, angle, scene)
                if (stateLabel.isNotEmpty()) {
                    sbSwitchStates[sb.id] = stateLabel
                }
            }
        }

        val headTurnSb = scene.smartBones.firstOrNull { it.switchTarget == BoneSwitchTarget.HEAD_TURN }
        val headTurnFactor = if (headTurnSb != null) {
            val p = (sbProgress[headTurnSb.id] ?: 0.5f).coerceIn(0f, 1f)
            ((p - 0.5f) * 2f).coerceIn(-1f, 1f)
        } else 0f

        val mouthSwitchSb = scene.smartBones.firstOrNull { it.switchTarget == BoneSwitchTarget.MOUTH_SYNC }
        val eyeSwitchSb = scene.smartBones.firstOrNull { it.switchTarget == BoneSwitchTarget.EYE }
        val legacyBlinkSb = scene.smartBones.firstOrNull {
            it.switchTarget == BoneSwitchTarget.NONE && it.name.contains("blink", ignoreCase = true)
        }

        // Layer translations & physics simulation + opacity keyframes
        val layerOffsets = mutableMapOf<String, Pair<Float, Float>>()
        val layerOpacities = mutableMapOf<String, Float>()
        val activeSwitches = mutableMapOf<String, String>()
        val particlesByLayer = mutableMapOf<String, List<EvaluatedParticle>>()

        val simTimeSec = ((if (physicsTick > 0) physicsTick else frame) / scene.fps.toFloat()).coerceAtLeast(0f)

        scene.layers.forEach { layer ->
            var dx = layer.translateX
            var dy = layer.translateY

            // Layer keyframes
            val layerPosKfs = scene.keyframes
                .filter { it.trackKind == TrackKind.LAYER && it.targetId == layer.id && (it.posX != null || it.posY != null) }
                .sortedBy { it.frame }
            if (layerPosKfs.isNotEmpty()) {
                val kx = interpolateFloat(layerPosKfs, frame) { it.posX }
                val ky = interpolateFloat(layerPosKfs, frame) { it.posY }
                if (kx != null) dx = kx
                if (ky != null) dy = ky
            }

            // Opacity keyframes
            val opKfs = scene.keyframes
                .filter { it.trackKind == TrackKind.LAYER && it.targetId == layer.id && it.opacity != null }
                .sortedBy { it.frame }
            var opacity = interpolateFloat(opKfs, frame) { it.opacity } ?: layer.opacity

            // Legacy smart bone "Blink" drives non-switch eye layer opacity if no Eye Switch layer exists
            if (legacyBlinkSb != null && layer.type != LayerType.SWITCH && layer.name.contains("eye", ignoreCase = true)) {
                val p = sbProgress[legacyBlinkSb.id] ?: 0f
                if (p > 0.75f) opacity *= 0.1f
            }

            // Physics simulation for dynamic layers
            if (scene.physics.enabled && layer.dynamicPhysics && simTimeSec > 0f) {
                if (scene.physics.hasPin) {
                    val swing = sin(simTimeSec * 4.2f) * (22f + abs(scene.physics.wind) * 14f)
                    val swayY = abs(cos(simTimeSec * 4.2f)) * 12f
                    dx += swing + scene.physics.wind * 18f
                    dy += swayY
                } else {
                    val g = scene.physics.gravity * 36f
                    val rawDrop = 0.5f * g * simTimeSec * simTimeSec
                    val floorMax = 210f
                    if (rawDrop <= floorMax) {
                        dy += rawDrop
                    } else {
                        val overshoot = rawDrop - floorMax
                        val bounceAmp = floorMax * scene.physics.bounce * 0.45f * (1f - scene.physics.friction * 0.5f)
                        val bounceWave = abs(sin(overshoot * 0.045f)) * bounceAmp
                        dy += floorMax - bounceWave
                    }
                    dx += scene.physics.wind * simTimeSec * 42f
                }
            }

            layerOffsets[layer.id] = dx to dy
            layerOpacities[layer.id] = opacity.coerceIn(0f, 1f)

            // Switch layer resolution (Bone Switch -> Keyframes -> Lip Sync -> Talk/Blink Action)
            if (layer.switchOptions.isNotEmpty() || layer.type == LayerType.SWITCH) {
                val swKfs = scene.keyframes
                    .filter { it.trackKind == TrackKind.SWITCH && it.targetId == layer.id && it.switchValue != null }
                    .sortedBy { it.frame }
                var resolvedSwitch = layer.activeSwitchOption
                if (swKfs.isNotEmpty()) {
                    val activeKf = swKfs.lastOrNull { it.frame <= frame } ?: swKfs.first()
                    resolvedSwitch = activeKf.switchValue ?: resolvedSwitch
                }

                val customLayerSb = scene.smartBones.firstOrNull {
                    it.switchTarget == BoneSwitchTarget.SWITCH_LAYER && it.targetLayerId == layer.id
                }
                if (customLayerSb != null) {
                    val swVal = sbSwitchStates[customLayerSb.id]
                    if (!swVal.isNullOrEmpty() && !swVal.equals("Auto", ignoreCase = true)) {
                        resolvedSwitch = swVal
                    }
                }

                val isMouthLayer = mouthSwitchSb?.targetLayerId == layer.id || layer.name.contains("mouth", ignoreCase = true)
                if (isMouthLayer) {
                    val mouthBoneState = mouthSwitchSb?.let { sbSwitchStates[it.id] }
                    if (!mouthBoneState.isNullOrEmpty() && !mouthBoneState.equals("Auto", ignoreCase = true)) {
                        resolvedSwitch = mouthBoneState
                    } else {
                        if (scene.lipSyncSegments.isNotEmpty() && effectiveActionName != "Talk") {
                            val seg = scene.lipSyncSegments.sortedBy { it.frame }.lastOrNull { it.frame <= frame }
                            if (seg != null) {
                                resolvedSwitch = seg.phoneme.code
                            }
                        }
                        if (effectiveActionName == "Talk") {
                            val mouthCycle = listOf(Phoneme.REST, Phoneme.A, Phoneme.O, Phoneme.E, Phoneme.M, Phoneme.A, Phoneme.U)
                            resolvedSwitch = mouthCycle[(frame / 3) % mouthCycle.size].code
                        }
                    }
                }

                val isEyeLayer = eyeSwitchSb?.targetLayerId == layer.id || layer.name.contains("eye", ignoreCase = true)
                if (isEyeLayer) {
                    val eyeBoneState = eyeSwitchSb?.let { sbSwitchStates[it.id] }
                    if (effectiveActionName == "Blink") {
                        val cycle = frame % 24
                        resolvedSwitch = when {
                            cycle in 9..11 || cycle == 15 -> "Half"
                            cycle in 12..14 -> "Blink"
                            else -> eyeBoneState ?: "Open"
                        }
                    } else if (!eyeBoneState.isNullOrEmpty()) {
                        resolvedSwitch = eyeBoneState
                    } else if (legacyBlinkSb != null) {
                        val p = sbProgress[legacyBlinkSb.id] ?: 0f
                        if (p > 0.75f) resolvedSwitch = "Blink"
                    }
                }

                activeSwitches[layer.id] = resolvedSwitch
            }

            if (layer.type == LayerType.PARTICLE && layer.visible) {
                particlesByLayer[layer.id] = evaluateParticles(layer, frame, scene.fps)
            }
        }

        return EvaluatedScene(
            frame = frame,
            camera = camera,
            bones = evaluatedBones,
            smartBoneProgress = sbProgress,
            smartBoneSwitchStates = sbSwitchStates,
            headTurnFactor = headTurnFactor,
            activeActionLabel = effectiveActionName,
            layerOffsets = layerOffsets,
            layerOpacities = layerOpacities,
            activeSwitches = activeSwitches,
            particlesByLayer = particlesByLayer
        )
    }

    private fun evaluateCamera(scene: StudioScene, frame: Int): CameraState {
        val camKfs = scene.keyframes
            .filter { it.trackKind == TrackKind.CAMERA }
            .sortedBy { it.frame }
        if (camKfs.isEmpty()) return scene.camera
        return CameraState(
            panX = interpolateFloat(camKfs, frame) { it.cameraPanX } ?: scene.camera.panX,
            panY = interpolateFloat(camKfs, frame) { it.cameraPanY } ?: scene.camera.panY,
            zoom = (interpolateFloat(camKfs, frame) { it.cameraZoom } ?: scene.camera.zoom).coerceIn(0.3f, 4f),
            orbitYaw = interpolateFloat(camKfs, frame) { it.cameraOrbit } ?: scene.camera.orbitYaw,
            rollDeg = interpolateFloat(camKfs, frame) { it.cameraRoll } ?: scene.camera.rollDeg
        )
    }

    private fun evaluateBones(
        scene: StudioScene,
        frame: Int,
        activeActionName: String?,
        switchControlBoneIds: Set<String>
    ): Map<String, EvaluatedBone> {
        val result = linkedMapOf<String, EvaluatedBone>()
        val boneById = scene.bones.associateBy { it.id }

        fun getAnimatedLocalAngle(bone: BoneItem): Float {
            val kfs = scene.keyframes
                .filter { it.trackKind == TrackKind.BONE && it.targetId == bone.id && it.angleDeg != null }
                .sortedBy { it.frame }
            var angle = interpolateFloat(kfs, frame) { it.angleDeg } ?: bone.angleDeg

            // Action preset procedural modulation (skip switch-control bones so dials stay accurate)
            if (activeActionName != null && bone.id !in switchControlBoneIds) {
                val phase = (frame / 24f) * 2f * PI.toFloat()
                angle += when (activeActionName) {
                    "Idle" -> sin(phase) * 4f
                    "Walk" -> when {
                        bone.name.contains("Leg_L", true) -> sin(phase) * 26f
                        bone.name.contains("Leg_R", true) -> -sin(phase) * 26f
                        bone.name.contains("Arm_L", true) -> -sin(phase) * 20f
                        bone.name.contains("Arm_R", true) -> sin(phase) * 20f
                        else -> sin(phase * 2f) * 3f
                    }
                    "Run" -> when {
                        bone.name.contains("Leg_L", true) -> sin(phase * 1.6f) * 44f
                        bone.name.contains("Leg_R", true) -> -sin(phase * 1.6f) * 44f
                        bone.name.contains("Arm_L", true) -> -sin(phase * 1.6f) * 38f
                        bone.name.contains("Arm_R", true) -> sin(phase * 1.6f) * 38f
                        bone.name.contains("Spine", true) -> 12f
                        else -> 0f
                    }
                    "Jump" -> when {
                        bone.name.contains("Arm", true) -> -42f * abs(sin(phase))
                        bone.name.contains("Knee", true) -> 45f * abs(sin(phase))
                        else -> 0f
                    }
                    "Talk" -> when {
                        bone.name.contains("Head", true) -> sin(phase * 1.3f) * 5f
                        bone.name.contains("Arm", true) -> sin(phase) * 6f
                        else -> 0f
                    }
                    "Blink" -> 0f
                    else -> sin(phase) * 8f
                }
            }

            if (bone.constraintEnabled) {
                val safeMin = minOf(bone.minAngleDeg, bone.maxAngleDeg)
                val safeMax = maxOf(bone.minAngleDeg, bone.maxAngleDeg)
                angle = angle.coerceIn(safeMin, safeMax)
            }
            return if (angle.isFinite()) angle else bone.angleDeg
        }

        val visiting = mutableSetOf<String>()
        fun resolve(bone: BoneItem): EvaluatedBone {
            result[bone.id]?.let { return it }
            val localAngle = getAnimatedLocalAngle(bone)
            val parentEval = if (bone.parentId != null && bone.id !in visiting) {
                visiting.add(bone.id)
                val resolvedParent = boneById[bone.parentId]?.takeIf { it.id !in visiting }?.let { resolve(it) }
                visiting.remove(bone.id)
                resolvedParent
            } else null
            val startX = parentEval?.worldEndX ?: bone.startX
            val startY = parentEval?.worldEndY ?: bone.startY
            val worldAngle = if (parentEval != null) {
                localAngle + (parentEval.worldAngleDeg - (boneById[bone.parentId]?.angleDeg ?: parentEval.worldAngleDeg))
            } else {
                localAngle
            }
            val rad = Math.toRadians(worldAngle.toDouble())
            val endX = startX + (cos(rad) * bone.length).toFloat()
            val endY = startY + (sin(rad) * bone.length).toFloat()
            return EvaluatedBone(
                bone = bone,
                worldStartX = startX,
                worldStartY = startY,
                worldEndX = endX,
                worldEndY = endY,
                worldAngleDeg = worldAngle,
                localAngleDeg = localAngle
            ).also { result[bone.id] = it }
        }

        scene.bones.forEach { resolve(it) }
        return result
    }

    private fun evaluateParticles(layer: StudioLayer, frame: Int, fps: Int): List<EvaluatedParticle> {
        val cfg = layer.particleConfig
        val rng = Random(layer.id.hashCode() + 42)
        val t = frame / fps.toFloat()
        val count = cfg.count.coerceIn(10, 220)
        val list = ArrayList<EvaluatedParticle>(count)

        for (i in 0 until count) {
            val seedX = rng.nextFloat() * 1920f
            val seedY = rng.nextFloat() * 1080f
            val phase = rng.nextFloat() * 5.0f
            val lifeSpan = (cfg.life * 2.2f).coerceAtLeast(0.4f)
            val age = ((t * cfg.speed + phase) % lifeSpan) / lifeSpan

            val (x, y, col) = when (cfg.preset) {
                ParticlePreset.RAIN -> {
                    val rx = (seedX + age * cfg.wind * 420f + 1920f) % 1920f
                    val ry = (seedY + age * (1100f + cfg.gravity * 900f)) % 1080f
                    Triple(rx, ry, cfg.colorHex)
                }
                ParticlePreset.FIRE -> {
                    val fx = 960f + (seedX - 960f) * 0.18f + sin(age * 10f + i) * 28f + cfg.wind * age * 140f
                    val fy = 860f - age * 460f * cfg.speed
                    val fCol = if (age < 0.35f) 0xFFFDE047 else if (age < 0.7f) cfg.colorHex else 0xFFDC2626
                    Triple(fx, fy, fCol)
                }
                ParticlePreset.SMOKE -> {
                    val sx = 960f + (seedX - 960f) * 0.22f + cfg.wind * age * 280f + sin(age * 4f + i) * 30f
                    val sy = 840f - age * 520f * cfg.speed
                    Triple(sx, sy, cfg.colorHex)
                }
                ParticlePreset.MAGIC -> {
                    val mx = 960f + cos(age * 6.28f + i) * (80f + (i % 7) * 42f) + cfg.wind * age * 100f
                    val my = 500f + sin(age * 6.28f + i * 0.7f) * (60f + (i % 5) * 35f) - age * 140f
                    val mCol = if (i % 2 == 0) cfg.colorHex else 0xFFE5B84B
                    Triple(mx, my, mCol)
                }
                ParticlePreset.CONFETTI -> {
                    val cx = (seedX + sin(age * 8f + i) * 45f + cfg.wind * age * 220f + 1920f) % 1920f
                    val cy = (seedY + age * (480f + cfg.gravity * 520f)) % 1080f
                    val palette = listOf(0xFFE5B84B, 0xFF38BDF8, 0xFFEF4444, 0xFF10B981, 0xFFA855F7)
                    Triple(cx, cy, palette[i % palette.size])
                }
                ParticlePreset.LEAVES -> {
                    val lx = (seedX + sin(age * 5f + i) * 90f + cfg.wind * age * 360f + 1920f) % 1920f
                    val ly = (seedY + age * (320f + cfg.gravity * 360f)) % 1080f
                    Triple(lx, ly, cfg.colorHex)
                }
            }

            list.add(
                EvaluatedParticle(
                    x = x,
                    y = y,
                    radius = cfg.size * (1f - age * 0.35f).coerceAtLeast(0.3f),
                    alpha = (1f - age * 0.7f).coerceIn(0.15f, 0.95f),
                    colorHex = col,
                    rotationDeg = (age * 360f + i * 27f) % 360f
                )
            )
        }
        return list
    }

    private fun interpolateFloat(
        keyframes: List<Keyframe>,
        frame: Int,
        selector: (Keyframe) -> Float?
    ): Float? {
        val valid = keyframes.filter { selector(it) != null }
        if (valid.isEmpty()) return null
        val prev = valid.lastOrNull { it.frame <= frame }
        val next = valid.firstOrNull { it.frame > frame }
        if (prev == null) return selector(valid.first())
        if (next == null) return selector(prev)
        if (prev.easing == EasingType.HOLD || prev.frame == next.frame) return selector(prev)

        val rawT = ((frame - prev.frame).toFloat() / (next.frame - prev.frame).toFloat()).coerceIn(0f, 1f)
        val t = when (prev.easing) {
            EasingType.LINEAR -> rawT
            EasingType.EASE_IN_OUT -> rawT * rawT * (3f - 2f * rawT)
            EasingType.HOLD -> 0f
        }
        val v1 = selector(prev)!!
        val v2 = selector(next)!!
        return v1 + (v2 - v1) * t
    }

    fun resolveVectorPoint(
        pt: VectorPoint,
        evaluatedBones: Map<String, EvaluatedBone>,
        layerBoundBone: EvaluatedBone? = null
    ): Pair<Float, Float> {
        val boneId = pt.boundBoneId
        if (boneId != null) {
            val eb = evaluatedBones[boneId]
            val lx = pt.bindLocalX
            val ly = pt.bindLocalY
            if (eb != null && lx != null && ly != null) {
                val rad = Math.toRadians(eb.worldAngleDeg.toDouble())
                val wx = eb.worldStartX + (lx * cos(rad) - ly * sin(rad)).toFloat()
                val wy = eb.worldStartY + (lx * sin(rad) + ly * cos(rad)).toFloat()
                return wx to wy
            }
        }
        if (layerBoundBone != null) {
            val deltaDeg = layerBoundBone.worldAngleDeg - layerBoundBone.bone.angleDeg
            if (abs(deltaDeg) > 0.001f) {
                val rad = Math.toRadians(deltaDeg.toDouble())
                val px = pt.x - layerBoundBone.worldStartX
                val py = pt.y - layerBoundBone.worldStartY
                val rx = layerBoundBone.worldStartX + (px * cos(rad) - py * sin(rad)).toFloat()
                val ry = layerBoundBone.worldStartY + (px * sin(rad) + py * cos(rad)).toFloat()
                return rx to ry
            }
        }
        return pt.x to pt.y
    }

    fun toBoneLocalCoords(
        worldX: Float,
        worldY: Float,
        eb: EvaluatedBone
    ): Pair<Float, Float> {
        val dx = worldX - eb.worldStartX
        val dy = worldY - eb.worldStartY
        val rad = Math.toRadians(-eb.worldAngleDeg.toDouble())
        val localX = (dx * cos(rad) - dy * sin(rad)).toFloat()
        val localY = (dx * sin(rad) + dy * cos(rad)).toFloat()
        return localX to localY
    }
}
