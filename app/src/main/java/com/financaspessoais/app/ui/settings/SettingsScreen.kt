package com.financaspessoais.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.financaspessoais.app.data.AccountBalance
import com.financaspessoais.app.data.FinanceRepository
import com.financaspessoais.app.data.SettingsRepository
import com.financaspessoais.app.data.ThemeMode
import com.financaspessoais.app.data.db.AccountEntity
import com.financaspessoais.app.data.db.AccountKind
import com.financaspessoais.app.data.db.CategoryEntity
import com.financaspessoais.app.data.db.TransactionType
import com.financaspessoais.app.domain.Money
import com.financaspessoais.app.ui.components.AppCard
import com.financaspessoais.app.ui.components.ScreenHeader
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: FinanceRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    val theme = settings.theme.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)
    val balances = repository.accountBalances().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val categories = repository.categories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settings.setTheme(mode) }

    fun addAccount(name: String, kind: AccountKind, initialCents: Long) = viewModelScope.launch {
        repository.addAccount(AccountEntity(name = name.trim(), kind = kind, initialBalanceCents = initialCents))
    }

    fun addCategory(name: String, type: TransactionType, color: Long) = viewModelScope.launch {
        repository.addCategory(CategoryEntity(name = name.trim(), type = type, color = color))
    }
}

private val themeLabels = listOf(
    ThemeMode.SYSTEM to "Seguir o sistema",
    ThemeMode.LIGHT to "Claro",
    ThemeMode.DARK to "Escuro",
)

private val kindLabels = mapOf(
    AccountKind.CHECKING to "Conta corrente",
    AccountKind.WALLET to "Carteira",
    AccountKind.CARD to "Cartão",
)

private val palette = listOf(
    0xFF1F4E79, 0xFF3A86C8, 0xFFE07A3B, 0xFFF2B134, 0xFF2A9D8F,
    0xFF7B61FF, 0xFFC25E8C, 0xFF6B7F8E, 0xFF17694C, 0xFF8FB9A8,
)

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val balances by viewModel.balances.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    var addingAccount by remember { mutableStateOf(false) }
    var addingCategory by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader("Ajustes")
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppCard {
                Text("Tema", style = MaterialTheme.typography.titleMedium)
                themeLabels.forEach { (mode, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(theme == mode, role = Role.RadioButton) { viewModel.setTheme(mode) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = theme == mode, onClick = null)
                        Spacer(Modifier.size(8.dp))
                        Text(label)
                    }
                }
            }

            AppCard {
                SectionHeader("Contas", "Nova conta") { addingAccount = true }
                balances.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AccountRow(item)
                }
            }

            AppCard {
                SectionHeader("Categorias", "Nova categoria") { addingCategory = true }
                listOf(TransactionType.EXPENSE to "Despesas", TransactionType.INCOME to "Receitas").forEach { (type, title) ->
                    Text(
                        title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                    )
                    CategoryChips(categories.filter { it.type == type })
                }
            }
            Text(
                "Versão 0.1 · dados guardados só neste aparelho",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(4.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (addingAccount) {
        AddAccountDialog(
            onDismiss = { addingAccount = false },
            onSave = { name, kind, cents -> viewModel.addAccount(name, kind, cents); addingAccount = false },
        )
    }
    if (addingCategory) {
        AddCategoryDialog(
            onDismiss = { addingCategory = false },
            onSave = { name, type, color -> viewModel.addCategory(name, type, color); addingCategory = false },
        )
    }
}

@Composable
private fun SectionHeader(title: String, action: String, onAction: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) { Text("+ $action") }
    }
}

@Composable
private fun AccountRow(item: AccountBalance) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(item.account.name, fontWeight = FontWeight.Medium)
            Text(
                kindLabels.getValue(item.account.kind),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(Money.balance(item.balanceCents), fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryChips(list: List<CategoryEntity>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEach { category ->
            Row(
                Modifier
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(10.dp).background(Color(category.color), CircleShape))
                Text(category.name, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAccountDialog(onDismiss: () -> Unit, onSave: (String, AccountKind, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(AccountKind.CHECKING) }
    var initial by remember { mutableLongStateOf(0L) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova conta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    kindLabels.forEach { (k, label) ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(label) })
                    }
                }
                OutlinedTextField(
                    value = Money.format(initial),
                    onValueChange = { initial = Money.centsFromDigits(it) },
                    label = { Text("Saldo inicial") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, kind, initial) }, enabled = name.isNotBlank()) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCategoryDialog(onDismiss: () -> Unit, onSave: (String, TransactionType, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var color by remember { mutableLongStateOf(palette.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova categoria") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(type == TransactionType.EXPENSE, { type = TransactionType.EXPENSE }, { Text("Despesa") })
                    FilterChip(type == TransactionType.INCOME, { type = TransactionType.INCOME }, { Text("Receita") })
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEachIndexed { index, c ->
                        val selected = c == color
                        Box(
                            Modifier
                                .size(36.dp)
                                .border(if (selected) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                .padding(if (selected) 5.dp else 0.dp)
                                .background(Color(c), CircleShape)
                                .clickable { color = c }
                                .semantics { contentDescription = "Cor ${index + 1}" + if (selected) ", selecionada" else "" },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, type, color) }, enabled = name.isNotBlank()) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
