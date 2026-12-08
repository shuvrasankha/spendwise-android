package com.spendwise.app.ui.dashboard

import androidx.compose.ui.text.style.TextOverflow
import com.spendwise.app.domain.EXPENSE_CATEGORIES
import com.spendwise.app.domain.toIncome
import com.spendwise.app.domain.IncomeCheck
import com.spendwise.app.ui.components.SwField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.mapSaver
import com.spendwise.app.domain.possiblyAdded
import com.spendwise.app.domain.ReviewItem
import com.spendwise.app.domain.AS_DEBT
import com.spendwise.app.domain.AS_EXPENSE
import com.spendwise.app.domain.AS_INVEST
import com.spendwise.app.domain.Checked
import com.spendwise.app.domain.DebtCheck
import com.spendwise.app.domain.toDebt
import com.spendwise.app.domain.toInvestment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.spendwise.app.ui.theme.Radius
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.spendwise.app.ui.components.SkeletonBar
import com.spendwise.app.ui.components.SkeletonRows
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendwise.app.domain.BudgetLevel
import com.spendwise.app.domain.Currency
import com.spendwise.app.domain.EmiPlan
import com.spendwise.app.domain.emiHeader
import com.spendwise.app.domain.meta
import com.spendwise.app.domain.percent
import com.spendwise.app.domain.Expense
import com.spendwise.app.domain.HomeFigures
import com.spendwise.app.domain.Meter
import com.spendwise.app.domain.TimeTab
import com.spendwise.app.domain.dateRange
import com.spendwise.app.domain.toFixed0
import com.spendwise.app.ui.components.ButtonStyle
import com.spendwise.app.ui.components.BudgetBar
import com.spendwise.app.ui.components.budgetTierColor
import com.spendwise.app.ui.components.DayHeader
import com.spendwise.app.ui.components.ListRow
import com.spendwise.app.ui.components.MenuChip
import com.spendwise.app.ui.components.Metric
import com.spendwise.app.ui.components.countUp
import com.spendwise.app.ui.components.SectionHeader
import com.spendwise.app.ui.components.SegmentedControl
import com.spendwise.app.ui.components.Stat
import com.spendwise.app.ui.components.StatGrid
import com.spendwise.app.ui.components.StatusPill
import com.spendwise.app.ui.components.SwButton
import com.spendwise.app.ui.components.Toast
import com.spendwise.app.ui.components.WeekBars
import com.spendwise.app.ui.components.show
import com.spendwise.app.ui.format.formatAmount
import com.spendwise.app.ui.format.formatDate
import com.spendwise.app.ui.format.formatNumber
import com.spendwise.app.ui.format.plural
import com.spendwise.app.ui.icons.SwIcons
import com.spendwise.app.ui.theme.Spacing
import com.spendwise.app.ui.theme.SpendWiseTheme
import com.spendwise.app.ui.theme.SwType
import java.time.LocalDate
import java.util.Locale
import com.spendwise.app.domain.lastDays
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import com.spendwise.app.domain.addMonths
import com.spendwise.app.domain.isSpending
import com.spendwise.app.domain.spendingCalendar
import com.spendwise.app.domain.todayStr
import com.spendwise.app.ui.components.IconAction
import com.spendwise.app.ui.components.SwSheet

/**
 * Dashboard (spec §1.2): this month at a glance, then spending over time. Copy matches dashboard.js › renderHome.
 * Order: [topBar] → hero → sections, in one list.
 */
