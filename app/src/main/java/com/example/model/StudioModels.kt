package com.example.model

import java.util.UUID

enum class ProjectType(val label: String, val shortLabel: String) {
    DESIGN("Graphic Design", "Design"),
    PHOTO("Photo Editor", "Photo"),
    VIDEO("Video Studio", "Video"),
    LOGO("Logo Maker", "Logo"),
    PRESENTATION("Presentation", "Slides"),
    COLLAGE("Photo Collage", "Collage")
}

enum class ShapeKind(val label: String) {
    RECTANGLE("Rectangle"),
    ROUNDED_RECT("Rounded"),
    CIRCLE("Circle"),
    TRIANGLE("Triangle"),
    STAR("Star"),
    PILL("Badge Pill"),
    LINE("Divider")
}

enum class TextAlignOption(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class PhotoFilterPreset(val label: String) {
    NONE("Original"),
    VIVID("Vivid"),
    NOIR("Noir B&W"),
    VINTAGE("Vintage"),
    COOL("Cool Tone"),
    WARM("Sunset"),
    HIGH_CONTRAST("Punch")
}

enum class MaskShape(val label: String) {
    NONE("Full"),
    CIRCLE("Circle"),
    ROUNDED("Rounded"),
    STAR("Star")
}

enum class ChartKind(val label: String) {
    BAR("Bar Chart"),
    DONUT("Donut Chart"),
    PROGRESS("Metric Ring")
}

enum class SlideTransition(val label: String) {
    NONE("None"),
    FADE("Fade"),
    SLIDE("Slide")
}

enum class VideoTransition(val label: String) {
    CUT("Cut"),
    CROSSFADE("Crossfade"),
    SLIDE_LEFT("Slide"),
    ZOOM("Zoom")
}

enum class ExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val isVideo: Boolean = false
) {
    PNG("PNG Image", "png", "image/png"),
    JPG("JPEG Image", "jpg", "image/jpeg"),
    WEBP("WebP Image", "webp", "image/webp"),
    SVG("SVG Vector", "svg", "image/svg+xml"),
    PDF("PDF Document", "pdf", "application/pdf"),
    MP4("MP4 Video", "mp4", "video/mp4", isVideo = true),
    WEBM("WebM Video", "webm", "video/webm", isVideo = true),
    GIF("Animated GIF", "gif", "image/gif", isVideo = true)
}

enum class LogoVariation(val label: String) {
    ORIGINAL("Full Color"),
    MONO_DARK("Mono Dark"),
    MONO_LIGHT("Mono Light"),
    ICON_ONLY("Icon Badge")
}

data class PhotoAdjustments(
    val brightness: Float = 0f,         // -100f..100f
    val contrast: Float = 1f,           // 0.3f..2.2f
    val saturation: Float = 1f,         // 0f..2.2f
    val warmth: Float = 0f,             // -50f..50f
    val filter: PhotoFilterPreset = PhotoFilterPreset.NONE,
    val maskShape: MaskShape = MaskShape.NONE,
    val removeBackground: Boolean = false,
    val bgRemovalTolerance: Float = 38f, // 10f..110f
    val cropLeft: Float = 0f,           // normalized 0..1
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f
)

data class ChartDataEntry(
    val label: String,
    val value: Float,
    val colorHex: Long
)

data class StrokePoint(
    val x: Float, // normalized to layer/canvas coordinates
    val y: Float
)

sealed interface DesignLayer {
    val id: String
    val name: String
    val x: Float           // normalized 0f..1f (center or top-left in canvas)
    val y: Float           // normalized 0f..1f
    val width: Float       // normalized 0f..1f
    val height: Float      // normalized 0f..1f
    val rotation: Float    // degrees
    val opacity: Float     // 0f..1f
    val isVisible: Boolean
    val isLocked: Boolean
    val groupId: String?

    fun withCommon(
        name: String = this.name,
        x: Float = this.x,
        y: Float = this.y,
        width: Float = this.width,
        height: Float = this.height,
        rotation: Float = this.rotation,
        opacity: Float = this.opacity,
        isVisible: Boolean = this.isVisible,
        isLocked: Boolean = this.isLocked,
        groupId: String? = this.groupId
    ): DesignLayer
}

