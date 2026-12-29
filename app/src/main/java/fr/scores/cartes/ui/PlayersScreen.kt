package fr.scores.cartes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.scores.cartes.model.Game
import fr.scores.cartes.model.Player

@Composable
fun PlayersScreen(
    game: Game,
    roster: List<String>,
    onForget: (String) -> Unit,
    onChange: ((Game) -> Game) -> Unit,
    onBack: () -> Unit,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf<Int?>(null) }
    var removing by remember { mutableStateOf<Player?>(null) }

    if (adding || renaming != null) {
        val close = { adding = false; renaming = null }
        val player = game.players.find { it.id == renaming }
        BackHandler { close() }
        PlayerForm(game, player, roster, onForget, close) { name, start, team ->
            close()
            onChange { if (player != null) it.renamePlayer(player.id, name) else it.addPlayer(name, start, team) }
        }
        return
    }

    Scaffold(topBar = { AppBar("Joueurs", onBack) }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 16.dp),
        ) {
            Text("L'ordre de la liste est l'ordre de distribution.", style = MaterialTheme.typography.bodySmall)
            Card(Modifier.fillMaxWidth().padding(top = 12.dp)) { game.players.forEachIndexed { i, p ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(p.name, game.colorIndex(p.id), Modifier.padding(end = 12.dp), faded = !p.active)
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(p.name, style = MaterialTheme.typography.titleMedium)
                        val info = listOfNotNull(
                            game.teams.find { it.id == p.teamId }?.name,
                            "distribue".takeIf { p.id == game.dealerId },
                            "a quitté la partie".takeIf { !p.active },
                        )
                        if (info.isNotEmpty()) Text(info.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                    }
                    if (p.active) {
                        IconButton({ onChange { it.movePlayer(p.id, -1) } }, enabled = i > 0) {
                            Icon(Icons.Default.KeyboardArrowUp, "Monter ${p.name}")
                        }
                        IconButton({ onChange { it.movePlayer(p.id, 1) } }, enabled = i < game.players.lastIndex) {
                            Icon(Icons.Default.KeyboardArrowDown, "Descendre ${p.name}")
                        }
                        IconButton({ renaming = p.id }) { Icon(Icons.Default.Edit, "Renommer ${p.name}") }
                        IconButton({ removing = p }, enabled = game.canRemovePlayer) {
                            Icon(Icons.Default.Close, "Retirer ${p.name}")
                        }
                    } else TextButton({ onChange { it.restorePlayer(p.id) } }) { Text("Faire revenir") }
                }
            } }
            Button({ adding = true }, Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Icon(Icons.Default.Add, null)
                Text("Ajouter un joueur")
            }
        }
    }

    removing?.let { p ->
        ConfirmDialog(
            "Retirer ${p.name} ?",
            "Ses scores restent dans l'historique et il sera possible de le faire revenir.",
            "Retirer",
            { removing = null },
        ) { onChange { it.removePlayer(p.id) } }
    }
}

private fun isFreeName(game: Game, name: String, except: Int? = null) = name.isNotBlank() &&
    game.players.none { it.id != except && it.name.equals(name.trim(), ignoreCase = true) }

/** Ajout d'un joueur, ou changement de nom si [player] est fourni. */
@Composable
private fun PlayerForm(
    game: Game,
    player: Player?,
    roster: List<String>,
    onForget: (String) -> Unit,
    onBack: () -> Unit,
    onSave: (String, Int, Int?) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(player?.name.orEmpty()) }
    var start by rememberSaveable { mutableStateOf("") }
    // Par défaut, l'équipe la moins nombreuse.
    var team by rememberSaveable {
        mutableStateOf(game.teams.minByOrNull { t -> game.activePlayers.count { it.teamId == t.id } }?.id)
    }
    val valid = isFreeName(game, name, except = player?.id)
    Scaffold(topBar = { AppBar(if (player == null) "Nouveau joueur" else "Renommer ${player.name}", onBack) }) { padding ->
        Column(
            Modifier.padding(padding).consumeWindowInsets(padding).imePadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(20) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nom") },
                isError = name.isNotBlank() && !valid,
                supportingText = { if (name.isNotBlank() && !valid) Text("Ce nom est déjà pris") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            if (player == null) RosterChips(roster.filter { isFreeName(game, it) && it != name }, { name = it }, onForget)
            if (player == null && game.teams.isNotEmpty()) {
                Choices("Équipe", game.teams, game.teams.find { it.id == team }, { it.name }) { team = it.id }
            } else if (player == null) Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = start,
                    onValueChange = { if (isSignedInput(it)) start = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Score de départ") },
                    placeholder = { Text("0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedButton(
                    { start = toggleSign(start) },
                    Modifier.semantics { contentDescription = "Changer le signe du score de départ" },
                ) { Text("±") }
            }
            Button(
                { onSave(name.trim(), start.toIntOrNull() ?: 0, team) },
                Modifier.fillMaxWidth(),
                enabled = valid,
            ) { Text(if (player == null) "Ajouter" else "Valider") }
        }
    }
}
