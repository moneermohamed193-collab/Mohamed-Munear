package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BuiltInLibrary
import com.example.data.ProjectSummary
import com.example.data.RecoveryEntry
import com.example.engine.PhotoProcessor
import com.example.model.CanvasPreset
import com.example.model.ProjectType
import com.example.model.TemplateItem
import com.example.ui.theme.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsHubScreen(
    strings: StudioStrings,
    projects: List<ProjectSummary>,
    latestRecovery: RecoveryEntry?,
    searchQuery: String,
    isWideScreen: Boolean,
    onCreateFromPreset: (CanvasPreset, String?) -> Unit,
    onCreateCustom: (String, Int, Int, ProjectType) -> Unit,
    onUseTemplate: (TemplateItem) -> Unit,
    onLaunchQuickTool: (String) -> Unit,
    onOpenProject: (String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onExportJson: (String) -> Unit,
    onImportJson: () -> Unit,
    onRecoverSession: () -> Unit,
    onDismissRecovery: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    var showNewDialog by remember { mutableStateOf(false) }
    var deleteConfirmId by remember { mutableStateOf<String?>(null) }

    val filteredTemplates = remember(searchQuery) {
        if (searchQuery.isBlank()) BuiltInLibrary.templates
        else BuiltInLibrary.templates.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.category.label.contains(searchQuery, ignoreCase = true)
        }
    }
    val filteredProjects = remember(projects, searchQuery) {
        if (searchQuery.isBlank()) projects
        else projects.filter { it.title.contains(searchQuery, ignoreCase = true) }
    }

    val quickTools = remember(strings) {
        listOf(
            Triple("remove_bg", strings.toolRemoveBg, Icons.Filled.AutoFixHigh),
            Triple("enhance_photo", strings.toolEnhancePhoto, Icons.Filled.WbSunny),
            Triple("crop_resize", strings.toolCropResize, Icons.Filled.Crop),
            Triple("quick_video", strings.toolQuickVideo, Icons.Filled.VideoLibrary),
            Triple("design_logo", strings.toolDesignLogo, Icons.Filled.Hexagon),
            Triple("infographic", strings.toolInfographic, Icons.Filled.BarChart)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
    ) {
        // Center Main Content
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("hub_lazy_column"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Hero Banner matching Creativo Studio visual design
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWideScreen) 216.dp else 196.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, StudioBorder, RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_hero),
                        contentDescription = "Creativo Studio Hero",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xEE0B1020),
                                        Color(0xB816193A),
                                        Color(0x442A1B54)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = buildAnnotatedString {
                                    append(strings.heroTitlePrefix)
                                    withStyle(SpanStyle(color = StudioGold, fontWeight = FontWeight.ExtraBold)) {
                                        append(strings.heroBrandGold)
                                    }
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = StudioTextPrimary,
                                maxLines = 2
                            )
                            Text(
                                text = strings.heroSubtitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioTextSecondary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showNewDialog = true },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioGold,
                                    contentColor = StudioOnGold
                                ),
                                modifier = Modifier.testTag("new_project_button")
                            ) {
                                Text(strings.heroCta, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = onImportJson,
                                shape = RoundedCornerShape(50),
                                border = androidx.compose.foundation.BorderStroke(1.dp, StudioGold.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                                modifier = Modifier.testTag("import_json_button")
                            ) {
                                Icon(Icons.Outlined.FileOpen, null, modifier = Modifier.size(17.dp), tint = StudioGold)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.importJson)
                            }
                        }
                    }
                }
            }

            // Automatic Recovery Banner
            if (latestRecovery != null) {
                item {
                    Surface(
                        color = StudioGoldContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StudioGold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Restore, null, tint = StudioGold)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.recoveryBannerTitle, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                                Text(latestRecovery.title, style = MaterialTheme.typography.bodySmall, color = StudioGold)
                            }
                            TextButton(
                                onClick = onRecoverSession,
                                modifier = Modifier.testTag("recover_session_button")
                            ) {
                                Text(strings.recoverAction, color = StudioGold, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = onDismissRecovery) {
                                Icon(Icons.Filled.Close, "Dismiss", tint = StudioTextSecondary)
                            }
                        }
                    }
                }
            }

            // Compact-only Quick Tools Horizontal Row
            if (!isWideScreen) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeaderBar(title = strings.quickTools, actionLabel = null, onAction = {})
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickTools) { (id, label, icon) ->
                                Surface(
                                    onClick = { onLaunchQuickTool(id) },
                                    color = StudioSurfaceElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                                    modifier = Modifier.testTag("quick_tool_$id")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(icon, null, tint = StudioGold, modifier = Modifier.size(18.dp))
                                        Text(label, style = MaterialTheme.typography.labelLarge, color = StudioTextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Start Here Gradient Studio Cards (matching the 6 cards in the reference image)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeaderBar(title = strings.startHere, actionLabel = null, onAction = {})

                    val startCards = listOf(
                        StartHereSpec(
                            title = strings.navDesignEditor,
                            testTag = "mode_graphic_design",
                            icon = Icons.Filled.Edit,
                            startColor = TileDesignStart,
                            endColor = TileDesignEnd,
                            preset = BuiltInLibrary.canvasPresets[0]
                        ),
                        StartHereSpec(
                            title = strings.navPhotoEditor,
                            testTag = "mode_photo_studio",
                            icon = Icons.Filled.Photo,
                            startColor = TilePhotoStart,
                            endColor = TilePhotoEnd,
                            preset = BuiltInLibrary.canvasPresets[6]
                        ),
                        StartHereSpec(
                            title = strings.navLogoMaker,
                            testTag = "mode_logo_maker",
                            icon = Icons.Filled.WorkspacePremium,
                            startColor = TileLogoStart,
                            endColor = TileLogoEnd,
                            preset = BuiltInLibrary.canvasPresets[5]
                        ),
                        StartHereSpec(
                            title = strings.navVideoMaker,
                            testTag = "mode_video_editor",
                            icon = Icons.Filled.Movie,
                            startColor = TileVideoStart,
                            endColor = TileVideoEnd,
                            preset = BuiltInLibrary.canvasPresets[7]
                        ),
                        StartHereSpec(
                            title = strings.navPresentations,
                            testTag = "mode_presentations",
                            icon = Icons.Filled.Slideshow,
                            startColor = TileSlidesStart,
                            endColor = TileSlidesEnd,
                            preset = BuiltInLibrary.canvasPresets[4]
                        ),
                        StartHereSpec(
                            title = strings.navCollage,
                            testTag = "mode_collage",
                            icon = Icons.Filled.DashboardCustomize,
                            startColor = TileCollageStart,
                            endColor = TileCollageEnd,
                            preset = BuiltInLibrary.canvasPresets[8]
                        )
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(startCards) { card ->
                            StartHereGradientTile(
                                spec = card,
                                onClick = { onCreateFromPreset(card.preset, null) }
                            )
                        }
                    }
                }
            }

            // Ready-to-Use Templates Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeaderBar(
                        title = strings.readyTemplates,
                        actionLabel = strings.viewAll,
                        onAction = onOpenTemplates
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredTemplates) { tpl ->
                            ReadyTemplateCard(
                                template = tpl,
                                onClick = { onUseTemplate(tpl) }
                            )
                        }
                    }
                }
            }

            // Recent Projects Section
            item {
                SectionHeaderBar(
                    title = "${strings.recentProjects} (${filteredProjects.size})",
                    actionLabel = null,
                    onAction = {}
                )
            }

            if (filteredProjects.isEmpty()) {
                item {
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(18.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Palette, null, tint = StudioGold, modifier = Modifier.size(40.dp))
                            Text(strings.emptyProjectsTitle, style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                            Text(strings.emptyProjectsSub, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                        }
                    }
                }
            } else {
                val cols = if (isWideScreen) 3 else 2
                val rows = filteredProjects.chunked(cols)
                items(rows) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { proj ->
                            ProjectCard(
                                project = proj,
                                modifier = Modifier.weight(1f),
                                onOpen = { onOpenProject(proj.id) },
                                onDuplicate = { onDuplicateProject(proj.id) },
                                onExportJson = { onExportJson(proj.id) },
                                onDelete = { deleteConfirmId = proj.id }
                            )
                        }
                        repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Trailing Quick Tools Panel on Wide Screens (matching the attached reference image)
        if (isWideScreen) {
            Surface(
                color = StudioSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                modifier = Modifier
                    .width(236.dp)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Bolt, null, tint = StudioGold, modifier = Modifier.size(20.dp))
                            Text(strings.quickTools, style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                        }

                        quickTools.forEach { (id, label, icon) ->
                            Surface(
                                onClick = { onLaunchQuickTool(id) },
                                color = StudioSurfaceElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_tool_$id")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(StudioSurfaceHighest),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, null, tint = StudioGold, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StudioTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Offline Pro Edition Card (genuine offline utility, no fake subscription)
                    Surface(
                        color = StudioGoldContainer.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(18.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StudioGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.WorkspacePremium, null, tint = StudioGold, modifier = Modifier.size(28.dp))
                            Text(
                                text = strings.fullEditionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioGold
                            )
                            Text(
                                text = strings.fullEditionSub,
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextSecondary
                            )
                            Button(
                                onClick = onOpenTemplates,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioGold,
                                    contentColor = StudioOnGold
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.fullEditionCta, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog) {
        NewProjectDialog(
            onDismiss = { showNewDialog = false },
            onCreatePreset = { preset, title ->
                showNewDialog = false
                onCreateFromPreset(preset, title)
            },
            onCreateCustom = { title, w, h, type ->
                showNewDialog = false
                onCreateCustom(title, w, h, type)
            }
        )
    }

    deleteConfirmId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteConfirmId = null },
            title = { Text(if (strings.isArabic) "حذف المشروع؟" else "Delete Project?") },
            text = {
                Text(
                    if (strings.isArabic) "سيتم حذف المشروع وصورته المصغرة نهائياً من التخزين المحلي."
                    else "This permanently removes the local project and thumbnail from SQLite."
                )
            },
            confirmButton = {
                Button(
                    onClick = { onDeleteProject(id); deleteConfirmId = null },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioError)
                ) { Text(if (strings.isArabic) "حذف" else "Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmId = null }) {
                    Text(if (strings.isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@Composable
fun CreativoHexLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val hexPath = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            lineTo(w * 0.88f, h * 0.28f)
            lineTo(w * 0.88f, h * 0.72f)
            lineTo(w * 0.50f, h * 0.94f)
            lineTo(w * 0.12f, h * 0.72f)
            lineTo(w * 0.12f, h * 0.28f)
            close()
        }
        drawPath(
            path = hexPath,
            color = StudioGold,
            style = Stroke(width = w * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val innerPath = Path().apply {
            moveTo(w * 0.64f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.28f)
            lineTo(w * 0.32f, h * 0.39f)
            lineTo(w * 0.32f, h * 0.61f)
            lineTo(w * 0.50f, h * 0.72f)
            lineTo(w * 0.64f, h * 0.64f)
        }
        drawPath(
            path = innerPath,
            color = StudioGold,
            style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun SectionHeaderBar(
    title: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(StudioGold)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = StudioTextPrimary
            )
        }
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = StudioGold)
                Spacer(Modifier.width(2.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = StudioGold, modifier = Modifier.size(16.dp))
            }
        }
    }
}

private data class StartHereSpec(
    val title: String,
    val testTag: String,
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
    val preset: CanvasPreset
)

@Composable
private fun StartHereGradientTile(
    spec: StartHereSpec,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .size(width = 148.dp, height = 108.dp)
            .testTag(spec.testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(spec.startColor, spec.endColor)))
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .align(Alignment.CenterEnd)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(spec.icon, contentDescription = spec.title, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ReadyTemplateCard(
    template: TemplateItem,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = StudioSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
        modifier = Modifier
            .width(156.dp)
            .testTag("hub_template_${template.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp)
                    .background(Color(template.previewBgHex)),
                contentAlignment = Alignment.Center
            ) {
                val resId = template.previewDrawable?.let { PhotoProcessor.resolveDrawableId(it) } ?: 0
                if (resId != 0) {
                    Image(
                        painter = painterResource(resId),
                        contentDescription = template.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(template.previewAccentHex))
                        )
                        Text(
                            text = template.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(template.previewAccentHex),
                            maxLines = 1
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = template.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = template.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioGold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ProjectCard(
    project: ProjectSummary,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onExportJson: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val dateStr = remember(project.updatedAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(project.updatedAt))
    }

    Surface(
        onClick = onOpen,
        color = StudioSurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
        modifier = modifier.testTag("project_card_${project.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .background(StudioBg)
            ) {
                val thumbFile = project.thumbnailPath?.let { File(it) }
                if (thumbFile != null && thumbFile.exists()) {
                    AsyncImage(
                        model = thumbFile,
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Image, null, tint = StudioTextMuted, modifier = Modifier.size(32.dp))
                    }
                }
                Surface(
                    color = StudioBg.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                ) {
                    Text(
                        text = project.projectType.shortLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioGold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.widthPx}×${project.heightPx} • $dateStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextMuted,
                        maxLines = 1
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, "Project actions", tint = StudioTextSecondary)
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Open") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null) },
                            onClick = { menuExpanded = false; onOpen() }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                            onClick = { menuExpanded = false; onDuplicate() }
                        )
                        DropdownMenuItem(
                            text = { Text("Export .creativo.json") },
                            leadingIcon = { Icon(Icons.Outlined.DataObject, null) },
                            onClick = { menuExpanded = false; onExportJson() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = StudioError) },
                            leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = StudioError) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreatePreset: (CanvasPreset, String?) -> Unit,
    onCreateCustom: (String, Int, Int, ProjectType) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var useCustom by remember { mutableStateOf(false) }
    var customW by remember { mutableStateOf("1080") }
    var customH by remember { mutableStateOf("1080") }
    var customType by remember { mutableStateOf(ProjectType.DESIGN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Offline Project") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !useCustom, onClick = { useCustom = false }, label = { Text("Presets") })
                    FilterChip(selected = useCustom, onClick = { useCustom = true }, label = { Text("Custom Size") })
                }
                if (!useCustom) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.height(240.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(BuiltInLibrary.canvasPresets) { preset ->
                            Surface(
                                onClick = { onCreatePreset(preset, title.takeIf { it.isNotBlank() }) },
                                color = StudioSurfaceHighest,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StudioTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioGold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customW,
                            onValueChange = { customW = it.filter(Char::isDigit) },
                            label = { Text("Width (px)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customH,
                            onValueChange = { customH = it.filter(Char::isDigit) },
                            label = { Text("Height (px)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ProjectType.entries) { pt ->
                            FilterChip(selected = customType == pt, onClick = { customType = pt }, label = { Text(pt.shortLabel) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (useCustom) {
                Button(onClick = {
                    val w = customW.toIntOrNull() ?: 1080
                    val h = customH.toIntOrNull() ?: 1080
                    onCreateCustom(title.ifBlank { "Custom Design" }, w, h, customType)
                }) { Text("Create") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
