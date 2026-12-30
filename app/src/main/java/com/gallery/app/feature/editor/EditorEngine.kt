package com.gallery.app.feature.editor

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import androidx.exifinterface.media.ExifInterface
import com.gallery.app.domain.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Immutable
data class NormalizedCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    val width: Float get() = (right - left).coerceAtLeast(0.05f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.05f)

    fun clamped(): NormalizedCropRect {
        val l = left.coerceIn(0f, 0.90f)
        val t = top.coerceIn(0f, 0.90f)
        val r = right.coerceIn(l + 0.10f, 1f)
        val b = bottom.coerceIn(t + 0.10f, 1f)
        return NormalizedCropRect(l, t, r, b)
    }
}

enum class CropAspectPreset(val label: String, val ratio: Float?) {
    FREE("Free", null),
    ORIGINAL("Original", -1f),
    SQUARE("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    CLASSIC_4_3("4:3", 4f / 3f),
    WIDE_16_9("16:9", 16f / 9f),
}

enum class FilterPreset(val label: String) {
    NONE("Original"),
    AMBER_GLOW("Amber"),
    WARM_FILM("Film"),
    CRISP_MONO("Mono"),
    SOFT_SLATE("Slate"),
    VIVID("Vivid"),
    COOL_FADE("Fade"),
}

enum class BlurKind(val label: String) {
    GAUSSIAN("Soft"),
    PIXELATE("Pixelate"),
}

@Immutable
data class BlurPoint(
    val x: Float,
    val y: Float,
)

@Immutable
data class BlurStroke(
    val points: List<BlurPoint>,
    val brushRadiusNorm: Float,
    val kind: BlurKind,
    val strength: Float,
)

@Immutable
data class EditState(
    val crop: NormalizedCropRect = NormalizedCropRect(),
    val aspectPreset: CropAspectPreset = CropAspectPreset.FREE,
    val rotationQuarterTurns: Int = 0,
    val flipHorizontal: Boolean = false,
    val straightenDegrees: Float = 0f,
    val brightness: Float = 0f,     // -1..1
    val contrast: Float = 0f,       // -1..1
    val saturation: Float = 0f,     // -1..1
    val warmth: Float = 0f,         // -1..1
    val vignette: Float = 0f,       // 0..1
    val filter: FilterPreset = FilterPreset.NONE,
    val filterIntensity: Float = 1f, // 0..1
    val blurStrokes: List<BlurStroke> = emptyList(),
) {
    val isModified: Boolean
        get() = crop != NormalizedCropRect() ||
            rotationQuarterTurns % 4 != 0 ||
            flipHorizontal ||
            abs(straightenDegrees) > 0.05f ||
            abs(brightness) > 0.01f ||
            abs(contrast) > 0.01f ||
            abs(saturation) > 0.01f ||
            abs(warmth) > 0.01f ||
            vignette > 0.01f ||
            filter != FilterPreset.NONE ||
            blurStrokes.isNotEmpty()
}

enum class ExportFormat(val label: String, val mimeType: String, val extension: String) {
    JPEG("JPEG", "image/jpeg", "jpg"),
    WEBP("WebP", "image/webp", "webp"),
    PNG("PNG", "image/png", "png"),
}

enum class ExportSizePreset(val label: String, val maxEdgePx: Int?) {
    ORIGINAL("Original", null),
    PX_2048("2048 px", 2048),
    PX_1280("1280 px", 1280),
    PX_800("800 px", 800),
}

@Immutable
data class ExportResizeSpec(
    val maxEdgePx: Int? = null,
    val scalePercent: Int = 100,
    val format: ExportFormat = ExportFormat.JPEG,
    val quality: Int = 90,
)

object EditorEngine {

    fun computeCropForAspect(srcWidth: Int, srcHeight: Int, targetRatio: Float): NormalizedCropRect {
        if (srcWidth <= 0 || srcHeight <= 0 || targetRatio <= 0f) return NormalizedCropRect()
        val srcRatio = srcWidth.toFloat() / srcHeight.toFloat()
        return if (srcRatio > targetRatio) {
            val cropW = (targetRatio / srcRatio).coerceIn(0.1f, 1f)
            val margin = (1f - cropW) / 2f
            NormalizedCropRect(left = margin, top = 0f, right = 1f - margin, bottom = 1f)
        } else {
            val cropH = (srcRatio / targetRatio).coerceIn(0.1f, 1f)
            val margin = (1f - cropH) / 2f
            NormalizedCropRect(left = 0f, top = margin, right = 1f, bottom = 1f - margin)
        }
    }

