package org.example.subscriptioncalendar.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.materialglass.glass.GlassConfig
import com.materialglass.glass.GlassEffect
import com.materialglass.glass.glass
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.delay
import org.example.subscriptioncalendar.core.BillingDay
import org.example.subscriptioncalendar.core.CalendarConfig
import org.example.subscriptioncalendar.core.Renewal
import org.example.subscriptioncalendar.core.RenewalCadence
import org.example.subscriptioncalendar.core.SubscriptionCategory
import org.example.subscriptioncalendar.core.SubscriptionMerchant
import org.example.subscriptioncalendar.core.SubscriptionReview
import org.example.subscriptioncalendar.core.savedIcon
import org.example.subscriptioncalendar.data.RenewalStore
import org.example.subscriptioncalendar.ui.components.SheetBar
import org.example.subscriptioncalendar.ui.components.SubscriptionIcon
import org.example.subscriptioncalendar.ui.components.calendarSurface
import org.example.subscriptioncalendar.ui.theme.LocalCalendarColors
import org.example.subscriptioncalendar.ui.theme.TactileButton
import org.example.subscriptioncalendar.ui.theme.Type

/**
 * The Liquid Glass profile of the editor's soft scroll edges, standing in for
 * iOS 26's `scrollEdgeEffectStyle(.soft)` on the form's scroll view.
 */
private val SoftEdge = GlassConfig(
    bevelWidth = 4.dp,
    extrusion = 1.dp,
    strength = 10f,
    aberration = 4f,
    blurRadius = 3.dp,
)

/**
 * Port of `SubscriptionCategory.symbol`: the Material equivalent of the SF
 * symbol each category shows in the icon menu. `unknown` maps to the
 * `textformat` fallback used on iOS.
 */
private val SubscriptionCategory.symbol: ImageVector
    get() = when (this) {
        SubscriptionCategory.MUSIC -> Icons.Filled.MusicNote
        SubscriptionCategory.VIDEO -> Icons.Filled.SmartDisplay
        SubscriptionCategory.GAMING -> Icons.Filled.SportsEsports
        SubscriptionCategory.READING -> Icons.AutoMirrored.Filled.MenuBook
        SubscriptionCategory.FITNESS -> Icons.Filled.FitnessCenter
        SubscriptionCategory.CLOUD_STORAGE -> Icons.Filled.Cloud
        SubscriptionCategory.SOFTWARE -> Icons.Filled.Apps
        SubscriptionCategory.WELLNESS -> Icons.Filled.Eco
        SubscriptionCategory.LEARNING -> Icons.Filled.School
        SubscriptionCategory.NEWS -> Icons.Filled.Newspaper
        SubscriptionCategory.DELIVERY -> Icons.Filled.LocalShipping
        SubscriptionCategory.INTERNET -> Icons.Filled.Wifi
        SubscriptionCategory.TRAVEL -> Icons.Filled.Flight
        SubscriptionCategory.MEMBERSHIP -> Icons.Filled.People
        SubscriptionCategory.HOME -> Icons.Filled.Home
        SubscriptionCategory.UNKNOWN -> Icons.Filled.TextFields
    }

/** Keeps the chosen renewal day across process death as its epoch day. */
private val LocalDateSaver = Saver<LocalDate, Long>(
    save = { it.toEpochDay() },
    restore = { LocalDate.ofEpochDay(it) },
)

/**
 * The add/edit form. Port of `SubscriptionEditor` in RenewalEditor.swift: the
 * identity card, the schedule card and the destructive action on a canvas
 * that scrolls under the bar with soft glass edges. The icon preview follows
 * the typed name after a pause, saving mutates the store before the sheet
 * finishes dismissing, and the keyboard gets a Done accessory bar.
 *
 * @param pushed True when the day sheet pushed this editor; the leading slot
 *   then shows a back arrow calling [onBack] (which pops the day sheet's
 *   stack) instead of the root sheet's Cancel button.
 * @param onFinished Called with the saved start date when the underlying
 *   month should be focused, or null when the presentation should simply
 *   close.
 * @param onBack Pops the push stack; only meaningful with `pushed`.
 */
