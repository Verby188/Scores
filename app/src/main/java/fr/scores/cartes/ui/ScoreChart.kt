package fr.scores.cartes.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.scores.cartes.model.Game
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/** Graduations rondes couvrant [min]..[max]. */
fun ticks(min: Int, max: Int): List<Int> {
    val rough = ((max - min).coerceAtLeast(1) / 3.0).coerceAtLeast(1.0)
    val power = 10.0.pow(floor(log10(rough)))
    val step = (listOf(1, 2, 5, 10).first { it * power >= rough } * power).roundToInt()
    val first = floor(min / step.toDouble()).toInt()
    val last = ceil(max / step.toDouble()).toInt().coerceAtLeast(first + 1)
    return (first..last).map { it * step }
}

private val PlotLeft = 40.dp
private val PlotRight = 8.dp

private fun PointerInputScope.roundAt(x: Float, rounds: Int): Int {
    val left = PlotLeft.toPx()
    return ((x - left) / (size.width - left - PlotRight.toPx()) * rounds).roundToInt().coerceIn(0, rounds)
}

/** Totaux au fil des manches. Toucher ou glisser choisit la manche dont la légende donne les totaux. */
@Composable
fun ScoreChart(game: Game) {
    val entries = game.activeEntries
    val series = remember(game) { entries.map { game.history(it) } }
    val rounds = game.rounds.size
    var picked by remember(rounds) { mutableIntStateOf(rounds) }

    val all = series.flatten()
    // La limite n'est tracée que lorsqu'on s'en approche : elle écraserait les courbes en début de partie.
    val limit = game.target?.takeIf { it <= all.max() * 2 }
    val axis = ticks(all.min(), maxOf(all.max(), limit ?: all.max()))
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val grid = MaterialTheme.colorScheme.outlineVariant
    val surface = MaterialTheme.colorScheme.surfaceContainerHighest
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = ink)
    val measurer = rememberTextMeasurer()

    Section("Évolution") {
        Canvas(
            Modifier.fillMaxWidth().height(200.dp)
                .semantics { contentDescription = "Courbe des totaux sur $rounds manches" }
                .pointerInput(rounds) { detectTapGestures { picked = roundAt(it.x, rounds) } }
                .pointerInput(rounds) {
                    detectHorizontalDragGestures { change, _ -> picked = roundAt(change.position.x, rounds) }
                },
        ) {
            val left = PlotLeft.toPx()
            val right = size.width - PlotRight.toPx()
            val top = 8.dp.toPx()
            val bottom = size.height - 24.dp.toPx()
            fun x(round: Int) = left + (right - left) * round / rounds
            fun y(value: Int) = bottom - (bottom - top) * (value - axis.first()) / (axis.last() - axis.first())

            axis.forEach { v ->
                drawLine(grid, Offset(left, y(v)), Offset(right, y(v)), 1.dp.toPx())
                val text = measurer.measure("$v", labelStyle)
                drawText(text, topLeft = Offset(left - 6.dp.toPx() - text.size.width, y(v) - text.size.height / 2))
            }
            val every = ceil(rounds / 6.0).toInt()
            (0..rounds step every).forEach { r ->
                val text = measurer.measure("$r", labelStyle)
                drawText(text, topLeft = Offset((x(r) - text.size.width / 2).coerceAtMost(size.width - text.size.width), bottom + 6.dp.toPx()))
            }
            if (limit != null) {
                drawLine(
                    ink, Offset(left, y(limit)), Offset(right, y(limit)), 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                )
                drawText(measurer.measure("Limite $limit", labelStyle), topLeft = Offset(left + 4.dp.toPx(), y(limit) + 2.dp.toPx()))
            }
            drawLine(ink, Offset(x(picked), top), Offset(x(picked), bottom), 1.dp.toPx())
            series.forEachIndexed { i, totals ->
                val path = Path()
                totals.forEachIndexed { r, v -> if (r == 0) path.moveTo(x(r), y(v)) else path.lineTo(x(r), y(v)) }
                drawPath(
                    path, playerColor(game.colorIndex(entries[i].id)),
                    style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            series.forEachIndexed { i, totals ->
                val point = Offset(x(picked), y(totals[picked]))
                drawCircle(surface, 6.dp.toPx(), point)
                drawCircle(playerColor(game.colorIndex(entries[i].id)), 4.dp.toPx(), point)
            }
        }
        Text(
            if (picked == 0) "Au départ" else "Après la manche $picked",
            color = ink, style = MaterialTheme.typography.labelLarge,
        )
        entries.indices.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                pair.forEach { i ->
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).background(playerColor(game.colorIndex(entries[i].id)), CircleShape))
                        Text(
                            entries[i].name, Modifier.weight(1f).padding(horizontal = 8.dp),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text("${series[i][picked]}", fontWeight = FontWeight.Bold)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
