package com.example.customerslist.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.customerslist.domain.CustomerInteractor

class CustomersViewModelFactory(
    private val interactor: CustomerInteractor
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CustomersViewModel::class.java)) {
            return CustomersViewModel(interactor) as T
        }
        error("Unknown ViewModel class: ${modelClass.name}")
    }
}