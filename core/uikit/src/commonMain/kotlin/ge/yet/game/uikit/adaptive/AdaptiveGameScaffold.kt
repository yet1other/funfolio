package ge.yet.game.uikit.adaptive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateBounds
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.adaptive.HingeInfo
import androidx.compose.material3.adaptive.Posture
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.motion.rememberReducedMotion
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass

private const val COMPACT_AND_MEDIUM_PRIMARY_MAX_DP = 520
private const val EXPANDED_PRIMARY_MAX_DP = 560
private const val CONTENT_MAX_DP = 1_200
private const val SUPPORTING_MIN_DP = 280
private const val SUPPORTING_MAX_DP = 360
private const val COMPACT_HEIGHT_PRIMARY_MIN_DP = 240
private const val HORIZONTAL_PADDING_DP = 32

/** Wider than an open foldable (iPhone Duo: 951 dp), whose fold the board must not cross. */
private const val CONTROLS_BELOW_MIN_WIDTH_DP = 1_000f
private const val COMPACT_HEIGHT_SPACING_DP = 16
private const val COMPACT_HEIGHT_TWO_PANE_MIN_WIDTH_DP =
    HORIZONTAL_PADDING_DP + COMPACT_HEIGHT_SPACING_DP +
        SUPPORTING_MIN_DP + COMPACT_HEIGHT_PRIMARY_MIN_DP

internal enum class AdaptiveGameArrangement {
    Vertical,

    /** A landscape tablet with the controls under the board, as tall as their content. */
    WideVertical,
    TwoPane,
    CompactHeightTwoPane,

    /** A vertical separating hinge (book posture): one pane each side of the hinge keep-out. */
    HingeTwoPane,

    /** A horizontal hinge (tabletop posture): board on top, controls at the bottom. */
    Tabletop,
}

/** Space kept clear on each side of a hinge. No cell, control or text line goes there. */
internal const val HINGE_KEEP_OUT_DP = 8f

/**
 * A hinge in scaffold-local dp. [keepOutStart] and [keepOutEnd] bound the band
 * along the split axis that no pane may enter: the hinge grown by
 * [HINGE_KEEP_OUT_DP] on each side.
 */
internal data class AdaptiveHinge(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val isVertical: Boolean,
) {
    val keepOutStart: Float get() = (if (isVertical) left else top) - HINGE_KEEP_OUT_DP
    val keepOutEnd: Float get() = (if (isVertical) right else bottom) + HINGE_KEEP_OUT_DP
}

/** Where the supporting controls sit relative to the board. */
enum class AdaptiveGamePane {
    /** Under the board: phones, flat-open foldables, portrait tablets and tabletop. */
    Below,

    /** Next to the board: landscape tablets, phone landscape and book posture. */
    Beside,
}

/**
 * Provided by [AdaptiveGameScaffold] to its header and supporting slots, so a
 * game can, for example, stack its tray vertically when it sits beside the board.
 */
val LocalAdaptiveGamePane = staticCompositionLocalOf { AdaptiveGamePane.Below }

/** The pane relation of [arrangement]. */
internal fun AdaptiveGameArrangement.pane(): AdaptiveGamePane = when (this) {
    AdaptiveGameArrangement.Vertical,
    AdaptiveGameArrangement.WideVertical,
    AdaptiveGameArrangement.Tabletop,
    -> AdaptiveGamePane.Below
    AdaptiveGameArrangement.TwoPane,
    AdaptiveGameArrangement.CompactHeightTwoPane,
    AdaptiveGameArrangement.HingeTwoPane,
    -> AdaptiveGamePane.Beside
}

enum class AdaptiveGameLayoutPolicy {
    Adaptive,
    CenteredVertical,

    /** [Adaptive], but a landscape tablet keeps the controls under the board. */
    ControlsBelow,
}

