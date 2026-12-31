package org.example.subscriptioncalendar.ui.calendar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hint
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import android.view.HapticFeedbackConstants
import org.example.subscriptioncalendar.core.Renewal
import org.example.subscriptioncalendar.core.RenewalMonth
import org.example.subscriptioncalendar.core.RenewalOccurrence
import org.example.subscriptioncalendar.core.SubscriptionReview
import org.example.subscriptioncalendar.ui.components.CalendarBinding
import org.example.subscriptioncalendar.ui.components.SubscriptionIcon
import org.example.subscriptioncalendar.ui.components.subscriptionTilt
import org.example.subscriptioncalendar.ui.theme.CappedFontScale
import org.example.subscriptioncalendar.ui.theme.CapsuleShape
import org.example.subscriptioncalendar.ui.theme.LocalCalendarColors
import org.example.subscriptioncalendar.ui.theme.LocalReduceMotion
import org.example.subscriptioncalendar.ui.theme.TactileButton
import org.example.subscriptioncalendar.ui.theme.Type
import java.time.DateTimeException
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max

/** The printed sheet: `RoundedRectangle(cornerRadius: 21, style: .continuous)`. */
private val SheetShape = RoundedCornerShape(21.dp)

/** One page turn in flight, with its destination and its direction. */
private class Turn(val destination: RenewalMonth, val forward: Boolean)

/**
 * Draws the modified composable the way a SwiftUI `.overlay` behaves: the
 * content is measured and laid out from the parent's top-start, but it reports
 * a zero size, so the page keeps the size of its printed content while the
 * binding and the page-curl canvas are free to spill around it.
 *
 * @param matchParentWidth when true the content is measured with the parent's
 * incoming width (the binding stretches across the page); when false it is
 * measured unbounded (the curl canvas carries its own explicit size).
 */
internal fun Modifier.overlayPassThrough(matchParentWidth: Boolean): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(
            if (matchParentWidth) Constraints(maxWidth = constraints.maxWidth) else Constraints(),
        )
        layout(0, 0) { placeable.place(0, 0) }
    }

/**
 * Port of `SubscriptionCalendarView`: the paper wall calendar page. The
 * incoming sheet is revealed beneath the old one, and the remaining amount
 * and list are kept until the turned sheet clears the rings.
 *
 * On iOS the page is snapshotted through `ImageRenderer` for the curl; here
 * the page and the binding are recorded into hidden `GraphicsLayer`s and
 * replayed by [SubscriptionPageCurl].
 */
