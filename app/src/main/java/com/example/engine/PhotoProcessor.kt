package com.example.engine

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.util.LruCache
import com.example.R
import com.example.model.MaskShape
import com.example.model.PhotoAdjustments
import com.example.model.PhotoFilterPreset
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

object PhotoProcessor {

    private val rawCache = LruCache<String, Bitmap>(16)
    private val processedCache = LruCache<String, Bitmap>(24)

    fun loadRawBitmap(context: Context, imageUri: String?, bundledDrawableName: String?): Bitmap? {
        val key = "${imageUri.orEmpty()}|${bundledDrawableName.orEmpty()}"
        if (key == "|") return null
        rawCache.get(key)?.let { if (!it.isRecycled) return it }

        val bmp: Bitmap? = when {
            !bundledDrawableName.isNullOrBlank() -> {
                val resId = resolveDrawableId(bundledDrawableName)
                if (resId != 0) decodeSampledResource(context, resId, 1400) else null
            }
            !imageUri.isNullOrBlank() -> {
                decodeSampledUri(context, Uri.parse(imageUri), 1400)
            }
            else -> null
        }

        if (bmp != null) {
            rawCache.put(key, bmp)
        }
        return bmp
    }

    fun getProcessedBitmap(
        context: Context,
        imageUri: String?,
        bundledDrawableName: String?,
        adjustments: PhotoAdjustments
    ): Bitmap? {
        val source = loadRawBitmap(context, imageUri, bundledDrawableName) ?: return null
        val cacheKey = "${imageUri.orEmpty()}|${bundledDrawableName.orEmpty()}|${adjustments.hashCode()}"
        processedCache.get(cacheKey)?.let { if (!it.isRecycled) return it }

        val result = applyAdjustments(source, adjustments)
        processedCache.put(cacheKey, result)
        return result
    }

