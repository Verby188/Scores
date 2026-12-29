package fr.scores.cartes.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.scores.cartes.model.Game
import fr.scores.cartes.model.GameType
import fr.scores.cartes.model.PlayerStats
import fr.scores.cartes.model.playerStats

@Composable
fun StatsScreen(games: List<Game>, onBack: () -> Unit) {
    var type by rememberSaveable { mutableStateOf<GameType?>(null) }
    val played = remember(games) { GameType.entries.filter { t -> games.any { it.type == t && it.isOver } } }
    val stats = remember(games, type) { playerStats(games, type) }

    Scaffold(topBar = { AppBar("Statistiques", onBack) }) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (played.isEmpty()) item {
                Section("Pas encore de partie terminée") {
                    Text(
                        "Les parties comptent dès qu'elles atteignent leur limite. " +
                            "Pour un jeu sans limite, choisissez « Terminer la partie » dans le menu de la partie.",
                    )
                }
            } else item {
                Choices("Jeu", listOf<GameType?>(null) + played, type, { it?.label ?: "Tous" }) { type = it }
            }
            items(stats, key = { it.name.lowercase() }) { StatRow(it, Modifier.animateItem()) }
        }
    }
}

@Composable
private fun StatRow(stat: PlayerStats, modifier: Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp, 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stat.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${stat.won} victoire" + if (stat.won > 1) "s" else "",
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                )
            }
            val share = stat.won.toFloat() / stat.played
            LinearProgressIndicator(
                progress = { share },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clearAndSetSemantics {},
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                drawStopIndicator = {},
            )
            val details = listOfNotNull(
                "${stat.played} partie" + if (stat.played > 1) "s" else "",
                "${(share * 100).toInt()} % gagnées",
                "série de ${stat.streak}".takeIf { stat.streak > 1 },
                stat.best?.let { "meilleur score $it" },
            )
            Text(
                details.joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
