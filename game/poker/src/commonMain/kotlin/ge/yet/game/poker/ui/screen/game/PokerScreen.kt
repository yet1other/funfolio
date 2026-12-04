package ge.yet.game.poker.ui.screen.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.poker.component.game.PokerComponent
import ge.yet.game.poker.component.game.PokerVisualEvent
import ge.yet.game.poker.component.game.store.PokerStore
import ge.yet.game.poker.component.game.store.PokerStore.Intent
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.generated.resources.MR
import ge.yet.game.poker.generated.resources.poker_cancel
import ge.yet.game.poker.generated.resources.poker_four_colour
import ge.yet.game.poker.generated.resources.poker_leave_table
import ge.yet.game.poker.generated.resources.poker_more
import ge.yet.game.poker.generated.resources.poker_next_hand
import ge.yet.game.poker.generated.resources.poker_state_off
import ge.yet.game.poker.generated.resources.poker_state_on
import ge.yet.game.poker.engine.RaisePreset
import ge.yet.game.poker.ui.board.ACTION_TOP_DP
import ge.yet.game.poker.ui.board.BoardAnchors
import ge.yet.game.poker.ui.board.BoardMotion
import ge.yet.game.poker.ui.board.CommunityCards
import ge.yet.game.poker.ui.board.HOLE_GAP_DP
import ge.yet.game.poker.ui.board.HOLE_GAP_LANDSCAPE_DP
import ge.yet.game.poker.ui.board.HOLE_W_DP
import ge.yet.game.poker.ui.board.HoleCards
import ge.yet.game.poker.ui.board.MAT_TOP_DP
import ge.yet.game.poker.ui.board.NOTE_TOP_DP
import ge.yet.game.poker.ui.board.PANEL_DP
import ge.yet.game.poker.ui.board.PANEL_START_DP
import ge.yet.game.poker.ui.board.PokerBoardTags
import ge.yet.game.poker.ui.board.PokerColors
import ge.yet.game.poker.ui.board.PokerEffects
import ge.yet.game.poker.ui.board.PokerMat
import ge.yet.game.poker.ui.board.PotLedger
import ge.yet.game.poker.ui.board.RAISE_PANEL_DP
import ge.yet.game.poker.ui.board.RAISE_PANEL_TOP_DP
import ge.yet.game.poker.ui.board.SIDE_DP
import ge.yet.game.poker.ui.board.SeatPlate
import ge.yet.game.poker.ui.board.YOUR_PLATE_W_DP
import ge.yet.game.poker.ui.board.YourPlate
import ge.yet.game.poker.ui.board.ZONE_DP
import ge.yet.game.poker.ui.board.ZONE_GAP_DP
import ge.yet.game.poker.ui.board.ZONE_PLATE_GAP_DP
import ge.yet.game.poker.ui.board.rememberFreshEvent
import ge.yet.game.poker.ui.board.rememberPokerColors
import ge.yet.game.poker.ui.tutorial.PokerTutorialOverlay
import ge.yet.game.poker.ui.tutorial.tutorialStep
import ge.yet.game.uikit.game.cards.rememberPlayingCardPainter
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.motion.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

internal object PokerScreenTags {
    const val Screen = "poker_screen"
    const val Zone = "poker_zone"
    const val YourPlate = "poker_your_plate"
    const val Announcer = "poker_announcer"
}

/** The Game child: [interactive] false (under a result) passes only [Intent.EventPlayed] on. */
@Composable
internal fun PokerScreen(
    component: PokerComponent,
    modifier: Modifier = Modifier,
    chromeVisible: Boolean = true,
    interactive: Boolean = true,
) {
    val state by component.model.subscribeAsState()
    PokerScreen(
        state = state,
        onIntent = if (interactive) component::accept else { intent -> if (intent is Intent.EventPlayed) component.accept(intent) },
        modifier = modifier,
        chromeVisible = chromeVisible,
    )
}

/**
 * The playing screen: one full-screen table, rows stacked from the top (portrait: the mat,
 * your zone, the note line, the raise panel when open, the actions). In landscape the mat takes
 * `W − 12 − 240` and the 240 dp panel keeps its width on any window (the brief's fit rule).
 * [chromeVisible] false keeps the mat where it is and fades the rows out, for the table under
 * a result panel.
 */
