package com.example.mybazar

import android.app.Application
import com.example.mybazar.data.ShoppingDatabase
import com.example.mybazar.data.ShoppingRepository
import com.example.mybazar.data.ShoppingRepositoryImpl

class MyBazarApp : Application() {

    val database: ShoppingDatabase by lazy {
        ShoppingDatabase.getDatabase(this)
    }

    val repository: ShoppingRepository by lazy {
        ShoppingRepositoryImpl(database.shoppingDao())
    }
}
