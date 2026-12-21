package com.financaspessoais.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.financaspessoais.app.data.FinanceRepository
import com.financaspessoais.app.data.db.TransactionDetails
import com.financaspessoais.app.domain.CategorySlice
import com.financaspessoais.app.domain.Money
import com.financaspessoais.app.domain.Summaries
import com.financaspessoais.app.domain.Totals
import com.financaspessoais.app.ui.components.AppCard
import com.financaspessoais.app.ui.components.DonutChart
import com.financaspessoais.app.ui.components.EmptyHint
import com.financaspessoais.app.ui.components.MonthSelector
import com.financaspessoais.app.ui.components.ScreenHeader
import com.financaspessoais.app.ui.components.SliceLegend
import com.financaspessoais.app.ui.components.TransactionRow
import com.financaspessoais.app.ui.components.shortDate
import com.financaspessoais.app.ui.theme.FinanceTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.YearMonth

data class HomeState(
    val month: YearMonth = YearMonth.now(),
    val totals: Totals = Totals(),
    val slices: List<CategorySlice> = emptyList(),
    val recent: List<TransactionDetails> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    repository: FinanceRepository,
    private val selectedMonth: MutableStateFlow<YearMonth>,
) : ViewModel() {
    val state: StateFlow<HomeState> = selectedMonth
        .flatMapLatest { month ->
            repository.transactionsBetween(month.atDay(1), month.atEndOfMonth()).map { items ->
                HomeState(month, Summaries.totals(items), Summaries.expenseSlices(items), items.take(5))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState(selectedMonth.value))

    fun previousMonth() = selectedMonth.update { it.minusMonths(1) }
    fun nextMonth() = selectedMonth.update { it.plusMonths(1) }
}

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onSeeAll: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader("Início") {
            MonthSelector(state.month, viewModel::previousMonth, viewModel::nextMonth)
        }
        Column(
            Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BalanceCard(state.totals)
            AppCard {
                Text("Despesas por categoria", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                if (state.slices.isEmpty()) {
                    EmptyHint("Nenhuma despesa neste mês.")
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        DonutChart(state.slices, Modifier.size(112.dp))
                        SliceLegend(state.slices, Modifier.weight(1f))
                    }
                }
            }
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Últimos lançamentos", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = onSeeAll) { Text("Ver todos") }
                }
                if (state.recent.isEmpty()) {
                    EmptyHint("Toque em + para registrar o primeiro lançamento.")
                }
                state.recent.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TransactionRow(
                        item,
                        subtitle = "${item.categoryName} · ${shortDate(item.transaction.date)}",
                        onClick = { onOpenTransaction(item.transaction.id) },
                    )
                }
            }
            Spacer(Modifier.height(88.dp)) // espaço para o botão +
        }
    }
}

@Composable
private fun BalanceCard(totals: Totals) {
    val c = FinanceTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.heroBackground)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text("Saldo do mês", style = MaterialTheme.typography.bodySmall, color = c.heroMuted)
            Text(
                Money.balance(totals.balanceCents),
                color = c.heroContent,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        val sum = totals.incomeCents + totals.expenseCents
        Row(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (sum == 0L) {
                Box(Modifier.weight(1f).fillMaxSize().background(c.heroMuted.copy(alpha = 0.3f)))
            } else {
                if (totals.incomeCents > 0) Box(Modifier.weight(totals.incomeCents.toFloat()).fillMaxSize().background(c.heroIncomeBar))
                if (totals.expenseCents > 0) Box(Modifier.weight(totals.expenseCents.toFloat()).fillMaxSize().background(c.heroExpenseBar))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Receitas", style = MaterialTheme.typography.labelMedium, color = c.heroMuted)
                Text(Money.format(totals.incomeCents), color = c.heroIncome, fontWeight = FontWeight.SemiBold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Despesas", style = MaterialTheme.typography.labelMedium, color = c.heroMuted)
                Text(Money.format(totals.expenseCents), color = c.heroExpense, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
