package fr.scores.cartes.data

import android.util.AtomicFile
import fr.scores.cartes.model.Game
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class SavedState(val games: List<Game> = emptyList(), val lastNames: List<String> = emptyList())

/** Sauvegarde locale de toutes les parties dans un fichier JSON. */
class GameStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val atomic = AtomicFile(file)

    fun load(): SavedState {
        if (!file.exists()) return SavedState()
        return try {
            json.decodeFromString(atomic.readFully().decodeToString())
        } catch (e: IllegalArgumentException) {
            // Fichier illisible : on le met de côté plutôt que de l'écraser.
            file.copyTo(File(file.path + ".corrompu"), overwrite = true)
            SavedState()
        }
    }

    fun save(state: SavedState) {
        val out = atomic.startWrite()
        try {
            out.write(json.encodeToString(state).encodeToByteArray())
            atomic.finishWrite(out)
        } catch (e: java.io.IOException) {
            atomic.failWrite(out)
            throw e
        }
    }
}
