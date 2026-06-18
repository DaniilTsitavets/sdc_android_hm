package com.example.customerslist.data

interface CustomerRepository {
    fun getAll(): List<Customer>
    fun add(name: String, email: String): Customer
    fun delete(id: Long)
}