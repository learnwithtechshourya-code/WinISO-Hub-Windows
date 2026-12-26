package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.data.local.WinIsoDatabase
import com.example.data.repository.AdminRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.IsoRepository
import com.example.ui.MainScreen
import com.example.ui.MainViewModel
import com.example.ui.MainViewModelFactory
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val db = WinIsoDatabase.getDatabase(applicationContext)
        val firestore = try {
            if (FirebaseApp.getApps(applicationContext).isNotEmpty()) {
                FirebaseFirestore.getInstance(
                    applicationContext.getString(R.string.firestore_database_id)
                )
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
        val isoRepo = IsoRepository(db.winIsoDao())
        val authRepo = AuthRepository(db.winIsoDao())
        val adminRepo = AdminRepository(db.winIsoDao(), firestore)
        MainViewModelFactory(isoRepo, authRepo, adminRepo)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}

@androidx.compose.runtime.Composable
fun Greeting(name: String, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    androidx.compose.material3.Text(text = "Hello $name!", modifier = modifier)
}

