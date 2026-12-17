package com.junedmokhashi.kharcha

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.junedmokhashi.kharcha.data.TransactionRepository
import com.junedmokhashi.kharcha.data.local.TransactionEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KharchaViewModel(
    private val repository: TransactionRepository
) : ViewModel() {
    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    private val _saveError = MutableStateFlow<String?>(null)
    val saveError: StateFlow<String?> = _saveError.asStateFlow()

    val transactions: StateFlow<List<TransactionEntity>> =
        repository.observeTransactions()
            .catch { error ->
                if (error is CancellationException) throw error
                _loadError.value = "Your transactions could not be loaded. Please restart the app and try again."
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    fun clearSaveError() {
        _saveError.value = null
    }

    fun addTransaction(
        amountPaise: Long,
        direction: String,
        title: String,
        category: String,
        onComplete: (Boolean) -> Unit
    ) {
        _saveError.value = null
        viewModelScope.launch {
            try {
                repository.addManualTransaction(amountPaise, direction, title, category)
                onComplete(true)
            } catch (error: CancellationException) {
                throw error
            } catch (_: IllegalArgumentException) {
                _saveError.value = "Please check the amount, description, and category."
                onComplete(false)
            } catch (_: Exception) {
                _saveError.value = "The transaction could not be saved. Your existing data has not been intentionally changed."
                onComplete(false)
            }
        }
    }
}
