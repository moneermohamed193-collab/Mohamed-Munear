package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import com.example.model.ExportFormat
import com.example.model.StudioDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

object VideoExportEngine {

    suspend fun exportVideoOrGif(
        context: Context,
        doc: StudioDocument,
        format: ExportFormat,
        outFile: File,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.Default) {
        runCatching {
            when (format) {
                ExportFormat.GIF -> exportAnimatedGif(context, doc, outFile, onProgress)
                ExportFormat.MP4 -> exportMediaMuxedVideo(
                    context = context,
                    doc = doc,
                    outFile = outFile,
                    mimeType = MediaFormat.MIMETYPE_VIDEO_AVC,
                    muxerFormat = MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4,
                    onProgress = onProgress
                )
                ExportFormat.WEBM -> exportMediaMuxedVideo(
                    context = context,
                    doc = doc,
                    outFile = outFile,
                    mimeType = MediaFormat.MIMETYPE_VIDEO_VP8,
                    muxerFormat = MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM,
                    onProgress = onProgress
                )
                else -> throw IllegalArgumentException("Unsupported video format: $format")
            }
        }
    }

    private suspend fun exportAnimatedGif(
        context: Context,
        doc: StudioDocument,
        outFile: File,
        onProgress: (Float) -> Unit
    ): File {
        val targetW = 480
        val targetH = ((doc.heightPx.toFloat() / doc.widthPx.coerceAtLeast(1)) * targetW)
            .roundToInt().coerceIn(180, 720)
        val fps = 10
        val totalMs = doc.timeline.totalDurationMs.coerceIn(1000L, 15000L)
        val frameCount = ((totalMs / 1000f) * fps).roundToInt().coerceAtLeast(4)
        val delayCs = (100 / fps).coerceAtLeast(4)

        FileOutputStream(outFile).use { fos ->
            val encoder = SimpleGifEncoder(targetW, targetH, delayCs, fos)
            encoder.writeHeader()

            val frameBmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(frameBmp)

            for (i in 0 until frameCount) {
                coroutineContext.ensureActive()
                val tMs = ((i.toFloat() / frameCount) * totalMs).toLong()
                if (doc.timeline.clips.isNotEmpty()) {
                    CanvasRenderer.drawVideoFrame(context, doc.timeline, tMs, canvas, targetW.toFloat(), targetH.toFloat())
                } else {
                    val pageIdx = (i / (frameCount / doc.pages.size.coerceAtLeast(1)).coerceAtLeast(1))
                        .coerceIn(0, doc.pages.lastIndex)
                    CanvasRenderer.drawPage(
                        context = context,
                        page = doc.pages[pageIdx],
                        canvas = canvas,
                        w = targetW.toFloat(),
                        h = targetH.toFloat(),
                        referenceWidth = doc.widthPx.toFloat()
                    )
                }
                encoder.addFrame(frameBmp)
                onProgress((i + 1).toFloat() / frameCount)
            }
            frameBmp.recycle()
            encoder.finish()
        }
        return outFile
    }

    private suspend fun exportMediaMuxedVideo(
        context: Context,
        doc: StudioDocument,
        outFile: File,
        mimeType: String,
        muxerFormat: Int,
        onProgress: (Float) -> Unit
    ): File {
        // Ensure dimensions are even (required by H.264 / VP8 codecs)
        val rawW = doc.widthPx.coerceIn(480, 1280)
        val rawH = doc.heightPx.coerceIn(360, 1280)
        val w = if (rawW % 2 == 0) rawW else rawW - 1
        val h = if (rawH % 2 == 0) rawH else rawH - 1
        val fps = 24
        val totalMs = if (doc.timeline.clips.isNotEmpty()) {
            doc.timeline.totalDurationMs.coerceIn(1000L, 30000L)
        } else {
            (doc.pages.size * 2500L).coerceIn(2000L, 30000L)
        }
        val frameCount = ((totalMs / 1000f) * fps).roundToInt().coerceAtLeast(12)

        val format = MediaFormat.createVideoFormat(mimeType, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 2_200_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val codec = MediaCodec.createEncoderByType(mimeType)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = codec.createInputSurface()
        codec.start()

        val muxer = MediaMuxer(outFile.absolutePath, muxerFormat)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) codec.signalEndOfInputStream()
            while (true) {
                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) break
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (muxerStarted) throw RuntimeException("Format changed twice")
                    trackIndex = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    muxerStarted = true
                } else if (outIdx >= 0) {
                    val encodedData = codec.getOutputBuffer(outIdx) ?: continue
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        bufferInfo.size = 0
                    }
                    if (bufferInfo.size != 0 && muxerStarted) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }

        try {
            val frameDurationUs = 1_000_000L / fps
            for (i in 0 until frameCount) {
                coroutineContext.ensureActive()
                val canvas = inputSurface.lockCanvas(null)
                try {
                    val tMs = ((i.toFloat() / frameCount) * totalMs).toLong()
                    if (doc.timeline.clips.isNotEmpty()) {
                        CanvasRenderer.drawVideoFrame(context, doc.timeline, tMs, canvas, w.toFloat(), h.toFloat())
                    } else {
                        val pageIdx = (i / (frameCount / doc.pages.size.coerceAtLeast(1)).coerceAtLeast(1))
                            .coerceIn(0, doc.pages.lastIndex)
                        CanvasRenderer.drawPage(
                            context = context,
                            page = doc.pages[pageIdx],
                            canvas = canvas,
                            w = w.toFloat(),
                            h = h.toFloat(),
                            referenceWidth = doc.widthPx.toFloat()
                        )
                    }
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }
                bufferInfo.presentationTimeUs = i * frameDurationUs
                drainEncoder(false)
                onProgress((i + 1).toFloat() / frameCount)
            }
            drainEncoder(true)
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
        return outFile
    }
}

