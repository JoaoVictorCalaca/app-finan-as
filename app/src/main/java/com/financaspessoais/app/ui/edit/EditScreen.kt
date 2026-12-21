package com.financaspessoais.app.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.financaspessoais.app.data.FinanceRepository
import com.financaspessoais.app.data.db.TransactionEntity
import com.financaspessoais.app.data.db.TransactionType
import com.financaspessoais.app.domain.BrLocale
import com.financaspessoais.app.domain.Money
import com.financaspessoais.app.ui.components.amountColor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

const val ARG_ID = "id"
const val ARG_TYPE = "type"

data class EditForm(
    val type: TransactionType = TransactionType.EXPENSE,
    val amountCents: Long = 0,
    val description: String = "",
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val date: LocalDate = LocalDate.now(),
)

class EditViewModel(
    private val repository: FinanceRepository,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val id: Long = savedState.get<Long>(ARG_ID) ?: -1L
    val isEditing = id > 0
    private var original: TransactionEntity? = null

    var form by mutableStateOf(
        EditForm(type = runCatching { TransactionType.valueOf(savedState.get<String>(ARG_TYPE) ?: "") }
            .getOrDefault(TransactionType.EXPENSE))
    )
        private set

    /** Vira true depois de salvar, excluir ou duplicar: a tela fecha. */
    var finished by mutableStateOf(false)
        private set

    val categories = repository.categories().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val accounts = repository.accounts().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            val existing = if (isEditing) repository.getTransaction(id) else null
            if (existing != null) {
                original = existing
                form = EditForm(
                    existing.type, existing.amountCents, existing.description,
                    existing.categoryId, existing.accountId, existing.date,
                )
            } else {
                val first = repository.accounts().first { it.isNotEmpty() }.first()
                if (form.accountId == null) form = form.copy(accountId = first.id)
            }
        }
    }

    val canSave: Boolean get() = form.amountCents > 0 && form.categoryId != null && form.accountId != null

    fun setType(type: TransactionType) {
        if (type != form.type) form = form.copy(type = type, categoryId = null)
    }
    fun setAmount(text: String) { form = form.copy(amountCents = Money.centsFromDigits(text)) }
    fun setDescription(text: String) { form = form.copy(description = text) }
    fun setCategory(id: Long) { form = form.copy(categoryId = id) }
    fun setAccount(id: Long) { form = form.copy(accountId = id) }
    fun setDate(date: LocalDate) { form = form.copy(date = date) }

    private fun toEntity(id: Long, date: LocalDate = form.date) = TransactionEntity(
        id = id,
        amountCents = form.amountCents,
        type = form.type,
        date = date,
        categoryId = requireNotNull(form.categoryId),
        accountId = requireNotNull(form.accountId),
        description = form.description.trim(),
    )

    fun save() {
        if (!canSave) return
        viewModelScope.launch {
            repository.saveTransaction(toEntity(if (isEditing) id else 0))
            finished = true
        }
    }

    fun duplicate() {
        if (!canSave) return
        viewModelScope.launch {
            repository.saveTransaction(toEntity(0, LocalDate.now()))
            finished = true
        }
    }

    fun delete() {
        val tx = original ?: return
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            finished = true
        }
    }
}

private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy", BrLocale)
private const val DAY_MS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditScreen(viewModel: EditViewModel, onClose: () -> Unit) {
    val form = viewModel.form
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.finished) { if (viewModel.finished) onClose() }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = { Text(if (viewModel.isEditing) "Editar lançamento" else "Novo lançamento") },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Fechar") }
                },
                actions = {
                    if (viewModel.isEditing) {
                        IconButton(onClick = viewModel::duplicate) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicar com a data de hoje")
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Excluir")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            val types = listOf(TransactionType.EXPENSE to "Despesa", TransactionType.INCOME to "Receita")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                types.forEachIndexed { index, (type, label) ->
                    SegmentedButton(
                        selected = form.type == type,
                        onClick = { viewModel.setType(type) },
                        shape = SegmentedButtonDefaults.itemShape(index, types.size),
                    ) { Text(label) }
                }
            }

            val amountText = Money.format(form.amountCents)
            OutlinedTextField(
                value = TextFieldValue(amountText, TextRange(amountText.length)),
                onValueChange = { viewModel.setAmount(it.text) },
                label = { Text("Valor") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                textStyle = TextStyle(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = amountColor(form.type),
                ),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = form.description,
                onValueChange = viewModel::setDescription,
                label = { Text("Descrição") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Categoria", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.filter { it.type == form.type }.forEach { category ->
                        FilterChip(
                            selected = form.categoryId == category.id,
                            onClick = { viewModel.setCategory(category.id) },
                            label = { Text(category.name) },
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                var accountMenu by remember { mutableStateOf(false) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Conta", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box {
                        OutlinedButton(onClick = { accountMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                accounts.firstOrNull { it.id == form.accountId }?.name ?: "Escolher",
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = accountMenu, onDismissRequest = { accountMenu = false }) {
                            accounts.forEach { account ->
                                DropdownMenuItem(
                                    text = { Text(account.name) },
                                    onClick = { viewModel.setAccount(account.id); accountMenu = false },
                                )
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Data", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (form.date == LocalDate.now()) "Hoje" else form.date.format(dateFormat),
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = viewModel::save,
                enabled = viewModel.canSave,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text(if (form.type == TransactionType.INCOME) "Salvar receita" else "Salvar despesa")
            }
            if (!viewModel.canSave) {
                Text(
                    "Informe o valor e escolha uma categoria.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (pickDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = form.date.toEpochDay() * DAY_MS)
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { viewModel.setDate(LocalDate.ofEpochDay(it / DAY_MS)) }
                    pickDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Cancelar") } },
        ) { DatePicker(state) }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir lançamento?") },
            text = { Text("Essa ação não pode ser desfeita.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.delete() }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}