@Composable
fun DashboardScreen(
    topBar: @Composable () -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (String) -> Unit,
    onOpenIncome: () -> Unit,
    onAddIncome: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenInvest: () -> Unit,
    /** The period shown, as dates; null for both when History should show everything. */
    onOpenHistory: (from: String?, to: String?) -> Unit,
    /** Scroll to the goals section once loaded, then call [onGoalsShown]. */
    showGoals: Boolean = false,
    onGoalsShown: () -> Unit = {},
    dashboard: DashboardViewModel = hiltViewModel(),
    plans: PlansViewModel = hiltViewModel(),
    review: ReviewViewModel = hiltViewModel(),
) {
    val state by dashboard.state.collectAsStateWithLifecycle()
    val pending by review.items.collectAsStateWithLifecycle()
    val reviewError by review.error.collectAsStateWithLifecycle()
    val currency by dashboard.currency.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val notice by plans.notice.collectAsStateWithLifecycle()
    LaunchedEffect(notice) {
        val n = notice ?: return@LaunchedEffect
        plans.noticeShown()
        val result = snackbar.show(Toast(n.text, n.error), actionLabel = n.undoId?.let { "Undo" }, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) n.undoId?.let(plans::undoDue)
    }
    LaunchedEffect(reviewError) {
        val text = reviewError ?: return@LaunchedEffect
        review.errorShown()
        snackbar.show(Toast(text, error = true))
    }
    PlanDialogs(plans, currency)
    val list = rememberLazyListState()
    LaunchedEffect(showGoals, state) {
        if (showGoals && state is DashboardState.Ready) {
            withFrameNanos { } // the list is measured by the next frame
            list.scrollToItem((list.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)) // Goals is the last item
            onGoalsShown()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, contentWindowInsets = WindowInsets(0), containerColor = SpendWiseTheme.colors.bg) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), state = list, contentPadding = PaddingValues(bottom = Spacing.section)) {
            item { topBar() }
            when (val s = state) {
                DashboardState.Loading -> item(key = "skeleton") { DashboardSkeleton() }
                is DashboardState.Failed -> item {
                    Column(Modifier.padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(s.message, style = SwType.body, color = SpendWiseTheme.colors.negative)
                        SwButton("Try again", dashboard::retry, style = ButtonStyle.Secondary)
                    }
                }
                is DashboardState.Ready -> {
                    val money = { n: Double -> formatAmount(n, currency) }
                    item { Hero(s.home, s.expenses, currency, plans::openBudget) }
                    item { Section(0.dp) { Tiles(s.home, money, onOpenIncome, onOpenDebts) } }
                    if (pending.isNotEmpty()) item(key = "review") { Section { ToReview(pending, s.expenses, money, review, onAddExpense, onAddIncome) } }
                    if (s.home.due.isNotEmpty()) item { Section { DueThisMonth(s.home.due, money, plans) } }
                    if (s.emis.isNotEmpty()) item { Section { Emis(s.emis, currency) } }
                    item { Section { Today(s.home, s.firstTime, currency, money, onAddExpense, onEditExpense) } }
                    item { Section { SpendingCalendar(s.expenses, money, onEditExpense) } }
                    item { Section { Categories(s.home, s.firstTime, money) } }
                    item { Section { Trend(s.overTime, currency, dashboard) } }
                    item { Section { Recent(s.overTime, currency, onOpenHistory, onEditExpense) } }
                    item { Section { Score(s.home, onAddIncome) } }
                    item { Section { Goals(s.home, money, plans, onOpenInvest) } }
                }
            }
        }
    }
}

/** Flat placeholders in the shape of the hero, the tiles and a list, so the page doesn't jump when it loads. */
@Composable
private fun DashboardSkeleton() {
    val gutter = Modifier.padding(horizontal = Spacing.gutter)
    Column(Modifier.padding(top = 12.dp).clearAndSetSemantics { contentDescription = "Loading" }) {
        Column(gutter, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonBar(96.dp, 12.dp)
            SkeletonBar(200.dp, 40.dp)
            SkeletonBar(Dp.Unspecified, 8.dp, Modifier.fillMaxWidth())
        }
        Row(gutter.padding(top = Spacing.section), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonBar(Dp.Unspecified, 72.dp, Modifier.weight(1f))
            SkeletonBar(Dp.Unspecified, 72.dp, Modifier.weight(1f))
        }
        SkeletonBar(120.dp, 14.dp, gutter.padding(top = Spacing.section, bottom = 4.dp))
        SkeletonRows(4)
    }
}

@Composable
private fun Section(top: androidx.compose.ui.unit.Dp = Spacing.section, content: @Composable () -> Unit) =
    Box(Modifier.padding(top = top)) { content() }

@Composable
private fun Caption(text: String, color: Color = Color.Unspecified, modifier: Modifier = Modifier) =
    Text(text, style = SwType.label, color = if (color == Color.Unspecified) SpendWiseTheme.colors.textMuted else color, modifier = modifier.padding(horizontal = Spacing.gutter))

