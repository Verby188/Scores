package fr.scores.cartes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.scores.cartes.ScoresViewModel
import fr.scores.cartes.model.GameType

private val Light = lightColorScheme(
    primary = Color(0xFF1B5E43), onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE9DB), onPrimaryContainer = Color(0xFF06291B),
    secondaryContainer = Color(0xFFDDE8E1), onSecondaryContainer = Color(0xFF1A2B23),
    tertiaryContainer = Color(0xFFFBE3A6), onTertiaryContainer = Color(0xFF3B2A00),
    background = Color(0xFFF7F9F7), surface = Color(0xFFF7F9F7),
    surfaceContainerHighest = Color(0xFFE6EDE8), surfaceVariant = Color(0xFFE6EDE8),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF8FD3B3), onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF1B5E43), onPrimaryContainer = Color(0xFFCDE9DB),
    secondaryContainer = Color(0xFF33443B), onSecondaryContainer = Color(0xFFDDE8E1),
    tertiaryContainer = Color(0xFF5C4500), onTertiaryContainer = Color(0xFFFBE3A6),
    background = Color(0xFF101512), surface = Color(0xFF101512),
    surfaceContainerHighest = Color(0xFF232B26), surfaceVariant = Color(0xFF232B26),
)

@Composable
fun ScoresApp(vm: ScoresViewModel = viewModel { ScoresViewModel(this[APPLICATION_KEY]!!) }) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light) {
        var setupType by rememberSaveable { mutableStateOf<GameType?>(null) }
        var gameId by rememberSaveable { mutableStateOf<String?>(null) }
        val home = { setupType = null; gameId = null }
        val type = setupType
        val game = gameId?.let(vm::game)

        BackHandler(enabled = type != null || game != null) { home() }
        when {
            game != null -> GameScreen(
                game = game,
                onChange = { change -> vm.update(game.id, change) },
                onBack = home,
                onRematch = { gameId = vm.rematch(game.id) },
            )
            type != null -> SetupScreen(
                type = type,
                lastNames = vm.state.lastNames,
                onBack = home,
                onStart = { gameId = vm.create(it); setupType = null },
            )
            else -> HomeScreen(
                games = vm.state.games,
                onNew = { setupType = it },
                onOpen = { gameId = it },
                onDelete = vm::delete,
            )
        }
    }
}
