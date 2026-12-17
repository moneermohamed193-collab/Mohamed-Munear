package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)

    @Query("SELECT * FROM brand_kits ORDER BY updatedAt DESC")
    fun observeBrandKits(): Flow<List<BrandKitEntity>>

    @Query("SELECT * FROM brand_kits")
    suspend fun getBrandKitsOnce(): List<BrandKitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBrandKit(kit: BrandKitEntity)

    @Query("DELETE FROM brand_kits WHERE id = :id")
    suspend fun deleteBrandKitById(id: String)

    @Query("SELECT * FROM recovery_snapshots ORDER BY savedAt DESC LIMIT 1")
    fun observeLatestRecovery(): Flow<RecoverySnapshotEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecovery(snapshot: RecoverySnapshotEntity)

    @Query("DELETE FROM recovery_snapshots WHERE projectId = :projectId")
    suspend fun clearRecovery(projectId: String)

    @Query("DELETE FROM recovery_snapshots")
    suspend fun clearAllRecoveries()
}
