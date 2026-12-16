package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object SceneSerializer {

    fun toJson(scene: StudioScene): String {
        val root = JSONObject()
        root.put("projectId", scene.projectId)
        root.put("title", scene.title)
        root.put("fps", scene.fps)
        root.put("stageWidth", scene.stageWidth)
        root.put("stageHeight", scene.stageHeight)
        root.put("startFrame", scene.startFrame)
        root.put("totalFrames", scene.totalFrames)
        root.put("infiniteExtend", scene.infiniteExtend)
        root.put("templateId", scene.templateId)

        val layersArr = JSONArray()
        scene.layers.forEach { layer ->
            val obj = JSONObject()
            obj.put("id", layer.id)
            obj.put("name", layer.name)
            obj.put("type", layer.type.name)
            obj.put("visible", layer.visible)
            obj.put("locked", layer.locked)
            obj.put("opacity", layer.opacity.toDouble())
            obj.put("zDepth", layer.zDepth.toDouble())
            if (layer.parentGroupId != null) obj.put("parentGroupId", layer.parentGroupId)
            obj.put("expanded", layer.expanded)
            obj.put("translateX", layer.translateX.toDouble())
            obj.put("translateY", layer.translateY.toDouble())
            if (layer.imageUriString != null) obj.put("imageUriString", layer.imageUriString)
            obj.put("imageScaleX", layer.imageScaleX.toDouble())
            obj.put("imageScaleY", layer.imageScaleY.toDouble())
            obj.put("imageRotationDeg", layer.imageRotationDeg.toDouble())
            obj.put("imageFlipX", layer.imageFlipX)
            obj.put("imageFlipY", layer.imageFlipY)
            obj.put("imageTintHex", layer.imageTintHex)
            obj.put("imageCornerRadius", layer.imageCornerRadius.toDouble())
            obj.put("activeSwitchOption", layer.activeSwitchOption)
            obj.put("dynamicPhysics", layer.dynamicPhysics)
            obj.put("smartWarpEnabled", layer.smartWarpEnabled)
            obj.put("groupMaskMode", layer.groupMaskMode.name)
            obj.put("maskRole", layer.maskRole.name)

            val switchArr = JSONArray()
            layer.switchOptions.forEach { switchArr.put(it) }
            obj.put("switchOptions", switchArr)

            val strokesArr = JSONArray()
            layer.strokes.forEach { stroke ->
                val sObj = JSONObject()
                sObj.put("id", stroke.id)
                sObj.put("shapeKind", stroke.shapeKind.name)
                sObj.put("strokeColorHex", stroke.strokeColorHex)
                sObj.put("fillColorHex", stroke.fillColorHex)
                sObj.put("fillSecondaryColorHex", stroke.fillSecondaryColorHex)
                sObj.put("fillStyle", stroke.fillStyle.name)
                sObj.put("strokeWidth", stroke.strokeWidth.toDouble())
                sObj.put("smoothness", stroke.smoothness.toDouble())
                sObj.put("lineCapRound", stroke.lineCapRound)
                sObj.put("booleanOp", stroke.booleanOp.name)
                sObj.put("maskRole", stroke.maskRole.name)
                sObj.put("textContent", stroke.textContent)
                sObj.put("closed", stroke.closed)
                val ptsArr = JSONArray()
                stroke.points.forEach { pt ->
                    val pObj = JSONObject()
                    pObj.put("x", pt.x.toDouble())
                    pObj.put("y", pt.y.toDouble())
                    pObj.put("c", pt.curvature.toDouble())
                    if (pt.boundBoneId != null) pObj.put("boundBoneId", pt.boundBoneId)
                    if (pt.bindLocalX != null) pObj.put("bindLocalX", pt.bindLocalX.toDouble())
                    if (pt.bindLocalY != null) pObj.put("bindLocalY", pt.bindLocalY.toDouble())
                    ptsArr.put(pObj)
                }
                sObj.put("points", ptsArr)
                strokesArr.put(sObj)
            }
            obj.put("strokes", strokesArr)

            val meshArr = JSONArray()
            layer.meshOffsets.forEach { m ->
                val mObj = JSONObject()
                mObj.put("row", m.row)
                mObj.put("col", m.col)
                mObj.put("dx", m.dx.toDouble())
                mObj.put("dy", m.dy.toDouble())
                meshArr.put(mObj)
            }
            obj.put("meshOffsets", meshArr)

            val pObj = JSONObject()
            pObj.put("preset", layer.particleConfig.preset.name)
            pObj.put("count", layer.particleConfig.count)
            pObj.put("speed", layer.particleConfig.speed.toDouble())
            pObj.put("size", layer.particleConfig.size.toDouble())
            pObj.put("life", layer.particleConfig.life.toDouble())
            pObj.put("gravity", layer.particleConfig.gravity.toDouble())
            pObj.put("wind", layer.particleConfig.wind.toDouble())
            pObj.put("colorHex", layer.particleConfig.colorHex)
            obj.put("particleConfig", pObj)

            layersArr.put(obj)
        }
        root.put("layers", layersArr)

        val bonesArr = JSONArray()
        scene.bones.forEach { b ->
            val bObj = JSONObject()
            bObj.put("id", b.id)
            bObj.put("name", b.name)
            if (b.parentId != null) bObj.put("parentId", b.parentId)
            bObj.put("startX", b.startX.toDouble())
            bObj.put("startY", b.startY.toDouble())
            bObj.put("length", b.length.toDouble())
            bObj.put("angleDeg", b.angleDeg.toDouble())
            bObj.put("strength", b.strength.toDouble())
            bObj.put("isPin", b.isPin)
            bObj.put("constraintEnabled", b.constraintEnabled)
            bObj.put("minAngleDeg", b.minAngleDeg.toDouble())
            bObj.put("maxAngleDeg", b.maxAngleDeg.toDouble())
            if (b.boundLayerId != null) bObj.put("boundLayerId", b.boundLayerId)
            bonesArr.put(bObj)
        }
        root.put("bones", bonesArr)

        val sbArr = JSONArray()
        scene.smartBones.forEach { sb ->
            val sbObj = JSONObject()
            sbObj.put("id", sb.id)
            sbObj.put("name", sb.name)
            sbObj.put("boneId", sb.boneId)
            sbObj.put("minAngleDeg", sb.minAngleDeg.toDouble())
            sbObj.put("maxAngleDeg", sb.maxAngleDeg.toDouble())
            sbObj.put("currentValue", sb.currentValue.toDouble())
            sbObj.put("targetDescription", sb.targetDescription)
            sbObj.put("switchTarget", sb.switchTarget.name)
            if (sb.targetLayerId != null) sbObj.put("targetLayerId", sb.targetLayerId)
            val statesArr = JSONArray()
            sb.switchStates.forEach { statesArr.put(it) }
            sbObj.put("switchStates", statesArr)
            sbArr.put(sbObj)
        }
        root.put("smartBones", sbArr)

        val actArr = JSONArray()
        scene.actions.forEach { a ->
            val aObj = JSONObject()
            aObj.put("id", a.id)
            aObj.put("name", a.name)
            aObj.put("durationFrames", a.durationFrames)
            aObj.put("loop", a.loop)
            aObj.put("presetType", a.presetType)
            actArr.put(aObj)
        }
        root.put("actions", actArr)

        val kfArr = JSONArray()
        scene.keyframes.forEach { k ->
            val kObj = JSONObject()
            kObj.put("id", k.id)
            kObj.put("frame", k.frame)
            kObj.put("trackKind", k.trackKind.name)
            kObj.put("targetId", k.targetId)
            kObj.put("easing", k.easing.name)
            k.angleDeg?.let { kObj.put("angleDeg", it.toDouble()) }
            k.posX?.let { kObj.put("posX", it.toDouble()) }
            k.posY?.let { kObj.put("posY", it.toDouble()) }
            k.opacity?.let { kObj.put("opacity", it.toDouble()) }
            k.switchValue?.let { kObj.put("switchValue", it) }
            k.cameraZoom?.let { kObj.put("cameraZoom", it.toDouble()) }
            k.cameraPanX?.let { kObj.put("cameraPanX", it.toDouble()) }
            k.cameraPanY?.let { kObj.put("cameraPanY", it.toDouble()) }
            k.cameraOrbit?.let { kObj.put("cameraOrbit", it.toDouble()) }
            k.cameraRoll?.let { kObj.put("cameraRoll", it.toDouble()) }
            k.warpActive?.let { kObj.put("warpActive", it) }
            kfArr.put(kObj)
        }
        root.put("keyframes", kfArr)

        val camObj = JSONObject()
        camObj.put("panX", scene.camera.panX.toDouble())
        camObj.put("panY", scene.camera.panY.toDouble())
        camObj.put("zoom", scene.camera.zoom.toDouble())
        camObj.put("orbitYaw", scene.camera.orbitYaw.toDouble())
        camObj.put("rollDeg", scene.camera.rollDeg.toDouble())
        root.put("camera", camObj)

        val physObj = JSONObject()
        physObj.put("enabled", scene.physics.enabled)
        physObj.put("gravity", scene.physics.gravity.toDouble())
        physObj.put("wind", scene.physics.wind.toDouble())
        physObj.put("bounce", scene.physics.bounce.toDouble())
        physObj.put("friction", scene.physics.friction.toDouble())
        physObj.put("pinX", scene.physics.pinX.toDouble())
        physObj.put("pinY", scene.physics.pinY.toDouble())
        physObj.put("hasPin", scene.physics.hasPin)
        root.put("physics", physObj)

        val audioArr = JSONArray()
        scene.audioClips.forEach { clip ->
            val cObj = JSONObject()
            cObj.put("id", clip.id)
            cObj.put("name", clip.name)
            cObj.put("startFrame", clip.startFrame)
            cObj.put("durationFrames", clip.durationFrames)
            clip.sfxType?.let { cObj.put("sfxType", it) }
            val wf = JSONArray()
            clip.waveform.forEach { wf.put(it.toDouble()) }
            cObj.put("waveform", wf)
            audioArr.put(cObj)
        }
        root.put("audioClips", audioArr)

        val lipArr = JSONArray()
        scene.lipSyncSegments.forEach { seg ->
            val lObj = JSONObject()
            lObj.put("frame", seg.frame)
            lObj.put("phoneme", seg.phoneme.name)
            lipArr.put(lObj)
        }
        root.put("lipSyncSegments", lipArr)

        return root.toString()
    }

    fun fromJson(json: String): StudioScene? {
        return try {
            val root = JSONObject(json)
            val layers = mutableListOf<StudioLayer>()
            val layersArr = root.optJSONArray("layers") ?: JSONArray()
            for (i in 0 until layersArr.length()) {
                val obj = layersArr.getJSONObject(i)
                val switchOpts = mutableListOf<String>()
                val swArr = obj.optJSONArray("switchOptions") ?: JSONArray()
                for (j in 0 until swArr.length()) switchOpts.add(swArr.getString(j))

                val strokes = mutableListOf<VectorStroke>()
                val stArr = obj.optJSONArray("strokes") ?: JSONArray()
                for (j in 0 until stArr.length()) {
                    val sObj = stArr.getJSONObject(j)
                    val pts = mutableListOf<VectorPoint>()
                    val pArr = sObj.optJSONArray("points") ?: JSONArray()
                    for (k in 0 until pArr.length()) {
                        val pObj = pArr.getJSONObject(k)
                        pts.add(
                            VectorPoint(
                                x = pObj.optDouble("x", 0.0).toFloat(),
                                y = pObj.optDouble("y", 0.0).toFloat(),
                                curvature = pObj.optDouble("c", 0.5).toFloat(),
                                boundBoneId = if (pObj.has("boundBoneId")) pObj.optString("boundBoneId").takeIf { it.isNotBlank() } else null,
                                bindLocalX = if (pObj.has("bindLocalX")) pObj.optDouble("bindLocalX").toFloat() else null,
                                bindLocalY = if (pObj.has("bindLocalY")) pObj.optDouble("bindLocalY").toFloat() else null
                            )
                        )
                    }
                    strokes.add(
                        VectorStroke(
                            id = sObj.optString("id", UUID.randomUUID().toString()),
                            shapeKind = enumValues<ShapeKind>().firstOrNull { it.name == sObj.optString("shapeKind") } ?: ShapeKind.FREEHAND,
                            points = pts,
                            strokeColorHex = sObj.optLong("strokeColorHex", 0xFF18181B),
                            fillColorHex = sObj.optLong("fillColorHex", 0xFF38BDF8),
                            fillSecondaryColorHex = sObj.optLong("fillSecondaryColorHex", 0xFFE5B84B),
                            fillStyle = enumValues<FillStyle>().firstOrNull { it.name == sObj.optString("fillStyle") } ?: FillStyle.SOLID,
                            strokeWidth = sObj.optDouble("strokeWidth", 6.0).toFloat(),
                            smoothness = sObj.optDouble("smoothness", 4.0).toFloat(),
                            lineCapRound = sObj.optBoolean("lineCapRound", true),
                            booleanOp = enumValues<BooleanOp>().firstOrNull { it.name == sObj.optString("booleanOp") } ?: BooleanOp.NONE,
                            maskRole = enumValues<StrokeMaskRole>().firstOrNull { it.name == sObj.optString("maskRole") } ?: StrokeMaskRole.NORMAL,
                            textContent = sObj.optString("textContent", ""),
                            closed = sObj.optBoolean("closed", false)
                        )
                    )
                }

                val meshOffsets = mutableListOf<MeshVertexOffset>()
                val mArr = obj.optJSONArray("meshOffsets") ?: JSONArray()
                for (j in 0 until mArr.length()) {
                    val mObj = mArr.getJSONObject(j)
                    meshOffsets.add(
                        MeshVertexOffset(
                            row = mObj.optInt("row", 0),
                            col = mObj.optInt("col", 0),
                            dx = mObj.optDouble("dx", 0.0).toFloat(),
                            dy = mObj.optDouble("dy", 0.0).toFloat()
                        )
                    )
                }

                val pObj = obj.optJSONObject("particleConfig")
                val preset = enumValues<ParticlePreset>().firstOrNull { it.name == pObj?.optString("preset") } ?: ParticlePreset.MAGIC
                val particleCfg = ParticleConfig(
                    preset = preset,
                    count = pObj?.optInt("count", 100) ?: 100,
                    speed = pObj?.optDouble("speed", 1.0)?.toFloat() ?: 1.0f,
                    size = pObj?.optDouble("size", 8.0)?.toFloat() ?: 8f,
                    life = pObj?.optDouble("life", 1.0)?.toFloat() ?: 1.0f,
                    gravity = pObj?.optDouble("gravity", 0.35)?.toFloat() ?: 0.35f,
                    wind = pObj?.optDouble("wind", 0.1)?.toFloat() ?: 0.1f,
                    colorHex = pObj?.optLong("colorHex", preset.defaultColorHex) ?: preset.defaultColorHex
                )

                layers.add(
                    StudioLayer(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        name = obj.optString("name", "Layer"),
                        type = enumValues<LayerType>().firstOrNull { it.name == obj.optString("type") } ?: LayerType.VECTOR,
                        visible = obj.optBoolean("visible", true),
                        locked = obj.optBoolean("locked", false),
                        opacity = obj.optDouble("opacity", 1.0).toFloat(),
                        zDepth = obj.optDouble("zDepth", 0.0).toFloat(),
                        parentGroupId = if (obj.has("parentGroupId")) obj.optString("parentGroupId") else null,
                        expanded = obj.optBoolean("expanded", true),
                        translateX = obj.optDouble("translateX", 0.0).toFloat(),
                        translateY = obj.optDouble("translateY", 0.0).toFloat(),
                        strokes = strokes,
                        imageUriString = if (obj.has("imageUriString")) obj.optString("imageUriString") else null,
                        imageScaleX = obj.optDouble("imageScaleX", 1.0).toFloat(),
                        imageScaleY = obj.optDouble("imageScaleY", 1.0).toFloat(),
                        imageRotationDeg = obj.optDouble("imageRotationDeg", 0.0).toFloat(),
                        imageFlipX = obj.optBoolean("imageFlipX", false),
                        imageFlipY = obj.optBoolean("imageFlipY", false),
                        imageTintHex = obj.optLong("imageTintHex", 0xFFFFFFFF),
                        imageCornerRadius = obj.optDouble("imageCornerRadius", 0.0).toFloat(),
                        switchOptions = switchOpts,
                        activeSwitchOption = obj.optString("activeSwitchOption", ""),
                        dynamicPhysics = obj.optBoolean("dynamicPhysics", false),
                        smartWarpEnabled = obj.optBoolean("smartWarpEnabled", false),
                        groupMaskMode = enumValues<GroupMaskMode>().firstOrNull { it.name == obj.optString("groupMaskMode") } ?: GroupMaskMode.NONE,
                        maskRole = enumValues<LayerMaskRole>().firstOrNull { it.name == obj.optString("maskRole") } ?: LayerMaskRole.NORMAL,
                        meshOffsets = meshOffsets,
                        particleConfig = particleCfg
                    )
                )
            }

            val bones = mutableListOf<BoneItem>()
            val bArr = root.optJSONArray("bones") ?: JSONArray()
            for (i in 0 until bArr.length()) {
                val b = bArr.getJSONObject(i)
                bones.add(
                    BoneItem(
                        id = b.optString("id", UUID.randomUUID().toString()),
                        name = b.optString("name", "Bone"),
                        parentId = if (b.has("parentId")) b.optString("parentId") else null,
                        startX = b.optDouble("startX", 960.0).toFloat(),
                        startY = b.optDouble("startY", 540.0).toFloat(),
                        length = b.optDouble("length", 140.0).toFloat(),
                        angleDeg = b.optDouble("angleDeg", -90.0).toFloat(),
                        strength = b.optDouble("strength", 1.0).toFloat(),
                        isPin = b.optBoolean("isPin", false),
                        constraintEnabled = b.optBoolean("constraintEnabled", false),
                        minAngleDeg = b.optDouble("minAngleDeg", -180.0).toFloat(),
                        maxAngleDeg = b.optDouble("maxAngleDeg", 180.0).toFloat(),
                        boundLayerId = if (b.has("boundLayerId")) b.optString("boundLayerId") else null
                    )
                )
            }

            val smartBones = mutableListOf<SmartBoneAction>()
            val sbArr = root.optJSONArray("smartBones") ?: JSONArray()
            for (i in 0 until sbArr.length()) {
                val sb = sbArr.getJSONObject(i)
                val swTarget = enumValues<BoneSwitchTarget>()
                    .firstOrNull { it.name == sb.optString("switchTarget") } ?: BoneSwitchTarget.NONE
                val states = mutableListOf<String>()
                val stArr = sb.optJSONArray("switchStates") ?: JSONArray()
                for (j in 0 until stArr.length()) states.add(stArr.getString(j))
                smartBones.add(
                    SmartBoneAction(
                        id = sb.optString("id", UUID.randomUUID().toString()),
                        name = sb.optString("name", "Smart Bone"),
                        boneId = sb.optString("boneId", ""),
                        minAngleDeg = sb.optDouble("minAngleDeg", -45.0).toFloat(),
                        maxAngleDeg = sb.optDouble("maxAngleDeg", 90.0).toFloat(),
                        currentValue = sb.optDouble("currentValue", 0.0).toFloat(),
                        targetDescription = sb.optString("targetDescription", "Point Morph + Mouth Shape"),
                        switchTarget = swTarget,
                        targetLayerId = if (sb.has("targetLayerId")) sb.optString("targetLayerId") else null,
                        switchStates = states
                    )
                )
            }

            val actions = mutableListOf<StudioAction>()
            val actArr = root.optJSONArray("actions") ?: JSONArray()
            for (i in 0 until actArr.length()) {
                val a = actArr.getJSONObject(i)
                actions.add(
                    StudioAction(
                        id = a.optString("id", UUID.randomUUID().toString()),
                        name = a.optString("name", "Action"),
                        durationFrames = a.optInt("durationFrames", 24),
                        loop = a.optBoolean("loop", true),
                        presetType = a.optString("presetType", "CUSTOM")
                    )
                )
            }

            val keyframes = mutableListOf<Keyframe>()
            val kfArr = root.optJSONArray("keyframes") ?: JSONArray()
            for (i in 0 until kfArr.length()) {
                val k = kfArr.getJSONObject(i)
                keyframes.add(
                    Keyframe(
                        id = k.optString("id", UUID.randomUUID().toString()),
                        frame = k.optInt("frame", 0),
                        trackKind = enumValues<TrackKind>().firstOrNull { it.name == k.optString("trackKind") } ?: TrackKind.BONE,
                        targetId = k.optString("targetId", ""),
                        easing = enumValues<EasingType>().firstOrNull { it.name == k.optString("easing") } ?: EasingType.EASE_IN_OUT,
                        angleDeg = if (k.has("angleDeg")) k.optDouble("angleDeg").toFloat() else null,
                        posX = if (k.has("posX")) k.optDouble("posX").toFloat() else null,
                        posY = if (k.has("posY")) k.optDouble("posY").toFloat() else null,
                        opacity = if (k.has("opacity")) k.optDouble("opacity").toFloat() else null,
                        switchValue = if (k.has("switchValue")) k.optString("switchValue") else null,
                        cameraZoom = if (k.has("cameraZoom")) k.optDouble("cameraZoom").toFloat() else null,
                        cameraPanX = if (k.has("cameraPanX")) k.optDouble("cameraPanX").toFloat() else null,
                        cameraPanY = if (k.has("cameraPanY")) k.optDouble("cameraPanY").toFloat() else null,
                        cameraOrbit = if (k.has("cameraOrbit")) k.optDouble("cameraOrbit").toFloat() else null,
                        cameraRoll = if (k.has("cameraRoll")) k.optDouble("cameraRoll").toFloat() else null,
                        warpActive = if (k.has("warpActive")) k.optBoolean("warpActive") else null
                    )
                )
            }

            val camObj = root.optJSONObject("camera")
            val camera = CameraState(
                panX = camObj?.optDouble("panX", 0.0)?.toFloat() ?: 0f,
                panY = camObj?.optDouble("panY", 0.0)?.toFloat() ?: 0f,
                zoom = camObj?.optDouble("zoom", 1.0)?.toFloat() ?: 1f,
                orbitYaw = camObj?.optDouble("orbitYaw", 0.0)?.toFloat() ?: 0f,
                rollDeg = camObj?.optDouble("rollDeg", 0.0)?.toFloat() ?: 0f
            )

            val physObj = root.optJSONObject("physics")
            val physics = PhysicsConfig(
                enabled = physObj?.optBoolean("enabled", false) ?: false,
                gravity = physObj?.optDouble("gravity", 9.8)?.toFloat() ?: 9.8f,
                wind = physObj?.optDouble("wind", 0.0)?.toFloat() ?: 0f,
                bounce = physObj?.optDouble("bounce", 0.5)?.toFloat() ?: 0.5f,
                friction = physObj?.optDouble("friction", 0.25)?.toFloat() ?: 0.25f,
                pinX = physObj?.optDouble("pinX", 960.0)?.toFloat() ?: 960f,
                pinY = physObj?.optDouble("pinY", 260.0)?.toFloat() ?: 260f,
                hasPin = physObj?.optBoolean("hasPin", false) ?: false
            )

            val clips = mutableListOf<AudioClip>()
            val aArr = root.optJSONArray("audioClips") ?: JSONArray()
            for (i in 0 until aArr.length()) {
                val c = aArr.getJSONObject(i)
                val wf = mutableListOf<Float>()
                val wfArr = c.optJSONArray("waveform") ?: JSONArray()
                for (j in 0 until wfArr.length()) wf.add(wfArr.optDouble(j, 0.3).toFloat())
                clips.add(
                    AudioClip(
                        id = c.optString("id", UUID.randomUUID().toString()),
                        name = c.optString("name", "Audio"),
                        startFrame = c.optInt("startFrame", 0),
                        durationFrames = c.optInt("durationFrames", 36),
                        waveform = wf,
                        sfxType = if (c.has("sfxType")) c.optString("sfxType") else null
                    )
                )
            }

            val lipSegs = mutableListOf<LipSyncSegment>()
            val lArr = root.optJSONArray("lipSyncSegments") ?: JSONArray()
            for (i in 0 until lArr.length()) {
                val l = lArr.getJSONObject(i)
                val ph = enumValues<Phoneme>().firstOrNull { it.name == l.optString("phoneme") } ?: Phoneme.REST
                lipSegs.add(LipSyncSegment(frame = l.optInt("frame", 0), phoneme = ph))
            }

            StudioScene(
                projectId = root.optString("projectId", UUID.randomUUID().toString()),
                title = root.optString("title", "Untitled Scene"),
                fps = root.optInt("fps", 24),
                stageWidth = root.optInt("stageWidth", 1920),
                stageHeight = root.optInt("stageHeight", 1080),
                startFrame = root.optInt("startFrame", 0).coerceAtLeast(0),
                totalFrames = root.optInt("totalFrames", 120).coerceAtLeast(root.optInt("startFrame", 0).coerceAtLeast(0) + 1),
                infiniteExtend = root.optBoolean("infiniteExtend", false),
                templateId = root.optString("templateId", "hero_rig"),
                layers = layers,
                bones = bones,
                smartBones = smartBones,
                actions = actions,
                keyframes = keyframes,
                camera = camera,
                physics = physics,
                audioClips = clips,
                lipSyncSegments = lipSegs
            )
        } catch (_: Exception) {
            null
        }
    }

    fun createStarterScene(templateId: String, title: String = "Tino Hero Rig"): StudioScene {
        val projectId = UUID.randomUUID().toString()
        val defaultActions = listOf(
            StudioAction("act_idle", "Idle", 24, true, "IDLE"),
            StudioAction("act_walk", "Walk", 24, true, "WALK"),
            StudioAction("act_run", "Run", 16, true, "RUN"),
            StudioAction("act_jump", "Jump", 24, false, "JUMP"),
            StudioAction("act_talk", "Talk", 36, true, "TALK"),
            StudioAction("act_blink", "Blink", 12, false, "BLINK"),
            StudioAction("act_custom", "Custom", 24, true, "CUSTOM")
        )

        if (templateId == "blank") {
            return StudioScene(
                projectId = projectId,
                title = title,
                templateId = "blank",
                layers = listOf(
                    StudioLayer(
                        id = "layer_vec_1",
                        name = "Vector Layer 1",
                        type = LayerType.VECTOR
                    )
                ),
                actions = defaultActions
            )
        }

        val charGroupId = "grp_character"
        val layers = mutableListOf(
            StudioLayer(
                id = "layer_bg",
                name = "Studio Backdrop",
                type = LayerType.VECTOR,
                zDepth = -2.0f,
                strokes = listOf(
                    VectorStroke(
                        id = "st_bg",
                        shapeKind = ShapeKind.RECT,
                        points = listOf(VectorPoint(80f, 80f), VectorPoint(1840f, 1000f)),
                        strokeColorHex = 0xFFCBD5E1,
                        fillColorHex = 0xFFF8FAFC,
                        fillSecondaryColorHex = 0xFFE2E8F0,
                        fillStyle = FillStyle.GRADIENT,
                        strokeWidth = 4f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_floor",
                        shapeKind = ShapeKind.LINE,
                        points = listOf(VectorPoint(180f, 880f), VectorPoint(1740f, 880f)),
                        strokeColorHex = 0xFF94A3B8,
                        strokeWidth = 6f
                    ),
                    VectorStroke(
                        id = "st_shadow",
                        shapeKind = ShapeKind.ELLIPSE,
                        points = listOf(VectorPoint(835f, 862f), VectorPoint(1085f, 896f)),
                        strokeColorHex = 0xFFCBD5E1,
                        fillColorHex = 0xFFCBD5E1,
                        strokeWidth = 2f,
                        closed = true
                    )
                )
            ),
            StudioLayer(
                id = charGroupId,
                name = "Hero Character Rig",
                type = LayerType.GROUP,
                expanded = true,
                zDepth = 0f
            ),
            StudioLayer(
                id = "layer_arm_r",
                name = "Arm_R Vector",
                type = LayerType.VECTOR,
                parentGroupId = charGroupId,
                zDepth = 0.05f,
                strokes = listOf(
                    VectorStroke(
                        id = "st_arm_r",
                        shapeKind = ShapeKind.POLYGON,
                        points = listOf(
                            VectorPoint(862f, 452f),
                            VectorPoint(892f, 478f),
                            VectorPoint(784f, 576f),
                            VectorPoint(752f, 548f)
                        ),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFF1D4ED8,
                        fillSecondaryColorHex = 0xFF38BDF8,
                        fillStyle = FillStyle.GRADIENT,
                        strokeWidth = 7f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_hand_r",
                        shapeKind = ShapeKind.ELLIPSE,
                        points = listOf(VectorPoint(732f, 548f), VectorPoint(780f, 594f)),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFFFDE68A,
                        strokeWidth = 6f,
                        closed = true
                    )
                )
            ),
            StudioLayer(
                id = "layer_leg_r",
                name = "Leg_R Vector",
                type = LayerType.VECTOR,
                parentGroupId = charGroupId,
                zDepth = 0.12f,
                strokes = listOf(
                    VectorStroke(
                        id = "st_leg_r",
                        shapeKind = ShapeKind.POLYGON,
                        points = listOf(
                            VectorPoint(968f, 646f),
                            VectorPoint(1018f, 646f),
                            VectorPoint(1014f, 836f),
                            VectorPoint(970f, 836f)
                        ),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFF1E293B,
                        fillSecondaryColorHex = 0xFF334155,
                        fillStyle = FillStyle.GRADIENT,
                        strokeWidth = 7f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_shoe_r",
                        shapeKind = ShapeKind.POLYGON,
                        points = listOf(
                            VectorPoint(966f, 836f),
                            VectorPoint(1016f, 836f),
                            VectorPoint(1042f, 868f),
                            VectorPoint(1042f, 880f),
                            VectorPoint(964f, 880f)
                        ),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFFEF4444,
                        fillSecondaryColorHex = 0xFFE5B84B,
                        fillStyle = FillStyle.GRADIENT,
                        strokeWidth = 6f,
                        closed = true
                    )
                )
            ),
            StudioLayer(
                id = "layer_leg_l",
                name = "Leg_L Vector",
                type = LayerType.VECTOR,
                parentGroupId = charGroupId,
                zDepth = 0.14f,
                strokes = listOf(
                    VectorStroke(
                        id = "st_leg_l",
                        shapeKind = ShapeKind.POLYGON,
                        points = listOf(
                            VectorPoint(902f, 646f),
                            VectorPoint(952f, 646f),
                            VectorPoint(950f, 836f),
                            VectorPoint(906f, 836f)
                        ),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFF334155,
                        fillSecondaryColorHex = 0xFF475569,
                        fillStyle = FillStyle.GRADIENT,
                        strokeWidth = 7f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_shoe_l",
                        shapeKind = ShapeKind.POLYGON,
                        points = listOf(
                            VectorPoint(904f, 836f),
                            VectorPoint(954f, 836f),
                            VectorPoint(956f, 880f),
                            VectorPoint(878f, 880f),
                            VectorPoint(878f, 868f)
                        ),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFFEF4444,
                        fillSecondaryColorHex = 0xFFE5B84B,
                        fillStyle = FillStyle.GRADIENT,
                        strokeWidth = 6f,
                        closed = true
                    )
                )
            ),
            StudioLayer(
                id = "layer_torso",
                name = "Hero Hoodie & Torso",
                type = LayerType.VECTOR,
                parentGroupId = charGroupId,
                zDepth = 0.25f,
                strokes = listOf(
                    VectorStroke(
                        id = "st_neck",
                        shapeKind = ShapeKind.RECT,
                        points = listOf(VectorPoint(938f, 405f), VectorPoint(982f, 448f)),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFFFCD34D,
                        strokeWidth = 6f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_torso",
                        shapeKind = ShapeKind.POLYGON,
                        points = listOf(
                            VectorPoint(870f, 442f),
                            VectorPoint(920f, 430f),
                            VectorPoint(1000f, 430f),
                            VectorPoint(1050f, 442f),
                            VectorPoint(1024f, 650f),
                            VectorPoint(896f, 650f)
                        ),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFF1D4ED8,
                        fillSecondaryColorHex = 0xFF0EA5E9,
                        fillStyle = FillStyle.GRADIENT,
                        strokeWidth = 8f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_belt",
                        shapeKind = ShapeKind.RECT,
                        points = listOf(VectorPoint(897f, 622f), VectorPoint(1023f, 648f)),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFF0F172A,
                        strokeWidth = 5f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_emblem",
                        shapeKind = ShapeKind.STAR,
                        points = listOf(VectorPoint(960f, 522f), VectorPoint(990f, 522f)),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFFE5B84B,
                        strokeWidth = 5f,
                        closed = true
                    )
                )
            ),
            StudioLayer(
                id = "layer_arm_l",
                name = "Arm_L Vector",
                type = LayerType.VECTOR,
                parentGroupId = charGroupId,
                zDepth = 0.42f,
                strokes = listOf(
                    VectorStroke(
                        id = "st_arm_l",
                        shapeKind = ShapeKind.POLYGON,
                        points = listOf(
                            VectorPoint(1042f, 448f),
                            VectorPoint(1160f, 488f),
                            VectorPoint(1148f, 530f),
                            VectorPoint(1028f, 488f)
                        ),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFF38BDF8,
                        fillSecondaryColorHex = 0xFF1D4ED8,
                        fillStyle = FillStyle.GRADIENT,
                        strokeWidth = 7f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_forearm_l",
                        shapeKind = ShapeKind.POLYGON,
                        points = listOf(
                            VectorPoint(1146f, 488f),
                            VectorPoint(1235f, 492f),
                            VectorPoint(1235f, 522f),
                            VectorPoint(1146f, 526f)
                        ),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFF0EA5E9,
                        strokeWidth = 6f,
                        closed = true
                    )
                )
            ),
            StudioLayer(
                id = "layer_hand_sw",
                name = "Hand Switch L",
                type = LayerType.SWITCH,
                parentGroupId = charGroupId,
                zDepth = 0.45f,
                switchOptions = listOf("Hand_Open", "Hand_Closed", "Hand_Point"),
                activeSwitchOption = "Hand_Open"
            ),
            StudioLayer(
                id = "layer_head",
                name = "Head & Hair",
                type = LayerType.VECTOR,
                parentGroupId = charGroupId,
                zDepth = 0.55f,
                strokes = listOf(
                    VectorStroke(
                        id = "st_ear_l",
                        shapeKind = ShapeKind.ELLIPSE,
                        points = listOf(VectorPoint(842f, 290f), VectorPoint(874f, 342f)),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFFF59E0B,
                        strokeWidth = 6f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_ear_r",
                        shapeKind = ShapeKind.ELLIPSE,
                        points = listOf(VectorPoint(1046f, 290f), VectorPoint(1078f, 342f)),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFFF59E0B,
                        strokeWidth = 6f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_head",
                        shapeKind = ShapeKind.ELLIPSE,
                        points = listOf(VectorPoint(860f, 206f), VectorPoint(1060f, 412f)),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFFFDE68A,
                        fillSecondaryColorHex = 0xFFFBBF24,
                        fillStyle = FillStyle.GRADIENT,
                        strokeWidth = 8f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_cheek_l",
                        shapeKind = ShapeKind.ELLIPSE,
                        points = listOf(VectorPoint(886f, 334f), VectorPoint(916f, 352f)),
                        strokeColorHex = 0xFFFCA5A5,
                        fillColorHex = 0xFFFCA5A5,
                        strokeWidth = 1f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_cheek_r",
                        shapeKind = ShapeKind.ELLIPSE,
                        points = listOf(VectorPoint(1004f, 334f), VectorPoint(1034f, 352f)),
                        strokeColorHex = 0xFFFCA5A5,
                        fillColorHex = 0xFFFCA5A5,
                        strokeWidth = 1f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_nose",
                        shapeKind = ShapeKind.POLYGON,
                        points = listOf(
                            VectorPoint(960f, 318f),
                            VectorPoint(970f, 334f),
                            VectorPoint(956f, 338f)
                        ),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFFF59E0B,
                        strokeWidth = 4f,
                        closed = false
                    ),
                    VectorStroke(
                        id = "st_hair",
                        shapeKind = ShapeKind.POLYGON,
                        points = listOf(
                            VectorPoint(858f, 286f),
                            VectorPoint(852f, 224f),
                            VectorPoint(892f, 184f),
                            VectorPoint(946f, 166f),
                            VectorPoint(1008f, 174f),
                            VectorPoint(1056f, 206f),
                            VectorPoint(1064f, 286f),
                            VectorPoint(1036f, 244f),
                            VectorPoint(990f, 228f),
                            VectorPoint(946f, 246f),
                            VectorPoint(912f, 226f),
                            VectorPoint(880f, 248f)
                        ),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFF1E293B,
                        fillSecondaryColorHex = 0xFF334155,
                        fillStyle = FillStyle.GRADIENT,
                        strokeWidth = 7f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_eye_l",
                        shapeKind = ShapeKind.ELLIPSE,
                        points = listOf(VectorPoint(910f, 285f), VectorPoint(940f, 325f)),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFF0F172A,
                        strokeWidth = 4f,
                        closed = true
                    ),
                    VectorStroke(
                        id = "st_eye_r",
                        shapeKind = ShapeKind.ELLIPSE,
                        points = listOf(VectorPoint(985f, 285f), VectorPoint(1015f, 325f)),
                        strokeColorHex = 0xFF0F172A,
                        fillColorHex = 0xFF0F172A,
                        strokeWidth = 4f,
                        closed = true
                    )
                )
            ),
            StudioLayer(
                id = "layer_eye_sw",
                name = "Eye Switch",
                type = LayerType.SWITCH,
                parentGroupId = charGroupId,
                zDepth = 0.72f,
                switchOptions = listOf("Open", "Half", "Blink", "Wide", "Wink_L", "Happy", "Angry"),
                activeSwitchOption = "Open"
            ),
            StudioLayer(
                id = "layer_mouth_sw",
                name = "Mouth Switch (LipSync)",
                type = LayerType.SWITCH,
                parentGroupId = charGroupId,
                zDepth = 0.7f,
                switchOptions = Phoneme.entries.map { it.code },
                activeSwitchOption = Phoneme.REST.code
            ),
            StudioLayer(
                id = "layer_fx",
                name = "Magic Sparkles",
                type = LayerType.PARTICLE,
                zDepth = 1.5f,
                visible = templateId == "particle_stage" || templateId == "hero_rig",
                particleConfig = ParticleConfig(
                    preset = if (templateId == "particle_stage") ParticlePreset.CONFETTI else ParticlePreset.MAGIC,
                    count = 90,
                    speed = 1.1f,
                    size = 9f
                )
            )
        )

        val bones = listOf(
            BoneItem("bone_root", "Root", null, 960f, 645f, 90f, -90f, 1.4f, isPin = true),
            BoneItem("bone_spine", "Spine", "bone_root", 960f, 640f, 195f, -90f, 1.3f, boundLayerId = "layer_torso"),
            BoneItem("bone_head", "Head", "bone_spine", 960f, 445f, 175f, -90f, 1.2f, boundLayerId = "layer_head"),
            BoneItem("bone_arm_l", "Arm_L", "bone_spine", 1038f, 464f, 115f, 24f, 1.0f, constraintEnabled = true, minAngleDeg = -60f, maxAngleDeg = 120f, boundLayerId = "layer_arm_l"),
            BoneItem("bone_elbow_l", "Elbow_L", "bone_arm_l", 1142f, 508f, 95f, 6f, 0.9f, constraintEnabled = true, minAngleDeg = 0f, maxAngleDeg = 150f, boundLayerId = "layer_hand_sw"),
            BoneItem("bone_arm_r", "Arm_R", "bone_spine", 878f, 464f, 130f, 142f, 1.0f, boundLayerId = "layer_arm_r"),
            BoneItem("bone_leg_l", "Leg_L", "bone_root", 928f, 648f, 115f, 92f, 1.0f, boundLayerId = "layer_leg_l"),
            BoneItem("bone_knee_l", "Knee_L", "bone_leg_l", 925f, 763f, 105f, 90f, 0.9f, constraintEnabled = true, minAngleDeg = 0f, maxAngleDeg = 140f),
            BoneItem("bone_leg_r", "Leg_R", "bone_root", 992f, 648f, 115f, 88f, 1.0f, boundLayerId = "layer_leg_r"),
            BoneItem("bone_sw_action", "SW_Action", null, 1380f, 210f, 100f, 0f, 1.0f, constraintEnabled = true, minAngleDeg = 0f, maxAngleDeg = 180f),
            BoneItem("bone_sw_head_turn", "SW_HeadTurn", null, 1380f, 380f, 100f, 90f, 1.0f, constraintEnabled = true, minAngleDeg = 0f, maxAngleDeg = 180f),
            BoneItem("bone_sw_mouth", "SW_Mouth", null, 1380f, 550f, 100f, 0f, 1.0f, constraintEnabled = true, minAngleDeg = 0f, maxAngleDeg = 180f),
            BoneItem("bone_sw_eye", "SW_Eye", null, 1380f, 720f, 100f, 0f, 1.0f, constraintEnabled = true, minAngleDeg = 0f, maxAngleDeg = 180f)
        )

        val smartBones = listOf(
            SmartBoneAction(
                id = "sb_sw_action",
                name = "Action Switch",
                boneId = "bone_sw_action",
                minAngleDeg = 0f,
                maxAngleDeg = 180f,
                currentValue = 0f,
                targetDescription = "Rotate bone to switch Action (Off/Idle/Walk/Run/Jump/Talk/Blink)",
                switchTarget = BoneSwitchTarget.ACTION,
                switchStates = listOf("Off", "Idle", "Walk", "Run", "Jump", "Talk", "Blink")
            ),
            SmartBoneAction(
                id = "sb_sw_head_turn",
                name = "Head Turn Switch",
                boneId = "bone_sw_head_turn",
                minAngleDeg = 0f,
                maxAngleDeg = 180f,
                currentValue = 0.5f,
                targetDescription = "Rotate bone to turn head (Left_90 / Left_45 / Center / Right_45 / Right_90)",
                switchTarget = BoneSwitchTarget.HEAD_TURN,
                switchStates = listOf("Left_90", "Left_45", "Center", "Right_45", "Right_90")
            ),
            SmartBoneAction(
                id = "sb_sw_mouth",
                name = "Mouth Sync Switch",
                boneId = "bone_sw_mouth",
                minAngleDeg = 0f,
                maxAngleDeg = 180f,
                currentValue = 0f,
                targetDescription = "Rotate bone to control Mouth Sync (Auto/Rest/A/E/I/O/U/M/L/F/W)",
                switchTarget = BoneSwitchTarget.MOUTH_SYNC,
                targetLayerId = "layer_mouth_sw",
                switchStates = listOf("Auto", "Rest", "A", "E", "I", "O", "U", "M", "L", "F", "W")
            ),
            SmartBoneAction(
                id = "sb_sw_eye",
                name = "Eye Switch",
                boneId = "bone_sw_eye",
                minAngleDeg = 0f,
                maxAngleDeg = 180f,
                currentValue = 0f,
                targetDescription = "Rotate bone to switch Eye state (Open/Half/Blink/Wide/Wink_L/Happy/Angry)",
                switchTarget = BoneSwitchTarget.EYE,
                targetLayerId = "layer_eye_sw",
                switchStates = listOf("Open", "Half", "Blink", "Wide", "Wink_L", "Happy", "Angry")
            ),
            SmartBoneAction("sb_smile", "Smile", "bone_head", -25f, 25f, 0.4f, "Mouth curvature & cheek lift"),
            SmartBoneAction("sb_blink", "Blink", "bone_head", -15f, 15f, 0.0f, "Eyelid closure visibility"),
            SmartBoneAction("sb_arm_bend", "Arm Bend", "bone_elbow_l", 0f, 150f, 0.25f, "Bicep bulge & sleeve morph")
        )

        val keyframes = listOf(
            Keyframe("kf_1", 0, TrackKind.BONE, "bone_arm_l", EasingType.EASE_IN_OUT, angleDeg = 24f),
            Keyframe("kf_2", 24, TrackKind.BONE, "bone_arm_l", EasingType.EASE_IN_OUT, angleDeg = -32f),
            Keyframe("kf_3", 48, TrackKind.BONE, "bone_arm_l", EasingType.EASE_IN_OUT, angleDeg = 24f),
            Keyframe("kf_4", 0, TrackKind.BONE, "bone_elbow_l", EasingType.EASE_IN_OUT, angleDeg = 10f),
            Keyframe("kf_5", 24, TrackKind.BONE, "bone_elbow_l", EasingType.EASE_IN_OUT, angleDeg = 78f),
            Keyframe("kf_6", 48, TrackKind.BONE, "bone_elbow_l", EasingType.EASE_IN_OUT, angleDeg = 10f),
            Keyframe("kf_7", 0, TrackKind.CAMERA, "camera", EasingType.EASE_IN_OUT, cameraZoom = 1.0f, cameraPanX = 0f, cameraPanY = 0f, cameraOrbit = 0f, cameraRoll = 0f),
            Keyframe("kf_8", 60, TrackKind.CAMERA, "camera", EasingType.EASE_IN_OUT, cameraZoom = 1.18f, cameraPanX = 25f, cameraPanY = -12f, cameraOrbit = 6f, cameraRoll = 0f),
            Keyframe("kf_9", 120, TrackKind.CAMERA, "camera", EasingType.EASE_IN_OUT, cameraZoom = 1.0f, cameraPanX = 0f, cameraPanY = 0f, cameraOrbit = 0f, cameraRoll = 0f),
            Keyframe("kf_10", 0, TrackKind.SWITCH, "layer_mouth_sw", EasingType.HOLD, switchValue = "Rest"),
            Keyframe("kf_11", 12, TrackKind.SWITCH, "layer_mouth_sw", EasingType.HOLD, switchValue = "A"),
            Keyframe("kf_12", 24, TrackKind.SWITCH, "layer_mouth_sw", EasingType.HOLD, switchValue = "O"),
            Keyframe("kf_13", 36, TrackKind.SWITCH, "layer_mouth_sw", EasingType.HOLD, switchValue = "E"),
            Keyframe("kf_14", 48, TrackKind.SWITCH, "layer_mouth_sw", EasingType.HOLD, switchValue = "Rest"),
            Keyframe("kf_15", 0, TrackKind.LAYER, "layer_fx", EasingType.LINEAR, opacity = 0.85f)
        )

        val physicsEnabled = templateId == "physics_lab"
        val finalLayers = if (physicsEnabled) {
            layers.map { if (it.id == "layer_head" || it.id == "layer_arm_l") it.copy(dynamicPhysics = true) else it }
        } else layers

        return StudioScene(
            projectId = projectId,
            title = title,
            fps = 24,
            stageWidth = 1920,
            stageHeight = 1080,
            totalFrames = 120,
            templateId = templateId,
            layers = finalLayers,
            bones = bones,
            smartBones = smartBones,
            actions = defaultActions,
            keyframes = keyframes,
            physics = PhysicsConfig(enabled = physicsEnabled, gravity = 9.8f, bounce = 0.5f, hasPin = physicsEnabled),
            audioClips = listOf(
                AudioClip(
                    id = "clip_intro",
                    name = "Pop_Intro_SFX",
                    startFrame = 12,
                    durationFrames = 24,
                    waveform = listOf(0.2f, 0.85f, 0.6f, 0.95f, 0.45f, 0.7f, 0.3f, 0.55f, 0.2f, 0.15f),
                    sfxType = OfflineSfx.POP.name
                )
            ),
            lipSyncSegments = listOf(
                LipSyncSegment(0, Phoneme.REST),
                LipSyncSegment(12, Phoneme.A),
                LipSyncSegment(18, Phoneme.M),
                LipSyncSegment(24, Phoneme.O),
                LipSyncSegment(32, Phoneme.E),
                LipSyncSegment(40, Phoneme.L),
                LipSyncSegment(48, Phoneme.REST)
            )
        )
    }

    fun isLegacyStarterRig(scene: StudioScene): Boolean {
        val hasOldLegsLayer = scene.layers.any { it.id == "layer_legs" }
        val hasNewRightArm = scene.layers.any { it.id == "layer_arm_r" }
        val hasNewHair = scene.layers.flatMap { it.strokes }.any { it.id == "st_hair" }
        return hasOldLegsLayer && !hasNewRightArm && !hasNewHair
    }
}
