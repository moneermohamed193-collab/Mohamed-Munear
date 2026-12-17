package com.example.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.CanvasRenderer
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.abs

@Composable
fun DesignCanvasView(
    doc: StudioDocument,
    activePageIndex: Int,
    selectedLayerId: String?,
    isBrushMode: Boolean,
    brushColorHex: Long,
    brushWidthPx: Float,
    snapEnabled: Boolean,
    videoPlayheadMs: Long,
    modifier: Modifier = Modifier,
    onSelectLayer: (String?) -> Unit,
    onDragStart: () -> Unit,
    onMoveSelectedLayer: (dxNorm: Float, dyNorm: Float) -> Unit,
    onCommitBrushStroke: (List<StrokePoint>) -> Unit
) {
    val context = LocalContext.current
    val page = doc.pages.getOrElse(activePageIndex) { doc.pages.first() }
    var zoom by remember(doc.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(doc.id) { mutableStateOf(Offset.Zero) }
    var activeBrushPoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBg)
            .clipToBounds()
            .pointerInput(doc.id, isBrushMode) {
                if (!isBrushMode) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        if (abs(gestureZoom - 1f) > 0.005f) {
                            zoom = (zoom * gestureZoom).coerceIn(0.55f, 3.0f)
                            panOffset += pan
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val availW = constraints.maxWidth.toFloat().coerceAtLeast(100f)
        val availH = constraints.maxHeight.toFloat().coerceAtLeast(100f)
        val pad = 36f
        val docAspect = doc.widthPx.toFloat() / doc.heightPx.coerceAtLeast(1).toFloat()
        val boxAspect = (availW - pad) / (availH - pad).coerceAtLeast(1f)

        val baseW: Float
        val baseH: Float
        if (docAspect > boxAspect) {
            baseW = (availW - pad).coerceAtLeast(80f)
            baseH = baseW / docAspect
        } else {
            baseH = (availH - pad).coerceAtLeast(80f)
            baseW = baseH * docAspect
        }

        val displayW = baseW * zoom
        val displayH = baseH * zoom
        val density = androidx.compose.ui.platform.LocalDensity.current
        val displayWDp = with(density) { displayW.toDp() }
        val displayHDp = with(density) { displayH.toDp() }

        Box(
            modifier = Modifier
                .offset {
                    androidx.compose.ui.unit.IntOffset(panOffset.x.toInt(), panOffset.y.toInt())
                }
                .size(displayWDp, displayHDp)
                .border(1.dp, StudioBorder)
                .testTag("studio_design_canvas")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(doc.id, activePageIndex, isBrushMode, selectedLayerId, displayW, displayH) {
                        if (isBrushMode) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    activeBrushPoints = listOf(
                                        StrokePoint(
                                            (start.x / size.width).coerceIn(0f, 1f),
                                            (start.y / size.height).coerceIn(0f, 1f)
                                        )
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val pt = StrokePoint(
                                        (change.position.x / size.width).coerceIn(0f, 1f),
                                        (change.position.y / size.height).coerceIn(0f, 1f)
                                    )
                                    activeBrushPoints = activeBrushPoints + pt
                                },
                                onDragEnd = {
                                    if (activeBrushPoints.size >= 2) {
                                        onCommitBrushStroke(activeBrushPoints)
                                    }
                                    activeBrushPoints = emptyList()
                                },
                                onDragCancel = { activeBrushPoints = emptyList() }
                            )
                        } else {
                            detectTapGestures { offset ->
                                val nx = offset.x / size.width
                                val ny = offset.y / size.height
                                val hit = page.layers.asReversed().firstOrNull { layer ->
                                    layer.isVisible && layer !is PathLayer &&
                                        nx in layer.x..(layer.x + layer.width) &&
                                        ny in layer.y..(layer.y + layer.height)
                                }
                                onSelectLayer(hit?.id)
                            }
                        }
                    }
                    .pointerInput(doc.id, activePageIndex, isBrushMode, selectedLayerId, displayW, displayH) {
                        if (!isBrushMode && doc.projectType != ProjectType.VIDEO) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val nx = start.x / size.width
                                    val ny = start.y / size.height
                                    val currentSel = page.layers.find { it.id == selectedLayerId }
                                    val hitsCurrent = currentSel != null &&
                                        nx in (currentSel.x - 0.04f)..(currentSel.x + currentSel.width + 0.04f) &&
                                        ny in (currentSel.y - 0.04f)..(currentSel.y + currentSel.height + 0.04f)
                                    if (!hitsCurrent) {
                                        val hit = page.layers.asReversed().firstOrNull { l ->
                                            l.isVisible && l !is PathLayer &&
                                                nx in l.x..(l.x + l.width) &&
                                                ny in l.y..(l.y + l.height)
                                        }
                                        onSelectLayer(hit?.id)
                                    }
                                    onDragStart()
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (selectedLayerId != null) {
                                        onMoveSelectedLayer(
                                            dragAmount.x / size.width,
                                            dragAmount.y / size.height
                                        )
                                    } else {
                                        panOffset += dragAmount
                                    }
                                }
                            )
                        }
                    }
            ) {
                // Checkerboard backdrop for transparent pages
                if (AndroidColor.alpha(page.backgroundColorHex.toInt()) < 255) {
                    val cell = 18f
                    val cols = (size.width / cell).toInt() + 1
                    val rows = (size.height / cell).toInt() + 1
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            drawRect(
                                color = if ((r + c) % 2 == 0) Color(0xFF1F2430) else Color(0xFF282E3D),
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell, cell)
                            )
                        }
                    }
                }

                // Render pixel-accurate document frame via unified CanvasRenderer
                drawIntoCanvas { canvas ->
                    if (doc.projectType == ProjectType.VIDEO) {
                        CanvasRenderer.drawVideoFrame(
                            context = context,
                            timeline = doc.timeline,
                            playheadMs = videoPlayheadMs,
                            canvas = canvas.nativeCanvas,
                            w = size.width,
                            h = size.height
                        )
                    } else {
                        CanvasRenderer.drawPage(
                            context = context,
                            page = page,
                            canvas = canvas.nativeCanvas,
                            w = size.width,
                            h = size.height,
                            referenceWidth = doc.widthPx.toFloat(),
                            logoVariation = if (doc.projectType == ProjectType.LOGO) doc.logoVariation else LogoVariation.ORIGINAL
                        )
                    }
                }

                // Live freehand brush stroke preview
                if (activeBrushPoints.size >= 2) {
                    val strokeColor = Color(brushColorHex)
                    val sw = brushWidthPx * (size.width / doc.widthPx.coerceAtLeast(1))
                    for (i in 0 until activeBrushPoints.lastIndex) {
                        val a = activeBrushPoints[i]
                        val b = activeBrushPoints[i + 1]
                        drawLine(
                            color = strokeColor,
                            start = Offset(a.x * size.width, a.y * size.height),
                            end = Offset(b.x * size.width, b.y * size.height),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Selection Box & Snap Alignment Guides
                if (doc.projectType != ProjectType.VIDEO && selectedLayerId != null) {
                    val sel = page.layers.find { it.id == selectedLayerId }
                    if (sel != null && sel !is PathLayer) {
                        val lx = sel.x * size.width
                        val ly = sel.y * size.height
                        val lw = sel.width * size.width
                        val lh = sel.height * size.height

                        // Snap Guides
                        if (snapEnabled) {
                            val cx = sel.x + sel.width / 2f
                            val cy = sel.y + sel.height / 2f
                            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            if (abs(cx - 0.5f) < 0.015f) {
                                drawLine(
                                    color = StudioTertiary,
                                    start = Offset(size.width / 2f, 0f),
                                    end = Offset(size.width / 2f, size.height),
                                    strokeWidth = 2f,
                                    pathEffect = dash
                                )
                            }
                            if (abs(cy - 0.5f) < 0.015f) {
                                drawLine(
                                    color = StudioTertiary,
                                    start = Offset(0f, size.height / 2f),
                                    end = Offset(size.width, size.height / 2f),
                                    strokeWidth = 2f,
                                    pathEffect = dash
                                )
                            }
                        }

                        // Bounding rect
                        drawRect(
                            color = StudioTertiary,
                            topLeft = Offset(lx, ly),
                            size = Size(lw, lh),
                            style = Stroke(width = 2.5f)
                        )
                        // 4 corner handles
                        val handleR = 7f
                        listOf(
                            Offset(lx, ly),
                            Offset(lx + lw, ly),
                            Offset(lx, ly + lh),
                            Offset(lx + lw, ly + lh)
                        ).forEach { corner ->
                            drawCircle(color = Color.White, radius = handleR, center = corner)
                            drawCircle(color = StudioPrimary, radius = handleR, center = corner, style = Stroke(2.5f))
                        }
                    }
                }
            }
        }

        // Zoom / Reset indicator pill
        if (abs(zoom - 1f) > 0.04f || panOffset != Offset.Zero) {
            FilledTonalButton(
                onClick = { zoom = 1f; panOffset = Offset.Zero },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Filled.CenterFocusWeak, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("${(zoom * 100).toInt()}% • Reset")
            }
        }

        if (isBrushMode) {
            Surface(
                color = StudioPrimaryContainer,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
            ) {
                Text(
                    text = "Brush Drawing Active — Draw on canvas",
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioOnPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}