internal data class AdaptiveGameMetrics(
    val arrangement: AdaptiveGameArrangement,
    val primaryMaxDp: Int,
    val contentMaxDp: Int,
    val supportingMinDp: Int,
    val supportingMaxDp: Int,
    val windowSizeClass: WindowSizeClass,
    /** The hinge that shaped [arrangement]; null when the layout ignores hinges. */
    val hinge: AdaptiveHinge? = null,
)

internal fun adaptiveGameMetrics(
    availableWidthDp: Int,
    availableHeightDp: Int,
    hinge: AdaptiveHinge? = null,
): AdaptiveGameMetrics = adaptiveGameMetrics(
    availableWidthDp = availableWidthDp.toFloat(),
    availableHeightDp = availableHeightDp.toFloat(),
    hinge = hinge,
)

internal fun adaptiveGameMetrics(
    availableWidthDp: Float,
    availableHeightDp: Float,
    hinge: AdaptiveHinge? = null,
): AdaptiveGameMetrics {
    require(
        availableWidthDp.isFinite() && availableHeightDp.isFinite() &&
            availableWidthDp >= 0f && availableHeightDp >= 0f,
    ) {
        "Adaptive game viewport dimensions must be finite and non-negative"
    }
    val windowSizeClass = WindowSizeClass.BREAKPOINTS_V1.computeWindowSizeClass(
        widthDp = availableWidthDp,
        heightDp = availableHeightDp,
    )
    val expandedWidth = windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
    )
    val compactHeight = !windowSizeClass.isHeightAtLeastBreakpoint(
        WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND,
    )
    val usableHinge = hinge?.takeIf { it.splitsUsefully(availableWidthDp, availableHeightDp) }
    // A portrait tablet (iPad Pro 13-inch: 1032 x 1376 dp) is expanded in
    // width yet taller than wide: halving it leaves each pane narrower than the
    // board's cap and bands of empty paper above and below, so it stacks.
    val landscape = availableWidthDp >= availableHeightDp
    return AdaptiveGameMetrics(
        arrangement = when {
            usableHinge?.isVertical == true -> AdaptiveGameArrangement.HingeTwoPane
            usableHinge != null -> AdaptiveGameArrangement.Tabletop
            compactHeight && availableWidthDp >= COMPACT_HEIGHT_TWO_PANE_MIN_WIDTH_DP -> {
                AdaptiveGameArrangement.CompactHeightTwoPane
            }
            expandedWidth && landscape -> AdaptiveGameArrangement.TwoPane
            else -> AdaptiveGameArrangement.Vertical
        },
        primaryMaxDp = if (expandedWidth) {
            EXPANDED_PRIMARY_MAX_DP
        } else {
            COMPACT_AND_MEDIUM_PRIMARY_MAX_DP
        },
        contentMaxDp = CONTENT_MAX_DP,
        supportingMinDp = SUPPORTING_MIN_DP,
        supportingMaxDp = SUPPORTING_MAX_DP,
        windowSizeClass = windowSizeClass,
        hinge = usableHinge,
    )
}

/** The arrangement [policy] picks for a viewport [availableWidthDp] wide. */
internal fun AdaptiveGameMetrics.arrangementFor(
    policy: AdaptiveGameLayoutPolicy,
    availableWidthDp: Float,
): AdaptiveGameArrangement = when (policy) {
    AdaptiveGameLayoutPolicy.Adaptive -> arrangement
    AdaptiveGameLayoutPolicy.CenteredVertical -> AdaptiveGameArrangement.Vertical
    AdaptiveGameLayoutPolicy.ControlsBelow -> {
        val tablet = arrangement == AdaptiveGameArrangement.TwoPane && availableWidthDp >= CONTROLS_BELOW_MIN_WIDTH_DP
        if (tablet) AdaptiveGameArrangement.WideVertical else arrangement
    }
}

/** How long the window position must stay still before the scaffold adopts it. */
internal const val HINGE_OFFSET_SETTLE_MILLIS = 150L

