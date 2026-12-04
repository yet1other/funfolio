package ge.yet.game.poker.ui.screen.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.yet.game.poker.engine.RaisePreset
import ge.yet.game.poker.ui.board.PokerColors
import ge.yet.game.poker.ui.common.MoreDots
import ge.yet.game.uikit.components.button.PaperIconButton
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.button.SecondaryWarmSandButton
import ge.yet.game.uikit.theme.AnthropicSerif
import ge.yet.game.uikit.theme.FunfolioShapeTokens
import ge.yet.game.uikit.theme.TabularFigures
import kotlin.math.roundToInt

internal object PokerRowTags {
    const val Note = "poker_note"
    const val Actions = "poker_actions"
    const val Fold = "poker_fold"
    const val Check = "poker_check"
    const val Raise = "poker_raise"
    const val More = "poker_more"
    const val NextHand = "poker_next_hand"
    const val RaisePanel = "poker_raise_panel"
    const val RaiseValue = "poker_raise_value"
    const val Slider = "poker_raise_slider"
    const val PresetPrefix = "poker_preset_"
    const val Confirm = "poker_raise_confirm"
    const val Cancel = "poker_raise_cancel"
}

/** The 44 dp action height (brief "Action row"). */
internal val ActionSize: Dp = 44.dp

/** The note line (24 dp): "Kip raises to 120 · Mo is thinking"; a refused raise in the refused colour. */
@Composable
internal fun NoteLine(text: String, refused: Boolean, colors: PokerColors, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 24.dp)
            .padding(horizontal = 2.dp)
            .testTag(PokerRowTags.Note),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = if (refused) FontWeight.SemiBold else FontWeight.Normal, fontFeatureSettings = TabularFigures),
            color = if (refused) colors.refused else colors.secondaryText,
        )
    }
}

/** What the action row shows. */
@Immutable
internal data class ActionRowModel(
    val enabled: Boolean,
    /** "Check" or "Call 40". */
    val checkLabel: String,
    val check: Boolean,
    /** "Raise" or "Bet". */
    val raiseLabel: String,
    val raiseEnabled: Boolean,
    val foldLabel: String,
)

/**
 * The action row: Fold · Check / Call 40 · Raise (primary), 44 dp buttons, 6 dp apart. Off your
 * turn they stay in place, disabled. The shared buttons keep a 22 dp side padding, so the
 * canvas's 76 : 94 : 56 beside ⋯ would cut "Raise" at W = 300: portrait gives the three the
 * full width (80 : 106 : 90) and ⋯ ends the note row. [stacked] (the 230 dp landscape panel)
 * puts Fold and Call on one row and Raise with [more] (⋯) under them.
 */
@Composable
internal fun ActionRow(
    model: ActionRowModel,
    onFold: () -> Unit,
    onCheck: () -> Unit,
    onRaise: () -> Unit,
    onBounds: (check: Rect, raise: Rect) -> Unit,
    modifier: Modifier = Modifier,
    stacked: Boolean = false,
    more: (@Composable () -> Unit)? = null,
) {
    var checkRect by remember { mutableStateOf(Rect.Zero) }
    val fold = @Composable { m: Modifier ->
        SecondaryWarmSandButton(
            text = model.foldLabel,
            onClick = onFold,
            enabled = model.enabled,
            modifier = m.heightIn(min = ActionSize).testTag(PokerRowTags.Fold),
        )
    }
    val check = @Composable { m: Modifier ->
        SecondaryWarmSandButton(
            text = model.checkLabel,
            onClick = onCheck,
            enabled = model.enabled,
            modifier = m
                .heightIn(min = ActionSize)
                .onGloballyPositioned { checkRect = it.boundsInRoot() }
                .testTag(PokerRowTags.Check),
        )
    }
    val raise = @Composable { m: Modifier ->
        PrimaryTerracottaButton(
            text = model.raiseLabel,
            onClick = onRaise,
            enabled = model.enabled && model.raiseEnabled,
            modifier = m
                .heightIn(min = ActionSize)
                .onGloballyPositioned { onBounds(checkRect, it.boundsInRoot()) }
                .testTag(PokerRowTags.Raise),
        )
    }
    if (stacked) {
        Column(modifier.fillMaxWidth().testTag(PokerRowTags.Actions), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                fold(Modifier.weight(FOLD_WEIGHT))
                check(Modifier.weight(CHECK_WEIGHT))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                raise(Modifier.weight(1f))
                more?.invoke()
            }
        }
    } else {
        Row(
            modifier.fillMaxWidth().heightIn(min = ActionSize).testTag(PokerRowTags.Actions),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            fold(Modifier.weight(FOLD_WEIGHT))
            check(Modifier.weight(CHECK_WEIGHT))
            raise(Modifier.weight(RAISE_WEIGHT))
            more?.invoke()
        }
    }
}

