package com.example.data

import android.content.Context
import android.graphics.Bitmap
import com.example.model.BrandKit
import com.example.model.DocumentJsonCodec
import com.example.model.ProjectType
import com.example.model.StudioDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ProjectSummary(
    val id: String,
    val title: String,
    val projectType: ProjectType,
    val widthPx: Int,
    val heightPx: Int,
    val thumbnailPath: String?,
    val brandKitId: String?,
    val createdAt: Long,
    val updatedAt: Long
)

data class RecoveryEntry(
    val projectId: String,
    val title: String,
    val documentJson: String,
    val savedAt: Long
)

class StudioRepository(
    private val context: Context,
    private val dao: StudioDao
) {
    private val thumbsDir: File by lazy {
        File(context.filesDir, "thumbnails").apply { mkdirs() }
    }

    val projects: Flow<List<ProjectSummary>> = dao.observeProjects().map { list ->
        list.map { entity ->
            ProjectSummary(
                id = entity.id,
                title = entity.title,
                projectType = runCatching { ProjectType.valueOf(entity.projectType) }.getOrDefault(ProjectType.DESIGN),
                widthPx = entity.widthPx,
                heightPx = entity.heightPx,
                thumbnailPath = entity.thumbnailPath,
                brandKitId = entity.brandKitId,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt
            )
        }
    }

    val brandKits: Flow<List<BrandKit>> = dao.observeBrandKits().map { list ->
        list.map { e ->
            BrandKit(
                id = e.id,
                name = e.name,
                tagline = e.tagline,
                primaryColorHex = e.primaryColorHex,
                secondaryColorHex = e.secondaryColorHex,
                accentColorHex = e.accentColorHex,
                neutralColorHex = e.neutralColorHex,
                headingFontId = e.headingFontId,
                bodyFontId = e.bodyFontId,
                logoVectorId = e.logoVectorId,
                guidelines = e.guidelines,
                updatedAt = e.updatedAt
            )
        }
    }

    val latestRecovery: Flow<RecoveryEntry?> = dao.observeLatestRecovery().map { rec ->
        rec?.let { RecoveryEntry(it.projectId, it.title, it.documentJson, it.savedAt) }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getBrandKitsOnce().isEmpty()) {
            val defaultKit = BrandKit(
                id = "default_creativo_brand",
                name = "Atelier Nova",
                tagline = "Precision Offline Design",
                primaryColorHex = 0xFF6366F1,
                secondaryColorHex = 0xFFFF6B4A,
                accentColorHex = 0xFF22D3EE,
                neutralColorHex = 0xFF151821,
                headingFontId = "space_grotesk",
                bodyFontId = "plus_jakarta",
                logoVectorId = "prism"
            )
            saveBrandKit(defaultKit)
        }
    }

    suspend fun loadDocument(projectId: String): StudioDocument? = withContext(Dispatchers.IO) {
        dao.getProjectById(projectId)?.let { entity ->
            runCatching { DocumentJsonCodec.fromJson(entity.documentJson) }.getOrNull()
        }
    }

    suspend fun saveDocument(doc: StudioDocument, thumbnailBitmap: Bitmap? = null): StudioDocument =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val updated = doc.copy(updatedAt = now)
            val thumbPath = if (thumbnailBitmap != null) {
                val file = File(thumbsDir, "${updated.id}.png")
                FileOutputStream(file).use { out ->
                    thumbnailBitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
                }
                file.absolutePath
            } else {
                dao.getProjectById(updated.id)?.thumbnailPath
            }

            dao.upsertProject(
                ProjectEntity(
                    id = updated.id,
                    title = updated.title,
                    projectType = updated.projectType.name,
                    widthPx = updated.widthPx,
                    heightPx = updated.heightPx,
                    documentJson = DocumentJsonCodec.toJson(updated),
                    thumbnailPath = thumbPath,
                    brandKitId = updated.brandKitId,
                    createdAt = updated.createdAt,
                    updatedAt = now
                )
            )
            dao.clearRecovery(updated.id)
            updated
        }

    suspend fun saveAsNewProject(doc: StudioDocument, newTitle: String, thumbnailBitmap: Bitmap? = null): StudioDocument {
        val now = System.currentTimeMillis()
        val copyDoc = doc.copy(
            id = UUID.randomUUID().toString(),
            title = newTitle.ifBlank { "${doc.title} Copy" },
            createdAt = now,
            updatedAt = now
        )
        return saveDocument(copyDoc, thumbnailBitmap)
    }

    suspend fun duplicateProject(projectId: String): StudioDocument? = withContext(Dispatchers.IO) {
        val original = loadDocument(projectId) ?: return@withContext null
        val existingEntity = dao.getProjectById(projectId)
        val now = System.currentTimeMillis()
        val dup = original.copy(
            id = UUID.randomUUID().toString(),
            title = "${original.title} (Copy)",
            createdAt = now,
            updatedAt = now
        )
        var newThumbPath: String? = null
        existingEntity?.thumbnailPath?.let { oldPath ->
            val oldFile = File(oldPath)
            if (oldFile.exists()) {
                val newFile = File(thumbsDir, "${dup.id}.png")
                oldFile.copyTo(newFile, overwrite = true)
                newThumbPath = newFile.absolutePath
            }
        }
        dao.upsertProject(
            ProjectEntity(
                id = dup.id,
                title = dup.title,
                projectType = dup.projectType.name,
                widthPx = dup.widthPx,
                heightPx = dup.heightPx,
                documentJson = DocumentJsonCodec.toJson(dup),
                thumbnailPath = newThumbPath,
                brandKitId = dup.brandKitId,
                createdAt = dup.createdAt,
                updatedAt = dup.updatedAt
            )
        )
        dup
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        val existing = dao.getProjectById(projectId)
        existing?.thumbnailPath?.let { File(it).delete() }
        dao.deleteProjectById(projectId)
        dao.clearRecovery(projectId)
    }

    suspend fun saveRecoverySnapshot(doc: StudioDocument) = withContext(Dispatchers.IO) {
        dao.upsertRecovery(
            RecoverySnapshotEntity(
                projectId = doc.id,
                title = doc.title,
                documentJson = DocumentJsonCodec.toJson(doc),
                savedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearRecovery(projectId: String) = withContext(Dispatchers.IO) {
        dao.clearRecovery(projectId)
    }

    suspend fun saveBrandKit(kit: BrandKit) = withContext(Dispatchers.IO) {
        dao.upsertBrandKit(
            BrandKitEntity(
                id = kit.id,
                name = kit.name,
                tagline = kit.tagline,
                primaryColorHex = kit.primaryColorHex,
                secondaryColorHex = kit.secondaryColorHex,
                accentColorHex = kit.accentColorHex,
                neutralColorHex = kit.neutralColorHex,
                headingFontId = kit.headingFontId,
                bodyFontId = kit.bodyFontId,
                logoVectorId = kit.logoVectorId,
                guidelines = kit.guidelines,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteBrandKit(kitId: String) = withContext(Dispatchers.IO) {
        dao.deleteBrandKitById(kitId)
    }

    fun exportProjectJson(doc: StudioDocument): String = DocumentJsonCodec.toJson(doc)

    suspend fun importProjectJson(jsonText: String): StudioDocument = withContext(Dispatchers.IO) {
        val parsed = DocumentJsonCodec.fromJson(jsonText)
        val now = System.currentTimeMillis()
        val imported = parsed.copy(
            id = UUID.randomUUID().toString(),
            createdAt = now,
            updatedAt = now
        )
        saveDocument(imported, null)
    }
}