@Composable
fun SubscriptionCalendarView(
    month: RenewalMonth,
    plans: List<Renewal>,
    review: SubscriptionReview,
    highlightedDate: LocalDate?,
    onMonthChange: (LocalDate) -> Unit,
    onDay: (LocalDate) -> Unit,
    onAnchorChanged: (LocalDate, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val view = LocalView.current
    val graphicsContext = LocalGraphicsContext.current

    var pageWidth by remember { mutableStateOf(0.dp) }
    var pageHeight by remember { mutableStateOf(0.dp) }
    var turn by remember { mutableStateOf<Turn?>(null) }
    var queuedMonth by remember { mutableStateOf<LocalDate?>(null) }
    var snapshotMonth by remember { mutableStateOf<RenewalMonth?>(null) }
    var faceReady by remember { mutableStateOf(false) }
    // A fresh peel starts at 0 for every turn; remember(turn) supplies the
    // synchronous reset that Animatable.snapTo (a suspend call) cannot.
    val progress = remember(turn) { Animatable(0f) }

    val faceLayer = remember { graphicsContext.createGraphicsLayer() }
    val ringsLayer = remember { graphicsContext.createGraphicsLayer() }

    /** Creates the turn: picks the snapshot and resets the peel. */
    fun beginTurn(start: LocalDate, current: LocalDate, snapshotBase: RenewalMonth) {
        val destination = RenewalMonth(start, month.today, month.config, plans)
        val forward = start > current
        snapshotMonth = if (forward) snapshotBase else destination
        faceReady = false
        turn = Turn(destination, forward)
    }

    /**
     * Port of `turn(to:)`. A new year outside 1...9999 is ignored
     * (`LocalDate.plusMonths` can overflow and throw).
     */
    fun turnTo(start: LocalDate) {
        if (start.year !in 1..9999) return
        val active = turn
        if (active != null) {
            // Rapid taps change one destination, never queue a long chain of turns.
            queuedMonth = if (start == active.destination.first) null else start
            return
        }
        if (start == month.first) return
        if (reduceMotion || pageWidth == 0.dp) {
            onMonthChange(start)
            return
        }
        beginTurn(start, current = month.first, snapshotBase = month)
    }

    /** Port of `turn(by:)`: turn relative to the queue, the active turn or the page. */
    fun turnBy(offset: Int) {
        val from = queuedMonth ?: turn?.destination?.first ?: month.first
        val next = try {
            from.plusMonths(offset.toLong())
        } catch (error: DateTimeException) {
            null
        } ?: return
        turnTo(next)
    }

    /** Port of `finishTurn()`: resolve any pending turn immediately. */
    fun finishTurn() {
        val target = queuedMonth ?: turn?.destination?.first
        queuedMonth = null
        turn = null
        faceReady = false
        target?.let(onMonthChange)
    }

    DisposableEffect(Unit) {
        onDispose {
            // iOS onDisappear finishes the turn before the snapshot goes away.
            finishTurn()
            graphicsContext.releaseGraphicsLayer(faceLayer)
            graphicsContext.releaseGraphicsLayer(ringsLayer)
        }
    }

    // The incoming sheet is revealed beneath the old one.
    val printed = turn?.takeIf { it.forward }?.destination ?: month

    // Swift fades the printed page in when Reduce Motion is on
    // (.contentTransition(.opacity), .easeInOut(duration: 0.14)). The old page
    // is dropped instead of crossfaded; with Reduce Motion on no turn is in
    // flight and the two pages are near-identical.
    val contentFade = remember { Animatable(1f) }
    LaunchedEffect(printed.first, reduceMotion) {
        if (reduceMotion) {
            contentFade.snapTo(0f)
            contentFade.animateTo(1f, animationSpec = tween(durationMillis = 140, easing = EaseInOut))
        } else {
            contentFade.snapTo(1f)
        }
    }

    // Swift `.sensoryFeedback(.selection, trigger: month.first)`.
    var lastTickMonth by remember { mutableStateOf<LocalDate?>(null) }
    LaunchedEffect(month.first) {
        val previous = lastTickMonth
        if (previous != null && previous != month.first) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        lastTickMonth = month.first
    }

    // Peel the snapshot over the freshly recorded layers once they captured.
    LaunchedEffect(turn) {
        val activeTurn = turn ?: return@LaunchedEffect
        // One frame while the hidden recorders capture the page and the rings.
        withFrameNanos { }
        faceReady = true
        val date = activeTurn.destination.first
        progress.animateTo(1f, animationSpec = tween(durationMillis = 760, easing = LinearEasing))
        if (turn?.destination?.first == date) {
            onMonthChange(date)
            turn = null
            val queued = queuedMonth
            if (queued != null && queued != date) {
                queuedMonth = null
                // Pull the queued turn within the same frame so the static
                // binding never flashes between turns. `month` may not have
                // recomposed yet, so the just-completed destination stands in
                // for the current page (Swift's onChange reads the new month).
                beginTurn(queued, current = date, snapshotBase = activeTurn.destination)
            } else {
                if (queued != null) queuedMonth = null
                faceReady = false
            }
        }
    }

    // Swift `.onChange(of: reduceMotion) { if reduceMotion { finishTurn() } }`.
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) finishTurn()
    }

    Box(
        modifier
            .padding(top = 8.dp)
            .padding(bottom = 8.dp),
    ) {
        Box(
            Modifier
                .onSizeChanged { size ->
                    pageWidth = with(density) { size.width.toDp() }
                    pageHeight = with(density) { size.height.toDp() }
                }
                .pointerInput(month.first) {
                    // Swift attaches DragGesture(minimumDistance: 24) as a
                    // simultaneous gesture: observe the drag without consuming
                    // it, so the surrounding scrollable keeps its drags and
                    // day taps still reach their buttons.
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var translation = Offset.Zero
                        var lifted = false
                        while (!lifted) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                lifted = true
                            } else {
                                translation += change.positionChangeIgnoreConsumed()
                            }
                        }
                        val dx = translation.x
                        val dy = translation.y
                        if (abs(dx) > 45.dp.toPx() && abs(dx) > abs(dy) * 1.5f) {
                            val advance = (dx < 0f) == (layoutDirection == LayoutDirection.Ltr)
                            turnBy(if (advance) 1 else -1)
                        }
                    }
                },
        ) {
            // Swift `.background`: the stack of sheets behind the page, drawn
            // as one group with the 12pt shadow around it. Each sheet is
            // darkened 3.5% and pinched horizontally, like `.brightness(-0.035)`
            // and `.scaleEffect(x: 1 - offset * 0.002)`.
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        shape = SheetShape
                        shadowElevation = 12.dp.toPx()
                    },
            ) {
                val sheetColor = lerp(colors.paper, Color.Black, 0.035f)
                for (sheetOffset in listOf(8, 5, 2)) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .offset(y = sheetOffset.dp)
                            .graphicsLayer {
                                shape = SheetShape
                                scaleX = 1f - sheetOffset * 0.002f
                                shadowElevation = 1.2.dp.toPx()
                            }
                            .background(sheetColor, SheetShape)
                            .border(0.75.dp, colors.edge, SheetShape),
                    )
                }
            }

            // Hidden recorders, composed before the curl overlay so their
            // draw pass fills the layers first. They draw nothing on screen;
            // `GraphicsLayer.record` replaces the layer's content each time.
            val snapshot = snapshotMonth
            if (turn != null && snapshot != null) {
                Box(
                    Modifier
                        .size(pageWidth, pageHeight)
                        .clearAndSetSemantics {}
                        .drawWithContent {
                            if (!faceReady) {
                                val content = this
                                faceLayer.record { content.drawContent() }
                            }
                        },
                ) {
                    MonthPageContent(
                        page = snapshot,
                        review = review,
                        interactive = false,
                        highlightedDate = null,
                        onToday = {},
                        onArrow = {},
                        onDay = {},
                        onAnchorChanged = { _, _ -> },
                    )
                }
                Box(
                    Modifier
                        .size(pageWidth, 21.5.dp)
                        .clearAndSetSemantics {}
                        .drawWithContent {
                            if (!faceReady) {
                                val content = this
                                ringsLayer.record { content.drawContent() }
                            }
                        },
                ) {
                    CalendarBinding()
                }
            }

            // The live printed page.
            Box(Modifier.graphicsLayer { alpha = contentFade.value }) {
                MonthPageContent(
                    page = printed,
                    review = review,
                    interactive = true,
                    highlightedDate = highlightedDate,
                    onToday = { turnTo(month.today) },
                    onArrow = { offset -> turnBy(offset) },
                    onDay = { date -> if (turn == null) onDay(date) },
                    onAnchorChanged = onAnchorChanged,
                )
            }

            // The curl replaces the binding while a turn is in flight.
            val activeTurn = turn
            if (activeTurn != null) {
                SubscriptionPageCurl(
                    pageWidth = pageWidth,
                    pageHeight = pageHeight,
                    paper = colors.paper,
                    face = faceLayer,
                    rings = ringsLayer,
                    faceReady = faceReady,
                    progress = { if (activeTurn.forward) progress.value else 1f - progress.value },
                )
            } else {
                Box(
                    Modifier
                        .overlayPassThrough(matchParentWidth = true)
                        .offset(y = (-8).dp),
                ) {
                    CalendarBinding()
                }
            }
        }
    }
}

