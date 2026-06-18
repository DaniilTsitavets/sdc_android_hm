package com.example.customerslist.data

class InMemoryCustomerRepository : CustomerRepository {

    private var nextId = 1L
    private val customers = mutableListOf<Customer>()

    override fun getAll(): List<Customer> = customers.toList()

    override fun add(name: String, email: String): Customer {
        val customer = Customer(id = nextId++, name = name, email = email)
        customers.add(customer)
        return customer
    }

    override fun delete(id: Long) {
        customers.removeAll { it.id == id }
    }
}