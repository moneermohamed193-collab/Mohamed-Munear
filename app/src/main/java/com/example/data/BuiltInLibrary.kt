package com.example.data

import com.example.model.*
import java.util.UUID

object BuiltInLibrary {

    val canvasPresets = listOf(
        CanvasPreset("ig_post", "Square Post", "1080 × 1080 px", 1080, 1080, ProjectType.DESIGN),
        CanvasPreset("ig_story", "Vertical Story", "1080 × 1920 px", 1080, 1920, ProjectType.DESIGN),
        CanvasPreset("poster_a4", "Print Poster", "1240 × 1754 px", 1240, 1754, ProjectType.DESIGN),
        CanvasPreset("biz_card", "Business Card", "1050 × 600 px", 1050, 600, ProjectType.DESIGN),
        CanvasPreset("slides_16_9", "Presentation 16:9", "1920 × 1080 px", 1920, 1080, ProjectType.PRESENTATION),
        CanvasPreset("logo_sq", "Logo Mark", "1024 × 1024 px", 1024, 1024, ProjectType.LOGO),
        CanvasPreset("photo_4_5", "Photo Studio", "1080 × 1350 px", 1080, 1350, ProjectType.PHOTO),
        CanvasPreset("video_hd", "Video 720p", "1280 × 720 px", 1280, 720, ProjectType.VIDEO),
        CanvasPreset("collage_sq", "Collage Grid", "1080 × 1080 px", 1080, 1080, ProjectType.COLLAGE)
    )

    val studioBackgrounds: List<Pair<String, Pair<Long, Long?>>> = listOf(
        "Obsidian" to (0xFF151821L to null),
        "Midnight Indigo" to (0xFF1E1B4BL to 0xFF0F172AL),
        "Coral Sunset" to (0xFFFF6B4AL to 0xFF9333EAL),
        "Cyan Aurora" to (0xFF0E7490L to 0xFF312E81L),
        "Paper Cream" to (0xFFF8F5EE to null),
        "Pure White" to (0xFFFFFFFFL to null),
        "Emerald Slate" to (0xFF064E3BL to 0xFF0F172AL),
        "Gold Noir" to (0xFF18181BL to 0xFF422006L)
    )

    val colorSwatches = listOf(
        0xFFFFFFFF, 0xFF0F1219, 0xFF6366F1, 0xFFFF6B4A,
        0xFF22D3EE, 0xFF22C55E, 0xFFF59E0B, 0xFFEC4899,
        0xFFA855F7, 0xFF14B8A6, 0xFFF8F5EE, 0xFF94A3B8
    )

    val stickerPresets = listOf(
        Triple("NEW DROP", 0xFFFF6B4A, 0xFFFFFFFF),
        Triple("100% OFFLINE", 0xFF22C55E, 0xFF091A10),
        Triple("LIMITED", 0xFF6366F1, 0xFFFFFFFF),
        Triple("STUDIO PRO", 0xFF22D3EE, 0xFF082026),
        Triple("HANDCRAFTED", 0xFFF59E0B, 0xFF1A1205)
    )

