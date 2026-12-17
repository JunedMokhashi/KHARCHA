package com.junedmokhashi.kharcha

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.junedmokhashi.kharcha.data.TransactionRepository
import com.junedmokhashi.kharcha.data.local.TransactionEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KharchaViewModel(
    private val repository: TransactionRepository
) : ViewModel() {
    val transactions: StateFlow<List<TransactionEntity>> =
        repository.observeTransactions().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun addTransaction(amountPaise: Long, direction: String, title: String, category: String) {
        viewModelScope.launch {
            repository.addManualTransaction(amountPaise, direction, title, category)
        }
    }
}
