package com.financaspessoais.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromDate(date: LocalDate): Long = date.toEpochDay()

    @TypeConverter
    fun toDate(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)
}

@Database(
    entities = [CategoryEntity::class, AccountEntity::class, TransactionEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun accountDao(): AccountDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "financas.db")
                .addCallback(SeedCallback)
                .build()
    }
}

/** Cria as categorias e contas padrão na primeira abertura. */
private object SeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        DefaultData.categories.forEach {
            db.execSQL(
                "INSERT INTO categories (name, type, color, archived) VALUES (?, ?, ?, 0)",
                arrayOf<Any>(it.name, it.type.name, it.color),
            )
        }
        DefaultData.accounts.forEach {
            db.execSQL(
                "INSERT INTO accounts (name, kind, initialBalanceCents) VALUES (?, ?, 0)",
                arrayOf<Any>(it.name, it.kind.name),
            )
        }
    }
}

object DefaultData {
    val categories = listOf(
        CategoryEntity(name = "Moradia", type = TransactionType.EXPENSE, color = 0xFF1F4E79),
        CategoryEntity(name = "Alimentação", type = TransactionType.EXPENSE, color = 0xFF3A86C8),
        CategoryEntity(name = "Transporte", type = TransactionType.EXPENSE, color = 0xFFE07A3B),
        CategoryEntity(name = "Lazer", type = TransactionType.EXPENSE, color = 0xFFF2B134),
        CategoryEntity(name = "Saúde", type = TransactionType.EXPENSE, color = 0xFF2A9D8F),
        CategoryEntity(name = "Educação", type = TransactionType.EXPENSE, color = 0xFF7B61FF),
        CategoryEntity(name = "Compras", type = TransactionType.EXPENSE, color = 0xFFC25E8C),
        CategoryEntity(name = "Contas", type = TransactionType.EXPENSE, color = 0xFF6B7F8E),
        CategoryEntity(name = "Outros", type = TransactionType.EXPENSE, color = 0xFFA3ACA6),
        CategoryEntity(name = "Salário", type = TransactionType.INCOME, color = 0xFF17694C),
        CategoryEntity(name = "Freela", type = TransactionType.INCOME, color = 0xFF3FA36B),
        CategoryEntity(name = "Investimentos", type = TransactionType.INCOME, color = 0xFF0E7C86),
        CategoryEntity(name = "Outras receitas", type = TransactionType.INCOME, color = 0xFF8FB9A8),
    )

    val accounts = listOf(
        AccountEntity(name = "Conta corrente", kind = AccountKind.CHECKING),
        AccountEntity(name = "Carteira", kind = AccountKind.WALLET),
    )
}