@Composable
internal fun PokerScreen(
    state: PokerStore.State,
    onIntent: (Intent) -> Unit,
    modifier: Modifier = Modifier,
    chromeVisible: Boolean = true,
) {
    val record = state.record
    if (state.loading || record == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val colors = rememberPokerColors()
    val reduced = rememberReducedMotion()
    val painter = rememberPlayingCardPainter()
    val hand = record.hand

    // Each one-shot event plays once; a recreated screen shows the settled table.
    val fresh = rememberFreshEvent(state.event, state.playedEventId)
    LaunchedEffect(fresh?.id) { fresh?.let { onIntent(Intent.EventPlayed(it.id)) } }
    val motion = remember(fresh?.id) { BoardMotion.of(fresh, hand, reduced) }
    val anchors = remember { BoardAnchors() }
    val punch = remember { Animatable(1f) }
    var root by remember { mutableStateOf(Offset.Zero) }
    var potsOpen by rememberSaveable { mutableStateOf(false) }

    // The tutorial: 0 cards, 1 check, 2 raise; it ends on your actions, Skip or the table's end.
    var stage by rememberSaveable { mutableIntStateOf(0) }
    val tutorial = if (chromeVisible) tutorialStep(state, stage) else null
    LaunchedEffect(tutorial) {
        if (tutorial == ge.yet.game.poker.ui.tutorial.PokerTutorialStep.CARDS) {
            delay(TUTORIAL_CARDS_MILLIS)
            stage = 1
        }
    }
    LaunchedEffect(state.tutorialSeen, state.tableOver, state.preview) {
        if (!state.tutorialSeen && !state.preview && state.tableOver) onIntent(Intent.CompleteTutorial)
    }
    val send: (Intent) -> Unit = { intent ->
        if (!state.tutorialSeen && !state.preview) {
            when (intent) {
                Intent.Fold, Intent.Check, Intent.Call -> if (stage >= 2) onIntent(Intent.CompleteTutorial) else stage = 2
                Intent.ConfirmRaise -> onIntent(Intent.CompleteTutorial)
                else -> Unit
            }
        }
        onIntent(intent)
    }

    val chromeAlpha by animateFloatAsState(if (chromeVisible) 1f else 0f, label = "pokerChrome")
    val chrome = Modifier
        .graphicsLayer { alpha = chromeAlpha }
        .then(if (chromeVisible) Modifier else Modifier.clearAndSetSemantics { })

    val plates = seatPlates(state, record)
    val your = yourPlate(state, record)
    val (ledger, potLines) = ledgerModel(record)
    val community = communityModel(state, record)
    val hole = holeModel(state, record, enabled = chromeVisible && !state.preview)
    val (noteLine, refused) = noteText(state, record)
    val actions = actionRowModel(state, record, enabled = chromeVisible)
    val raise = if (chromeVisible && state.interactive) raisePanelModel(state) else null
    val labels = effectLabels(fresh)
    val spoken = announcement(fresh, state, record)
    val fourColourLabel = stringResource(MR.strings.poker_four_colour)
    val moreItems = buildList {
        add(
            MoreItem(
                label = fourColourLabel,
                checked = state.fourColour,
                stateText = stringResource(if (state.fourColour) MR.strings.poker_state_on else MR.strings.poker_state_off),
                onClick = { send(Intent.SetFourColour(!state.fourColour)) },
            ),
        )
        if (!state.tableOver && !state.preview) add(MoreItem(stringResource(MR.strings.poker_leave_table), null, null) { send(Intent.AskLeave) })
    }
    val moreLabel = stringResource(MR.strings.poker_more)
    val nextLabel = stringResource(MR.strings.poker_next_hand)
    val cancelLabel = stringResource(MR.strings.poker_cancel)
    val liftHole0 by animateFloatAsState(
        if (hole.cards.getOrNull(0)?.let { it in hole.lifted } == true) 1f else 0f,
        MotionTokens.Snap.spec(reduced),
        label = "pokerLift0",
    )
    val liftHole1 by animateFloatAsState(
        if (hole.cards.getOrNull(1)?.let { it in hole.lifted } == true) 1f else 0f,
        MotionTokens.Snap.spec(reduced),
        label = "pokerLift1",
    )
    val density = LocalDensity.current.density
    val punchPx = PopupTier.XL.punch.value * density

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(colors.page)
            .onGloballyPositioned { root = it.boundsInRoot().topLeft }
            .testTag(PokerScreenTags.Screen),
    ) {
        val landscape = maxWidth > maxHeight
        val windowHeight = maxHeight.value

        val mat = @Composable { m: Modifier, budget: Float? ->
            PokerMat(
                seats = record.setup.seats,
                landscape = landscape,
                heightBudgetDp = budget,
                colors = colors,
                onSkip = if (state.showdownHold && chromeVisible) ({ onIntent(Intent.SkipShowdown) }) else null,
                plate = { seat, pm ->
                    plates[seat]?.let { model ->
                        SeatPlate(
                            model = model,
                            colors = colors,
                            motion = motion,
                            painter = painter,
                            fourColour = state.fourColour,
                            modifier = pm
                                .onGloballyPositioned { anchors.plates[seat] = it.boundsInRoot().translate(-root) }
                                .testTag(PokerBoardTags.PlatePrefix + seat),
                        )
                    }
                },
                ledger = { lm ->
                    PotLedger(
                        model = ledger,
                        colors = colors,
                        motion = motion,
                        onOpen = { if (chromeVisible) potsOpen = true },
                        modifier = lm
                            .onGloballyPositioned { anchors.ledger = it.boundsInRoot().translate(-root) }
                            .testTag(PokerBoardTags.Ledger),
                    )
                },
                community = { width, cm ->
                    CommunityCards(
                        model = community,
                        cardWidthDp = width,
                        colors = colors,
                        motion = motion,
                        painter = painter,
                        fourColour = state.fourColour,
                        modifier = cm.onGloballyPositioned { anchors.community = it.boundsInRoot().translate(-root) },
                    )
                },
                modifier = m
                    .onGloballyPositioned { anchors.mat = it.boundsInRoot().translate(-root) }
                    .graphicsLayer {
                        val t = punch.value
                        if (t < 1f) translationX = sin(t * 3f * PI.toFloat()) * punchPx * (1f - t)
                    },
            )
        }

        val zone = @Composable { m: Modifier ->
            Row(
                m.heightIn(min = ZONE_DP.dp).testTag(PokerScreenTags.Zone),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Top,
            ) {
                HoleCards(
                    model = hole,
                    gapDp = if (landscape) HOLE_GAP_LANDSCAPE_DP else HOLE_GAP_DP,
                    colors = colors,
                    motion = motion,
                    painter = painter,
                    fourColour = state.fourColour,
                    lift = { card -> if (card == hole.cards.getOrNull(0)) liftHole0 else if (card == hole.cards.getOrNull(1)) liftHole1 else 0f },
                    onToggle = { send(Intent.ToggleLiveHand) },
                    onCardBounds = { index, bounds -> anchors.holeCards[index] = bounds.translate(-root) },
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .onGloballyPositioned { anchors.hole = it.boundsInRoot().translate(-root) },
                )
                Spacer(Modifier.width(ZONE_PLATE_GAP_DP.dp))
                YourPlate(
                    model = your,
                    colors = colors,
                    landscape = landscape,
                    modifier = (if (landscape) Modifier.weight(1f) else Modifier.width(YOUR_PLATE_W_DP.dp))
                        .padding(top = 6.dp)
                        .heightIn(min = ZONE_DP.dp)
                        .onGloballyPositioned { anchors.plates[PokerRecord.HUMAN] = it.boundsInRoot().translate(-root) }
                        .testTag(PokerScreenTags.YourPlate),
                )
            }
        }

        val more: @Composable () -> Unit = { MoreButton(moreLabel, moreItems, colors) }
        val nextHand = state.nextHandShown && chromeVisible
        // Landscape stacks the action buttons in the 230 dp panel, ⋯ beside Raise; otherwise
        // ⋯ ends the note row (never while the raise panel is open).
        val moreInActions = landscape && raise == null && !nextHand
        val moreInNote = raise == null && !moreInActions

        val actionRow = @Composable { m: Modifier ->
            when {
                raise != null -> RaiseConfirmRow(
                    cancelLabel = cancelLabel,
                    confirmLabel = raise.second,
                    confirmEnabled = raise.third,
                    onCancel = { send(Intent.CancelRaise) },
                    onConfirm = { send(Intent.ConfirmRaise) },
                    modifier = m,
                    stacked = landscape,
                )
                nextHand -> NextHandRow(nextLabel, { send(Intent.NextHand) }, m)
                else -> ActionRow(
                    model = actions,
                    onFold = { send(Intent.Fold) },
                    onCheck = { send(if (state.canCheck) Intent.Check else Intent.Call) },
                    onRaise = { send(Intent.OpenRaise) },
                    onBounds = { check, raiseRect ->
                        anchors.check = check.translate(-root)
                        anchors.raise = raiseRect.translate(-root)
                    },
                    modifier = m,
                    stacked = landscape,
                    more = if (moreInActions) more else null,
                )
            }
        }

        val raisePanel = @Composable { m: Modifier ->
            raise?.let { (model, _, _) ->
                RaisePanel(
                    model = model,
                    colors = colors,
                    shake = motion.shake,
                    flash = motion.flash > 0f,
                    onValue = { value, snap -> send(Intent.SetRaise(value, snap)) },
                    onPreset = { send(Intent.SetRaisePreset(it)) },
                    onDone = { send(Intent.ConfirmRaise) },
                    onSliderBounds = { anchors.slider = it.translate(-root) },
                    onPresetBounds = { preset, bounds -> if (preset == RaisePreset.HALF_POT) anchors.halfPot = bounds.translate(-root) },
                    modifier = m.heightIn(min = RAISE_PANEL_DP.dp),
                )
            }
        }

        if (!landscape) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SIDE_DP.dp),
            ) {
                Spacer(Modifier.height(MAT_TOP_DP.dp))
                mat(Modifier.fillMaxWidth(), null)
                Spacer(Modifier.height((ZONE_GAP_DP - 6f).dp))
                zone(chrome.fillMaxWidth())
                Spacer(Modifier.height(NOTE_TOP_DP.dp))
                // ⋯ ends the note row: the shared buttons' 22 dp padding leaves no room for it
                // beside Fold, Call and Raise at 300 dp.
                Row(chrome, verticalAlignment = Alignment.CenterVertically) {
                    NoteLine(noteLine, refused, colors, Modifier.weight(1f))
                    if (moreInNote) more()
                }
                if (raise != null) {
                    Spacer(Modifier.height(RAISE_PANEL_TOP_DP.dp))
                    raisePanel(chrome)
                }
                Spacer(Modifier.height(ACTION_TOP_DP.dp))
                actionRow(chrome)
                Spacer(Modifier.height(8.dp))
            }
        } else {
            Row(Modifier.fillMaxSize().padding(SIDE_DP.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    mat(Modifier.fillMaxWidth(), windowHeight - 2 * SIDE_DP)
                }
                Column(
                    chrome
                        .width(PANEL_DP.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = (windowHeight - 2 * SIDE_DP).dp)
                        .padding(start = PANEL_START_DP.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        zone(Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NoteLine(noteLine, refused, colors, Modifier.weight(1f).padding(top = NOTE_TOP_DP.dp))
                            if (moreInNote) more()
                        }
                        if (raise != null) {
                            Spacer(Modifier.height(RAISE_PANEL_TOP_DP.dp))
                            raisePanel(Modifier)
                        }
                    }
                    actionRow(Modifier.padding(top = ACTION_TOP_DP.dp))
                }
            }
        }

        PokerEffects(
            event = fresh,
            hand = hand,
            anchors = anchors,
            motion = motion,
            colors = colors,
            painter = painter,
            labels = labels,
            reducedMotion = reduced,
            punch = punch,
            modifier = Modifier.fillMaxSize(),
        )
        if (chromeVisible && spoken != null) Announcer(spoken)
        if (tutorial != null) {
            PokerTutorialOverlay(
                step = tutorial,
                raisePanelOpen = state.raisePanel != null,
                anchors = anchors,
                onSkip = { onIntent(Intent.CompleteTutorial) },
            )
        }
    }

    if (state.sheetOpen && chromeVisible) {
        NewTableSheet(
            draft = state.draft,
            levelsBeaten = state.levelsBeaten,
            fourColour = state.fourColour,
            colors = colors,
            onDraft = { onIntent(Intent.EditDraft(it)) },
            onFourColour = { onIntent(Intent.SetFourColour(it)) },
            onSitDown = { onIntent(Intent.NewTable) },
            // With no table to return to (the first open, a finished table), putting the sheet away seats the drafted one.
            onDismiss = { onIntent(if (state.preview || state.tableOver) Intent.NewTable else Intent.DismissNewTable) },
        )
    }
    if (state.leaveDialogOpen && chromeVisible) {
        LeaveDialog(onConfirm = { onIntent(Intent.ConfirmLeave) }, onDismiss = { onIntent(Intent.DismissLeave) })
    }
    if (potsOpen && chromeVisible && potLines.size > 2) PotsSheet(potLines, colors) { potsOpen = false }
}

/** A 1 px polite live region: the table's actions are read out as they happen. */
@Composable
private fun Announcer(text: String) {
    Box(
        Modifier
            .size(with(LocalDensity.current) { 1f.toDp() })
            .testTag(PokerScreenTags.Announcer)
            .semantics {
                contentDescription = text
                liveRegion = LiveRegionMode.Polite
            },
    )
}

/** How long the first tutorial step (your cards, the board) shows before the next. */
private const val TUTORIAL_CARDS_MILLIS = 2_400L