/**
 * Pure Kotlin GIF89a + LZW encoder using a 6x6x6 (216-color) uniform global palette.
 * Produces valid animated GIFs completely offline with zero native dependencies.
 */
private class SimpleGifEncoder(
    private val width: Int,
    private val height: Int,
    private val delayCs: Int,
    private val out: OutputStream
) {
    private val paletteColors = ByteArray(256 * 3)

    init {
        var idx = 0
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    paletteColors[idx++] = (r * 51).toByte()
                    paletteColors[idx++] = (g * 51).toByte()
                    paletteColors[idx++] = (b * 51).toByte()
                }
            }
        }
    }

    fun writeHeader() {
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShort(width)
        writeShort(height)
        // Global color table flag (1), color res (7), sort (0), size of GCT (7 -> 256 colors)
        out.write(0xF7)
        out.write(0) // bg color index
        out.write(0) // aspect ratio
        out.write(paletteColors)

        // Netscape 2.0 infinite loop application extension
        out.write(0x21)
        out.write(0xFF)
        out.write(11)
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(3)
        out.write(1)
        writeShort(0) // loop forever
        out.write(0)
    }

    fun addFrame(bmp: Bitmap) {
        val pixels = IntArray(width * height)
        bmp.getPixels(pixels, 0, width, 0, 0, width, height)
        val indexed = ByteArray(pixels.size)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (((c ushr 16) and 0xFF) + 25) / 51
            val g = (((c ushr 8) and 0xFF) + 25) / 51
            val b = ((c and 0xFF) + 25) / 51
            indexed[i] = (r.coerceIn(0, 5) * 36 + g.coerceIn(0, 5) * 6 + b.coerceIn(0, 5)).toByte()
        }

        // Graphic Control Extension
        out.write(0x21)
        out.write(0xF9)
        out.write(4)
        out.write(0x04) // disposal: do not dispose
        writeShort(delayCs)
        out.write(0)
        out.write(0)

        // Image Descriptor
        out.write(0x2C)
        writeShort(0)
        writeShort(0)
        writeShort(width)
        writeShort(height)
        out.write(0) // no local color table

        writeLzwData(indexed)
    }

    fun finish() {
        out.write(0x3B) // GIF Trailer
        out.flush()
    }

    private fun writeLzwData(pixels: ByteArray) {
        val minCodeSize = 8
        out.write(minCodeSize)

        val clearCode = 1 shl minCodeSize
        val eofCode = clearCode + 1
        var nextCode = eofCode + 1
        var codeSize = minCodeSize + 1
        var maxCode = (1 shl codeSize)

        val bitBuffer = LzwBitPacker()
        bitBuffer.writeBits(clearCode, codeSize)

        val dict = HashMap<Int, Int>(4096)
        var prefix = pixels[0].toInt() and 0xFF

        for (i in 1 until pixels.size) {
            val k = pixels[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            val found = dict[key]
            if (found != null) {
                prefix = found
            } else {
                bitBuffer.writeBits(prefix, codeSize)
                if (nextCode < 4096) {
                    dict[key] = nextCode++
                    if (nextCode > maxCode && codeSize < 12) {
                        codeSize++
                        maxCode = 1 shl codeSize
                    }
                } else {
                    bitBuffer.writeBits(clearCode, codeSize)
                    dict.clear()
                    nextCode = eofCode + 1
                    codeSize = minCodeSize + 1
                    maxCode = 1 shl codeSize
                }
                prefix = k
            }
        }

        bitBuffer.writeBits(prefix, codeSize)
        bitBuffer.writeBits(eofCode, codeSize)
        val encoded = bitBuffer.toByteArray()

        var pos = 0
        while (pos < encoded.size) {
            val chunk = minOf(255, encoded.size - pos)
            out.write(chunk)
            out.write(encoded, pos, chunk)
            pos += chunk
        }
        out.write(0) // Block terminator
    }

    private fun writeShort(v: Int) {
        out.write(v and 0xFF)
        out.write((v ushr 8) and 0xFF)
    }
}

private class LzwBitPacker {
    private val bytes = ByteArrayOutputStream()
    private var curAcc = 0
    private var curBits = 0

    fun writeBits(code: Int, bits: Int) {
        curAcc = curAcc or (code shl curBits)
        curBits += bits
        while (curBits >= 8) {
            bytes.write(curAcc and 0xFF)
            curAcc = curAcc ushr 8
            curBits -= 8
        }
    }

    fun toByteArray(): ByteArray {
        if (curBits > 0) {
            bytes.write(curAcc and 0xFF)
        }
        return bytes.toByteArray()
    }
}
