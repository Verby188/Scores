package fr.scores.cartes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.scores.cartes.model.Entry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            if (onBack != null) IconButton(onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour")
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, action: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton({ onDismiss(); onConfirm() }) { Text(action) } },
        dismissButton = { TextButton(onDismiss) { Text("Annuler") } },
    )
}

private val SIGNED = Regex("-?\\d{0,5}")

/** Joueurs habituels à ajouter d'un geste ; « Modifier » permet d'en oublier. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RosterChips(names: List<String>, onPick: (String) -> Unit, onForget: (String) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    if (names.isEmpty()) return
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Joueurs habituels", Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge,
            )
            TextButton({ editing = !editing }) { Text(if (editing) "Terminé" else "Modifier") }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            names.forEach { name ->
                AssistChip(
                    onClick = { if (editing) onForget(name) else onPick(name) },
                    label = { Text(name) },
                    modifier = Modifier.semantics {
                        contentDescription = if (editing) "Oublier $name" else "Choisir $name"
                    },
                    trailingIcon = if (editing) ({ Icon(Icons.Default.Close, null, Modifier.size(18.dp)) }) else null,
                )
            }
        }
    }
}

/** Vrai si [text] est un entier relatif, éventuellement en cours de frappe. */
fun isSignedInput(text: String) = SIGNED.matches(text)

fun toggleSign(text: String) = if (text.startsWith("-")) text.drop(1) else "-$text"

fun signed(value: Int) = if (value > 0) "+$value" else value.toString()

/** Pastille colorée avec l'initiale ; décorative, le nom est toujours affiché à côté. */
@Composable
fun Avatar(name: String, index: Int, modifier: Modifier = Modifier, size: Dp = 40.dp, faded: Boolean = false) {
    val color = if (faded) MaterialTheme.colorScheme.outline else playerColor(index)
    // « Équipe A » donne A, « Alice » donne A.
    val initial = name.removePrefix("Équipe ").take(1).uppercase()
    Box(
        modifier.size(size).background(color, CircleShape).clearAndSetSemantics {},
        Alignment.Center,
    ) { Text(initial, color = Color.White, fontSize = (size.value * .42f).sp, fontWeight = FontWeight.Bold) }
}

/** Contenu défilant avec un bouton toujours visible en bas, au-dessus du clavier. */
@Composable
fun FormPage(
    padding: PaddingValues,
    action: String,
    enabled: Boolean,
    onAction: () -> Unit,
    note: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp, 4.dp, 16.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
        if (note != null) Text(
            note, Modifier.padding(horizontal = 24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
        )
        BigButton(action, Modifier.padding(16.dp, 8.dp), enabled, onAction)
    }
}

@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = enabled) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }

/** Bloc blanc regroupant des réglages ou des champs. */
@Composable
fun Section(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

/** Aperçu des points que la manche va donner. */
@Composable
fun ResultCard(title: String?, entries: List<Entry>, scores: Map<Int, Int>) = Section(title) {
    val summary = entries.joinToString(", ") { "${it.name} ${signed(scores.getValue(it.id))}" }
    Column(
        Modifier.clearAndSetSemantics { contentDescription = summary },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        entries.forEach { entry ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                val points = scores.getValue(entry.id)
                Text(
                    signed(points),
                    color = if (points < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
