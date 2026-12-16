package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.example.engine.EvaluatedBone
import com.example.engine.EvaluatedScene
import com.example.engine.SceneEvaluator
import com.example.model.BooleanOp
import com.example.model.FillStyle
import com.example.model.GroupMaskMode
import com.example.model.LayerMaskRole
import com.example.model.LayerType
import com.example.model.ParticlePreset
import com.example.model.SceneSerializer
import com.example.model.ShapeKind
import com.example.model.StrokeMaskRole
import com.example.model.StudioLayer
import com.example.model.StudioScene
import com.example.model.VectorPoint
import com.example.model.VectorStroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    MP4("MP4 Video", "mp4", "video/mp4"),
    GIF("Animated GIF", "gif", "image/gif"),
    PNG_SEQUENCE("PNG Sequence (ZIP)", "zip", "application/zip"),
    SPRITE_SHEET("Sprite Sheet (PNG)", "png", "image/png"),
    TOONZITY_FILE("Toonzity File", "toonzity", "application/json")
}

enum class ExportResolution(val label: String, val width: Int, val height: Int) {
    HD_720P("720p (1280x720)", 1280, 720),
    FHD_1080P("1080p (1920x1080)", 1920, 1080),
    UHD_4K("4K (3840x2160)", 3840, 2160)
}

data class ExportConfig(
    val format: ExportFormat = ExportFormat.MP4,
    val resolution: ExportResolution = ExportResolution.FHD_1080P,
    val fps: Int = 24,
    val qualityPercent: Int = 90,
    val transparentBackground: Boolean = false
)

object OfflineExportEngine {

