package fr.scores.cartes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.scores.cartes.ScoresViewModel
import fr.scores.cartes.model.GameType

private data class Route(val setup: GameType? = null, val gameId: String? = null, val stats: Boolean = false) {
    val depth get() = if (gameId != null) 2 else if (setup != null || stats) 1 else 0
}

/** Glissement court dans le sens de la navigation, avec fondu. */
fun slide(forward: Boolean): ContentTransform {
    val sign = if (forward) 1 else -1
    return (slideInHorizontally(tween(260)) { sign * it / 6 } + fadeIn(tween(200, 40))) togetherWith
        (slideOutHorizontally(tween(260)) { -sign * it / 6 } + fadeOut(tween(120)))
}

@Composable
fun ScoresApp(vm: ScoresViewModel = viewModel { ScoresViewModel(this[APPLICATION_KEY]!!) }) {
    var setupType by rememberSaveable { mutableStateOf<GameType?>(null) }
    var gameId by rememberSaveable { mutableStateOf<String?>(null) }
    var stats by rememberSaveable { mutableStateOf(false) }
    val homeList = rememberLazyListState()
    val home = { setupType = null; gameId = null; stats = false }
    val route = Route(setupType, gameId?.takeIf { vm.game(it) != null }, stats)

    // Pendant une partie, l'écran ne s'éteint pas entre deux manches.
    val view = LocalView.current
    DisposableEffect(route.gameId != null) {
        view.keepScreenOn = route.gameId != null
        onDispose { view.keepScreenOn = false }
    }

    BackHandler(enabled = route.depth > 0) { home() }
    ScoresTheme {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            AnimatedContent(
                route,
                transitionSpec = { slide(forward = targetState.depth >= initialState.depth) },
                label = "écran",
            ) { shown ->
                val game = shown.gameId?.let(vm::game)
                when {
                    game != null -> ScoresTheme(game.type) {
                        GameScreen(
                            game = game,
                            roster = vm.state.players,
                            onForget = vm::forgetPlayer,
                            onChange = { change -> vm.update(game.id, change) },
                            onBack = home,
                            onRematch = { gameId = vm.rematch(game.id) },
                        )
                    }
                    shown.setup != null -> ScoresTheme(shown.setup) {
                        SetupScreen(
                            type = shown.setup,
                            lastNames = vm.state.lastNames,
                            roster = vm.state.players,
                            onForget = vm::forgetPlayer,
                            onBack = home,
                            onStart = { gameId = vm.create(it); setupType = null },
                        )
                    }
                    shown.stats -> StatsScreen(vm.state.games, home)
                    shown.depth == 0 -> HomeScreen(
                        games = vm.state.games,
                        listState = homeList,
                        onNew = { setupType = it },
                        onOpen = { gameId = it },
                        onDelete = vm::delete,
                        onStats = { stats = true },
                        onExport = vm::exportTo,
                        onImport = vm::importFrom,
                        message = vm.message,
                        onMessageShown = { vm.message = null },
                    )
                }
            }
        }
    }
}
