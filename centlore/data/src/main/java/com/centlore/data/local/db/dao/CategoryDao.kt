package com.centlore.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.centlore.data.local.db.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface CategoryDao {
    @Query("SELECT * FROM categories WHERE isArchived = 0 ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    fun observeActive(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY isArchived ASC, sortOrder ASC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Query("SELECT id FROM categories")
    suspend fun getAllIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CategoryEntity>)

    @Query("UPDATE categories SET isArchived = :archived WHERE id = :categoryId")
    suspend fun setArchived(categoryId: String, archived: Boolean)

    @Query(
        "UPDATE categories SET name = :name, statsGroup = :statsGroup, glyphKey = :glyphKey, toneKey = :toneKey, sortOrder = :sortOrder " +
            "WHERE id = :id AND isPreset = 1",
    )
    suspend fun syncPresetLevel1Meta(
        id: String,
        name: String,
        statsGroup: String,
        glyphKey: String,
        toneKey: String,
        sortOrder: Int,
    )

    @Query("UPDATE categories SET sortOrder = :sortOrder WHERE id = :id AND isPreset = 1")
    suspend fun syncPresetSortOrder(id: String, sortOrder: Int)
}
