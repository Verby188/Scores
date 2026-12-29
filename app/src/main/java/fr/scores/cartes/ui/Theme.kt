package fr.scores.cartes.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import fr.scores.cartes.model.GameType

private val Felt = Color(0xFF1B5E43)

/** Couleur propre à chaque jeu, lisible avec un texte blanc. */
val GameType.accent: Color
    get() = when (this) {
        GameType.BELOTE -> Felt
        GameType.MANILLE -> Color(0xFF33518A)
        GameType.TAROT -> Color(0xFF6B3F87)
        GameType.CINQ_ROIS -> Color(0xFF875500)
        GameType.TOTAL_10 -> Color(0xFF00666B)
        GameType.UNO -> Color(0xFFAD2B22)
        GameType.SKYJO -> Color(0xFF1C6390)
    }

/** Couleurs des pastilles de joueurs, attribuées dans l'ordre d'arrivée. */
val PlayerColors = listOf(
    Color(0xFF2F6DB5), Color(0xFFB5472F), Color(0xFF3B7D46), Color(0xFF8A4FA3),
    Color(0xFF8F6400), Color(0xFF00757A), Color(0xFFB03A6B), Color(0xFF5B6470),
)

private fun lightScheme(accent: Color) = lightColorScheme(
    primary = accent, onPrimary = Color.White,
    primaryContainer = lerp(accent, Color.White, .84f), onPrimaryContainer = lerp(accent, Color.Black, .55f),
    secondaryContainer = lerp(accent, Color.White, .78f), onSecondaryContainer = lerp(accent, Color.Black, .55f),
    tertiaryContainer = Color(0xFFFBE3A6), onTertiaryContainer = Color(0xFF3B2A00),
    background = Color(0xFFF5F6F4), surface = Color(0xFFF5F6F4),
    surfaceContainerHighest = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    surfaceVariant = Color(0xFFE4E7E3), onSurfaceVariant = Color(0xFF50574F),
    outlineVariant = Color(0xFFDDE1DB),
)

private fun darkScheme(accent: Color) = darkColorScheme(
    primary = lerp(accent, Color.White, .6f), onPrimary = lerp(accent, Color.Black, .65f),
    primaryContainer = lerp(accent, Color.Black, .25f), onPrimaryContainer = lerp(accent, Color.White, .85f),
    secondaryContainer = lerp(accent, Color.Black, .35f), onSecondaryContainer = lerp(accent, Color.White, .85f),
    tertiaryContainer = Color(0xFF5C4500), onTertiaryContainer = Color(0xFFFBE3A6),
    background = Color(0xFF111412), surface = Color(0xFF111412),
    surfaceContainerHighest = Color(0xFF1E2320), surfaceContainer = Color(0xFF1E2320),
    surfaceContainerHigh = Color(0xFF252B27),
    surfaceVariant = Color(0xFF313833), onSurfaceVariant = Color(0xFFBAC3BB),
    outlineVariant = Color(0xFF39413B),
)

private val AppShapes = Shapes(medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(24.dp))

/** Thème de l'application, aux couleurs de [type] quand un jeu est ouvert. */
@Composable
fun ScoresTheme(type: GameType? = null, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme: ColorScheme = remember(type, dark) {
        val accent = type?.accent ?: Felt
        if (dark) darkScheme(accent) else lightScheme(accent)
    }
    MaterialTheme(colorScheme = scheme, shapes = AppShapes, content = content)
}
