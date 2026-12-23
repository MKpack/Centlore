package com.centlore.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.centlore.data.local.db.entity.LifeEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface LifeEventDao {
    @Query("SELECT * FROM life_events ORDER BY isDefault DESC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<LifeEventEntity>>

    @Query("SELECT * FROM life_events ORDER BY isDefault DESC, createdAtEpochMs ASC")
    suspend fun getAllSnapshot(): List<LifeEventEntity>

    @Query("SELECT COUNT(*) FROM life_events")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LifeEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<LifeEventEntity>)

    @Query("UPDATE life_events SET name = :name WHERE isDefault = 1")
    suspend fun updateDefaultEventName(name: String)

    @Query("DELETE FROM life_events WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM life_events")
    suspend fun deleteAll()
}