    val templates: List<TemplateItem> = listOf(
        TemplateItem(
            id = "tpl_social_launch",
            title = "3D Editorial Launch",
            category = TemplateCategory.SOCIAL,
            previewAccentHex = 0xFFFF6B4A,
            previewBgHex = 0xFF1E1B4B,
            previewDrawable = "img_template_social_art"
        ) {
            StudioDocument(
                title = "Product Launch Post",
                projectType = ProjectType.DESIGN,
                widthPx = 1080,
                heightPx = 1080,
                pages = listOf(
                    CanvasPage(
                        name = "Post",
                        backgroundColorHex = 0xFF191528,
                        gradientEndColorHex = 0xFF2B1B3D,
                        layers = listOf(
                            ImageLayer(
                                name = "Hero Art",
                                x = 0.08f, y = 0.08f, width = 0.84f, height = 0.56f,
                                bundledDrawableName = "img_template_social_art",
                                adjustments = PhotoAdjustments(maskShape = MaskShape.ROUNDED)
                            ),
                            ShapeLayer(
                                name = "Accent Pill",
                                kind = ShapeKind.PILL,
                                x = 0.28f, y = 0.67f, width = 0.44f, height = 0.07f,
                                fillColorHex = 0xFFFF6B4A
                            ),
                            TextLayer(
                                name = "Badge Text",
                                text = "NEW COLLECTION",
                                fontId = "jetbrains_mono",
                                fontSizeSp = 22f,
                                colorHex = 0xFFFFFFFF,
                                x = 0.22f, y = 0.68f, width = 0.56f, height = 0.06f
                            ),
                            TextLayer(
                                name = "Headline",
                                text = "Sculpted Form",
                                fontId = "playfair",
                                fontSizeSp = 66f,
                                colorHex = 0xFFF8F5EE,
                                x = 0.08f, y = 0.76f, width = 0.84f, height = 0.14f
                            )
                        )
                    )
                )
            )
        },
        TemplateItem(
            id = "tpl_poster_bauhaus",
            title = "Swiss Bauhaus Exhibition",
            category = TemplateCategory.POSTER,
            previewAccentHex = 0xFFE05A36,
            previewBgHex = 0xFFF5EFE6,
            previewDrawable = "img_template_poster_art"
        ) {
            StudioDocument(
                title = "Bauhaus Design Poster",
                projectType = ProjectType.DESIGN,
                widthPx = 1080,
                heightPx = 1520,
                pages = listOf(
                    CanvasPage(
                        name = "Poster",
                        backgroundColorHex = 0xFFF4EFE6,
                        layers = listOf(
                            ImageLayer(
                                name = "Bauhaus Print",
                                x = 0.07f, y = 0.06f, width = 0.86f, height = 0.52f,
                                bundledDrawableName = "img_template_poster_art",
                                adjustments = PhotoAdjustments(maskShape = MaskShape.ROUNDED)
                            ),
                            TextLayer(
                                name = "Title",
                                text = "FORM & COLOR",
                                fontId = "bebas",
                                fontSizeSp = 84f,
                                colorHex = 0xFF14171F,
                                x = 0.07f, y = 0.61f, width = 0.86f, height = 0.13f,
                                align = TextAlignOption.LEFT
                            ),
                            ShapeLayer(
                                name = "Divider",
                                kind = ShapeKind.LINE,
                                x = 0.07f, y = 0.74f, width = 0.86f, height = 0.015f,
                                fillColorHex = 0xFF14171F
                            ),
                            TextLayer(
                                name = "Details",
                                text = "ANNUAL DESIGN SYMPOSIUM • STUDIO HALL 04 • ENTRY FREE",
                                fontId = "jetbrains_mono",
                                fontSizeSp = 24f,
                                colorHex = 0xFF334155,
                                x = 0.07f, y = 0.78f, width = 0.86f, height = 0.12f,
                                align = TextAlignOption.LEFT,
                                isBold = false
                            )
                        )
                    )
                )
            )
        },
        TemplateItem(
            id = "tpl_business_card",
            title = "Studio Architect Card",
            category = TemplateCategory.BUSINESS_CARD,
            previewAccentHex = 0xFF22D3EE,
            previewBgHex = 0xFF111318
        ) {
            StudioDocument(
                title = "Minimal Business Card",
                projectType = ProjectType.DESIGN,
                widthPx = 1050,
                heightPx = 600,
                pages = listOf(
                    CanvasPage(
                        name = "Front",
                        backgroundColorHex = 0xFF111318,
                        gradientEndColorHex = 0xFF1E2433,
                        layers = listOf(
                            VectorIconLayer(
                                name = "Brand Mark",
                                vectorId = "prism",
                                fillColorHex = 0xFF22D3EE,
                                x = 0.08f, y = 0.18f, width = 0.18f, height = 0.28f
                            ),
                            TextLayer(
                                name = "Person Name",
                                text = "ELENA VANCE",
                                fontId = "space_grotesk",
                                fontSizeSp = 46f,
                                colorHex = 0xFFFFFFFF,
                                x = 0.08f, y = 0.54f, width = 0.58f, height = 0.16f,
                                align = TextAlignOption.LEFT
                            ),
                            TextLayer(
                                name = "Role",
                                text = "CREATIVE DIRECTOR • STUDIO VANCE",
                                fontId = "jetbrains_mono",
                                fontSizeSp = 20f,
                                colorHex = 0xFF22D3EE,
                                x = 0.08f, y = 0.71f, width = 0.72f, height = 0.12f,
                                align = TextAlignOption.LEFT,
                                isBold = false
                            )
                        )
                    ),
                    CanvasPage(
                        name = "Back",
                        backgroundColorHex = 0xFF22D3EE,
                        layers = listOf(
                            VectorIconLayer(
                                name = "Center Emblem",
                                vectorId = "prism",
                                fillColorHex = 0xFF111318,
                                x = 0.40f, y = 0.25f, width = 0.20f, height = 0.35f
                            ),
                            TextLayer(
                                name = "Tagline",
                                text = "CRAFTED PRECISION",
                                fontId = "bebas",
                                fontSizeSp = 36f,
                                colorHex = 0xFF111318,
                                x = 0.2f, y = 0.65f, width = 0.6f, height = 0.15f
                            )
                        )
                    )
                )
            )
        },
        TemplateItem(
            id = "tpl_invitation",
            title = "Gilded Evening Invite",
            category = TemplateCategory.INVITATION,
            previewAccentHex = 0xFFF59E0B,
            previewBgHex = 0xFF1A1614
        ) {
            StudioDocument(
                title = "Evening Gala Invitation",
                projectType = ProjectType.DESIGN,
                widthPx = 1080,
                heightPx = 1440,
                pages = listOf(
                    CanvasPage(
                        name = "Invitation",
                        backgroundColorHex = 0xFF181412,
                        gradientEndColorHex = 0xFF2A2019,
                        layers = listOf(
                            ShapeLayer(
                                name = "Gold Frame",
                                kind = ShapeKind.RECTANGLE,
                                x = 0.07f, y = 0.06f, width = 0.86f, height = 0.88f,
                                fillColorHex = 0x00000000,
                                strokeColorHex = 0xFFF59E0B,
                                strokeWidthDp = 4f
                            ),
                            VectorIconLayer(
                                name = "Crest",
                                vectorId = "crown",
                                fillColorHex = 0xFFF59E0B,
                                x = 0.41f, y = 0.14f, width = 0.18f, height = 0.13f
                            ),
                            TextLayer(
                                name = "Header",
                                text = "YOU ARE INVITED",
                                fontId = "jetbrains_mono",
                                fontSizeSp = 24f,
                                colorHex = 0xFFF59E0B,
                                x = 0.15f, y = 0.32f, width = 0.70f, height = 0.08f
                            ),
                            TextLayer(
                                name = "Event Title",
                                text = "Autumn Design Gala",
                                fontId = "playfair",
                                fontSizeSp = 64f,
                                colorHex = 0xFFFDF8F0,
                                x = 0.12f, y = 0.42f, width = 0.76f, height = 0.18f
                            ),
                            TextLayer(
                                name = "Time Place",
                                text = "SATURDAY • 19:30 • ATELIER PAVILION",
                                fontId = "plus_jakarta",
                                fontSizeSp = 24f,
                                colorHex = 0xFFD6C7B2,
                                x = 0.14f, y = 0.68f, width = 0.72f, height = 0.10f,
                                isBold = false
                            )
                        )
                    )
                )
            )
        },
        TemplateItem(
            id = "tpl_sticker",
            title = "Retro Badge Sticker",
            category = TemplateCategory.STICKER,
            previewAccentHex = 0xFF22C55E,
            previewBgHex = 0xFF0F172A
        ) {
            StudioDocument(
                title = "Die-Cut Studio Sticker",
                projectType = ProjectType.LOGO,
                widthPx = 1024,
                heightPx = 1024,
                pages = listOf(
                    CanvasPage(
                        name = "Sticker",
                        backgroundColorHex = 0x00000000,
                        layers = listOf(
                            ShapeLayer(
                                name = "Outer Circle",
                                kind = ShapeKind.CIRCLE,
                                x = 0.12f, y = 0.12f, width = 0.76f, height = 0.76f,
                                fillColorHex = 0xFF6366F1,
                                strokeColorHex = 0xFFFFFFFF,
                                strokeWidthDp = 12f
                            ),
                            VectorIconLayer(
                                name = "Bolt Icon",
                                vectorId = "bolt",
                                fillColorHex = 0xFFF59E0B,
                                x = 0.36f, y = 0.22f, width = 0.28f, height = 0.28f
                            ),
                            TextLayer(
                                name = "Sticker Label",
                                text = "MADE OFFLINE",
                                fontId = "bebas",
                                fontSizeSp = 58f,
                                colorHex = 0xFFFFFFFF,
                                x = 0.18f, y = 0.56f, width = 0.64f, height = 0.16f
                            )
                        )
                    )
                )
            )
        },
        TemplateItem(
            id = "tpl_cv_resume",
            title = "Modern Editorial CV",
            category = TemplateCategory.CV,
            previewAccentHex = 0xFF6366F1,
            previewBgHex = 0xFFFFFFFF
        ) {
            StudioDocument(
                title = "Creative Resume CV",
                projectType = ProjectType.DESIGN,
                widthPx = 1080,
                heightPx = 1520,
                pages = listOf(
                    CanvasPage(
                        name = "Page 1",
                        backgroundColorHex = 0xFFF9FAFB,
                        layers = listOf(
                            ShapeLayer(
                                name = "Header Block",
                                kind = ShapeKind.RECTANGLE,
                                x = 0f, y = 0f, width = 1f, height = 0.24f,
                                fillColorHex = 0xFF111827
                            ),
                            TextLayer(
                                name = "Candidate Name",
                                text = "MARCUS CHEN",
                                fontId = "space_grotesk",
                                fontSizeSp = 58f,
                                colorHex = 0xFFFFFFFF,
                                x = 0.08f, y = 0.06f, width = 0.84f, height = 0.09f,
                                align = TextAlignOption.LEFT
                            ),
                            TextLayer(
                                name = "Subtitle",
                                text = "SENIOR PRODUCT DESIGNER & SYSTEMS ENGINEER",
                                fontId = "jetbrains_mono",
                                fontSizeSp = 22f,
                                colorHex = 0xFF22D3EE,
                                x = 0.08f, y = 0.15f, width = 0.84f, height = 0.05f,
                                align = TextAlignOption.LEFT
                            ),
                            TextLayer(
                                name = "Section Experience",
                                text = "EXPERIENCE",
                                fontId = "bebas",
                                fontSizeSp = 38f,
                                colorHex = 0xFF6366F1,
                                x = 0.08f, y = 0.30f, width = 0.84f, height = 0.06f,
                                align = TextAlignOption.LEFT
                            ),
                            TextLayer(
                                name = "Body Copy",
                                text = "Lead Designer at Atelier Digital (2022–2026)\nArchitected cross-platform vector and media tools used by 120k creators.",
                                fontId = "plus_jakarta",
                                fontSizeSp = 26f,
                                colorHex = 0xFF1F2937,
                                x = 0.08f, y = 0.37f, width = 0.84f, height = 0.20f,
                                align = TextAlignOption.LEFT,
                                isBold = false
                            )
                        )
                    )
                )
            )
        },
        TemplateItem(
            id = "tpl_infographic",
            title = "Data Growth Infographic",
            category = TemplateCategory.INFOGRAPHIC,
            previewAccentHex = 0xFF22D3EE,
            previewBgHex = 0xFF0F172A
        ) {
            StudioDocument(
                title = "Annual Growth Infographic",
                projectType = ProjectType.DESIGN,
                widthPx = 1080,
                heightPx = 1600,
                pages = listOf(
                    CanvasPage(
                        name = "Infographic",
                        backgroundColorHex = 0xFF0F172A,
                        gradientEndColorHex = 0xFF1E1B4B,
                        layers = listOf(
                            TextLayer(
                                name = "Headline",
                                text = "2026 STUDIO IMPACT",
                                fontId = "bebas",
                                fontSizeSp = 66f,
                                colorHex = 0xFFFFFFFF,
                                x = 0.08f, y = 0.06f, width = 0.84f, height = 0.09f
                            ),
                            ChartLayer(
                                name = "Quarterly Bar Chart",
                                chartKind = ChartKind.BAR,
                                title = "Quarterly Output Index",
                                x = 0.08f, y = 0.20f, width = 0.84f, height = 0.34f
                            ),
                            ChartLayer(
                                name = "Channel Split",
                                chartKind = ChartKind.DONUT,
                                title = "Media Format Split",
                                entries = listOf(
                                    ChartDataEntry("Print", 35f, 0xFF6366F1),
                                    ChartDataEntry("Social", 45f, 0xFFFF6B4A),
                                    ChartDataEntry("Video", 20f, 0xFF22D3EE)
                                ),
                                x = 0.08f, y = 0.58f, width = 0.84f, height = 0.32f
                            )
                        )
                    )
                )
            )
        },
        TemplateItem(
            id = "tpl_presentation",
            title = "Startup Pitch Deck (3 Slides)",
            category = TemplateCategory.PRESENTATION,
            previewAccentHex = 0xFF6366F1,
            previewBgHex = 0xFF111827
        ) {
            StudioDocument(
                title = "Studio Pitch Deck",
                projectType = ProjectType.PRESENTATION,
                widthPx = 1920,
                heightPx = 1080,
                pages = listOf(
                    CanvasPage(
                        name = "Slide 1 — Cover",
                        backgroundColorHex = 0xFF0E1015,
                        gradientEndColorHex = 0xFF1E1B4B,
                        transition = SlideTransition.FADE,
                        layers = listOf(
                            VectorIconLayer(
                                name = "Logo",
                                vectorId = "prism",
                                fillColorHex = 0xFF22D3EE,
                                x = 0.08f, y = 0.16f, width = 0.12f, height = 0.20f
                            ),
                            TextLayer(
                                name = "Title",
                                text = "CREATIVO PITCH DECK",
                                fontId = "space_grotesk",
                                fontSizeSp = 62f,
                                colorHex = 0xFFFFFFFF,
                                x = 0.08f, y = 0.42f, width = 0.84f, height = 0.18f,
                                align = TextAlignOption.LEFT
                            ),
                            TextLayer(
                                name = "Sub",
                                text = "Offline-First Creative Tooling • 2026 Roadmap",
                                fontId = "plus_jakarta",
                                fontSizeSp = 28f,
                                colorHex = 0xFFA5B4FC,
                                x = 0.08f, y = 0.62f, width = 0.80f, height = 0.12f,
                                align = TextAlignOption.LEFT,
                                isBold = false
                            )
                        )
                    ),
                    CanvasPage(
                        name = "Slide 2 — Traction",
                        backgroundColorHex = 0xFF131722,
                        transition = SlideTransition.SLIDE,
                        layers = listOf(
                            TextLayer(
                                name = "Slide Title",
                                text = "REVENUE & ADOPTION",
                                fontId = "bebas",
                                fontSizeSp = 52f,
                                colorHex = 0xFFFFFFFF,
                                x = 0.07f, y = 0.08f, width = 0.86f, height = 0.12f,
                                align = TextAlignOption.LEFT
                            ),
                            ChartLayer(
                                name = "Growth Chart",
                                chartKind = ChartKind.BAR,
                                title = "Active Offline Creators (k)",
                                x = 0.08f, y = 0.24f, width = 0.84f, height = 0.62f
                            )
                        )
                    ),
                    CanvasPage(
                        name = "Slide 3 — Vision",
                        backgroundColorHex = 0xFF1E1B4B,
                        gradientEndColorHex = 0xFF31102F,
                        transition = SlideTransition.FADE,
                        layers = listOf(
                            TextLayer(
                                name = "Closing",
                                text = "BUILT FOR SPEED & PRIVACY",
                                fontId = "playfair",
                                fontSizeSp = 58f,
                                colorHex = 0xFFFFFFFF,
                                x = 0.10f, y = 0.36f, width = 0.80f, height = 0.24f
                            )
                        )
                    )
                )
            )
        },
        TemplateItem(
            id = "tpl_collage",
            title = "3-Frame Editorial Collage",
            category = TemplateCategory.COLLAGE,
            previewAccentHex = 0xFFEC4899,
            previewBgHex = 0xFF18181B
        ) {
            StudioDocument(
                title = "Studio Photo Collage",
                projectType = ProjectType.COLLAGE,
                widthPx = 1080,
                heightPx = 1080,
                pages = listOf(
                    CanvasPage(
                        name = "Collage",
                        backgroundColorHex = 0xFF18181B,
                        layers = listOf(
                            ImageLayer(
                                name = "Frame Left",
                                x = 0.05f, y = 0.05f, width = 0.44f, height = 0.62f,
                                bundledDrawableName = "img_template_poster_art",
                                adjustments = PhotoAdjustments(maskShape = MaskShape.ROUNDED)
                            ),
                            ImageLayer(
                                name = "Frame Right",
                                x = 0.51f, y = 0.05f, width = 0.44f, height = 0.62f,
                                bundledDrawableName = "img_template_social_art",
                                adjustments = PhotoAdjustments(maskShape = MaskShape.ROUNDED)
                            ),
                            ShapeLayer(
                                name = "Caption Strip",
                                kind = ShapeKind.ROUNDED_RECT,
                                x = 0.05f, y = 0.71f, width = 0.90f, height = 0.23f,
                                fillColorHex = 0xFF27272A
                            ),
                            TextLayer(
                                name = "Collage Title",
                                text = "SUMMER MOODBOARD",
                                fontId = "space_grotesk",
                                fontSizeSp = 44f,
                                colorHex = 0xFFFFFFFF,
                                x = 0.10f, y = 0.76f, width = 0.80f, height = 0.12f
                            )
                        )
                    )
                )
            )
        }
    )

