package com.financaspessoais.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TransactionDao {
    @Query(
        """
        SELECT t.*, c.name AS categoryName, c.color AS categoryColor, a.name AS accountName
        FROM transactions t
        INNER JOIN categories c ON c.id = t.categoryId
        INNER JOIN accounts a ON a.id = t.accountId
        WHERE t.date BETWEEN :start AND :end
        ORDER BY t.date DESC, t.id DESC
        """
    )
    fun observeBetween(start: LocalDate, end: LocalDate): Flow<List<TransactionDetails>>

    @Query(
        """
        SELECT accountId,
               SUM(CASE WHEN type = 'INCOME' THEN amountCents ELSE -amountCents END) AS netCents
        FROM transactions
        GROUP BY accountId
        """
    )
    fun observeNetByAccount(): Flow<List<AccountNet>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Upsert
    suspend fun upsert(transaction: TransactionEntity): Long

    @Delete
    suspend fun delete(transaction: TransactionEntity)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE archived = 0 ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Insert
    suspend fun insert(category: CategoryEntity): Long
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY id")
    fun observeAll(): Flow<List<AccountEntity>>

    @Insert
    suspend fun insert(account: AccountEntity): Long
}
