package fr.scores.cartes

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import fr.scores.cartes.data.GameStore
import fr.scores.cartes.data.SavedState
import fr.scores.cartes.model.Game
import java.io.File
import java.util.UUID

class ScoresViewModel(app: Application) : AndroidViewModel(app) {
    private val store = GameStore(File(app.filesDir, "parties.json"))

    var state by mutableStateOf(store.load())
        private set

    fun game(id: String) = state.games.find { it.id == id }

    private fun commit(new: SavedState) {
        state = new
        store.save(new)
    }

    fun create(game: Game): String {
        commit(SavedState(listOf(game) + state.games, game.activePlayers.map { it.name }))
        return game.id
    }

    fun update(id: String, change: (Game) -> Game) {
        val current = game(id) ?: return
        val changed = change(current)
        if (changed == current) return
        val others = state.games.filter { it.id != id }
        commit(state.copy(games = listOf(changed.copy(updatedAt = System.currentTimeMillis())) + others))
    }

    fun delete(id: String) = commit(state.copy(games = state.games.filter { it.id != id }))

    fun rematch(id: String): String? =
        game(id)?.let { create(it.rematch(UUID.randomUUID().toString(), System.currentTimeMillis())) }
}