/** "Next hand" in place of the action row, the full width. */
@Composable
internal fun NextHandRow(label: String, onNext: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().heightIn(min = ActionSize).testTag(PokerRowTags.Actions),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrimaryTerracottaButton(
            text = label,
            onClick = onNext,
            modifier = Modifier.weight(1f).heightIn(min = ActionSize).testTag(PokerRowTags.NextHand),
        )
    }
}

/**
 * With the raise panel open: Cancel and the confirm "Raise to 240" (primary). Cancel takes its
 * own width (the canvas's 90 cuts "Cancel" inside the shared button's padding) and the confirm
 * the rest; [stacked] (the landscape panel) puts the confirm under Cancel, each the full width.
 */
@Composable
internal fun RaiseConfirmRow(
    cancelLabel: String,
    confirmLabel: String,
    confirmEnabled: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    stacked: Boolean = false,
) {
    val cancel = @Composable { m: Modifier ->
        SecondaryWarmSandButton(text = cancelLabel, onClick = onCancel, modifier = m.heightIn(min = ActionSize).testTag(PokerRowTags.Cancel))
    }
    val confirm = @Composable { m: Modifier ->
        PrimaryTerracottaButton(
            text = confirmLabel,
            onClick = onConfirm,
            enabled = confirmEnabled,
            modifier = m.heightIn(min = ActionSize).testTag(PokerRowTags.Confirm),
        )
    }
    if (stacked) {
        Column(modifier.fillMaxWidth().testTag(PokerRowTags.Actions), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            cancel(Modifier.fillMaxWidth())
            confirm(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier.fillMaxWidth().heightIn(min = ActionSize).testTag(PokerRowTags.Actions),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            cancel(Modifier)
            confirm(Modifier.weight(1f))
        }
    }
}

/** One item of the ⋯ menu; [checked] non-null makes it a toggle. */
@Immutable
internal data class MoreItem(val label: String, val checked: Boolean?, val stateText: String?, val onClick: () -> Unit)

/** ⋯ (44 × 44, the shared [PaperIconButton]) and its menu. */
@Composable
internal fun MoreButton(description: String, items: List<MoreItem>, colors: PokerColors, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        PaperIconButton(
            icon = MoreDots,
            contentDescription = description,
            onClick = { open = true },
            modifier = Modifier.size(ActionSize).testTag(PokerRowTags.More),
        )
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = if (colors.isDark) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(FunfolioShapeTokens.md),
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label, style = TextStyle(fontSize = 15.sp)) },
                    trailingIcon = if (item.checked != null) {
                        { Tick(item.checked, colors) }
                    } else {
                        null
                    },
                    modifier = Modifier.semantics { item.stateText?.let { stateDescription = it } },
                    onClick = {
                        open = false
                        item.onClick()
                    },
                )
            }
        }
    }
}

@Composable
private fun Tick(checked: Boolean, colors: PokerColors) {
    Canvas(Modifier.size(20.dp)) {
        val u = size.width / 20f
        drawRoundRect(colors.secondaryText, Offset(2f * u, 2f * u), Size(16f * u, 16f * u), CornerRadius(4f * u), style = Stroke(1.5f * u))
        if (checked) {
            drawRoundRect(colors.mark, Offset(2f * u, 2f * u), Size(16f * u, 16f * u), CornerRadius(4f * u))
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(6f * u, 10.5f * u)
                lineTo(9f * u, 13.5f * u)
                lineTo(14.5f * u, 7f * u)
            }
            drawPath(path, colors.chipSelectedInk, style = Stroke(2f * u, cap = StrokeCap.Round))
        }
    }
}

