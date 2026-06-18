package com.example.customerslist.domain

import com.example.customerslist.data.Customer
import com.example.customerslist.data.CustomerRepository

class CustomerInteractor(
    private val repository: CustomerRepository
) {
    fun loadCustomers(): List<Customer> = repository.getAll()

    fun addCustomer(name: String, email: String): List<Customer> {
        repository.add(name.trim(), email.trim())
        return repository.getAll()
    }

    fun deleteCustomer(id: Long): List<Customer> {
        repository.delete(id)
        return repository.getAll()
    }
}