/** Smallest pane either side of a hinge that is still worth laying out. */
private const val HINGE_PANE_MIN_DP = 200f

/** A hinge only shapes the layout when it lies inside the viewport and leaves two usable panes. */
private fun AdaptiveHinge.splitsUsefully(widthDp: Float, heightDp: Float): Boolean {
    val extent = if (isVertical) widthDp else heightDp
    return keepOutStart >= HINGE_PANE_MIN_DP && extent - keepOutEnd >= HINGE_PANE_MIN_DP
}

/**
 * Picks the hinge that matters to a scaffold at [windowOffsetPx] with
 * [sizePx]: a separating or occluding hinge that crosses it. A vertical hinge
 * always counts (book posture). A horizontal hinge counts only half-open
 * (tabletop); flat open, it is a seam the player can play across.
 */
internal fun hingeInScaffold(
    hinges: List<HingeInfo>,
    windowOffsetPx: Offset,
    sizePx: Size,
    density: Float,
): AdaptiveHinge? {
    if (density <= 0f || sizePx.width <= 0f || sizePx.height <= 0f) return null
    val scaffold = Rect(windowOffsetPx, sizePx)
    return hinges.asSequence()
        .filter { it.isSeparating || it.isOccluding }
        .filter { it.isVertical || !it.isFlat }
        .filter { it.bounds.overlapsOrTouches(scaffold) }
        .map { info ->
            val local = info.bounds.translate(-windowOffsetPx.x, -windowOffsetPx.y)
            AdaptiveHinge(
                left = local.left / density,
                top = local.top / density,
                right = local.right / density,
                bottom = local.bottom / density,
                isVertical = info.isVertical,
            )
        }
        .firstOrNull()
}

/** A zero-width hinge still counts when it lies on the scaffold. */
private fun Rect.overlapsOrTouches(other: Rect): Boolean =
    left <= other.right && right >= other.left && top <= other.bottom && bottom >= other.top

