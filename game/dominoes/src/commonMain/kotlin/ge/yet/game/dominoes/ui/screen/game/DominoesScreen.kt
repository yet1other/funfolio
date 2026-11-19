package ge.yet.game.dominoes.ui.screen.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.dominoes.component.game.DominoesComponent
import ge.yet.game.dominoes.component.game.DominoesVisualEvent
import ge.yet.game.dominoes.component.game.store.DominoesStore
import ge.yet.game.dominoes.component.game.store.DominoesStore.Intent
import ge.yet.game.dominoes.component.game.store.DominoesStore.Note
import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.RoundEndKind
import ge.yet.game.dominoes.domain.model.SeatPosition
import ge.yet.game.dominoes.generated.resources.MR
import ge.yet.game.dominoes.generated.resources.dominoes_announce_draws
import ge.yet.game.dominoes.generated.resources.dominoes_announce_you_draw
import ge.yet.game.dominoes.generated.resources.dominoes_boneyard_node
import ge.yet.game.dominoes.generated.resources.dominoes_draw
import ge.yet.game.dominoes.generated.resources.dominoes_hand_not_playable
import ge.yet.game.dominoes.generated.resources.dominoes_hand_playable_both
import ge.yet.game.dominoes.generated.resources.dominoes_hand_playable_lead
import ge.yet.game.dominoes.generated.resources.dominoes_hand_playable_left
import ge.yet.game.dominoes.generated.resources.dominoes_hand_playable_right
import ge.yet.game.dominoes.generated.resources.dominoes_new_match
import ge.yet.game.dominoes.generated.resources.dominoes_next_round
import ge.yet.game.dominoes.generated.resources.dominoes_note_no_match_draw
import ge.yet.game.dominoes.generated.resources.dominoes_note_no_match_pass
import ge.yet.game.dominoes.generated.resources.dominoes_note_passes
import ge.yet.game.dominoes.generated.resources.dominoes_note_thinking
import ge.yet.game.dominoes.generated.resources.dominoes_note_you_pass
import ge.yet.game.dominoes.generated.resources.dominoes_note_your_turn
import ge.yet.game.dominoes.generated.resources.dominoes_pass
import ge.yet.game.dominoes.generated.resources.dominoes_points
import ge.yet.game.dominoes.generated.resources.dominoes_popup_blocked
import ge.yet.game.dominoes.generated.resources.dominoes_popup_domino
import ge.yet.game.dominoes.generated.resources.dominoes_popup_match
import ge.yet.game.dominoes.generated.resources.dominoes_popup_points
import ge.yet.game.dominoes.generated.resources.dominoes_rail_node
import ge.yet.game.dominoes.generated.resources.dominoes_rules
import ge.yet.game.dominoes.generated.resources.dominoes_saved_match_unreadable
import ge.yet.game.dominoes.generated.resources.dominoes_score_entry
import ge.yet.game.dominoes.generated.resources.dominoes_seat_node
import ge.yet.game.dominoes.generated.resources.dominoes_seat_you_lower
import ge.yet.game.dominoes.generated.resources.dominoes_state_passes
import ge.yet.game.dominoes.generated.resources.dominoes_state_selected
import ge.yet.game.dominoes.generated.resources.dominoes_state_thinking
import ge.yet.game.dominoes.generated.resources.dominoes_state_to_act
import ge.yet.game.dominoes.generated.resources.dominoes_tiles
import ge.yet.game.dominoes.ui.common.playText
import ge.yet.game.dominoes.ui.common.seatName
import ge.yet.game.dominoes.ui.table.DominoesLineLayout
import ge.yet.game.dominoes.ui.table.DominoesMat
import ge.yet.game.dominoes.ui.table.DominoesTableEffects
import ge.yet.game.dominoes.ui.table.DominoesTableSemantics
import ge.yet.game.dominoes.ui.table.DominoesTallyRail
import ge.yet.game.dominoes.ui.table.EffectLabels
import ge.yet.game.dominoes.ui.table.MatModel
import ge.yet.game.dominoes.ui.table.PlayAnnouncer
import ge.yet.game.dominoes.ui.table.RAIL_HEIGHT_DP
import ge.yet.game.dominoes.ui.table.TableAnchors
import ge.yet.game.dominoes.ui.table.TableMotion
import ge.yet.game.dominoes.ui.table.rememberDominoesColors
import ge.yet.game.dominoes.ui.table.rememberFreshEvent
import ge.yet.game.dominoes.ui.tutorial.DominoesTutorialOverlay
import ge.yet.game.dominoes.ui.tutorial.tutorialStep
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.motion.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.sin

