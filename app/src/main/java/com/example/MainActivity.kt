package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.HisabRepository
import com.example.ui.screens.MyHisabApp
import com.example.ui.viewmodel.HisabViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = AppDatabase.getInstance(applicationContext)
    val repository = HisabRepository(database)
    val viewModel = ViewModelProvider(this, HisabViewModel.Factory(repository))[HisabViewModel::class.java]

    setContent {
      MyHisabApp(viewModel = viewModel)
    }
  }
}