    fun computeResizedDimensions(width: Int, height: Int, spec: ExportResizeSpec): Pair<Int, Int> {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val pct = (spec.scalePercent.coerceIn(10, 100)) / 100f
        var outW = (safeW * pct).roundToInt().coerceAtLeast(1)
        var outH = (safeH * pct).roundToInt().coerceAtLeast(1)
        val maxEdge = spec.maxEdgePx
        if (maxEdge != null && max(outW, outH) > maxEdge) {
            val ratio = maxEdge.toFloat() / max(outW, outH).toFloat()
            outW = (outW * ratio).roundToInt().coerceAtLeast(1)
            outH = (outH * ratio).roundToInt().coerceAtLeast(1)
        }
        return outW to outH
    }

    fun estimateBytes(width: Int, height: Int, spec: ExportResizeSpec): Long {
        val pixels = width.toLong() * height.toLong()
        val bpp = when (spec.format) {
            ExportFormat.PNG -> 1.85
            ExportFormat.WEBP -> 0.14 + (spec.quality / 100.0) * 0.36
            ExportFormat.JPEG -> 0.18 + (spec.quality / 100.0) * 0.48
        }
        return (pixels * bpp).toLong().coerceAtLeast(1024L)
    }

    /**
     * Builds a pure 4x5 row-major ColorMatrix float array (20 values) combining
     * adjustments + selected filter preset scaled by intensity.
     */
    fun buildColorMatrixValues(state: EditState): FloatArray {
        val c = ColorMatrix()

        // 1. Contrast & Brightness
        val contrastScale = 1f + state.contrast * 0.75f
        val brightnessShift = state.brightness * 85f + (-0.5f * contrastScale + 0.5f) * 255f
        val bc = ColorMatrix(
            floatArrayOf(
                contrastScale, 0f, 0f, 0f, brightnessShift,
                0f, contrastScale, 0f, 0f, brightnessShift,
                0f, 0f, contrastScale, 0f, brightnessShift,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        c.postConcat(bc)

        // 2. Saturation
        val sat = (1f + state.saturation).coerceAtLeast(0f)
        val satMatrix = ColorMatrix().apply { setSaturation(sat) }
        c.postConcat(satMatrix)

        // 3. Warmth
        if (abs(state.warmth) > 0.005f) {
            val w = state.warmth * 28f
            c.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, w,
                        0f, 1f, 0f, 0f, w * 0.18f,
                        0f, 0f, 1f, 0f, -w,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }

        // 4. Filter preset blended by intensity
        if (state.filter != FilterPreset.NONE && state.filterIntensity > 0.01f) {
            val target = presetMatrix(state.filter)
            val blended = FloatArray(20)
            val identity = ColorMatrix().array
            val t = state.filterIntensity.coerceIn(0f, 1f)
            for (i in 0 until 20) {
                blended[i] = identity[i] + (target[i] - identity[i]) * t
            }
            c.postConcat(ColorMatrix(blended))
        }

        return c.array
    }

    private fun presetMatrix(preset: FilterPreset): FloatArray = when (preset) {
        FilterPreset.NONE -> ColorMatrix().array
        FilterPreset.AMBER_GLOW -> floatArrayOf(
            1.10f, 0.05f, 0f, 0f, 14f,
            0.02f, 1.03f, 0.01f, 0f, 4f,
            0f, 0.02f, 0.88f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f,
        )
        FilterPreset.WARM_FILM -> floatArrayOf(
            1.06f, 0.08f, 0.02f, 0f, 8f,
            0.03f, 1.00f, 0.03f, 0f, 4f,
            0.01f, 0.05f, 0.88f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f,
        )
        FilterPreset.CRISP_MONO -> floatArrayOf(
            0.36f, 0.62f, 0.14f, 0f, -8f,
            0.36f, 0.62f, 0.14f, 0f, -8f,
            0.36f, 0.62f, 0.14f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f,
        )
        FilterPreset.SOFT_SLATE -> floatArrayOf(
            0.88f, 0.05f, 0.08f, 0f, 6f,
            0.04f, 0.92f, 0.08f, 0f, 8f,
            0.06f, 0.06f, 1.02f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f,
        )
        FilterPreset.VIVID -> floatArrayOf(
            1.22f, -0.10f, -0.04f, 0f, 4f,
            -0.06f, 1.20f, -0.06f, 0f, 4f,
            -0.04f, -0.10f, 1.24f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f,
        )
        FilterPreset.COOL_FADE -> floatArrayOf(
            0.90f, 0.02f, 0.04f, 0f, 16f,
            0.02f, 0.94f, 0.04f, 0f, 16f,
            0.04f, 0.05f, 1.02f, 0f, 22f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    /**
     * Renders full edit pipeline onto a new Bitmap and writes it as a copy into Pictures/Gallery.
     * Never overwrites the original MediaStore item.
     */
    suspend fun renderAndSaveCopy(
        context: Context,
        sourceItem: MediaItem,
        editState: EditState,
        exportSpec: ExportResizeSpec,
    ): Uri? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(sourceItem.contentUri)
        val decoded = decodeOrientedBitmap(context, uri) ?: return@withContext null

        // Rotate + flip + straighten
        val transformMatrix = Matrix().apply {
            val totalDeg = (editState.rotationQuarterTurns % 4) * 90f + editState.straightenDegrees
            if (editState.flipHorizontal) {
                postScale(-1f, 1f, decoded.width / 2f, decoded.height / 2f)
            }
            if (abs(totalDeg) > 0.05f) {
                postRotate(totalDeg, decoded.width / 2f, decoded.height / 2f)
            }
        }
        val transformed = Bitmap.createBitmap(
            decoded, 0, 0, decoded.width, decoded.height, transformMatrix, true,
        )
        if (transformed !== decoded) decoded.recycle()

        // Crop
        val crop = editState.crop.clamped()
        val cropX = (crop.left * transformed.width).roundToInt().coerceIn(0, transformed.width - 1)
        val cropY = (crop.top * transformed.height).roundToInt().coerceIn(0, transformed.height - 1)
        val cropW = (crop.width * transformed.width).roundToInt().coerceIn(1, transformed.width - cropX)
        val cropH = (crop.height * transformed.height).roundToInt().coerceIn(1, transformed.height - cropY)
        val (outW, outH) = computeResizedDimensions(cropW, cropH, exportSpec)

        val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(buildColorMatrixValues(editState)))
        }
        canvas.drawBitmap(
            transformed,
            android.graphics.Rect(cropX, cropY, cropX + cropW, cropY + cropH),
            RectF(0f, 0f, outW.toFloat(), outH.toFloat()),
            paint,
        )
        if (transformed !== result) transformed.recycle()

        // Optional vignette
        if (editState.vignette > 0.01f) {
            val radius = max(outW, outH) * 0.72f
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    outW / 2f,
                    outH / 2f,
                    radius,
                    intArrayOf(0x00000000, android.graphics.Color.argb((editState.vignette * 175).toInt(), 0, 0, 0)),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), vignettePaint)
        }