    fun createNewVideoProject(title: String = "Motion Reel"): StudioDocument {
        return StudioDocument(
            id = UUID.randomUUID().toString(),
            title = title,
            projectType = ProjectType.VIDEO,
            widthPx = 1280,
            heightPx = 720,
            pages = listOf(CanvasPage(name = "Video Frame", backgroundColorHex = 0xFF0E1015)),
            timeline = VideoTimeline(
                clips = listOf(
                    VideoClip(
                        title = "Intro Art",
                        startMs = 0L,
                        durationMs = 2500L,
                        bundledDrawableName = "img_studio_hero",
                        backgroundColorHex = 0xFF0E1015,
                        accentColorHex = 0xFF6366F1,
                        overlayHeadline = "CREATIVO STUDIO",
                        transition = VideoTransition.CROSSFADE
                    ),
                    VideoClip(
                        title = "Editorial Frame",
                        startMs = 2500L,
                        durationMs = 2500L,
                        bundledDrawableName = "img_template_social_art",
                        backgroundColorHex = 0xFF1F1633,
                        accentColorHex = 0xFFFF6B4A,
                        overlayHeadline = "OFFLINE MOTION",
                        transition = VideoTransition.SLIDE_LEFT
                    ),
                    VideoClip(
                        title = "Bauhaus Finale",
                        startMs = 5000L,
                        durationMs = 2500L,
                        bundledDrawableName = "img_template_poster_art",
                        backgroundColorHex = 0xFF181C26,
                        accentColorHex = 0xFF22D3EE,
                        overlayHeadline = "EXPORT IN MP4 & GIF",
                        transition = VideoTransition.ZOOM
                    )
                ),
                subtitles = listOf(
                    SubtitleItem(
                        text = "Built 100% Offline • Multi-track Studio",
                        startMs = 400L,
                        endMs = 3400L
                    ),
                    SubtitleItem(
                        text = "Transitions, Speed & Subtitles Ready",
                        startMs = 3800L,
                        endMs = 7000L
                    )
                ),
                audioClips = listOf(
                    AudioClip(
                        title = "Ambient Studio Bed",
                        startMs = 0L,
                        durationMs = 7500L,
                        volume = 0.75f
                    )
                ),
                fps = 24
            )
        )
    }

