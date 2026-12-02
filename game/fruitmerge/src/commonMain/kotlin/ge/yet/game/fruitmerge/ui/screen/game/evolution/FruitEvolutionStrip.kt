package ge.yet.game.fruitmerge.ui.screen.game.evolution

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.fruitmerge.domain.model.FruitLevel
import ge.yet.game.fruitmerge.ui.DangerVisual
import ge.yet.game.fruitmerge.ui.drawFruit
import ge.yet.game.fruitmerge.ui.fruitNameResource
import ge.yet.game.fruitmerge.ui.rememberFruitMergePalette

/** The shelf with every fruit from smallest to largest; it is read as the list of their names. */
@Composable
internal fun FruitEvolutionStrip(modifier: Modifier = Modifier) {
    val palette = rememberFruitMergePalette()
    val description = FruitLevel.entries.map { stringResource(fruitNameResource(it)) }.joinToString(separator = ", ")
    Surface(
        modifier = modifier.semantics { contentDescription = description },
        shape = MaterialTheme.shapes.extraLarge,
        color = palette.woodLight,
        border = BorderStroke(2.dp, palette.woodDark.copy(alpha = 0.62f)),
        shadowElevation = 2.dp,
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            val slotWidth = size.width / FruitLevel.entries.size
            val radius = minOf(slotWidth, size.height) * 0.40f
            FruitLevel.entries.forEachIndexed { index, level ->
                drawFruit(
                    level = level,
                    center = Offset(slotWidth * (index + 0.5f), size.height * 0.53f),
                    radius = radius,
                    angleRadians = 0f,
                    verticalVelocity = 0f,
                    impact = 0f,
                    danger = DangerVisual(0f, false),
                    alpha = 1f,
                )
            }
        }
    }
}
