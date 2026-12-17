package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.EditorUiState
import com.example.viewmodel.ExportUiState

private enum class CompactDockSheet {
    NONE, TOOLS, INSPECTOR, LAYERS
}

private enum class SidebarTab(val label: String) {
    TOOLS("Tools"),
    LAYERS("Layers")
}

@Composable
fun EditorWorkspaceScreen(
    editorState: EditorUiState,
    exportState: ExportUiState,
    isWideScreen: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onSaveAs: (String) -> Unit,
    onRename: (String) -> Unit,
    onToggleSnap: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickAudio: () -> Unit,
    onAddLayer: (DesignLayer) -> Unit,
    onSelectLayer: (String?) -> Unit,
    onDragStart: () -> Unit,
    onMoveSelectedLayer: (Float, Float) -> Unit,
    onUpdateLayer: (String, (DesignLayer) -> DesignLayer) -> Unit,
    onReorderLayer: (String, Boolean) -> Unit,
    onDuplicateLayer: (String) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onGroupAll: () -> Unit,
    onUngroupLayer: (String) -> Unit,
    onToggleBrush: (Boolean) -> Unit,
    onUpdateBrush: (Long?, Float?) -> Unit,
    onUpdateBackground: (Long, Long?) -> Unit,
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onDuplicatePage: () -> Unit,
    onDeletePage: () -> Unit,
    onTogglePresentationMode: (Boolean) -> Unit,
    onSetLogoVariation: (LogoVariation) -> Unit,
    onToggleVideoPlay: () -> Unit,
    onSeekVideo: (Long) -> Unit,
    onSelectVideoClip: (String) -> Unit,
    onAddVideoClipPhoto: () -> Unit,
    onSplitVideoClip: () -> Unit,
    onMergeNextClip: (String) -> Unit,
    onAddSubtitle: (String) -> Unit,
    onDeleteSubtitle: (String) -> Unit,
    onUpdateVideoClip: (String, (VideoClip) -> VideoClip) -> Unit,
    onDeleteVideoClip: (String) -> Unit,
    onToggleAudioMute: (String) -> Unit,
    onStartExport: (ExportFormat, Boolean, Float) -> Unit,
    onCancelExport: () -> Unit,
    onSaveExportToDevice: (java.io.File, ExportFormat) -> Unit,
    onShareExportFile: (java.io.File, ExportFormat) -> Unit,
    onClearExportState: () -> Unit,
    onClearStatusBanner: () -> Unit
) {
    val doc = editorState.document ?: return
    val currentPage = doc.pages.getOrElse(editorState.activePageIndex) { doc.pages.first() }
    val selectedLayer = currentPage.layers.find { it.id == editorState.selectedLayerId }

    var compactSheet by remember { mutableStateOf(CompactDockSheet.NONE) }
    var leftTab by remember { mutableStateOf(SidebarTab.TOOLS) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var titleInput by remember(doc.title) { mutableStateOf(doc.title) }

    BackHandler {
        if (editorState.isPresentationMode) {
            onTogglePresentationMode(false)
        } else if (compactSheet != CompactDockSheet.NONE) {
            compactSheet = CompactDockSheet.NONE
        } else {
            onBack()
        }
    }

    LaunchedEffect(editorState.statusBanner) {
        if (editorState.statusBanner != null) {
            kotlinx.coroutines.delay(2400)
            onClearStatusBanner()
        }
    }

    // Fullscreen Slideshow Presentation Mode
    if (editorState.isPresentationMode) {
        PresentationFullscreenOverlay(
            doc = doc,
            pageIndex = editorState.activePageIndex,
            onPrev = { onSelectPage((editorState.activePageIndex - 1).coerceAtLeast(0)) },
            onNext = { onSelectPage((editorState.activePageIndex + 1).coerceAtMost(doc.pages.lastIndex)) },
            onExit = { onTogglePresentationMode(false) }
        )
        return
    }

    Scaffold(
        containerColor = StudioBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = StudioSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to Hub", tint = StudioTextPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (editorState.hasUnsavedChanges) "Auto-saving..." else "${doc.widthPx}×${doc.heightPx} • Saved",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (editorState.hasUnsavedChanges) StudioWarning else StudioSuccess
                        )
                    }
                    IconButton(
                        onClick = onUndo,
                        enabled = editorState.canUndo,
                        modifier = Modifier.testTag("editor_undo_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            "Undo",
                            tint = if (editorState.canUndo) StudioTextPrimary else StudioTextMuted
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = editorState.canRedo,
                        modifier = Modifier.testTag("editor_redo_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            "Redo",
                            tint = if (editorState.canRedo) StudioTextPrimary else StudioTextMuted
                        )
                    }
                    if (doc.projectType == ProjectType.PRESENTATION) {
                        IconButton(onClick = { onTogglePresentationMode(true) }) {
                            Icon(Icons.Filled.PlayArrow, "Present Slides", tint = StudioTertiary)
                        }
                    }
                    IconButton(onClick = onSave, modifier = Modifier.testTag("editor_save_button")) {
                        Icon(Icons.Filled.Save, "Save", tint = StudioTextPrimary)
                    }
                    Button(
                        onClick = { showExportDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("editor_export_button")
                    ) {
                        Text("Export")
                    }
                    var moreMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { moreMenu = true }) {
                            Icon(Icons.Filled.MoreVert, "More actions", tint = StudioTextSecondary)
                        }
                        DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Rename Project") },
                                leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                onClick = { moreMenu = false; showRenameDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Save As Copy") },
                                leadingIcon = { Icon(Icons.Outlined.SaveAs, null) },
                                onClick = { moreMenu = false; showSaveAsDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text(if (editorState.snapEnabled) "Snap Guides: ON" else "Snap Guides: OFF") },
                                leadingIcon = { Icon(Icons.Outlined.GridOn, null) },
                                onClick = { moreMenu = false; onToggleSnap() }
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!isWideScreen && doc.projectType != ProjectType.VIDEO) {
                Surface(
                    color = StudioSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CompactDockButton(
                            label = "Tools",
                            icon = Icons.Outlined.AddBox,
                            selected = compactSheet == CompactDockSheet.TOOLS
                        ) {
                            compactSheet = if (compactSheet == CompactDockSheet.TOOLS) CompactDockSheet.NONE else CompactDockSheet.TOOLS
                        }
                        CompactDockButton(
                            label = "Inspect",
                            icon = Icons.Outlined.Tune,
                            selected = compactSheet == CompactDockSheet.INSPECTOR
                        ) {
                            compactSheet = if (compactSheet == CompactDockSheet.INSPECTOR) CompactDockSheet.NONE else CompactDockSheet.INSPECTOR
                        }
                        CompactDockButton(
                            label = "Layers",
                            icon = Icons.Outlined.Layers,
                            selected = compactSheet == CompactDockSheet.LAYERS
                        ) {
                            compactSheet = if (compactSheet == CompactDockSheet.LAYERS) CompactDockSheet.NONE else CompactDockSheet.LAYERS
                        }
                        CompactDockButton(
                            label = "Photo",
                            icon = Icons.Outlined.AddPhotoAlternate,
                            selected = false,
                            onClick = onPickPhoto
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Logo Maker Variations Bar
            if (doc.projectType == ProjectType.LOGO) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurface)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(LogoVariation.entries) { _, v ->
                        FilterChip(
                            selected = doc.logoVariation == v,
                            onClick = { onSetLogoVariation(v) },
                            label = { Text(v.label) }
                        )
                    }
                }
            }

            // Multi-Page / Slide Filmstrip (Presentations, Stationery, Multi-page Designs)
            if (doc.projectType == ProjectType.PRESENTATION || doc.pages.size > 1) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurface)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(doc.pages) { idx, page ->
                        FilterChip(
                            selected = idx == editorState.activePageIndex,
                            onClick = { onSelectPage(idx) },
                            label = { Text("${idx + 1}. ${page.name}") }
                        )
                    }
                    item {
                        AssistChip(onClick = onAddPage, label = { Text("+ Slide") })
                    }
                    item {
                        AssistChip(onClick = onDuplicatePage, label = { Text("Dup") })
                    }
                    if (doc.pages.size > 1) {
                        item {
                            AssistChip(onClick = onDeletePage, label = { Text("Del") })
                        }
                    }
                }
            }

            // Main Workspace Body (Desktop 3-Pane on Wide, Canvas + Sheet on Compact)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (isWideScreen && doc.projectType != ProjectType.VIDEO) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left Sidebar: Tools & Layers
                        Surface(
                            color = StudioSurface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.width(268.dp).fillMaxHeight()
                        ) {
                            Column {
                                TabRow(selectedTabIndex = leftTab.ordinal, containerColor = StudioSurface) {
                                    SidebarTab.entries.forEach { t ->
                                        Tab(
                                            selected = leftTab == t,
                                            onClick = { leftTab = t },
                                            text = { Text(t.label) }
                                        )
                                    }
                                }
                                when (leftTab) {
                                    SidebarTab.TOOLS -> ToolsToolboxPanel(
                                        isBrushMode = editorState.isBrushMode,
                                        brushColorHex = editorState.brushColorHex,
                                        brushWidthPx = editorState.brushWidthPx,
                                        onAddText = { onAddLayer(TextLayer(text = "New Headline")) },
                                        onAddShape = { kind -> onAddLayer(ShapeLayer(kind = kind, name = kind.label)) },
                                        onAddVector = { vid -> onAddLayer(VectorIconLayer(vectorId = vid)) },
                                        onPickPhoto = onPickPhoto,
                                        onAddChart = { ck -> onAddLayer(ChartLayer(chartKind = ck)) },
                                        onToggleBrush = onToggleBrush,
                                        onUpdateBrush = onUpdateBrush,
                                        onUpdateBackground = onUpdateBackground
                                    )
                                    SidebarTab.LAYERS -> LayersAndGroupsPanel(
                                        page = currentPage,
                                        selectedLayerId = editorState.selectedLayerId,
                                        onSelectLayer = { onSelectLayer(it) },
                                        onToggleVisibility = { id -> onUpdateLayer(id) { it.withCommon(isVisible = !it.isVisible) } },
                                        onToggleLock = { id -> onUpdateLayer(id) { it.withCommon(isLocked = !it.isLocked) } },
                                        onReorder = onReorderLayer,
                                        onGroupAll = onGroupAll,
                                        onUngroup = onUngroupLayer
                                    )
                                }
                            }
                        }

                        // Central Canvas
                        DesignCanvasView(
                            doc = doc,
                            activePageIndex = editorState.activePageIndex,
                            selectedLayerId = editorState.selectedLayerId,
                            isBrushMode = editorState.isBrushMode,
                            brushColorHex = editorState.brushColorHex,
                            brushWidthPx = editorState.brushWidthPx,
                            snapEnabled = editorState.snapEnabled,
                            videoPlayheadMs = editorState.videoPlayheadMs,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onSelectLayer = onSelectLayer,
                            onDragStart = onDragStart,
                            onMoveSelectedLayer = onMoveSelectedLayer,
                            onCommitBrushStroke = { pts ->
                                onAddLayer(
                                    PathLayer(
                                        points = pts,
                                        strokeColorHex = editorState.brushColorHex,
                                        strokeWidthPx = editorState.brushWidthPx
                                    )
                                )
                            }
                        )

                        // Right Properties Inspector
                        Surface(
                            color = StudioSurface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.width(290.dp).fillMaxHeight()
                        ) {
                            LayerPropertiesInspector(
                                layer = selectedLayer,
                                onUpdateLayer = onUpdateLayer,
                                onReorder = onReorderLayer,
                                onDuplicate = onDuplicateLayer,
                                onDelete = onDeleteLayer,
                                onPickReplacementPhoto = onPickPhoto
                            )
                        }
                    }
                } else {
                    // Phone / Video Workspace
                    DesignCanvasView(
                        doc = doc,
                        activePageIndex = editorState.activePageIndex,
                        selectedLayerId = editorState.selectedLayerId,
                        isBrushMode = editorState.isBrushMode,
                        brushColorHex = editorState.brushColorHex,
                        brushWidthPx = editorState.brushWidthPx,
                        snapEnabled = editorState.snapEnabled,
                        videoPlayheadMs = editorState.videoPlayheadMs,
                        modifier = Modifier.fillMaxSize(),
                        onSelectLayer = onSelectLayer,
                        onDragStart = onDragStart,
                        onMoveSelectedLayer = onMoveSelectedLayer,
                        onCommitBrushStroke = { pts ->
                            onAddLayer(
                                PathLayer(
                                    points = pts,
                                    strokeColorHex = editorState.brushColorHex,
                                    strokeWidthPx = editorState.brushWidthPx
                                )
                            )
                        }
                    )

                    // Compact Dock Sheet Overlay
                    if (!isWideScreen && compactSheet != CompactDockSheet.NONE && doc.projectType != ProjectType.VIDEO) {
                        Surface(
                            color = StudioSurface,
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .heightIn(min = 240.dp, max = 360.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when (compactSheet) {
                                            CompactDockSheet.TOOLS -> "Add Elements & Canvas"
                                            CompactDockSheet.INSPECTOR -> "Properties & Photo FX"
                                            CompactDockSheet.LAYERS -> "Layers & Groups"
                                            CompactDockSheet.NONE -> ""
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StudioTextPrimary
                                    )
                                    IconButton(onClick = { compactSheet = CompactDockSheet.NONE }) {
                                        Icon(Icons.Filled.KeyboardArrowDown, "Collapse panel", tint = StudioTextSecondary)
                                    }
                                }
                                HorizontalDivider(color = StudioBorder)
                                when (compactSheet) {
                                    CompactDockSheet.TOOLS -> ToolsToolboxPanel(
                                        isBrushMode = editorState.isBrushMode,
                                        brushColorHex = editorState.brushColorHex,
                                        brushWidthPx = editorState.brushWidthPx,
                                        onAddText = { onAddLayer(TextLayer(text = "New Headline")); compactSheet = CompactDockSheet.NONE },
                                        onAddShape = { kind -> onAddLayer(ShapeLayer(kind = kind, name = kind.label)); compactSheet = CompactDockSheet.NONE },
                                        onAddVector = { vid -> onAddLayer(VectorIconLayer(vectorId = vid)); compactSheet = CompactDockSheet.NONE },
                                        onPickPhoto = { compactSheet = CompactDockSheet.NONE; onPickPhoto() },
                                        onAddChart = { ck -> onAddLayer(ChartLayer(chartKind = ck)); compactSheet = CompactDockSheet.NONE },
                                        onToggleBrush = { onToggleBrush(it); if (it) compactSheet = CompactDockSheet.NONE },
                                        onUpdateBrush = onUpdateBrush,
                                        onUpdateBackground = onUpdateBackground
                                    )
                                    CompactDockSheet.INSPECTOR -> LayerPropertiesInspector(
                                        layer = selectedLayer,
                                        onUpdateLayer = onUpdateLayer,
                                        onReorder = onReorderLayer,
                                        onDuplicate = onDuplicateLayer,
                                        onDelete = onDeleteLayer,
                                        onPickReplacementPhoto = onPickPhoto
                                    )
                                    CompactDockSheet.LAYERS -> LayersAndGroupsPanel(
                                        page = currentPage,
                                        selectedLayerId = editorState.selectedLayerId,
                                        onSelectLayer = onSelectLayer,
                                        onToggleVisibility = { id -> onUpdateLayer(id) { it.withCommon(isVisible = !it.isVisible) } },
                                        onToggleLock = { id -> onUpdateLayer(id) { it.withCommon(isLocked = !it.isLocked) } },
                                        onReorder = onReorderLayer,
                                        onGroupAll = onGroupAll,
                                        onUngroup = onUngroupLayer
                                    )
                                    CompactDockSheet.NONE -> Unit
                                }
                            }
                        }
                    }
                }

                // Status Toast Pill
                editorState.statusBanner?.let { msg ->
                    Surface(
                        color = StudioSurfaceHighest,
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StudioTertiary),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioTextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Bottom Multitrack Video Timeline when in Video Mode
            if (doc.projectType == ProjectType.VIDEO) {
                VideoTimelineBar(
                    timeline = doc.timeline,
                    playheadMs = editorState.videoPlayheadMs,
                    isPlaying = editorState.isVideoPlaying,
                    selectedClipId = editorState.selectedClipId,
                    onTogglePlay = onToggleVideoPlay,
                    onSeek = onSeekVideo,
                    onSelectClip = onSelectVideoClip,
                    onAddClipPhoto = onAddVideoClipPhoto,
                    onSplitAtPlayhead = onSplitVideoClip,
                    onMergeNext = onMergeNextClip,
                    onAddSubtitle = onAddSubtitle,
                    onDeleteSubtitle = onDeleteSubtitle,
                    onAddAudio = onPickAudio,
                    onToggleAudioMute = onToggleAudioMute,
                    onUpdateClip = onUpdateVideoClip,
                    onDeleteClip = onDeleteVideoClip
                )
            }
        }
    }

    if (showExportDialog) {
        ExportStudioDialog(
            doc = doc,
            exportState = exportState,
            onStartExport = onStartExport,
            onCancelExport = onCancelExport,
            onSaveToDevice = onSaveExportToDevice,
            onShareFile = onShareExportFile,
            onDismiss = {
                onClearExportState()
                showExportDialog = false
            }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = { onRename(titleInput); showRenameDialog = false }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSaveAsDialog) {
        var copyName by remember(doc.title) { mutableStateOf("${doc.title} Copy") }
        AlertDialog(
            onDismissRequest = { showSaveAsDialog = false },
            title = { Text("Save As New Project") },
            text = {
                OutlinedTextField(
                    value = copyName,
                    onValueChange = { copyName = it },
                    label = { Text("New Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = { onSaveAs(copyName); showSaveAsDialog = false }) { Text("Save Copy") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveAsDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CompactDockButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (selected) StudioTertiary else StudioTextSecondary
        )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PresentationFullscreenOverlay(
    doc: StudioDocument,
    pageIndex: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        DesignCanvasView(
            doc = doc,
            activePageIndex = pageIndex,
            selectedLayerId = null,
            isBrushMode = false,
            brushColorHex = 0xFFFFFFFF,
            brushWidthPx = 8f,
            snapEnabled = false,
            videoPlayheadMs = 0L,
            modifier = Modifier.fillMaxSize(),
            onSelectLayer = {},
            onDragStart = {},
            onMoveSelectedLayer = { _, _ -> },
            onCommitBrushStroke = {}
        )
        Surface(
            color = StudioSurface.copy(alpha = 0.9f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onPrev, enabled = pageIndex > 0) {
                    Icon(Icons.Filled.ChevronLeft, "Previous Slide")
                }
                Text("Slide ${pageIndex + 1} / ${doc.pages.size}", style = MaterialTheme.typography.labelMedium)
                IconButton(onClick = onNext, enabled = pageIndex < doc.pages.lastIndex) {
                    Icon(Icons.Filled.ChevronRight, "Next Slide")
                }
                IconButton(onClick = onExit) {
                    Icon(Icons.Filled.Close, "Exit Slideshow", tint = StudioSecondary)
                }
            }
        }
    }
}