    fun createNewLogoProject(title: String = "Brand Mark", brandKit: BrandKit? = null): StudioDocument {
        val primary = brandKit?.primaryColorHex ?: 0xFFFF6B4A
        val secondary = brandKit?.secondaryColorHex ?: 0xFF6366F1
        val font = brandKit?.headingFontId ?: "space_grotesk"
        val vectorId = brandKit?.logoVectorId ?: "pen_nib"
        val brandName = brandKit?.name?.uppercase() ?: "CREATIVO"
        val tagline = brandKit?.tagline?.uppercase() ?: "DESIGN STUDIO"

        return StudioDocument(
            id = UUID.randomUUID().toString(),
            title = title,
            projectType = ProjectType.LOGO,
            widthPx = 1024,
            heightPx = 1024,
            brandKitId = brandKit?.id,
            pages = listOf(
                CanvasPage(
                    name = "Logo Mark",
                    backgroundColorHex = 0xFF0F1219,
                    layers = listOf(
                        ShapeLayer(
                            name = "Emblem Backing",
                            kind = ShapeKind.CIRCLE,
                            x = 0.28f, y = 0.16f, width = 0.44f, height = 0.44f,
                            fillColorHex = secondary
                        ),
                        VectorIconLayer(
                            name = "Symbol",
                            vectorId = vectorId,
                            fillColorHex = primary,
                            x = 0.36f, y = 0.24f, width = 0.28f, height = 0.28f
                        ),
                        TextLayer(
                            name = "Wordmark",
                            text = brandName,
                            fontId = font,
                            fontSizeSp = 64f,
                            colorHex = 0xFFFFFFFF,
                            x = 0.10f, y = 0.65f, width = 0.80f, height = 0.12f
                        ),
                        TextLayer(
                            name = "Tagline",
                            text = tagline,
                            fontId = "jetbrains_mono",
                            fontSizeSp = 24f,
                            colorHex = 0xFFA0A8BC,
                            x = 0.16f, y = 0.78f, width = 0.68f, height = 0.07f,
                            isBold = false
                        )
                    )
                )
            )
        )
    }

