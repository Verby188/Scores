package fr.scores.cartes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.scores.cartes.model.Contract
import fr.scores.cartes.model.ContractDeal
import fr.scores.cartes.model.ContractRules
import fr.scores.cartes.model.Entry
import fr.scores.cartes.model.Game
import fr.scores.cartes.model.GameType
import fr.scores.cartes.model.Handful
import fr.scores.cartes.model.Outcome
import fr.scores.cartes.model.Player
import fr.scores.cartes.model.Side
import fr.scores.cartes.model.Slam
import fr.scores.cartes.model.TarotDeal

/** Saisie d'une nouvelle manche, ou correction de la manche [index] si elle existe déjà. */
@Composable
fun RoundScreen(game: Game, index: Int, onBack: () -> Unit, onSave: (Map<Int, Int>, Int) -> Unit, onDelete: () -> Unit) {
    val existing = game.rounds.getOrNull(index)
    val entries = game.entries.filter { if (existing != null) it.active || it.id in existing.scores else it.active }
    // Une liste (et non une Map) pour survivre à la rotation de l'écran.
    var texts by rememberSaveable { mutableStateOf(entries.map { existing?.scores?.get(it.id)?.toString().orEmpty() }) }
    var confirmDelete by remember { mutableStateOf(false) }
    val rules = game.type.contract?.takeIf { entries.size == 2 }
    val canCompute = rules != null ||
        (game.type == GameType.TAROT && game.teams.isEmpty() && entries.size in 3..5)
    val carried = game.pendingBefore(index)
    var manual by rememberSaveable { mutableStateOf(!canCompute || existing != null) }

    Scaffold(
        topBar = {
            AppBar("Manche ${index + 1}", onBack) {
                if (existing != null) IconButton({ confirmDelete = true }) {
                    Icon(Icons.Default.Delete, "Supprimer la manche")
                }
            }
        },
        bottomBar = {
            if (manual) Button(
                {
                    // Une case vide vaut 0, sauf en correction pour un joueur qui n'était pas là.
                    onSave(entries.zip(texts).mapNotNull { (e, t) ->
                        val absent = existing != null && e.id !in existing.scores && t.isEmpty()
                        if (absent) null else e.id to (t.toIntOrNull() ?: 0)
                    }.toMap(), existing?.pending ?: 0)
                },
                Modifier.navigationBarsPadding().imePadding().fillMaxWidth().padding(16.dp, 8.dp),
            ) { Text("Enregistrer") }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).consumeWindowInsets(padding).imePadding()
                .verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (canCompute) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!manual, { manual = false }, { Text("Calcul du contrat") })
                FilterChip(manual, { manual = true }, { Text("Saisie libre") })
            }
            if (carried > 0) Text(
                if (manual) "$carried points en litige à ajouter au score du gagnant."
                else "$carried points en litige seront ajoutés au gagnant.",
                style = MaterialTheme.typography.titleSmall,
            )
            if (!manual && rules != null) {
                ContractForm(rules, entries, game.capotPoints ?: rules.total, carried, onSave)
            } else if (!manual) {
                TarotForm(game.players.filter { p -> entries.any { it.id == p.id } }) { onSave(it, 0) }
            } else {
                if (game.type.contract != null && rules == null) Text(
                    "Le calcul avec preneur demande deux équipes ou deux joueurs.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "Une case vide compte pour 0. Le bouton ± rend le score négatif ou positif.",
                    style = MaterialTheme.typography.bodySmall,
                )
                entries.forEachIndexed { i, entry ->
                    fun set(value: String) { texts = texts.toMutableList().also { it[i] = value } }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.titleMedium)
                            Text("Total : ${game.total(entry)}", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(
                            { set(toggleSign(texts[i])) },
                            Modifier.semantics { contentDescription = "Changer le signe pour ${entry.name}" },
                        ) { Text("±", style = MaterialTheme.typography.titleLarge) }
                        OutlinedTextField(
                            value = texts[i],
                            onValueChange = { if (isSignedInput(it)) set(it) },
                            modifier = Modifier.width(112.dp)
                                .semantics { contentDescription = "Score de ${entry.name}" },
                            placeholder = { Text("0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = if (i == entries.lastIndex) ImeAction.Done else ImeAction.Next,
                            ),
                        )
                    }
                }
            }
        }
    }
    if (confirmDelete) ConfirmDialog(
        "Supprimer la manche ${index + 1} ?", "Les totaux seront recalculés.", "Supprimer",
        { confirmDelete = false }, onDelete,
    )
}

/** Deux champs liés : remplir l'un donne à l'autre le reste du [total]. [first] est la valeur du premier. */
@Composable
private fun PointsPair(labelA: String, labelB: String, total: Int, first: String, onChange: (String) -> Unit) {
    @Composable
    fun RowScope.Field(label: String, value: String, onValue: (Int?) -> Unit) = OutlinedTextField(
        value = value,
        onValueChange = { v ->
            if (v.isEmpty()) onValue(null)
            else if (v.length <= 4 && v.all { it in '0'..'9' } && v.toInt() <= total) onValue(v.toInt())
        },
        modifier = Modifier.weight(1f),
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Field(labelA, first) { onChange(it?.toString().orEmpty()) }
        Field(labelB, first.toIntOrNull()?.let { "${total - it}" }.orEmpty()) { b ->
            onChange(b?.let { "${total - it}" }.orEmpty())
        }
    }
}