@Composable
private fun Hero(h: HomeFigures, expenses: List<Expense>, currency: Currency, onBudget: () -> Unit) {
    val c = SpendWiseTheme.colors
    val money = { n: Double -> formatAmount(n, currency) }
    val today = LocalDate.now()
    val pace = today.dayOfMonth.toFloat() / today.lengthOfMonth()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val amount = formatNumber(countUp(h.spent), currency)
        val week = remember(expenses, today) { lastDays(expenses, today) }
        Row(verticalAlignment = Alignment.Bottom) {
            Metric("Spent in ${h.monthName}", currency.symbol, amount, Modifier.weight(1f), icon = SwIcons.Calendar)
            // shortcut: hidden for amounts over 8 characters, which need the full width; a smaller amount style would let it stay
            if (formatNumber(h.spent, currency).length <= 8) WeekLine(week, money, Modifier.padding(end = Spacing.gutter, bottom = 6.dp))
        }
        when (val m = h.meter) {
            is Meter.Budget -> {
                val over = m.state.level == BudgetLevel.OVER
                Box(Modifier.padding(horizontal = Spacing.gutter)) { BudgetBar(m.state.ratio.toFloat(), over = over, tiered = true) }
                Row(Modifier.padding(horizontal = Spacing.gutter).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f)) {
                        Text(
                            if (over) "${money(-m.state.left)} over" else "${money(m.state.left)} left",
                            style = SwType.bodyStrong, color = if (over) c.negative else c.text, modifier = Modifier.alignByBaseline(),
                        )
                        Text(" of ${money(m.total)}", style = SwType.label, color = c.textMuted, modifier = Modifier.alignByBaseline())
                    }
                    // Same colour as the bar; "Near limit" is the app's NEAR level (80%), otherwise the pace check
                    StatusPill(
                        when {
                            over -> "Over budget"
                            m.state.level == BudgetLevel.NEAR -> "Near limit"
                            m.state.ratio > pace -> "Spending fast"
                            else -> "On track"
                        },
                        color = budgetTierColor(m.state.ratio.toFloat()),
                    )
                }
            }
            is Meter.Income -> {
                val over = m.ratio > 1
                val text = if (over) "${money(m.spent - m.income)} more than your ${money(m.income)} income"
                else "${Math.round(m.ratio * 100)}% of your ${money(m.income)} income · ${money(m.income - m.spent)} left"
                Box(Modifier.padding(horizontal = Spacing.gutter)) { BudgetBar(m.ratio.toFloat()) }
                Caption(text, if (over) c.negative else Color.Unspecified)
            }
            null -> Caption("Add this month's income to see how much is left.")
        }
        if (h.perDay != null && h.forecastTotal != null) {
            Caption("${money(Math.round(h.perDay).toDouble())} a day · about ${money(Math.round(h.forecastTotal).toDouble())} by month end")
        }
        Box(Modifier.padding(horizontal = 8.dp).padding(bottom = 12.dp)) {
            SwButton(if (h.budget.total != null) "Update budget" else "Set a monthly budget", onBudget, style = ButtonStyle.Text, compact = true, leading = SwIcons.Receipt)
        }
    }
}

