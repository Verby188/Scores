package fr.scores.cartes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.scores.cartes.model.Game
import fr.scores.cartes.model.Ranked

private const val BOARD = -1
private const val PLAYERS = -2

@Composable
fun GameScreen(game: Game, onChange: ((Game) -> Game) -> Unit, onBack: () -> Unit, onRematch: () -> Unit) {
    // BOARD, PLAYERS, ou l'indice de la manche en cours de saisie (game.rounds.size = nouvelle manche).
    var page by rememberSaveable(game.id) { mutableIntStateOf(BOARD) }
    val boardList = rememberLazyListState()
    val close = { page = BOARD }

    BackHandler(enabled = page != BOARD) { close() }
    AnimatedContent(page, transitionSpec = { slide(forward = targetState != BOARD) }, label = "partie") { shown ->
        when (shown) {
            BOARD -> Board(game, boardList, onChange, onBack, onRematch) { page = it }
            PLAYERS -> PlayersScreen(game, onChange, close)
            else -> {
                // Figée à l'ouverture : l'écran ne doit pas changer d'aspect pendant qu'il se referme.
                val opened = remember { game }
                RoundScreen(
                    game = opened,
                    index = shown,
                    onBack = close,
                    onSave = { scores, pending ->
                        // Un double appui pendant la fermeture n'enregistre pas deux manches.
                        if (page == shown) {
                            close()
                            onChange {
                                if (shown >= it.rounds.size) it.addRound(scores, pending)
                                else it.editRound(shown, scores, pending)
                            }
                        }
                    },
                    onDelete = { if (page == shown) { close(); onChange { it.deleteRound(shown) } } },
                )
            }
        }
    }
}

@Composable
private fun Board(
    game: Game,
    listState: LazyListState,
    onChange: ((Game) -> Game) -> Unit,
    onBack: () -> Unit,
    onRematch: () -> Unit,
    onPage: (Int) -> Unit,
) {
    var confirmRematch by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            AppBar(game.type.label, onBack) {
                IconButton({ onPage(PLAYERS) }) { Icon(Icons.Default.Person, "Gérer les joueurs") }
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
            BigButton("Saisir la manche ${game.rounds.size + 1}", Modifier.navigationBarsPadding().padding(16.dp, 8.dp)) {
                onPage(game.rounds.size)
            }
        },
    ) { padding ->
        val ranking = remember(game) { game.ranking }
        LazyColumn(
            Modifier.padding(padding),
            state = listState,
            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (game.isOver) item("fin") { WinnerCard(game, Modifier.animateItem()) { confirmRematch = true } }
            item("donne") { DealerCard(game, Modifier.animateItem()) { id -> onChange { it.setDealer(id) } } }
            item("titre") {
                Column(Modifier.animateItem()) {
                    val limit = game.target?.let { " · fin à $it" }.orEmpty()
                    SectionTitle("Classement")
                    Hint((if (game.highWins) "le plus haut gagne" else "le plus bas gagne") + limit)
                }
            }
            items(ranking, key = { it.entry.id }) { RankRow(game, it, Modifier.animateItem()) }
            if (game.rounds.isNotEmpty()) item("manches") { History(game, Modifier.animateItem(), onPage) }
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
private fun Hint(text: String) =
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)

@Composable
private fun WinnerCard(game: Game, modifier: Modifier, onRematch: () -> Unit) {
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.tertiaryContainer)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val names = game.winners.map { it.name }
                Text("Partie terminée", style = MaterialTheme.typography.labelLarge)
                Text(
                    if (names.size == 1) "Victoire : ${names[0]}" else "Égalité : ${names.joinToString(", ")}",
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                )
            }
            FilledTonalButton(onRematch) { Text("Rejouer") }
        }
    }
}