    fun applyAdjustments(source: Bitmap, adj: PhotoAdjustments): Bitmap {
        // 1. Crop
        val l = (adj.cropLeft.coerceIn(0f, 0.9f) * source.width).roundToInt()
        val t = (adj.cropTop.coerceIn(0f, 0.9f) * source.height).roundToInt()
        val r = (adj.cropRight.coerceIn(adj.cropLeft + 0.05f, 1f) * source.width).roundToInt()
        val b = (adj.cropBottom.coerceIn(adj.cropTop + 0.05f, 1f) * source.height).roundToInt()
        val cropW = max(8, r - l)
        val cropH = max(8, b - t)
        val cropped = Bitmap.createBitmap(source, l, t, cropW, cropH)

        // 2. ColorMatrix (Brightness, Contrast, Saturation, Warmth, Filter Preset)
        val colored = Bitmap.createBitmap(cropW, cropH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(colored)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.colorFilter = ColorMatrixColorFilter(buildColorMatrix(adj))
        canvas.drawBitmap(cropped, 0f, 0f, paint)
        if (cropped != source) cropped.recycle()

        // 3. Offline Background Removal (corner-sampled color distance + smooth feathering)
        val bgProcessed = if (adj.removeBackground) {
            removeBackdropPixels(colored, adj.bgRemovalTolerance).also {
                colored.recycle()
            }
        } else {
            colored
        }

        // 4. Shape Mask
        if (adj.maskShape == MaskShape.NONE) return bgProcessed
        val masked = Bitmap.createBitmap(bgProcessed.width, bgProcessed.height, Bitmap.Config.ARGB_8888)
        val mCanvas = Canvas(masked)
        val mPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val w = bgProcessed.width.toFloat()
        val h = bgProcessed.height.toFloat()
        when (adj.maskShape) {
            MaskShape.CIRCLE -> {
                val radius = min(w, h) / 2f
                mCanvas.drawCircle(w / 2f, h / 2f, radius, mPaint)
            }
            MaskShape.ROUNDED -> {
                val rad = min(w, h) * 0.12f
                mCanvas.drawRoundRect(0f, 0f, w, h, rad, rad, mPaint)
            }
            MaskShape.STAR -> {
                mCanvas.drawPath(VectorLibrary.buildStarAndroidPath(w, h), mPaint)
            }
            MaskShape.NONE -> Unit
        }
        mPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        mCanvas.drawBitmap(bgProcessed, 0f, 0f, mPaint)
        bgProcessed.recycle()
        return masked
    }

    fun buildColorMatrix(adj: PhotoAdjustments): ColorMatrix {
        val cm = ColorMatrix()

        // Preset base
        when (adj.filter) {
            PhotoFilterPreset.NONE -> Unit
            PhotoFilterPreset.VIVID -> {
                val sat = ColorMatrix().apply { setSaturation(1.45f) }
                cm.postConcat(sat)
            }
            PhotoFilterPreset.NOIR -> {
                val sat = ColorMatrix().apply { setSaturation(0f) }
                cm.postConcat(sat)
                cm.postConcat(contrastMatrix(1.25f))
            }
            PhotoFilterPreset.VINTAGE -> {
                val sepia = ColorMatrix(
                    floatArrayOf(
                        0.393f, 0.769f, 0.189f, 0f, 0f,
                        0.349f, 0.686f, 0.168f, 0f, 0f,
                        0.272f, 0.534f, 0.131f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                cm.postConcat(sepia)
            }
            PhotoFilterPreset.COOL -> {
                cm.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            0.92f, 0f, 0f, 0f, -8f,
                            0f, 1.0f, 0f, 0f, 4f,
                            0f, 0f, 1.15f, 0f, 18f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilterPreset.WARM -> {
                cm.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.14f, 0f, 0f, 0f, 16f,
                            0f, 1.04f, 0f, 0f, 6f,
                            0f, 0f, 0.86f, 0f, -10f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilterPreset.HIGH_CONTRAST -> {
                cm.postConcat(contrastMatrix(1.42f))
            }
        }

        // Saturation
        if (abs(adj.saturation - 1f) > 0.01f) {
            val sat = ColorMatrix().apply { setSaturation(adj.saturation.coerceIn(0f, 2.5f)) }
            cm.postConcat(sat)
        }

        // Contrast & Brightness
        if (abs(adj.contrast - 1f) > 0.01f || abs(adj.brightness) > 0.5f) {
            val c = adj.contrast.coerceIn(0.2f, 2.5f)
            val t = (-0.5f * c + 0.5f) * 255f + adj.brightness
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        // Warmth
        if (abs(adj.warmth) > 0.5f) {
            val w = adj.warmth
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, w,
                        0f, 1f, 0f, 0f, w * 0.25f,
                        0f, 0f, 1f, 0f, -w,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        return cm
    }

    private fun contrastMatrix(c: Float): ColorMatrix {
        val t = (-0.5f * c + 0.5f) * 255f
        return ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    /**
     * Samples the 4 corners of the image to estimate the backdrop color,
     * then removes matching pixels with a smooth feathered alpha transition.
     */
    fun removeBackdropPixels(src: Bitmap, tolerance: Float): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val corners = listOf(
            pixels[0],
            pixels[w - 1],
            pixels[(h - 1) * w],
            pixels[h * w - 1]
        )
        val bgR = corners.map { Color.red(it) }.average().toFloat()
        val bgG = corners.map { Color.green(it) }.average().toFloat()
        val bgB = corners.map { Color.blue(it) }.average().toFloat()

        val tol = tolerance.coerceIn(8f, 130f)
        val feather = tol * 1.45f

        for (i in pixels.indices) {
            val p = pixels[i]
            val a = Color.alpha(p)
            if (a == 0) continue
            val dr = Color.red(p) - bgR
            val dg = Color.green(p) - bgG
            val db = Color.blue(p) - bgB
            val dist = sqrt(dr * dr + dg * dg + db * db)
            if (dist < tol) {
                pixels[i] = Color.argb(0, Color.red(p), Color.green(p), Color.blue(p))
            } else if (dist < feather) {
                val factor = ((dist - tol) / (feather - tol)).coerceIn(0f, 1f)
                val newA = (a * factor).roundToInt()
                pixels[i] = Color.argb(newA, Color.red(p), Color.green(p), Color.blue(p))
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    fun resolveDrawableId(name: String): Int = when (name) {
        "img_studio_hero" -> R.drawable.img_studio_hero
        "img_template_poster_art" -> R.drawable.img_template_poster_art
        "img_template_social_art" -> R.drawable.img_template_social_art
        else -> 0
    }

    private fun decodeSampledResource(context: Context, resId: Int, maxDim: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, maxDim, maxDim)
        opts.inJustDecodeBounds = false
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    private fun decodeSampledUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim, maxDim)
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
