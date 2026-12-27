package fr.scores.cartes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.scores.cartes.model.Game

@Composable
fun GameScreen(game: Game, onChange: ((Game) -> Game) -> Unit, onBack: () -> Unit, onRematch: () -> Unit) {
    // Manche en cours de saisie : null = aucune, game.rounds.size = nouvelle manche.
    var editing by rememberSaveable(game.id) { mutableStateOf<Int?>(null) }
    var showPlayers by rememberSaveable(game.id) { mutableStateOf(false) }
    var confirmRematch by remember { mutableStateOf(false) }

    val round = editing
    if (round != null) {
        BackHandler { editing = null }
        RoundScreen(
            game = game,
            index = round,
            onBack = { editing = null },
            onSave = { scores, pending ->
                editing = null
                onChange { if (round >= it.rounds.size) it.addRound(scores, pending) else it.editRound(round, scores, pending) }
            },
            onDelete = { editing = null; onChange { it.deleteRound(round) } },
        )
        return
    }
    if (showPlayers) {
        BackHandler { showPlayers = false }
        PlayersScreen(game, onChange) { showPlayers = false }
        return
    }

    Scaffold(
        topBar = {
            AppBar(game.type.label, onBack) {
                IconButton({ showPlayers = true }) { Icon(Icons.Default.Person, "Gérer les joueurs") }
                var menu by remember { mutableStateOf(false) }
                Box {
                    IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "Menu") }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text("Rejouer avec les mêmes joueurs") }, { menu = false; confirmRematch = true })
                    }
                }
            }
        },
        bottomBar = {
            Button(
                { editing = game.rounds.size },
                Modifier.navigationBarsPadding().fillMaxWidth().padding(16.dp, 8.dp),
            ) { Text("Saisir la manche ${game.rounds.size + 1}") }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (game.isOver) WinnerCard(game) { confirmRematch = true }
            DealerCard(game) { id -> onChange { it.setDealer(id) } }
            Ranking(game)
            if (game.rounds.isNotEmpty()) History(game) { editing = it }
        }
    }
    if (confirmRematch) ConfirmDialog(
        "Nouvelle partie ?",
        "Une partie de ${game.type.label} démarre à zéro avec les joueurs présents. Celle-ci reste enregistrée.",
        "Rejouer",
        { confirmRematch = false },
        onRematch,
    )
}

@Composable
private fun WinnerCard(game: Game, onRematch: () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.tertiaryContainer)) {
        Column(Modifier.padding(16.dp, 12.dp)) {
            val names = game.winners.map { it.name }
            Text("Partie terminée", style = MaterialTheme.typography.labelLarge)
            Text(
                if (names.size == 1) "Victoire : ${names[0]}" else "Égalité : ${names.joinToString(", ")}",
                style = MaterialTheme.typography.headlineSmall,
            )
            TextButton(onRematch) { Text("Rejouer") }
        }
    }
}

@Composable
private fun DealerCard(game: Game, onPick: (Int) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.primaryContainer)) {
        Row(Modifier.padding(16.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val number = game.rounds.size + 1
                val info = listOfNotNull(
                    "Manche $number" + (game.maxRounds?.takeIf { number <= it }?.let { " sur $it" } ?: ""),
                    game.type.roundInfo(number),
                )
                Text(info.joinToString(" · "), style = MaterialTheme.typography.labelLarge)
                Text("${game.dealer.name} distribue", style = MaterialTheme.typography.headlineSmall)
                val pending = game.pendingBefore(game.rounds.size)
                if (pending > 0) Text("$pending points en litige", style = MaterialTheme.typography.bodyMedium)
                Text("Ensuite : ${game.nextDealer.name}", style = MaterialTheme.typography.bodyMedium)
            }
            Box {
                TextButton({ menu = true }) { Text("Changer") }
                DropdownMenu(menu, { menu = false }) {
                    game.activePlayers.forEach { p ->
                        DropdownMenuItem({ Text(p.name) }, { menu = false; onPick(p.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Ranking(game: Game) {
    val rule = if (game.highWins) "le plus haut gagne" else "le plus bas gagne"
    val limit = game.target?.let { " · fin à $it" }.orEmpty()
    Column {
        SectionTitle("Classement")
        Text(rule + limit, style = MaterialTheme.typography.bodySmall)
        game.ranking.forEach { r ->
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${r.rank}", Modifier.width(32.dp), style = MaterialTheme.typography.titleMedium)
                Column(Modifier.weight(1f)) {
                    Text(r.entry.name, style = MaterialTheme.typography.titleMedium)
                    if (game.teams.isNotEmpty()) Text(
                        game.activePlayers.filter { it.teamId == r.entry.id }.joinToString(", ") { it.name },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text("${r.total}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun History(game: Game, onEdit: (Int) -> Unit) {
    val entries = game.entries
    val faded = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        SectionTitle("Manches")
        Text("Touchez une manche pour la corriger.", style = MaterialTheme.typography.bodySmall)
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            Row(Modifier.padding(vertical = 8.dp)) {
                Cell("", 36)
                entries.forEach { Cell(it.name, 84, FontWeight.Bold) }
                Cell("Donne", 84, FontWeight.Bold)
            }
            if (entries.any { it.startScore != 0 }) Row(Modifier.padding(vertical = 8.dp)) {
                Cell("Dép.", 36)
                entries.forEach { Cell(if (it.startScore != 0) signed(it.startScore) else "–", 84) }
            }
            game.rounds.forEachIndexed { i, round ->
                Row(Modifier.clickable { onEdit(i) }.padding(vertical = 12.dp)) {
                    Cell("${i + 1}", 36)
                    entries.forEach { e -> Cell(round.scores[e.id]?.let(::signed) ?: "–", 84) }
                    Text(
                        game.players.find { it.id == round.dealerId }?.name.orEmpty(),
                        Modifier.width(84.dp), faded, textAlign = TextAlign.Center,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun Cell(text: String, width: Int, weight: FontWeight? = null) = Text(
    text, Modifier.width(width.dp), fontWeight = weight, textAlign = TextAlign.Center,
    maxLines = 1, overflow = TextOverflow.Ellipsis,
)
