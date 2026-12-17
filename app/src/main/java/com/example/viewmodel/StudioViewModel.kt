package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.engine.CanvasRenderer
import com.example.engine.VideoExportEngine
import com.example.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.File
import java.util.UUID

enum class StudioDestination {
    HUB, TEMPLATES, BRAND_CENTER, ASSETS, EDITOR
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val format: ExportFormat, val progress: Float, val status: String) : ExportUiState
    data class Success(val format: ExportFormat, val file: File, val message: String) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

data class EditorUiState(
    val document: StudioDocument? = null,
    val activePageIndex: Int = 0,
    val selectedLayerId: String? = null,
    val selectedClipId: String? = null,
    val isBrushMode: Boolean = false,
    val brushColorHex: Long = 0xFF22D3EE,
    val brushWidthPx: Float = 10f,
    val snapEnabled: Boolean = true,
    val isPresentationMode: Boolean = false,
    val isVideoPlaying: Boolean = false,
    val videoPlayheadMs: Long = 0L,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val statusBanner: String? = null
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = StudioDatabase.getInstance(application).studioDao()
    private val repository = StudioRepository(application, dao)

    val projects: StateFlow<List<ProjectSummary>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val brandKits: StateFlow<List<BrandKit>> = repository.brandKits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestRecovery: StateFlow<RecoveryEntry?> = repository.latestRecovery
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _destination = MutableStateFlow(StudioDestination.HUB)
    val destination: StateFlow<StudioDestination> = _destination.asStateFlow()

    private val _language = MutableStateFlow(com.example.ui.AppLanguage.ARABIC)
    val language: StateFlow<com.example.ui.AppLanguage> = _language.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _editor = MutableStateFlow(EditorUiState())
    val editor: StateFlow<EditorUiState> = _editor.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val undoStack = ArrayDeque<StudioDocument>()
    private val redoStack = ArrayDeque<StudioDocument>()
    private var autoSaveJob: Job? = null
    private var playbackJob: Job? = null
    private var exportJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun toggleLanguage() {
        _language.value = if (_language.value == com.example.ui.AppLanguage.ARABIC) {
            com.example.ui.AppLanguage.ENGLISH
        } else {
            com.example.ui.AppLanguage.ARABIC
        }
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun launchQuickTool(toolId: String) {
        when (toolId) {
            "remove_bg" -> {
                val doc = StudioDocument(
                    title = if (_language.value == com.example.ui.AppLanguage.ARABIC) "إزالة الخلفية" else "Background Cutout",
                    projectType = ProjectType.PHOTO,
                    widthPx = 1080,
                    heightPx = 1350,
                    pages = listOf(
                        CanvasPage(
                            name = "Cutout",
                            backgroundColorHex = 0x00000000,
                            layers = listOf(
                                ImageLayer(
                                    name = "Subject Photo",
                                    x = 0.08f, y = 0.10f, width = 0.84f, height = 0.80f,
                                    bundledDrawableName = "img_template_social_art",
                                    adjustments = PhotoAdjustments(removeBackground = true, bgRemovalTolerance = 45f)
                                )
                            )
                        )
                    )
                )
                openDocumentInEditor(doc, saveImmediately = true)
            }
            "enhance_photo" -> {
                val doc = StudioDocument(
                    title = if (_language.value == com.example.ui.AppLanguage.ARABIC) "تحسين الصورة" else "Photo Enhance",
                    projectType = ProjectType.PHOTO,
                    widthPx = 1080,
                    heightPx = 1350,
                    pages = listOf(
                        CanvasPage(
                            name = "Enhanced",
                            backgroundColorHex = 0xFF0E1015,
                            layers = listOf(
                                ImageLayer(
                                    name = "Enhanced Photo",
                                    x = 0.06f, y = 0.08f, width = 0.88f, height = 0.84f,
                                    bundledDrawableName = "img_template_poster_art",
                                    adjustments = PhotoAdjustments(
                                        filter = PhotoFilterPreset.VIVID,
                                        contrast = 1.15f,
                                        saturation = 1.25f
                                    )
                                )
                            )
                        )
                    )
                )
                openDocumentInEditor(doc, saveImmediately = true)
            }
            "crop_resize" -> createProjectFromPreset(BuiltInLibrary.canvasPresets[6], "Crop & Resize")
            "quick_video" -> createProjectFromPreset(BuiltInLibrary.canvasPresets[7], null)
            "design_logo" -> createProjectFromPreset(BuiltInLibrary.canvasPresets[5], null)
            "infographic" -> createProjectFromTemplate(
                BuiltInLibrary.templates.first { it.category == TemplateCategory.INFOGRAPHIC }
            )
        }
    }

    fun navigateTo(dest: StudioDestination) {
        if (dest != StudioDestination.EDITOR) {
            stopVideoPlayback()
        }
        _destination.value = dest
    }

    // --- Project Management ---

    fun createProjectFromPreset(preset: CanvasPreset, customTitle: String? = null) {
        val doc = when (preset.projectType) {
            ProjectType.VIDEO -> BuiltInLibrary.createNewVideoProject(customTitle ?: preset.name)
            ProjectType.LOGO -> BuiltInLibrary.createNewLogoProject(customTitle ?: preset.name, brandKits.value.firstOrNull())
            ProjectType.PHOTO -> StudioDocument(
                title = customTitle ?: "Photo Edit",
                projectType = ProjectType.PHOTO,
                widthPx = preset.widthPx,
                heightPx = preset.heightPx,
                pages = listOf(
                    CanvasPage(
                        name = "Photo Canvas",
                        backgroundColorHex = 0xFF0E1015,
                        layers = listOf(
                            ImageLayer(
                                name = "Studio Photo",
                                x = 0.06f, y = 0.08f, width = 0.88f, height = 0.84f,
                                bundledDrawableName = "img_template_social_art"
                            )
                        )
                    )
                )
            )
            ProjectType.PRESENTATION -> BuiltInLibrary.templates.first { it.category == TemplateCategory.PRESENTATION }
                .builder().copy(id = UUID.randomUUID().toString(), title = customTitle ?: "New Presentation")
            ProjectType.COLLAGE -> BuiltInLibrary.templates.first { it.category == TemplateCategory.COLLAGE }
                .builder().copy(id = UUID.randomUUID().toString(), title = customTitle ?: "Photo Collage")
            ProjectType.DESIGN -> StudioDocument(
                title = customTitle ?: preset.name,
                projectType = ProjectType.DESIGN,
                widthPx = preset.widthPx,
                heightPx = preset.heightPx,
                pages = listOf(
                    CanvasPage(
                        name = "Page 1",
                        backgroundColorHex = 0xFF151821,
                        layers = listOf(
                            ShapeLayer(
                                name = "Hero Frame",
                                kind = ShapeKind.ROUNDED_RECT,
                                x = 0.10f, y = 0.14f, width = 0.80f, height = 0.72f,
                                fillColorHex = 0xFF1E2333
                            ),
                            TextLayer(
                                name = "Headline",
                                text = "CREATIVO STUDIO",
                                fontId = "space_grotesk",
                                fontSizeSp = 48f,
                                colorHex = 0xFFFFFFFF,
                                x = 0.14f, y = 0.42f, width = 0.72f, height = 0.16f
                            )
                        )
                    )
                )
            )
        }
        openDocumentInEditor(doc, saveImmediately = true)
    }

    fun createProjectFromTemplate(template: TemplateItem) {
        val now = System.currentTimeMillis()
        val doc = template.builder().copy(
            id = UUID.randomUUID().toString(),
            createdAt = now,
            updatedAt = now
        )
        openDocumentInEditor(doc, saveImmediately = true)
    }

    fun createCustomProject(title: String, widthPx: Int, heightPx: Int, type: ProjectType) {
        val preset = CanvasPreset(
            id = "custom",
            name = title.ifBlank { "Custom Canvas" },
            subtitle = "$widthPx × $heightPx px",
            widthPx = widthPx.coerceIn(128, 4096),
            heightPx = heightPx.coerceIn(128, 4096),
            projectType = type
        )
        createProjectFromPreset(preset, title.ifBlank { "Custom Canvas" })
    }

    fun openProject(projectId: String) {
        viewModelScope.launch {
            val loaded = repository.loadDocument(projectId) ?: return@launch
            openDocumentInEditor(loaded, saveImmediately = false)
        }
    }

    fun recoverLatestSession() {
        val rec = latestRecovery.value ?: return
        viewModelScope.launch {
            runCatching { DocumentJsonCodec.fromJson(rec.documentJson) }
                .onSuccess { doc ->
                    openDocumentInEditor(doc, saveImmediately = true)
                    repository.clearRecovery(rec.projectId)
                }
        }
    }

    fun dismissRecovery() {
        val rec = latestRecovery.value ?: return
        viewModelScope.launch {
            repository.clearRecovery(rec.projectId)
        }
    }

    private fun openDocumentInEditor(doc: StudioDocument, saveImmediately: Boolean) {
        undoStack.clear()
        redoStack.clear()
        stopVideoPlayback()
        _editor.value = EditorUiState(
            document = doc,
            activePageIndex = 0,
            selectedLayerId = doc.pages.firstOrNull()?.layers?.lastOrNull()?.id,
            selectedClipId = doc.timeline.clips.firstOrNull()?.id,
            canUndo = false,
            canRedo = false,
            hasUnsavedChanges = false
        )
        _destination.value = StudioDestination.EDITOR
        if (saveImmediately) {
            saveCurrentProject(showToast = false)
        }
    }

    fun saveCurrentProject(showToast: Boolean = true) {
        val doc = _editor.value.document ?: return
        viewModelScope.launch {
            val thumb = withContext(Dispatchers.Default) {
                val maxSide = 360
                val scale = minOf(maxSide.toFloat() / doc.widthPx, maxSide.toFloat() / doc.heightPx)
                val tw = (doc.widthPx * scale).toInt().coerceIn(80, maxSide)
                val th = (doc.heightPx * scale).toInt().coerceIn(80, maxSide)
                CanvasRenderer.renderPageBitmap(getApplication(), doc, 0, tw, th)
            }
            val saved = repository.saveDocument(doc, thumb)
            thumb.recycle()
            _editor.update {
                it.copy(
                    document = saved,
                    hasUnsavedChanges = false,
                    statusBanner = if (showToast) "Saved locally" else it.statusBanner
                )
            }
        }
    }

    fun saveAsNewProject(newTitle: String) {
        val doc = _editor.value.document ?: return
        viewModelScope.launch {
            val thumb = withContext(Dispatchers.Default) {
                CanvasRenderer.renderPageBitmap(getApplication(), doc, 0, 320, 320)
            }
            val copyDoc = repository.saveAsNewProject(doc, newTitle, thumb)
            thumb.recycle()
            _editor.update {
                it.copy(
                    document = copyDoc,
                    hasUnsavedChanges = false,
                    statusBanner = "Saved as \"${copyDoc.title}\""
                )
            }
        }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch {
            repository.duplicateProject(projectId)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            if (_editor.value.document?.id == projectId) {
                _editor.value = EditorUiState()
                _destination.value = StudioDestination.HUB
            }
        }
    }

    fun exportProjectJsonToUri(projectId: String, targetUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val doc = if (_editor.value.document?.id == projectId) {
                _editor.value.document
            } else {
                repository.loadDocument(projectId)
            } ?: return@launch
            val json = repository.exportProjectJson(doc)
            getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }
        }
    }

    fun importProjectFromUri(uri: Uri) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader().readText()
                }
            } ?: return@launch
            runCatching {
                val imported = repository.importProjectJson(text)
                openDocumentInEditor(imported, saveImmediately = true)
            }
        }
    }

    // --- Document Mutation + Undo/Redo + Auto-save ---

    private fun commitDocumentChange(
        recordUndo: Boolean = true,
        transform: (StudioDocument) -> StudioDocument
    ) {
        val current = _editor.value.document ?: return
        val next = transform(current).copy(updatedAt = System.currentTimeMillis())
        if (next == current) return

        if (recordUndo) {
            undoStack.addLast(current)
            if (undoStack.size > 40) undoStack.removeFirst()
            redoStack.clear()
        }

        _editor.update {
            it.copy(
                document = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                hasUnsavedChanges = true
            )
        }
        scheduleAutoSave(next)
    }

    private fun scheduleAutoSave(doc: StudioDocument) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            repository.saveRecoverySnapshot(doc)
            delay(1400)
            saveCurrentProject(showToast = false)
        }
    }

    fun undo() {
        val current = _editor.value.document ?: return
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(current)
        _editor.update {
            it.copy(
                document = prev,
                activePageIndex = it.activePageIndex.coerceIn(0, prev.pages.lastIndex),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                hasUnsavedChanges = true
            )
        }
        scheduleAutoSave(prev)
    }

    fun redo() {
        val current = _editor.value.document ?: return
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(current)
        _editor.update {
            it.copy(
                document = next,
                activePageIndex = it.activePageIndex.coerceIn(0, next.pages.lastIndex),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                hasUnsavedChanges = true
            )
        }
        scheduleAutoSave(next)
    }

    fun renameActiveDocument(newTitle: String) {
        if (newTitle.isBlank()) return
        commitDocumentChange { it.copy(title = newTitle.trim()) }
    }

    fun toggleSnap() {
        _editor.update { it.copy(snapEnabled = !it.snapEnabled) }
    }

    fun setBrushMode(enabled: Boolean) {
        _editor.update { it.copy(isBrushMode = enabled) }
    }

    fun updateBrushStyle(colorHex: Long? = null, widthPx: Float? = null) {
        _editor.update {
            it.copy(
                brushColorHex = colorHex ?: it.brushColorHex,
                brushWidthPx = widthPx ?: it.brushWidthPx
            )
        }
    }

    fun clearStatusBanner() {
        _editor.update { it.copy(statusBanner = null) }
    }

    // --- Layer Selection & Manipulation ---

    fun selectLayer(layerId: String?) {
        _editor.update { it.copy(selectedLayerId = layerId) }
    }

    private fun updateCurrentPage(recordUndo: Boolean = true, transform: (CanvasPage) -> CanvasPage) {
        val pageIdx = _editor.value.activePageIndex
        commitDocumentChange(recordUndo) { doc ->
            val pages = doc.pages.toMutableList()
            if (pageIdx in pages.indices) {
                pages[pageIdx] = transform(pages[pageIdx])
            }
            doc.copy(pages = pages)
        }
    }

    fun addLayer(layer: DesignLayer) {
        updateCurrentPage { page ->
            page.copy(layers = page.layers + layer)
        }
        _editor.update { it.copy(selectedLayerId = layer.id, isBrushMode = false) }
    }

    fun addImageFromUri(uri: Uri) {
        runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val doc = _editor.value.document
        if (doc?.projectType == ProjectType.VIDEO) {
            addVideoClipFromImage(uri.toString())
            return
        }
        addLayer(
            ImageLayer(
                name = "Imported Photo",
                x = 0.12f,
                y = 0.16f,
                width = 0.76f,
                height = 0.56f,
                imageUri = uri.toString()
            )
        )
    }

    fun updateLayer(layerId: String, recordUndo: Boolean = true, transform: (DesignLayer) -> DesignLayer) {
        updateCurrentPage(recordUndo) { page ->
            page.copy(
                layers = page.layers.map { if (it.id == layerId) transform(it) else it }
            )
        }
    }

    fun moveSelectedLayerBy(dxNormalized: Float, dyNormalized: Float, recordUndo: Boolean = false) {
        val selectedId = _editor.value.selectedLayerId ?: return
        val snap = _editor.value.snapEnabled
        updateCurrentPage(recordUndo) { page ->
            val target = page.layers.find { it.id == selectedId } ?: return@updateCurrentPage page
            if (target.isLocked) return@updateCurrentPage page
            val groupId = target.groupId
            val idsToMove = if (groupId != null) {
                page.layers.filter { it.groupId == groupId }.map { it.id }.toSet()
            } else setOf(selectedId)

            page.copy(
                layers = page.layers.map { l ->
                    if (l.id in idsToMove) {
                        var nx = (l.x + dxNormalized).coerceIn(-0.4f, 0.95f)
                        var ny = (l.y + dyNormalized).coerceIn(-0.4f, 0.95f)
                        if (snap && l.id == selectedId) {
                            val centerX = nx + l.width / 2f
                            val centerY = ny + l.height / 2f
                            if (kotlin.math.abs(centerX - 0.5f) < 0.018f) nx = 0.5f - l.width / 2f
                            if (kotlin.math.abs(centerY - 0.5f) < 0.018f) ny = 0.5f - l.height / 2f
                            if (kotlin.math.abs(nx) < 0.015f) nx = 0f
                            if (kotlin.math.abs(ny) < 0.015f) ny = 0f
                        }
                        l.withCommon(x = nx, y = ny)
                    } else l
                }
            )
        }
    }

    fun snapshotForUndoBeforeDrag() {
        val current = _editor.value.document ?: return
        undoStack.addLast(current)
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
        _editor.update { it.copy(canUndo = true, canRedo = false) }
    }

    fun reorderLayer(layerId: String, bringForward: Boolean) {
        updateCurrentPage { page ->
            val list = page.layers.toMutableList()
            val idx = list.indexOfFirst { it.id == layerId }
            if (idx == -1) return@updateCurrentPage page
            val targetIdx = if (bringForward) (idx + 1).coerceAtMost(list.lastIndex) else (idx - 1).coerceAtLeast(0)
            if (idx != targetIdx) {
                val item = list.removeAt(idx)
                list.add(targetIdx, item)
            }
            page.copy(layers = list)
        }
    }

    fun duplicateLayer(layerId: String) {
        val page = _editor.value.document?.pages?.getOrNull(_editor.value.activePageIndex) ?: return
        val orig = page.layers.find { it.id == layerId } ?: return
        val newId = UUID.randomUUID().toString()
        val copy: DesignLayer = when (orig) {
            is TextLayer -> orig.copy(id = newId, name = "${orig.name} Copy", x = orig.x + 0.04f, y = orig.y + 0.04f)
            is ShapeLayer -> orig.copy(id = newId, name = "${orig.name} Copy", x = orig.x + 0.04f, y = orig.y + 0.04f)
            is ImageLayer -> orig.copy(id = newId, name = "${orig.name} Copy", x = orig.x + 0.04f, y = orig.y + 0.04f)
            is VectorIconLayer -> orig.copy(id = newId, name = "${orig.name} Copy", x = orig.x + 0.04f, y = orig.y + 0.04f)
            is PathLayer -> orig.copy(id = newId, name = "${orig.name} Copy")
            is ChartLayer -> orig.copy(id = newId, name = "${orig.name} Copy", x = orig.x + 0.04f, y = orig.y + 0.04f)
        }
        addLayer(copy)
    }

    fun deleteLayer(layerId: String) {
        updateCurrentPage { page ->
            val remaining = page.layers.filterNot { it.id == layerId }
            page.copy(layers = remaining)
        }
        _editor.update { state ->
            if (state.selectedLayerId == layerId) {
                val fallback = state.document?.pages?.getOrNull(state.activePageIndex)?.layers?.lastOrNull()?.id
                state.copy(selectedLayerId = fallback)
            } else state
        }
    }

    fun groupAllUnlockedLayers() {
        val gid = UUID.randomUUID().toString()
        updateCurrentPage { page ->
            val group = LayerGroup(id = gid, name = "Group ${page.groups.size + 1}")
            page.copy(
                groups = page.groups + group,
                layers = page.layers.map { if (!it.isLocked) it.withCommon(groupId = gid) else it }
            )
        }
        _editor.update { it.copy(statusBanner = "Layers grouped — drag moves group together") }
    }

    fun ungroupLayer(layerId: String) {
        updateCurrentPage { page ->
            val target = page.layers.find { it.id == layerId } ?: return@updateCurrentPage page
            val gid = target.groupId ?: return@updateCurrentPage page
            page.copy(
                layers = page.layers.map { if (it.groupId == gid) it.withCommon(groupId = null) else it },
                groups = page.groups.filterNot { it.id == gid }
            )
        }
    }

    fun updatePageBackground(startHex: Long, endHex: Long?) {
        updateCurrentPage { it.copy(backgroundColorHex = startHex, gradientEndColorHex = endHex) }
    }

    // --- Pages / Slides (Presentations & Multi-page Documents) ---

    fun selectPage(index: Int) {
        val doc = _editor.value.document ?: return
        val clamped = index.coerceIn(0, doc.pages.lastIndex)
        _editor.update {
            it.copy(
                activePageIndex = clamped,
                selectedLayerId = doc.pages[clamped].layers.lastOrNull()?.id
            )
        }
    }

    fun addPage() {
        val doc = _editor.value.document ?: return
        val newPage = CanvasPage(
            name = "Slide ${doc.pages.size + 1}",
            backgroundColorHex = doc.pages.lastOrNull()?.backgroundColorHex ?: 0xFF151821,
            layers = listOf(
                TextLayer(
                    name = "Slide Title",
                    text = "Slide ${doc.pages.size + 1}",
                    x = 0.1f, y = 0.15f, width = 0.8f, height = 0.18f
                )
            )
        )
        commitDocumentChange { it.copy(pages = it.pages + newPage) }
        selectPage(doc.pages.size)
    }

    fun duplicateCurrentPage() {
        val doc = _editor.value.document ?: return
        val idx = _editor.value.activePageIndex
        val page = doc.pages.getOrNull(idx) ?: return
        val cloned = page.copy(
            id = UUID.randomUUID().toString(),
            name = "${page.name} Copy",
            layers = page.layers.map { l ->
                val nid = UUID.randomUUID().toString()
                when (l) {
                    is TextLayer -> l.copy(id = nid)
                    is ShapeLayer -> l.copy(id = nid)
                    is ImageLayer -> l.copy(id = nid)
                    is VectorIconLayer -> l.copy(id = nid)
                    is PathLayer -> l.copy(id = nid)
                    is ChartLayer -> l.copy(id = nid)
                }
            }
        )
        commitDocumentChange { d ->
            val list = d.pages.toMutableList()
            list.add(idx + 1, cloned)
            d.copy(pages = list)
        }
        selectPage(idx + 1)
    }

    fun deleteCurrentPage() {
        val doc = _editor.value.document ?: return
        if (doc.pages.size <= 1) return
        val idx = _editor.value.activePageIndex
        commitDocumentChange { d ->
            d.copy(pages = d.pages.filterIndexed { i, _ -> i != idx })
        }
        selectPage((idx - 1).coerceAtLeast(0))
    }

    fun setPresentationMode(enabled: Boolean) {
        _editor.update { it.copy(isPresentationMode = enabled) }
    }

    fun updatePageTransition(transition: SlideTransition) {
        updateCurrentPage { it.copy(transition = transition) }
    }

    // --- Video Editor Timeline ---

    fun selectVideoClip(clipId: String?) {
        _editor.update { it.copy(selectedClipId = clipId) }
    }

    fun seekVideo(ms: Long) {
        val total = _editor.value.document?.timeline?.totalDurationMs ?: 1000L
        _editor.update { it.copy(videoPlayheadMs = ms.coerceIn(0L, total)) }
    }

    fun toggleVideoPlayback() {
        if (_editor.value.isVideoPlaying) {
            stopVideoPlayback()
        } else {
            val total = _editor.value.document?.timeline?.totalDurationMs ?: 1000L
            _editor.update { it.copy(isVideoPlaying = true) }
            playbackJob = viewModelScope.launch {
                while (isActive) {
                    delay(42) // ~24fps preview
                    _editor.update { state ->
                        val nextMs = state.videoPlayheadMs + 42L
                        state.copy(videoPlayheadMs = if (nextMs >= total) 0L else nextMs)
                    }
                }
            }
        }
    }

    fun stopVideoPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        _editor.update { it.copy(isVideoPlaying = false) }
    }

    fun addVideoClipFromImage(uri: String? = null, drawableName: String? = "img_template_social_art", title: String = "Scene Clip") {
        commitDocumentChange { doc ->
            val lastEnd = doc.timeline.clips.maxOfOrNull { it.startMs + (it.durationMs / it.speed).toLong() } ?: 0L
            val newClip = VideoClip(
                title = title,
                startMs = lastEnd,
                durationMs = 2500L,
                sourceUri = uri,
                bundledDrawableName = if (uri == null) drawableName else null,
                overlayHeadline = "NEW SCENE"
            )
            doc.copy(timeline = doc.timeline.copy(clips = doc.timeline.clips + newClip))
        }
    }

    fun updateVideoClip(clipId: String, transform: (VideoClip) -> VideoClip) {
        commitDocumentChange { doc ->
            val updated = doc.timeline.clips.map { if (it.id == clipId) transform(it) else it }
            doc.copy(timeline = doc.timeline.copy(clips = reflowClipStarts(updated)))
        }
    }

    fun splitClipAtPlayhead() {
        val doc = _editor.value.document ?: return
        val playhead = _editor.value.videoPlayheadMs
        val target = doc.timeline.clips.find { clip ->
            val end = clip.startMs + (clip.durationMs / clip.speed).toLong()
            playhead in (clip.startMs + 250L) until (end - 250L)
        } ?: doc.timeline.clips.find { it.id == _editor.value.selectedClipId } ?: return

        val effectiveDur = (target.durationMs / target.speed).toLong()
        val splitPoint = if (playhead in (target.startMs + 200L) until (target.startMs + effectiveDur - 200L)) {
            ((playhead - target.startMs) * target.speed).toLong()
        } else {
            target.durationMs / 2L
        }
        if (splitPoint < 300L || target.durationMs - splitPoint < 300L) return

        val left = target.copy(durationMs = splitPoint, title = "${target.title} A")
        val right = target.copy(
            id = UUID.randomUUID().toString(),
            durationMs = target.durationMs - splitPoint,
            title = "${target.title} B"
        )
        commitDocumentChange { d ->
            val list = d.timeline.clips.flatMap { if (it.id == target.id) listOf(left, right) else listOf(it) }
            d.copy(timeline = d.timeline.copy(clips = reflowClipStarts(list)))
        }
        _editor.update { it.copy(selectedClipId = right.id, statusBanner = "Clip split into 2 segments") }
    }

    fun mergeClipWithNext(clipId: String) {
        val doc = _editor.value.document ?: return
        val clips = doc.timeline.clips
        val idx = clips.indexOfFirst { it.id == clipId }
        if (idx == -1 || idx >= clips.lastIndex) return
        val first = clips[idx]
        val second = clips[idx + 1]
        val merged = first.copy(
            durationMs = first.durationMs + second.durationMs,
            title = "${first.title}+"
        )
        commitDocumentChange { d ->
            val list = d.timeline.clips.toMutableList()
            list[idx] = merged
            list.removeAt(idx + 1)
            d.copy(timeline = d.timeline.copy(clips = reflowClipStarts(list)))
        }
        _editor.update { it.copy(statusBanner = "Adjacent clips merged") }
    }

    fun deleteClip(clipId: String) {
        commitDocumentChange { d ->
            if (d.timeline.clips.size <= 1) return@commitDocumentChange d
            val list = d.timeline.clips.filterNot { it.id == clipId }
            d.copy(timeline = d.timeline.copy(clips = reflowClipStarts(list)))
        }
    }

    private fun reflowClipStarts(clips: List<VideoClip>): List<VideoClip> {
        var cursor = 0L
        return clips.map { c ->
            val updated = c.copy(startMs = cursor)
            cursor += (c.durationMs / c.speed).toLong().coerceAtLeast(300L)
            updated
        }
    }

    fun addSubtitleAtPlayhead(text: String) {
        if (text.isBlank()) return
        val start = _editor.value.videoPlayheadMs
        val sub = SubtitleItem(text = text.trim(), startMs = start, endMs = start + 2500L)
        commitDocumentChange { d ->
            d.copy(timeline = d.timeline.copy(subtitles = d.timeline.subtitles + sub))
        }
    }

    fun deleteSubtitle(subId: String) {
        commitDocumentChange { d ->
            d.copy(timeline = d.timeline.copy(subtitles = d.timeline.subtitles.filterNot { it.id == subId }))
        }
    }

    fun addAudioTrackFromUri(uri: Uri, name: String) {
        runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val audio = AudioClip(title = name, sourceUri = uri.toString(), startMs = 0L, durationMs = 6000L)
        commitDocumentChange { d ->
            d.copy(timeline = d.timeline.copy(audioClips = d.timeline.audioClips + audio))
        }
    }

    fun toggleAudioMute(audioId: String) {
        commitDocumentChange { d ->
            d.copy(
                timeline = d.timeline.copy(
                    audioClips = d.timeline.audioClips.map {
                        if (it.id == audioId) it.copy(isMuted = !it.isMuted) else it
                    }
                )
            )
        }
    }

    // --- Brand Center & Logo Maker ---

    fun saveBrandKit(kit: BrandKit) {
        viewModelScope.launch {
            repository.saveBrandKit(kit)
        }
    }

    fun deleteBrandKit(kitId: String) {
        viewModelScope.launch {
            repository.deleteBrandKit(kitId)
        }
    }

    fun applyBrandKitToActiveDoc(kit: BrandKit) {
        updateCurrentPage { page ->
            val updatedLayers = page.layers.mapIndexed { index, layer ->
                when (layer) {
                    is TextLayer -> layer.copy(
                        fontId = if (index == 0 || layer.fontSizeSp >= 36f) kit.headingFontId else kit.bodyFontId,
                        colorHex = if (index % 2 == 0) 0xFFFFFFFF else kit.accentColorHex
                    )
                    is ShapeLayer -> layer.copy(
                        fillColorHex = if (index % 2 == 0) kit.primaryColorHex else kit.secondaryColorHex
                    )
                    is VectorIconLayer -> layer.copy(
                        vectorId = kit.logoVectorId,
                        fillColorHex = kit.secondaryColorHex
                    )
                    else -> layer
                }
            }
            page.copy(backgroundColorHex = kit.neutralColorHex, layers = updatedLayers)
        }
        commitDocumentChange(recordUndo = false) { it.copy(brandKitId = kit.id) }
        _editor.update { it.copy(statusBanner = "Applied \"${kit.name}\" Brand Kit") }
    }

    fun setLogoVariation(variation: LogoVariation) {
        commitDocumentChange { it.copy(logoVariation = variation) }
    }

    fun generateStationeryFromBrand(kit: BrandKit) {
        val doc = BuiltInLibrary.createStationeryProject(kit)
        openDocumentInEditor(doc, saveImmediately = true)
    }

    // --- Export Engine ---

    fun startExport(format: ExportFormat, transparentBg: Boolean = false, scale: Float = 1f) {
        val doc = _editor.value.document ?: return
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(format, 0.1f, "Preparing ${format.label}...")
            val exportsDir = File(getApplication<Application>().filesDir, "exports").apply { mkdirs() }
            val safeName = doc.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "creativo_export" }
            val outFile = File(exportsDir, "${safeName}_${System.currentTimeMillis()}.${format.extension}")

            val result = runCatching {
                when (format) {
                    ExportFormat.PNG, ExportFormat.JPG, ExportFormat.WEBP -> {
                        _exportState.value = ExportUiState.Exporting(format, 0.45f, "Rendering high-res canvas...")
                        withContext(Dispatchers.Default) {
                            CanvasRenderer.exportImageFile(
                                getApplication(), doc, _editor.value.activePageIndex,
                                format, outFile, scale, transparentBg
                            )
                        }
                    }
                    ExportFormat.SVG -> {
                        _exportState.value = ExportUiState.Exporting(format, 0.55f, "Serializing vector paths...")
                        withContext(Dispatchers.IO) {
                            val svg = CanvasRenderer.exportSvgString(doc, _editor.value.activePageIndex)
                            outFile.writeText(svg, Charsets.UTF_8)
                            outFile
                        }
                    }
                    ExportFormat.PDF -> {
                        _exportState.value = ExportUiState.Exporting(format, 0.5f, "Composing ${doc.pages.size} PDF page(s)...")
                        withContext(Dispatchers.Default) {
                            CanvasRenderer.exportPdfFile(getApplication(), doc, outFile)
                        }
                    }
                    ExportFormat.MP4, ExportFormat.WEBM, ExportFormat.GIF -> {
                        VideoExportEngine.exportVideoOrGif(getApplication(), doc, format, outFile) { prog ->
                            _exportState.value = ExportUiState.Exporting(
                                format,
                                prog,
                                "Encoding ${format.label} (${(prog * 100).toInt()}%)..."
                            )
                        }.getOrThrow()
                    }
                }
            }

            _exportState.value = result.fold(
                onSuccess = { file ->
                    ExportUiState.Success(
                        format = format,
                        file = file,
                        message = "Exported ${file.name} (${file.length() / 1024} KB)"
                    )
                },
                onFailure = { err ->
                    ExportUiState.Error(err.localizedMessage ?: "Export failed for ${format.label}")
                }
            )
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        _exportState.value = ExportUiState.Idle
    }

    fun clearExportState() {
        _exportState.value = ExportUiState.Idle
    }

    fun copyFileToUri(sourceFile: File, targetUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                sourceFile.inputStream().use { it.copyTo(out) }
            }
        }
    }

    fun buildShareIntent(file: File, mimeType: String): Intent {
        val ctx = getApplication<Application>()
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
