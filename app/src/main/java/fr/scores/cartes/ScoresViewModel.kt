package fr.scores.cartes

import android.app.Application
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import fr.scores.cartes.data.GameStore
import fr.scores.cartes.data.SavedState
import fr.scores.cartes.model.Game
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class ScoresViewModel(app: Application) : AndroidViewModel(app) {
    private val store = GameStore(File(app.filesDir, "parties.json"))
    private val writer = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    var state by mutableStateOf(store.load())
        private set

    /** Résultat d'un export ou d'un import, à afficher une fois. */
    var message by mutableStateOf<String?>(null)

    /** Attend la fin des sauvegardes : l'écran peut être rouvert, et le fichier relu, juste après. */
    override fun onCleared() {
        writer.shutdown()
        writer.awaitTermination(2, TimeUnit.SECONDS)
    }

    fun game(id: String) = state.games.find { it.id == id }

    private fun commit(new: SavedState) {
        state = new
        // Hors du fil d'affichage ; un seul fil, donc les sauvegardes restent dans l'ordre.
        writer.execute { store.save(new) }
    }

    fun create(game: Game): String {
        val names = game.activePlayers.map { it.name }
        commit(state.withPlayers(names).copy(games = listOf(game) + state.games, lastNames = names))
        return game.id
    }

    fun update(id: String, change: (Game) -> Game) {
        val current = game(id) ?: return
        val changed = change(current)
        if (changed == current) return
        val others = state.games.filter { it.id != id }
        val newNames = changed.players.map { it.name } - current.players.map { it.name }.toSet()
        val base = if (newNames.isEmpty()) state else state.withPlayers(newNames)
        commit(base.copy(games = listOf(changed.copy(updatedAt = System.currentTimeMillis())) + others))
    }

    fun delete(id: String) = commit(state.copy(roster = state.players, games = state.games.filter { it.id != id }))

    fun forgetPlayer(name: String) = commit(state.copy(roster = state.players - name))

    fun rematch(id: String): String? =
        game(id)?.let { create(it.rematch(UUID.randomUUID().toString(), System.currentTimeMillis())) }

    fun exportTo(uri: Uri) {
        val snapshot = state
        inBackground("L'export a échoué.") {
            // « wt » vide d'abord le fichier, s'il en remplace un plus long.
            val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt") ?: throw IOException()
            out.use { it.write(snapshot.encode()) }
            main.post { message = "${count(snapshot.games.size)} exportée${if (snapshot.games.size > 1) "s" else ""}." }
        }
    }

    fun importFrom(uri: Uri) = inBackground("Ce fichier n'est pas une sauvegarde de Scores de cartes.") {
        val input = getApplication<Application>().contentResolver.openInputStream(uri) ?: throw IOException()
        val read = SavedState.decode(input.use { it.readBytes() })
        val valid = read.copy(games = read.games.filter { it.isValid })
        main.post {
            if (valid.games.isEmpty()) message = "Aucune partie dans ce fichier." else {
                commit(state.merge(valid))
                message = "${count(valid.games.size)} importée${if (valid.games.size > 1) "s" else ""}."
            }
        }
    }

    private fun count(n: Int) = if (n > 1) "$n parties" else "$n partie"

    private fun inBackground(failure: String, work: () -> Unit) = writer.execute {
        try {
            work()
        } catch (e: IOException) {
            main.post { message = failure }
        } catch (e: IllegalArgumentException) {
            main.post { message = failure }
        } catch (e: SecurityException) {
            main.post { message = failure }
        }
    }
}