/** The raise panel's words and values. */
@Immutable
internal data class RaisePanelModel(
    val title: String,
    val value: Int,
    /** "of 2 140". */
    val ofText: String,
    val min: Int,
    val max: Int,
    val steps: List<Int>,
    /** Each preset's label and value (Min, ½ pot, Pot, All-in). */
    val presets: List<Triple<RaisePreset, String, Int>>,
    /** "Raise to 240, 240 of 2 000". */
    val sliderDescription: String,
    val addLabel: String,
    val subtractLabel: String,
    val refused: Boolean,
    val bigBlind: Int,
)

/**
 * The raise panel (130 dp: the canvas's 120 plus room for 44 dp presets; sheet colour, lg corners): "Raise to" and the value (serif 24 sp,
 * tabular; it takes typing), "of 2 140", the slider (a 4 dp track, a 24 dp thumb with a 2 dp
 * Ivory ring, a full-width 36 dp touch band; steps of 20 that snap to the presets) and the four 44 dp preset
 * pills. A refused value shakes 3 dp twice ([shake]) and shows the refused colour once ([flash]).
 */
@Composable
internal fun RaisePanel(
    model: RaisePanelModel,
    colors: PokerColors,
    shake: Float,
    flash: Boolean,
    onValue: (value: Int, snap: Boolean) -> Unit,
    onPreset: (RaisePreset) -> Unit,
    onDone: () -> Unit,
    onSliderBounds: (Rect) -> Unit,
    onPresetBounds: (RaisePreset, Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(FunfolioShapeTokens.lg)
    val outline = colors.panelOutline
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.panel, shape)
            .then(if (outline != null) Modifier.border(1.dp, outline, shape) else Modifier)
            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 2.dp)
            .testTag(PokerRowTags.RaisePanel),
    ) {
        Text(model.title, style = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold), color = colors.secondaryText)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RaiseValueField(model, colors, shake, flash || model.refused, onValue, onDone, Modifier.weight(1f))
            Text(
                model.ofText,
                style = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontFeatureSettings = TabularFigures),
                color = colors.secondaryText,
                textAlign = TextAlign.End,
            )
        }
        // The canvas rhythm: title, the value (track centre at +64), the slider, the presets.
        RaiseSlider(model, colors, onValue, Modifier.fillMaxWidth().onGloballyPositioned { onSliderBounds(it.boundsInRoot()) })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            model.presets.forEach { (preset, label, value) ->
                val selected = !model.refused && value == model.value
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = PRESET_TOUCH_DP.dp)
                        .onGloballyPositioned { onPresetBounds(preset, it.boundsInRoot()) }
                        .clickable(role = Role.Button, onClickLabel = label) { onPreset(preset) }
                        .semantics { this.selected = selected }
                        .testTag(PokerRowTags.PresetPrefix + preset.name),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 36.dp)
                            .background(if (selected) colors.chipSelected else colors.button, RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = TextStyle(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold),
                            color = if (selected) colors.chipSelectedInk else colors.text,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

/** The value, typed or set: serif 24 sp; a refused value is outlined in the refused colour. */
@Composable
private fun RaiseValueField(
    model: RaisePanelModel,
    colors: PokerColors,
    shake: Float,
    refused: Boolean,
    onValue: (Int, Boolean) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier,
) {
    var text by remember(model.value) { mutableStateOf(model.value.toString()) }
    val color = if (refused) colors.refused else colors.text
    Box(modifier.heightIn(min = 28.dp), contentAlignment = Alignment.CenterStart) {
        BasicTextField(
            value = text,
            onValueChange = { typed ->
                val digits = typed.filter(Char::isDigit).take(7)
                text = digits
                digits.toIntOrNull()?.let { onValue(it, false) }
            },
            singleLine = true,
            textStyle = TextStyle(fontFamily = AnthropicSerif, fontSize = 24.sp, lineHeight = 28.sp, color = color, fontFeatureSettings = TabularFigures),
            cursorBrush = SolidColor(colors.mark),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier
                .offset(x = shake.dp)
                // As wide as the digits (serif 24 sp, about 15 dp each), at least 60 as on the canvas.
                .width((text.length * 15 + 8).coerceAtLeast(60).dp)
                .then(if (refused) Modifier.border(2.dp, colors.refused, RoundedCornerShape(6.dp)) else Modifier)
                .padding(horizontal = 2.dp)
                .semantics { contentDescription = model.title }
                .testTag(PokerRowTags.RaiseValue),
        )
    }
}

/**
 * The raise slider (no shared slider exists: a gap reported with stage 4): a 4 dp track, the
 * active part and the 24 dp thumb with its 2 dp ring, a 36 dp band to touch across the full width. A drag or a tap
 * sets the value and the store snaps it to the nearest stop. Read aloud "Raise to 240, 240 of
 * 2 000"; the accessibility actions add or subtract one big blind.
 */
@Composable
private fun RaiseSlider(model: RaisePanelModel, colors: PokerColors, onValue: (Int, Boolean) -> Unit, modifier: Modifier) {
    val current by rememberUpdatedState(model)
    val send by rememberUpdatedState(onValue)
    val range = (model.max - model.min).coerceAtLeast(1)
    val fraction = ((model.value - model.min).toFloat() / range).coerceIn(0f, 1f)
    fun valueAt(x: Float, width: Float, inset: Float): Int {
        val m = current
        val f = ((x - inset) / (width - 2 * inset)).coerceIn(0f, 1f)
        return (m.min + f * (m.max - m.min)).roundToInt()
    }
    Canvas(
        modifier
            .height(SLIDER_DP.dp)
            .testTag(PokerRowTags.Slider)
            .pointerInput(Unit) {
                detectTapGestures { send(valueAt(it.x, size.width.toFloat(), 12.dp.toPx()), true) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    send(valueAt(change.position.x, size.width.toFloat(), 12.dp.toPx()), true)
                }
            }
            .clearAndSetSemantics {
                contentDescription = model.sliderDescription
                progressBarRangeInfo = ProgressBarRangeInfo(model.value.toFloat(), model.min.toFloat()..model.max.toFloat(), 0)
                setProgress { target ->
                    send(target.roundToInt().coerceIn(current.min, current.max), true)
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction(model.addLabel) {
                        send((current.value + current.bigBlind).coerceAtMost(current.max), true)
                        true
                    },
                    CustomAccessibilityAction(model.subtractLabel) {
                        send((current.value - current.bigBlind).coerceAtLeast(current.min), true)
                        true
                    },
                )
            },
    ) {
        val inset = 12.dp.toPx()
        val track = 4.dp.toPx()
        val y = size.height / 2f
        val width = size.width - 2 * inset
        drawRoundRect(colors.track, Offset(inset, y - track / 2f), Size(width, track), CornerRadius(track / 2f))
        drawRoundRect(colors.thumb, Offset(inset, y - track / 2f), Size(width * fraction, track), CornerRadius(track / 2f))
        val thumb = Offset(inset + width * fraction, y)
        drawCircle(colors.thumbRing, radius = 12.dp.toPx(), center = thumb)
        drawCircle(colors.thumb, radius = 10.dp.toPx(), center = thumb)
    }
}

private const val FOLD_WEIGHT = 80f
private const val CHECK_WEIGHT = 106f
private const val RAISE_WEIGHT = 90f
/**
 * The slider's band: the track and its 24 dp thumb, touched anywhere across the full width.
 * 36 dp, not the brief's 48, so the panel (130 dp) and the confirm row fit a 568 dp phone.
 */
private const val SLIDER_DP = 36f

/** A preset pill is 36 dp to see and 44 dp to touch. */
private const val PRESET_TOUCH_DP = 44f
