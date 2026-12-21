package com.financaspessoais.app.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

enum class TransactionType { INCOME, EXPENSE }

enum class AccountKind { CHECKING, WALLET, CARD }

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: TransactionType,
    /** Cor ARGB, por exemplo 0xFF1F4E79. */
    val color: Long,
    val archived: Boolean = false,
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: AccountKind,
    val initialBalanceCents: Long = 0,
)

/** Valores sempre em centavos e positivos; o sinal vem de [type]. */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("categoryId"), Index("accountId"), Index("date")],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountCents: Long,
    val type: TransactionType,
    val date: LocalDate,
    val categoryId: Long,
    val accountId: Long,
    val description: String,
)

/** Lançamento com os nomes e a cor já resolvidos, para as telas. */
data class TransactionDetails(
    @Embedded val transaction: TransactionEntity,
    val categoryName: String,
    val categoryColor: Long,
    val accountName: String,
)

data class AccountNet(val accountId: Long, val netCents: Long)
