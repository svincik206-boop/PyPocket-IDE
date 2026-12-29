package com.pypocket.ide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.pypocket.ide.ui.IdeViewModel
import com.pypocket.ide.ui.PyPocketApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PyPocketApplication
        val factory = IdeViewModel.Factory(
            fileRepo = app.fileRepository,
            settingsRepo = app.settingsRepository,
            pythonEngine = app.pythonEngine,
            versionManager = app.pythonVersionManager
        )
        val viewModel = ViewModelProvider(this, factory)[IdeViewModel::class.java]

        setContent {
            PyPocketApp(viewModel = viewModel)
        }
    }
}