/**
 * The shared adaptive layout for every game: the board ([primary]) and its
 * controls ([header], [supporting]) in one of six arrangements.
 *
 * - Vertical: board above controls (phones, flat-open foldables, portrait
 *   tablets).
 * - WideVertical: the same on a landscape tablet, for a game that asks for it
 *   ([AdaptiveGameLayoutPolicy.ControlsBelow]); the board takes the height the
 *   controls leave.
 * - TwoPane: even 50/50 halves at expanded width in a landscape viewport, so
 *   the pane gap sits on the fold axis even when no hinge is reported (the
 *   iPhone Duo fallback).
 * - CompactHeightTwoPane: phone landscape.
 * - HingeTwoPane: book posture; one pane each side of the reported hinge.
 * - Tabletop: half-open with a horizontal hinge; board on top, controls below.
 *
 * Hinges come from [posture] (Android `FoldingFeature` through Material 3
 * Adaptive; iOS reports none). No pane overlaps a hinge or the 8 dp keep-out
 * on each side. The board is sized only from the pane that holds it. A change
 * of arrangement moves the panes over 240 ms, or jumps in reduced motion. The
 * system-gesture edges stay free of controls.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AdaptiveGameScaffold(
    modifier: Modifier = Modifier,
    supportingPaneModifier: Modifier = Modifier,
    layoutPolicy: AdaptiveGameLayoutPolicy = AdaptiveGameLayoutPolicy.Adaptive,
    verticalPrimaryWeight: Float = 2f,
    verticalSupportingWeight: Float = 1f,
    posture: Posture = currentWindowAdaptiveInfoV2().windowPosture,
    header: @Composable ColumnScope.() -> Unit = {},
    primary: @Composable BoxScope.() -> Unit,
    supporting: @Composable ColumnScope.() -> Unit,
) {
    require(verticalPrimaryWeight > 0f && verticalSupportingWeight > 0f)
    val latestHeader = rememberUpdatedState(header)
    val latestPrimary = rememberUpdatedState(primary)
    val latestSupporting = rememberUpdatedState(supporting)
    val latestSupportingPaneModifier = rememberUpdatedState(supportingPaneModifier)
    val supportingScrollState = rememberScrollState()
    val reducedMotion = rememberReducedMotion()
    val latestReducedMotion = rememberUpdatedState(reducedMotion)

    // Window position of the laid-out area. The raw value is written on every
    // placement (it moves each frame while a navigation transition slides the
    // screen) and is read only off composition. The settled value is adopted
    // once the position has been still for HINGE_OFFSET_SETTLE_MILLIS, so a
    // transition neither recomposes the scaffold nor flips its arrangement.
    val rawWindowOffset = remember { mutableStateOf<Offset?>(null) }
    var settledWindowOffset by remember { mutableStateOf<Offset?>(null) }
    // Pane moves animate only after the first settled layout, so opening a game
    // on a foldable does not slide the board into place.
    val animatePanes = remember { mutableStateOf(false) }
    val latestAnimatePanes = animatePanes
    val hasHinges = posture.hingeList.isNotEmpty()
    LaunchedEffect(hasHinges) {
        if (!hasHinges) {
            animatePanes.value = true
            return@LaunchedEffect
        }
        snapshotFlow { rawWindowOffset.value }
            .filterNotNull()
            .distinctUntilChanged()
            .collectLatest { offset ->
                delay(HINGE_OFFSET_SETTLE_MILLIS)
                settledWindowOffset = offset
            }
    }
    LaunchedEffect(settledWindowOffset != null) {
        if (settledWindowOffset != null && !animatePanes.value) {
            // Let the first hinge-aware layout land before enabling animation.
            withFrameNanos { }
            withFrameNanos { }
            animatePanes.value = true
        }
    }
    val movablePrimary = remember {
        movableContentOf<Modifier, LookaheadScope> { paneModifier, lookahead ->
            Box(
                modifier = paneModifier.animateBounds(
                    lookaheadScope = lookahead,
                    boundsTransform = { _, _ ->
                        if (latestReducedMotion.value || !latestAnimatePanes.value) {
                            snap()
                        } else {
                            MotionTokens.PaneMove.spec(reducedMotion = false)
                        }
                    },
                ),
                contentAlignment = Alignment.Center,
                content = latestPrimary.value,
            )
        }
    }
    val movableHeader = remember {
        movableContentOf<Modifier> { paneModifier ->
            Column(modifier = paneModifier, content = latestHeader.value)
        }
    }
    val movableSupporting = remember {
        movableContentOf<Modifier> { paneModifier ->
            Column(
                modifier = latestSupportingPaneModifier.value
                    .then(paneModifier)
                    .verticalScroll(supportingScrollState),
                content = latestSupporting.value,
            )
        }
    }

    val density = LocalDensity.current

    LookaheadScope {
    val lookahead = this
    val primaryInPane: @Composable (Modifier) -> Unit = { paneModifier -> movablePrimary(paneModifier, lookahead) }
    BoxWithConstraints(
        modifier = modifier
            // Leaves the system-gesture edges (top and bottom swipe zones) free of controls.
            .windowInsetsPadding(WindowInsets.systemGestures.only(WindowInsetsSides.Vertical))
            // Measured after the padding: the panes below are laid out in this space.
            .onPlaced { coordinates -> rawWindowOffset.value = coordinates.positionInWindow() },
        contentAlignment = Alignment.Center,
    ) {
        val hinge = settledWindowOffset?.let { offset ->
            hingeInScaffold(
                hinges = posture.hingeList,
                windowOffsetPx = offset,
                sizePx = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()),
                density = density.density,
            )
        }
        val metrics = adaptiveGameMetrics(
            availableWidthDp = maxWidth.value,
            availableHeightDp = maxHeight.value,
            hinge = hinge,
        )
        val arrangement = metrics.arrangementFor(layoutPolicy, maxWidth.value)
        val primary = primaryInPane
        CompositionLocalProvider(LocalAdaptiveGamePane provides arrangement.pane()) {
        when (arrangement) {
            AdaptiveGameArrangement.Vertical -> VerticalGameLayout(
                metrics = metrics,
                primaryWeight = verticalPrimaryWeight,
                supportingWeight = verticalSupportingWeight,
                header = movableHeader,
                primary = primary,
                supporting = movableSupporting,
            )

            AdaptiveGameArrangement.WideVertical -> VerticalGameLayout(
                metrics = metrics,
                primaryWeight = verticalPrimaryWeight,
                supportingWeight = null,
                header = movableHeader,
                primary = primary,
                supporting = movableSupporting,
            )

            AdaptiveGameArrangement.TwoPane -> TwoPaneGameLayout(
                metrics = metrics,
                horizontalSpacingDp = 24,
                header = movableHeader,
                primary = primary,
                supporting = movableSupporting,
            )

            AdaptiveGameArrangement.CompactHeightTwoPane -> CompactHeightTwoPaneGameLayout(
                metrics = metrics,
                horizontalSpacingDp = 16,
                header = movableHeader,
                primary = primary,
                supporting = movableSupporting,
            )

            AdaptiveGameArrangement.HingeTwoPane -> HingeTwoPaneGameLayout(
                metrics = metrics,
                hinge = checkNotNull(metrics.hinge),
                header = movableHeader,
                primary = primary,
                supporting = movableSupporting,
            )

            AdaptiveGameArrangement.Tabletop -> TabletopGameLayout(
                metrics = metrics,
                hinge = checkNotNull(metrics.hinge),
                header = movableHeader,
                primary = primary,
                supporting = movableSupporting,
            )
        }
        }
    }
    }
}

/**
 * Book posture: the board in the start pane and the controls in the end pane,
 * split at the hinge rather than at the centre. Neither pane reaches into the
 * keep-out band.
 */
