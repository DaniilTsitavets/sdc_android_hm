package com.example.customerslist.presentation

import com.example.customerslist.data.Customer
import com.example.customerslist.presentation.CustomersContract.State

object CustomersReducer {

    fun loading(previous: State): State =
        previous.copy(isLoading = true)

    fun customersLoaded(previous: State, customers: List<Customer>): State =
        previous.copy(
            customers = customers,
            isLoading = false,
            isEmpty = customers.isEmpty()
        )
}
