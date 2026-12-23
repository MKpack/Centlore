package com.centlore.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.centlore.data.local.db.entity.AccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    suspend fun getAllSnapshot(): List<AccountEntity>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AccountEntity>)

    @Query("UPDATE accounts SET balanceCents = :newBalanceCents, onboardingBalanceCents = :newBalanceCents WHERE id = :accountId")
    suspend fun updateBalance(accountId: String, newBalanceCents: Long)

    @Query("UPDATE accounts SET balanceCents = balanceCents + :deltaCents WHERE id = :accountId")
    suspend fun adjustBalance(accountId: String, deltaCents: Long)

    @Query("UPDATE accounts SET sortOrder = :sortOrder WHERE id = :accountId")
    suspend fun updateSortOrder(accountId: String, sortOrder: Int)

    @Query("DELETE FROM accounts WHERE id = :accountId")
    suspend fun deleteById(accountId: String)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}
