package com.centlore.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.centlore.data.local.db.entity.TransactionAttachmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface TransactionAttachmentDao {
    @Query("SELECT * FROM transaction_attachments ORDER BY createdAtEpochMs DESC, sortOrder ASC")
    fun observeAll(): Flow<List<TransactionAttachmentEntity>>

    @Query("SELECT * FROM transaction_attachments ORDER BY createdAtEpochMs DESC, sortOrder ASC")
    suspend fun getAllSnapshot(): List<TransactionAttachmentEntity>

    @Query("SELECT * FROM transaction_attachments WHERE transactionId = :transactionId ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    fun observeByTransaction(transactionId: String): Flow<List<TransactionAttachmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TransactionAttachmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TransactionAttachmentEntity>)

    @Query("DELETE FROM transaction_attachments WHERE id = :attachmentId")
    suspend fun deleteById(attachmentId: String)

    @Query("DELETE FROM transaction_attachments WHERE transactionId = :transactionId")
    suspend fun deleteByTransaction(transactionId: String)

    @Query("DELETE FROM transaction_attachments")
    suspend fun deleteAll()
}
