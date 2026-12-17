package com.example.engine

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.model.*
import com.example.ui.theme.StudioFontOption
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

object CanvasRenderer {

    fun renderPageBitmap(
        context: Context,
        doc: StudioDocument,
        pageIndex: Int = 0,
        targetWidth: Int = doc.widthPx,
        targetHeight: Int = doc.heightPx,
        transparentBackground: Boolean = false
    ): Bitmap {
        val w = targetWidth.coerceIn(64, 2400)
        val h = targetHeight.coerceIn(64, 2400)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        if (doc.projectType == ProjectType.VIDEO && doc.timeline.clips.isNotEmpty()) {
            drawVideoFrame(context, doc.timeline, 0L, canvas, w.toFloat(), h.toFloat())
            return bmp
        }

        val page = doc.pages.getOrElse(pageIndex) { doc.pages.first() }
        drawPage(
            context = context,
            page = page,
            canvas = canvas,
            w = w.toFloat(),
            h = h.toFloat(),
            referenceWidth = doc.widthPx.toFloat(),
            transparentBackground = transparentBackground,
            logoVariation = if (doc.projectType == ProjectType.LOGO) doc.logoVariation else LogoVariation.ORIGINAL
        )
        return bmp
    }

    fun drawPage(
        context: Context,
        page: CanvasPage,
        canvas: Canvas,
        w: Float,
        h: Float,
        referenceWidth: Float,
        transparentBackground: Boolean = false,
        logoVariation: LogoVariation = LogoVariation.ORIGINAL
    ) {
        if (!transparentBackground) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val effectiveBg = when (logoVariation) {
                LogoVariation.MONO_DARK -> 0xFFF8FAFC
                LogoVariation.MONO_LIGHT -> 0xFF0F1219
                else -> page.backgroundColorHex
            }
            if (page.gradientEndColorHex != null && logoVariation == LogoVariation.ORIGINAL) {
                bgPaint.shader = LinearGradient(
                    0f, 0f, w, h,
                    effectiveBg.toInt(),
                    page.gradientEndColorHex.toInt(),
                    Shader.TileMode.CLAMP
                )
            } else {
                bgPaint.color = effectiveBg.toInt()
            }
            canvas.drawRect(0f, 0f, w, h, bgPaint)
        } else {
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        }

        val scaleRatio = w / referenceWidth.coerceAtLeast(1f)

