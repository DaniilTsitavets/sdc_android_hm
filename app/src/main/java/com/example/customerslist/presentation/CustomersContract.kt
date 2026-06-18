package com.example.customerslist.presentation

import com.example.customerslist.data.Customer

object CustomersContract {

    sealed interface Intent {
        data object Load : Intent
        data class AddCustomer(val name: String, val email: String) : Intent
        data class DeleteCustomer(val id: Long) : Intent
    }

    data class State(
        val customers: List<Customer> = emptyList(),
        val isLoading: Boolean = false,
        val isEmpty: Boolean = false
    )

    sealed interface Effect {
        data class ShowMessage(val text: String) : Effect
    }
}