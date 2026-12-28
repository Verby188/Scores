package fr.scores.cartes.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.scores.cartes.model.*

/** Saisie d'une nouvelle manche, ou correction de la manche [index] si elle existe déjà. */
@Composable
fun RoundScreen(game: Game, index: Int, onBack: () -> Unit, onSave: (Map<Int, Int>, Int) -> Unit, onDelete: () -> Unit) {
    val existing = game.rounds.getOrNull(index)
    val entries = game.entries.filter { if (existing != null) it.active || it.id in existing.scores else it.active }
    // Une liste (et non une Map) pour survivre à la rotation de l'écran.
    var texts by rememberSaveable { mutableStateOf(entries.map { existing?.scores?.get(it.id)?.toString().orEmpty() }) }
    var confirmDelete by remember { mutableStateOf(false) }
    val rules = game.contract?.takeIf { entries.size == 2 }
    val canCompute = rules != null ||
        (game.type == GameType.TAROT && game.teams.isEmpty() && entries.size in 3..5) ||
        game.type == GameType.TOTAL_10
    // Une manche de Total 10 déjà marquée se corrige avec le même formulaire.
    val total10 = existing?.scores?.takeIf { game.type == GameType.TOTAL_10 && it.keys == entries.map { e -> e.id }.toSet() }
        ?.let(Total10Deal::from)
    val carried = game.pendingBefore(index)
    var manual by rememberSaveable { mutableStateOf(!canCompute || (existing != null && total10 == null)) }

    Scaffold(
        topBar = {
            AppBar("Manche ${index + 1}", onBack) {
                if (existing != null) IconButton({ confirmDelete = true }) {
                    Icon(Icons.Default.Delete, "Supprimer la manche")
                }
            }
        },
    ) { padding ->
        val header: @Composable ColumnScope.() -> Unit = {
            if (canCompute) SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val auto = if (game.type == GameType.TOTAL_10) "Cartes restantes" else "Calcul du contrat"
                listOf(auto to false, "Saisie libre" to true).forEachIndexed { i, (label, value) ->
                    SegmentedButton(manual == value, { manual = value }, SegmentedButtonDefaults.itemShape(i, 2)) {
                        Text(label, maxLines = 1)
                    }
                }
            }
            if (carried > 0) Text(
                if (manual) "$carried points en litige à ajouter au score du gagnant."
                else "$carried points en litige seront ajoutés au gagnant.",
                style = MaterialTheme.typography.titleSmall,
            )
        }
        when {
            manual -> ManualForm(
                padding = padding,
                game = game,
                entries = entries,
                existing = existing,
                texts = texts,
                onTexts = { texts = it },
                note = "Le calcul avec preneur demande deux équipes ou deux joueurs."
                    .takeIf { game.type.contract != null && rules == null },
                header = header,
                onSave = { onSave(it, existing?.pending ?: 0) },
            )
            rules != null -> ContractForm(padding, header, rules, entries, game.capotPoints ?: rules.total, carried, onSave)
            game.type == GameType.TOTAL_10 -> Total10Form(padding, header, entries, total10) { onSave(it, 0) }
            else -> TarotForm(padding, header, entries) { onSave(it, 0) }
        }
    }
    if (confirmDelete) ConfirmDialog(
        "Supprimer la manche ${index + 1} ?", "Les totaux seront recalculés.", "Supprimer",
        { confirmDelete = false }, onDelete,
    )
}

