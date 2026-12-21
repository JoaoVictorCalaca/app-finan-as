package com.financaspessoais.app.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.financaspessoais.app.AppContainer
import com.financaspessoais.app.FinanceApp
import com.financaspessoais.app.ui.edit.EditViewModel
import com.financaspessoais.app.ui.home.HomeViewModel
import com.financaspessoais.app.ui.reports.ReportsViewModel
import com.financaspessoais.app.ui.settings.SettingsViewModel
import com.financaspessoais.app.ui.transactions.TransactionsViewModel

private fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanceApp).container

object AppViewModelFactory {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { container().let { HomeViewModel(it.repository, it.selectedMonth) } }
        initializer { container().let { TransactionsViewModel(it.repository, it.selectedMonth) } }
        initializer { container().let { ReportsViewModel(it.repository, it.selectedMonth) } }
        initializer { container().let { SettingsViewModel(it.repository, it.settings) } }
        initializer { EditViewModel(container().repository, createSavedStateHandle()) }
    }
}