        // Brushed regional blur strokes
        if (editState.blurStrokes.isNotEmpty()) {
            val minDim = minOf(outW, outH).toFloat()
            val cache = HashMap<Pair<BlurKind, Int>, Bitmap>()
            try {
                editState.blurStrokes.forEach { stroke ->
                    if (stroke.points.isEmpty()) return@forEach
                    val bucketKey = stroke.kind to (stroke.strength * 20f).roundToInt()
                    val blurred = cache.getOrPut(bucketKey) {
                        createBlurredBitmap(result, stroke.kind, stroke.strength)
                    }
                    val blurShader = android.graphics.BitmapShader(
                        blurred,
                        Shader.TileMode.CLAMP,
                        Shader.TileMode.CLAMP,
                    )
                    val strokePx = (stroke.brushRadiusNorm * 2f * minDim).coerceAtLeast(4f)
                    val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = blurShader
                        style = Paint.Style.STROKE
                        strokeWidth = strokePx
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    if (stroke.points.size == 1) {
                        val p = stroke.points.first()
                        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = blurShader
                            style = Paint.Style.FILL
                        }
                        canvas.drawCircle(p.x * outW, p.y * outH, strokePx * 0.5f, dotPaint)
                    } else {
                        val path = android.graphics.Path()
                        stroke.points.forEachIndexed { idx, pt ->
                            val px = pt.x * outW
                            val py = pt.y * outH
                            if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        canvas.drawPath(path, blurPaint)
                    }
                }
            } finally {
                cache.values.forEach { if (!it.isRecycled) it.recycle() }
            }
        }

