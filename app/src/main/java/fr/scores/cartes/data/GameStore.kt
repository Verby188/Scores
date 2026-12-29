package fr.scores.cartes.data

import android.util.AtomicFile
import fr.scores.cartes.model.Game
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class SavedState(
    val games: List<Game> = emptyList(),
    val lastNames: List<String> = emptyList(),
    /** Joueurs habituels ; null dans les fichiers d'avant cette liste. */
    val roster: List<String>? = null,
) {
    val players: List<String> get() = roster ?: distinctNames(games.flatMap { g -> g.players.map { it.name } } + lastNames)

    fun withPlayers(names: List<String>) = copy(roster = distinctNames(players + names))

    /** Ajoute les parties et joueurs de [other] ; une partie présente des deux côtés garde sa version la plus récente. */
    fun merge(other: SavedState) = withPlayers(other.players).copy(
        games = (games + other.games).groupBy { it.id }.values.map { same -> same.maxBy { it.updatedAt } }
            .sortedByDescending { it.updatedAt },
        lastNames = lastNames.ifEmpty { other.lastNames },
    )

    fun encode(): ByteArray = json.encodeToString(this).encodeToByteArray()

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        private fun distinctNames(names: List<String>) = names.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }

        /** Lève [IllegalArgumentException] si ce n'est pas une sauvegarde. */
        fun decode(bytes: ByteArray): SavedState = json.decodeFromString(bytes.decodeToString())
    }
}

/** Sauvegarde locale de toutes les parties dans un fichier JSON. */
class GameStore(private val file: File) {
    private val atomic = AtomicFile(file)

    fun load(): SavedState {
        if (!file.exists()) return SavedState()
        return try {
            SavedState.decode(atomic.readFully())
        } catch (e: IllegalArgumentException) {
            // Fichier illisible : on le met de côté plutôt que de l'écraser.
            file.copyTo(File(file.path + ".corrompu"), overwrite = true)
            SavedState()
        }
    }

    fun save(state: SavedState) {
        val out = atomic.startWrite()
        try {
            out.write(state.encode())
            atomic.finishWrite(out)
        } catch (e: java.io.IOException) {
            atomic.failWrite(out)
            throw e
        }
    }
}
