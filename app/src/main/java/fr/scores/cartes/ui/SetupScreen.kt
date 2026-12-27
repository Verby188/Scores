package fr.scores.cartes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.scores.cartes.model.Game
import fr.scores.cartes.model.GameType
import fr.scores.cartes.model.Player
import fr.scores.cartes.model.Team
import java.util.UUID

val DEFAULT_TEAMS = listOf(Team(-1, "Équipe A"), Team(-2, "Équipe B"))

@Composable
fun SetupScreen(type: GameType, lastNames: List<String>, onBack: () -> Unit, onStart: (Game) -> Unit) {
    var names by rememberSaveable { mutableStateOf(lastNames.ifEmpty { List(type.defaultPlayers) { "" } }) }
    var secondTeam by rememberSaveable { mutableStateOf(names.indices.map { it % 2 == 1 }) }
    var dealer by rememberSaveable { mutableIntStateOf(0) }
    var useTeams by rememberSaveable { mutableStateOf(type.teams) }
    var highWins by rememberSaveable { mutableStateOf(type.highWins) }
    var target by rememberSaveable { mutableStateOf(type.target?.toString().orEmpty()) }
    var maxRounds by rememberSaveable { mutableStateOf(type.maxRounds?.toString().orEmpty()) }

    var rounded by rememberSaveable { mutableStateOf(type == GameType.BELOTE) }
    fun defaultCapot() = (if (rounded) 250 else type.capotPoints)?.toString().orEmpty()
    var capot by rememberSaveable { mutableStateOf(defaultCapot()) }

    val clean = names.map { it.trim() }
    val error = when {
        clean.any { it.isEmpty() } -> "Indiquez le nom de chaque joueur"
        clean.distinctBy { it.lowercase() }.size < clean.size -> "Deux joueurs portent le même nom"
        useTeams && secondTeam.distinct().size < 2 -> "Il faut au moins un joueur par équipe"
        else -> null
    }

    fun start() = onStart(
        Game(
            id = UUID.randomUUID().toString(),
            type = type,
            updatedAt = System.currentTimeMillis(),
            players = clean.mapIndexed { i, name ->
                Player(i, name, teamId = if (useTeams) DEFAULT_TEAMS[if (secondTeam[i]) 1 else 0].id else null)
            },
            teams = if (useTeams) DEFAULT_TEAMS else emptyList(),
            dealerId = dealer,
            highWins = highWins,
            target = target.toIntOrNull()?.takeIf { it > 0 },
            maxRounds = maxRounds.toIntOrNull()?.takeIf { it > 0 },
            capotPoints = (capot.toIntOrNull() ?: defaultCapot().toIntOrNull()),
            rounded = rounded,
        ),
    )

    Scaffold(
        topBar = { AppBar("Nouvelle partie : ${type.label}", onBack) },
        bottomBar = {
            Column(Modifier.navigationBarsPadding().imePadding().padding(16.dp, 8.dp)) {
                if (error != null) Text(error, style = MaterialTheme.typography.bodySmall)
                Button(::start, Modifier.fillMaxWidth(), enabled = error == null) { Text("Commencer") }
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionTitle("Joueurs")
            Text(
                "Dans l'ordre autour de la table. Cochez celui qui distribue en premier.",
                style = MaterialTheme.typography.bodySmall,
            )
            names.forEachIndexed { i, name ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = dealer == i,
                        onClick = { dealer = i },
                        modifier = Modifier.semantics { contentDescription = "Joueur ${i + 1} distribue en premier" },
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { v -> names = names.toMutableList().also { it[i] = v.take(20) } },
                        modifier = Modifier.weight(1f),
                        label = { Text("Joueur ${i + 1}") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    )
                    if (useTeams) TextButton({
                        secondTeam = secondTeam.toMutableList().also { it[i] = !it[i] }
                    }) { Text(if (secondTeam[i]) "Éq. B" else "Éq. A") }
                    IconButton(
                        onClick = {
                            names = names.filterIndexed { j, _ -> j != i }
                            secondTeam = secondTeam.filterIndexed { j, _ -> j != i }
                            if (dealer > i || dealer > names.lastIndex) dealer = (dealer - 1).coerceAtLeast(0)
                        },
                        enabled = names.size > 2,
                    ) { Icon(Icons.Default.Close, "Retirer le joueur ${i + 1}") }
                }
            }
            TextButton({
                secondTeam = secondTeam + (names.size % 2 == 1)
                names = names + ""
            }) {
                Icon(Icons.Default.Add, null)
                Text("Ajouter un joueur")
            }

            SectionTitle("Règles")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Jouer en équipes", Modifier.weight(1f))
                Switch(
                    useTeams, { useTeams = it },
                    Modifier.semantics { contentDescription = "Jouer en équipes" },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(highWins, { highWins = true }, { Text("Plus haut gagne") })
                FilterChip(!highWins, { highWins = false }, { Text("Plus bas gagne") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LimitField("Fin à (points)", target, Modifier.weight(1f)) { target = it }
                LimitField("Nb de manches", maxRounds, Modifier.weight(1f)) { maxRounds = it }
            }
            Text(
                "Laissez vide pour jouer sans limite.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (type == GameType.BELOTE) Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Arrondir aux dizaines (sur 160)", Modifier.weight(1f))
                Switch(
                    rounded, { rounded = it; capot = defaultCapot() },
                    Modifier.semantics { contentDescription = "Arrondir aux dizaines" },
                )
            }
            if (type.capotPoints != null) LimitField("Points du capot", capot, Modifier.fillMaxWidth()) { capot = it }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LimitField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) =
    OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.length <= 5 && v.all { it in '0'..'9' }) onChange(v) },
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