internal object DominoesScreenTags {
    const val Mat = "dominoes_mat"
    const val OpponentRow = "dominoes_opponent_row"
    const val Rail = "dominoes_rail"
    const val Note = "dominoes_note"
    const val Hand = "dominoes_hand"
    const val Actions = "dominoes_actions"
    const val Primary = "dominoes_primary"
    const val Boneyard = "dominoes_boneyard"
    const val More = "dominoes_more"
}

@Composable
internal fun DominoesScreen(
    component: DominoesComponent,
    modifier: Modifier = Modifier,
    chromeVisible: Boolean = true,
    interactive: Boolean = true,
) {
    val state by component.model.subscribeAsState()
    DominoesScreen(
        state = state,
        onIntent = if (interactive) component::accept else { intent -> if (intent is Intent.EventPlayed) component.accept(intent) },
        modifier = modifier,
        chromeVisible = chromeVisible,
    )
}

/**
 * The playing screen: one full-screen table. [chromeVisible] false keeps the
 * mat where it is and fades the rows out, for the table under a result panel.
 */
@Composable
internal fun DominoesScreen(
    state: DominoesStore.State,
    onIntent: (Intent) -> Unit,
    modifier: Modifier = Modifier,
    chromeVisible: Boolean = true,
) {
    val record = state.record
    if (state.loading || record == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val colors = rememberDominoesColors()
    val reduced = rememberReducedMotion()
    val density = LocalDensity.current.density
    val round = record.round
    val match = record.match

    // Each one-shot event plays once; a recreated screen shows the settled table.
    val fresh = rememberFreshEvent(state.event, state.playedEventId)
    LaunchedEffect(fresh?.id) { fresh?.let { onIntent(Intent.EventPlayed(it.id)) } }

    val chromeAlpha by animateFloatAsState(if (chromeVisible) 1f else 0f, label = "dominoesChrome")
    val chrome = Modifier
        .graphicsLayer { alpha = chromeAlpha }
        .then(if (chromeVisible) Modifier else Modifier.clearAndSetSemantics { })

    val anchors = remember { TableAnchors() }
    val motion = remember { TableMotion() }
    val punch = remember { Animatable(1f) }
    var root by remember { mutableStateOf(Offset.Zero) }
    var confirmingNewMatch by rememberSaveable { mutableStateOf(false) }
    var rulesOpen by rememberSaveable { mutableStateOf(false) }

    // The tutorial runs on the first match and ends on the real actions (a play, then a draw), or with the match.
    var drewOnce by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(fresh?.id) { if (fresh is DominoesVisualEvent.Drew && fresh.seat == DominoesRecord.HUMAN) drewOnce = true }
    val playedOnce = round.number > 1 || round.line.placements.any { it.seat == DominoesRecord.HUMAN }
    LaunchedEffect(state.tutorialSeen, state.preview, match.isOver, drewOnce, playedOnce) {
        if (!state.tutorialSeen && !state.preview && (match.isOver || (drewOnce && playedOnce))) onIntent(Intent.CompleteTutorial)
    }
    val tutorial = if (chromeVisible) tutorialStep(state) else null

    // While the round-end sequence plays, the rail and plates hold the old score until "Round points".
    val result = round.result
    val holding = result != null && state.roundEnding && result.winner != null && result.points > 0 &&
        state.event !is DominoesVisualEvent.RoundPoints && state.event !is DominoesVisualEvent.MatchWon
    val scores = match.scores.mapIndexed { seat, score -> if (holding && seat == result.winner) score - result.points else score }

    val names = (0 until round.playerCount).map { stringResource(seatName(it)) }
    val railText = stringResource(
        MR.strings.dominoes_rail_node,
        scores.mapIndexed { seat, score ->
            stringResource(MR.strings.dominoes_score_entry, if (seat == DominoesRecord.HUMAN) stringResource(MR.strings.dominoes_seat_you_lower) else names[seat], score)
        }.joinToString(", "),
        match.target,
    )
    val positions = SeatPosition.of(round.playerCount)
    val blockedFaceUp = result?.kind == RoundEndKind.BLOCK
    val plates = (1 until round.playerCount).map { seat ->
        val slot = when (positions[seat]) {
            SeatPosition.LEFT -> 0
            SeatPosition.TOP -> 1
            else -> 2
        }
        val thinking = state.thinking?.takeIf { it.seat == seat }
        val passing = state.passSeat == seat
        val acting = !round.isOver && round.toAct == seat
        val tiles = round.hands[seat].size
        val status = when {
            thinking != null -> stringResource(MR.strings.dominoes_state_thinking)
            passing -> stringResource(MR.strings.dominoes_state_passes)
            acting -> stringResource(MR.strings.dominoes_state_to_act)
            else -> null
        }
        var description = stringResource(
            MR.strings.dominoes_seat_node,
            names[seat],
            pluralStringResource(MR.plurals.dominoes_tiles, tiles, tiles),
            pluralStringResource(MR.plurals.dominoes_points, scores[seat], scores[seat]),
        )
        if (status != null) description = "$description, $status"
        slot to SeatPlateModel(
            seat = seat,
            name = names[seat],
            score = scores[seat],
            tiles = tiles,
            faceUp = if (blockedFaceUp) round.hands[seat] else null,
            acting = acting,
            thinking = thinking,
            passing = passing,
            description = description,
        )
    }

    val note = state.note
    var noteEmphasis = false
    val noteText = when {
        state.corruptSave && note == null -> stringResource(MR.strings.dominoes_saved_match_unreadable)
        note is Note.Passes -> if (note.seat == DominoesRecord.HUMAN) stringResource(MR.strings.dominoes_note_you_pass) else stringResource(MR.strings.dominoes_note_passes, names[note.seat])
        note is Note.Thinking -> stringResource(MR.strings.dominoes_note_thinking, names[note.seat])
        note == Note.NoMatchDraw -> stringResource(MR.strings.dominoes_note_no_match_draw).also { noteEmphasis = true }
        note == Note.NoMatchPass -> stringResource(MR.strings.dominoes_note_no_match_pass).also { noteEmphasis = true }
        note == Note.YourTurn -> {
            val last = round.line.last
            if (state.selected == null && last != null && last.seat != DominoesRecord.HUMAN) playText(last) else stringResource(MR.strings.dominoes_note_your_turn)
        }
        else -> round.line.last?.let { playText(it) } ?: ""
    }
    val announcement = when {
        fresh is DominoesVisualEvent.Drew && fresh.seat == DominoesRecord.HUMAN -> stringResource(MR.strings.dominoes_announce_you_draw)
        fresh is DominoesVisualEvent.Drew -> stringResource(MR.strings.dominoes_announce_draws, names[fresh.seat])
        note is Note.Passes -> noteText
        else -> round.line.last?.let { playText(it) }
    }

    val selected = state.selected
    val handTiles = round.hands[DominoesRecord.HUMAN].map { tile ->
        val ends = state.legalPlays.filter { it.tile == tile }.map { it.end }
        val base = when {
            ends.isEmpty() -> MR.strings.dominoes_hand_not_playable
            round.line.isEmpty -> MR.strings.dominoes_hand_playable_lead
            ends.size == 2 -> MR.strings.dominoes_hand_playable_both
            ends.single() == LineEnd.LEFT -> MR.strings.dominoes_hand_playable_left
            else -> MR.strings.dominoes_hand_playable_right
        }
        var text = stringResource(base, tile.high, tile.low)
        if (tile == selected) text = "$text, ${stringResource(MR.strings.dominoes_state_selected)}"
        HandTileModel(tile, ends.isNotEmpty(), tile == selected, text)
    }

    val primary = when {
        state.reviewing && round.isOver && !match.isOver -> Triple(stringResource(MR.strings.dominoes_next_round), true, Intent.NextRound)
        match.isOver -> Triple(stringResource(MR.strings.dominoes_new_match), true, Intent.OpenNewMatch)
        state.canDraw -> Triple(stringResource(MR.strings.dominoes_draw), true, Intent.Draw)
        state.canPass -> Triple(stringResource(MR.strings.dominoes_pass), true, Intent.Pass)
        round.boneyard.isNotEmpty() -> Triple(stringResource(MR.strings.dominoes_draw), false, Intent.Draw)
        else -> Triple(stringResource(MR.strings.dominoes_pass), false, Intent.Pass)
    }
    val inMatch = !match.isOver && !state.preview
    val menu = listOf(
        stringResource(MR.strings.dominoes_new_match) to { if (inMatch) confirmingNewMatch = true else onIntent(Intent.OpenNewMatch) },
        stringResource(MR.strings.dominoes_rules) to { rulesOpen = true },
    )
    val labels = EffectLabels(
        domino = stringResource(MR.strings.dominoes_popup_domino),
        blocked = stringResource(MR.strings.dominoes_popup_blocked),
        match = stringResource(MR.strings.dominoes_popup_match),
        points = stringResource(MR.strings.dominoes_popup_points, (fresh as? DominoesVisualEvent.RoundPoints)?.points ?: 0),
    )
    val boneyardText = pluralStringResource(MR.plurals.dominoes_boneyard_node, round.boneyard.size, round.boneyard.size)

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(colors.page)
            .onGloballyPositioned { root = it.boundsInRoot().topLeft },
    ) {
        val landscape = maxWidth > maxHeight
        // In landscape the hand gets the panel's width and the height the other panel rows leave.
        val handGeometry = if (landscape) {
            HandGeometry.of(
                handTiles.size,
                widthDp = minOf(PANEL_DP, maxWidth.value - 2 * SIDE_DP),
                landscape = true,
                heightDp = maxHeight.value - LANDSCAPE_PANEL_CHROME_DP,
            )
        } else {
            HandGeometry.of(handTiles.size, maxWidth.value - 2 * SIDE_DP, landscape = false)
        }

        val platesRow = @Composable { m: Modifier ->
            OpponentRow(plates, colors, anchors, fresh, reduced, m.testTag(DominoesScreenTags.OpponentRow))
        }
        val rail = @Composable { m: Modifier ->
            DominoesTallyRail(
                scores = scores,
                target = match.target,
                colors = colors,
                event = fresh,
                reducedMotion = reduced,
                description = railText,
                modifier = m
                    .onGloballyPositioned { anchors.rail = it.boundsInRoot().translate(-root) }
                    .testTag(DominoesScreenTags.Rail),
            )
        }
        val noteLine = @Composable { m: Modifier ->
            NoteLine(noteText, noteEmphasis, state.corruptSave && note == null, colors, m.testTag(DominoesScreenTags.Note))
        }
        val hand = @Composable { m: Modifier ->
            HandRow(
                tiles = handTiles,
                geometry = handGeometry,
                colors = colors,
                interactive = state.interactive && chromeVisible,
                anchors = anchors,
                motion = motion,
                rootOrigin = { root },
                event = fresh,
                reducedMotion = reduced,
                onSelect = { onIntent(Intent.SelectTile(it)) },
                onDrop = { tile, at ->
                    val layout = anchors.layout ?: return@HandRow
                    val point = (at - anchors.mat.topLeft) / density
                    val ends = if (round.line.isEmpty) state.legalPlays.filter { it.tile == tile }.map { it.end } else LineEnd.entries
                    layout.endAt(point, tile, ends)?.let { onIntent(Intent.Drop(tile, it)) }
                },
                modifier = m
                    .onGloballyPositioned { anchors.hand = it.boundsInRoot().translate(-root) }
                    .testTag(DominoesScreenTags.Hand),
            )
        }
        val actions = @Composable { m: Modifier ->
            ActionRow(
                boneyard = round.boneyard.size,
                boneyardDescription = boneyardText,
                canDraw = state.canDraw && chromeVisible,
                primaryLabel = primary.first,
                primaryEnabled = primary.second,
                onPrimary = { onIntent(primary.third) },
                onDraw = { onIntent(Intent.Draw) },
                menu = menu,
                colors = colors,
                anchors = anchors,
                rootOrigin = { root },
                modifier = m.testTag(DominoesScreenTags.Actions),
            )
        }
        val matModel = @Composable {
            MatArea(state, record, colors, anchors, motion, { root }, fresh, reduced, punch, chromeVisible, onIntent)
        }

        if (!landscape) {
            DominoesPortraitLayout(
                plates = { platesRow(chrome.semantics { traversalIndex = 1f }) },
                rail = { rail(chrome.semantics { traversalIndex = 2f }) },
                mat = matModel,
                note = { noteLine(chrome.semantics { traversalIndex = 4f }) },
                hand = { hand(chrome.semantics { traversalIndex = 5f }) },
                actions = { actions(chrome.semantics { traversalIndex = 6f }) },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            DominoesLandscapeLayout(
                mat = matModel,
                panel = {
                    Column(chrome.verticalScroll(rememberScrollState()).padding(top = 2.dp)) {
                        platesRow(Modifier)
                        rail(Modifier.padding(top = 2.dp).fillMaxWidth().height(RAIL_HEIGHT_DP.dp))
                        noteLine(Modifier)
                        hand(Modifier)
                        actions(Modifier)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        DominoesTableEffects(
            event = fresh,
            record = record,
            anchors = anchors,
            motion = motion,
            colors = colors,
            labels = labels,
            reducedMotion = reduced,
            punch = punch,
            modifier = Modifier.fillMaxSize(),
        )
        if (chromeVisible) PlayAnnouncer(announcement)
        if (tutorial != null) {
            DominoesTutorialOverlay(step = tutorial, state = state, anchors = anchors, onSkip = { onIntent(Intent.CompleteTutorial) })
        }
    }

    if (state.sheetOpen && chromeVisible) {
        NewMatchSheet(
            draft = state.draft,
            colors = colors,
            onDraft = { onIntent(Intent.EditDraft(it)) },
            onDeal = { onIntent(Intent.NewMatch) },
            // On the first open there is no match to return to: putting the sheet away deals the drafted one.
            onDismiss = { onIntent(if (state.preview) Intent.NewMatch else Intent.DismissNewMatch) },
        )
    }
    if (rulesOpen && chromeVisible) RulesSheet(colors, onDismiss = { rulesOpen = false })
    if (confirmingNewMatch && chromeVisible && inMatch) {
        NewMatchDialog(
            onConfirm = {
                confirmingNewMatch = false
                onIntent(Intent.OpenNewMatch)
            },
            onDismiss = { confirmingNewMatch = false },
        )
    }
}

/**
 * The mat with its line of play, laid out for the size the rows leave it. The
 * XL punch shakes this layer only, one damped 6 dp shake.
 */
@Composable
private fun MatArea(
    state: DominoesStore.State,
    record: DominoesRecord,
    colors: ge.yet.game.dominoes.ui.table.DominoesColors,
    anchors: TableAnchors,
    motion: TableMotion,
    root: () -> Offset,
    fresh: DominoesVisualEvent?,
    reduced: Boolean,
    punch: Animatable<Float, *>,
    chromeVisible: Boolean,
    onIntent: (Intent) -> Unit,
) {
    val density = LocalDensity.current.density
    val punchPx = PopupTier.XL.punch.value * density
    BoxWithConstraints(
        Modifier
            .onGloballyPositioned { anchors.mat = it.boundsInRoot().translate(-root()) }
            .graphicsLayer {
                val t = punch.value
                if (t < 1f) translationX = sin(t * 3f * PI.toFloat()) * punchPx * (1f - t)
            }
            .semantics { traversalIndex = 3f }
            .testTag(DominoesScreenTags.Mat),
    ) {
        val line = record.round.line
        val width = maxWidth.value
        val height = maxHeight.value
        val layout = remember(line, width, height) { DominoesLineLayout.layout(line, width, height) }
        SideEffect { anchors.layout = layout }
        val model = MatModel(
            line = line,
            layout = layout,
            selected = state.selected,
            legalEnds = state.legalEnds,
            interactive = state.interactive && chromeVisible,
            plays = state.legalPlays,
        )
        DominoesMat(
            model = model,
            colors = colors,
            motion = motion,
            matOriginInScreen = { anchors.mat.topLeft },
            event = fresh,
            reducedMotion = reduced,
            onPlayOn = { onIntent(Intent.PlayOn(it)) },
            onClear = { onIntent(Intent.ClearSelection) },
            modifier = Modifier.fillMaxSize(),
        )
        if (chromeVisible) DominoesTableSemantics(model) { onIntent(Intent.PlayOn(it)) }
    }
}
