package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BuiltInLibrary
import com.example.engine.PhotoProcessor
import com.example.engine.VectorLibrary
import com.example.model.*
import com.example.ui.theme.*
import java.util.UUID

@Composable
fun TemplatesLibraryScreen(
    isWideScreen: Boolean,
    onUseTemplate: (TemplateItem) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(TemplateCategory.ALL) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(selectedCategory, query) {
        BuiltInLibrary.templates.filter { tpl ->
            (selectedCategory == TemplateCategory.ALL || tpl.category == selectedCategory) &&
                (query.isBlank() || tpl.title.contains(query, ignoreCase = true) ||
                    tpl.category.label.contains(query, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Offline Templates Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = StudioTextPrimary
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search social, posters, CV, decks, collages...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TemplateCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        }

        val cols = if (isWideScreen) 3 else 2
        val rows = filtered.chunked(cols)
        items(rows) { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { tpl ->
                    TemplateCard(
                        template = tpl,
                        modifier = Modifier.weight(1f),
                        onClick = { onUseTemplate(tpl) }
                    )
                }
                repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: TemplateItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = StudioSurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
        modifier = modifier.testTag("template_${template.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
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
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(template.previewAccentHex))
                        )
                        Text(
                            text = template.category.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(template.previewAccentHex)
                        )
                    }
                }
                Surface(
                    color = StudioBg.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = template.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextPrimary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = template.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = StudioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tap to customize offline",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTertiary
                )
            }
        }
    }
}

