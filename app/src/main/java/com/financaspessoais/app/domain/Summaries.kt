package com.financaspessoais.app.domain

import com.financaspessoais.app.data.db.TransactionDetails
import com.financaspessoais.app.data.db.TransactionType
import java.time.YearMonth

data class Totals(val incomeCents: Long = 0, val expenseCents: Long = 0) {
    val balanceCents: Long get() = incomeCents - expenseCents
}

data class CategorySlice(
    val categoryId: Long?,
    val name: String,
    val color: Long,
    val cents: Long,
    val fraction: Float,
)

data class MonthTotals(val month: YearMonth, val incomeCents: Long, val expenseCents: Long) {
    val netCents: Long get() = incomeCents - expenseCents
}

data class CategoryChange(val name: String, val previousCents: Long, val currentCents: Long)

/** Cálculos usados pelas telas e, depois, pelos widgets: os números são os mesmos em todo lugar. */
object Summaries {
    const val OTHERS_COLOR = 0xFFA3ACA6

    fun totals(items: List<TransactionDetails>): Totals {
        var income = 0L
        var expense = 0L
        for (item in items) {
            val t = item.transaction
            if (t.type == TransactionType.INCOME) income += t.amountCents else expense += t.amountCents
        }
        return Totals(income, expense)
    }

    /**
     * Despesas por categoria, da maior para a menor. Se houver mais de [maxSlices] + 1
     * categorias, as menores viram uma fatia "Outros".
     */
    fun expenseSlices(items: List<TransactionDetails>, maxSlices: Int = 4): List<CategorySlice> {
        val grouped = items
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .groupBy { it.transaction.categoryId }
            .map { (id, list) ->
                Triple(id, list.first(), list.sumOf { it.transaction.amountCents })
            }
            .sortedByDescending { it.third }
        val total = grouped.sumOf { it.third }
        if (total == 0L) return emptyList()

        val slices = grouped.map { (id, sample, cents) ->
            CategorySlice(id, sample.categoryName, sample.categoryColor, cents, cents.toFloat() / total)
        }
        if (slices.size <= maxSlices + 1) return slices

        val rest = slices.drop(maxSlices)
        val restCents = rest.sumOf { it.cents }
        return slices.take(maxSlices) +
            CategorySlice(null, "Outros", OTHERS_COLOR, restCents, restCents.toFloat() / total)
    }

    fun lastMonths(end: YearMonth, count: Int): List<YearMonth> =
        (count - 1 downTo 0).map { end.minusMonths(it.toLong()) }

    fun monthly(items: List<TransactionDetails>, months: List<YearMonth>): List<MonthTotals> {
        val byMonth = items.groupBy { YearMonth.from(it.transaction.date) }
        return months.map { month ->
            val totals = totals(byMonth[month].orEmpty())
            MonthTotals(month, totals.incomeCents, totals.expenseCents)
        }
    }

    /** Saldo acumulado mês a mês, começando do zero no primeiro mês da lista. */
    fun cumulative(monthly: List<MonthTotals>): List<Long> {
        var running = 0L
        return monthly.map { running += it.netCents; running }
    }

    /** A categoria de despesa que mais cresceu em reais entre os dois períodos. */
    fun biggestIncrease(
        previous: List<TransactionDetails>,
        current: List<TransactionDetails>,
    ): CategoryChange? {
        val prev = expenseSlices(previous, Int.MAX_VALUE - 1).associateBy { it.categoryId }
        return expenseSlices(current, Int.MAX_VALUE - 1)
            .map { CategoryChange(it.name, prev[it.categoryId]?.cents ?: 0L, it.cents) }
            .filter { it.currentCents > it.previousCents }
            .maxByOrNull { it.currentCents - it.previousCents }
    }
}