        val baseName = sourceItem.displayName.substringBeforeLast('.').ifBlank { "GalleryEdit" }
        val fileName = "${baseName}_edit_${System.currentTimeMillis()}.${exportSpec.format.extension}"

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, exportSpec.format.mimeType)
            put(MediaStore.Images.Media.WIDTH, outW)
            put(MediaStore.Images.Media.HEIGHT, outH)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Gallery")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val outUri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (outUri == null) {
            result.recycle()
            return@withContext null
        }

        val compressFormat = when (exportSpec.format) {
            ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ExportFormat.PNG -> Bitmap.CompressFormat.PNG
            ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }

        try {
            context.contentResolver.openOutputStream(outUri)?.use { stream ->
                result.compress(compressFormat, exportSpec.quality.coerceIn(30, 100), stream)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                context.contentResolver.update(outUri, doneValues, null, null)
            }
        } catch (_: Throwable) {
            context.contentResolver.delete(outUri, null, null)
            return@withContext null
        } finally {
            result.recycle()
        }
        outUri
    }

    fun createBlurredBitmap(source: Bitmap, kind: BlurKind, strength: Float): Bitmap {
        val s = strength.coerceIn(0.05f, 1f)
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        return when (kind) {
            BlurKind.GAUSSIAN -> {
                val factor = 4f + s * 28f
                val sw = (w / factor).roundToInt().coerceAtLeast(2)
                val sh = (h / factor).roundToInt().coerceAtLeast(2)
                val midW = (w / (factor * 0.5f)).roundToInt().coerceAtLeast(2)
                val midH = (h / (factor * 0.5f)).roundToInt().coerceAtLeast(2)
                val pass1 = Bitmap.createScaledBitmap(source, midW, midH, true)
                val pass2 = Bitmap.createScaledBitmap(pass1, sw, sh, true)
                if (pass1 !== source && pass1 !== pass2) pass1.recycle()
                val out = Bitmap.createScaledBitmap(pass2, w, h, true)
                if (pass2 !== out) pass2.recycle()
                out
            }
            BlurKind.PIXELATE -> {
                val factor = 6f + s * 42f
                val sw = (w / factor).roundToInt().coerceAtLeast(2)
                val sh = (h / factor).roundToInt().coerceAtLeast(2)
                val small = Bitmap.createScaledBitmap(source, sw, sh, false)
                val out = Bitmap.createScaledBitmap(small, w, h, false)
                if (small !== out) small.recycle()
                out
            }
        }
    }

    fun decodeOrientedBitmap(context: Context, uri: Uri, maxEdgePx: Int = 4096): Bitmap? {
        var orientation = ExifInterface.ORIENTATION_NORMAL
        try {
            context.contentResolver.openInputStream(uri)?.use { s ->
                orientation = ExifInterface(s).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
        } catch (_: Throwable) {
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        var inStream: InputStream? = null
        try {
            inStream = context.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inStream, null, bounds)
        } finally {
            inStream?.close()
        }

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxEdgePx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use { s ->
            BitmapFactory.decodeStream(s, null, opts)
        } ?: return null

        val rot = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        return if (rot != 0f) {
            val m = Matrix().apply { postRotate(rot) }
            val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            if (rotated !== bmp) bmp.recycle()
            rotated
        } else {
            bmp
        }
    }
}
