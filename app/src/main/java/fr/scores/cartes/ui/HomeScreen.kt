package fr.scores.cartes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.scores.cartes.model.Game
import fr.scores.cartes.model.GameType
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen(games: List<Game>, onNew: (GameType) -> Unit, onOpen: (String) -> Unit, onDelete: (String) -> Unit) {
    var deleting by remember { mutableStateOf<Game?>(null) }
    Scaffold(topBar = { AppBar("Scores de cartes") }) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (games.isNotEmpty()) {
                item { SectionTitle("Mes parties") }
                items(games, key = { it.id }) { game -> SavedGame(game, { onOpen(game.id) }, { deleting = game }) }
            }
            item { SectionTitle("Nouvelle partie") }
            items(GameType.entries, key = { it.name }) { type -> TypeCard(type) { onNew(type) } }
        }
    }
    deleting?.let { game ->
        ConfirmDialog(
            "Supprimer cette partie ?",
            "${game.type.label} : tous les scores seront perdus.",
            "Supprimer",
            { deleting = null },
        ) { onDelete(game.id) }
    }
}

@Composable
fun SectionTitle(text: String) =
    Text(text, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleMedium)

@Composable
private fun SavedGame(game: Game, onOpen: () -> Unit, onDelete: () -> Unit) {
    Card(onOpen, colors = CardDefaults.cardColors(MaterialTheme.colorScheme.primaryContainer)) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val status = if (game.isOver) "terminée" else "manche ${game.rounds.size + 1}"
                Text("${game.type.label} · $status", style = MaterialTheme.typography.titleMedium)
                Text(game.ranking.joinToString("  ") { "${it.entry.name} ${it.total}" }, maxLines = 2)
                Text(
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(game.updatedAt)),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton(onDelete) { Icon(Icons.Default.Delete, "Supprimer la partie") }
        }
    }
}

@Composable
private fun TypeCard(type: GameType, onClick: () -> Unit) {
    Card(onClick, Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary) {
                Box(Modifier.size(44.dp), Alignment.Center) {
                    Text(type.symbol, style = MaterialTheme.typography.titleLarge)
                }
            }
            Column {
                Text(type.label, style = MaterialTheme.typography.titleMedium)
                Text(type.hint, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
