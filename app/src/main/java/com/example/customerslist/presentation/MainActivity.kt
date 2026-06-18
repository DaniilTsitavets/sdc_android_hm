package com.example.customerslist.presentation

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.customerslist.CustomersApplication
import com.example.customerslist.databinding.ActivityMainBinding
import com.example.customerslist.databinding.DialogAddCustomerBinding
import com.example.customerslist.presentation.CustomersContract.Effect
import com.example.customerslist.presentation.CustomersContract.Intent
import com.example.customerslist.presentation.CustomersContract.State
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val viewModel: CustomersViewModel by viewModels {
        (application as CustomersApplication).appContainer.customersViewModelFactory
    }

    private val adapter = CustomersAdapter(onDelete = { id ->
        viewModel.accept(Intent.DeleteCustomer(id))
    })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        binding.recyclerCustomers.adapter = adapter

        binding.fabAdd.setOnClickListener { showAddDialog() }

        observeMvi()
    }

    private fun observeMvi() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch { viewModel.effect.collect(::handleEffect) }
            }
        }
    }

    private fun render(state: State) = with(binding) {
        progress.visibility = if (state.isLoading) View.VISIBLE else View.GONE
        textEmpty.visibility = if (state.isEmpty) View.VISIBLE else View.GONE
        recyclerCustomers.visibility = if (state.isEmpty || state.isLoading) View.GONE else View.VISIBLE
        adapter.submitList(state.customers)
    }

    private fun handleEffect(effect: Effect) {
        when (effect) {
            is Effect.ShowMessage -> Toast.makeText(this, effect.text, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAddDialog() {
        val dialogBinding = DialogAddCustomerBinding.inflate(layoutInflater)
        AlertDialog.Builder(this)
            .setTitle("Add Customer")
            .setView(dialogBinding.root)
            .setPositiveButton("Add") { _, _ ->
                val name = dialogBinding.editName.text.toString().trim()
                val email = dialogBinding.editEmail.text.toString().trim()
                if (name.isNotEmpty() && email.isNotEmpty()) {
                    viewModel.accept(Intent.AddCustomer(name, email))
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}