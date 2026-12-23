package com.centlore.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.centlore.data.local.db.entity.CustomEventIconEntity
import com.centlore.data.local.db.entity.MerchantProductEntity
import com.centlore.data.local.db.entity.QuickTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface MerchantProductDao {
    @Query("SELECT * FROM merchant_products WHERE isArchived = 0 ORDER BY usageCount DESC, lastUsedAtEpochMs DESC, createdAtEpochMs ASC")
    fun observeAllActive(): Flow<List<MerchantProductEntity>>

    @Query("SELECT * FROM merchant_products ORDER BY usageCount DESC, lastUsedAtEpochMs DESC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<MerchantProductEntity>>

    @Query("SELECT * FROM merchant_products")
    suspend fun getAllSnapshot(): List<MerchantProductEntity>

    @Query("SELECT * FROM merchant_products WHERE merchantCategoryId = :merchantCategoryId AND isArchived = 0 ORDER BY usageCount DESC, lastUsedAtEpochMs DESC, createdAtEpochMs ASC")
    fun observeByMerchant(merchantCategoryId: String): Flow<List<MerchantProductEntity>>

    @Query("SELECT COUNT(*) FROM merchant_products")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MerchantProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<MerchantProductEntity>)

    @Query("UPDATE merchant_products SET usageCount = usageCount + 1, lastUsedAtEpochMs = :usedAt WHERE id = :productId")
    suspend fun incrementUsage(productId: String, usedAt: Long)

    @Query("UPDATE merchant_products SET isArchived = :archived WHERE id = :productId")
    suspend fun setArchived(productId: String, archived: Boolean)

    @Query("DELETE FROM merchant_products WHERE id = :productId")
    suspend fun deleteById(productId: String)

    @Query("DELETE FROM merchant_products")
    suspend fun deleteAll()
}

@Dao
internal interface QuickTemplateDao {
    @Query("SELECT * FROM quick_templates ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<QuickTemplateEntity>>

    @Query("SELECT * FROM quick_templates ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    suspend fun getAllSnapshot(): List<QuickTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: QuickTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<QuickTemplateEntity>)

    @Query("DELETE FROM quick_templates WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM quick_templates")
    suspend fun deleteAll()
}

@Dao
internal interface CustomEventIconDao {
    @Query("SELECT * FROM custom_event_icons ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<CustomEventIconEntity>>

    @Query("SELECT * FROM custom_event_icons ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    suspend fun getAllSnapshot(): List<CustomEventIconEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomEventIconEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CustomEventIconEntity>)

    @Query("DELETE FROM custom_event_icons WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM custom_event_icons")
    suspend fun deleteAll()
}
