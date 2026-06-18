package com.example.customerslist.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.customerslist.domain.CustomerInteractor
import com.example.customerslist.presentation.CustomersContract.Effect
import com.example.customerslist.presentation.CustomersContract.Intent
import com.example.customerslist.presentation.CustomersContract.State
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class CustomersViewModel(
    private val interactor: CustomerInteractor
) : ViewModel() {

    private val intents = Channel<Intent>(Channel.UNLIMITED)

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<Effect>()
    val effect: SharedFlow<Effect> = _effect.asSharedFlow()

    init {
        viewModelScope.launch {
            intents.receiveAsFlow().collect(::handleIntent)
        }
        accept(Intent.Load)
    }

    fun accept(intent: Intent) {
        viewModelScope.launch {
            intents.send(intent)
        }
    }

    private suspend fun handleIntent(intent: Intent) {
        when (intent) {
            Intent.Load -> {
                _state.value = CustomersReducer.loading(_state.value)
                _state.value = CustomersReducer.customersLoaded(
                    previous = _state.value,
                    customers = interactor.loadCustomers()
                )
            }
            is Intent.AddCustomer -> {
                val customers = interactor.addCustomer(intent.name, intent.email)
                _state.value = CustomersReducer.customersLoaded(_state.value, customers)
                _effect.emit(Effect.ShowMessage("Customer \"${intent.name}\" added"))
            }
            is Intent.DeleteCustomer -> {
                val customers = interactor.deleteCustomer(intent.id)
                _state.value = CustomersReducer.customersLoaded(_state.value, customers)
                _effect.emit(Effect.ShowMessage("Customer deleted"))
            }
        }
    }
}