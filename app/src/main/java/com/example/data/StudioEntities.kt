package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val projectType: String,
    val widthPx: Int,
    val heightPx: Int,
    val documentJson: String,
    val thumbnailPath: String?,
    val brandKitId: String?,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "brand_kits")
data class BrandKitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tagline: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val accentColorHex: Long,
    val neutralColorHex: Long,
    val headingFontId: String,
    val bodyFontId: String,
    val logoVectorId: String,
    val guidelines: String,
    val updatedAt: Long
)

@Entity(tableName = "recovery_snapshots")
data class RecoverySnapshotEntity(
    @PrimaryKey val projectId: String,
    val title: String,
    val documentJson: String,
    val savedAt: Long
)