/** Un score par ligne, avec le total qui en résulte. */
@Composable
private fun ManualForm(
    padding: PaddingValues,
    game: Game,
    entries: List<Entry>,
    existing: Round?,
    texts: List<String>,
    onTexts: (List<String>) -> Unit,
    note: String?,
    header: @Composable ColumnScope.() -> Unit,
    onSave: (Map<Int, Int>) -> Unit,
) {
    fun save() = onSave(
        // Une case vide vaut 0, sauf en correction pour un joueur qui n'était pas là.
        entries.zip(texts).mapNotNull { (e, t) ->
            val absent = existing != null && e.id !in existing.scores && t.isEmpty()
            if (absent) null else e.id to (t.toIntOrNull() ?: 0)
        }.toMap(),
    )
    // Le clavier s'ouvre tout de suite sur le premier joueur d'une nouvelle manche.
    val firstField = remember { FocusRequester() }
    if (existing == null) LaunchedEffect(Unit) { firstField.requestFocus() }

    FormPage(padding, "Enregistrer", true, ::save, note ?: "Une case vide compte pour 0. ± change le signe.") {
        header()
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.forEachIndexed { i, entry ->
                    fun set(value: String) = onTexts(texts.toMutableList().also { it[i] = value })
                    val before = game.total(entry) - (existing?.scores?.get(entry.id) ?: 0)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Avatar(entry.name, game.colorIndex(entry.id))
                        Column(Modifier.weight(1f)) {
                            Text(
                                entry.name, style = MaterialTheme.typography.titleMedium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "$before → ${before + (texts[i].toIntOrNull() ?: 0)}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        FilledTonalIconButton(
                            { set(toggleSign(texts[i])) },
                            Modifier.size(48.dp)
                                .semantics { contentDescription = "Changer le signe pour ${entry.name}" },
                        ) { Text("±", style = MaterialTheme.typography.titleLarge) }
                        OutlinedTextField(
                            value = texts[i],
                            onValueChange = { if (isSignedInput(it)) set(it) },
                            modifier = Modifier.width(96.dp)
                                .then(if (i == 0) Modifier.focusRequester(firstField) else Modifier)
                                .semantics { contentDescription = "Score de ${entry.name}" },
                            placeholder = { Text("0", Modifier.fillMaxWidth(), textAlign = TextAlign.End) },
                            textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.End),
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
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
}

/** Deux champs liés : remplir l'un donne à l'autre le reste. */
@Composable
private fun PointsPair(
    labelA: String,
    valueA: String,
    labelB: String,
    valueB: String,
    max: Int,
    onChange: (text: String, first: Boolean) -> Unit,
) {
    @Composable
    fun RowScope.Field(label: String, value: String, first: Boolean) = NumberField(label, value, max, Modifier.weight(1f)) {
        onChange(it, first)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Field(labelA, valueA, true)
        Field(labelB, valueB, false)
    }
}

@Composable
private fun NumberField(label: String, value: String, max: Int, modifier: Modifier, last: Boolean = true, onChange: (String) -> Unit) =
    OutlinedTextField(
        value = value,
        onValueChange = { v ->
            if (v.isEmpty() || (v.length <= 4 && v.all { it in '0'..'9' } && v.toInt() <= max)) onChange(v)
        },
        modifier = modifier,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = if (last) ImeAction.Done else ImeAction.Next,
        ),
    )

/** Total 10 : qui l'a annoncé, et combien de cartes restent aux autres. */
@Composable
private fun Total10Form(
    padding: PaddingValues,
    header: @Composable ColumnScope.() -> Unit,
    entries: List<Entry>,
    initial: Total10Deal?,
    onSave: (Map<Int, Int>) -> Unit,
) {
    var winner by rememberSaveable { mutableStateOf(initial?.winnerId) }
    var cards by rememberSaveable { mutableStateOf(entries.map { initial?.cardsLeft?.get(it.id)?.toString().orEmpty() }) }

    val left = entries.zip(cards).filter { it.first.id != winner }
        .mapNotNull { (e, c) -> c.toIntOrNull()?.let { e.id to it } }.toMap()
    val deal = winner?.takeIf { left.size == entries.size - 1 }?.let { Total10Deal(it, left) }
    val note = when {
        winner == null -> "Choisissez le joueur qui a annoncé Total 10."
        deal == null -> "Indiquez 0 s'il ne reste aucune carte."
        else -> null
    }

    FormPage(padding, "Enregistrer", deal != null, { deal?.let { onSave(it.scores) } }, note) {
        header()
        Section { Choices("Qui a fait Total 10 ?", entries, entries.find { it.id == winner }, { it.name }) { winner = it.id } }
        if (winner != null) Section("Cartes non combinées des autres") {
            entries.forEachIndexed { i, entry ->
                if (entry.id != winner) NumberField(
                    "Cartes restantes de ${entry.name}", cards[i], 10, Modifier.fillMaxWidth(),
                    last = i == entries.indexOfLast { it.id != winner },
                ) { v -> cards = cards.toMutableList().also { it[i] = v } }
            }
        }
        if (deal != null) ResultCard("Résultat", entries, deal.scores)
    }
}

/** Belote et manille : le résultat dépend du preneur. */
@Composable
private fun ContractForm(
    padding: PaddingValues,
    header: @Composable ColumnScope.() -> Unit,
    rules: ContractRules,
    sides: List<Entry>,
    capotPoints: Int,
    carried: Int,
    onSave: (Map<Int, Int>, Int) -> Unit,
) {
    val (a, b) = sides
    var taker by rememberSaveable { mutableStateOf<Int?>(null) }
    var points by rememberSaveable { mutableStateOf("") }
    // Le camp dont les points ont été tapés ; ceux de l'autre sont déduits.
    var typedFirst by rememberSaveable { mutableStateOf(true) }
    var capot by rememberSaveable { mutableStateOf<Int?>(null) }
    var belote by rememberSaveable { mutableStateOf<Int?>(null) }
    val sideOrNone = listOf<Entry?>(null) + sides

    val takerId = taker
    val split = points.toIntOrNull()?.let { Split.of(rules, it) }?.let { if (typedFirst) it else it.swapped() }
    val deal = if (takerId == null || (split == null && capot == null)) null else ContractDeal(
        takerId = takerId,
        defenderId = if (takerId == a.id) b.id else a.id,
        points = (split ?: Split.of(rules, 0)).let { if (takerId == a.id) it else it.swapped() },
        capotPoints = capotPoints,
        capotId = capot,
        beloteId = belote,
        carried = carried,
    )
    FormPage(
        padding, "Enregistrer", deal != null, { deal?.let { onSave(it.scores, it.pending) } },
        "Choisissez le preneur et indiquez les points d'un camp.".takeIf { deal == null },
    ) {
        header()
        Section {
            Choices("Preneur", sides, sides.find { it.id == taker }, { it.name }) { taker = it.id }
            Choices("Capot (tous les plis)", sideOrNone, sides.find { it.id == capot }, { it?.name ?: "Non" }) { capot = it?.id }
            AnimatedVisibility(capot == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PointsPair(
                        "Points ${a.name}", if (typedFirst) points else split?.markedFirst?.toString().orEmpty(),
                        "Points ${b.name}", if (!typedFirst) points else split?.markedSecond?.toString().orEmpty(),
                        Split.maxInput(rules),
                    ) { text, first -> points = text; typedFirst = first }
                    Text(
                        when (rules) {
                            ContractRules.BELOTE -> "Sur 162, dix de der compris, sans la belote-rebelote."
                            ContractRules.BELOTE_ARRONDIE ->
                                "Sur 160, sans la belote-rebelote. Vous pouvez taper les points exacts, ils seront arrondis."
                            ContractRules.MANILLE -> "Sur 68, plis compris. Le gagnant marque ce qui dépasse 34."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (rules.belote) {
                Choices("Belote-rebelote (+20)", sideOrNone, sides.find { it.id == belote }, { it?.name ?: "Non" }) { belote = it?.id }
            }
        }
        if (deal != null) ResultCard(
            when {
                deal.capotId != null -> "Capot !"
                deal.outcome == Outcome.MADE -> "Contrat réussi"
                rules == ContractRules.MANILLE && deal.outcome == Outcome.FAILED ->
                    "Contrat chuté : le preneur ne dépasse pas 34"
                deal.outcome == Outcome.FAILED -> "Contrat chuté : le preneur est dedans"
                rules.carryTie -> "Litige : ${deal.pending} points remis en jeu"
                else -> "34 partout : le preneur ne dépasse pas 34, coup nul"
            },
            sides, deal.scores,
        )
    }
}

@Composable
private fun TarotForm(
    padding: PaddingValues,
    header: @Composable ColumnScope.() -> Unit,
    players: List<Entry>,
    onSave: (Map<Int, Int>) -> Unit,
) {
    var taker by rememberSaveable { mutableStateOf<Int?>(null) }
    var partner by rememberSaveable { mutableStateOf<Int?>(null) }
    var contract by rememberSaveable { mutableStateOf(Contract.GARDE) }
    var oudlers by rememberSaveable { mutableIntStateOf(1) }
    var points by rememberSaveable { mutableStateOf("") }
    var petit by rememberSaveable { mutableStateOf(Side.NONE) }
    var handful by rememberSaveable { mutableStateOf(Handful.NONE) }
    var slam by rememberSaveable { mutableStateOf(Slam.NONE) }

    val takerId = taker
    val pts = points.toIntOrNull()
    val deal = if (takerId == null || pts == null) null
    else TarotDeal(takerId, partner, contract, oudlers, pts, petit, handful, slam)
    val scores = deal?.scores(players.map { it.id })

    FormPage(
        padding, "Enregistrer", scores != null, { scores?.let(onSave) },
        "Choisissez le preneur et indiquez ses points.".takeIf { scores == null },
    ) {
        header()
        Section("Contrat") {
            Choices("Preneur", players, players.find { it.id == taker }, { it.name }) {
                taker = it.id
                if (partner == it.id) partner = null
            }
            if (players.size == 5) {
                val options = listOf<Entry?>(null) + players.filter { it.id != taker }
                Choices("Joueur appelé", options, players.find { it.id == partner }, { it?.name ?: "Seul" }) { partner = it?.id }
            }
            Choices("Enchère", Contract.entries, contract, { it.label }) { contract = it }
        }
        Section("Points") {
            Choices("Bouts du preneur", (0..3).toList(), oudlers, { "$it" }) { oudlers = it }
            PointsPair(
                "Points du preneur", points,
                "Points de la défense", pts?.let { "${91 - it}" }.orEmpty(),
                91,
            ) { text, first -> points = if (first) text else text.toIntOrNull()?.let { "${91 - it}" }.orEmpty() }
            Text(
                "Contrat à ${TarotDeal.NEEDED[oudlers]} points",
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
            )
        }
        Section("Primes") {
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
        }
        if (deal != null && scores != null) ResultCard(
            if (deal.made) "Contrat réussi de ${deal.margin}" else "Contrat chuté de ${-deal.margin}", players, scores,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Choices(title: String, options: List<T>, selected: T?, label: (T) -> String, onSelect: (T) -> Unit) {
    Column {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o -> FilterChip(o == selected, { onSelect(o) }, { Text(label(o)) }) }
        }
    }
}