data class TextLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Text",
    override val x: Float = 0.15f,
    override val y: Float = 0.4f,
    override val width: Float = 0.7f,
    override val height: Float = 0.18f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val isVisible: Boolean = true,
    override val isLocked: Boolean = false,
    override val groupId: String? = null,
    val text: String = "Creativo Studio",
    val fontId: String = "space_grotesk",
    val fontSizeSp: Float = 48f,
    val colorHex: Long = 0xFFFFFFFF,
    val isBold: Boolean = true,
    val isItalic: Boolean = false,
    val align: TextAlignOption = TextAlignOption.CENTER,
    val letterSpacing: Float = 0f
) : DesignLayer {
    override fun withCommon(
        name: String, x: Float, y: Float, width: Float, height: Float,
        rotation: Float, opacity: Float, isVisible: Boolean, isLocked: Boolean, groupId: String?
    ) = copy(
        name = name, x = x, y = y, width = width, height = height,
        rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId
    )
}

data class ShapeLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Shape",
    override val x: Float = 0.25f,
    override val y: Float = 0.25f,
    override val width: Float = 0.5f,
    override val height: Float = 0.35f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val isVisible: Boolean = true,
    override val isLocked: Boolean = false,
    override val groupId: String? = null,
    val kind: ShapeKind = ShapeKind.ROUNDED_RECT,
    val fillColorHex: Long = 0xFF6366F1,
    val strokeColorHex: Long = 0xFFFFFFFF,
    val strokeWidthDp: Float = 0f,
    val cornerRadiusRatio: Float = 0.18f
) : DesignLayer {
    override fun withCommon(
        name: String, x: Float, y: Float, width: Float, height: Float,
        rotation: Float, opacity: Float, isVisible: Boolean, isLocked: Boolean, groupId: String?
    ) = copy(
        name = name, x = x, y = y, width = width, height = height,
        rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId
    )
}

data class ImageLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Image",
    override val x: Float = 0.1f,
    override val y: Float = 0.1f,
    override val width: Float = 0.8f,
    override val height: Float = 0.6f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val isVisible: Boolean = true,
    override val isLocked: Boolean = false,
    override val groupId: String? = null,
    val imageUri: String? = null,           // local content:// or file:// path
    val bundledDrawableName: String? = null,// e.g. "img_template_poster_art"
    val adjustments: PhotoAdjustments = PhotoAdjustments()
) : DesignLayer {
    override fun withCommon(
        name: String, x: Float, y: Float, width: Float, height: Float,
        rotation: Float, opacity: Float, isVisible: Boolean, isLocked: Boolean, groupId: String?
    ) = copy(
        name = name, x = x, y = y, width = width, height = height,
        rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId
    )
}

data class VectorIconLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Vector Emblem",
    override val x: Float = 0.32f,
    override val y: Float = 0.22f,
    override val width: Float = 0.36f,
    override val height: Float = 0.36f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val isVisible: Boolean = true,
    override val isLocked: Boolean = false,
    override val groupId: String? = null,
    val vectorId: String = "pen_nib",
    val fillColorHex: Long = 0xFFFF6B4A,
    val strokeColorHex: Long = 0x00000000,
    val strokeWidth: Float = 0f
) : DesignLayer {
    override fun withCommon(
        name: String, x: Float, y: Float, width: Float, height: Float,
        rotation: Float, opacity: Float, isVisible: Boolean, isLocked: Boolean, groupId: String?
    ) = copy(
        name = name, x = x, y = y, width = width, height = height,
        rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId
    )
}

data class PathLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Brush Stroke",
    override val x: Float = 0f,
    override val y: Float = 0f,
    override val width: Float = 1f,
    override val height: Float = 1f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val isVisible: Boolean = true,
    override val isLocked: Boolean = false,
    override val groupId: String? = null,
    val points: List<StrokePoint> = emptyList(), // normalized 0..1 relative to canvas
    val strokeColorHex: Long = 0xFF22D3EE,
    val strokeWidthPx: Float = 10f
) : DesignLayer {
    override fun withCommon(
        name: String, x: Float, y: Float, width: Float, height: Float,
        rotation: Float, opacity: Float, isVisible: Boolean, isLocked: Boolean, groupId: String?
    ) = copy(
        name = name, x = x, y = y, width = width, height = height,
        rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId
    )
}