@Composable
private fun HingeTwoPaneGameLayout(
    metrics: AdaptiveGameMetrics,
    hinge: AdaptiveHinge,
    header: @Composable (Modifier) -> Unit,
    primary: @Composable (Modifier) -> Unit,
    supporting: @Composable (Modifier) -> Unit,
) {
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val total = maxWidth.value
        val leftPane = hinge.keepOutStart.coerceIn(0f, total)
        val rightPane = (total - hinge.keepOutEnd).coerceIn(0f, total)
        val startPane = if (ltr) leftPane else rightPane
        val endPane = if (ltr) rightPane else leftPane
        val gap = (total - leftPane - rightPane).coerceAtLeast(0f)
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(startPane.dp)
                    .fillMaxHeight()
                    .padding(start = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                primary(
                    Modifier
                        .sizeIn(maxWidth = metrics.primaryMaxDp.dp, maxHeight = metrics.primaryMaxDp.dp)
                        .aspectRatio(1f)
                        .fillMaxSize(),
                )
            }
            Spacer(Modifier.width(gap.dp))
            Box(
                modifier = Modifier
                    .width(endPane.dp)
                    .fillMaxHeight()
                    .padding(end = 16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = metrics.supportingMaxDp.dp)
                        .fillMaxHeight(),
                ) {
                    header(Modifier.fillMaxWidth())
                    supporting(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}

/**
 * Tabletop posture: the board on the upper half, standing up, and the controls
 * on the lower half, lying flat. Neither half reaches into the keep-out band.
 */
@Composable
private fun TabletopGameLayout(
    metrics: AdaptiveGameMetrics,
    hinge: AdaptiveHinge,
    header: @Composable (Modifier) -> Unit,
    primary: @Composable (Modifier) -> Unit,
    supporting: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val total = maxHeight.value
        val topPane = hinge.keepOutStart.coerceIn(0f, total)
        val bottomPane = (total - hinge.keepOutEnd).coerceIn(0f, total)
        val gap = (total - topPane - bottomPane).coerceAtLeast(0f)
        Column(
            modifier = Modifier
                .widthIn(max = metrics.contentMaxDp.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .height(topPane.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                primary(
                    Modifier
                        .sizeIn(maxWidth = metrics.primaryMaxDp.dp, maxHeight = metrics.primaryMaxDp.dp)
                        .aspectRatio(1f)
                        .fillMaxSize(),
                )
            }
            Spacer(Modifier.height(gap.dp))
            Column(
                modifier = Modifier
                    .height(bottomPane.dp)
                    .widthIn(max = metrics.primaryMaxDp.dp)
                    .fillMaxWidth(),
            ) {
                header(Modifier.fillMaxWidth())
                supporting(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

/** Board above controls. A null [supportingWeight] gives the controls only the height of their content. */
@Composable
private fun VerticalGameLayout(
    metrics: AdaptiveGameMetrics,
    primaryWeight: Float,
    supportingWeight: Float?,
    header: @Composable (Modifier) -> Unit,
    primary: @Composable (Modifier) -> Unit,
    supporting: @Composable (Modifier) -> Unit,
) {
    Column(
        modifier = Modifier
            .widthIn(max = metrics.contentMaxDp.dp)
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        header(
            Modifier
                .widthIn(max = metrics.primaryMaxDp.dp)
                .fillMaxWidth(),
        )
        Box(
            modifier = Modifier
                .weight(primaryWeight)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            primary(
                Modifier
                    .sizeIn(
                        maxWidth = metrics.primaryMaxDp.dp,
                        maxHeight = metrics.primaryMaxDp.dp,
                    )
                    .aspectRatio(1f)
                    .fillMaxSize(),
            )
        }
        supporting(
            Modifier
                .then(if (supportingWeight != null) Modifier.weight(supportingWeight) else Modifier)
                .widthIn(max = metrics.primaryMaxDp.dp)
                .fillMaxWidth(),
        )
    }
}

@Composable
private fun TwoPaneGameLayout(
    metrics: AdaptiveGameMetrics,
    horizontalSpacingDp: Int,
    header: @Composable (Modifier) -> Unit,
    primary: @Composable (Modifier) -> Unit,
    supporting: @Composable (Modifier) -> Unit,
) {
    Row(
        modifier = Modifier
            .widthIn(max = metrics.contentMaxDp.dp)
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacingDp.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            primary(
                Modifier
                    .sizeIn(
                        maxWidth = metrics.primaryMaxDp.dp,
                        maxHeight = metrics.primaryMaxDp.dp,
                    )
                    .aspectRatio(1f)
                    .fillMaxSize(),
            )
        }
        // Even 50/50 halves keep the pane gap on the fold axis of
        // book-style foldables, where the hinge sits on the horizontal
        // centre in every open pose, so neither pane overlaps it.
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = metrics.supportingMaxDp.dp)
                    .fillMaxHeight(),
            ) {
                header(Modifier.fillMaxWidth())
                supporting(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CompactHeightTwoPaneGameLayout(
    metrics: AdaptiveGameMetrics,
    horizontalSpacingDp: Int,
    header: @Composable (Modifier) -> Unit,
    primary: @Composable (Modifier) -> Unit,
    supporting: @Composable (Modifier) -> Unit,
) {
    Row(
        modifier = Modifier
            .widthIn(max = metrics.contentMaxDp.dp)
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacingDp.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            primary(
                Modifier
                    .sizeIn(
                        maxWidth = metrics.primaryMaxDp.dp,
                        maxHeight = metrics.primaryMaxDp.dp,
                    )
                    .aspectRatio(1f)
                    .fillMaxSize(),
            )
        }
        Column(
            modifier = Modifier
                .width(metrics.supportingMinDp.dp)
                .fillMaxHeight(),
        ) {
            header(Modifier.fillMaxWidth())
            supporting(Modifier.weight(1f).fillMaxWidth())
        }
    }
}