        page.layers.filter { it.isVisible }.forEach { layer ->
            if (logoVariation == LogoVariation.ICON_ONLY && layer is TextLayer) {
                return@forEach
            }
            drawLayer(context, layer, canvas, w, h, scaleRatio, logoVariation)
        }
    }

    private fun drawLayer(
        context: Context,
        layer: DesignLayer,
        canvas: Canvas,
        canvasW: Float,
        canvasH: Float,
        scaleRatio: Float,
        logoVariation: LogoVariation
    ) {
        val left = layer.x * canvasW
        val top = layer.y * canvasH
        val lw = (layer.width * canvasW).coerceAtLeast(2f)
        val lh = (layer.height * canvasH).coerceAtLeast(2f)
        val alphaInt = (layer.opacity.coerceIn(0f, 1f) * 255).roundToInt()

        canvas.save()
        if (layer !is PathLayer) {
            canvas.rotate(layer.rotation, left + lw / 2f, top + lh / 2f)
        }

        when (layer) {
            is ShapeLayer -> {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = resolveVariationColor(layer.fillColorHex, logoVariation).toInt()
                    alpha = ((Color.alpha(color) / 255f) * alphaInt).roundToInt()
                }
                val strokePaint = if (layer.strokeWidthDp > 0f) {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        color = resolveVariationColor(layer.strokeColorHex, logoVariation).toInt()
                        strokeWidth = layer.strokeWidthDp * scaleRatio * 2f
                        alpha = alphaInt
                    }
                } else null

                when (layer.kind) {
                    ShapeKind.RECTANGLE -> {
                        canvas.drawRect(left, top, left + lw, top + lh, fillPaint)
                        strokePaint?.let { canvas.drawRect(left, top, left + lw, top + lh, it) }
                    }
                    ShapeKind.ROUNDED_RECT -> {
                        val r = min(lw, lh) * layer.cornerRadiusRatio
                        canvas.drawRoundRect(left, top, left + lw, top + lh, r, r, fillPaint)
                        strokePaint?.let { canvas.drawRoundRect(left, top, left + lw, top + lh, r, r, it) }
                    }
                    ShapeKind.CIRCLE -> {
                        canvas.drawOval(left, top, left + lw, top + lh, fillPaint)
                        strokePaint?.let { canvas.drawOval(left, top, left + lw, top + lh, it) }
                    }
                    ShapeKind.PILL -> {
                        val r = min(lw, lh) / 2f
                        canvas.drawRoundRect(left, top, left + lw, top + lh, r, r, fillPaint)
                        strokePaint?.let { canvas.drawRoundRect(left, top, left + lw, top + lh, r, r, it) }
                    }
                    ShapeKind.TRIANGLE -> {
                        val path = VectorLibrary.buildTriangleAndroidPath(lw, lh)
                        canvas.save()
                        canvas.translate(left, top)
                        canvas.drawPath(path, fillPaint)
                        strokePaint?.let { canvas.drawPath(path, it) }
                        canvas.restore()
                    }
                    ShapeKind.STAR -> {
                        val path = VectorLibrary.buildStarAndroidPath(lw, lh)
                        canvas.save()
                        canvas.translate(left, top)
                        canvas.drawPath(path, fillPaint)
                        strokePaint?.let { canvas.drawPath(path, it) }
                        canvas.restore()
                    }
                    ShapeKind.LINE -> {
                        canvas.drawRoundRect(left, top, left + lw, top + lh, lh / 2f, lh / 2f, fillPaint)
                    }
                }
            }

            is VectorIconLayer -> {
                val spec = VectorLibrary.find(layer.vectorId)
                val path = spec.buildAndroidPath(lw, lh)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = resolveVariationColor(layer.fillColorHex, logoVariation).toInt()
                    alpha = alphaInt
                }
                canvas.save()
                canvas.translate(left, top)
                canvas.drawPath(path, fillPaint)
                if (layer.strokeWidth > 0f) {
                    val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        color = resolveVariationColor(layer.strokeColorHex, logoVariation).toInt()
                        strokeWidth = layer.strokeWidth * scaleRatio
                        alpha = alphaInt
                    }
                    canvas.drawPath(path, sp)
                }
                canvas.restore()
            }

            is TextLayer -> {
                val fontOpt = StudioFontOption.fromId(layer.fontId)
                val typeface = runCatching { ResourcesCompat.getFont(context, fontOpt.resId) }.getOrNull()
                    ?: Typeface.DEFAULT
                val styleFlag = when {
                    layer.isBold && layer.isItalic -> Typeface.BOLD_ITALIC
                    layer.isBold -> Typeface.BOLD
                    layer.isItalic -> Typeface.ITALIC
                    else -> Typeface.NORMAL
                }
                val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = resolveVariationColor(layer.colorHex, logoVariation).toInt()
                    textSize = (layer.fontSizeSp * scaleRatio * 1.45f).coerceAtLeast(10f)
                    this.typeface = Typeface.create(typeface, styleFlag)
                    letterSpacing = layer.letterSpacing
                    alpha = alphaInt
                }
                val alignment = when (layer.align) {
                    TextAlignOption.LEFT -> Layout.Alignment.ALIGN_NORMAL
                    TextAlignOption.CENTER -> Layout.Alignment.ALIGN_CENTER
                    TextAlignOption.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                }
                val layout = StaticLayout.Builder
                    .obtain(layer.text, 0, layer.text.length, textPaint, lw.roundToInt().coerceAtLeast(4))
                    .setAlignment(alignment)
                    .setIncludePad(false)
                    .build()
                canvas.save()
                canvas.translate(left, top)
                layout.draw(canvas)
                canvas.restore()
            }

            is ImageLayer -> {
                val bmp = PhotoProcessor.getProcessedBitmap(
                    context = context,
                    imageUri = layer.imageUri,
                    bundledDrawableName = layer.bundledDrawableName,
                    adjustments = layer.adjustments
                )
                if (bmp != null) {
                    val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = alphaInt
                    }
                    canvas.drawBitmap(bmp, null, RectF(left, top, left + lw, top + lh), imgPaint)
                }
            }

            is PathLayer -> {
                if (layer.points.size >= 2) {
                    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                        color = layer.strokeColorHex.toInt()
                        strokeWidth = layer.strokeWidthPx * scaleRatio
                        alpha = alphaInt
                    }
                    val path = Path()
                    layer.points.forEachIndexed { idx, pt ->
                        val px = pt.x * canvasW
                        val py = pt.y * canvasH
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    canvas.drawPath(path, strokePaint)
                }
            }

            is ChartLayer -> {
                drawChart(context, layer, canvas, left, top, lw, lh, scaleRatio, alphaInt)
            }
        }

        canvas.restore()
    }

    private fun drawChart(
        context: Context,
        layer: ChartLayer,
        canvas: Canvas,
        left: Float,
        top: Float,
        w: Float,
        h: Float,
        scaleRatio: Float,
        alphaInt: Int
    ) {
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x22FFFFFF
            alpha = (alphaInt * 0.25f).roundToInt()
        }
        canvas.drawRoundRect(left, top, left + w, top + h, 16f * scaleRatio, 16f * scaleRatio, cardPaint)

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = layer.labelColorHex.toInt()
            textSize = (22f * scaleRatio).coerceAtLeast(10f)
            typeface = Typeface.DEFAULT_BOLD
            alpha = alphaInt
        }
        canvas.drawText(layer.title, left + 20f * scaleRatio, top + 34f * scaleRatio, labelPaint)

        val contentTop = top + 52f * scaleRatio
        val contentH = (h - 68f * scaleRatio).coerceAtLeast(24f)
        val entries = layer.entries.ifEmpty { return }

        when (layer.chartKind) {
            ChartKind.BAR -> {
                val maxVal = entries.maxOf { it.value }.coerceAtLeast(1f)
                val slotW = (w - 32f * scaleRatio) / entries.size
                val barW = slotW * 0.56f
                entries.forEachIndexed { idx, entry ->
                    val bx = left + 16f * scaleRatio + idx * slotW + (slotW - barW) / 2f
                    val barH = (entry.value / maxVal) * (contentH - 26f * scaleRatio)
                    val by = contentTop + (contentH - 26f * scaleRatio) - barH
                    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = entry.colorHex.toInt()
                        alpha = alphaInt
                    }
                    canvas.drawRoundRect(
                        bx, by, bx + barW, contentTop + contentH - 26f * scaleRatio,
                        8f * scaleRatio, 8f * scaleRatio, barPaint
                    )
                    labelPaint.textSize = (15f * scaleRatio).coerceAtLeast(8f)
                    labelPaint.textAlign = Paint.Align.CENTER
                    canvas.drawText(
                        entry.label,
                        bx + barW / 2f,
                        contentTop + contentH - 4f * scaleRatio,
                        labelPaint
                    )
                }
            }
            ChartKind.DONUT, ChartKind.PROGRESS -> {
                val total = entries.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(1f)
                val diameter = min(w * 0.48f, contentH * 0.88f)
                val cx = left + w * 0.30f
                val cy = contentTop + contentH / 2f
                val rect = RectF(cx - diameter / 2f, cy - diameter / 2f, cx + diameter / 2f, cy + diameter / 2f)
                val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = diameter * 0.24f
                    strokeCap = Paint.Cap.BUTT
                }
                var startAngle = -90f
                entries.forEach { entry ->
                    val sweep = (entry.value / total) * 360f
                    arcPaint.color = entry.colorHex.toInt()
                    arcPaint.alpha = alphaInt
                    canvas.drawArc(rect, startAngle, sweep - 2f, false, arcPaint)
                    startAngle += sweep
                }
                // Legend on right
                val legX = left + w * 0.58f
                labelPaint.textAlign = Paint.Align.LEFT
                labelPaint.textSize = (16f * scaleRatio).coerceAtLeast(8f)
                entries.forEachIndexed { idx, entry ->
                    val ly = contentTop + 22f * scaleRatio + idx * 28f * scaleRatio
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = entry.colorHex.toInt()
                        alpha = alphaInt
                    }
                    canvas.drawCircle(legX, ly - 5f * scaleRatio, 6f * scaleRatio, dotPaint)
                    canvas.drawText("${entry.label} (${entry.value.toInt()})", legX + 14f * scaleRatio, ly, labelPaint)
                }
            }
        }
    }

    fun drawVideoFrame(
        context: Context,
        timeline: VideoTimeline,
        playheadMs: Long,
        canvas: Canvas,
        w: Float,
        h: Float
    ) {
        canvas.drawColor(0xFF0E1015.toInt())

        val activeClipIndex = timeline.clips.indexOfFirst { clip ->
            val end = clip.startMs + (clip.durationMs / clip.speed).toLong()
            playheadMs in clip.startMs until end
        }.let { if (it == -1 && timeline.clips.isNotEmpty()) timeline.clips.lastIndex else it }

        if (activeClipIndex >= 0) {
            val clip = timeline.clips[activeClipIndex]
            val elapsed = (playheadMs - clip.startMs).coerceAtLeast(0L)
            val transitionProgress = (elapsed / 450f).coerceIn(0f, 1f)

            canvas.save()
            when (clip.transition) {
                VideoTransition.SLIDE_LEFT -> {
                    val tx = (1f - transitionProgress) * w * 0.35f
                    canvas.translate(tx, 0f)
                }
                VideoTransition.ZOOM -> {
                    val z = 0.88f + 0.12f * transitionProgress
                    canvas.scale(z, z, w / 2f, h / 2f)
                }
                else -> Unit
            }

            val alpha = if (clip.transition == VideoTransition.CROSSFADE) {
                (transitionProgress * 255).roundToInt().coerceIn(40, 255)
            } else 255

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w, h,
                    clip.backgroundColorHex.toInt(),
                    clip.accentColorHex.toInt(),
                    Shader.TileMode.CLAMP
                )
                this.alpha = alpha
            }
            canvas.drawRect(0f, 0f, w, h, bgPaint)

            val clipBitmap = PhotoProcessor.getProcessedBitmap(
                context = context,
                imageUri = clip.sourceUri,
                bundledDrawableName = clip.bundledDrawableName,
                adjustments = PhotoAdjustments(filter = clip.filter)
            )
            if (clipBitmap != null) {
                val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    this.alpha = alpha
                }
                // Center-crop fill
                val scale = maxOf(w / clipBitmap.width, h / clipBitmap.height)
                val dw = clipBitmap.width * scale
                val dh = clipBitmap.height * scale
                val dx = (w - dw) / 2f
                val dy = (h - dh) / 2f
                canvas.drawBitmap(clipBitmap, null, RectF(dx, dy, dx + dw, dy + dh), bmpPaint)

                // Dark scrim for headline legibility
                val scrim = Paint().apply { color = 0x55000000 }
                canvas.drawRect(0f, 0f, w, h, scrim)
            }

            if (clip.overlayHeadline.isNotBlank()) {
                val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = min(w, h) * 0.085f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                    this.alpha = alpha
                }
                canvas.drawText(clip.overlayHeadline, w / 2f, h * 0.50f, headPaint)
            }
            canvas.restore()
        }

        // Timed Subtitles
        timeline.subtitles.filter { playheadMs in it.startMs..it.endMs }.forEach { sub ->
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sub.colorHex.toInt()
                textSize = min(w, h) * 0.048f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val tw = textPaint.measureText(sub.text)
            val padX = 28f
            val padY = 16f
            val cy = h * sub.yNormalized
            val pillRect = RectF(
                w / 2f - tw / 2f - padX,
                cy - textPaint.textSize - padY / 2f,
                w / 2f + tw / 2f + padX,
                cy + padY
            )
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sub.bgColorHex.toInt() }
            canvas.drawRoundRect(pillRect, 14f, 14f, pillPaint)
            canvas.drawText(sub.text, w / 2f, cy, textPaint)
        }
    }

    private fun resolveVariationColor(colorHex: Long, variation: LogoVariation): Long {
        if (colorHex == 0x00000000L) return colorHex
        return when (variation) {
            LogoVariation.MONO_DARK -> 0xFF0F1219
            LogoVariation.MONO_LIGHT -> 0xFFFFFFFF
            else -> colorHex
        }
    }

    fun exportImageFile(
        context: Context,
        doc: StudioDocument,
        pageIndex: Int,
        format: ExportFormat,
        outFile: File,
        scale: Float = 1f,
        transparentBg: Boolean = false
    ): File {
        val targetW = (doc.widthPx * scale).roundToInt().coerceIn(128, 2400)
        val targetH = (doc.heightPx * scale).roundToInt().coerceIn(128, 2400)
        val bmp = renderPageBitmap(
            context = context,
            doc = doc,
            pageIndex = pageIndex,
            targetWidth = targetW,
            targetHeight = targetH,
            transparentBackground = transparentBg && (format == ExportFormat.PNG || format == ExportFormat.WEBP)
        )
        val compressFmt = when (format) {
            ExportFormat.JPG -> Bitmap.CompressFormat.JPEG
            ExportFormat.WEBP -> Bitmap.CompressFormat.WEBP_LOSSY
            else -> Bitmap.CompressFormat.PNG
        }
        FileOutputStream(outFile).use { fos ->
            bmp.compress(compressFmt, 92, fos)
        }
        bmp.recycle()
        return outFile
    }

    fun exportPdfFile(
        context: Context,
        doc: StudioDocument,
        outFile: File
    ): File {
        val pageW = doc.widthPx.coerceIn(300, 1920)
        val pageH = doc.heightPx.coerceIn(300, 1920)

        val nativeResult = runCatching {
            val pdf = PdfDocument()
            doc.pages.forEachIndexed { idx, _ ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
                val page = pdf.startPage(pageInfo)
                val bmp = renderPageBitmap(context, doc, idx, pageW, pageH)
                page.canvas.drawBitmap(bmp, 0f, 0f, null)
                bmp.recycle()
                pdf.finishPage(page)
            }
            FileOutputStream(outFile).use { fos ->
                pdf.writeTo(fos)
            }
            pdf.close()
            outFile
        }
        if (nativeResult.isSuccess) return outFile

        // Deterministic pure-Kotlin PDF 1.4 multi-page writer
        val pageJpegs = doc.pages.indices.map { idx ->
            val bmp = renderPageBitmap(context, doc, idx, pageW, pageH)
            val baos = java.io.ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, baos)
            bmp.recycle()
            baos.toByteArray()
        }
        writePureKotlinPdf(outFile, pageW, pageH, pageJpegs)
        return outFile
    }

    private fun writePureKotlinPdf(outFile: File, width: Int, height: Int, pageJpegs: List<ByteArray>) {
        FileOutputStream(outFile).use { out ->
            val offsets = mutableListOf<Int>()
            var pos = 0
            fun writeAscii(s: String) {
                val b = s.toByteArray(Charsets.US_ASCII)
                out.write(b)
                pos += b.size
            }
            fun beginObj(id: Int) {
                offsets.add(pos)
                writeAscii("$id 0 obj\n")
            }

            writeAscii("%PDF-1.4\n")
            // 1: Catalog, 2: Pages
            beginObj(1)
            writeAscii("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

            val pageObjIds = pageJpegs.indices.map { 3 + it * 3 }
            beginObj(2)
            writeAscii("<< /Type /Pages /Kids [${pageObjIds.joinToString(" ") { "$it 0 R" }}] /Count ${pageJpegs.size} >>\nendobj\n")

            pageJpegs.forEachIndexed { idx, jpeg ->
                val pageId = 3 + idx * 3
                val contentId = pageId + 1
                val imgId = pageId + 2

                beginObj(pageId)
                writeAscii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $width $height] /Resources << /XObject << /Im0 $imgId 0 R >> >> /Contents $contentId 0 R >>\nendobj\n")

                val streamCmd = "q\n$width 0 0 $height 0 0 cm\n/Im0 Do\nQ\n"
                beginObj(contentId)
                writeAscii("<< /Length ${streamCmd.length} >>\nstream\n$streamCmd\nendstream\nendobj\n")

                beginObj(imgId)
                writeAscii("<< /Type /XObject /Subtype /Image /Width $width /Height $height /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpeg.size} >>\nstream\n")
                out.write(jpeg)
                pos += jpeg.size
                writeAscii("\nendstream\nendobj\n")
            }

            val xrefStart = pos
            writeAscii("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
            offsets.forEach { off ->
                writeAscii(String.format("%010d 00000 n \n", off))
            }
            writeAscii("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
        }
    }

    fun exportSvgString(doc: StudioDocument, pageIndex: Int = 0): String {
        val page = doc.pages.getOrElse(pageIndex) { doc.pages.first() }
        val w = doc.widthPx
        val h = doc.heightPx
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8"?>""").append("\n")
        sb.append("""<svg xmlns="http://www.w3.org/2000/svg" width="$w" height="$h" viewBox="0 0 $w $h">""").append("\n")

        if (page.gradientEndColorHex != null) {
            sb.append("""  <defs><linearGradient id="bgGrad" x1="0%" y1="0%" x2="100%" y2="100%">""")
            sb.append("""<stop offset="0%" stop-color="${hexRgb(page.backgroundColorHex)}"/>""")
            sb.append("""<stop offset="100%" stop-color="${hexRgb(page.gradientEndColorHex)}"/>""")
            sb.append("""</linearGradient></defs>""").append("\n")
            sb.append("""  <rect width="$w" height="$h" fill="url(#bgGrad)"/>""").append("\n")
        } else if (Color.alpha(page.backgroundColorHex.toInt()) > 0) {
            sb.append("""  <rect width="$w" height="$h" fill="${hexRgb(page.backgroundColorHex)}"/>""").append("\n")
        }

        page.layers.filter { it.isVisible }.forEach { layer ->
            val lx = (layer.x * w).roundToInt()
            val ly = (layer.y * h).roundToInt()
            val lw = (layer.width * w).roundToInt().coerceAtLeast(1)
            val lh = (layer.height * h).roundToInt().coerceAtLeast(1)
            val cx = lx + lw / 2
            val cy = ly + lh / 2
            val transform = if (layer.rotation != 0f) """ transform="rotate(${layer.rotation} $cx $cy)"""" else ""

            when (layer) {
                is ShapeLayer -> {
                    val fill = hexRgb(layer.fillColorHex)
                    val stroke = if (layer.strokeWidthDp > 0f) """ stroke="${hexRgb(layer.strokeColorHex)}" stroke-width="${layer.strokeWidthDp * 2f}"""" else ""
                    when (layer.kind) {
                        ShapeKind.CIRCLE ->
                            sb.append("""  <ellipse cx="$cx" cy="$cy" rx="${lw / 2}" ry="${lh / 2}" fill="$fill" opacity="${layer.opacity}"$stroke$transform/>""").append("\n")
                        ShapeKind.ROUNDED_RECT, ShapeKind.PILL -> {
                            val rx = (min(lw, lh) * if (layer.kind == ShapeKind.PILL) 0.5f else layer.cornerRadiusRatio).roundToInt()
                            sb.append("""  <rect x="$lx" y="$ly" width="$lw" height="$lh" rx="$rx" fill="$fill" opacity="${layer.opacity}"$stroke$transform/>""").append("\n")
                        }
                        ShapeKind.TRIANGLE ->
                            sb.append("""  <polygon points="$cx,$ly ${lx + lw},${ly + lh} $lx,${ly + lh}" fill="$fill" opacity="${layer.opacity}"$stroke$transform/>""").append("\n")
                        else ->
                            sb.append("""  <rect x="$lx" y="$ly" width="$lw" height="$lh" fill="$fill" opacity="${layer.opacity}"$stroke$transform/>""").append("\n")
                    }
                }
                is VectorIconLayer -> {
                    val spec = VectorLibrary.find(layer.vectorId)
                    val sx = lw / 100f
                    val sy = lh / 100f
                    sb.append("""  <g transform="translate($lx $ly) scale($sx $sy)${if (layer.rotation != 0f) " rotate(${layer.rotation} 50 50)" else ""}" opacity="${layer.opacity}">""").append("\n")
                    sb.append("""    <path d="${spec.svgPathData}" fill="${hexRgb(layer.fillColorHex)}"/>""").append("\n")
                    sb.append("""  </g>""").append("\n")
                }
                is TextLayer -> {
                    val fontOpt = StudioFontOption.fromId(layer.fontId)
                    val anchor = when (layer.align) {
                        TextAlignOption.LEFT -> "start"
                        TextAlignOption.CENTER -> "middle"
                        TextAlignOption.RIGHT -> "end"
                    }
                    val tx = when (layer.align) {
                        TextAlignOption.LEFT -> lx
                        TextAlignOption.CENTER -> lx + lw / 2
                        TextAlignOption.RIGHT -> lx + lw
                    }
                    val escaped = layer.text
                        .replace("&", "&amp;")
                        .replace("<", "&lt;")
                        .replace(">", "&gt;")
                    val fSize = (layer.fontSizeSp * 1.45f).roundToInt()
                    sb.append("""  <text x="$tx" y="${ly + fSize}" text-anchor="$anchor" font-family="${fontOpt.cssName}" font-size="$fSize" fill="${hexRgb(layer.colorHex)}" opacity="${layer.opacity}"$transform>$escaped</text>""").append("\n")
                }
                is PathLayer -> {
                    if (layer.points.size >= 2) {
                        val d = layer.points.mapIndexed { idx, pt ->
                            val cmd = if (idx == 0) "M" else "L"
                            "$cmd${(pt.x * w).roundToInt()} ${(pt.y * h).roundToInt()}"
                        }.joinToString(" ")
                        sb.append("""  <path d="$d" fill="none" stroke="${hexRgb(layer.strokeColorHex)}" stroke-width="${layer.strokeWidthPx}" stroke-linecap="round" stroke-linejoin="round" opacity="${layer.opacity}"/>""").append("\n")
                    }
                }
                else -> Unit
            }
        }
        sb.append("</svg>")
        return sb.toString()
    }

    private fun hexRgb(argb: Long): String {
        val c = argb.toInt()
        return String.format("#%02X%02X%02X", Color.red(c), Color.green(c), Color.blue(c))
    }
}
