package com.financaspessoais.app.data

import com.financaspessoais.app.data.db.AccountEntity
import com.financaspessoais.app.data.db.AppDatabase
import com.financaspessoais.app.data.db.CategoryEntity
import com.financaspessoais.app.data.db.TransactionDetails
import com.financaspessoais.app.data.db.TransactionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

data class AccountBalance(val account: AccountEntity, val balanceCents: Long)

class FinanceRepository(private val db: AppDatabase) {
    private val transactions = db.transactionDao()
    private val categories = db.categoryDao()
    private val accounts = db.accountDao()

    fun transactionsBetween(start: LocalDate, end: LocalDate): Flow<List<TransactionDetails>> =
        transactions.observeBetween(start, end)

    fun categories(): Flow<List<CategoryEntity>> = categories.observeAll()

    fun accounts(): Flow<List<AccountEntity>> = accounts.observeAll()

    fun accountBalances(): Flow<List<AccountBalance>> =
        combine(accounts.observeAll(), transactions.observeNetByAccount()) { list, nets ->
            val byId = nets.associate { it.accountId to it.netCents }
            list.map { AccountBalance(it, it.initialBalanceCents + (byId[it.id] ?: 0L)) }
        }

    suspend fun getTransaction(id: Long): TransactionEntity? = transactions.getById(id)

    suspend fun saveTransaction(transaction: TransactionEntity) {
        transactions.upsert(transaction)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) = transactions.delete(transaction)

    suspend fun addCategory(category: CategoryEntity) = categories.insert(category)

    suspend fun addAccount(account: AccountEntity) = accounts.insert(account)
}
