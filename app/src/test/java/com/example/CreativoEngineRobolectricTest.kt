package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.BuiltInLibrary
import com.example.data.StudioDatabase
import com.example.data.StudioRepository
import com.example.engine.CanvasRenderer
import com.example.engine.PhotoProcessor
import com.example.engine.VideoExportEngine
import com.example.model.*
import com.example.ui.StudioApp
import com.example.ui.theme.CreativoStudioTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CreativoEngineRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name matches Creativo Studio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Creativo Studio", context.getString(R.string.app_name))
    }

    @Test
    fun `document json codec roundtrip preserves layers and timeline`() {
        val original = BuiltInLibrary.createNewVideoProject("Test Motion").copy(
            pages = listOf(
                CanvasPage(
                    name = "Main",
                    backgroundColorHex = 0xFF151821,
                    layers = listOf(
                        TextLayer(text = "Hello Rust & Kotlin", fontId = "bebas", fontSizeSp = 52f),
                        ShapeLayer(kind = ShapeKind.STAR, fillColorHex = 0xFFFF6B4A),
                        VectorIconLayer(vectorId = "prism", fillColorHex = 0xFF22D3EE),
                        ChartLayer(chartKind = ChartKind.DONUT, title = "Metrics"),
                        PathLayer(points = listOf(StrokePoint(0.1f, 0.1f), StrokePoint(0.8f, 0.8f)))
                    )
                )
            )
        )

        val json = DocumentJsonCodec.toJson(original)
        val decoded = DocumentJsonCodec.fromJson(json)

        assertEquals(original.id, decoded.id)
        assertEquals(original.title, decoded.title)
        assertEquals(original.projectType, decoded.projectType)
        assertEquals(5, decoded.pages.first().layers.size)
        assertEquals(original.timeline.clips.size, decoded.timeline.clips.size)
        assertEquals(original.timeline.subtitles.size, decoded.timeline.subtitles.size)
    }

    @Test
    fun `photo processor removes uniform background and preserves subject`() {
        val w = 64
        val h = 64
        val pixels = IntArray(w * h) { Color.WHITE }
        for (y in 20..44) {
            for (x in 20..44) {
                pixels[y * w + x] = Color.rgb(220, 40, 40)
            }
        }
        val bmp = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)

        val processed = PhotoProcessor.removeBackdropPixels(bmp, tolerance = 40f)
        // Corner should become transparent
        assertEquals(0, Color.alpha(processed.getPixel(0, 0)))
        // Center subject pixel should remain opaque
        assertEquals(255, Color.alpha(processed.getPixel(32, 32)))
        bmp.recycle()
        processed.recycle()
    }

    @Test
    fun `canvas renderer exports valid PNG SVG and multi-page PDF`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val deckDoc = BuiltInLibrary.templates
            .first { it.category == TemplateCategory.PRESENTATION }
            .builder()

        val outDir = File(context.cacheDir, "test_exports").apply { mkdirs() }
        val pngFile = CanvasRenderer.exportImageFile(
            context, deckDoc, 0, ExportFormat.PNG, File(outDir, "slide.png"), scale = 0.5f
        )
        assertTrue(pngFile.exists() && pngFile.length() > 100)

        val pdfFile = CanvasRenderer.exportPdfFile(context, deckDoc, File(outDir, "deck.pdf"))
        assertTrue(pdfFile.exists() && pdfFile.length() > 200)
        val pdfHeader = String(pdfFile.readBytes(), 0, 5, Charsets.US_ASCII)
        assertEquals("%PDF-", pdfHeader)

        val logoDoc = BuiltInLibrary.createNewLogoProject("Atelier")
        val svg = CanvasRenderer.exportSvgString(logoDoc)
        assertTrue(svg.startsWith("<?xml"))
        assertTrue(svg.contains("<svg"))
        assertTrue(svg.contains("<path"))
    }

    @Test
    fun `video export engine creates valid GIF89a animation`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val videoDoc = BuiltInLibrary.createNewVideoProject("GIF Reel").let { doc ->
            doc.copy(timeline = doc.timeline.copy(clips = doc.timeline.clips.take(1)))
        }
        val gifFile = File(context.cacheDir, "test_reel.gif")
        val result = VideoExportEngine.exportVideoOrGif(
            context, videoDoc, ExportFormat.GIF, gifFile
        ) { _ -> }

        assertTrue(result.isSuccess)
        val bytes = gifFile.readBytes()
        assertTrue(bytes.size > 500)
        val header = String(bytes, 0, 6, Charsets.US_ASCII)
        assertEquals("GIF89a", header)
        assertEquals(0x3B.toByte(), bytes.last())
    }

    @Test
    fun `room repository saves duplicates and recovers projects offline`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, StudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = StudioRepository(context, db.studioDao())
        repo.ensureSeeded()

        val doc = BuiltInLibrary.createNewLogoProject("Nova Mark")
        repo.saveDocument(doc)
        val loaded = repo.loadDocument(doc.id)
        assertNotNull(loaded)
        assertEquals("Nova Mark", loaded?.title)

        val dup = repo.duplicateProject(doc.id)
        assertNotNull(dup)
        assertNotEquals(doc.id, dup?.id)
        assertTrue(dup!!.title.contains("Copy"))

        db.close()
    }

    @Test
    fun `compose ui supports bilingual toggle and launches quick tools and editor`() {
        composeRule.setContent {
            StudioApp()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("new_project_button").assertIsDisplayed()
        composeRule.onNodeWithTag("language_toggle_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_lazy_column").performScrollToNode(hasTestTag("mode_graphic_design"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mode_graphic_design").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_design_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_export_button").assertIsDisplayed()
    }
}
