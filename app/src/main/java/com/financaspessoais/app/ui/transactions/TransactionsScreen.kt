package com.financaspessoais.app.ui.transactions

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.financaspessoais.app.data.FinanceRepository
import com.financaspessoais.app.data.db.AccountEntity
import com.financaspessoais.app.data.db.CategoryEntity
import com.financaspessoais.app.data.db.TransactionDetails
import com.financaspessoais.app.data.db.TransactionType
import com.financaspessoais.app.domain.BrLocale
import com.financaspessoais.app.domain.Money
import com.financaspessoais.app.domain.Summaries
import com.financaspessoais.app.domain.Totals
import com.financaspessoais.app.ui.components.EmptyHint
import com.financaspessoais.app.ui.components.MonthSelector
import com.financaspessoais.app.ui.components.ScreenHeader
import com.financaspessoais.app.ui.components.TransactionRow
import com.financaspessoais.app.ui.theme.FinanceTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

data class Filters(
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val query: String = "",
)

data class DayGroup(val date: LocalDate, val netCents: Long, val items: List<TransactionDetails>)

data class TransactionsState(
    val month: YearMonth = YearMonth.now(),
    val filters: Filters = Filters(),
    val totals: Totals = Totals(),
    val days: List<DayGroup> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsViewModel(
    repository: FinanceRepository,
    private val selectedMonth: MutableStateFlow<YearMonth>,
) : ViewModel() {
    private val filters = MutableStateFlow(Filters())

    private val monthItems = selectedMonth.flatMapLatest { month ->
        repository.transactionsBetween(month.atDay(1), month.atEndOfMonth())
    }

    val state: StateFlow<TransactionsState> = combine(
        selectedMonth, monthItems, filters, repository.categories(), repository.accounts(),
    ) { month, items, f, categories, accounts ->
        val q = f.query.trim().lowercase(BrLocale)
        val filtered = items.filter {
            (f.categoryId == null || it.transaction.categoryId == f.categoryId) &&
                (f.accountId == null || it.transaction.accountId == f.accountId) &&
                (q.isEmpty() || it.transaction.description.lowercase(BrLocale).contains(q) ||
                    it.categoryName.lowercase(BrLocale).contains(q))
        }
        val days = filtered.groupBy { it.transaction.date }.map { (date, list) ->
            val net = list.sumOf {
                if (it.transaction.type == TransactionType.INCOME) it.transaction.amountCents else -it.transaction.amountCents
            }
            DayGroup(date, net, list)
        }
        TransactionsState(month, f, Summaries.totals(filtered), days, categories, accounts)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsState(selectedMonth.value))

    fun previousMonth() = selectedMonth.update { it.minusMonths(1) }
    fun nextMonth() = selectedMonth.update { it.plusMonths(1) }
    fun setCategory(id: Long?) = filters.update { it.copy(categoryId = id) }
    fun setAccount(id: Long?) = filters.update { it.copy(accountId = id) }
    fun setQuery(query: String) = filters.update { it.copy(query = query) }
}

private val dayHeader = DateTimeFormatter.ofPattern("EEE, dd MMM", BrLocale)

private fun dayLabel(date: LocalDate): String {
    val today = LocalDate.now()
    val base = date.format(dayHeader).replace(".", "").replaceFirstChar { it.uppercase() }
    return when (date) {
        today -> "Hoje · $base"
        today.minusDays(1) -> "Ontem · $base"
        else -> base
    }
}

@Composable
fun TransactionsScreen(viewModel: TransactionsViewModel, onOpenTransaction: (Long) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var searching by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Lançamentos") {
            IconButton(onClick = {
                if (searching) viewModel.setQuery("")
                searching = !searching
            }) {
                Icon(
                    if (searching) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (searching) "Fechar busca" else "Buscar",
                )
            }
        }
        if (searching) {
            OutlinedTextField(
                value = state.filters.query,
                onValueChange = viewModel::setQuery,
                placeholder = { Text("Buscar por descrição ou categoria") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonthSelector(state.month, viewModel::previousMonth, viewModel::nextMonth)
            FilterMenu(
                label = state.categories.firstOrNull { it.id == state.filters.categoryId }?.name ?: "Categoria",
                active = state.filters.categoryId != null,
                options = state.categories.map { it.id to it.name },
                onSelect = viewModel::setCategory,
                allLabel = "Todas as categorias",
            )
            FilterMenu(
                label = state.accounts.firstOrNull { it.id == state.filters.accountId }?.name ?: "Conta",
                active = state.filters.accountId != null,
                options = state.accounts.map { it.id to it.name },
                onSelect = viewModel::setAccount,
                allLabel = "Todas as contas",
            )
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(Money.signed(state.totals.incomeCents), color = FinanceTheme.colors.income, fontWeight = FontWeight.SemiBold)
                Text(Money.signed(-state.totals.expenseCents), color = FinanceTheme.colors.expense, fontWeight = FontWeight.SemiBold)
                Text("= " + Money.balance(state.totals.balanceCents), fontWeight = FontWeight.Bold)
            }
        }
        if (state.days.isEmpty()) {
            Box(Modifier.padding(horizontal = 20.dp)) {
                EmptyHint(if (state.filters == Filters()) "Nenhum lançamento neste mês." else "Nada encontrado com esses filtros.")
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        ) {
            state.days.forEach { day ->
                item(key = "h-${day.date}") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(dayLabel(day.date), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Money.signed(day.netCents), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                item(key = "d-${day.date}") {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                        Column(Modifier.padding(horizontal = 14.dp)) {
                            day.items.forEachIndexed { index, item ->
                                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                TransactionRow(
                                    item,
                                    subtitle = "${item.categoryName} · ${item.accountName}",
                                    onClick = { onOpenTransaction(item.transaction.id) },
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun FilterMenu(
    label: String,
    active: Boolean,
    options: List<Pair<Long, String>>,
    onSelect: (Long?) -> Unit,
    allLabel: String,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = active,
            onClick = { open = true },
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(allLabel) }, onClick = { onSelect(null); open = false })
            options.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { onSelect(id); open = false })
            }
        }
    }
}
