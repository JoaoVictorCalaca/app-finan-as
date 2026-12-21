package com.financaspessoais.app.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.financaspessoais.app.data.FinanceRepository
import com.financaspessoais.app.domain.CategoryChange
import com.financaspessoais.app.domain.CategorySlice
import com.financaspessoais.app.domain.Money
import com.financaspessoais.app.domain.MonthTotals
import com.financaspessoais.app.domain.Summaries
import com.financaspessoais.app.domain.Totals
import com.financaspessoais.app.domain.formatPercent
import com.financaspessoais.app.domain.percentChange
import com.financaspessoais.app.ui.components.AppCard
import com.financaspessoais.app.ui.components.DonutChart
import com.financaspessoais.app.ui.components.EmptyHint
import com.financaspessoais.app.ui.components.LineChart
import com.financaspessoais.app.ui.components.MonthSelector
import com.financaspessoais.app.ui.components.MonthlyBarChart
import com.financaspessoais.app.ui.components.ScreenHeader
import com.financaspessoais.app.ui.components.SliceLegend
import com.financaspessoais.app.ui.components.monthLabel
import com.financaspessoais.app.ui.components.shortMonthName
import com.financaspessoais.app.ui.theme.FinanceTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.YearMonth

enum class Period(val label: String, val months: Int) {
    MONTH("Mês", 1), SIX_MONTHS("6 meses", 6), YEAR("Ano", 12)
}

data class ReportsState(
    val period: Period = Period.SIX_MONTHS,
    val month: YearMonth = YearMonth.now(),
    val monthly: List<MonthTotals> = emptyList(),
    val cumulative: List<Long> = emptyList(),
    val currentSlices: List<CategorySlice> = emptyList(),
    val current: Totals = Totals(),
    val previous: Totals = Totals(),
    val biggestIncrease: CategoryChange? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(
    repository: FinanceRepository,
    private val selectedMonth: MutableStateFlow<YearMonth>,
) : ViewModel() {
    private val period = MutableStateFlow(Period.SIX_MONTHS)

    /** Sempre carrega 12 meses até o mês escolhido: cobre todos os períodos. */
    private val window = selectedMonth.flatMapLatest { month ->
        repository.transactionsBetween(month.minusMonths(11).atDay(1), month.atEndOfMonth())
    }

    val state: StateFlow<ReportsState> = combine(selectedMonth, period, window) { month, p, items ->
        val monthly = Summaries.monthly(items, Summaries.lastMonths(month, p.months))
        val currentItems = items.filter { YearMonth.from(it.transaction.date) == month }
        val previousItems = items.filter { YearMonth.from(it.transaction.date) == month.minusMonths(1) }
        ReportsState(
            period = p,
            month = month,
            monthly = monthly,
            cumulative = Summaries.cumulative(monthly),
            currentSlices = Summaries.expenseSlices(currentItems, Int.MAX_VALUE - 1),
            current = Summaries.totals(currentItems),
            previous = Summaries.totals(previousItems),
            biggestIncrease = Summaries.biggestIncrease(previousItems, currentItems),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsState(month = selectedMonth.value))

    fun setPeriod(p: Period) { period.value = p }
    fun previousMonth() = selectedMonth.update { it.minusMonths(1) }
    fun nextMonth() = selectedMonth.update { it.plusMonths(1) }
}

@Composable
fun ReportsScreen(viewModel: ReportsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader("Relatórios") {
            MonthSelector(state.month, viewModel::previousMonth, viewModel::nextMonth)
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                Period.entries.forEachIndexed { index, p ->
                    SegmentedButton(
                        selected = state.period == p,
                        onClick = { viewModel.setPeriod(p) },
                        shape = SegmentedButtonDefaults.itemShape(index, Period.entries.size),
                    ) { Text(p.label) }
                }
            }

            if (state.period == Period.MONTH) {
                AppCard {
                    Text("Despesas de ${monthLabel(state.month)}", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    if (state.currentSlices.isEmpty()) {
                        EmptyHint("Nenhuma despesa neste mês.")
                    } else {
                        DonutChart(state.currentSlices, Modifier.size(160.dp).align(Alignment.CenterHorizontally), strokeWidth = 22.dp)
                        Spacer(Modifier.height(16.dp))
                        SliceLegend(state.currentSlices, showAmount = true)
                    }
                }
            } else {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Receitas × despesas", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        LegendDot(FinanceTheme.colors.incomeBar, "Receitas")
                        Spacer(Modifier.size(10.dp))
                        LegendDot(FinanceTheme.colors.expenseBar, "Despesas")
                    }
                    Spacer(Modifier.height(12.dp))
                    MonthlyBarChart(state.monthly)
                }
                AppCard {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f)) {
                            Text("Saldo acumulado", style = MaterialTheme.typography.titleMedium)
                            state.monthly.firstOrNull()?.let {
                                Text(
                                    "desde ${shortMonthName(it.month).lowercase()} de ${it.month.year}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            Money.balance(state.cumulative.lastOrNull() ?: 0),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LineChart(state.cumulative, MaterialTheme.colorScheme.secondary, Modifier.fillMaxWidth().height(90.dp))
                }
            }

            AppCard {
                Text(
                    "${monthLabel(state.month)} comparado a ${monthLabel(state.month.minusMonths(1))}",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChangeTile("Receitas", state.previous.incomeCents, state.current.incomeCents, FinanceTheme.colors.income, Modifier.weight(1f))
                    ChangeTile("Despesas", state.previous.expenseCents, state.current.expenseCents, FinanceTheme.colors.expense, Modifier.weight(1f))
                }
                state.biggestIncrease?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Maior aumento: ${it.name}, de ${Money.format(it.previousCents)} para ${Money.format(it.currentCents)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(Modifier.size(8.dp), shape = RoundedCornerShape(2.dp), color = color) {}
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ChangeTile(label: String, previous: Long, current: Long, color: Color, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                percentChange(previous, current)?.let(::formatPercent) ?: "—",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color,
            )
            Text(Money.format(current), style = MaterialTheme.typography.bodySmall)
        }
    }
}