    fun createStationeryProject(brandKit: BrandKit): StudioDocument {
        return StudioDocument(
            id = UUID.randomUUID().toString(),
            title = "${brandKit.name} Stationery",
            projectType = ProjectType.DESIGN,
            widthPx = 1050,
            heightPx = 600,
            brandKitId = brandKit.id,
            pages = listOf(
                CanvasPage(
                    name = "Business Card",
                    backgroundColorHex = brandKit.neutralColorHex,
                    layers = listOf(
                        ShapeLayer(
                            name = "Accent Strip",
                            kind = ShapeKind.RECTANGLE,
                            x = 0f, y = 0f, width = 0.04f, height = 1f,
                            fillColorHex = brandKit.primaryColorHex
                        ),
                        VectorIconLayer(
                            name = "Brand Emblem",
                            vectorId = brandKit.logoVectorId,
                            fillColorHex = brandKit.secondaryColorHex,
                            x = 0.10f, y = 0.16f, width = 0.18f, height = 0.30f
                        ),
                        TextLayer(
                            name = "Brand Name",
                            text = brandKit.name.uppercase(),
                            fontId = brandKit.headingFontId,
                            fontSizeSp = 44f,
                            colorHex = 0xFFFFFFFF,
                            x = 0.10f, y = 0.52f, width = 0.75f, height = 0.16f,
                            align = TextAlignOption.LEFT
                        ),
                        TextLayer(
                            name = "Tagline",
                            text = brandKit.tagline,
                            fontId = brandKit.bodyFontId,
                            fontSizeSp = 24f,
                            colorHex = brandKit.accentColorHex,
                            x = 0.10f, y = 0.70f, width = 0.75f, height = 0.12f,
                            align = TextAlignOption.LEFT,
                            isBold = false
                        )
                    )
                ),
                CanvasPage(
                    name = "Letterhead Header",
                    backgroundColorHex = 0xFFFFFFFF,
                    layers = listOf(
                        ShapeLayer(
                            name = "Top Banner",
                            kind = ShapeKind.RECTANGLE,
                            x = 0f, y = 0f, width = 1f, height = 0.28f,
                            fillColorHex = brandKit.neutralColorHex
                        ),
                        VectorIconLayer(
                            name = "Logo",
                            vectorId = brandKit.logoVectorId,
                            fillColorHex = brandKit.primaryColorHex,
                            x = 0.06f, y = 0.06f, width = 0.10f, height = 0.16f
                        ),
                        TextLayer(
                            name = "Header Brand",
                            text = brandKit.name,
                            fontId = brandKit.headingFontId,
                            fontSizeSp = 36f,
                            colorHex = 0xFFFFFFFF,
                            x = 0.19f, y = 0.08f, width = 0.65f, height = 0.12f,
                            align = TextAlignOption.LEFT
                        ),
                        TextLayer(
                            name = "Letter Body Placeholder",
                            text = "OFFICIAL BRAND LETTERHEAD\n${brandKit.guidelines}",
                            fontId = brandKit.bodyFontId,
                            fontSizeSp = 22f,
                            colorHex = 0xFF1E293B,
                            x = 0.08f, y = 0.38f, width = 0.84f, height = 0.45f,
                            align = TextAlignOption.LEFT,
                            isBold = false
                        )
                    )
                )
            )
        )
    }
}