@Composable
fun BrandCenterScreen(
    brandKits: List<BrandKit>,
    hasActiveDoc: Boolean,
    onSaveBrandKit: (BrandKit) -> Unit,
    onDeleteBrandKit: (String) -> Unit,
    onApplyBrandToDoc: (BrandKit) -> Unit,
    onGenerateStationery: (BrandKit) -> Unit,
    onCreateBrandLogo: (BrandKit) -> Unit
) {
    var selectedKitId by remember(brandKits) {
        mutableStateOf(brandKits.firstOrNull()?.id)
    }
    val activeKit = brandKits.find { it.id == selectedKitId } ?: brandKits.firstOrNull()
    var editingKit by remember(activeKit) { mutableStateOf(activeKit ?: BrandKit()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Brand Center",
                        style = MaterialTheme.typography.headlineMedium,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "Manage palettes, typography, emblems & stationery",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                }
                FilledTonalButton(
                    onClick = {
                        val fresh = BrandKit(
                            id = UUID.randomUUID().toString(),
                            name = "New Brand ${brandKits.size + 1}"
                        )
                        onSaveBrandKit(fresh)
                        selectedKitId = fresh.id
                    },
                    modifier = Modifier.testTag("add_brand_kit_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Kit")
                }
            }
        }

        // Brand Kit selector pills
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(brandKits) { kit ->
                    FilterChip(
                        selected = kit.id == editingKit.id,
                        onClick = {
                            selectedKitId = kit.id
                            editingKit = kit
                        },
                        label = { Text(kit.name) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(kit.primaryColorHex))
                            )
                        }
                    )
                }
            }
        }

        // Identity Card
        item {
            Surface(
                color = StudioSurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = editingKit.name,
                        onValueChange = { editingKit = editingKit.copy(name = it) },
                        label = { Text("Brand Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editingKit.tagline,
                        onValueChange = { editingKit = editingKit.copy(tagline = it) },
                        label = { Text("Tagline") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Brand Color Palette", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    BrandColorPickerRow("Primary", editingKit.primaryColorHex) {
                        editingKit = editingKit.copy(primaryColorHex = it)
                    }
                    BrandColorPickerRow("Secondary", editingKit.secondaryColorHex) {
                        editingKit = editingKit.copy(secondaryColorHex = it)
                    }
                    BrandColorPickerRow("Accent", editingKit.accentColorHex) {
                        editingKit = editingKit.copy(accentColorHex = it)
                    }
                    BrandColorPickerRow("Surface Neutral", editingKit.neutralColorHex) {
                        editingKit = editingKit.copy(neutralColorHex = it)
                    }

                    Text("Brand Typography Pairing", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    Text("Heading Font", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudioFontOption.entries) { font ->
                            FilterChip(
                                selected = editingKit.headingFontId == font.id,
                                onClick = { editingKit = editingKit.copy(headingFontId = font.id) },
                                label = { Text(font.displayName, fontFamily = font.composeFamily) }
                            )
                        }
                    }

                    Text("Brand Vector Emblem", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VectorLibrary.vectors) { vec ->
                            val isSel = editingKit.logoVectorId == vec.id
                            Surface(
                                onClick = { editingKit = editingKit.copy(logoVectorId = vec.id) },
                                color = if (isSel) StudioPrimaryContainer else StudioSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSel) StudioPrimary else StudioBorder
                                ),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawPath(
                                            path = vec.buildAndroidPath(size.width, size.height).asComposePath(),
                                            color = Color(editingKit.secondaryColorHex)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = editingKit.guidelines,
                        onValueChange = { editingKit = editingKit.copy(guidelines = it) },
                        label = { Text("Brand Guidelines Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSaveBrandKit(editingKit) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_brand_kit_button")
                        ) {
                            Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Brand Kit")
                        }
                        if (brandKits.size > 1) {
                            OutlinedButton(onClick = { onDeleteBrandKit(editingKit.id) }) {
                                Icon(Icons.Outlined.Delete, null, tint = StudioError)
                            }
                        }
                    }
                }
            }
        }

        // Brand Actions
        item {
            Surface(
                color = StudioSurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Brand Generators", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                onSaveBrandKit(editingKit)
                                onGenerateStationery(editingKit)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("generate_stationery_button")
                        ) {
                            Icon(Icons.Outlined.Badge, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Business Stationery")
                        }
                        FilledTonalButton(
                            onClick = {
                                onSaveBrandKit(editingKit)
                                onCreateBrandLogo(editingKit)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Verified, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Brand Logo")
                        }
                    }
                    if (hasActiveDoc) {
                        Button(
                            onClick = {
                                onSaveBrandKit(editingKit)
                                onApplyBrandToDoc(editingKit)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSecondary)
                        ) {
                            Text("Apply Brand Kit to Active Design")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandColorPickerRow(
    label: String,
    currentHex: Long,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BuiltInLibrary.colorSwatches) { hex ->
                val isSelected = hex == currentHex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) StudioTertiary else StudioBorder,
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

@Composable
fun AssetLibraryScreen(
    hasActiveDoc: Boolean,
    onInsertVector: (String) -> Unit,
    onInsertShape: (ShapeKind) -> Unit,
    onInsertSticker: (String, Long, Long) -> Unit,
    onInsertIllustration: (String) -> Unit,
    onApplyBackground: (Long, Long?) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Local Asset Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = StudioTextPrimary
                )
                Text(
                    text = if (hasActiveDoc) "Tap any asset to insert directly into your active canvas"
                    else "Built-in offline fonts, vectors, shapes, backgrounds & stickers",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary
                )
            }
        }

        // Bundled Fonts
        item {
            Text("Bundled Typefaces", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioFontOption.entries.forEach { font ->
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = font.displayName,
                                fontFamily = font.composeFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = StudioTextPrimary
                            )
                            Text(
                                text = "TTF • OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTertiary
                            )
                        }
                    }
                }
            }
        }

        // Vector Icons
        item {
            Text("Vector Emblems", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(VectorLibrary.vectors) { vec ->
                    Surface(
                        onClick = { onInsertVector(vec.id) },
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.size(86.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(modifier = Modifier.size(40.dp)) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawPath(
                                        path = vec.buildAndroidPath(size.width, size.height).asComposePath(),
                                        color = StudioSecondary
                                    )
                                }
                            }
                            Text(
                                text = vec.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Shapes
        item {
            Text("Geometric Shapes", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ShapeKind.entries) { kind ->
                    AssistChip(
                        onClick = { onInsertShape(kind) },
                        label = { Text(kind.label) },
                        leadingIcon = { Icon(Icons.Outlined.Category, null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }

        // Stickers
        item {
            Text("Studio Stickers", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(BuiltInLibrary.stickerPresets) { (label, bg, fg) ->
                    Surface(
                        onClick = { onInsertSticker(label, bg, fg) },
                        color = Color(bg),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = label,
                            color = Color(fg),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Illustrations
        item {
            Text("Bundled Illustrations", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    "img_template_poster_art" to "Bauhaus Print",
                    "img_template_social_art" to "3D Sculpture",
                    "img_studio_hero" to "Glass Spectrum"
                ).forEach { (name, title) ->
                    Surface(
                        onClick = { onInsertIllustration(name) },
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(110.dp)
                    ) {
                        Box {
                            Image(
                                painter = painterResource(PhotoProcessor.resolveDrawableId(name)),
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = StudioBg.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextPrimary,
                                    modifier = Modifier.padding(6.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Backgrounds
        item {
            Text("Background Palettes", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(BuiltInLibrary.studioBackgrounds) { (name, colors) ->
                    val brush = if (colors.second != null) {
                        Brush.linearGradient(listOf(Color(colors.first), Color(colors.second!!)))
                    } else {
                        Brush.linearGradient(listOf(Color(colors.first), Color(colors.first)))
                    }
                    Surface(
                        onClick = { onApplyBackground(colors.first, colors.second) },
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.size(width = 104.dp, height = 72.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize().background(brush)) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (colors.first == 0xFFFFFFFFL || colors.first == 0xFFF8F5EE) Color.Black else Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
