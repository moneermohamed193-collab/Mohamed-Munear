package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BuiltInLibrary
import com.example.engine.VectorLibrary
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.ExportUiState

@Composable
fun ToolsToolboxPanel(
    isBrushMode: Boolean,
    brushColorHex: Long,
    brushWidthPx: Float,
    onAddText: () -> Unit,
    onAddShape: (ShapeKind) -> Unit,
    onAddVector: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onAddChart: (ChartKind) -> Unit,
    onToggleBrush: (Boolean) -> Unit,
    onUpdateBrush: (Long?, Float?) -> Unit,
    onUpdateBackground: (Long, Long?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Insert Elements", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolActionTile("Text", Icons.Filled.TextFields, Modifier.weight(1f).testTag("tool_add_text"), onClick = onAddText)
                    ToolActionTile("Photo", Icons.Filled.AddPhotoAlternate, Modifier.weight(1f).testTag("tool_add_photo"), onClick = onPickPhoto)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolActionTile(
                        label = if (isBrushMode) "Brush ON" else "Draw Brush",
                        icon = Icons.Filled.Gesture,
                        isActive = isBrushMode,
                        modifier = Modifier.weight(1f).testTag("tool_brush"),
                        onClick = { onToggleBrush(!isBrushMode) }
                    )
                    ToolActionTile("Bar Chart", Icons.Filled.BarChart, Modifier.weight(1f).testTag("tool_add_chart")) {
                        onAddChart(ChartKind.BAR)
                    }
                }
            }
        }

        if (isBrushMode) {
            item {
                Surface(
                    color = StudioSurfaceHighest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Brush Size (${brushWidthPx.toInt()}px)", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                        Slider(
                            value = brushWidthPx,
                            onValueChange = { onUpdateBrush(null, it) },
                            valueRange = 4f..34f
                        )
                        ColorSwatchesRow(selectedHex = brushColorHex) { onUpdateBrush(it, null) }
                    }
                }
            }
        }

        item {
            Text("Shapes", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ShapeKind.entries) { kind ->
                    AssistChip(
                        onClick = { onAddShape(kind) },
                        label = { Text(kind.label) }
                    )
                }
            }
        }

        item {
            Text("Vector Emblems", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VectorLibrary.vectors) { vec ->
                    Surface(
                        onClick = { onAddVector(vec.id) },
                        color = StudioSurfaceHighest,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(modifier = Modifier.padding(10.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawPath(
                                    path = vec.buildAndroidPath(size.width, size.height).asComposePath(),
                                    color = StudioSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Charts & Diagrams", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ChartKind.entries.forEach { ck ->
                    AssistChip(
                        onClick = { onAddChart(ck) },
                        label = { Text(ck.label) }
                    )
                }
            }
        }

        item {
            Text("Canvas Background", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BuiltInLibrary.studioBackgrounds) { (name, pair) ->
                    Surface(
                        onClick = { onUpdateBackground(pair.first, pair.second) },
                        color = Color(pair.first),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.size(width = 72.dp, height = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pair.first == 0xFFFFFFFFL || pair.first == 0xFFF8F5EE) Color.Black else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (isActive) StudioPrimaryContainer else StudioSurfaceHighest,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (isActive) StudioPrimary else StudioBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (isActive) StudioTertiary else StudioTextPrimary, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = StudioTextPrimary, maxLines = 1)
        }
    }
}

@Composable
fun LayerPropertiesInspector(
    layer: DesignLayer?,
    onUpdateLayer: (String, (DesignLayer) -> DesignLayer) -> Unit,
    onReorder: (String, Boolean) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onPickReplacementPhoto: () -> Unit
) {
    if (layer == null) {
        Box(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.TouchApp, null, tint = StudioTextMuted, modifier = Modifier.size(36.dp))
                Text(
                    text = "Select a layer on the canvas to edit typography, photo filters, masking, or transforms.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Layer Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(layer.name, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary, maxLines = 1)
                Row {
                    IconButton(onClick = { onReorder(layer.id, true) }) {
                        Icon(Icons.Filled.ArrowUpward, "Bring Forward", tint = StudioTextSecondary)
                    }
                    IconButton(onClick = { onReorder(layer.id, false) }) {
                        Icon(Icons.Filled.ArrowDownward, "Send Backward", tint = StudioTextSecondary)
                    }
                    IconButton(onClick = { onDuplicate(layer.id) }) {
                        Icon(Icons.Outlined.ContentCopy, "Duplicate Layer", tint = StudioTextSecondary)
                    }
                    IconButton(onClick = { onDelete(layer.id) }) {
                        Icon(Icons.Outlined.Delete, "Delete Layer", tint = StudioError)
                    }
                }
            }
        }

        // Type-specific controls
        when (layer) {
            is TextLayer -> {
                item {
                    OutlinedTextField(
                        value = layer.text,
                        onValueChange = { txt ->
                            onUpdateLayer(layer.id) { (it as TextLayer).copy(text = txt) }
                        },
                        label = { Text("Text Content") },
                        modifier = Modifier.fillMaxWidth().testTag("inspector_text_input")
                    )
                }
                item {
                    Text("Font Family", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(StudioFontOption.entries) { f ->
                            FilterChip(
                                selected = layer.fontId == f.id,
                                onClick = {
                                    onUpdateLayer(layer.id) { (it as TextLayer).copy(fontId = f.id) }
                                },
                                label = { Text(f.displayName, fontFamily = f.composeFamily) }
                            )
                        }
                    }
                }
                item {
                    Text("Size (${layer.fontSizeSp.toInt()}sp)", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Slider(
                        value = layer.fontSizeSp,
                        onValueChange = { sz ->
                            onUpdateLayer(layer.id) { (it as TextLayer).copy(fontSizeSp = sz) }
                        },
                        valueRange = 14f..110f
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = layer.isBold,
                            onClick = { onUpdateLayer(layer.id) { (it as TextLayer).copy(isBold = !it.isBold) } },
                            label = { Text("Bold", fontWeight = FontWeight.Bold) }
                        )
                        FilterChip(
                            selected = layer.isItalic,
                            onClick = { onUpdateLayer(layer.id) { (it as TextLayer).copy(isItalic = !it.isItalic) } },
                            label = { Text("Italic") }
                        )
                        TextAlignOption.entries.forEach { al ->
                            FilterChip(
                                selected = layer.align == al,
                                onClick = { onUpdateLayer(layer.id) { (it as TextLayer).copy(align = al) } },
                                label = { Text(al.label) }
                            )
                        }
                    }
                }
                item {
                    Text("Text Color", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Spacer(Modifier.height(6.dp))
                    ColorSwatchesRow(layer.colorHex) { hex ->
                        onUpdateLayer(layer.id) { (it as TextLayer).copy(colorHex = hex) }
                    }
                }
            }

            is ShapeLayer -> {
                item {
                    Text("Fill Color", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Spacer(Modifier.height(6.dp))
                    ColorSwatchesRow(layer.fillColorHex) { hex ->
                        onUpdateLayer(layer.id) { (it as ShapeLayer).copy(fillColorHex = hex) }
                    }
                }
                item {
                    Text("Stroke Width (${layer.strokeWidthDp.toInt()}dp)", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Slider(
                        value = layer.strokeWidthDp,
                        onValueChange = { sw ->
                            onUpdateLayer(layer.id) { (it as ShapeLayer).copy(strokeWidthDp = sw) }
                        },
                        valueRange = 0f..16f
                    )
                }
            }

            is VectorIconLayer -> {
                item {
                    Text("Emblem Color", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Spacer(Modifier.height(6.dp))
                    ColorSwatchesRow(layer.fillColorHex) { hex ->
                        onUpdateLayer(layer.id) { (it as VectorIconLayer).copy(fillColorHex = hex) }
                    }
                }
                item {
                    Text("Switch Vector Symbol", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VectorLibrary.vectors) { vec ->
                            Surface(
                                onClick = {
                                    onUpdateLayer(layer.id) { (it as VectorIconLayer).copy(vectorId = vec.id) }
                                },
                                color = if (layer.vectorId == vec.id) StudioPrimaryContainer else StudioSurfaceHighest,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(modifier = Modifier.padding(8.dp)) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawPath(
                                            vec.buildAndroidPath(size.width, size.height).asComposePath(),
                                            Color(layer.fillColorHex)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            is ImageLayer -> {
                item {
                    Button(onClick = onPickReplacementPhoto, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Replace Photo")
                    }
                }
                item {
                    val adj = layer.adjustments
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Remove Background", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                            Text("Local alpha backdrop cutout", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                        }
                        Switch(
                            checked = adj.removeBackground,
                            onCheckedChange = { checked ->
                                onUpdateLayer(layer.id) {
                                    val img = it as ImageLayer
                                    img.copy(adjustments = img.adjustments.copy(removeBackground = checked))
                                }
                            },
                            modifier = Modifier.testTag("photo_remove_bg_switch")
                        )
                    }
                    if (adj.removeBackground) {
                        Text("Tolerance (${adj.bgRemovalTolerance.toInt()})", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                        Slider(
                            value = adj.bgRemovalTolerance,
                            onValueChange = { tol ->
                                onUpdateLayer(layer.id) {
                                    val img = it as ImageLayer
                                    img.copy(adjustments = img.adjustments.copy(bgRemovalTolerance = tol))
                                }
                            },
                            valueRange = 10f..110f
                        )
                    }
                }
                item {
                    Text("Filters", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PhotoFilterPreset.entries) { preset ->
                            FilterChip(
                                selected = layer.adjustments.filter == preset,
                                onClick = {
                                    onUpdateLayer(layer.id) {
                                        val img = it as ImageLayer
                                        img.copy(adjustments = img.adjustments.copy(filter = preset))
                                    }
                                },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                }
                item {
                    Text("Shape Mask", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MaskShape.entries.forEach { m ->
                            FilterChip(
                                selected = layer.adjustments.maskShape == m,
                                onClick = {
                                    onUpdateLayer(layer.id) {
                                        val img = it as ImageLayer
                                        img.copy(adjustments = img.adjustments.copy(maskShape = m))
                                    }
                                },
                                label = { Text(m.label) }
                            )
                        }
                    }
                }
                item {
                    Text("Crop Frame", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "Full" to listOf(0f, 0f, 1f, 1f),
                            "Center 70%" to listOf(0.15f, 0.15f, 0.85f, 0.85f),
                            "Wide Strip" to listOf(0f, 0.22f, 1f, 0.78f)
                        ).forEach { (label, rect) ->
                            AssistChip(
                                onClick = {
                                    onUpdateLayer(layer.id) {
                                        val img = it as ImageLayer
                                        img.copy(
                                            adjustments = img.adjustments.copy(
                                                cropLeft = rect[0], cropTop = rect[1],
                                                cropRight = rect[2], cropBottom = rect[3]
                                            )
                                        )
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
                item {
                    val adj = layer.adjustments
                    Text("Brightness (${adj.brightness.toInt()})", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Slider(
                        value = adj.brightness,
                        onValueChange = { v ->
                            onUpdateLayer(layer.id) { (it as ImageLayer).let { im -> im.copy(adjustments = im.adjustments.copy(brightness = v)) } }
                        },
                        valueRange = -80f..80f
                    )
                    Text("Contrast (${String.format("%.2f", adj.contrast)})", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Slider(
                        value = adj.contrast,
                        onValueChange = { v ->
                            onUpdateLayer(layer.id) { (it as ImageLayer).let { im -> im.copy(adjustments = im.adjustments.copy(contrast = v)) } }
                        },
                        valueRange = 0.4f..2.0f
                    )
                    Text("Saturation (${String.format("%.2f", adj.saturation)})", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Slider(
                        value = adj.saturation,
                        onValueChange = { v ->
                            onUpdateLayer(layer.id) { (it as ImageLayer).let { im -> im.copy(adjustments = im.adjustments.copy(saturation = v)) } }
                        },
                        valueRange = 0f..2.0f
                    )
                    Text("Warmth (${adj.warmth.toInt()})", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    Slider(
                        value = adj.warmth,
                        onValueChange = { v ->
                            onUpdateLayer(layer.id) { (it as ImageLayer).let { im -> im.copy(adjustments = im.adjustments.copy(warmth = v)) } }
                        },
                        valueRange = -45f..45f
                    )
                }
            }

            is ChartLayer -> {
                item {
                    OutlinedTextField(
                        value = layer.title,
                        onValueChange = { t ->
                            onUpdateLayer(layer.id) { (it as ChartLayer).copy(title = t) }
                        },
                        label = { Text("Chart Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChartKind.entries.forEach { ck ->
                            FilterChip(
                                selected = layer.chartKind == ck,
                                onClick = { onUpdateLayer(layer.id) { (it as ChartLayer).copy(chartKind = ck) } },
                                label = { Text(ck.label) }
                            )
                        }
                    }
                }
                item {
                    layer.entries.forEachIndexed { idx, entry ->
                        Column {
                            Text("${entry.label}: ${entry.value.toInt()}", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                            Slider(
                                value = entry.value,
                                onValueChange = { nv ->
                                    onUpdateLayer(layer.id) {
                                        val c = it as ChartLayer
                                        val list = c.entries.toMutableList()
                                        list[idx] = entry.copy(value = nv)
                                        c.copy(entries = list)
                                    }
                                },
                                valueRange = 5f..150f
                            )
                        }
                    }
                }
            }

            is PathLayer -> Unit
        }

        // Common Transform & Opacity
        item {
            HorizontalDivider(color = StudioBorder)
            Spacer(Modifier.height(6.dp))
            Text("Transform & Opacity", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            Text("Width (${(layer.width * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
            Slider(
                value = layer.width,
                onValueChange = { w -> onUpdateLayer(layer.id) { it.withCommon(width = w) } },
                valueRange = 0.08f..1.0f
            )
            Text("Height (${(layer.height * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
            Slider(
                value = layer.height,
                onValueChange = { h -> onUpdateLayer(layer.id) { it.withCommon(height = h) } },
                valueRange = 0.03f..1.0f
            )
            Text("Rotation (${layer.rotation.toInt()}°)", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
            Slider(
                value = layer.rotation,
                onValueChange = { r -> onUpdateLayer(layer.id) { it.withCommon(rotation = r) } },
                valueRange = -180f..180f
            )
            Text("Opacity (${(layer.opacity * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
            Slider(
                value = layer.opacity,
                onValueChange = { o -> onUpdateLayer(layer.id) { it.withCommon(opacity = o) } },
                valueRange = 0.1f..1.0f
            )
            Button(
                onClick = {
                    onUpdateLayer(layer.id) {
                        it.withCommon(x = (1f - it.width) / 2f, y = (1f - it.height) / 2f)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.CenterFocusStrong, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Center on Canvas")
            }
        }
    }
}

@Composable
fun LayersAndGroupsPanel(
    page: CanvasPage,
    selectedLayerId: String?,
    onSelectLayer: (String) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onReorder: (String, Boolean) -> Unit,
    onGroupAll: () -> Unit,
    onUngroup: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(onClick = onGroupAll, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.GroupWork, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Group All")
            }
            val selLayer = page.layers.find { it.id == selectedLayerId }
            if (selLayer?.groupId != null) {
                OutlinedButton(onClick = { onUngroup(selLayer.id) }) {
                    Text("Ungroup")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(page.layers.asReversed(), key = { it.id }) { layer ->
                val isSel = layer.id == selectedLayerId
                Surface(
                    onClick = { onSelectLayer(layer.id) },
                    color = if (isSel) StudioPrimaryContainer else StudioSurfaceHighest,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isSel) StudioPrimary else StudioBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(layer.name, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary, maxLines = 1)
                            if (layer.groupId != null) {
                                Text("Grouped", style = MaterialTheme.typography.labelSmall, color = StudioTertiary)
                            }
                        }
                        IconButton(onClick = { onToggleVisibility(layer.id) }) {
                            Icon(
                                if (layer.isVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                contentDescription = "Toggle visibility",
                                tint = StudioTextSecondary
                            )
                        }
                        IconButton(onClick = { onToggleLock(layer.id) }) {
                            Icon(
                                if (layer.isLocked) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                                contentDescription = "Toggle lock",
                                tint = if (layer.isLocked) StudioWarning else StudioTextSecondary
                            )
                        }
                        IconButton(onClick = { onReorder(layer.id, true) }) {
                            Icon(Icons.Filled.KeyboardArrowUp, "Move up", tint = StudioTextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchesRow(selectedHex: Long, onSelect: (Long) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(BuiltInLibrary.colorSwatches) { hex ->
            val isSel = hex == selectedHex
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(if (isSel) 2.5.dp else 1.dp, if (isSel) StudioTertiary else StudioBorder, CircleShape)
                    .clickable { onSelect(hex) }
            )
        }
    }
}

@Composable
fun ExportStudioDialog(
    doc: StudioDocument,
    exportState: ExportUiState,
    onStartExport: (ExportFormat, Boolean, Float) -> Unit,
    onCancelExport: () -> Unit,
    onSaveToDevice: (java.io.File, ExportFormat) -> Unit,
    onShareFile: (java.io.File, ExportFormat) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFormat by remember {
        mutableStateOf(
            when (doc.projectType) {
                ProjectType.VIDEO -> ExportFormat.MP4
                ProjectType.PRESENTATION -> ExportFormat.PDF
                ProjectType.LOGO -> ExportFormat.SVG
                else -> ExportFormat.PNG
            }
        )
    }
    var transparentBg by remember { mutableStateOf(doc.projectType == ProjectType.LOGO) }
    var hiResScale by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            if (exportState !is ExportUiState.Exporting) onDismiss()
        },
        title = { Text("Export \"${doc.title}\"") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (exportState) {
                    is ExportUiState.Idle -> {
                        Text("Select Export Format", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ExportFormat.entries) { fmt ->
                                FilterChip(
                                    selected = selectedFormat == fmt,
                                    onClick = { selectedFormat = fmt },
                                    label = { Text(fmt.extension.uppercase()) },
                                    modifier = Modifier.testTag("export_fmt_${fmt.extension}")
                                )
                            }
                        }
                        Text(selectedFormat.label, style = MaterialTheme.typography.titleSmall, color = StudioTertiary)

                        if (selectedFormat == ExportFormat.PNG || selectedFormat == ExportFormat.WEBP) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Transparent Background", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = transparentBg, onCheckedChange = { transparentBg = it })
                            }
                        }
                        if (!selectedFormat.isVideo && selectedFormat != ExportFormat.SVG) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("2x High Resolution", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = hiResScale, onCheckedChange = { hiResScale = it })
                            }
                        }
                    }

                    is ExportUiState.Exporting -> {
                        Text(exportState.status, style = MaterialTheme.typography.bodyMedium, color = StudioTextPrimary)
                        LinearProgressIndicator(
                            progress = { exportState.progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is ExportUiState.Success -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, null, tint = StudioSuccess)
                            Text(exportState.message, style = MaterialTheme.typography.bodyMedium, color = StudioTextPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSaveToDevice(exportState.file, exportState.format) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.SaveAlt, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save As")
                            }
                            FilledTonalButton(
                                onClick = { onShareFile(exportState.file, exportState.format) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Share, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share")
                            }
                        }
                    }

                    is ExportUiState.Error -> {
                        Text(exportState.message, color = StudioError, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            when (exportState) {
                is ExportUiState.Idle -> {
                    Button(
                        onClick = {
                            onStartExport(selectedFormat, transparentBg, if (hiResScale) 2f else 1f)
                        },
                        modifier = Modifier.testTag("confirm_export_button")
                    ) { Text("Render & Export") }
                }
                is ExportUiState.Exporting -> {
                    TextButton(onClick = onCancelExport) { Text("Cancel") }
                }
                else -> {
                    Button(onClick = onDismiss) { Text("Done") }
                }
            }
        },
        dismissButton = {
            if (exportState is ExportUiState.Idle) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