@Composable
fun SubscriptionEditor(
    plan: Renewal,
    store: RenewalStore,
    config: CalendarConfig,
    review: SubscriptionReview,
    pushed: Boolean,
    onFinished: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val colors = LocalCalendarColors.current
    // Swift stacks the form above `.large` (the default) dynamic size.
    val stacked = LocalDensity.current.fontScale > 1f

    // Saving updates the store before the sheet finishes dismissing. Keep the
    // original title and actions for this presentation (captured at entry).
    val editing = remember(plan.id) { store.plans.any { it.id == plan.id } }
    var name by rememberSaveable(plan.id) { mutableStateOf(plan.name) }
    var iconName by remember(plan.id) { mutableStateOf(plan.name) }
    var iconChoice by remember(plan.id) { mutableStateOf(plan.savedIcon) }
    var amount by rememberSaveable(plan.id) {
        mutableStateOf(if (plan.cents == 0L) "" else Renewal.amountText(plan.cents, config.locale))
    }
    var date by rememberSaveable(plan.id, stateSaver = LocalDateSaver) {
        mutableStateOf(plan.start.date() ?: config.today())
    }
    var frequency by remember(plan.id) { mutableStateOf(plan.cadence) }
    var confirmingRemoval by remember { mutableStateOf(false) }
    var failedToSave by remember { mutableStateOf(false) }

    val priceFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    val cents = Renewal.parseCents(amount, config.locale)
    val valid = cents != null && Renewal.cleanName(name) != null

    // Swift `.task(id: merchant)`: the initial icon appears immediately; only
    // later recolorings wait for a typing pause so the palette doesn't cycle
    // as you type.
    LaunchedEffect(SubscriptionMerchant(name).name) {
        if (SubscriptionMerchant(name).name.firstOrNull() == SubscriptionMerchant(iconName).name.firstOrNull()) {
            delay(220)
        }
        iconName = name
    }

    fun apply(removing: Boolean) {
        try {
            if (removing) {
                store.remove(plan.id)
                onFinished(null)
            } else {
                val clean = Renewal.cleanName(name)
                if (cents != null && clean != null) {
                    val category = iconChoice ?: review.icon(name)
                    val updated = Renewal(
                        id = plan.id,
                        name = clean,
                        cents = cents,
                        start = BillingDay.of(date),
                        cadence = frequency,
                        kind = category.renewalKind,
                        iconKey = iconChoice?.rawName ?: "automatic",
                    )
                    if (editing) store.edit(updated) else store.add(updated)
                    onFinished(if (!editing || updated.start != plan.start) date else null)
                }
            }
        } catch (_: Exception) {
            failedToSave = true
        }
    }

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Column(modifier.fillMaxSize().background(colors.canvas).imePadding()) {
        SheetBar(
            title = if (editing) "Edit subscription" else "Add subscription",
            leading = {
                when {
                    pushed && onBack != null -> BackArrow(onBack)
                    !pushed -> {
                        TactileButton(
                            onClick = { onFinished(null) },
                            modifier = Modifier.heightIn(min = 44.dp),
                        ) {
                            Text("Cancel", style = Type.regular(17), color = colors.control)
                        }
                    }
                }
            },
            trailing = {
                TactileButton(
                    onClick = { apply(false) },
                    enabled = valid,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("subscriptions.save"),
                ) {
                    Text(
                        "Save",
                        style = Type.semibold(17),
                        color = if (valid) colors.ink else colors.control,
                    )
                }
            },
        )

        GlassEffect(Modifier.fillMaxWidth().weight(1f)) {
            Box(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp)
                        .padding(top = 16.dp, bottom = 32.dp)
                        .widthIn(max = 560.dp)
                        .align(Alignment.TopCenter),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // The identity card: icon, name and price.
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .calendarSurface()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (stacked) {
                            Column(
                                Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                IconPicker(
                                    name = name,
                                    iconName = iconName,
                                    iconChoice = iconChoice,
                                    onIconChoice = { iconChoice = it },
                                    review = review,
                                )
                                NameField(
                                    name = name,
                                    onName = { name = it },
                                    stacked = true,
                                    onNext = { priceFocus.requestFocus() },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        } else {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconPicker(
                                    name = name,
                                    iconName = iconName,
                                    iconChoice = iconChoice,
                                    onIconChoice = { iconChoice = it },
                                    review = review,
                                )
                                NameField(
                                    name = name,
                                    onName = { name = it },
                                    stacked = false,
                                    onNext = { priceFocus.requestFocus() },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        HorizontalDivider(color = colors.separator, thickness = 1.dp)
                        PriceSection(
                            amount = amount,
                            onAmount = { amount = it },
                            onFocus = { priceFocus.requestFocus() },
                            onDone = { focusManager.clearFocus() },
                            focusRequester = priceFocus,
                        )
                    }

                    if (name.isNotEmpty() && Renewal.cleanName(name) == null) {
                        Text(
                            "Use a name of 1 to 80 characters on one line.",
                            style = Type.regular(13),
                            color = colors.remove,
                        )
                    }
                    if (amount.isNotEmpty() && cents == null) {
                        Text(
                            "Enter a positive price with up to eight digits and two decimal places.",
                            style = Type.regular(13),
                            color = colors.remove,
                        )
                    }

                    // The schedule card: first renewal and cadence.
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .calendarSurface()
                            .padding(horizontal = 20.dp),
                    ) {
                        EditorFieldRow(title = "First renewal") {
                            CompactDatePicker(
                                date = date,
                                config = config,
                                onDate = { date = it },
                            )
                        }
                        HorizontalDivider(color = colors.separator, thickness = 1.dp)
                        EditorFieldRow(title = "Repeats") {
                            FrequencyMenu(
                                frequency = frequency,
                                onPick = { frequency = it },
                            )
                        }
                    }

                    if (editing) {
                        TactileButton(
                            onClick = { confirmingRemoval = true },
                            pressedScale = 1f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subscriptions.remove"),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "Remove from calendar",
                                    style = Type.medium(17),
                                    color = colors.remove,
                                )
                            }
                        }
                    }
                }

                // The soft edges: content scrolls under the bar and fades into
                // the canvas, refracted by the glass engine.
                if (scrollState.canScrollBackward) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .align(Alignment.TopCenter)
                            .glass(config = SoftEdge, tint = colors.canvas.copy(alpha = 0.6f))
                            .background(
                                Brush.verticalGradient(
                                    listOf(colors.canvas.copy(alpha = 0.6f), Color.Transparent),
                                ),
                            ),
                    )
                }
                if (scrollState.canScrollForward) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .align(Alignment.BottomCenter)
                            .glass(config = SoftEdge, tint = colors.canvas.copy(alpha = 0.6f))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, colors.canvas.copy(alpha = 0.6f)),
                                ),
                            ),
                    )
                }
            }
        }

        // Swift's keyboard ToolbarItemGroup: a Done accessory while typing.
        if (imeVisible) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(colors.canvas),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                TactileButton(
                    onClick = { focusManager.clearFocus() },
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .padding(end = 16.dp)
                        .semantics { contentDescription = "Dismiss keyboard" },
                ) {
                    Text("Done", style = Type.semibold(17), color = colors.ink)
                }
            }
        }
    }

    if (confirmingRemoval) {
        AlertDialog(
            onDismissRequest = { confirmingRemoval = false },
            title = {
                Text("Remove from calendar?", style = Type.semibold(17), color = colors.ink)
            },
            text = {
                Text(
                    "All its renewals will disappear. This won’t cancel your subscription.",
                    style = Type.regular(13),
                    color = colors.detail,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmingRemoval = false
                        apply(removing = true)
                    },
                ) {
                    Text("Remove", style = Type.semibold(17), color = colors.remove)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingRemoval = false }) {
                    Text("Cancel", style = Type.semibold(17), color = colors.ink)
                }
            },
            containerColor = colors.paper,
            shape = RoundedCornerShape(14.dp),
        )
    }

    if (failedToSave) {
        AlertDialog(
            onDismissRequest = { failedToSave = false },
            title = {
                Text("Couldn’t save changes", style = Type.semibold(17), color = colors.ink)
            },
            text = {
                Text(
                    "Your calendar is unchanged. Try again in a moment.",
                    style = Type.regular(13),
                    color = colors.detail,
                )
            },
            confirmButton = {
                TextButton(onClick = { failedToSave = false }) {
                    Text("OK", style = Type.semibold(17), color = colors.ink)
                }
            },
            containerColor = colors.paper,
            shape = RoundedCornerShape(14.dp),
        )
    }
}

