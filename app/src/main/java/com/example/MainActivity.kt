package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.db.AppDatabase
import com.example.db.AppRepository
import com.example.ui.ChatView
import com.example.ui.HomeView
import com.example.ui.SummaryView
import com.example.ui.theme.MyApplicationTheme
import com.example.utils.VoiceHelper
import com.example.viewmodel.AppScreen
import com.example.viewmodel.HomeViewModel

class MainActivity : ComponentActivity() {

    private lateinit var voiceHelper: VoiceHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        voiceHelper = VoiceHelper(this)

        // Initialize local persistence
        val database = AppDatabase.getDatabase(this)
        val repository = AppRepository(database.appDao())

        setContent {
            MyApplicationTheme {
                // Request critical permissions on startup
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { /* permissions granted */ }

                LaunchedEffect(Unit) {
                    permissionLauncher.launch(
                        arrayOf(
                            android.Manifest.permission.CAMERA,
                            android.Manifest.permission.RECORD_AUDIO
                        )
                    )
                }

                // Instantiate ViewModel with clean custom factory
                val homeViewModel: HomeViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            @Suppress("UNCHECKED_CAST")
                            return HomeViewModel(repository) as T
                        }
                    }
                )

                val currentScreen by homeViewModel.currentScreen.collectAsState()

                // High fidelity crossfade between Screens (Home, Chat, Summary details)
                Crossfade(
                    targetState = currentScreen,
                    modifier = Modifier.fillMaxSize(),
                    label = "screen_routing"
                ) { screen ->
                    when (screen) {
                        is AppScreen.Home -> {
                            HomeView(
                                viewModel = homeViewModel,
                                voiceHelper = voiceHelper,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        is AppScreen.Chat -> {
                            ChatView(
                                viewModel = homeViewModel,
                                voiceHelper = voiceHelper,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        is AppScreen.Summary -> {
                            SummaryView(
                                viewModel = homeViewModel,
                                voiceHelper = voiceHelper,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        voiceHelper.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        voiceHelper.shutdown()
    }
}
