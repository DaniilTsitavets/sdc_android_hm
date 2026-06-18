package com.example.customerslist.di

import com.example.customerslist.data.CustomerRepository
import com.example.customerslist.data.InMemoryCustomerRepository
import com.example.customerslist.domain.CustomerInteractor
import com.example.customerslist.presentation.CustomersViewModelFactory

class AppContainer {

    private val customerRepository: CustomerRepository = InMemoryCustomerRepository()

    private val customerInteractor = CustomerInteractor(customerRepository)

    val customersViewModelFactory = CustomersViewModelFactory(customerInteractor)
}