package com.financaspessoais.app.domain

import com.financaspessoais.app.data.db.TransactionDetails
import com.financaspessoais.app.data.db.TransactionEntity
import com.financaspessoais.app.data.db.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class SummariesTest {
    private var nextId = 1L

    private fun tx(
        cents: Long,
        type: TransactionType = TransactionType.EXPENSE,
        categoryId: Long = 1,
        name: String = "Cat$categoryId",
        date: LocalDate = LocalDate.of(2026, 12, 10),
    ) = TransactionDetails(
        TransactionEntity(nextId++, cents, type, date, categoryId, 1, "x"),
        categoryName = name,
        categoryColor = 0xFF000000,
        accountName = "Conta",
    )

    @Test
    fun totalsSeparateIncomeAndExpense() {
        val t = Summaries.totals(
            listOf(tx(740000, TransactionType.INCOME), tx(630000), tx(10000))
        )
        assertEquals(740000, t.incomeCents)
        assertEquals(640000, t.expenseCents)
        assertEquals(100000, t.balanceCents)
    }

    @Test
    fun slicesGroupSmallCategoriesIntoOthers() {
        val items = (1L..7L).map { tx(cents = it * 100, categoryId = it) } +
            tx(999999, TransactionType.INCOME, categoryId = 99)
        val slices = Summaries.expenseSlices(items, maxSlices = 4)
        assertEquals(5, slices.size)
        assertEquals(listOf(7L, 6L, 5L, 4L), slices.take(4).map { it.categoryId })
        assertEquals("Outros", slices.last().name)
        assertEquals(600L, slices.last().cents) // 1 + 2 + 3
        assertEquals(1f, slices.sumOf { it.fraction.toDouble() }.toFloat(), 0.0001f)
    }

    @Test
    fun slicesKeepAllWhenOnlyOneExtra() {
        val items = (1L..5L).map { tx(cents = 100, categoryId = it) }
        assertEquals(5, Summaries.expenseSlices(items, maxSlices = 4).size)
    }

    @Test
    fun monthlyAndCumulative() {
        val months = Summaries.lastMonths(YearMonth.of(2026, 12), 3)
        assertEquals(listOf(YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12)), months)
        val items = listOf(
            tx(1000, TransactionType.INCOME, date = LocalDate.of(2026, 10, 1)),
            tx(300, date = LocalDate.of(2026, 10, 31)),
            tx(200, date = LocalDate.of(2026, 12, 5)),
            tx(5000, TransactionType.INCOME, date = LocalDate.of(2026, 9, 1)), // fora da janela
        )
        val monthly = Summaries.monthly(items, months)
        assertEquals(listOf(700L, 0L, -200L), monthly.map { it.netCents })
        assertEquals(listOf(700L, 700L, 500L), Summaries.cumulative(monthly))
    }

    @Test
    fun biggestIncreasePicksLargestGrowth() {
        val previous = listOf(tx(41000, categoryId = 4, name = "Lazer"), tx(100000, categoryId = 1, name = "Moradia"))
        val current = listOf(tx(75600, categoryId = 4, name = "Lazer"), tx(100000, categoryId = 1, name = "Moradia"))
        val change = Summaries.biggestIncrease(previous, current)!!
        assertEquals("Lazer", change.name)
        assertEquals(41000, change.previousCents)
        assertEquals(75600, change.currentCents)
    }

    @Test
    fun moneyFormatting() {
        assertEquals("R$ 1.100,00", Money.format(110000))
        assertEquals("−R$ 342,90", Money.signed(-34290))
        assertEquals("+R$ 6.800,00", Money.signed(680000))
        assertEquals(34290, Money.centsFromDigits("R$ 342,90"))
        assertEquals(0, Money.centsFromDigits(""))
        assertEquals("+23,5%", formatPercent(percentChange(510000, 630000)!!))
        assertNull(percentChange(0, 100))
    }
}
