package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import android.util.Base64
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class CanvasStroke(
    val points: List<Pair<Float, Float>>,
    val colorArgb: Long,
    val strokeWidth: Float,
    val isEraser: Boolean = false
)

enum class SketchGuideType {
    NONE,
    ABAYA,
    SHAWL_PLAIN
}

object SketchAndImageUtils {

    private fun mediaDir(context: Context): File {
        return File(context.filesDir, "atelier_media").apply { mkdirs() }
    }

    fun resolveFile(context: Context, path: String): File? {
        if (path.isBlank()) return null
        val f = File(path)
        return if (f.exists()) f else File(mediaDir(context), path).takeIf { it.exists() }
    }

    fun fileToDataUri(path: String): String {
        if (path.isBlank()) return ""
        val file = File(path)
        if (!file.exists()) return ""
        return runCatching {
            val bytes = file.readBytes()
            val mime = if (path.endsWith(".png", ignoreCase = true)) "image/png" else "image/jpeg"
            "data:$mime;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
        }.getOrDefault("")
    }

    fun shopLogoToDataUri(context: Context, logoPath: String): String {
        val custom = fileToDataUri(logoPath)
        if (custom.isNotEmpty()) return custom
        return runCatching {
            val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.kifaf_brand_logo) ?: return ""
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            "data:image/png;base64,${Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)}"
        }.getOrDefault("")
    }

    fun encodeForCloudSync(
        path: String,
        maxDim: Int = 220,
        jpegQuality: Int = 72,
        maxBase64Chars: Int = 11000
    ): String {
        if (path.isBlank()) return ""
        val file = File(path)
        if (!file.exists()) return ""
        return runCatching {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return ""
            var targetDim = maxDim
            var quality = jpegQuality
            var encoded = ""
            repeat(7) {
                val scale = min(1f, targetDim.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
                val w = (raw.width * scale).roundToInt().coerceAtLeast(1)
                val h = (raw.height * scale).roundToInt().coerceAtLeast(1)
                val scaled = if (w == raw.width && h == raw.height) raw else Bitmap.createScaledBitmap(raw, w, h, true)
                val whiteBg = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val c = Canvas(whiteBg)
                c.drawColor(Color.WHITE)
                c.drawBitmap(scaled, 0f, 0f, null)
                val baos = ByteArrayOutputStream()
                whiteBg.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                whiteBg.recycle()
                if (scaled !== raw) scaled.recycle()
                encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= maxBase64Chars) {
                    raw.recycle()
                    return@runCatching encoded
                }
                targetDim = (targetDim * 0.74f).roundToInt().coerceAtLeast(64)
                quality = (quality - 9).coerceAtLeast(22)
            }
            raw.recycle()
            if (encoded.length <= (maxBase64Chars * 1.35f).toInt()) encoded else ""
        }.getOrDefault("")
    }

    fun saveCloudBase64Image(
        context: Context,
        base64Data: String,
        filename: String,
        overwrite: Boolean = false
    ): String {
        if (base64Data.isBlank()) return ""
        val out = File(mediaDir(context), filename)
        if (!overwrite && out.exists() && out.length() > 0L) return out.absolutePath
        return runCatching {
            val clean = base64Data.substringAfter("base64,", base64Data).trim()
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            if (bytes.isEmpty()) return ""
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return ""
            FileOutputStream(out).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            }
            bmp.recycle()
            out.absolutePath
        }.getOrDefault("")
    }

    suspend fun saveBitmap(
        context: Context,
        bitmap: Bitmap,
        filename: String,
        asPng: Boolean = true
    ): String = withContext(Dispatchers.IO) {
        val out = File(mediaDir(context), filename)
        FileOutputStream(out).use { fos ->
            if (asPng) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            } else {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
        }
        out.absolutePath
    }

    suspend fun decodeUriCompressed(
        context: Context,
        uri: Uri,
        maxDim: Int = 520
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@runCatching null
            val scale = min(1f, maxDim.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
            val w = (raw.width * scale).roundToInt().coerceAtLeast(1)
            val h = (raw.height * scale).roundToInt().coerceAtLeast(1)
            if (w == raw.width && h == raw.height) raw
            else Bitmap.createScaledBitmap(raw, w, h, true)
        }.getOrNull()
    }

    /**
     * Converts an abaya photo into a transparent PNG line-art sketch using Sobel edge detection.
     */
    suspend fun convertPhotoToTransparentPngSketch(
        source: Bitmap,
        detailLevel: Int
    ): Bitmap = withContext(Dispatchers.Default) {
        val maxDim = 280
        val scale = min(1f, maxDim.toFloat() / maxOf(source.width, source.height).coerceAtLeast(1))
        val w = (source.width * scale).roundToInt().coerceAtLeast(16)
        val h = (source.height * scale).roundToInt().coerceAtLeast(16)
        val scaled = if (w == source.width && h == source.height) source
        else Bitmap.createScaledBitmap(source, w, h, true)

        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        val gray = FloatArray(w * h)
        for (i in pixels.indices) {
            val p = pixels[i]
            val r = Color.red(p)
            val g = Color.green(p)
            val b = Color.blue(p)
            gray[i] = 0.299f * r + 0.587f * g + 0.114f * b
        }

        val outPixels = IntArray(w * h)
        val thresh = (115 - detailLevel).toFloat()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val idx = y * w + x
                val gx = -gray[idx - w - 1] + gray[idx - w + 1] -
                    2f * gray[idx - 1] + 2f * gray[idx + 1] -
                    gray[idx + w - 1] + gray[idx + w + 1]
                val gy = -gray[idx - w - 1] - 2f * gray[idx - w] - gray[idx - w + 1] +
                    gray[idx + w - 1] + 2f * gray[idx + w] + gray[idx + w + 1]
                val mag = sqrt(gx * gx + gy * gy)
                if (mag > thresh) {
                    val alpha = ((mag - thresh) * 2.6f).roundToInt().coerceIn(0, 255)
                    outPixels[idx] = Color.argb(alpha, 15, 23, 42)
                } else {
                    outPixels[idx] = Color.TRANSPARENT
                }
            }
        }
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPixels, 0, w, 0, 0, w, h)
        }
    }

    /**
     * Flattens an interactive drawing canvas (model PNG sketch + strokes, or abaya guide + strokes)
     * into a crisp saved bitmap for KOT & 3-in-1 Print.
     */
    suspend fun renderCanvasToFile(
        context: Context,
        baseImagePath: String?,
        strokes: List<CanvasStroke>,
        drawAbayaOutlineGuide: Boolean,
        filename: String,
        guideType: SketchGuideType = if (drawAbayaOutlineGuide) SketchGuideType.ABAYA else SketchGuideType.NONE
    ): String = withContext(Dispatchers.Default) {
        val size = 320
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        if (guideType == SketchGuideType.ABAYA) {
            val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.parseColor("#94A3B8")
                strokeWidth = 2.4f
            }
            val w = size.toFloat()
            val h = size.toFloat()
            val path = Path().apply {
                moveTo(w * 0.41f, h * 0.08f)
                quadTo(w * 0.50f, h * 0.14f, w * 0.59f, h * 0.08f)
                lineTo(w * 0.72f, h * 0.14f)
                lineTo(w * 0.87f, h * 0.54f)
                lineTo(w * 0.76f, h * 0.57f)
                lineTo(w * 0.69f, h * 0.37f)
                lineTo(w * 0.73f, h * 0.92f)
                lineTo(w * 0.27f, h * 0.92f)
                lineTo(w * 0.31f, h * 0.37f)
                lineTo(w * 0.24f, h * 0.57f)
                lineTo(w * 0.13f, h * 0.54f)
                lineTo(w * 0.28f, h * 0.14f)
                close()
            }
            canvas.drawPath(path, guidePaint)
            val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 2f
                pathEffect = DashPathEffect(floatArrayOf(8f, 8f), 0f)
            }
            canvas.drawLine(w * 0.50f, h * 0.12f, w * 0.50f, h * 0.92f, dashPaint)
        } else if (guideType == SketchGuideType.SHAWL_PLAIN) {
            val w = size.toFloat()
            val h = size.toFloat()
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.parseColor("#F8FAFC")
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.parseColor("#64748B")
                strokeWidth = 2.4f
            }
            val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.parseColor("#94A3B8")
                strokeWidth = 1.6f
                pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
            }
            val rect = android.graphics.RectF(w * 0.10f, h * 0.25f, w * 0.90f, h * 0.75f)
            canvas.drawRoundRect(rect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
            // Side work border zone & center fold guides
            canvas.drawLine(w * 0.10f, h * 0.33f, w * 0.90f, h * 0.33f, dashPaint)
            canvas.drawLine(w * 0.10f, h * 0.67f, w * 0.90f, h * 0.67f, dashPaint)
            canvas.drawLine(w * 0.50f, h * 0.25f, w * 0.50f, h * 0.75f, dashPaint)
            // Subtle end fringes
            for (step in 0..8) {
                val fy = h * (0.28f + step * 0.055f)
                canvas.drawLine(w * 0.06f, fy, w * 0.10f, fy, borderPaint)
                canvas.drawLine(w * 0.90f, fy, w * 0.94f, fy, borderPaint)
            }
            val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 14f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("PLAIN SHAWL / SHEILA", w * 0.50f, h * 0.18f, lblPaint)
        }

        if (!baseImagePath.isNullOrBlank()) {
            val baseFile = File(baseImagePath)
            if (baseFile.exists()) {
                val baseBmp = BitmapFactory.decodeFile(baseFile.absolutePath)
                if (baseBmp != null) {
                    val s = min((size - 16f) / baseBmp.width, (size - 16f) / baseBmp.height)
                    val dw = baseBmp.width * s
                    val dh = baseBmp.height * s
                    val left = (size - dw) / 2f
                    val top = (size - dh) / 2f
                    val dst = android.graphics.RectF(left, top, left + dw, top + dh)
                    canvas.drawBitmap(baseBmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                }
            }
        }

        val fgBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val fgCanvas = Canvas(fgBmp)
        val clearXfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            val widthPx = if (stroke.isEraser) stroke.strokeWidth.coerceAtLeast(16f) else stroke.strokeWidth
            if (stroke.points.size == 1) {
                val pt = stroke.points.first()
                dotPaint.xfermode = if (stroke.isEraser) clearXfermode else null
                dotPaint.color = if (stroke.isEraser) Color.TRANSPARENT else stroke.colorArgb.toInt()
                fgCanvas.drawCircle(pt.first * size, pt.second * size, widthPx / 2f, dotPaint)
            } else {
                strokePaint.xfermode = if (stroke.isEraser) clearXfermode else null
                strokePaint.color = if (stroke.isEraser) Color.TRANSPARENT else stroke.colorArgb.toInt()
                strokePaint.strokeWidth = widthPx
                val path = Path()
                val first = stroke.points.first()
                path.moveTo(first.first * size, first.second * size)
                for (i in 1 until stroke.points.size) {
                    val p = stroke.points[i]
                    path.lineTo(p.first * size, p.second * size)
                }
                fgCanvas.drawPath(path, strokePaint)
            }
        }
        canvas.drawBitmap(fgBmp, 0f, 0f, null)
        fgBmp.recycle()
        saveBitmap(context, bmp, filename, asPng = true)
    }

    /**
     * Generates clean luxury Abaya sample photo & transparent PNG sketch for the 4 default models.
     */
    suspend fun generateSampleAbayaAssets(
        context: Context,
        variant: String,
        modelCode: String
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val (fillHex, trimHex, bgHex) = when (variant) {
            "bisht" -> Triple("#1E293B", "#C5A059", "#FAF8F5")
            "pearl" -> Triple("#0F172A", "#E2E8F0", "#F8FAFC")
            "linen" -> Triple("#475569", "#D4AF37", "#FAF8F5")
            else -> Triple("#312E81", "#C5A059", "#F5F3FF")
        }

        fun buildAbayaPath(): Path = Path().apply {
            if (variant == "bisht") {
                moveTo(96f, 22f)
                quadTo(120f, 34f, 144f, 22f)
                lineTo(205f, 58f)
                lineTo(192f, 165f)
                lineTo(175f, 222f)
                lineTo(65f, 222f)
                lineTo(48f, 165f)
                lineTo(35f, 58f)
                close()
            } else {
                moveTo(98f, 22f)
                quadTo(120f, 36f, 142f, 22f)
                lineTo(174f, 38f)
                lineTo(208f, 134f)
                lineTo(182f, 142f)
                lineTo(164f, 92f)
                lineTo(176f, 222f)
                lineTo(64f, 222f)
                lineTo(76f, 92f)
                lineTo(58f, 142f)
                lineTo(32f, 134f)
                lineTo(66f, 38f)
                close()
            }
        }

        val photoBmp = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888)
        val pCanvas = Canvas(photoBmp)
        pCanvas.drawColor(Color.parseColor(bgHex))
        val path = buildAbayaPath()
        pCanvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.parseColor(fillHex)
            }
        )
        pCanvas.drawLine(
            120f, 32f, 120f, 220f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.parseColor(trimHex)
                strokeWidth = 3f
            }
        )
        if (variant == "pearl") {
            val pearlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.parseColor("#F8FAFC")
            }
            for (i in 0 until 4) {
                pCanvas.drawCircle(40f + i * 5f, 134f + i * 2f, 2.5f, pearlPaint)
                pCanvas.drawCircle(200f - i * 5f, 134f + i * 2f, 2.5f, pearlPaint)
            }
        }

        val sketchBmp = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888)
        val sCanvas = Canvas(sketchBmp)
        sCanvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.parseColor("#0F172A")
                strokeWidth = 2.4f
            }
        )
        sCanvas.drawLine(
            120f, 32f, 120f, 220f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.parseColor("#0F172A")
                strokeWidth = 2f
                pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
            }
        )

        val photoPath = saveBitmap(context, photoBmp, "sample_${modelCode}_photo.png", asPng = true)
        val sketchPath = saveBitmap(context, sketchBmp, "sample_${modelCode}_sketch.png", asPng = true)
        photoPath to sketchPath
    }

    /**
     * Generates clean boutique Ready-Made / Clothing / Accessories card artwork for POS items.
     */
    suspend fun generateSampleReadyMadeAsset(
        context: Context,
        variant: String,
        modelCode: String
    ): String = withContext(Dispatchers.IO) {
        val bmp = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val (bgHex, primaryHex, accentHex) = when (variant) {
            "coord" -> Triple("#FFFBEB", "#B45309", "#F59E0B")
            "scarf" -> Triple("#FFF1F2", "#BE123C", "#D4AF37")
            else -> Triple("#F0FDFA", "#0F766E", "#C5A059")
        }
        canvas.drawColor(Color.parseColor(bgHex))

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor(primaryHex)
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor(accentHex)
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }

        // Hanger hook
        val hanger = Path().apply {
            moveTo(120f, 24f)
            quadTo(132f, 16f, 130f, 32f)
            lineTo(120f, 42f)
            lineTo(74f, 64f)
            lineTo(166f, 64f)
            lineTo(120f, 42f)
        }
        canvas.drawPath(hanger, accentPaint)

        when (variant) {
            "coord" -> {
                // Two-piece co-ord tunic + pleated trousers
                val topPath = Path().apply {
                    moveTo(76f, 64f)
                    lineTo(164f, 64f)
                    lineTo(188f, 118f)
                    lineTo(164f, 126f)
                    lineTo(152f, 92f)
                    lineTo(156f, 148f)
                    lineTo(84f, 148f)
                    lineTo(88f, 92f)
                    lineTo(76f, 126f)
                    lineTo(52f, 118f)
                    close()
                }
                canvas.drawPath(topPath, fillPaint)
                val pantPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.parseColor("#78350F")
                }
                val leftLeg = Path().apply {
                    moveTo(86f, 152f)
                    lineTo(117f, 152f)
                    lineTo(112f, 218f)
                    lineTo(78f, 218f)
                    close()
                }
                val rightLeg = Path().apply {
                    moveTo(123f, 152f)
                    lineTo(154f, 152f)
                    lineTo(162f, 218f)
                    lineTo(128f, 218f)
                    close()
                }
                canvas.drawPath(leftLeg, pantPaint)
                canvas.drawPath(rightLeg, pantPaint)
            }
            "scarf" -> {
                // Draped silk sheila / scarf + gold pin
                val drapeBack = Path().apply {
                    moveTo(72f, 64f)
                    quadTo(120f, 50f, 168f, 64f)
                    lineTo(184f, 198f)
                    quadTo(152f, 214f, 132f, 192f)
                    lineTo(120f, 124f)
                    lineTo(108f, 210f)
                    quadTo(82f, 222f, 58f, 200f)
                    close()
                }
                canvas.drawPath(drapeBack, fillPaint)
                canvas.drawCircle(
                    120f,
                    92f,
                    9f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        color = Color.parseColor(accentHex)
                    }
                )
            }
            else -> {
                // Ready-made pleated maxi dress with belted waist
                val dressPath = Path().apply {
                    moveTo(86f, 64f)
                    quadTo(120f, 78f, 154f, 64f)
                    lineTo(184f, 114f)
                    lineTo(164f, 122f)
                    lineTo(150f, 96f)
                    lineTo(146f, 122f)
                    lineTo(174f, 218f)
                    lineTo(66f, 218f)
                    lineTo(94f, 122f)
                    lineTo(90f, 96f)
                    lineTo(76f, 122f)
                    lineTo(56f, 114f)
                    close()
                }
                canvas.drawPath(dressPath, fillPaint)
                canvas.drawLine(94f, 122f, 146f, 122f, accentPaint)
            }
        }

        saveBitmap(context, bmp, "sample_rm_${modelCode}_photo.png", asPng = true)
    }
}