    suspend fun exportToUri(
        context: Context,
        scene: StudioScene,
        config: ExportConfig,
        targetUri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (config.format == ExportFormat.TOONZITY_FILE) {
                val json = SceneSerializer.toJson(scene)
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output stream")
                onProgress(1f)
                return@withContext Result.success("Exported ${scene.title}.toonzity offline!")
            }

            val imageBitmaps = decodeLayerBitmaps(context, scene)
            try {
                if (config.format == ExportFormat.MP4) {
                    val tempFile = File(context.cacheDir, "toonzity_export_${System.currentTimeMillis()}.mp4")
                    encodeMp4Offline(scene, config, tempFile, imageBitmaps, onProgress)
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        tempFile.inputStream().use { input -> input.copyTo(out) }
                    } ?: error("Cannot open output stream")
                    tempFile.delete()
                    return@withContext Result.success("Exported MP4 offline (${config.resolution.label}, ${config.fps}fps, No Watermark)!")
                }

                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    when (config.format) {
                        ExportFormat.GIF -> encodeGifOffline(scene, config, out, imageBitmaps, onProgress)
                        ExportFormat.PNG_SEQUENCE -> encodePngZipOffline(scene, config, out, imageBitmaps, onProgress)
                        ExportFormat.SPRITE_SHEET -> encodeSpriteSheetOffline(scene, config, out, imageBitmaps, onProgress)
                        else -> Unit
                    }
                } ?: error("Cannot open output stream")
            } finally {
                imageBitmaps.values.forEach { bmp ->
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }

            Result.success("Exported ${config.format.label} offline (No Watermark)!")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeLayerBitmaps(context: Context, scene: StudioScene): Map<String, Bitmap> {
        val map = mutableMapOf<String, Bitmap>()
        scene.layers.forEach { layer ->
            val uriStr = layer.imageUriString
            if (layer.type == LayerType.IMAGE && !uriStr.isNullOrBlank()) {
                try {
                    val uri = Uri.parse(uriStr)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    }
                    var sample = 1
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxDim / sample > 1920) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    val bmp = context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                    if (bmp != null) {
                        map[layer.id] = bmp
                    }
                } catch (_: Exception) {
                }
            }
        }
        return map
    }

    private fun encodeMp4Offline(
        scene: StudioScene,
        config: ExportConfig,
        outputFile: File,
        imageBitmaps: Map<String, Bitmap>,
        onProgress: (Float) -> Unit
    ) {
        // Align to 16-pixel macroblock multiples; cap MP4 surface to 1920x1080 if encoder limits 4K on mobile
        val width = (config.resolution.width.coerceAtMost(1920) / 16) * 16
        val height = (config.resolution.height.coerceAtMost(1080) / 16) * 16
        val startF = scene.startFrame.coerceAtLeast(0)
        val endF = scene.totalFrames.coerceAtLeast(startF + 1)
        val rawFrameCount = (endF - startF).coerceAtLeast(1)
        val frameStep = if (rawFrameCount > 3600) (rawFrameCount / 3600).coerceAtLeast(1) else 1
        val exportFrames = (startF until endF step frameStep).toList().ifEmpty { listOf(startF) }
        val totalFrames = exportFrames.size
        val bitrate = (width * height * 4 * (config.qualityPercent / 100f)).toInt().coerceIn(2_000_000, 12_000_000)

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, config.fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val surface = codec.createInputSurface()
        codec.start()

        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) codec.signalEndOfInputStream()
            while (true) {
                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) break
                } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    trackIndex = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    muxerStarted = true
                } else if (outIndex >= 0) {
                    val encodedData = codec.getOutputBuffer(outIndex)
                    if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                        }
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }

        try {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val bmpCanvas = Canvas(bitmap)
            exportFrames.forEachIndexed { idx, f ->
                val eval = SceneEvaluator.evaluate(scene, f)
                renderSceneToAndroidCanvas(bmpCanvas, scene, eval, width, height, transparentBg = false, imageBitmaps = imageBitmaps)

                val surfCanvas = surface.lockCanvas(null)
                try {
                    surfCanvas.drawBitmap(bitmap, 0f, 0f, null)
                } finally {
                    surface.unlockCanvasAndPost(surfCanvas)
                }
                drainEncoder(false)
                onProgress((idx + 1).toFloat() / totalFrames)
            }
            bitmap.recycle()
            drainEncoder(true)
        } finally {
            try {
                codec.stop()
            } catch (_: Exception) {}
            codec.release()
            if (muxerStarted) {
                try {
                    muxer.stop()
                } catch (_: Exception) {}
            }
            muxer.release()
        }
    }

    private fun encodePngZipOffline(
        scene: StudioScene,
        config: ExportConfig,
        out: OutputStream,
        imageBitmaps: Map<String, Bitmap>,
        onProgress: (Float) -> Unit
    ) {
        val w = config.resolution.width.coerceAtMost(1920)
        val h = config.resolution.height.coerceAtMost(1080)
        val startF = scene.startFrame.coerceAtLeast(0)
        val endF = scene.totalFrames.coerceAtLeast(startF + 1)
        val span = (endF - startF).coerceAtLeast(1)
        val step = when {
            span > 1800 -> (span / 600).coerceAtLeast(1)
            span > 60 -> 2
            else -> 1
        }
        val frames = (startF until endF step step).toList().ifEmpty { listOf(startF) }
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        ZipOutputStream(out).use { zip ->
            frames.forEachIndexed { idx, frameNum ->
                val eval = SceneEvaluator.evaluate(scene, frameNum)
                renderSceneToAndroidCanvas(canvas, scene, eval, w, h, config.transparentBackground, imageBitmaps)
                zip.putNextEntry(ZipEntry("frame_${frameNum.toString().padStart(4, '0')}.png"))
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, zip)
                zip.closeEntry()
                onProgress((idx + 1).toFloat() / frames.size)
            }
        }
        bitmap.recycle()
    }

    private fun encodeSpriteSheetOffline(
        scene: StudioScene,
        config: ExportConfig,
        out: OutputStream,
        imageBitmaps: Map<String, Bitmap>,
        onProgress: (Float) -> Unit
    ) {
        val cols = 4
        val rows = 4
        val totalCells = cols * rows
        val cellW = 480
        val cellH = 270
        val sheet = Bitmap.createBitmap(cellW * cols, cellH * rows, Bitmap.Config.ARGB_8888)
        val sheetCanvas = Canvas(sheet)
        if (!config.transparentBackground) {
            sheetCanvas.drawColor(Color.WHITE)
        }
        val cellBmp = Bitmap.createBitmap(cellW, cellH, Bitmap.Config.ARGB_8888)
        val cellCanvas = Canvas(cellBmp)

        val startF = scene.startFrame.coerceAtLeast(0)
        val span = (scene.totalFrames - startF).coerceAtLeast(1)
        for (i in 0 until totalCells) {
            val frameNum = startF + (i * span) / totalCells
            val eval = SceneEvaluator.evaluate(scene, frameNum)
            renderSceneToAndroidCanvas(cellCanvas, scene, eval, cellW, cellH, config.transparentBackground, imageBitmaps)
            val cx = (i % cols) * cellW.toFloat()
            val cy = (i / cols) * cellH.toFloat()
            sheetCanvas.drawBitmap(cellBmp, cx, cy, null)
            onProgress((i + 1).toFloat() / totalCells)
        }
        sheet.compress(Bitmap.CompressFormat.PNG, 100, out)
        cellBmp.recycle()
        sheet.recycle()
    }

    private fun encodeGifOffline(
        scene: StudioScene,
        config: ExportConfig,
        out: OutputStream,
        imageBitmaps: Map<String, Bitmap>,
        onProgress: (Float) -> Unit
    ) {
        val w = 480
        val h = 270
        val startF = scene.startFrame.coerceAtLeast(0)
        val endF = scene.totalFrames.coerceAtLeast(startF + 1)
        val span = (endF - startF).coerceAtLeast(1)
        val step = (span / 60).coerceAtLeast(4)
        val frameIndices = (startF until endF step step).toList().ifEmpty { listOf(startF) }
        val delayCs = (100 / config.fps.coerceIn(12, 30)).coerceAtLeast(3)

        // Simple deterministic 6-bit 64-color web-safe palette (plus transparency index 0 if needed)
        val palette = IntArray(256)
        var pIdx = 0
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    if (pIdx < 216) {
                        palette[pIdx++] = Color.rgb(r * 51, g * 51, b * 51)
                    }
                }
            }
        }

        // Header
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShortLE(out, w)
        writeShortLE(out, h)
        out.write(0xF7) // Global Color Table Flag=1, Color Res=7, Sort=0, Size=7 (256 colors)
        out.write(0)    // Background color index
        out.write(0)    // Pixel aspect ratio
        for (i in 0 until 256) {
            val c = palette[i]
            out.write(Color.red(c))
            out.write(Color.green(c))
            out.write(Color.blue(c))
        }
        // Netscape 2.0 loop block
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0x03, 0x01, 0x00, 0x00, 0x00))

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val pixels = IntArray(w * h)
        val indexed = ByteArray(w * h)

        frameIndices.forEachIndexed { idx, frameNum ->
            val eval = SceneEvaluator.evaluate(scene, frameNum)
            renderSceneToAndroidCanvas(canvas, scene, eval, w, h, transparentBg = false, imageBitmaps = imageBitmaps)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            for (i in pixels.indices) {
                val px = pixels[i]
                val r = (Color.red(px) + 25) / 51
                val g = (Color.green(px) + 25) / 51
                val b = (Color.blue(px) + 25) / 51
                indexed[i] = ((r.coerceIn(0, 5) * 36) + (g.coerceIn(0, 5) * 6) + b.coerceIn(0, 5)).toByte()
            }

            // Graphic Control Extension
            out.write(byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0x04))
            writeShortLE(out, delayCs)
            out.write(0x00)
            out.write(0x00)

            // Image Descriptor
            out.write(0x2C)
            writeShortLE(out, 0)
            writeShortLE(out, 0)
            writeShortLE(out, w)
            writeShortLE(out, h)
            out.write(0x00)

            // LZW minimum code size = 8
            out.write(8)
            val lzw = lzwEncodeGif(indexed, 8)
            var pos = 0
            while (pos < lzw.size) {
                val chunk = minOf(255, lzw.size - pos)
                out.write(chunk)
                out.write(lzw, pos, chunk)
                pos += chunk
            }
            out.write(0x00) // block terminator
            onProgress((idx + 1).toFloat() / frameIndices.size)
        }

        out.write(0x3B) // GIF Trailer
        bmp.recycle()
    }

    private fun writeShortLE(out: OutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }

    private fun lzwEncodeGif(pixels: ByteArray, minCodeSize: Int): ByteArray {
        val clearCode = 1 shl minCodeSize
        val endCode = clearCode + 1
        val out = ByteArrayOutputStream()
        var codeSize = minCodeSize + 1
        var nextCode = endCode + 1
        var bitBuf = 0
        var bitCount = 0

        fun emit(code: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                out.write(bitBuf and 0xFF)
                bitBuf = bitBuf ushr 8
                bitCount -= 8
            }
        }

        val dict = HashMap<Long, Int>(4096)
        emit(clearCode)
        if (pixels.isNotEmpty()) {
            var prefix = pixels[0].toInt() and 0xFF
            for (i in 1 until pixels.size) {
                val ch = pixels[i].toInt() and 0xFF
                val key = (prefix.toLong() shl 12) or ch.toLong()
                val found = dict[key]
                if (found != null) {
                    prefix = found
                } else {
                    emit(prefix)
                    if (nextCode < 4096) {
                        dict[key] = nextCode++
                        if (nextCode > (1 shl codeSize) && codeSize < 12) {
                            codeSize++
                        }
                    } else {
                        emit(clearCode)
                        dict.clear()
                        codeSize = minCodeSize + 1
                        nextCode = endCode + 1
                    }
                    prefix = ch
                }
            }
            emit(prefix)
        }
        emit(endCode)
        if (bitCount > 0) out.write(bitBuf and 0xFF)
        return out.toByteArray()
    }

    fun renderSceneToAndroidCanvas(
        canvas: Canvas,
        scene: StudioScene,
        eval: EvaluatedScene,
        outWidth: Int,
        outHeight: Int,
        transparentBg: Boolean,
        imageBitmaps: Map<String, Bitmap> = emptyMap()
    ) {
        if (transparentBg) {
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        } else {
            canvas.drawColor(Color.WHITE)
        }

        canvas.save()
        val scaleX = outWidth / scene.stageWidth.toFloat()
        val scaleY = outHeight / scene.stageHeight.toFloat()
        canvas.scale(scaleX, scaleY)

        // Apply 3D Camera transform
        val cam = eval.camera
        canvas.translate(scene.stageWidth / 2f, scene.stageHeight / 2f)
        canvas.rotate(cam.rollDeg)
        val orbitScaleX = cos(Math.toRadians(cam.orbitYaw.toDouble())).toFloat().coerceAtLeast(0.35f)
        canvas.scale(cam.zoom * orbitScaleX, cam.zoom)
        canvas.translate(-scene.stageWidth / 2f - cam.panX, -scene.stageHeight / 2f - cam.panY)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        val groupsById = scene.layers.filter { it.type == LayerType.GROUP }.associateBy { it.id }
        val childrenByGroup = scene.layers
            .filter { it.parentGroupId != null && it.parentGroupId in groupsById && it.type != LayerType.GROUP && it.type != LayerType.BONE }
            .groupBy { it.parentGroupId!! }
            .mapValues { (_, list) -> list.sortedBy { it.zDepth } }

        val topLevelNodes = scene.layers
            .filter { it.type != LayerType.BONE && (it.type == LayerType.GROUP || it.parentGroupId == null || it.parentGroupId !in groupsById) }
            .sortedBy { it.zDepth }

        val maskLeft = -400f
        val maskTop = -400f
        val maskRight = scene.stageWidth + 400f
        val maskBottom = scene.stageHeight + 400f
        val hasVisibleEyeSwitch = scene.layers.any {
            it.visible && it.type == LayerType.SWITCH && it.name.contains("eye", ignoreCase = true)
        }

        fun drawSingleExportLayer(
            layer: StudioLayer,
            groupOpacityMult: Float,
            forceOpaqueMask: Boolean,
            asMaskGeometry: Boolean
        ) {
            if (!layer.visible) return
            val (dx, dy) = eval.layerOffsets[layer.id] ?: (0f to 0f)
            val rawOpacity = eval.layerOpacities[layer.id] ?: layer.opacity
            val alphaInt = if (forceOpaqueMask) 255 else ((rawOpacity * groupOpacityMult) * 255).toInt().coerceIn(0, 255)
            val boundBone = scene.bones.firstOrNull { it.boundLayerId == layer.id }?.let { eval.bones[it.id] }
                ?: if (layer.type == LayerType.SWITCH && (layer.name.contains("mouth", true) || layer.name.contains("eye", true))) {
                    eval.bones["bone_head"] ?: eval.bones.values.firstOrNull { it.bone.name.contains("head", true) }
                } else null

            canvas.save()
            canvas.translate(dx, dy)
            if (boundBone != null && layer.type != LayerType.VECTOR) {
                val deltaAngle = boundBone.worldAngleDeg - boundBone.bone.angleDeg
                canvas.rotate(deltaAngle, boundBone.worldStartX, boundBone.worldStartY)
            }

            when (layer.type) {
                LayerType.VECTOR -> drawVectorLayer(
                    canvas = canvas,
                    layer = layer,
                    evaluatedBones = eval.bones,
                    layerBoundBone = boundBone,
                    alphaInt = alphaInt,
                    paint = paint,
                    strokePaint = strokePaint,
                    asMaskGeometry = asMaskGeometry,
                    maskBounds = RectF(maskLeft, maskTop, maskRight, maskBottom),
                    skipStaticEyes = hasVisibleEyeSwitch,
                    headTurnFactor = eval.headTurnFactor
                )
                LayerType.SWITCH -> drawSwitchLayer(
                    canvas = canvas,
                    layer = layer,
                    activeOption = eval.activeSwitches[layer.id] ?: layer.activeSwitchOption,
                    alphaInt = alphaInt,
                    paint = paint,
                    strokePaint = strokePaint,
                    headTurnFactor = eval.headTurnFactor
                )
                LayerType.PARTICLE -> drawParticleLayer(canvas, eval.particlesByLayer[layer.id].orEmpty(), alphaInt, paint)
                LayerType.IMAGE -> drawImageLayer(canvas, layer, imageBitmaps[layer.id], scene, alphaInt, paint)
                else -> Unit
            }
            canvas.restore()
        }

        topLevelNodes.forEach { node ->
            if (!node.visible) return@forEach
            if (node.type != LayerType.GROUP) {
                drawSingleExportLayer(node, groupOpacityMult = 1f, forceOpaqueMask = false, asMaskGeometry = false)
                return@forEach
            }

            val children = childrenByGroup[node.id].orEmpty().filter { it.visible }
            val (gdx, gdy) = eval.layerOffsets[node.id] ?: (node.translateX to node.translateY)
            val groupAlpha = (eval.layerOpacities[node.id] ?: node.opacity).coerceIn(0f, 1f)
            val groupAlphaInt = (groupAlpha * 255).toInt().coerceIn(0, 255)

            canvas.save()
            canvas.translate(gdx, gdy)
            when (node.groupMaskMode) {
                GroupMaskMode.NONE -> {
                    children.forEach { child ->
                        drawSingleExportLayer(child, groupAlpha, forceOpaqueMask = false, asMaskGeometry = false)
                    }
                }
                GroupMaskMode.HIDE_ALL -> {
                    val normalChildren = children.filter { it.maskRole == LayerMaskRole.NORMAL }
                    val addMaskChildren = children.filter { it.maskRole == LayerMaskRole.ADD_TO_MASK }
                    val subMaskChildren = children.filter { it.maskRole == LayerMaskRole.SUBTRACT_FROM_MASK }
                    val ignoreChildren = children.filter { it.maskRole == LayerMaskRole.IGNORE_MASK }

                    val outerPaint = Paint().apply { alpha = groupAlphaInt }
                    val outerSave = canvas.saveLayer(maskLeft, maskTop, maskRight, maskBottom, outerPaint)
                    normalChildren.forEach { child ->
                        drawSingleExportLayer(child, 1f, forceOpaqueMask = false, asMaskGeometry = false)
                    }
                    if (addMaskChildren.isNotEmpty() || subMaskChildren.isNotEmpty()) {
                        val dstInPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
                        val maskSave = canvas.saveLayer(maskLeft, maskTop, maskRight, maskBottom, dstInPaint)
                        addMaskChildren.forEach { child ->
                            drawSingleExportLayer(child, 1f, forceOpaqueMask = true, asMaskGeometry = true)
                        }
                        if (subMaskChildren.isNotEmpty()) {
                            val dstOutPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
                            val cutSave = canvas.saveLayer(maskLeft, maskTop, maskRight, maskBottom, dstOutPaint)
                            subMaskChildren.forEach { child ->
                                drawSingleExportLayer(child, 1f, forceOpaqueMask = true, asMaskGeometry = true)
                            }
                            canvas.restoreToCount(cutSave)
                        }
                        canvas.restoreToCount(maskSave)
                    }
                    canvas.restoreToCount(outerSave)

                    ignoreChildren.forEach { child ->
                        drawSingleExportLayer(child, groupAlpha, forceOpaqueMask = false, asMaskGeometry = false)
                    }
                }
                GroupMaskMode.REVEAL_ALL -> {
                    val revealedChildren = children.filter { it.maskRole == LayerMaskRole.NORMAL || it.maskRole == LayerMaskRole.ADD_TO_MASK }
                    val subMaskChildren = children.filter { it.maskRole == LayerMaskRole.SUBTRACT_FROM_MASK }
                    val ignoreChildren = children.filter { it.maskRole == LayerMaskRole.IGNORE_MASK }

                    val outerPaint = Paint().apply { alpha = groupAlphaInt }
                    val outerSave = canvas.saveLayer(maskLeft, maskTop, maskRight, maskBottom, outerPaint)
                    revealedChildren.forEach { child ->
                        drawSingleExportLayer(child, 1f, forceOpaqueMask = false, asMaskGeometry = false)
                    }
                    if (subMaskChildren.isNotEmpty()) {
                        val dstOutPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
                        val cutSave = canvas.saveLayer(maskLeft, maskTop, maskRight, maskBottom, dstOutPaint)
                        subMaskChildren.forEach { child ->
                            drawSingleExportLayer(child, 1f, forceOpaqueMask = true, asMaskGeometry = true)
                        }
                        canvas.restoreToCount(cutSave)
                    }
                    canvas.restoreToCount(outerSave)

                    ignoreChildren.forEach { child ->
                        drawSingleExportLayer(child, groupAlpha, forceOpaqueMask = false, asMaskGeometry = false)
                    }
                }
            }
            canvas.restore()
        }
        canvas.restore()
    }

    private fun drawImageLayer(
        canvas: Canvas,
        layer: StudioLayer,
        bitmap: Bitmap?,
        scene: StudioScene,
        alphaInt: Int,
        paint: Paint
    ) {
        val bmpW = (bitmap?.width ?: 640).toFloat().coerceAtLeast(1f)
        val bmpH = (bitmap?.height ?: 640).toFloat().coerceAtLeast(1f)
        val fit = minOf(820f / bmpW, 640f / bmpH)
        val scaledW = bmpW * fit * layer.imageScaleX
        val scaledH = bmpH * fit * layer.imageScaleY
        val halfW = scaledW / 2f
        val halfH = scaledH / 2f

        canvas.save()
        canvas.translate(scene.stageWidth / 2f, scene.stageHeight / 2f)
        canvas.rotate(layer.imageRotationDeg)
        canvas.scale(
            if (layer.imageFlipX) -1f else 1f,
            if (layer.imageFlipY) -1f else 1f
        )

        val rect = RectF(-halfW, -halfH, halfW, halfH)
        if (layer.imageCornerRadius > 0f) {
            val clip = Path().apply {
                addRoundRect(rect, layer.imageCornerRadius, layer.imageCornerRadius, Path.Direction.CW)
            }
            canvas.clipPath(clip)
        }

        paint.reset()
        paint.isAntiAlias = true
        paint.isFilterBitmap = true
        paint.colorFilter = if (layer.imageTintHex != 0xFFFFFFFF) {
            PorterDuffColorFilter(layer.imageTintHex.toInt(), PorterDuff.Mode.MULTIPLY)
        } else null

        if (bitmap != null && !bitmap.isRecycled) {
            paint.alpha = alphaInt
            canvas.drawBitmap(bitmap, null, rect, paint)
        } else {
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(alphaInt, 203, 213, 225)
            canvas.drawRoundRect(rect, layer.imageCornerRadius, layer.imageCornerRadius, paint)
        }
        paint.colorFilter = null
        canvas.restore()
    }

    private fun drawVectorLayer(
        canvas: Canvas,
        layer: StudioLayer,
        evaluatedBones: Map<String, EvaluatedBone>,
        layerBoundBone: EvaluatedBone?,
        alphaInt: Int,
        paint: Paint,
        strokePaint: Paint,
        asMaskGeometry: Boolean = false,
        maskBounds: RectF = RectF(-400f, -400f, 2320f, 1480f),
        skipStaticEyes: Boolean = false,
        headTurnFactor: Float = 0f
    ) {
        val meshMap = if (layer.smartWarpEnabled) {
            layer.meshOffsets.associateBy { it.row to it.col }
        } else emptyMap()
        val clampedTurn = headTurnFactor.coerceIn(-1f, 1f)

        fun resolvePt(pt: VectorPoint, dxTurn: Float = 0f): Pair<Float, Float> {
            val (rx, ry) = SceneEvaluator.resolveVectorPoint(pt, evaluatedBones, layerBoundBone)
            if (meshMap.isEmpty()) return (rx + dxTurn) to ry
            val col = ((rx - 460f) / (1000f / 8f)).toInt().coerceIn(0, 8)
            val row = ((ry - 180f) / (720f / 8f)).toInt().coerceIn(0, 8)
            val off = meshMap[row to col]
            return (rx + (off?.dx ?: 0f) + dxTurn) to (ry + (off?.dy ?: 0f))
        }

        fun turnOffsetForStroke(strokeId: String): Float {
            if (abs(clampedTurn) < 0.01f) return 0f
            return when (strokeId) {
                "st_eye_l", "st_eye_r", "st_cheek_l", "st_cheek_r" -> clampedTurn * 42f
                "st_nose" -> clampedTurn * 54f
                "st_hair" -> clampedTurn * 14f
                "st_ear_l", "st_ear_r" -> -clampedTurn * 10f
                else -> 0f
            }
        }

        fun buildPath(stroke: VectorStroke, useTurn: Boolean = true): Path {
            val dxTurn = if (useTurn) turnOffsetForStroke(stroke.id) else 0f
            val resolved = stroke.points.map { resolvePt(it, dxTurn) }
            val path = Path()
            when (stroke.shapeKind) {
                ShapeKind.RECT -> if (resolved.size >= 2) {
                    val p0 = resolved.first()
                    val p1 = resolved.last()
                    path.addRect(minOf(p0.first, p1.first), minOf(p0.second, p1.second), maxOf(p0.first, p1.first), maxOf(p0.second, p1.second), Path.Direction.CW)
                }
                ShapeKind.ELLIPSE -> if (resolved.size >= 2) {
                    val p0 = resolved.first()
                    val p1 = resolved.last()
                    path.addOval(RectF(minOf(p0.first, p1.first), minOf(p0.second, p1.second), maxOf(p0.first, p1.first), maxOf(p0.second, p1.second)), Path.Direction.CW)
                }
                ShapeKind.STAR -> if (resolved.size >= 2) {
                    val c = resolved.first()
                    val edge = resolved.last()
                    val r = kotlin.math.hypot((edge.first - c.first).toDouble(), (edge.second - c.second).toDouble()).toFloat().coerceAtLeast(24f)
                    for (i in 0 until 10) {
                        val rad = if (i % 2 == 0) r else r * 0.45f
                        val ang = Math.toRadians(i * 36.0 - 90.0)
                        val px = c.first + (cos(ang) * rad).toFloat()
                        val py = c.second + (sin(ang) * rad).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                }
                else -> if (resolved.isNotEmpty()) {
                    path.moveTo(resolved.first().first, resolved.first().second)
                    for (i in 1 until resolved.size) {
                        path.lineTo(resolved[i].first, resolved[i].second)
                    }
                    if (stroke.closed) path.close()
                }
            }
            return path
        }

        fun drawStrokeNormal(stroke: VectorStroke) {
            if (stroke.points.isEmpty()) return
            if (skipStaticEyes && (stroke.id == "st_eye_l" || stroke.id == "st_eye_r")) return
            if (stroke.id == "st_ear_l" && clampedTurn > 0.65f) return
            if (stroke.id == "st_ear_r" && clampedTurn < -0.65f) return
            if (stroke.shapeKind == ShapeKind.TEXT) {
                val p = resolvePt(stroke.points.first(), turnOffsetForStroke(stroke.id))
                paint.style = Paint.Style.FILL
                paint.shader = null
                paint.color = stroke.strokeColorHex.toInt()
                paint.alpha = alphaInt
                paint.textSize = (stroke.strokeWidth * 8f).coerceIn(36f, 120f)
                canvas.drawText(stroke.textContent.ifBlank { "Toonzity" }, p.first, p.second, paint)
                return
            }

            val path = buildPath(stroke, useTurn = true)
            if (stroke.closed && stroke.booleanOp != BooleanOp.SUBTRACT) {
                paint.style = Paint.Style.FILL
                paint.shader = if (stroke.fillStyle == FillStyle.GRADIENT) {
                    val b = RectF()
                    path.computeBounds(b, true)
                    if (b.width() > 1f || b.height() > 1f) {
                        LinearGradient(b.left, b.top, b.right, b.bottom, stroke.fillColorHex.toInt(), stroke.fillSecondaryColorHex.toInt(), Shader.TileMode.CLAMP)
                    } else null
                } else null
                paint.color = stroke.fillColorHex.toInt()
                paint.alpha = alphaInt
                canvas.drawPath(path, paint)
                paint.shader = null
            }

            strokePaint.color = if (stroke.booleanOp == BooleanOp.SUBTRACT) Color.WHITE else stroke.strokeColorHex.toInt()
            strokePaint.alpha = alphaInt
            strokePaint.strokeWidth = stroke.strokeWidth
            strokePaint.strokeCap = if (stroke.lineCapRound) Paint.Cap.ROUND else Paint.Cap.SQUARE
            strokePaint.strokeJoin = Paint.Join.ROUND
            canvas.drawPath(path, strokePaint)
        }

        fun drawStrokeAsMask(stroke: VectorStroke) {
            if (stroke.points.size < 2 || stroke.shapeKind == ShapeKind.TEXT) return
            val path = buildPath(stroke)
            paint.style = Paint.Style.FILL
            paint.shader = null
            paint.color = Color.BLACK
            paint.alpha = 255
            canvas.drawPath(path, paint)
        }

        if (asMaskGeometry) {
            layer.strokes.forEach { drawStrokeAsMask(it) }
            return
        }

        val normalStrokes = layer.strokes.filter { it.maskRole == StrokeMaskRole.NORMAL }
        val addMaskStrokes = layer.strokes.filter { it.maskRole == StrokeMaskRole.MASK_ADD }
        val subMaskStrokes = layer.strokes.filter { it.maskRole == StrokeMaskRole.MASK_SUBTRACT }

        if (addMaskStrokes.isEmpty() && subMaskStrokes.isEmpty()) {
            normalStrokes.forEach { drawStrokeNormal(it) }
            return
        }

        val outerSave = canvas.saveLayer(maskBounds.left, maskBounds.top, maskBounds.right, maskBounds.bottom, null)
        normalStrokes.forEach { drawStrokeNormal(it) }
        if (addMaskStrokes.isNotEmpty()) {
            val dstInPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
            val maskSave = canvas.saveLayer(maskBounds.left, maskBounds.top, maskBounds.right, maskBounds.bottom, dstInPaint)
            addMaskStrokes.forEach { drawStrokeAsMask(it) }
            if (subMaskStrokes.isNotEmpty()) {
                val dstOutPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
                val cutSave = canvas.saveLayer(maskBounds.left, maskBounds.top, maskBounds.right, maskBounds.bottom, dstOutPaint)
                subMaskStrokes.forEach { drawStrokeAsMask(it) }
                canvas.restoreToCount(cutSave)
            }
            canvas.restoreToCount(maskSave)
        } else if (subMaskStrokes.isNotEmpty()) {
            val dstOutPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
            val cutSave = canvas.saveLayer(maskBounds.left, maskBounds.top, maskBounds.right, maskBounds.bottom, dstOutPaint)
            subMaskStrokes.forEach { drawStrokeAsMask(it) }
            canvas.restoreToCount(cutSave)
        }
        canvas.restoreToCount(outerSave)
    }

    private fun drawSwitchLayer(
        canvas: Canvas,
        layer: StudioLayer,
        activeOption: String,
        alphaInt: Int,
        paint: Paint,
        strokePaint: Paint,
        headTurnFactor: Float = 0f
    ) {
        val hTurn = headTurnFactor.coerceIn(-1f, 1f)
        strokePaint.color = Color.argb(alphaInt, 15, 23, 42)
        strokePaint.strokeCap = Paint.Cap.ROUND
        if (layer.name.contains("eye", ignoreCase = true)) {
            val leftCx = 925f + hTurn * 42f
            val rightCx = 1000f + hTurn * 42f
            val cy = 305f
            val xScale = (1f - abs(hTurn) * 0.24f).coerceIn(0.65f, 1f)

            fun drawOpenEye(cx: Float, rx: Float = 15f, ry: Float = 20f, pupilR: Float = 10f) {
                val erx = rx * xScale
                val ep = pupilR * xScale
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(alphaInt, 255, 255, 255)
                canvas.drawOval(RectF(cx - erx, cy - ry, cx + erx, cy + ry), paint)
                strokePaint.strokeWidth = 4f
                canvas.drawOval(RectF(cx - erx, cy - ry, cx + erx, cy + ry), strokePaint)
                paint.color = Color.argb(alphaInt, 15, 23, 42)
                canvas.drawOval(RectF(cx - ep, cy - pupilR * 1.1f, cx + ep, cy + pupilR * 1.1f), paint)
                paint.color = Color.argb(alphaInt, 255, 255, 255)
                canvas.drawCircle(cx + 3f * xScale, cy - 5f, 3.6f, paint)
            }

            fun drawClosedLid(cx: Float, curveDown: Boolean = true) {
                val w = 16f * xScale
                val path = Path().apply {
                    moveTo(cx - w, cy + if (curveDown) -2f else 5f)
                    quadTo(cx, cy + if (curveDown) 14f else -13f, cx + w, cy + if (curveDown) -2f else 5f)
                }
                strokePaint.strokeWidth = 6f
                canvas.drawPath(path, strokePaint)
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
                        paint.style = Paint.Style.FILL
                        paint.color = Color.argb(alphaInt, 255, 255, 255)
                        canvas.drawOval(RectF(cx - halfW, cy - 12f, cx + halfW, cy + 12f), paint)
                        paint.color = Color.argb(alphaInt, 15, 23, 42)
                        canvas.drawOval(RectF(cx - pW, cy - 4f, cx + pW, cy + 12f), paint)
                        strokePaint.strokeWidth = 4f
                        canvas.drawOval(RectF(cx - halfW, cy - 12f, cx + halfW, cy + 12f), strokePaint)
                        strokePaint.strokeWidth = 5f
                        canvas.drawLine(cx - halfW - 2f, cy - 5f, cx + halfW + 2f, cy - 5f, strokePaint)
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
                    strokePaint.strokeWidth = 6f
                    canvas.drawLine(leftCx - 16f * xScale, cy - 23f, leftCx + 15f * xScale, cy - 12f, strokePaint)
                    canvas.drawLine(rightCx - 15f * xScale, cy - 12f, rightCx + 16f * xScale, cy - 23f, strokePaint)
                }
                else -> {
                    drawOpenEye(leftCx)
                    drawOpenEye(rightCx)
                }
            }
        } else if (layer.name.contains("mouth", ignoreCase = true)) {
            val cx = 962f + hTurn * 44f
            val cy = 368f
            val mScale = (1f - abs(hTurn) * 0.25f).coerceIn(0.65f, 1f)
            paint.style = Paint.Style.FILL
            strokePaint.strokeWidth = 5f
            when (activeOption) {
                "A", "Mouth_A" -> {
                    val mw = 28f * mScale
                    paint.color = Color.argb(alphaInt, 153, 27, 27)
                    canvas.drawOval(RectF(cx - mw, cy - 12f, cx + mw, cy + 22f), paint)
                    paint.color = Color.argb(alphaInt, 251, 113, 133)
                    canvas.drawOval(RectF(cx - 14f * mScale, cy + 4f, cx + 14f * mScale, cy + 18f), paint)
                    canvas.drawOval(RectF(cx - mw, cy - 12f, cx + mw, cy + 22f), strokePaint)
                }
                "I" -> {
                    val mw = 28f * mScale
                    paint.color = Color.argb(alphaInt, 255, 255, 255)
                    canvas.drawRoundRect(RectF(cx - mw, cy - 10f, cx + mw, cy + 10f), 10f, 10f, paint)
                    canvas.drawRoundRect(RectF(cx - mw, cy - 10f, cx + mw, cy + 10f), 10f, 10f, strokePaint)
                }
                "O", "Mouth_O" -> {
                    val mw = 18f * mScale
                    paint.color = Color.argb(alphaInt, 153, 27, 27)
                    canvas.drawOval(RectF(cx - mw, cy - 16f, cx + mw, cy + 18f), paint)
                    canvas.drawOval(RectF(cx - mw, cy - 16f, cx + mw, cy + 18f), strokePaint)
                }
                "U", "W" -> {
                    val mw = 12f * mScale
                    paint.color = Color.argb(alphaInt, 153, 27, 27)
                    canvas.drawOval(RectF(cx - mw, cy - 11f, cx + mw, cy + 13f), paint)
                    canvas.drawOval(RectF(cx - mw, cy - 11f, cx + mw, cy + 13f), strokePaint)
                }
                "E", "L" -> {
                    val mw = 30f * mScale
                    paint.color = Color.argb(alphaInt, 153, 27, 27)
                    canvas.drawRoundRect(RectF(cx - mw, cy - 9f, cx + mw, cy + 11f), 8f, 8f, paint)
                    paint.color = Color.argb(alphaInt, 255, 255, 255)
                    canvas.drawLine(cx - 22f * mScale, cy - 4f, cx + 22f * mScale, cy - 4f, strokePaint)
                    canvas.drawRoundRect(RectF(cx - mw, cy - 9f, cx + mw, cy + 11f), 8f, 8f, strokePaint)
                }
                "F" -> {
                    val mw = 22f * mScale
                    paint.color = Color.argb(alphaInt, 255, 255, 255)
                    canvas.drawRoundRect(RectF(cx - mw, cy - 8f, cx + mw, cy + 3f), 4f, 4f, paint)
                    canvas.drawLine(cx - 26f * mScale, cy + 5f, cx + 26f * mScale, cy + 5f, strokePaint)
                    strokePaint.strokeWidth = 4f
                    canvas.drawRoundRect(RectF(cx - mw, cy - 8f, cx + mw, cy + 3f), 4f, 4f, strokePaint)
                }
                "M" -> {
                    strokePaint.strokeWidth = 7f
                    canvas.drawLine(cx - 26f * mScale, cy, cx + 26f * mScale, cy, strokePaint)
                }
                else -> {
                    val restPath = Path().apply {
                        moveTo(cx - 24f * mScale, cy - 2f)
                        quadTo(cx, cy + 6f, cx + 24f * mScale, cy - 2f)
                    }
                    strokePaint.strokeWidth = 6f
                    canvas.drawPath(restPath, strokePaint)
                }
            }
        } else {
            // Hand Switch Layer
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(alphaInt, 253, 230, 138)
            val hx = 1235f
            val hy = 505f
            val r = if (activeOption == "Hand_Closed") 18f else 26f
            canvas.drawCircle(hx, hy, r, paint)
            strokePaint.strokeWidth = 5f
            canvas.drawCircle(hx, hy, r, strokePaint)
        }
    }

    private fun drawParticleLayer(
        canvas: Canvas,
        particles: List<com.example.engine.EvaluatedParticle>,
        alphaInt: Int,
        paint: Paint
    ) {
        paint.style = Paint.Style.FILL
        particles.forEach { p ->
            val baseCol = p.colorHex.toInt()
            val combinedAlpha = ((alphaInt / 255f) * p.alpha * 255).toInt().coerceIn(0, 255)
            paint.color = Color.argb(combinedAlpha, Color.red(baseCol), Color.green(baseCol), Color.blue(baseCol))
            canvas.drawCircle(p.x, p.y, p.radius, paint)
        }
    }
}