data class ChartLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Data Chart",
    override val x: Float = 0.1f,
    override val y: Float = 0.35f,
    override val width: Float = 0.8f,
    override val height: Float = 0.38f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val isVisible: Boolean = true,
    override val isLocked: Boolean = false,
    override val groupId: String? = null,
    val chartKind: ChartKind = ChartKind.BAR,
    val title: String = "Quarterly Growth",
    val entries: List<ChartDataEntry> = listOf(
        ChartDataEntry("Q1", 42f, 0xFF6366F1),
        ChartDataEntry("Q2", 68f, 0xFF22D3EE),
        ChartDataEntry("Q3", 84f, 0xFFFF6B4A),
        ChartDataEntry("Q4", 96f, 0xFF22C55E)
    ),
    val labelColorHex: Long = 0xFFF3F5FA
) : DesignLayer {
    override fun withCommon(
        name: String, x: Float, y: Float, width: Float, height: Float,
        rotation: Float, opacity: Float, isVisible: Boolean, isLocked: Boolean, groupId: String?
    ) = copy(
        name = name, x = x, y = y, width = width, height = height,
        rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId
    )
}

data class LayerGroup(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Group"
)

data class CanvasPage(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Page 1",
    val backgroundColorHex: Long = 0xFF151821,
    val gradientEndColorHex: Long? = null,
    val transition: SlideTransition = SlideTransition.FADE,
    val layers: List<DesignLayer> = emptyList(),
    val groups: List<LayerGroup> = emptyList()
)

data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startMs: Long,
    val durationMs: Long,
    val sourceUri: String? = null,
    val bundledDrawableName: String? = null,
    val backgroundColorHex: Long = 0xFF1E2333,
    val accentColorHex: Long = 0xFF6366F1,
    val overlayHeadline: String = "",
    val speed: Float = 1f,
    val transition: VideoTransition = VideoTransition.CROSSFADE,
    val filter: PhotoFilterPreset = PhotoFilterPreset.NONE
)

data class SubtitleItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val colorHex: Long = 0xFFFFFFFF,
    val bgColorHex: Long = 0xAA0E1015,
    val yNormalized: Float = 0.82f
)

data class AudioClip(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val sourceUri: String? = null,
    val startMs: Long = 0L,
    val durationMs: Long = 5000L,
    val volume: Float = 0.8f,
    val isMuted: Boolean = false
)

data class VideoTimeline(
    val clips: List<VideoClip> = emptyList(),
    val subtitles: List<SubtitleItem> = emptyList(),
    val audioClips: List<AudioClip> = emptyList(),
    val fps: Int = 24
) {
    val totalDurationMs: Long
        get() = maxOf(
            clips.maxOfOrNull { it.startMs + (it.durationMs / it.speed).toLong() } ?: 0L,
            subtitles.maxOfOrNull { it.endMs } ?: 0L,
            1000L
        )
}

data class StudioDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled Design",
    val projectType: ProjectType = ProjectType.DESIGN,
    val widthPx: Int = 1080,
    val heightPx: Int = 1080,
    val pages: List<CanvasPage> = listOf(CanvasPage()),
    val timeline: VideoTimeline = VideoTimeline(),
    val brandKitId: String? = null,
    val logoVariation: LogoVariation = LogoVariation.ORIGINAL,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class BrandKit(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Creativo Default",
    val tagline: String = "Design Without Limits",
    val primaryColorHex: Long = 0xFF6366F1,
    val secondaryColorHex: Long = 0xFFFF6B4A,
    val accentColorHex: Long = 0xFF22D3EE,
    val neutralColorHex: Long = 0xFF151821,
    val headingFontId: String = "space_grotesk",
    val bodyFontId: String = "plus_jakarta",
    val logoVectorId: String = "pen_nib",
    val guidelines: String = "Keep generous margins around the prism emblem. Pair Space Grotesk headlines with Plus Jakarta Sans body copy.",
    val updatedAt: Long = System.currentTimeMillis()
)

data class CanvasPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val widthPx: Int,
    val heightPx: Int,
    val projectType: ProjectType
)

enum class TemplateCategory(val label: String) {
    ALL("All"),
    SOCIAL("Social Media"),
    BUSINESS_CARD("Business Cards"),
    INVITATION("Invitations"),
    STICKER("Stickers"),
    POSTER("Posters"),
    CV("CV Templates"),
    INFOGRAPHIC("Infographics"),
    PRESENTATION("Presentations"),
    COLLAGE("Collages")
}

data class TemplateItem(
    val id: String,
    val title: String,
    val category: TemplateCategory,
    val previewAccentHex: Long,
    val previewBgHex: Long,
    val previewDrawable: String? = null,
    val builder: () -> StudioDocument
)
