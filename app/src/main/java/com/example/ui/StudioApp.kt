package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.BuiltInLibrary
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.StudioDestination
import com.example.viewmodel.StudioViewModel
import java.io.File

@Composable
fun StudioApp(viewModel: StudioViewModel = viewModel()) {
    val context = LocalContext.current
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val brandKits by viewModel.brandKits.collectAsStateWithLifecycle()
    val latestRecovery by viewModel.latestRecovery.collectAsStateWithLifecycle()
    val editorState by viewModel.editor.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()

    val strings = remember(language) { stringsFor(language) }
    val layoutDir = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    var showSettingsDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { viewModel.addImageFromUri(it) }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.addAudioTrackFromUri(it, "Imported Audio") }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.importProjectFromUri(it) }
    }

    var pendingJsonProjectId by remember { mutableStateOf<String?>(null) }
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val pid = pendingJsonProjectId
        if (uri != null && pid != null) {
            viewModel.exportProjectJsonToUri(pid, uri)
        }
        pendingJsonProjectId = null
    }

    var pendingSaveFile by remember { mutableStateOf<File?>(null) }
    val saveExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        val f = pendingSaveFile
        if (uri != null && f != null) {
            viewModel.copyFileToUri(f, uri)
        }
        pendingSaveFile = null
    }

    CreativoStudioTheme(isArabic = language == AppLanguage.ARABIC) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StudioBg)
            ) {
                val isWideScreen = maxWidth >= 700.dp

                if (destination == StudioDestination.EDITOR && editorState.document != null) {
                    EditorWorkspaceScreen(
                        editorState = editorState,
                        exportState = exportState,
                        isWideScreen = isWideScreen,
                        onBack = {
                            viewModel.saveCurrentProject(showToast = false)
                            viewModel.navigateTo(StudioDestination.HUB)
                        },
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onSave = { viewModel.saveCurrentProject(showToast = true) },
                        onSaveAs = viewModel::saveAsNewProject,
                        onRename = viewModel::renameActiveDocument,
                        onToggleSnap = viewModel::toggleSnap,
                        onPickPhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        onAddLayer = viewModel::addLayer,
                        onSelectLayer = viewModel::selectLayer,
                        onDragStart = viewModel::snapshotForUndoBeforeDrag,
                        onMoveSelectedLayer = { dx, dy -> viewModel.moveSelectedLayerBy(dx, dy) },
                        onUpdateLayer = { id, fn -> viewModel.updateLayer(id, transform = fn) },
                        onReorderLayer = viewModel::reorderLayer,
                        onDuplicateLayer = viewModel::duplicateLayer,
                        onDeleteLayer = viewModel::deleteLayer,
                        onGroupAll = viewModel::groupAllUnlockedLayers,
                        onUngroupLayer = viewModel::ungroupLayer,
                        onToggleBrush = viewModel::setBrushMode,
                        onUpdateBrush = viewModel::updateBrushStyle,
                        onUpdateBackground = viewModel::updatePageBackground,
                        onSelectPage = viewModel::selectPage,
                        onAddPage = viewModel::addPage,
                        onDuplicatePage = viewModel::duplicateCurrentPage,
                        onDeletePage = viewModel::deleteCurrentPage,
                        onTogglePresentationMode = viewModel::setPresentationMode,
                        onSetLogoVariation = viewModel::setLogoVariation,
                        onToggleVideoPlay = viewModel::toggleVideoPlayback,
                        onSeekVideo = viewModel::seekVideo,
                        onSelectVideoClip = viewModel::selectVideoClip,
                        onAddVideoClipPhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onSplitVideoClip = viewModel::splitClipAtPlayhead,
                        onMergeNextClip = viewModel::mergeClipWithNext,
                        onAddSubtitle = viewModel::addSubtitleAtPlayhead,
                        onDeleteSubtitle = viewModel::deleteSubtitle,
                        onUpdateVideoClip = viewModel::updateVideoClip,
                        onDeleteVideoClip = viewModel::deleteClip,
                        onToggleAudioMute = viewModel::toggleAudioMute,
                        onStartExport = viewModel::startExport,
                        onCancelExport = viewModel::cancelExport,
                        onSaveExportToDevice = { file, _ ->
                            pendingSaveFile = file
                            saveExportLauncher.launch(file.name)
                        },
                        onShareExportFile = { file, fmt ->
                            val intent = viewModel.buildShareIntent(file, fmt.mimeType)
                            context.startActivity(android.content.Intent.createChooser(intent, "Share Export"))
                        },
                        onClearExportState = viewModel::clearExportState,
                        onClearStatusBanner = viewModel::clearStatusBanner
                    )
                    return@BoxWithConstraints
                }

                // Top Header Bar + Sidebar (Wide) / Bottom Nav (Compact)
                val bottomNavItems = listOf(
                    Triple(StudioDestination.HUB, strings.navHome, Icons.Filled.Home to Icons.Outlined.Home),
                    Triple(StudioDestination.TEMPLATES, strings.navTemplates, Icons.Filled.GridView to Icons.Outlined.GridView),
                    Triple(StudioDestination.BRAND_CENTER, strings.navBrandCenter, Icons.Filled.Palette to Icons.Outlined.Palette),
                    Triple(StudioDestination.ASSETS, strings.navLibrary, Icons.Filled.Folder to Icons.Outlined.Folder)
                )

                Scaffold(
                    containerColor = StudioBg,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        StudioTopHeaderBar(
                            strings = strings,
                            language = language,
                            searchQuery = searchQuery,
                            isWideScreen = isWideScreen,
                            onSearchChange = viewModel::updateSearchQuery,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onOpenSettings = { showSettingsDialog = true },
                            onOpenHelp = { showHelpDialog = true }
                        )
                    },
                    bottomBar = {
                        if (!isWideScreen) {
                            NavigationBar(containerColor = StudioSurface) {
                                bottomNavItems.forEach { (dest, label, icons) ->
                                    val selected = destination == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.navigateTo(dest) },
                                        icon = { Icon(if (selected) icons.first else icons.second, label) },
                                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // Wide Desktop/Tablet Navigation Sidebar matching reference mockup
                        if (isWideScreen) {
                            WideStudioSidebar(
                                strings = strings,
                                currentDest = destination,
                                onNavigate = viewModel::navigateTo,
                                onLaunchPreset = { idx -> viewModel.createProjectFromPreset(BuiltInLibrary.canvasPresets[idx], null) },
                                onOpenSettings = { showSettingsDialog = true },
                                onOpenHelp = { showHelpDialog = true }
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (destination) {
                                StudioDestination.HUB -> ProjectsHubScreen(
                                    strings = strings,
                                    projects = projects,
                                    latestRecovery = latestRecovery,
                                    searchQuery = searchQuery,
                                    isWideScreen = isWideScreen,
                                    onCreateFromPreset = viewModel::createProjectFromPreset,
                                    onCreateCustom = viewModel::createCustomProject,
                                    onUseTemplate = viewModel::createProjectFromTemplate,
                                    onLaunchQuickTool = viewModel::launchQuickTool,
                                    onOpenProject = viewModel::openProject,
                                    onDuplicateProject = viewModel::duplicateProject,
                                    onDeleteProject = viewModel::deleteProject,
                                    onExportJson = { pid ->
                                        pendingJsonProjectId = pid
                                        exportJsonLauncher.launch("project_${pid.take(6)}.creativo.json")
                                    },
                                    onImportJson = {
                                        importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                                    },
                                    onRecoverSession = viewModel::recoverLatestSession,
                                    onDismissRecovery = viewModel::dismissRecovery,
                                    onOpenTemplates = { viewModel.navigateTo(StudioDestination.TEMPLATES) }
                                )

                                StudioDestination.TEMPLATES -> TemplatesLibraryScreen(
                                    isWideScreen = isWideScreen,
                                    onUseTemplate = viewModel::createProjectFromTemplate
                                )

                                StudioDestination.BRAND_CENTER -> BrandCenterScreen(
                                    brandKits = brandKits,
                                    hasActiveDoc = editorState.document != null,
                                    onSaveBrandKit = viewModel::saveBrandKit,
                                    onDeleteBrandKit = viewModel::deleteBrandKit,
                                    onApplyBrandToDoc = viewModel::applyBrandKitToActiveDoc,
                                    onGenerateStationery = viewModel::generateStationeryFromBrand,
                                    onCreateBrandLogo = { kit ->
                                        viewModel.createProjectFromPreset(
                                            BuiltInLibrary.canvasPresets[5],
                                            "${kit.name} Logo"
                                        )
                                    }
                                )

                                StudioDestination.ASSETS -> AssetLibraryScreen(
                                    hasActiveDoc = editorState.document != null,
                                    onInsertVector = { vecId ->
                                        ensureDocThenAdd(viewModel, editorState.document) {
                                            viewModel.addLayer(VectorIconLayer(vectorId = vecId))
                                        }
                                    },
                                    onInsertShape = { kind ->
                                        ensureDocThenAdd(viewModel, editorState.document) {
                                            viewModel.addLayer(ShapeLayer(kind = kind, name = kind.label))
                                        }
                                    },
                                    onInsertSticker = { label, bg, fg ->
                                        ensureDocThenAdd(viewModel, editorState.document) {
                                            viewModel.addLayer(
                                                ShapeLayer(
                                                    name = "$label Badge",
                                                    kind = ShapeKind.PILL,
                                                    x = 0.25f, y = 0.42f, width = 0.50f, height = 0.11f,
                                                    fillColorHex = bg
                                                )
                                            )
                                            viewModel.addLayer(
                                                TextLayer(
                                                    name = label,
                                                    text = label,
                                                    fontId = "bebas",
                                                    fontSizeSp = 36f,
                                                    colorHex = fg,
                                                    x = 0.26f, y = 0.44f, width = 0.48f, height = 0.08f
                                                )
                                            )
                                        }
                                    },
                                    onInsertIllustration = { drawable ->
                                        ensureDocThenAdd(viewModel, editorState.document) {
                                            viewModel.addLayer(ImageLayer(name = "Studio Art", bundledDrawableName = drawable))
                                        }
                                    },
                                    onApplyBackground = { s, e ->
                                        if (editorState.document == null) {
                                            viewModel.createProjectFromPreset(BuiltInLibrary.canvasPresets[0], "Studio Design")
                                        }
                                        viewModel.updatePageBackground(s, e)
                                        viewModel.navigateTo(StudioDestination.EDITOR)
                                    }
                                )

                                StudioDestination.EDITOR -> Unit
                            }
                        }
                    }
                }
            }

            if (showSettingsDialog) {
                AlertDialog(
                    onDismissRequest = { showSettingsDialog = false },
                    title = { Text(strings.settingsTitle) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (strings.isArabic) "اللغة (العربية / EN)" else "Language (AR / EN)")
                                FilledTonalButton(onClick = viewModel::toggleLanguage) {
                                    Text(language.label)
                                }
                            }
                            Text(
                                text = if (strings.isArabic)
                                    "المشاريع المحفوظة: ${projects.size} • الحفظ التلقائي واسترداد الجلسات مفعّل محلياً عبر SQLite."
                                else
                                    "Local projects: ${projects.size} • Auto-save & crash recovery active via offline SQLite.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = { showSettingsDialog = false }) {
                            Text(if (strings.isArabic) "إغلاق" else "Done")
                        }
                    }
                )
            }

            if (showHelpDialog) {
                AlertDialog(
                    onDismissRequest = { showHelpDialog = false },
                    title = { Text(strings.helpTitle) },
                    text = {
                        Text(
                            text = if (strings.isArabic)
                                "• جميع أدوات التصميم وتحرير الصور والفيديو والشعارات والعروض التقديمية تعمل محلياً 100% بدون إنترنت.\n• استخدم زر (ابدأ الآن) أو الأدوات السريعة للإنشاء الفوري.\n• صدّر تصاميمك بصيغ PNG, JPG, WebP, SVG, PDF, GIF, MP4, WebM."
                            else
                                "• Graphic design, photo retouching, vector logos, slides, and video editing run 100% offline.\n• Tap Start Now or Quick Tools to launch directly.\n• Export to PNG, JPG, WebP, SVG, PDF, GIF, MP4, or WebM locally.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        Button(onClick = { showHelpDialog = false }) {
                            Text(if (strings.isArabic) "حسناً" else "Got it")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun StudioTopHeaderBar(
    strings: StudioStrings,
    language: AppLanguage,
    searchQuery: String,
    isWideScreen: Boolean,
    onSearchChange: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit
) {
    Surface(
        color = StudioSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Brand Logo Mark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CreativoHexLogoMark(modifier = Modifier.size(32.dp))
                Column {
                    Text(
                        text = "CREATIVO",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "STUDIO",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioGold
                    )
                }
            }

            if (isWideScreen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = StudioTextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = StudioSurfaceElevated,
                        unfocusedContainerColor = StudioSurfaceElevated,
                        focusedBorderColor = StudioGold,
                        unfocusedBorderColor = StudioBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("top_search_input")
                )
            } else {
                Spacer(Modifier.weight(1f))
            }

            // Language Switcher Pill
            Surface(
                onClick = onToggleLanguage,
                color = StudioSurfaceElevated,
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.testTag("language_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Language, null, tint = StudioGold, modifier = Modifier.size(16.dp))
                    Text(language.label, style = MaterialTheme.typography.labelLarge, color = StudioTextPrimary)
                }
            }

            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("settings_button")) {
                Icon(Icons.Outlined.Settings, strings.navSettings, tint = StudioTextSecondary)
            }
            IconButton(onClick = onOpenHelp, modifier = Modifier.testTag("help_button")) {
                Icon(Icons.AutoMirrored.Outlined.HelpOutline, strings.navHelp, tint = StudioTextSecondary)
            }
        }
    }
}

