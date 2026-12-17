package com.junedmokhashi.kharcha

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.junedmokhashi.kharcha.data.TransactionRepository

class KharchaViewModelFactory(
    private val repository: TransactionRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(KharchaViewModel::class.java)) {
            return KharchaViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
