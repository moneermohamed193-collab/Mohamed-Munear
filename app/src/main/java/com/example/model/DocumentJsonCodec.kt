package com.example.model

import org.json.JSONArray
import org.json.JSONObject

object DocumentJsonCodec {

    fun toJson(doc: StudioDocument): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("id", doc.id)
        root.put("title", doc.title)
        root.put("projectType", doc.projectType.name)
        root.put("widthPx", doc.widthPx)
        root.put("heightPx", doc.heightPx)
        root.put("brandKitId", doc.brandKitId ?: JSONObject.NULL)
        root.put("logoVariation", doc.logoVariation.name)
        root.put("createdAt", doc.createdAt)
        root.put("updatedAt", doc.updatedAt)

        val pagesArray = JSONArray()
        doc.pages.forEach { page -> pagesArray.put(encodePage(page)) }
        root.put("pages", pagesArray)
        root.put("timeline", encodeTimeline(doc.timeline))
        return root.toString(2)
    }

    fun fromJson(json: String): StudioDocument {
        val root = JSONObject(json)
        val pagesArr = root.optJSONArray("pages") ?: JSONArray()
        val pages = (0 until pagesArr.length()).map { decodePage(pagesArr.getJSONObject(it)) }
            .ifEmpty { listOf(CanvasPage()) }

        return StudioDocument(
            id = root.optString("id"),
            title = root.optString("title", "Untitled Design"),
            projectType = runCatching {
                ProjectType.valueOf(root.optString("projectType", ProjectType.DESIGN.name))
            }.getOrDefault(ProjectType.DESIGN),
            widthPx = root.optInt("widthPx", 1080).coerceAtLeast(64),
            heightPx = root.optInt("heightPx", 1080).coerceAtLeast(64),
            pages = pages,
            timeline = root.optJSONObject("timeline")?.let(::decodeTimeline) ?: VideoTimeline(),
            brandKitId = root.optString("brandKitId").takeIf { it.isNotBlank() && it != "null" },
            logoVariation = runCatching {
                LogoVariation.valueOf(root.optString("logoVariation", LogoVariation.ORIGINAL.name))
            }.getOrDefault(LogoVariation.ORIGINAL),
            createdAt = root.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = root.optLong("updatedAt", System.currentTimeMillis())
        )
    }

    private fun encodePage(page: CanvasPage): JSONObject {
        val obj = JSONObject()
        obj.put("id", page.id)
        obj.put("name", page.name)
        obj.put("backgroundColorHex", page.backgroundColorHex)
        obj.put("gradientEndColorHex", page.gradientEndColorHex ?: JSONObject.NULL)
        obj.put("transition", page.transition.name)

        val groupsArr = JSONArray()
        page.groups.forEach { g ->
            groupsArr.put(JSONObject().put("id", g.id).put("name", g.name))
        }
        obj.put("groups", groupsArr)

        val layersArr = JSONArray()
        page.layers.forEach { layersArr.put(encodeLayer(it)) }
        obj.put("layers", layersArr)
        return obj
    }

    private fun decodePage(obj: JSONObject): CanvasPage {
        val groupsArr = obj.optJSONArray("groups") ?: JSONArray()
        val groups = (0 until groupsArr.length()).map { idx ->
            val g = groupsArr.getJSONObject(idx)
            LayerGroup(id = g.optString("id"), name = g.optString("name", "Group"))
        }
        val layersArr = obj.optJSONArray("layers") ?: JSONArray()
        val layers = (0 until layersArr.length()).mapNotNull { decodeLayer(layersArr.getJSONObject(it)) }

        val gradVal = if (obj.isNull("gradientEndColorHex")) null else obj.optLong("gradientEndColorHex")
        return CanvasPage(
            id = obj.optString("id"),
            name = obj.optString("name", "Page"),
            backgroundColorHex = obj.optLong("backgroundColorHex", 0xFF151821),
            gradientEndColorHex = gradVal,
            transition = runCatching {
                SlideTransition.valueOf(obj.optString("transition", SlideTransition.FADE.name))
            }.getOrDefault(SlideTransition.FADE),
            layers = layers,
            groups = groups
        )
    }

    private fun encodeLayer(layer: DesignLayer): JSONObject {
        val obj = JSONObject()
        obj.put("id", layer.id)
        obj.put("name", layer.name)
        obj.put("x", layer.x.toDouble())
        obj.put("y", layer.y.toDouble())
        obj.put("width", layer.width.toDouble())
        obj.put("height", layer.height.toDouble())
        obj.put("rotation", layer.rotation.toDouble())
        obj.put("opacity", layer.opacity.toDouble())
        obj.put("isVisible", layer.isVisible)
        obj.put("isLocked", layer.isLocked)
        obj.put("groupId", layer.groupId ?: JSONObject.NULL)

        when (layer) {
            is TextLayer -> {
                obj.put("type", "text")
                obj.put("text", layer.text)
                obj.put("fontId", layer.fontId)
                obj.put("fontSizeSp", layer.fontSizeSp.toDouble())
                obj.put("colorHex", layer.colorHex)
                obj.put("isBold", layer.isBold)
                obj.put("isItalic", layer.isItalic)
                obj.put("align", layer.align.name)
                obj.put("letterSpacing", layer.letterSpacing.toDouble())
            }
            is ShapeLayer -> {
                obj.put("type", "shape")
                obj.put("kind", layer.kind.name)
                obj.put("fillColorHex", layer.fillColorHex)
                obj.put("strokeColorHex", layer.strokeColorHex)
                obj.put("strokeWidthDp", layer.strokeWidthDp.toDouble())
                obj.put("cornerRadiusRatio", layer.cornerRadiusRatio.toDouble())
            }
            is ImageLayer -> {
                obj.put("type", "image")
                obj.put("imageUri", layer.imageUri ?: JSONObject.NULL)
                obj.put("bundledDrawableName", layer.bundledDrawableName ?: JSONObject.NULL)
                val adj = JSONObject()
                adj.put("brightness", layer.adjustments.brightness.toDouble())
                adj.put("contrast", layer.adjustments.contrast.toDouble())
                adj.put("saturation", layer.adjustments.saturation.toDouble())
                adj.put("warmth", layer.adjustments.warmth.toDouble())
                adj.put("filter", layer.adjustments.filter.name)
                adj.put("maskShape", layer.adjustments.maskShape.name)
                adj.put("removeBackground", layer.adjustments.removeBackground)
                adj.put("bgRemovalTolerance", layer.adjustments.bgRemovalTolerance.toDouble())
                adj.put("cropLeft", layer.adjustments.cropLeft.toDouble())
                adj.put("cropTop", layer.adjustments.cropTop.toDouble())
                adj.put("cropRight", layer.adjustments.cropRight.toDouble())
                adj.put("cropBottom", layer.adjustments.cropBottom.toDouble())
                obj.put("adjustments", adj)
            }
            is VectorIconLayer -> {
                obj.put("type", "vector")
                obj.put("vectorId", layer.vectorId)
                obj.put("fillColorHex", layer.fillColorHex)
                obj.put("strokeColorHex", layer.strokeColorHex)
                obj.put("strokeWidth", layer.strokeWidth.toDouble())
            }
            is PathLayer -> {
                obj.put("type", "path")
                val pts = JSONArray()
                layer.points.forEach { pt ->
                    pts.put(JSONObject().put("x", pt.x.toDouble()).put("y", pt.y.toDouble()))
                }
                obj.put("points", pts)
                obj.put("strokeColorHex", layer.strokeColorHex)
                obj.put("strokeWidthPx", layer.strokeWidthPx.toDouble())
            }
            is ChartLayer -> {
                obj.put("type", "chart")
                obj.put("chartKind", layer.chartKind.name)
                obj.put("title", layer.title)
                obj.put("labelColorHex", layer.labelColorHex)
                val entries = JSONArray()
                layer.entries.forEach { e ->
                    entries.put(
                        JSONObject()
                            .put("label", e.label)
                            .put("value", e.value.toDouble())
                            .put("colorHex", e.colorHex)
                    )
                }
                obj.put("entries", entries)
            }
        }
        return obj
    }

    private fun decodeLayer(obj: JSONObject): DesignLayer? {
        val id = obj.optString("id")
        val name = obj.optString("name", "Layer")
        val x = obj.optDouble("x", 0.1).toFloat()
        val y = obj.optDouble("y", 0.1).toFloat()
        val width = obj.optDouble("width", 0.5).toFloat()
        val height = obj.optDouble("height", 0.2).toFloat()
        val rotation = obj.optDouble("rotation", 0.0).toFloat()
        val opacity = obj.optDouble("opacity", 1.0).toFloat()
        val isVisible = obj.optBoolean("isVisible", true)
        val isLocked = obj.optBoolean("isLocked", false)
        val groupId = obj.optString("groupId").takeIf { it.isNotBlank() && it != "null" }

        return when (obj.optString("type")) {
            "text" -> TextLayer(
                id = id, name = name, x = x, y = y, width = width, height = height,
                rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId,
                text = obj.optString("text", "Text"),
                fontId = obj.optString("fontId", "space_grotesk"),
                fontSizeSp = obj.optDouble("fontSizeSp", 40.0).toFloat(),
                colorHex = obj.optLong("colorHex", 0xFFFFFFFF),
                isBold = obj.optBoolean("isBold", true),
                isItalic = obj.optBoolean("isItalic", false),
                align = runCatching { TextAlignOption.valueOf(obj.optString("align", "CENTER")) }.getOrDefault(TextAlignOption.CENTER),
                letterSpacing = obj.optDouble("letterSpacing", 0.0).toFloat()
            )
            "shape" -> ShapeLayer(
                id = id, name = name, x = x, y = y, width = width, height = height,
                rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId,
                kind = runCatching { ShapeKind.valueOf(obj.optString("kind", "ROUNDED_RECT")) }.getOrDefault(ShapeKind.ROUNDED_RECT),
                fillColorHex = obj.optLong("fillColorHex", 0xFF6366F1),
                strokeColorHex = obj.optLong("strokeColorHex", 0xFFFFFFFF),
                strokeWidthDp = obj.optDouble("strokeWidthDp", 0.0).toFloat(),
                cornerRadiusRatio = obj.optDouble("cornerRadiusRatio", 0.18).toFloat()
            )
            "image" -> {
                val adjObj = obj.optJSONObject("adjustments")
                val adj = if (adjObj != null) {
                    PhotoAdjustments(
                        brightness = adjObj.optDouble("brightness", 0.0).toFloat(),
                        contrast = adjObj.optDouble("contrast", 1.0).toFloat(),
                        saturation = adjObj.optDouble("saturation", 1.0).toFloat(),
                        warmth = adjObj.optDouble("warmth", 0.0).toFloat(),
                        filter = runCatching { PhotoFilterPreset.valueOf(adjObj.optString("filter", "NONE")) }.getOrDefault(PhotoFilterPreset.NONE),
                        maskShape = runCatching { MaskShape.valueOf(adjObj.optString("maskShape", "NONE")) }.getOrDefault(MaskShape.NONE),
                        removeBackground = adjObj.optBoolean("removeBackground", false),
                        bgRemovalTolerance = adjObj.optDouble("bgRemovalTolerance", 38.0).toFloat(),
                        cropLeft = adjObj.optDouble("cropLeft", 0.0).toFloat(),
                        cropTop = adjObj.optDouble("cropTop", 0.0).toFloat(),
                        cropRight = adjObj.optDouble("cropRight", 1.0).toFloat(),
                        cropBottom = adjObj.optDouble("cropBottom", 1.0).toFloat()
                    )
                } else PhotoAdjustments()
                ImageLayer(
                    id = id, name = name, x = x, y = y, width = width, height = height,
                    rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId,
                    imageUri = obj.optString("imageUri").takeIf { it.isNotBlank() && it != "null" },
                    bundledDrawableName = obj.optString("bundledDrawableName").takeIf { it.isNotBlank() && it != "null" },
                    adjustments = adj
                )
            }
            "vector" -> VectorIconLayer(
                id = id, name = name, x = x, y = y, width = width, height = height,
                rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId,
                vectorId = obj.optString("vectorId", "pen_nib"),
                fillColorHex = obj.optLong("fillColorHex", 0xFFFF6B4A),
                strokeColorHex = obj.optLong("strokeColorHex", 0x00000000),
                strokeWidth = obj.optDouble("strokeWidth", 0.0).toFloat()
            )
            "path" -> {
                val ptsArr = obj.optJSONArray("points") ?: JSONArray()
                val pts = (0 until ptsArr.length()).map { idx ->
                    val p = ptsArr.getJSONObject(idx)
                    StrokePoint(p.optDouble("x", 0.0).toFloat(), p.optDouble("y", 0.0).toFloat())
                }
                PathLayer(
                    id = id, name = name, x = x, y = y, width = width, height = height,
                    rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId,
                    points = pts,
                    strokeColorHex = obj.optLong("strokeColorHex", 0xFF22D3EE),
                    strokeWidthPx = obj.optDouble("strokeWidthPx", 10.0).toFloat()
                )
            }
            "chart" -> {
                val entriesArr = obj.optJSONArray("entries") ?: JSONArray()
                val entries = (0 until entriesArr.length()).map { idx ->
                    val e = entriesArr.getJSONObject(idx)
                    ChartDataEntry(
                        label = e.optString("label", "Item"),
                        value = e.optDouble("value", 50.0).toFloat(),
                        colorHex = e.optLong("colorHex", 0xFF6366F1)
                    )
                }
                ChartLayer(
                    id = id, name = name, x = x, y = y, width = width, height = height,
                    rotation = rotation, opacity = opacity, isVisible = isVisible, isLocked = isLocked, groupId = groupId,
                    chartKind = runCatching { ChartKind.valueOf(obj.optString("chartKind", "BAR")) }.getOrDefault(ChartKind.BAR),
                    title = obj.optString("title", "Data Chart"),
                    entries = entries,
                    labelColorHex = obj.optLong("labelColorHex", 0xFFF3F5FA)
                )
            }
            else -> null
        }
    }

    private fun encodeTimeline(tl: VideoTimeline): JSONObject {
        val obj = JSONObject()
        obj.put("fps", tl.fps)
        val clipsArr = JSONArray()
        tl.clips.forEach { c ->
            clipsArr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("title", c.title)
                    .put("startMs", c.startMs)
                    .put("durationMs", c.durationMs)
                    .put("sourceUri", c.sourceUri ?: JSONObject.NULL)
                    .put("bundledDrawableName", c.bundledDrawableName ?: JSONObject.NULL)
                    .put("backgroundColorHex", c.backgroundColorHex)
                    .put("accentColorHex", c.accentColorHex)
                    .put("overlayHeadline", c.overlayHeadline)
                    .put("speed", c.speed.toDouble())
                    .put("transition", c.transition.name)
                    .put("filter", c.filter.name)
            )
        }
        obj.put("clips", clipsArr)

        val subsArr = JSONArray()
        tl.subtitles.forEach { s ->
            subsArr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("text", s.text)
                    .put("startMs", s.startMs)
                    .put("endMs", s.endMs)
                    .put("colorHex", s.colorHex)
                    .put("bgColorHex", s.bgColorHex)
                    .put("yNormalized", s.yNormalized.toDouble())
            )
        }
        obj.put("subtitles", subsArr)

        val audioArr = JSONArray()
        tl.audioClips.forEach { a ->
            audioArr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("title", a.title)
                    .put("sourceUri", a.sourceUri ?: JSONObject.NULL)
                    .put("startMs", a.startMs)
                    .put("durationMs", a.durationMs)
                    .put("volume", a.volume.toDouble())
                    .put("isMuted", a.isMuted)
            )
        }
        obj.put("audioClips", audioArr)
        return obj
    }

    private fun decodeTimeline(obj: JSONObject): VideoTimeline {
        val clipsArr = obj.optJSONArray("clips") ?: JSONArray()
        val clips = (0 until clipsArr.length()).map { idx ->
            val c = clipsArr.getJSONObject(idx)
            VideoClip(
                id = c.optString("id"),
                title = c.optString("title", "Clip"),
                startMs = c.optLong("startMs", 0L),
                durationMs = c.optLong("durationMs", 3000L),
                sourceUri = c.optString("sourceUri").takeIf { it.isNotBlank() && it != "null" },
                bundledDrawableName = c.optString("bundledDrawableName").takeIf { it.isNotBlank() && it != "null" },
                backgroundColorHex = c.optLong("backgroundColorHex", 0xFF1E2333),
                accentColorHex = c.optLong("accentColorHex", 0xFF6366F1),
                overlayHeadline = c.optString("overlayHeadline", ""),
                speed = c.optDouble("speed", 1.0).toFloat(),
                transition = runCatching { VideoTransition.valueOf(c.optString("transition", "CROSSFADE")) }.getOrDefault(VideoTransition.CROSSFADE),
                filter = runCatching { PhotoFilterPreset.valueOf(c.optString("filter", "NONE")) }.getOrDefault(PhotoFilterPreset.NONE)
            )
        }
        val subsArr = obj.optJSONArray("subtitles") ?: JSONArray()
        val subs = (0 until subsArr.length()).map { idx ->
            val s = subsArr.getJSONObject(idx)
            SubtitleItem(
                id = s.optString("id"),
                text = s.optString("text", ""),
                startMs = s.optLong("startMs", 0L),
                endMs = s.optLong("endMs", 2500L),
                colorHex = s.optLong("colorHex", 0xFFFFFFFF),
                bgColorHex = s.optLong("bgColorHex", 0xAA0E1015),
                yNormalized = s.optDouble("yNormalized", 0.82).toFloat()
            )
        }
        val audioArr = obj.optJSONArray("audioClips") ?: JSONArray()
        val audios = (0 until audioArr.length()).map { idx ->
            val a = audioArr.getJSONObject(idx)
            AudioClip(
                id = a.optString("id"),
                title = a.optString("title", "Audio Track"),
                sourceUri = a.optString("sourceUri").takeIf { it.isNotBlank() && it != "null" },
                startMs = a.optLong("startMs", 0L),
                durationMs = a.optLong("durationMs", 5000L),
                volume = a.optDouble("volume", 0.8).toFloat(),
                isMuted = a.optBoolean("isMuted", false)
            )
        }
        return VideoTimeline(
            clips = clips,
            subtitles = subs,
            audioClips = audios,
            fps = obj.optInt("fps", 24)
        )
    }
}
