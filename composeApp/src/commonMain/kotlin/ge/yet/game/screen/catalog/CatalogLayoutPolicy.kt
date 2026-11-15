package ge.yet.game.screen.catalog

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val CatalogMediumWidth = 600.dp
internal val CatalogExpandedWidth = 840.dp
internal val CatalogMaxContentWidth = 1200.dp

/** One centred column on a medium window (a flat-open foldable is about 700 dp), so no card crosses the hinge. */
internal val CatalogMediumColumnMaxWidth = 560.dp

internal val CatalogCompactGutter = 16.dp
internal val CatalogExpandedGutter = 32.dp

internal fun catalogColumnCount(width: Dp): Int =
    if (width >= CatalogExpandedWidth) 2 else 1

internal fun catalogOuterPadding(width: Dp): Dp =
    if (width >= CatalogExpandedWidth) CatalogExpandedGutter else CatalogCompactGutter

internal fun catalogContentWidth(width: Dp): Dp = when {
    width >= CatalogExpandedWidth -> minOf(width, CatalogMaxContentWidth)
    width >= CatalogMediumWidth -> minOf(width, CatalogMediumColumnMaxWidth + catalogOuterPadding(width) * 2)
    else -> width
}