/** The icon picker: the current sticker plus a chevron, opening the category menu. */
@Composable
private fun IconPicker(
    name: String,
    iconName: String,
    iconChoice: SubscriptionCategory?,
    onIconChoice: (SubscriptionCategory?) -> Unit,
    review: SubscriptionReview,
) {
    val colors = LocalCalendarColors.current
    var expanded by remember { mutableStateOf(false) }

    Box {
        TactileButton(
            onClick = { expanded = true },
            modifier = Modifier
                .testTag("subscriptions.icon")
                .semantics {
                    contentDescription = "Subscription icon"
                    stateDescription = (iconChoice ?: review.icon(name)).label
                },
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (iconName.isEmpty() && iconChoice == null) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .background(colors.menu, RoundedCornerShape(15.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Apps,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = colors.control,
                        )
                    }
                } else {
                    SubscriptionIcon(
                        iconName,
                        48.dp,
                        iconChoice ?: review.icon(iconName),
                    )
                }
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = colors.detail,
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.menu,
            shape = RoundedCornerShape(14.dp),
        ) {
            DropdownMenuItem(
                text = { Text("Automatic", style = Type.regular(17), color = colors.ink) },
                leadingIcon = {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = colors.ink)
                },
                trailingIcon = {
                    if (iconChoice == null) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = colors.ink)
                    }
                },
                onClick = {
                    onIconChoice(null)
                    expanded = false
                },
            )
            SubscriptionCategory.entries.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.label, style = Type.regular(17), color = colors.ink) },
                    leadingIcon = {
                        Icon(category.symbol, contentDescription = null, tint = colors.ink)
                    },
                    trailingIcon = {
                        if (iconChoice == category) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = colors.ink)
                        }
                    },
                    onClick = {
                        onIconChoice(category)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** The single-line name field; the placeholder switches when the form stacks. */
@Composable
private fun NameField(
    name: String,
    onName: (String) -> Unit,
    stacked: Boolean,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    BasicTextField(
        value = name,
        onValueChange = onName,
        textStyle = Type.semibold(17).copy(color = colors.ink),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
        cursorBrush = SolidColor(colors.ink),
        decorationBox = { inner ->
            Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) {
                inner()
                if (name.isEmpty()) {
                    Text(
                        if (stacked) "Name" else "Subscription name",
                        style = Type.semibold(17),
                        color = colors.detail,
                    )
                }
            }
        },
        modifier = modifier
            .testTag("subscriptions.name")
            .semantics { contentDescription = "Subscription name" },
    )
}