@Composable
private fun WideStudioSidebar(
    strings: StudioStrings,
    currentDest: StudioDestination,
    onNavigate: (StudioDestination) -> Unit,
    onLaunchPreset: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit
) {
    Surface(
        color = StudioSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
        modifier = Modifier
            .width(224.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    SidebarNavRow(strings.navHome, Icons.Filled.Home, currentDest == StudioDestination.HUB) {
                        onNavigate(StudioDestination.HUB)
                    }
                    SidebarNavRow(strings.navTemplates, Icons.Outlined.GridView, currentDest == StudioDestination.TEMPLATES) {
                        onNavigate(StudioDestination.TEMPLATES)
                    }
                    SidebarNavRow(strings.navDesignEditor, Icons.Outlined.EditNote, false) {
                        onLaunchPreset(0)
                    }
                    SidebarNavRow(strings.navPhotoEditor, Icons.Outlined.Photo, false) {
                        onLaunchPreset(6)
                    }
                    SidebarNavRow(strings.navVideoMaker, Icons.Outlined.VideoCameraBack, false) {
                        onLaunchPreset(7)
                    }
                    SidebarNavRow(strings.navLogoMaker, Icons.Outlined.AutoAwesome, false) {
                        onLaunchPreset(5)
                    }
                    SidebarNavRow(strings.navBrandCenter, Icons.Outlined.Palette, currentDest == StudioDestination.BRAND_CENTER) {
                        onNavigate(StudioDestination.BRAND_CENTER)
                    }
                    SidebarNavRow(strings.navPresentations, Icons.Outlined.Slideshow, false) {
                        onLaunchPreset(4)
                    }
                    SidebarNavRow(strings.navCollage, Icons.Outlined.DashboardCustomize, false) {
                        onLaunchPreset(8)
                    }
                    SidebarNavRow(strings.navLibrary, Icons.Outlined.Folder, currentDest == StudioDestination.ASSETS) {
                        onNavigate(StudioDestination.ASSETS)
                    }
                    HorizontalDivider(color = StudioBorder, modifier = Modifier.padding(vertical = 8.dp))
                    SidebarNavRow(strings.navSettings, Icons.Outlined.Settings, false, onOpenSettings)
                    SidebarNavRow(strings.navHelp, Icons.AutoMirrored.Outlined.HelpOutline, false, onOpenHelp)
                }
            }

            // Bottom Offline Badge matching reference image
            Surface(
                color = StudioSurfaceElevated,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, StudioGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.WorkspacePremium, null, tint = StudioGold, modifier = Modifier.size(22.dp))
                    Text(strings.offlineBadgeTitle, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, null, tint = StudioSuccess, modifier = Modifier.size(14.dp))
                        Text(strings.offlineBadgeSub, style = MaterialTheme.typography.labelSmall, color = StudioSuccess)
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarNavRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) StudioGoldContainer else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, StudioGold.copy(alpha = 0.45f)) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) StudioGold else StudioTextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) StudioGold else StudioTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun ensureDocThenAdd(
    viewModel: StudioViewModel,
    existing: StudioDocument?,
    action: () -> Unit
) {
    if (existing == null) {
        viewModel.createProjectFromPreset(BuiltInLibrary.canvasPresets[0], "Asset Composition")
    } else {
        viewModel.navigateTo(StudioDestination.EDITOR)
    }
    action()
}
