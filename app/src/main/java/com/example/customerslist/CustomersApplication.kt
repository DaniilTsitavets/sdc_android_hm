package com.example.customerslist

import android.app.Application
import com.example.customerslist.di.AppContainer

class CustomersApplication : Application() {

    val appContainer: AppContainer by lazy {
        AppContainer()
    }
}