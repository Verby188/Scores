package fr.scores.cartes.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.scores.cartes.model.Game
import fr.scores.cartes.model.GameType
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen(
    games: List<Game>,
    listState: LazyListState,
    onNew: (GameType) -> Unit,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onStats: () -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
    message: String?,
    onMessageShown: () -> Unit,
) {
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) onExport(it)
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) onImport(it) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            onMessageShown()
        }
    }
    var deleting by remember { mutableStateOf<Game?>(null) }
    Scaffold(
        topBar = {
            AppBar("Scores de cartes") {
                TextButton(onStats) { Text("Statistiques") }
                var menu by remember { mutableStateOf(false) }
                Box {
                    IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "Menu") }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(
                            { Text("Exporter mes parties") },
                            { menu = false; exporter.launch("scores-de-cartes.json") },
                            enabled = games.isNotEmpty(),
                        )
                        // Certains gestionnaires de fichiers ne reconnaissent pas le type JSON.
                        DropdownMenuItem({ Text("Importer des parties") }, { menu = false; importer.launch(arrayOf("*/*")) })
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (games.isNotEmpty()) {
                item { SectionTitle("Mes parties") }
                items(games, key = { it.id }) { game ->
                    SavedGame(game, Modifier.animateItem(), { onOpen(game.id) }, { deleting = game })
                }
            }
            item { SectionTitle("Nouvelle partie") }
            items(GameType.entries.chunked(2), key = { it.first().name }) { row ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { type -> TypeCard(type, Modifier.weight(1f).fillMaxHeight()) { onNew(type) } }
                }
            }
        }
    }
    deleting?.let { game ->
        ConfirmDialog(
            "Supprimer cette partie ?",
            "${game.type.label} : elle disparaîtra aussi des statistiques.",
            "Supprimer",
            { deleting = null },
        ) { onDelete(game.id) }
    }
}

@Composable
fun SectionTitle(text: String) =
    Text(text, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleMedium)

@Composable
private fun SavedGame(game: Game, modifier: Modifier, onOpen: () -> Unit, onDelete: () -> Unit) {
    Card(onOpen, modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp).background(game.type.accent, RoundedCornerShape(14.dp)), Alignment.Center) {
                Text(game.type.symbol, color = Color.White, style = MaterialTheme.typography.titleLarge)
            }
            Column(Modifier.weight(1f)) {
                val status = if (game.isOver) "terminée" else "manche ${game.rounds.size + 1}"
                Text("${game.type.label} · $status", style = MaterialTheme.typography.titleMedium)
                Text(
                    game.ranking.joinToString("   ") { "${it.entry.name} ${it.total}" },
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(game.updatedAt)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton(onDelete) {
                Icon(Icons.Default.Delete, "Supprimer la partie", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TypeCard(type: GameType, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick, modifier, colors = CardDefaults.cardColors(type.accent, Color.White)) {
        Box(Modifier.fillMaxSize()) {
            // Grand symbole en filigrane, comme l'enseigne d'une carte.
            Text(
                type.symbol,
                Modifier.align(Alignment.TopEnd).padding(end = 12.dp).clearAndSetSemantics {},
                color = Color.White.copy(alpha = .28f), fontSize = 56.sp, fontWeight = FontWeight.Bold,
            )
            Column(Modifier.padding(16.dp, 56.dp, 16.dp, 16.dp)) {
                Text(type.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(type.hint, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