/** Belote et manille : le résultat dépend du preneur. */
@Composable
private fun ContractForm(
    rules: ContractRules,
    sides: List<Entry>,
    capotPoints: Int,
    carried: Int,
    onSave: (Map<Int, Int>, Int) -> Unit,
) {
    val (a, b) = sides
    var taker by rememberSaveable { mutableStateOf<Int?>(null) }
    var points by rememberSaveable { mutableStateOf("") }
    var capot by rememberSaveable { mutableStateOf<Int?>(null) }
    var belote by rememberSaveable { mutableStateOf<Int?>(null) }
    val sideOrNone = listOf<Entry?>(null) + sides

    Choices("Preneur", sides, sides.find { it.id == taker }, { it.name }) { taker = it.id }
    Choices("Capot (tous les plis)", sideOrNone, sides.find { it.id == capot }, { it?.name ?: "Non" }) { capot = it?.id }
    if (capot == null) {
        PointsPair("Points ${a.name}", "Points ${b.name}", rules.total, points) { points = it }
        Text(
            "Sur ${rules.total}" + if (rules.belote) ", dix de der compris, sans la belote-rebelote." else ", plis compris.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (rules.belote) {
        Choices("Belote-rebelote (+20)", sideOrNone, sides.find { it.id == belote }, { it?.name ?: "Non" }) { belote = it?.id }
    }

    val takerId = taker
    val pointsA = points.toIntOrNull()
    val deal = if (takerId == null || (pointsA == null && capot == null)) null else ContractDeal(
        rules = rules,
        takerId = takerId,
        defenderId = if (takerId == a.id) b.id else a.id,
        takerPoints = (pointsA ?: 0).let { if (takerId == a.id) it else rules.total - it },
        capotPoints = capotPoints,
        capotId = capot,
        beloteId = belote,
        carried = carried,
    )
    if (deal == null) {
        Text("Choisissez le preneur et indiquez les points d'un camp.", style = MaterialTheme.typography.bodySmall)
    } else {
        Text(
            when {
                deal.capotId != null -> "Capot !"
                deal.outcome == Outcome.MADE -> "Contrat réussi"
                deal.outcome == Outcome.FAILED -> "Contrat chuté : le preneur est dedans"
                rules.carryTie -> "Litige : ${deal.pending} points remis en jeu"
                else -> "Égalité : coup nul"
            },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(sides.joinToString("   ") { "${it.name} ${signed(deal.scores.getValue(it.id))}" })
    }
    Button({ deal?.let { onSave(it.scores, it.pending) } }, Modifier.fillMaxWidth(), enabled = deal != null) {
        Text("Enregistrer")
    }
}

@Composable
private fun TarotForm(players: List<Player>, onSave: (Map<Int, Int>) -> Unit) {
    var taker by rememberSaveable { mutableStateOf<Int?>(null) }
    var partner by rememberSaveable { mutableStateOf<Int?>(null) }
    var contract by rememberSaveable { mutableStateOf(Contract.GARDE) }
    var oudlers by rememberSaveable { mutableIntStateOf(1) }
    var points by rememberSaveable { mutableStateOf("") }
    var petit by rememberSaveable { mutableStateOf(Side.NONE) }
    var handful by rememberSaveable { mutableStateOf(Handful.NONE) }
    var slam by rememberSaveable { mutableStateOf(Slam.NONE) }

    Choices("Preneur", players, players.find { it.id == taker }, { it.name }) {
        taker = it.id
        if (partner == it.id) partner = null
    }
    if (players.size == 5) {
        val options = listOf<Player?>(null) + players.filter { it.id != taker }
        Choices("Joueur appelé", options, players.find { it.id == partner }, { it?.name ?: "Seul" }) { partner = it?.id }
    }
    Choices("Contrat", Contract.entries, contract, { it.label }) { contract = it }
    Choices("Bouts du preneur", (0..3).toList(), oudlers, { "$it" }) { oudlers = it }
    PointsPair("Points du preneur", "Points de la défense", 91, points) { points = it }
    Text("Contrat à ${TarotDeal.NEEDED[oudlers]} points", style = MaterialTheme.typography.bodySmall)
    Choices("Petit au bout", Side.entries, petit, { it.label }) { petit = it }
    Choices("Poignée", Handful.entries, handful, { it.label }) { handful = it }
    Choices("Chelem", Slam.entries, slam, { it.label }) {
        slam = it
        // Tous les plis : points et bouts sont connus (modifiables si l'Excuse est restée à l'autre camp).
        when (it) {
            Slam.ANNOUNCED, Slam.UNANNOUNCED -> { points = "91"; oudlers = 3 }
            Slam.DEFENSE -> { points = "0"; oudlers = 0 }
            else -> Unit
        }
    }

    val takerId = taker
    val pts = points.toIntOrNull()
    val scores = if (takerId == null || pts == null) null else {
        val deal = TarotDeal(takerId, partner, contract, oudlers, pts, petit, handful, slam)
        Text(
            if (deal.made) "Contrat réussi de ${deal.margin}" else "Contrat chuté de ${-deal.margin}",
            style = MaterialTheme.typography.titleMedium,
        )
        deal.scores(players.map { it.id }).also { s ->
            Text(players.joinToString("   ") { "${it.name} ${signed(s.getValue(it.id))}" })
        }
    }
    if (scores == null) Text("Choisissez le preneur et indiquez ses points.", style = MaterialTheme.typography.bodySmall)
    Button({ scores?.let(onSave) }, Modifier.fillMaxWidth(), enabled = scores != null) { Text("Enregistrer") }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Choices(title: String, options: List<T>, selected: T?, label: (T) -> String, onSelect: (T) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o -> FilterChip(o == selected, { onSelect(o) }, { Text(label(o)) }) }
        }
    }
}