@Composable
private fun DealerCard(game: Game, modifier: Modifier, onPick: (Int) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(game.type.accent, Color.White)) {
        Column(Modifier.padding(20.dp, 16.dp)) {
            val number = game.rounds.size + 1
            val info = listOfNotNull(
                "Manche $number" + (game.maxRounds?.takeIf { number <= it }?.let { " sur $it" } ?: ""),
                game.type.roundInfo(number),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(info.joinToString(" · "), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                Box {
                    TextButton({ menu = true }, colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)) {
                        Text("Changer")
                    }
                    DropdownMenu(menu, { menu = false }) {
                        game.activePlayers.forEach { p ->
                            DropdownMenuItem(
                                { Text(p.name) }, { menu = false; onPick(p.id) },
                                leadingIcon = { Avatar(p.name, game.colorIndex(p.id), size = 28.dp) },
                            )
                        }
                    }
                }
            }
            AnimatedContent(
                game.dealer.name,
                transitionSpec = {
                    (slideInVertically(tween(300)) { it / 2 } + fadeIn(tween(300))) togetherWith
                        (slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(150)))
                },
                label = "distributeur",
            ) { name ->
                Text(
                    "$name distribue", Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Text("Ensuite : ${game.nextDealer.name}", style = MaterialTheme.typography.bodyMedium)
            val pending = game.pendingBefore(game.rounds.size)
            if (pending > 0) Text(
                "$pending points en litige", Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Composable
private fun RankRow(game: Game, ranked: Ranked, modifier: Modifier) {
    val entry = ranked.entry
    val leader = ranked.rank == 1 && game.rounds.isNotEmpty()
    val colors = if (leader) CardDefaults.cardColors(MaterialTheme.colorScheme.primaryContainer) else CardDefaults.cardColors()
    val total by animateIntAsState(ranked.total, tween(500), label = "total")
    Card(modifier.fillMaxWidth(), colors = colors) {
        Row(
            Modifier.padding(16.dp, 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${ranked.rank}", Modifier.width(16.dp), style = MaterialTheme.typography.titleMedium)
            Avatar(entry.name, game.colorIndex(entry.id))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.name, style = MaterialTheme.typography.titleMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (game.teams.isNotEmpty()) Text(
                    game.activePlayers.filter { it.teamId == entry.id }.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                )
                game.target?.let { target ->
                    val progress by animateFloatAsState(
                        (ranked.total.toFloat() / target).coerceIn(0f, 1f), tween(500), label = "progression",
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).clearAndSetSemantics {},
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        drawStopIndicator = {},
                    )
                }
            }
            Text("$total", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun History(game: Game, modifier: Modifier, onEdit: (Int) -> Unit) {
    val entries = game.entries
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier) {
        SectionTitle("Manches")
        Hint("Touchez une manche pour la corriger.")
        Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
                Row(Modifier.padding(vertical = 10.dp)) {
                    Cell("", 44)
                    entries.forEach { Cell(it.name, 84, FontWeight.Bold) }
                    Cell("Donne", 84, FontWeight.Bold)
                }
                if (entries.any { it.startScore != 0 }) Row(Modifier.padding(vertical = 10.dp)) {
                    Cell("Dép.", 44, color = soft)
                    entries.forEach { Cell(if (it.startScore != 0) signed(it.startScore) else "–", 84) }
                }
                // La plus récente en haut : c'est elle qu'on vérifie ou corrige.
                game.rounds.indices.reversed().forEach { i ->
                    val round = game.rounds[i]
                    HorizontalDivider(Modifier.width((44 + 84 * (entries.size + 1)).dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.clickable { onEdit(i) }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Cell("${i + 1}", 44, color = soft)
                        entries.forEach { e ->
                            val score = round.scores[e.id]
                            Cell(
                                score?.let(::signed) ?: "–", 84,
                                color = if (score != null && score < 0) MaterialTheme.colorScheme.error else LocalContentColor.current,
                            )
                        }
                        Cell(game.players.find { it.id == round.dealerId }?.name.orEmpty(), 84, color = soft)
                    }
                }
            }
        }
    }
}

@Composable
private fun Cell(
    text: String,
    width: Int,
    weight: FontWeight? = null,
    color: Color = LocalContentColor.current,
) = Text(
    text, Modifier.width(width.dp).padding(horizontal = 4.dp), color = color, fontWeight = weight,
    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
)