/** The last 7 days as a smooth line over a faint fill, today's point marked, with day initials under each point. Its description says the same in words. */
@Composable
private fun WeekLine(days: List<Pair<LocalDate, Double>>, money: (Double) -> String, modifier: Modifier = Modifier) {
    val c = SpendWiseTheme.colors
    val max = days.maxOf { it.second }.takeIf { it > 0 } ?: 1.0
    val said = "Last 7 days: " + days.joinToString(", ") { (d, v) -> "${d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} ${money(v)}" }
    Column(modifier.width(104.dp).clearAndSetSemantics { contentDescription = said }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(44.dp)) {
            val step = size.width / days.size
            val dot = 4.dp.toPx()
            val points = days.mapIndexed { i, (_, v) -> Offset(step * (i + 0.5f), dot + (size.height - 2 * dot) * (1 - (v / max).toFloat())) }
            // Each segment eases out and in at its points (control points at the midpoint's x), so a busy day reads as a hill, not a spike
            val line = Path().apply {
                moveTo(points[0].x, points[0].y)
                points.zipWithNext { a, b -> val mid = (a.x + b.x) / 2; cubicTo(mid, a.y, mid, b.y, b.x, b.y) }
            }
            val area = Path().apply { addPath(line); lineTo(points.last().x, size.height); lineTo(points[0].x, size.height); close() }
            drawPath(area, c.accent.copy(alpha = 0.12f))
            drawPath(line, c.accent, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(c.accent, dot, points.last())
        }
        Row(Modifier.fillMaxWidth()) {
            days.forEachIndexed { i, (d, _) ->
                Text(
                    d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH), style = SwType.caption,
                    color = if (i == days.lastIndex) c.text else c.textFaint, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun Tiles(h: HomeFigures, money: (Double) -> String, onOpenIncome: () -> Unit, onOpenDebts: () -> Unit) {
    val c = SpendWiseTheme.colors
    val savedSub = buildString {
        append(
            when {
                h.saved == null -> "Needs income entries"
                h.saved < 0 -> "Overspent this month"
                else -> "${Math.round(h.saved / h.income * 100)}% of income"
            },
        )
        if (h.invested > 0) append(" · ${money(h.invested)} invested")
    }
    StatGrid(
        listOf(
            Stat(
                "Income", if (h.income > 0) money(h.income) else "—", SwIcons.MoneyIn, if (h.income > 0) c.positive else Color.Unspecified,
                if (h.incomeCount > 0) "${plural(h.incomeCount, "entry", "entries")} this month" else "None this month", onOpenIncome,
            ),
            Stat("Saved", h.saved?.let { if (it < 0) "−${money(-it)}" else money(it) } ?: "—", SwIcons.Wallet, if ((h.saved ?: 0.0) < 0) c.negative else Color.Unspecified, savedSub),
            Stat("You owe", money(h.owe), SwIcons.MoneyOut, if (h.owe > 0) c.negative else Color.Unspecified, onClick = onOpenDebts),
            Stat("Owed to you", money(h.owed), SwIcons.People, if (h.owed > 0) c.positive else Color.Unspecified, onClick = onOpenDebts),
        ),
    )
}

@Composable
private fun ExpenseRow(e: Expense, money: (Double) -> String, divider: Boolean, onEdit: (String) -> Unit) {
    val named = if (e.description.isNotEmpty() && e.description != "-") e.description else ""
    // The category is left out of the subtitle when it is already the title
    val meta = listOf(
        if (named.isNotEmpty() && !named.equals(e.category, ignoreCase = true)) e.category else "",
        e.payment,
        if (e.pending) "waiting to sync" else "",
    ).filter { it.isNotEmpty() }.joinToString(" · ")
    ListRow(named.ifEmpty { e.category }, meta = meta.ifEmpty { null }, amount = money(e.amount), icon = SwIcons.forCategory(e.category), divider = divider,
        // An entry waiting to sync has no server record yet, so it can't be edited
        onClick = if (e.pending) null else ({ onEdit(e.id) }),
    )
}

@Composable
private fun Today(h: HomeFigures, firstTime: Boolean, currency: Currency, money: (Double) -> String, onAddExpense: () -> Unit, onEdit: (String) -> Unit) {
    val c = SpendWiseTheme.colors
    Column {
        // With nothing yet, Add sits in the header, so the empty day is one compact block
        SectionHeader(
            "Today", icon = SwIcons.Clock, value = if (h.todays.isNotEmpty()) money(h.todaySpent) else null,
            action = if (h.todays.isEmpty() && !firstTime) "Add" else null, actionIcon = SwIcons.Plus, onAction = onAddExpense,
        )
        if (h.todays.isNotEmpty()) Caption(plural(h.todays.size, "entry", "entries"))
        val cmp = h.todayCompare
        if (cmp != null) {
            val text = if (cmp.gap < 1) "Right on your daily average of ${money(h.average)}"
            else "${money(cmp.gap)} ${if (cmp.over) "more" else "less"} than your daily average of ${money(h.average)}"
            Box(Modifier.padding(horizontal = Spacing.gutter, vertical = 12.dp)) { BudgetBar(cmp.fill.toFloat(), pace = cmp.averageAt.toFloat(), over = cmp.over, paceLabel = "Daily average") }
            Caption(text, if (cmp.over) c.negative else Color.Unspecified)
        } else if (h.todays.isNotEmpty()) {
            Caption("Your daily average shows here from tomorrow")
        }
        if (h.todays.isEmpty()) {
            Caption(if (firstTime) "Start tracking. It takes a few seconds." else "Nothing added today yet.")
            if (firstTime) Box(Modifier.padding(horizontal = Spacing.gutter, vertical = 12.dp)) { SwButton("Add your first expense", onAddExpense, Modifier.fillMaxWidth()) }
        } else {
            h.todays.take(5).forEachIndexed { i, e -> ExpenseRow(e, money, divider = i > 0, onEdit) }
        }
    }
}

/**
 * Bank SMS payments and money in waiting for approval (domain › AutoLog). The description (or source) and the
 * category can be changed in place; Edit opens the full form for anything else.
 */
@Composable
private fun ToReview(
    items: List<ReviewItem>, expenses: List<Expense>, money: (Double) -> String, vm: ReviewViewModel,
    onAddExpense: () -> Unit, onAddIncome: () -> Unit,
) {
    val c = SpendWiseTheme.colors
    val income by vm.income.collectAsStateWithLifecycle()
    val holdings by vm.holdings.collectAsStateWithLifecycle()
    // Edits outlive scrolling the section away; keyed by the item's id
    val edits = rememberSaveable(saver = mapSaver({ it.toMap() }, { m -> mutableStateMapOf<String, String>().apply { m.forEach { (k, v) -> put(k, v as String) } } })) {
        mutableStateMapOf<String, String>()
    }
    var picking by remember { mutableStateOf<ReviewItem?>(null) }
    var choosing by remember { mutableStateOf<ReviewItem?>(null) }
    var pickingHolding by remember { mutableStateOf<ReviewItem?>(null) }
    fun described(item: ReviewItem) = edits[item.id] ?: item.description
    Column {
        SectionHeader(
            "To review", icon = SwIcons.Receipt, value = "${items.size}",
            action = if (items.size >= 3) "Approve all" else null, actionIcon = SwIcons.Check,
            onAction = { vm.approve(items.map { it to described(it) }) },
        )
        Caption("Read from your bank SMS. Nothing is saved until you approve it.")
        items.asReversed().forEachIndexed { i, item ->
            val debt = item.saveAs == AS_DEBT
            val invest = item.saveAs == AS_INVEST
            val plain = !debt && !invest
            val needsBank = plain && item.income && item.toIncome(described(item)) !is IncomeCheck.Ok
            val needsPerson = debt && item.toDebt(described(item)) !is DebtCheck.Ok
            val needsHolding = invest && item.toInvestment(holdings) !is Checked.Ok
            val added = when {
                debt -> false
                item.income -> possiblyAdded(item, income)
                else -> possiblyAdded(item, expenses)
            }
            Column(Modifier.padding(horizontal = Spacing.gutter).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (i > 0) HorizontalDivider(color = c.line, modifier = Modifier.padding(bottom = 4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (item.income) "+${money(item.amount)}" else money(item.amount), style = SwType.stat,
                        color = if (item.income) c.positive else c.text, modifier = Modifier.weight(1f),
                    )
                    Text(formatDate(item.date), style = SwType.label, color = c.textMuted)
                }
                SwButton(saveAsLabel(item), { choosing = item }, style = ButtonStyle.Secondary, compact = true)
                if (invest) {
                    SwButton(
                        holdings.firstOrNull { it.id == item.holdingId }?.name ?: "Pick a holding", { pickingHolding = item },
                        style = ButtonStyle.Secondary, compact = true, leading = SwIcons.TrendingUp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!item.income && !debt && !invest) SwButton(item.category, { picking = item }, style = ButtonStyle.Secondary, compact = true, leading = SwIcons.forCategory(item.category))
                    Text(
                        (if (item.income) listOf("Money in", item.payment, item.bank) else listOf(item.payment, item.cardName))
                            .filter { it.isNotEmpty() }.joinToString(" · "),
                        style = SwType.label, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (needsHolding) Text("Pick the holding this went into.", style = SwType.label, color = c.textMuted)
                if (!invest) SwField(
                    described(item), { edits[item.id] = it }, if (debt) "Person" else if (item.income) "Source" else "Description", Modifier.fillMaxWidth(),
                    supportingText = when {
                        needsBank -> "Needs the bank's name. Tap Edit to add it."
                        needsPerson -> "Who is it with? Enter their name."
                        added -> "Possibly already added: an entry of ${money(item.amount)} is on this day."
                        else -> null
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SwButton(
                        "Approve", { vm.approve(listOf(item to described(item))) }, compact = true, leading = SwIcons.Check,
                        enabled = !needsBank && !needsPerson && !needsHolding,
                    )
                    // The full forms only take expenses and money in
                    if (plain) SwButton("Edit", { vm.edit(item, described(item)); if (item.income) onAddIncome() else onAddExpense() }, style = ButtonStyle.Secondary, compact = true)
                    SwButton("Discard", { vm.discard(item) }, style = ButtonStyle.Text, compact = true)
                }
            }
        }
    }
    choosing?.let { item ->
        SwSheet("Save as", onDismiss = { choosing = null }) {
            val options = if (item.income) listOf("" to "Money in", AS_DEBT to "Borrowed: you owe them")
            else listOf(AS_EXPENSE to "Expense", AS_INVEST to "Investment", AS_DEBT to "Lent: they owe you")
            val current = item.saveAs.ifEmpty { if (item.income) "" else AS_EXPENSE }
            options.forEachIndexed { i, (value, label) ->
                val unavailable = value == AS_INVEST && holdings.isEmpty()
                ListRow(
                    label,
                    meta = when {
                        unavailable -> "Add a holding in Investments first"
                        value == current -> "Selected"
                        else -> null
                    },
                    divider = i > 0,
                    onClick = if (unavailable) null else ({ vm.setSaveAs(item, value); choosing = null }),
                )
            }
        }
    }
    pickingHolding?.let { item ->
        SwSheet("Holding", onDismiss = { pickingHolding = null }) {
            holdings.forEachIndexed { i, h ->
                ListRow(
                    h.name, icon = SwIcons.TrendingUp, meta = if (h.id == item.holdingId) "Selected" else null,
                    divider = i > 0, onClick = { vm.setHolding(item, h.id); pickingHolding = null },
                )
            }
        }
    }
    picking?.let { item ->
        SwSheet("Category", onDismiss = { picking = null }) {
            Caption("Next time a payment to ${item.payee} arrives, it starts in the category you save it with.")
            EXPENSE_CATEGORIES.forEachIndexed { i, cat ->
                ListRow(
                    cat, icon = SwIcons.forCategory(cat), meta = if (cat == item.category) "Selected" else null,
                    divider = i > 0, onClick = { vm.setCategory(item, cat); picking = null },
                )
            }
        }
    }
}

private fun saveAsLabel(item: ReviewItem) = when (item.saveAs) {
    AS_DEBT -> if (item.income) "Borrowed" else "Lent"
    AS_INVEST -> "Investment"
    else -> if (item.income) "Money in" else "Expense"
}

/** EMIs: each plan's payments so far, what's left and when it ends (dashboard.js › renderEmis). */
@Composable
private fun Emis(plans: List<EmiPlan>, currency: Currency) {
    val whole = { n: Double -> formatAmount(n, currency) }
    val today = LocalDate.now()
    Column {
        SectionHeader("EMIs", icon = SwIcons.Landmark)
        Caption(emiHeader(plans, whole))
        plans.forEachIndexed { i, p ->
            Column {
                ListRow(p.title, meta = p.meta(today, whole), amount = "${whole(p.monthly)}/mo", icon = SwIcons.Receipt, divider = i > 0)
                Box(Modifier.padding(start = Spacing.gutter + 48.dp, end = Spacing.gutter, bottom = 12.dp)) { BudgetBar(p.percent / 100f) }
            }
        }
    }
}

@Composable
private fun Categories(h: HomeFigures, firstTime: Boolean, money: (Double) -> String) {
    val c = SpendWiseTheme.colors
    Column {
        SectionHeader("Categories", icon = SwIcons.Bag)
        if (h.categories.isEmpty()) {
            Caption(if (firstTime) "Your top categories show here once you add expenses." else "No expenses this month yet.")
            return@Column
        }
        val overCount = h.categories.count { it.cap?.level == BudgetLevel.OVER }
        if (overCount > 0) Caption("${plural(overCount, "category is", "categories are")} over its limit", c.negative)
        // Over-limit first; the sort is stable, so the rest keep their order by amount
        h.categories.sortedByDescending { it.cap?.level == BudgetLevel.OVER }.forEachIndexed { i, cat ->
            val cap = cat.cap
            val over = cap?.level == BudgetLevel.OVER
            val detail = if (cap != null && cat.limit != null) {
                if (over) "${money(-cap.left)} over the ${money(cat.limit)} limit"
                else "${money(cat.amount)} of ${money(cat.limit)} limit · ${money(cap.left)} left"
            } else "${toFixed0(cat.share)}% of this month's spending"
            Column {
                ListRow(cat.category, meta = detail, metaColor = if (over) c.negative else Color.Unspecified, amount = money(cat.amount), icon = SwIcons.forCategory(cat.category), divider = i > 0)
                Box(Modifier.padding(start = Spacing.gutter + 48.dp, end = Spacing.gutter, bottom = 12.dp)) {
                    BudgetBar(cat.fill.toFloat(), over = over, tiered = cap != null)
                }
            }
        }
    }
}

private val MONTH_NAMES = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

private val TABS = listOf(TimeTab.DAILY to "Day", TimeTab.WEEKLY to "Week", TimeTab.MONTHLY to "Month", TimeTab.YEARLY to "Year")

@Composable
private fun Trend(o: OverTime, currency: Currency, vm: DashboardViewModel) {
    val c = SpendWiseTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader("Spending trend", icon = SwIcons.Insights)
        Box(Modifier.padding(horizontal = Spacing.gutter)) {
            SegmentedControl(TABS.map { it.second }, TABS.indexOfFirst { it.first == o.view.tab }, { vm.selectTab(TABS[it].first) })
        }
        Row(Modifier.padding(horizontal = Spacing.gutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuChip(
                o.view.period.month?.let { MONTH_NAMES[it.toInt() - 1] } ?: "All Months",
                listOf(null to "All Months") + MONTH_NAMES.mapIndexed { i, n -> (i + 1).toString().padStart(2, '0') to n },
                vm::selectMonth,
            )
            MenuChip(o.view.period.year ?: "All Years", listOf(null to "All Years") + o.years.map { it to it }, vm::selectYear)
        }
        if (o.trend.values.isEmpty()) {
            Caption("No spending to chart yet.")
        } else {
            val current = when (o.view.tab) {
                TimeTab.MONTHLY -> (o.view.period.month?.toInt() ?: LocalDate.now().monthValue) - 1
                else -> o.trend.values.lastIndex
            }
            Box(Modifier.padding(horizontal = Spacing.gutter)) { WeekBars(o.trend.values.map { it.toFloat() }, o.trend.labels, current, valueLabel = { formatAmount(o.trend.values[it], currency) }) }
        }
        val s = o.summary
        Caption(
            "${formatAmount(s.total, currency)} in ${plural(s.count, "entry", "entries")} · ${formatAmount(s.averagePerDay, currency)} a day · largest ${formatAmount(s.largest, currency)}",
            c.textMuted,
        )
    }
}

@Composable
private fun Recent(o: OverTime, currency: Currency, onOpenHistory: (String?, String?) -> Unit, onEdit: (String) -> Unit) {
    val money = { n: Double -> formatAmount(n, currency) }
    val range = o.view.period.dateRange()
    Column {
        // The rest are in History, which can search and filter them
        SectionHeader("Recent", icon = SwIcons.History, action = if (o.rows.size > LATEST_ROWS) "Show more" else null, onAction = { onOpenHistory(range?.first, range?.second) })
        if (o.rows.isEmpty()) Caption("No expenses in this period.")
        o.rows.take(LATEST_ROWS).groupBy { it.date }.forEach { (date, rows) ->
            // A day with one entry would show the same amount twice
            DayHeader(formatDate(date), if (rows.size > 1) money(rows.sumOf { it.amount }) else "")
            rows.forEachIndexed { i, e -> ExpenseRow(e, money, divider = i > 0, onEdit) }
        }
    }
}

private const val LATEST_ROWS = 5

@Composable
private fun Score(h: HomeFigures, onAddIncome: () -> Unit) {
    val c = SpendWiseTheme.colors
    var open by rememberSaveable { mutableStateOf(false) }
    val s = h.score
    Column {
        SectionHeader("Money score", icon = SwIcons.Gauge, action = if (s != null) (if (open) "Hide" else "Details") else null, onAction = { open = !open })
        if (s == null) {
            Caption("No score yet. Add this month's income to see your score.")
            Box(Modifier.padding(horizontal = 8.dp)) { SwButton("Add income", onAddIncome, style = ButtonStyle.Text, compact = true) }
            return@Column
        }
        Row(Modifier.padding(horizontal = Spacing.gutter), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${s.score}", style = SwType.title, color = if (s.score < 40) c.negative else c.text)
            Text(s.label, style = SwType.body, color = c.text, modifier = Modifier.padding(bottom = 4.dp))
        }
        Box(Modifier.padding(horizontal = Spacing.gutter, vertical = 8.dp)) { BudgetBar(s.score / 100f, over = s.score < 40) }
        Caption(s.tip)
        if (open) s.parts.forEach { part ->
            val pct = Math.round(part.value * 100)
            Row(Modifier.padding(horizontal = Spacing.gutter, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(part.name, Modifier.width(96.dp), style = SwType.label, color = c.text)
                Box(Modifier.weight(1f)) { BudgetBar(maxOf(pct, 2) / 100f, over = part.value < 0.5) }
                Text("$pct%", Modifier.width(44.dp), style = SwType.label, color = c.textMuted)
            }
        }
    }
}

private val DayTitle = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")

@Composable
private fun SpendingCalendar(expenses: List<Expense>, money: (Double) -> String, onEdit: (String) -> Unit) {
    val c = SpendWiseTheme.colors
    val thisMonth = todayStr().take(7)
    var month by rememberSaveable { mutableStateOf(thisMonth) }
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val cal = remember(expenses, month) { spendingCalendar(expenses, month) }
    val ym = YearMonth.parse(month)
    Column {
        SectionHeader("Spending calendar", icon = SwIcons.Calendar)
        Column(
            Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = 12.dp).fillMaxWidth()
                .clip(Radius.block).background(c.surface).border(1.dp, c.line, Radius.block)
                .padding(horizontal = 8.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconAction(SwIcons.Back, "Previous month", { month = addMonths(month, -1) })
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${ym.month.getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0])} ${ym.year}",
                        style = SwType.bodyStrong, color = c.text,
                    )
                    Text(money(cal.total), style = SwType.caption, color = c.accent)
                }
                IconAction(SwIcons.ChevronRight, "Next month", { month = addMonths(month, 1) })
            }
            if (month != thisMonth) SwButton("Today", { month = thisMonth }, style = ButtonStyle.Text, compact = true)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                    Text(it, Modifier.weight(1f), style = SwType.caption, color = c.textFaint, textAlign = TextAlign.Center)
                }
            }
            (List(cal.lead) { null } + cal.days).chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    for (i in 0 until 7) {
                        val d = week.getOrNull(i)
                        Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
                            if (d != null) {
                                val mark = Modifier.size(28.dp).clip(CircleShape).let {
                                    when (d.level) {
                                        2 -> it.background(c.accent)
                                        1 -> it.background(c.accent.copy(alpha = 0.22f))
                                        else -> it
                                    }
                                }.let { if (d.date == todayStr()) it.border(1.5.dp, c.text, CircleShape) else it }
                                Box(mark.clickable { picked = d.date }, contentAlignment = Alignment.Center) {
                                    Text(
                                        d.date.takeLast(2).trimStart('0'),
                                        style = SwType.caption,
                                        color = when (d.level) { 2 -> c.onAccent; 1 -> c.text; else -> c.textMuted },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("None" to 0, "Lower" to 1, "Higher" to 2).forEachIndexed { i, (label, level) ->
                    if (i > 0) Spacer(Modifier.width(14.dp))
                    val dot = Modifier.size(10.dp).clip(CircleShape)
                    Box(
                        when (level) {
                            2 -> dot.background(c.accent)
                            1 -> dot.background(c.accent.copy(alpha = 0.22f))
                            else -> dot.border(1.dp, c.line, CircleShape)
                        },
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(label, style = SwType.caption, color = c.textMuted)
                }
            }
        }
    }
    picked?.let { day ->
        val rows = expenses.filter { it.date == day && isSpending(it.category) && it.amount > 0 }
        SwSheet(title = LocalDate.parse(day).format(DayTitle), onDismiss = { picked = null }) {
            if (rows.isEmpty()) Caption("No spending this day.")
            else {
                Caption("${money(rows.sumOf { it.amount })} spent · ${plural(rows.size, "transaction", "transactions")}")
                rows.forEachIndexed { i, e -> ExpenseRow(e, money, divider = i > 0) { picked = null; onEdit(it) } }
            }
        }
    }
}
