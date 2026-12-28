package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.GameHudScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.NewGameScreen
import com.example.ui.theme.EducationEmpireTheme
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EducationEmpireTheme(darkTheme = true) {
                val destination by gameViewModel.destination.collectAsStateWithLifecycle()
                val saves by gameViewModel.allSaves.collectAsStateWithLifecycle()

                when (destination) {
                    AppDestination.MainMenu -> MainMenuScreen(
                        saves = saves,
                        onNewGame = { gameViewModel.navigateToNewGame() },
                        onContinueSave = { saveId -> gameViewModel.continueSave(saveId) }
                    )
                    AppDestination.NewGame -> NewGameScreen(
                        onBack = { gameViewModel.navigateToMainMenu() },
                        onCreateGame = { name, year, mode, city ->
                            gameViewModel.createNewGame(name, year, mode, city)
                        }
                    )
                    AppDestination.Playing -> GameHudScreen(viewModel = gameViewModel)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        gameViewModel.saveSnapshotNow()
    }
}