/**
 * Port of the private `page(_:)`: one printed month — the title row, the
 * weekday header, and the week grid — on the paper sheet. The page is capped
 * at the `.xLarge` Dynamic Type size (a 1.35 font scale) and prints in ink.
 *
 * When [interactive] is false the page renders for the curl snapshot: cells
 * and buttons are plain visuals, so the recorded copy never intercepts input.
 */
@Composable
private fun MonthPageContent(
    page: RenewalMonth,
    review: SubscriptionReview,
    interactive: Boolean,
    highlightedDate: LocalDate?,
    onToday: () -> Unit,
    onArrow: (Int) -> Unit,
    onDay: (LocalDate) -> Unit,
    onAnchorChanged: (LocalDate, Offset) -> Unit,
) {
    val colors = LocalCalendarColors.current
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, minOf(density.fontScale, CappedFontScale)),
    ) {
        Column(
            Modifier
                .background(colors.paper, SheetShape)
                .border(0.75.dp, colors.edge, SheetShape)
                .padding(bottom = 13.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy((-2).dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 21.dp, end = 5.dp, top = 13.dp),
            ) {
                MonthTitleButton(page = page, interactive = interactive, onToday = onToday)
                Spacer(Modifier.weight(1f).widthIn(min = 5.dp))
                MonthArrowButton(offset = -1, interactive = interactive, onArrow = onArrow)
                MonthArrowButton(offset = 1, interactive = interactive, onArrow = onArrow)
            }

            Row(
                Modifier
                    .padding(start = 16.dp, end = 16.dp)
                    .padding(bottom = 4.dp),
            ) {
                for (column in 0..6) {
                    Box(
                        Modifier.weight(1f).height(22.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            page.dates[column].format(page.config.formatters.weekdayAbbrev),
                            style = Type.regular(12),
                            color = colors.muted,
                            maxLines = 1,
                            modifier = Modifier.clearAndSetSemantics {},
                        )
                    }
                }
            }

            val weeks = page.dates.size / 7
            for (row in 0 until weeks) {
                Row(
                    Modifier
                        .padding(start = 16.dp, end = 16.dp)
                        .offset(y = ((2 - row) * 0.6f).dp)
                        .height(44.dp),
                ) {
                    for (column in 0..6) {
                        val date = page.dates[row * 7 + column]
                        DayCell(
                            date = date,
                            page = page,
                            review = review,
                            interactive = interactive,
                            highlighted = highlightedDate == date,
                            onDay = onDay,
                            onAnchorChanged = onAnchorChanged,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The month-title button: back to the current month. Port of the
 * `monthTitle(_:width:)` pair, chosen the way `ViewThatFits` does — the wide
 * month when the row fits, otherwise the abbreviated month shrunk toward
 * 0.65. AutoShrinkText renders one string in one style, so the same
 * measure-and-scale technique is inlined to keep the semibold month beside
 * the medium year.
 */
@Composable
private fun MonthTitleButton(
    page: RenewalMonth,
    interactive: Boolean,
    onToday: () -> Unit,
) {
    val colors = LocalCalendarColors.current
    Box(
        Modifier
            .heightIn(min = 44.dp)
            .then(
                if (interactive) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) { onToday() }
                } else {
                    Modifier
                },
            )
            .semantics {
                contentDescription =
                    "${page.first.format(page.config.formatters.monthWide)} ${page.first.year}"
                heading()
                hint = "Return to the current month"
            }
            .testTag("subscriptions.month"),
        contentAlignment = Alignment.Center,
    ) {
        val formatters = page.config.formatters
        val monthWide = page.first.format(formatters.monthWide)
        val monthShort = page.first.format(formatters.monthAbbrev)
        val year = page.first.year.toString()
        val monthStyle = Type.semibold(19, -0.3f)
        val yearStyle = Type.medium(19, -0.5f)
        BoxWithConstraints {
            val textMeasurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val gap = with(density) { 6.dp.toPx() }
            val wideWidth = remember(monthWide, year, density) {
                textMeasurer.measure(AnnotatedString(monthWide), monthStyle).size.width +
                    textMeasurer.measure(AnnotatedString(year), yearStyle).size.width + gap
            }
            val shortWidth = remember(monthShort, year, density) {
                textMeasurer.measure(AnnotatedString(monthShort), monthStyle).size.width +
                    textMeasurer.measure(AnnotatedString(year), yearStyle).size.width + gap
            }
            val available = with(density) { maxWidth.toPx() }
            if (wideWidth <= available) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(monthWide, style = monthStyle, maxLines = 1)
                    Text(year, style = yearStyle, color = colors.muted, maxLines = 1)
                }
            } else {
                val scale = max(0.65f, available / shortWidth)
                Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(monthShort, style = monthStyle, maxLines = 1)
                        Text(year, style = yearStyle, color = colors.muted, maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * One `MonthArrowStyle` arrow: a 44pt target with a semibold 15pt chevron
 * that darkens on press while a 32pt menu circle shows behind it. Material
 * icons cannot carry a font weight, so the chevron glyph stands in for the
 * `.semibold` system symbol.
 */
@Composable
private fun MonthArrowButton(
    offset: Int,
    interactive: Boolean,
    onArrow: (Int) -> Unit,
) {
    val colors = LocalCalendarColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Box(
        Modifier
            .size(44.dp)
            .then(
                if (interactive) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                    ) { onArrow(offset) }
                } else {
                    Modifier
                },
            )
            .semantics {
                contentDescription = if (offset < 0) "Previous month" else "Next month"
            }
            .testTag(if (offset < 0) "subscriptions.previous" else "subscriptions.next"),
        contentAlignment = Alignment.Center,
    ) {
        if (pressed) {
            Box(Modifier.size(32.dp).background(colors.menu, CircleShape))
        }
        Icon(
            imageVector = if (offset < 0) Icons.Filled.ChevronLeft else Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = if (pressed) colors.ink else colors.control,
            modifier = Modifier.size(15.dp),
        )
    }
}

/**
 * Port of `day(_:page:)`. Days outside the month print as plain numbers;
 * days with renewals print the sticker, and the cell reports its
 * window-absolute center through [onAnchorChanged] when it hosts more than
 * one renewal. Taps while a turn is in flight are already filtered by the
 * caller, mirroring Swift's `guard turn == nil`.
 */
@Composable
private fun DayCell(
    date: LocalDate,
    page: RenewalMonth,
    review: SubscriptionReview,
    interactive: Boolean,
    highlighted: Boolean,
    onDay: (LocalDate) -> Unit,
    onAnchorChanged: (LocalDate, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    val number = date.dayOfMonth
    val outside = date < page.first || date >= page.end
    val renewals = if (outside) emptyList() else page.grouped[date].orEmpty()
    val today = date == page.today

    val cellSemantics = if (outside) {
        Modifier.clearAndSetSemantics {}
    } else {
        Modifier
            .semantics {
                contentDescription = date.format(page.config.formatters.weekdayMonthDay)
                stateDescription = (
                    if (today) listOf("Today") else emptyList()
                    ) + renewals.map { "${it.renewal.name}, ${Renewal.money(it.renewal.cents)}" }
                hint = if (renewals.isEmpty()) {
                    "Add a subscription on this date"
                } else {
                    "View subscriptions on this date"
                }
            }
            .testTag("subscriptions.day.$number")
    }

    val cellModifier = modifier
        .fillMaxSize()
        .alpha(if (highlighted) 0f else 1f)
        .then(
            if (renewals.size > 1) {
                Modifier.onGloballyPositioned { coordinates ->
                    onAnchorChanged(date, coordinates.boundsInRoot().center)
                }
            } else {
                Modifier
            },
        )
        .then(cellSemantics)

    if (!interactive) {
        Box(cellModifier, contentAlignment = Alignment.Center) {
            DayCellContent(date, page, review, number, renewals, today)
        }
        return
    }
    TactileButton(
        onClick = { onDay(date) },
        modifier = cellModifier,
        pressedScale = 0.94f,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            DayCellContent(date, page, review, number, renewals, today)
        }
    }
}

/** The sticker for a scheduled day, or the plain number for an empty one. */
@Composable
private fun DayCellContent(
    date: LocalDate,
    page: RenewalMonth,
    review: SubscriptionReview,
    number: Int,
    renewals: List<RenewalOccurrence>,
    today: Boolean,
) {
    val colors = LocalCalendarColors.current
    if (renewals.isNotEmpty()) {
        Sticker(
            plan = renewals.first().renewal,
            day = number,
            count = renewals.size,
            earlier = date < page.today,
            today = today,
            review = review,
        )
    } else {
        Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            if (today) {
                Box(Modifier.fillMaxSize().background(colors.ink, CircleShape))
            }
            Text(
                "$number",
                style = Type.medium(15),
                color = if (today) colors.paper else colors.ink,
            )
        }
    }
}

/**
 * Port of `sticker(plan:day:count:earlier:today:)`: the tilted sticker with
 * its "+N" overflow badge and the trailing date chip. The badges are anchored
 * to the untransformed icon frame, the way the Swift overlays attach after
 * `.rotationEffect` and `.offset`. The 9pt badge label is semibold — Compose
 * has no bold 9sp system style to match Swift's `.bold, design: .rounded`.
 */
@Composable
private fun Sticker(
    plan: Renewal,
    day: Int,
    count: Int,
    earlier: Boolean,
    today: Boolean,
    review: SubscriptionReview,
) {
    val colors = LocalCalendarColors.current
    Box {
        Box(
            Modifier
                .offset(x = (-1.5).dp, y = (-2.4).dp)
                .graphicsLayer {
                    rotationZ = subscriptionTilt(plan.name)
                    shadowElevation = 2.5.dp.toPx()
                    shape = RoundedCornerShape(29.dp * 0.3f)
                },
        ) {
            SubscriptionIcon(plan.name, 29.dp, review.icon(plan))
        }
        if (count > 1) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-5).dp, y = (-4).dp),
            ) {
                Box(
                    Modifier
                        .heightIn(min = 13.dp)
                        .background(colors.ink, CapsuleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "+${count - 1}",
                        style = Type.semibold(9),
                        color = colors.paper,
                        modifier = Modifier.padding(horizontal = 3.dp),
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 5.5.dp, y = 5.5.dp)
                .shadow(1.5.dp, RoundedCornerShape(5.dp))
                .background(
                    if (today) colors.ink else colors.paper,
                    RoundedCornerShape(5.dp),
                )
                .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                .padding(horizontal = 2.3.dp),
        ) {
            if (earlier) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = colors.check,
                    modifier = Modifier.size(8.dp),
                )
            }
            Text(
                "$day",
                style = Type.semibold(11),
                color = if (today) colors.paper else colors.ink,
            )
        }
    }
}