/** The price section: its caption, the dollar sign and the large amount field. */
@Composable
private fun PriceSection(
    amount: String,
    onAmount: (String) -> Unit,
    onFocus: () -> Unit,
    onDone: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            // The whole section focuses the amount, like Swift's tap gesture.
            .clickable(interactionSource = interactionSource, indication = null) { onFocus() },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            "Price (USD)",
            style = Type.medium(15),
            color = colors.detail,
            modifier = Modifier.clearAndSetSemantics { },
        )
        Row(
            Modifier.heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "$",
                style = Type.semibold(34),
                color = colors.ink,
                modifier = Modifier.clearAndSetSemantics { },
            )
            BasicTextField(
                value = amount,
                onValueChange = onAmount,
                textStyle = Type.semibold(34).copy(
                    fontFeatureSettings = "tnum",
                    color = colors.ink,
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                singleLine = true,
                cursorBrush = SolidColor(colors.ink),
                decorationBox = { inner ->
                    Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                        inner()
                        if (amount.isEmpty()) {
                            Text("0.00", style = Type.semibold(34), color = colors.detail)
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .testTag("subscriptions.price")
                    .semantics { contentDescription = "Price in US dollars" },
            )
        }
    }
}

/**
 * One schedule row. The label hides from accessibility because the native
 * control announces its own value (Swift's hidden label), and the row stacks
 * with vertical padding at font scales above the default.
 */
