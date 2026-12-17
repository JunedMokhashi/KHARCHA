package com.junedmokhashi.kharcha

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.junedmokhashi.kharcha.data.TransactionRepository
import com.junedmokhashi.kharcha.data.SmsInboxScanner
import com.junedmokhashi.kharcha.domain.parser.SmsTransactionCandidate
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

    private val _smsCandidates = MutableStateFlow<List<SmsTransactionCandidate>>(emptyList())
    val smsCandidates: StateFlow<List<SmsTransactionCandidate>> = _smsCandidates.asStateFlow()
    private val _smsAmbiguousCount = MutableStateFlow(0)
    val smsAmbiguousCount: StateFlow<Int> = _smsAmbiguousCount.asStateFlow()
    private val _smsBusy = MutableStateFlow(false)
    val smsBusy: StateFlow<Boolean> = _smsBusy.asStateFlow()
    private val _smsMessage = MutableStateFlow<String?>(null)
    val smsMessage: StateFlow<String?> = _smsMessage.asStateFlow()

    private var smsScanRequested = false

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

    fun scanSms(context: Context) {
        if (_smsBusy.value) {
            // Do not lose an inbox change that arrives during an active scan.
            smsScanRequested = true
            return
        }
        _smsBusy.value = true
        _smsMessage.value = null
        viewModelScope.launch {
            try {
                val importedKeys = repository.importedSmsKeys()
                val latestImportedTimestamp = repository.latestImportedSmsTimestamp()
                val result = SmsInboxScanner.scan(context, importedKeys, latestImportedTimestamp)
                _smsCandidates.value = result.candidates
                _smsAmbiguousCount.value = result.ambiguousCount
                _smsMessage.value = if (result.candidates.isEmpty()) {
                    "No new recognizable payment messages found."
                } else {
                    "${result.candidates.size} candidate(s) ready for review."
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: SecurityException) {
                _smsMessage.value = "SMS permission is required to scan messages."
            } catch (_: Exception) {
                _smsMessage.value = "SMS messages could not be scanned. Please try again."
            } finally {
                _smsBusy.value = false
                if (smsScanRequested) {
                    smsScanRequested = false
                    scanSms(context)
                }
            }
        }
    }

    fun importSmsCandidates(candidates: List<SmsTransactionCandidate>, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            try {
                val imported = repository.importSmsTransactions(candidates)
                _smsCandidates.value = emptyList()
                _smsAmbiguousCount.value = 0
                _smsMessage.value = "$imported transaction(s) imported. Previously imported messages were skipped."
                onComplete(imported)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _smsMessage.value = "The selected transactions could not be saved. Please try again."
                onComplete(-1)
            }
        }
    }

    fun dismissSmsReview() {
        _smsCandidates.value = emptyList()
        _smsAmbiguousCount.value = 0
    }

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
