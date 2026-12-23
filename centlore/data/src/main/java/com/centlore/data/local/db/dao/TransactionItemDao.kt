package com.centlore.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.centlore.data.local.db.entity.TransactionItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface TransactionItemDao {
    @Query("SELECT * FROM transaction_items ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<TransactionItemEntity>>

    @Query("SELECT * FROM transaction_items ORDER BY sortOrder ASC")
    suspend fun getAllSnapshot(): List<TransactionItemEntity>

    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId ORDER BY sortOrder ASC")
    fun observeByTransaction(transactionId: String): Flow<List<TransactionItemEntity>>

    @Query("SELECT COUNT(*) FROM transaction_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TransactionItemEntity>)

    @Query("DELETE FROM transaction_items WHERE transactionId = :transactionId")
    suspend fun deleteByTransaction(transactionId: String)

    @Query("DELETE FROM transaction_items")
    suspend fun deleteAll()
}