@Composable
private fun EditorFieldRow(
    title: String,
    control: @Composable () -> Unit,
) {
    val colors = LocalCalendarColors.current
    val stacked = LocalDensity.current.fontScale > 1f
    if (stacked) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .heightIn(min = 60.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                title,
                style = Type.medium(16),
                color = colors.ink,
                modifier = Modifier.clearAndSetSemantics { },
            )
            control()
        }
    } else {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = Type.medium(16),
                color = colors.ink,
                modifier = Modifier.clearAndSetSemantics { },
            )
            Spacer(Modifier.weight(1f))
            control()
        }
    }
}

/**
 * The compact iOS date picker: a small capsule that opens the calendar. The
 * iOS control commits every selection immediately, without a confirm, so the
 * dialog commits as soon as the picked day changes; its single button only
 * closes the picker.
 */
@Composable
private fun CompactDatePicker(
    date: LocalDate,
    config: CalendarConfig,
    onDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalendarColors.current
    var open by remember { mutableStateOf(false) }

    TactileButton(
        onClick = { open = true },
        modifier = modifier.testTag("subscriptions.firstRenewal"),
    ) {
        Text(
            date.format(config.formatters.compactDate),
            style = Type.medium(17),
            color = colors.ink,
            modifier = Modifier
                .background(colors.menu, RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }

    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
            yearRange = 1900..2100,
        )
        LaunchedEffect(state.selectedDateMillis) {
            state.selectedDateMillis?.let { millis ->
                onDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
            }
        }
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = { open = false }) {
                    Text("Done", style = Type.semibold(17), color = colors.ink)
                }
            },
            colors = DatePickerDefaults.colors(
                containerColor = colors.paper,
                titleContentColor = colors.ink,
                headlineContentColor = colors.ink,
                selectedDayContainerColor = colors.ink,
                todayContentColor = colors.ink,
                todayDateBorderColor = colors.edge,
            ),
        ) {
            DatePicker(state = state)
        }
    }
}

/** The cadence menu: the current value with a check mark on the chosen item. */
@Composable
private fun FrequencyMenu(
    frequency: RenewalCadence,
    onPick: (RenewalCadence) -> Unit,
) {
    val colors = LocalCalendarColors.current
    var expanded by remember { mutableStateOf(false) }

    Box {
        Text(
            frequency.displayName,
            style = Type.medium(16),
            color = colors.ink,
            modifier = Modifier
                .testTag("subscriptions.frequency")
                .clickable { expanded = true },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.menu,
            shape = RoundedCornerShape(14.dp),
        ) {
            RenewalCadence.entries.forEach { cadence ->
                DropdownMenuItem(
                    text = { Text(cadence.displayName, style = Type.regular(17), color = colors.ink) },
                    trailingIcon = {
                        if (cadence == frequency) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = colors.ink)
                        }
                    },
                    onClick = {
                        onPick(cadence)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** The pushed editor's leading back arrow. */
@Composable
private fun BackArrow(onBack: () -> Unit) {
    val colors = LocalCalendarColors.current
    TactileButton(
        onClick = onBack,
        modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp),
    ) {
        Icon(
            Icons.Filled.ChevronLeft,
            contentDescription = "Back",
            modifier = Modifier.size(20.dp),
            tint = colors.control,
        )
    }
}
