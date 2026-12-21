package com.financaspessoais.app

import android.app.Application
import android.content.Context
import com.financaspessoais.app.data.FinanceRepository
import com.financaspessoais.app.data.SettingsRepository
import com.financaspessoais.app.data.db.AppDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.YearMonth

/** Dependências do app, criadas uma vez. Sem framework de injeção: o app é pequeno. */
class AppContainer(context: Context) {
    private val database = AppDatabase.build(context)
    val repository = FinanceRepository(database)
    val settings = SettingsRepository(context)

    /** Mês escolhido, compartilhado entre Início, Lançamentos e Relatórios. */
    val selectedMonth = MutableStateFlow(YearMonth.now())
}

class FinanceApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
