package com.thecorporatedeveloper.moneymap.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thecorporatedeveloper.moneymap.core.model.CurrencyFormatter
import com.thecorporatedeveloper.moneymap.core.model.TransactionType
import com.thecorporatedeveloper.moneymap.data.entity.AccountEntity
import com.thecorporatedeveloper.moneymap.data.entity.BudgetEntity
import com.thecorporatedeveloper.moneymap.data.entity.CategoryEntity
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import com.thecorporatedeveloper.moneymap.domain.BudgetSpendingResult
import com.thecorporatedeveloper.moneymap.domain.FinancialCalculator
import com.thecorporatedeveloper.moneymap.ui.components.*
import com.thecorporatedeveloper.moneymap.ui.theme.*
import androidx.compose.foundation.BorderStroke
import java.text.SimpleDateFormat
import java.util.Date
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ReportsScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    hideAmounts: Boolean,
    firstDayOfWeek: String = "Monday",
    onNavigateToCategoryBreakdown: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToCategoryTransactions: (categoryId: Long, startEpoch: Long, endEpoch: Long, periodLabel: String) -> Unit = { _, _, _, _ -> }
) {
    val isDark = isMoneyMapDarkTheme()
    var selectedPeriodTab by remember { mutableStateOf("Month") }
    var periodOffset by remember { mutableIntStateOf(0) } // 0 = current, -1 = previous, etc.
    var showPeriodPickerMenu by remember { mutableStateOf(false) }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val (reportStartEpoch, reportEndEpoch, reportPeriodLabel) = remember(selectedPeriodTab, periodOffset, firstDayOfWeek) {
        val now = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val shortFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
        val fullFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
        when (selectedPeriodTab) {
            "Day" -> {
                val targetDay = now.plusDays(periodOffset.toLong())
                val start = targetDay.atStartOfDay(zone).toInstant().toEpochMilli()
                val end = targetDay.atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()
                val label = if (periodOffset == 0) "Today • ${targetDay.format(fullFmt)}" else targetDay.format(fullFmt)
                Triple(start, end, label)
            }
            "Week" -> {
                val dayOfWeekTarget = when (firstDayOfWeek.uppercase()) {
                    "SUNDAY" -> java.time.DayOfWeek.SUNDAY
                    "SATURDAY" -> java.time.DayOfWeek.SATURDAY
                    else -> java.time.DayOfWeek.MONDAY
                }
                val startOfWeek = now
                    .with(java.time.temporal.TemporalAdjusters.previousOrSame(dayOfWeekTarget))
                    .plusWeeks(periodOffset.toLong())
                val endOfWeek = startOfWeek.plusDays(6)
                val start = startOfWeek.atStartOfDay(zone).toInstant().toEpochMilli()
                val end = endOfWeek.atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()
                val label = "${startOfWeek.format(shortFmt)} – ${endOfWeek.format(fullFmt)}"
                Triple(start, end, label)
            }
            "Month" -> {
                val ym = YearMonth.now().plusMonths(periodOffset.toLong())
                val start = ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val end = ym.atEndOfMonth().atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()
                Triple(start, end, ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)))
            }
            "Year" -> {
                val targetYear = now.year + periodOffset
                val start = LocalDate.of(targetYear, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
                val end = LocalDate.of(targetYear, 12, 31).atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()
                Triple(start, end, "$targetYear")
            }
            else -> Triple(0L, Long.MAX_VALUE, "All Time")
        }
    }

    val filteredTransactions = remember(transactions, reportStartEpoch, reportEndEpoch) {
        transactions.filter { it.dateEpochMillis in reportStartEpoch..reportEndEpoch }
    }

    val periodSummary = remember(filteredTransactions) {
        FinancialCalculator.calculatePeriodSummary(filteredTransactions)
    }

    val categoryBreakdown = remember(filteredTransactions, categoryMap) {
        FinancialCalculator.calculateCategoryBreakdown(filteredTransactions, categoryMap)
    }

    val fallbackSliceColors = remember {
        listOf(
            Color(0xFF3B82F6),
            Color(0xFFEC4899),
            Color(0xFFF59E0B),
            Color(0xFF10B981),
            Color(0xFF8B5CF6)
        )
    }

    val donutSlices = remember(categoryBreakdown) {
        if (categoryBreakdown.isEmpty()) {
            emptyList()
        } else {
            val top = categoryBreakdown.take(4).mapIndexed { index, cat ->
                DonutSlice(
                    label = cat.categoryName,
                    amountPaise = cat.totalSpentPaise,
                    percentage = kotlin.math.round(cat.percentage).toInt(),
                    color = parseColorHex(cat.colorHex, fallbackSliceColors[index % fallbackSliceColors.size])
                )
            }
            val rest = categoryBreakdown.drop(4)
            if (rest.isNotEmpty()) {
                val restAmount = rest.sumOf { it.totalSpentPaise }
                val restPct = kotlin.math.round(rest.sumOf { it.percentage }).toInt()
                top + DonutSlice(
                    label = "Others",
                    amountPaise = restAmount,
                    percentage = restPct,
                    color = Color(0xFF14B8A6)
                )
            } else {
                top
            }
        }
    }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RedesignPalette.screenCanvas())
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reports",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RedesignPalette.primaryInk()
                )
                Surface(
                    onClick = onNavigateToCalendar,
                    shape = RoundedCornerShape(12.dp),
                    color = RedesignPalette.pastelBlueSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder()),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("reports_calendar_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Calendar View",
                            tint = RedesignPalette.accentBlue(),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(RedesignPalette.screenCanvas())
                .padding(innerPadding)
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Period Selector Segmented Control: Day, Week, Month, Year
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        listOf("Day", "Week", "Month", "Year").forEach { tab ->
                            val isSel = selectedPeriodTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) RedesignPalette.accentBlue() else Color.Transparent)
                                    .clickable {
                                        selectedPeriodTab = tab
                                        periodOffset = 0
                                    }
                                    .padding(vertical = 10.dp)
                                    .testTag("reports_period_${tab.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab,
                                    color = if (isSel) Color.White else RedesignPalette.secondaryInk(),
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            // 2. Date Selector Bar (Interactive Prev / Picker / Next)
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { showPeriodPickerMenu = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reports_date_selector_bar"),
                        shape = RoundedCornerShape(16.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = RedesignPalette.accentBlue(),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = reportPeriodLabel,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RedesignPalette.primaryInk(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { periodOffset -= 1 },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("reports_prev_period_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronLeft,
                                        contentDescription = "Previous $selectedPeriodTab",
                                        tint = RedesignPalette.primaryInk(),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { if (periodOffset < 0) periodOffset += 1 },
                                    enabled = periodOffset < 0,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("reports_next_period_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Next $selectedPeriodTab",
                                        tint = if (periodOffset < 0) RedesignPalette.primaryInk() else RedesignPalette.secondaryInk().copy(alpha = 0.35f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = showPeriodPickerMenu,
                        onDismissRequest = { showPeriodPickerMenu = false }
                    ) {
                        val quickOffsets = when (selectedPeriodTab) {
                            "Day" -> listOf(0 to "Today", -1 to "Yesterday", -2 to "2 Days Ago")
                            "Week" -> listOf(0 to "This Week", -1 to "Last Week", -2 to "2 Weeks Ago")
                            "Month" -> (0 downTo -5).map { off ->
                                off to YearMonth.now().plusMonths(off.toLong())
                                    .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
                            }
                            else -> (0 downTo -3).map { off ->
                                off to "${LocalDate.now().year + off}"
                            }
                        }
                        quickOffsets.forEach { (off, lbl) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = lbl,
                                        fontWeight = if (periodOffset == off) FontWeight.Bold else FontWeight.Normal,
                                        color = if (periodOffset == off) RedesignPalette.accentBlue() else RedesignPalette.primaryInk()
                                    )
                                },
                                onClick = {
                                    periodOffset = off
                                    showPeriodPickerMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // 3. Financial Summary Cards: Income, Expenses, Net Flow (Pastel 3-up)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportsPastelSummaryCard(
                        title = "Income",
                        amountPaise = periodSummary.totalIncomePaise,
                        icon = Icons.Default.ArrowUpward,
                        accentColor = RedesignPalette.incomeText(),
                        containerColor = RedesignPalette.pastelGreenSurface(),
                        borderColor = RedesignPalette.pastelGreenBorder(),
                        hideAmounts = hideAmounts,
                        testTag = "reports_income_card",
                        modifier = Modifier.weight(1f)
                    )
                    ReportsPastelSummaryCard(
                        title = "Expenses",
                        amountPaise = periodSummary.totalExpensePaise,
                        icon = Icons.Default.ArrowDownward,
                        accentColor = RedesignPalette.expenseText(),
                        containerColor = RedesignPalette.pastelPinkSurface(),
                        borderColor = RedesignPalette.pastelPinkBorder(),
                        hideAmounts = hideAmounts,
                        testTag = "reports_expenses_card",
                        modifier = Modifier.weight(1f)
                    )
                    ReportsPastelSummaryCard(
                        title = "Net Flow",
                        amountPaise = periodSummary.netCashFlowPaise,
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = if (periodSummary.netCashFlowPaise >= 0) RedesignPalette.transferText() else RedesignPalette.expenseText(),
                        containerColor = RedesignPalette.pastelPurpleSurface(),
                        borderColor = RedesignPalette.pastelPurpleBorder(),
                        hideAmounts = hideAmounts,
                        testTag = "reports_net_flow_card",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Spending Breakdown Section (Donut Chart + Legend side-by-side)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Spending Breakdown",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RedesignPalette.primaryInk()
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reports_spending_breakdown_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        shadowElevation = if (isDark) 0.dp else 1.dp
                    ) {
                        if (categoryBreakdown.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 26.dp, horizontal = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(RedesignPalette.pastelBlueSurface()),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.PieChartOutline,
                                        contentDescription = null,
                                        tint = RedesignPalette.accentBlue(),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No Expense Data",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "No expenses recorded for $reportPeriodLabel.",
                                    fontSize = 12.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                RedesignedDonutChart(
                                    slices = donutSlices,
                                    totalPaise = periodSummary.totalExpensePaise,
                                    hideAmounts = hideAmounts,
                                    sizeDp = 144.dp
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    donutSlices.forEach { slice ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(slice.color)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = slice.label,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = RedesignPalette.primaryInk(),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "${slice.percentage}%",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = RedesignPalette.secondaryInk()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Top Spending Categories Section
            if (categoryBreakdown.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = "Top Spending Categories",
                        actionLabel = "See All",
                        onActionClick = onNavigateToCategoryBreakdown,
                        actionTestTag = "reports_see_all_categories_button"
                    )
                }

                items(categoryBreakdown.take(5), key = { "${it.categoryId}_${it.categoryName}" }) { cat ->
                    val col = parseColorHex(cat.colorHex, RedesignPalette.accentBlue())
                    val pctInt = kotlin.math.round(cat.percentage).toInt()
                    Surface(
                        onClick = {
                            cat.categoryId?.let { catId ->
                                onNavigateToCategoryTransactions(catId, reportStartEpoch, reportEndEpoch, reportPeriodLabel)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("top_category_item_${cat.categoryId}"),
                        shape = RoundedCornerShape(18.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        shadowElevation = if (isDark) 0.dp else 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(col.copy(alpha = if (isDark) 0.22f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = getCategoryIcon(cat.iconName),
                                    contentDescription = cat.categoryName,
                                    tint = col,
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = cat.categoryName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedesignPalette.primaryInk(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = CurrencyFormatter.formatRupees(cat.totalSpentPaise, hideAmounts = hideAmounts),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RedesignPalette.primaryInk()
                                    )
                                }

                                Spacer(modifier = Modifier.height(7.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = { (cat.percentage / 100f).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(CircleShape),
                                        color = col,
                                        trackColor = if (isDark) Color(0xFF23304A) else Color(0xFFE7EEF9)
                                    )
                                    Text(
                                        text = "$pctInt%",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = RedesignPalette.secondaryInk()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "View ${cat.categoryName} transactions",
                                tint = RedesignPalette.secondaryInk(),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 6. Bottom Information Card ("Analyze, Plan & Save Better")
            item {
                Surface(
                    onClick = onNavigateToCalendar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reports_insights_info_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, RedesignPalette.pastelPurpleBorder())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        RedesignPalette.pastelBlueSurface(),
                                        RedesignPalette.pastelPurpleSurface()
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReportsAnalyticsIllustration()

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Analyze, Plan & Save Better",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = RedesignPalette.primaryInk()
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Get clear insights into your spending patterns.",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = RedesignPalette.secondaryInk()
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Open Calendar Insights",
                            tint = RedesignPalette.accentBlue(),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsPastelSummaryCard(
    title: String,
    amountPaise: Long,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    hideAmounts: Boolean,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (isMoneyMapDarkTheme()) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = RedesignPalette.secondaryInk(),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = CurrencyFormatter.formatRupees(amountPaise, hideAmounts = hideAmounts),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity> = emptyList(),
    hideAmounts: Boolean,
    onBack: () -> Unit,
    onNavigateToTransactionDetails: (Long) -> Unit
) {
    val isDark = isMoneyMapDarkTheme()
    val today = remember { LocalDate.now() }
    var selectedMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDay by remember { mutableIntStateOf(today.dayOfMonth) }

    // Real interactive filters
    var showFilterDialog by remember { mutableStateOf(false) }
    var selectedTypeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var selectedAccountFilter by remember { mutableStateOf<Long?>(null) }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val daysOfWeek = remember { listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat") }

    val zone = remember { ZoneId.systemDefault() }
    val monthStart = remember(selectedMonth, zone) {
        selectedMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }
    val monthEnd = remember(selectedMonth, zone) {
        selectedMonth.atEndOfMonth().atTime(23, 59, 59, 999_000_000).atZone(zone).toInstant().toEpochMilli()
    }

    val filteredMonthTransactions = remember(transactions, monthStart, monthEnd, selectedTypeFilter, selectedAccountFilter) {
        transactions.filter { tx ->
            val inMonth = tx.dateEpochMillis in monthStart..monthEnd
            val typeMatch = selectedTypeFilter == null || tx.type == selectedTypeFilter
            val accMatch = selectedAccountFilter == null ||
                tx.accountId == selectedAccountFilter ||
                tx.toAccountId == selectedAccountFilter
            inMonth && typeMatch && accMatch
        }
    }

    // Use FinancialCalculator to respect strict MoneyMap rules (transfers excluded from income/expense)
    val periodSummary = remember(filteredMonthTransactions) {
        FinancialCalculator.calculatePeriodSummary(filteredMonthTransactions)
    }

    val daysInMonth = selectedMonth.lengthOfMonth()
    val safeSelectedDay = selectedDay.coerceIn(1, daysInMonth)

    val selectedDayTransactions = remember(filteredMonthTransactions, safeSelectedDay, zone) {
        filteredMonthTransactions
            .filter { tx ->
                Instant.ofEpochMilli(tx.dateEpochMillis).atZone(zone).toLocalDate().dayOfMonth == safeSelectedDay
            }
            .sortedByDescending { it.dateEpochMillis }
    }

    val daySummary = remember(selectedDayTransactions) {
        FinancialCalculator.calculatePeriodSummary(selectedDayTransactions)
    }

    // Precomputed per-day activity flags: (hasIncome, hasExpense, hasTransfer)
    val dayIndicators = remember(filteredMonthTransactions, zone) {
        val map = mutableMapOf<Int, Triple<Boolean, Boolean, Boolean>>()
        filteredMonthTransactions.forEach { tx ->
            val d = Instant.ofEpochMilli(tx.dateEpochMillis).atZone(zone).toLocalDate().dayOfMonth
            val prev = map[d] ?: Triple(false, false, false)
            map[d] = when (tx.type) {
                TransactionType.INCOME -> prev.copy(first = true)
                TransactionType.EXPENSE -> prev.copy(second = true)
                TransactionType.TRANSFER -> prev.copy(third = true)
            }
        }
        map
    }

    // Exact weekday alignment: Sunday = 0, Monday = 1, ..., Saturday = 6
    val calendarCells = remember(selectedMonth) {
        val firstDayOffset = selectedMonth.atDay(1).dayOfWeek.value % 7
        val cells = mutableListOf<Int?>()
        repeat(firstDayOffset) { cells.add(null) }
        for (d in 1..selectedMonth.lengthOfMonth()) cells.add(d)
        while (cells.size % 7 != 0) cells.add(null)
        cells.chunked(7)
    }

    val hasActiveFilter = selectedTypeFilter != null || selectedAccountFilter != null
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.ENGLISH) }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        topBar = {
            Surface(color = RedesignPalette.screenCanvas()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("calendar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RedesignPalette.primaryInk()
                        )
                    }
                    Text(
                        text = "Calendar",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RedesignPalette.primaryInk(),
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        Surface(
                            onClick = { showFilterDialog = true },
                            shape = CircleShape,
                            color = if (hasActiveFilter) RedesignPalette.accentBlue() else RedesignPalette.pastelBlueSurface(),
                            border = BorderStroke(
                                1.dp,
                                if (hasActiveFilter) RedesignPalette.accentBlue() else RedesignPalette.pastelBlueBorder()
                            ),
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("calendar_filter_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FilterAlt,
                                    contentDescription = "Filter calendar transactions",
                                    tint = if (hasActiveFilter) Color.White else RedesignPalette.accentBlue(),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(RedesignPalette.screenCanvas())
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Month Selector Row (< December 2026 >)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val next = selectedMonth.minusMonths(1)
                            selectedMonth = next
                            selectedDay = selectedDay.coerceAtMost(next.lengthOfMonth())
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("calendar_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Previous Month",
                            tint = RedesignPalette.primaryInk()
                        )
                    }

                    Text(
                        text = selectedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = RedesignPalette.primaryInk(),
                        modifier = Modifier.testTag("calendar_month_title")
                    )

                    IconButton(
                        onClick = {
                            val next = selectedMonth.plusMonths(1)
                            selectedMonth = next
                            selectedDay = selectedDay.coerceAtMost(next.lengthOfMonth())
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("calendar_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Next Month",
                            tint = RedesignPalette.primaryInk()
                        )
                    }
                }
            }

            // Active Filter Chips (when applied)
            if (hasActiveFilter) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        selectedTypeFilter?.let { type ->
                            AssistChip(
                                onClick = { selectedTypeFilter = null },
                                label = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 12.sp) },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Clear type filter", modifier = Modifier.size(14.dp)) }
                            )
                        }
                        selectedAccountFilter?.let { accId ->
                            AssistChip(
                                onClick = { selectedAccountFilter = null },
                                label = { Text(accountMap[accId]?.name ?: "Account", fontSize = 12.sp) },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Clear account filter", modifier = Modifier.size(14.dp)) }
                            )
                        }
                    }
                }
            }

            // 2. Three Pastel Summary Cards (Income, Expenses, Net)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalendarMetricPastelCard(
                        title = "Income",
                        amount = CurrencyFormatter.formatRupees(periodSummary.totalIncomePaise, hideAmounts = hideAmounts),
                        icon = Icons.Default.ArrowUpward,
                        accentColor = RedesignPalette.incomeText(),
                        containerColor = RedesignPalette.pastelGreenSurface(),
                        borderColor = RedesignPalette.pastelGreenBorder(),
                        testTag = "calendar_income_card",
                        modifier = Modifier.weight(1f)
                    )
                    CalendarMetricPastelCard(
                        title = "Expenses",
                        amount = CurrencyFormatter.formatRupees(periodSummary.totalExpensePaise, hideAmounts = hideAmounts),
                        icon = Icons.Default.ArrowDownward,
                        accentColor = RedesignPalette.expenseText(),
                        containerColor = RedesignPalette.pastelPinkSurface(),
                        borderColor = RedesignPalette.pastelPinkBorder(),
                        testTag = "calendar_expense_card",
                        modifier = Modifier.weight(1f)
                    )
                    CalendarMetricPastelCard(
                        title = "Net",
                        amount = CurrencyFormatter.formatRupees(periodSummary.netCashFlowPaise, hideAmounts = hideAmounts),
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = if (periodSummary.netCashFlowPaise >= 0) RedesignPalette.transferText() else RedesignPalette.expenseText(),
                        containerColor = RedesignPalette.pastelPurpleSurface(),
                        borderColor = RedesignPalette.pastelPurpleBorder(),
                        testTag = "calendar_net_card",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Rounded White Calendar Grid Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_grid_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    shadowElevation = if (isDark) 0.dp else 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Weekday Headers
                        Row(modifier = Modifier.fillMaxWidth()) {
                            daysOfWeek.forEach { day ->
                                Text(
                                    text = day,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = RedesignPalette.secondaryInk(),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Calendar Weeks
                        calendarCells.forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                week.forEach { dayNumber ->
                                    if (dayNumber == null) {
                                        Spacer(modifier = Modifier.weight(1f).height(46.dp))
                                    } else {
                                        val isSelected = safeSelectedDay == dayNumber
                                        val isToday = selectedMonth == YearMonth.from(today) && dayNumber == today.dayOfMonth
                                        val indicator = dayIndicators[dayNumber]
                                        val hasIncome = indicator?.first == true
                                        val hasExpense = indicator?.second == true
                                        val hasTransfer = indicator?.third == true

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .padding(horizontal = 2.dp, vertical = 1.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    when {
                                                        isSelected -> RedesignPalette.accentBlue()
                                                        isToday -> RedesignPalette.pastelBlueSurface()
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .let { mod ->
                                                    if (isToday && !isSelected) {
                                                        mod.border(1.dp, RedesignPalette.accentBlue().copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                                    } else mod
                                                }
                                                .clickable { selectedDay = dayNumber }
                                                .testTag("calendar_day_$dayNumber"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = "$dayNumber",
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                    color = when {
                                                        isSelected -> Color.White
                                                        isToday -> RedesignPalette.accentBlue()
                                                        else -> RedesignPalette.primaryInk()
                                                    },
                                                    fontSize = 14.sp
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.height(6.dp)
                                                ) {
                                                    if (hasIncome) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) Color(0xFFBBF7D0) else Color(0xFF22C55E))
                                                                .testTag("calendar_dot_income_$dayNumber")
                                                        )
                                                    }
                                                    if (hasExpense) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) Color(0xFFFECACA) else Color(0xFFEF4444))
                                                                .testTag("calendar_dot_expense_$dayNumber")
                                                        )
                                                    }
                                                    if (!hasIncome && !hasExpense && hasTransfer) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) Color.White else RedesignPalette.accentBlue())
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Selected Day Section Header
            item {
                val monthName = selectedMonth.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)
                val dayNet = daySummary.netCashFlowPaise
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transactions on $safeSelectedDay $monthName",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = RedesignPalette.primaryInk(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calendar_selected_day_header")
                    )
                    if (selectedDayTransactions.isNotEmpty() && (daySummary.totalIncomePaise > 0L || daySummary.totalExpensePaise > 0L)) {
                        val sign = if (dayNet > 0L) "+" else if (dayNet < 0L) "-" else ""
                        val netColor = when {
                            dayNet > 0L -> RedesignPalette.incomeText()
                            dayNet < 0L -> RedesignPalette.expenseText()
                            else -> RedesignPalette.secondaryInk()
                        }
                        Text(
                            text = "$sign${CurrencyFormatter.formatRupees(kotlin.math.abs(dayNet), hideAmounts = hideAmounts)}",
                            fontWeight = FontWeight.ExtraBold,
                            color = netColor,
                            fontSize = 15.sp,
                            modifier = Modifier.testTag("calendar_selected_day_total")
                        )
                    }
                }
            }

            // 5. Selected Day Transactions Card
            if (selectedDayTransactions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.EventNote,
                                contentDescription = null,
                                tint = RedesignPalette.secondaryInk().copy(alpha = 0.6f),
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No transactions recorded for this day.",
                                color = RedesignPalette.secondaryInk(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        shadowElevation = if (isDark) 0.dp else 1.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            selectedDayTransactions.forEachIndexed { index, tx ->
                                val cat = categoryMap[tx.categoryId]
                                val acc = accountMap[tx.accountId]
                                RedesignedGroupedTransactionRow(
                                    transaction = tx,
                                    category = cat,
                                    accountName = acc?.name ?: "Account",
                                    formattedTime = timeFormatter.format(Date(tx.dateEpochMillis)),
                                    hideAmounts = hideAmounts,
                                    onClick = { onNavigateToTransactionDetails(tx.id) }
                                )
                                if (index < selectedDayTransactions.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Bottom Track by Calendar Banner
            item {
                RedesignedPromoBanner(
                    title = "Track by Calendar",
                    subtitle = "View your daily transactions and spending patterns easily.",
                    gradientColors = if (isDark) {
                        listOf(Color(0xFF132C24), Color(0xFF1A2540))
                    } else {
                        listOf(Color(0xFFE7F9EE), Color(0xFFEDF4FF))
                    },
                    borderColor = if (isDark) Color(0xFF214A3C) else Color(0xFFD1F0DE),
                    illustration = { CalendarPromoIllustration() },
                    illustrationOnStart = true,
                    testTag = "calendar_promo_banner"
                )
            }
        }
    }

    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Filter Calendar", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Transaction Type", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RedesignPalette.secondaryInk())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            null to "All",
                            TransactionType.EXPENSE to "Expense",
                            TransactionType.INCOME to "Income",
                            TransactionType.TRANSFER to "Transfer"
                        ).forEach { (typeOpt, label) ->
                            FilterChip(
                                selected = selectedTypeFilter == typeOpt,
                                onClick = { selectedTypeFilter = typeOpt },
                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (accounts.isNotEmpty()) {
                        Text("Account", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RedesignPalette.secondaryInk())
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedAccountFilter = null }
                                    .padding(vertical = 8.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selectedAccountFilter == null, onClick = { selectedAccountFilter = null })
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("All Accounts", fontSize = 14.sp)
                            }
                            accounts.forEach { acc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedAccountFilter = acc.id }
                                        .padding(vertical = 8.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = selectedAccountFilter == acc.id, onClick = { selectedAccountFilter = acc.id })
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(acc.name, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilterDialog = false }) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedTypeFilter = null
                        selectedAccountFilter = null
                        showFilterDialog = false
                    }
                ) {
                    Text("Reset")
                }
            }
        )
    }
}

@Composable
private fun CalendarMetricPastelCard(
    title: String,
    amount: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = RedesignPalette.secondaryInk(),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = amount,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun RedesignedGroupedTransactionRow(
    transaction: TransactionEntity,
    category: CategoryEntity?,
    accountName: String,
    formattedTime: String,
    hideAmounts: Boolean,
    onClick: () -> Unit
) {
    val isDark = isMoneyMapDarkTheme()
    val catColor = category?.let { parseColorHex(it.colorHex, MoneyMapBlue) } ?: RedesignPalette.accentBlue()
    val catIcon = category?.iconName?.let { getCategoryIcon(it) } ?: when (transaction.type) {
        TransactionType.INCOME -> Icons.Default.ArrowUpward
        TransactionType.EXPENSE -> Icons.Default.ReceiptLong
        TransactionType.TRANSFER -> Icons.Default.SwapHoriz
    }

    val titleText = transaction.merchantOrPayee.takeIf { it.isNotBlank() }
        ?: category?.name
        ?: transaction.note.takeIf { it.isNotBlank() }
        ?: transaction.type.name.lowercase().replaceFirstChar { it.uppercase() }

    val subtitleParts = buildList {
        val secondary = transaction.note.takeIf { it.isNotBlank() && it != titleText }
            ?: accountName.takeIf { it.isNotBlank() }
        if (secondary != null) add(secondary)
        add(formattedTime)
    }

    val amountPrefix = when (transaction.type) {
        TransactionType.INCOME -> "+"
        TransactionType.EXPENSE -> "-"
        TransactionType.TRANSFER -> ""
    }
    val amountColor = when (transaction.type) {
        TransactionType.INCOME -> RedesignPalette.incomeText()
        TransactionType.EXPENSE -> RedesignPalette.expenseText()
        TransactionType.TRANSFER -> RedesignPalette.transferText()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("tx_row_${transaction.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(catColor.copy(alpha = if (isDark) 0.22f else 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = catIcon,
                contentDescription = null,
                tint = catColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = RedesignPalette.primaryInk(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitleParts.joinToString(" • "),
                fontSize = 12.sp,
                color = RedesignPalette.secondaryInk(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "$amountPrefix${CurrencyFormatter.formatRupees(transaction.amountPaise, hideAmounts = hideAmounts)}",
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = amountColor,
            maxLines = 1
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    budgets: List<BudgetEntity> = emptyList(),
    accounts: List<AccountEntity> = emptyList(),
    categories: List<CategoryEntity> = emptyList(),
    transactions: List<TransactionEntity> = emptyList(),
    hideAmounts: Boolean,
    onSaveBudget: (BudgetEntity) -> Unit = {},
    onUpdateBudget: (BudgetEntity) -> Unit = {},
    onDeleteBudget: (BudgetEntity) -> Unit = {},
    onBack: () -> Unit
) {
    val isDark = isMoneyMapDarkTheme()
    val accent = RedesignPalette.accentBlue()
    val zone = remember { ZoneId.systemDefault() }
    val monthLabelFormatter = remember { DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH) }

    var showAddEditDialog by remember { mutableStateOf(false) }
    var budgetToEdit by remember { mutableStateOf<BudgetEntity?>(null) }
    var budgetToDelete by remember { mutableStateOf<BudgetEntity?>(null) }
    var selectedMonth by remember { mutableStateOf(YearMonth.now()) }
    var monthMenuExpanded by remember { mutableStateOf(false) }
    var showAllPeriodsOverride by remember { mutableStateOf(false) }

    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val expenseCategories = remember(categories) {
        categories.filter { it.type == TransactionType.EXPENSE && !it.isArchived }
    }

    // Build month selector options from current month, recent months, and any months present in saved budgets
    val availableMonths = remember(budgets, zone) {
        val set = linkedSetOf<YearMonth>()
        val nowYm = YearMonth.now()
        set.add(nowYm)
        for (i in 1..6) {
            set.add(nowYm.minusMonths(i.toLong()))
        }
        set.add(nowYm.plusMonths(1))
        budgets.forEach { b ->
            val parsedYm = try {
                if (b.monthYear.isNotBlank()) YearMonth.parse(b.monthYear) else null
            } catch (_: Exception) {
                null
            }
            if (parsedYm != null) set.add(parsedYm)
            if (b.startDateEpochMillis > 0L) {
                val startYm = YearMonth.from(Instant.ofEpochMilli(b.startDateEpochMillis).atZone(zone).toLocalDate())
                set.add(startYm)
            }
        }
        set.sortedDescending()
    }

    // Budgets belonging to or overlapping the selected month (or all if user opted to show all)
    val monthStartMillis = remember(selectedMonth, zone) {
        selectedMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }
    val monthEndMillis = remember(selectedMonth, zone) {
        selectedMonth.atEndOfMonth().atTime(23, 59, 59, 999_000_000).atZone(zone).toInstant().toEpochMilli()
    }

    val budgetsForSelectedMonth = remember(budgets, selectedMonth, monthStartMillis, monthEndMillis) {
        val ymStr = selectedMonth.toString()
        budgets.filter { b ->
            if (b.startDateEpochMillis > 0L && b.endDateEpochMillis > 0L) {
                b.startDateEpochMillis <= monthEndMillis && b.endDateEpochMillis >= monthStartMillis
            } else {
                b.monthYear.isBlank() || b.monthYear == ymStr
            }
        }
    }

    val displayedBudgets = remember(budgets, budgetsForSelectedMonth, showAllPeriodsOverride) {
        if (showAllPeriodsOverride) budgets else budgetsForSelectedMonth
    }

    val budgetSpendingPairs = remember(displayedBudgets, transactions) {
        displayedBudgets.map { b ->
            b to FinancialCalculator.calculateBudgetSpending(b, transactions)
        }.sortedWith(
            compareBy<Pair<BudgetEntity, BudgetSpendingResult>> {
                when (it.second.status) {
                    "ACTIVE" -> 0
                    "UPCOMING" -> 1
                    else -> 2
                }
            }.thenBy { it.first.name.lowercase() }
        )
    }

    // Monthly Overview aggregates across displayed budgets (using real transaction calculations, excluding transfers)
    val totalBudgetLimitPaise = remember(budgetSpendingPairs) {
        budgetSpendingPairs.sumOf { it.second.limitPaise }
    }
    val totalBudgetSpentPaise = remember(budgetSpendingPairs) {
        budgetSpendingPairs.sumOf { it.second.spentPaise }
    }
    val totalRemainingPaise = totalBudgetLimitPaise - totalBudgetSpentPaise
    val overallUsageFraction = if (totalBudgetLimitPaise > 0L) {
        (totalBudgetSpentPaise.toFloat() / totalBudgetLimitPaise.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val overallUsagePct = if (totalBudgetLimitPaise > 0L) {
        ((totalBudgetSpentPaise.toDouble() / totalBudgetLimitPaise.toDouble()) * 100.0).toInt().coerceAtLeast(0)
    } else 0
    val overallBarColor = when {
        totalBudgetLimitPaise > 0L && totalBudgetSpentPaise > totalBudgetLimitPaise -> RedesignPalette.expenseText()
        overallUsageFraction >= 0.8f -> Color(0xFFF59E0B)
        else -> Color(0xFF16A34A)
    }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            RedesignedScreenTopBar(
                title = "Budget Management",
                onBack = onBack,
                backTestTag = "budgets_back_button",
                actions = {
                    IconButton(
                        onClick = {
                            budgetToEdit = null
                            showAddEditDialog = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("add_budget_top_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Budget",
                            tint = accent
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(RedesignPalette.screenCanvas())
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Plan Your Spending Hero Banner
            item {
                RedesignedPromoBanner(
                    title = "Plan Your Spending\nStay in Control! \uD83C\uDFAF",
                    subtitle = "Set monthly budgets, track spending and avoid overspending.",
                    gradientColors = if (isDark) {
                        listOf(Color(0xFF211C3B), Color(0xFF142442))
                    } else {
                        listOf(Color(0xFFF3EEFF), Color(0xFFEAF3FF))
                    },
                    borderColor = RedesignPalette.pastelPurpleBorder(),
                    illustration = { BudgetCalendarCoinsIllustration() },
                    illustrationOnStart = false,
                    testTag = "budgets_hero_banner"
                )
            }

            // 2. This Month Overview Summary Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budgets_overview_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    shadowElevation = if (isDark) 0.dp else 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Header row + interactive Month selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = if (showAllPeriodsOverride) "All Budgets Overview" else "This Month Overview",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RedesignPalette.primaryInk()
                                )
                            }

                            Box {
                                Surface(
                                    onClick = { monthMenuExpanded = true },
                                    shape = RoundedCornerShape(50),
                                    color = RedesignPalette.pastelBlueSurface(),
                                    border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder()),
                                    modifier = Modifier.testTag("budget_month_selector")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = if (showAllPeriodsOverride) "All Months" else selectedMonth.format(monthLabelFormatter),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Select Month",
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = monthMenuExpanded,
                                    onDismissRequest = { monthMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Months (${budgets.size})") },
                                        onClick = {
                                            showAllPeriodsOverride = true
                                            monthMenuExpanded = false
                                        }
                                    )
                                    HorizontalDivider()
                                    availableMonths.forEach { ym ->
                                        DropdownMenuItem(
                                            text = { Text(ym.format(monthLabelFormatter)) },
                                            onClick = {
                                                selectedMonth = ym
                                                showAllPeriodsOverride = false
                                                monthMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // 3 Pastel Metric Columns: Budget / Spent / Remaining
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BudgetOverviewMetricBox(
                                icon = Icons.Default.AccountBalanceWallet,
                                iconTint = RedesignPalette.incomeText(),
                                containerColor = RedesignPalette.pastelGreenSurface(),
                                borderColor = RedesignPalette.pastelGreenBorder(),
                                label = "Budget",
                                amountText = CurrencyFormatter.formatRupees(totalBudgetLimitPaise, hideAmounts = hideAmounts),
                                amountColor = RedesignPalette.incomeText(),
                                testTag = "budget_overview_limit",
                                modifier = Modifier.weight(1f)
                            )
                            BudgetOverviewMetricBox(
                                icon = Icons.Default.LocalOffer,
                                iconTint = RedesignPalette.expenseText(),
                                containerColor = RedesignPalette.pastelPinkSurface(),
                                borderColor = RedesignPalette.pastelPinkBorder(),
                                label = "Spent",
                                amountText = CurrencyFormatter.formatRupees(totalBudgetSpentPaise, hideAmounts = hideAmounts),
                                amountColor = RedesignPalette.expenseText(),
                                testTag = "budget_overview_spent",
                                modifier = Modifier.weight(1f)
                            )
                            BudgetOverviewMetricBox(
                                icon = Icons.Default.PieChart,
                                iconTint = RedesignPalette.transferText(),
                                containerColor = RedesignPalette.pastelPurpleSurface(),
                                borderColor = RedesignPalette.pastelPurpleBorder(),
                                label = if (totalRemainingPaise < 0L) "Over" else "Remaining",
                                amountText = CurrencyFormatter.formatRupees(
                                    kotlin.math.abs(totalRemainingPaise),
                                    hideAmounts = hideAmounts
                                ),
                                amountColor = if (totalRemainingPaise < 0L) RedesignPalette.expenseText() else RedesignPalette.transferText(),
                                testTag = "budget_overview_remaining",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Overall Progress Bar + Percentage Used
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { overallUsageFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = overallBarColor,
                                trackColor = RedesignPalette.cardBorder()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "$overallUsagePct% used",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RedesignPalette.secondaryInk(),
                                    modifier = Modifier.testTag("budget_overview_percent")
                                )
                            }
                        }
                    }
                }
            }

            // 3. Section Header: Your Budgets (N)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Budgets (${budgetSpendingPairs.size})",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RedesignPalette.primaryInk(),
                        modifier = Modifier.testTag("your_budgets_header")
                    )
                    if (!showAllPeriodsOverride && budgets.size > budgetsForSelectedMonth.size) {
                        TextButton(
                            onClick = { showAllPeriodsOverride = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Show All (${budgets.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }

            // 4. Budget List or Empty State
            if (budgetSpendingPairs.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("empty_budgets_screen_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Savings,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(46.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (budgets.isEmpty()) "No Budgets Set" else "No Budgets in ${selectedMonth.format(monthLabelFormatter)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = RedesignPalette.primaryInk()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Create spending limits for all accounts, individual bank accounts, or specific expense categories.",
                                fontSize = 12.sp,
                                color = RedesignPalette.secondaryInk(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    budgetToEdit = null
                                    showAddEditDialog = true
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                modifier = Modifier.testTag("create_budget_empty_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Budget", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(budgetSpendingPairs, key = { it.first.id }) { (b, spendingResult) ->
                    val limitPaise = spendingResult.limitPaise
                    val spentPaise = spendingResult.spentPaise
                    val usageFraction = spendingResult.usageFraction
                    val usagePct = spendingResult.usagePercentage
                    val isOverBudget = spendingResult.isOverBudget
                    val isApproaching = spendingResult.isApproaching
                    val status = spendingResult.status

                    val progressColor = when {
                        isOverBudget -> RedesignPalette.expenseText()
                        isApproaching -> Color(0xFFF59E0B)
                        else -> accent
                    }

                    val cat = b.categoryId?.let { categoryMap[it] }
                    val iconColor = cat?.let { parseColorHex(it.colorHex, accent) } ?: accent
                    val iconVector = when {
                        cat != null -> getCategoryIcon(cat.iconName)
                        b.scope == "ACCOUNT" -> Icons.Default.AccountBalance
                        else -> Icons.Default.AccountBalanceWallet
                    }
                    val scopeTag = when (b.scope) {
                        "ACCOUNT" -> accountMap[b.accountId]?.name ?: "Bank Account"
                        "CATEGORY" -> cat?.name ?: "Category"
                        "ACCOUNT_CATEGORY" -> "${accountMap[b.accountId]?.name ?: "Account"} • ${cat?.name ?: "Category"}"
                        else -> "All Accounts"
                    }

                    val (statusBg, statusFg) = when (status) {
                        "ACTIVE" -> RedesignPalette.pastelGreenSurface() to RedesignPalette.incomeText()
                        "UPCOMING" -> RedesignPalette.pastelPeachSurface() to Color(0xFFD97706)
                        else -> (if (isDark) Color(0xFF1F2937) else Color(0xFFF1F5F9)) to RedesignPalette.secondaryInk()
                    }

                    Surface(
                        onClick = {
                            budgetToEdit = b
                            showAddEditDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_card_${b.id}"),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        shadowElevation = if (isDark) 0.dp else 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(iconColor.copy(alpha = if (isDark) 0.22f else 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = b.name,
                                        tint = iconColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = b.name.ifBlank { scopeTag },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = RedesignPalette.primaryInk(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${spendingResult.dateRangeLabel} • $scopeTag",
                                        fontSize = 12.sp,
                                        color = RedesignPalette.secondaryInk(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = statusBg
                                ) {
                                    Text(
                                        text = status.lowercase().replaceFirstChar { it.uppercase() },
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusFg
                                    )
                                }
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Edit Budget",
                                    tint = RedesignPalette.secondaryInk(),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${CurrencyFormatter.formatRupees(spentPaise, hideAmounts = hideAmounts)} of ${CurrencyFormatter.formatRupees(limitPaise, hideAmounts = hideAmounts)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOverBudget) RedesignPalette.expenseText() else RedesignPalette.primaryInk()
                                )
                                Text(
                                    text = "$usagePct%",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isOverBudget) RedesignPalette.expenseText() else RedesignPalette.secondaryInk()
                                )
                            }

                            LinearProgressIndicator(
                                progress = { usageFraction.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = progressColor,
                                trackColor = RedesignPalette.cardBorder()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isOverBudget) {
                                        "Over by ${CurrencyFormatter.formatRupees(-spendingResult.remainingPaise, hideAmounts = hideAmounts)}"
                                    } else {
                                        "Remaining ${CurrencyFormatter.formatRupees(spendingResult.remainingPaise, hideAmounts = hideAmounts)}"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isOverBudget) RedesignPalette.expenseText() else RedesignPalette.incomeText()
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        onClick = {
                                            budgetToEdit = b
                                            showAddEditDialog = true
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("edit_budget_button_${b.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Budget",
                                            tint = accent,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { budgetToDelete = b },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("delete_budget_button_${b.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete Budget",
                                            tint = RedesignPalette.expenseText(),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Create a New Budget Bottom Promo Card
            item {
                Surface(
                    onClick = {
                        budgetToEdit = null
                        showAddEditDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_new_budget_promo_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = RedesignPalette.pastelBlueSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TargetGoalIllustration(modifier = Modifier.size(54.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Create a New Budget",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = RedesignPalette.primaryInk()
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Set limits for any category and manage your expenses better.",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = RedesignPalette.secondaryInk()
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Create a New Budget",
                            tint = accent
                        )
                    }
                }
            }
        }
    }

    // Add / Edit Budget Dialog
    if (showAddEditDialog) {
        BudgetFormDialog(
            initialBudget = budgetToEdit,
            accounts = accounts,
            categories = expenseCategories,
            onDismiss = { showAddEditDialog = false },
            onConfirm = { budget ->
                if (budgetToEdit == null) {
                    onSaveBudget(budget)
                } else {
                    onUpdateBudget(budget)
                }
                showAddEditDialog = false
            }
        )
    }

    // Delete Confirmation Dialog
    if (budgetToDelete != null) {
        val target = budgetToDelete!!
        AlertDialog(
            onDismissRequest = { budgetToDelete = null },
            title = { Text("Delete Budget", fontWeight = FontWeight.Bold) },
            text = {
                Text("Are you sure you want to delete budget '${target.name.ifBlank { "Monthly Budget" }}'?\n\nYour saved transactions and account records will remain intact.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBudget(target)
                        budgetToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoneyMapRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_delete_budget_button")
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { budgetToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BudgetOverviewMetricBox(
    icon: ImageVector,
    iconTint: Color,
    containerColor: Color,
    borderColor: Color,
    label: String,
    amountText: String,
    amountColor: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = RedesignPalette.secondaryInk(),
                maxLines = 1
            )
            Text(
                text = amountText,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = amountColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BudgetFormDialog(
    initialBudget: BudgetEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (BudgetEntity) -> Unit
) {
    var nameInput by remember { mutableStateOf(initialBudget?.name ?: "Monthly Budget") }
    var limitInput by remember {
        mutableStateOf(
            if (initialBudget != null && initialBudget.effectiveLimitPaise > 0L)
                (initialBudget.effectiveLimitPaise / 100L).toString()
            else ""
        )
    }
    var selectedScope by remember { mutableStateOf(initialBudget?.scope ?: "ALL_ACCOUNTS") }
    var selectedAccountId by remember { mutableStateOf(initialBudget?.accountId ?: accounts.firstOrNull()?.id) }
    var selectedCategoryId by remember { mutableStateOf(initialBudget?.categoryId ?: categories.firstOrNull()?.id) }
    var selectedMonthYear by remember { mutableStateOf(initialBudget?.monthYear ?: YearMonth.now().toString()) }
    var startDateEpochMillis by remember {
        mutableStateOf(
            if (initialBudget != null && initialBudget.startDateEpochMillis > 0L) {
                initialBudget.startDateEpochMillis
            } else {
                val ym = try { YearMonth.parse(initialBudget?.monthYear ?: YearMonth.now().toString()) } catch (e: Exception) { YearMonth.now() }
                ym.atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        )
    }
    var endDateEpochMillis by remember {
        mutableStateOf(
            if (initialBudget != null && initialBudget.endDateEpochMillis > 0L) {
                initialBudget.endDateEpochMillis
            } else {
                val ym = try { YearMonth.parse(initialBudget?.monthYear ?: YearMonth.now().toString()) } catch (e: Exception) { YearMonth.now() }
                ym.atEndOfMonth().atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        )
    }

    var accountExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH) }
    val startDateString = remember(startDateEpochMillis) {
        Instant.ofEpochMilli(startDateEpochMillis).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormatter)
    }
    val endDateString = remember(endDateEpochMillis) {
        Instant.ofEpochMilli(endDateEpochMillis).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormatter)
    }
    val isDateRangeValid = endDateEpochMillis >= startDateEpochMillis

    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surface,
        onDismissRequest = onDismiss,
        title = { Text(if (initialBudget == null) "Create Budget" else "Edit Budget", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Name Field
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Budget Name") },
                    placeholder = { Text("e.g. Monthly Limit") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_name_input")
                )

                // Limit Field
                OutlinedTextField(
                    value = limitInput,
                    onValueChange = { limitInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Spending Limit (₹)") },
                    placeholder = { Text("e.g. 20000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_limit_input")
                )

                // Budget Dates: Start & End Date Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedCard(
                        onClick = { showStartDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("budget_start_date_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Start Date", fontSize = 11.sp, color = TextSecondary)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(startDateString, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            }
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Select Start Date", tint = MoneyMapBlue, modifier = Modifier.size(18.dp))
                        }
                    }

                    OutlinedCard(
                        onClick = { showEndDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("budget_end_date_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("End Date", fontSize = 11.sp, color = TextSecondary)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(endDateString, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            }
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Select End Date", tint = MoneyMapBlue, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (!isDateRangeValid) {
                    Text(
                        text = "End date must be on or after start date",
                        color = MoneyMapRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Scope Selector Chips with FlowRow for wrapping
                Text("Budget Scope", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL_ACCOUNTS" to "All Accounts",
                        "ACCOUNT" to "Bank Account",
                        "CATEGORY" to "Category",
                        "ACCOUNT_CATEGORY" to "Bank + Category"
                    ).forEach { (scopeKey, label) ->
                        val isSel = selectedScope == scopeKey
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedScope = scopeKey },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }

                // Account Selector Dropdown
                if (selectedScope == "ACCOUNT" || selectedScope == "ACCOUNT_CATEGORY") {
                    val selAcc = accounts.find { it.id == selectedAccountId }
                    OutlinedButton(
                        onClick = { accountExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Account: ${selAcc?.name ?: "Select Account"}", fontSize = 13.sp)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(
                        expanded = accountExpanded,
                        onDismissRequest = { accountExpanded = false }
                    ) {
                        accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(acc.name) },
                                onClick = {
                                    selectedAccountId = acc.id
                                    accountExpanded = false
                                }
                            )
                        }
                    }
                }

                // Category Selector Dropdown
                if (selectedScope == "CATEGORY" || selectedScope == "ACCOUNT_CATEGORY") {
                    val selCat = categories.find { it.id == selectedCategoryId }
                    OutlinedButton(
                        onClick = { categoryExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Category: ${selCat?.name ?: "Select Category"}", fontSize = 13.sp)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val parsedLimit = CurrencyFormatter.parseInputToPaise(limitInput)
            val canSave = parsedLimit > 0L && isDateRangeValid
            Button(
                onClick = {
                    if (canSave) {
                        val budget = BudgetEntity(
                            id = initialBudget?.id ?: 0L,
                            name = nameInput.ifBlank { "Monthly Budget" },
                            monthYear = selectedMonthYear,
                            period = "MONTHLY",
                            amountLimitPaise = parsedLimit,
                            scope = selectedScope,
                            accountId = if (selectedScope == "ACCOUNT" || selectedScope == "ACCOUNT_CATEGORY") selectedAccountId else null,
                            categoryId = if (selectedScope == "CATEGORY" || selectedScope == "ACCOUNT_CATEGORY") selectedCategoryId else null,
                            startDateEpochMillis = startDateEpochMillis,
                            endDateEpochMillis = endDateEpochMillis,
                            createdAt = initialBudget?.createdAt ?: System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis(),
                            totalLimitPaise = parsedLimit
                        )
                        onConfirm(budget)
                    }
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = MoneyMapNavy),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("save_budget_dialog_button")
            ) {
                Text("Save Budget")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showStartDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = startDateEpochMillis)
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            startDateEpochMillis = millis
                        }
                        showStartDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showEndDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = endDateEpochMillis)
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            endDateEpochMillis = millis
                        }
                        showEndDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private enum class CategorySortOrder(val label: String) {
    NEWEST("Newest First"),
    OLDEST("Oldest First"),
    HIGHEST("Highest Amount"),
    LOWEST("Lowest Amount")
}

/**
 * Filtered Category Transactions List Screen shown when tapping a category card in Reports.
 * Supports both Expense and Income categories, interactive Month/Year switching, and 4-way sorting.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryTransactionsScreen(
    categoryId: Long,
    categoryName: String,
    periodLabel: String,
    startEpochMillis: Long,
    endEpochMillis: Long,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    budgets: List<BudgetEntity> = emptyList(),
    hideAmounts: Boolean,
    onBack: () -> Unit,
    onNavigateToDetails: (Long) -> Unit,
    onNavigateToEditTransaction: ((Long) -> Unit)? = null,
    onDeleteTransaction: ((TransactionEntity) -> Unit)? = null
) {
    val isDark = isMoneyMapDarkTheme()
    val zone = remember { ZoneId.systemDefault() }

    var sortOrder by remember { mutableStateOf(CategorySortOrder.NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var selectedOverrideMonth by remember { mutableStateOf<YearMonth?>(null) }
    var transactionToDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val category = remember(categories, categoryId) { categories.find { it.id == categoryId } }
    val effectiveType = category?.type ?: TransactionType.EXPENSE
    val isIncomeCategory = effectiveType == TransactionType.INCOME
    val catColor = category?.let { parseColorHex(it.colorHex, MoneyMapBlue) } ?: RedesignPalette.accentBlue()
    val catIcon = category?.iconName?.let { getCategoryIcon(it) } ?: Icons.Default.Category
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }

    // Available month options (last 12 months + any months with transactions for this category)
    val availableMonths = remember(transactions, categoryId, startEpochMillis, zone) {
        val months = linkedSetOf<YearMonth>()
        val nowYm = YearMonth.now()
        if (startEpochMillis > 0L) {
            months.add(YearMonth.from(Instant.ofEpochMilli(startEpochMillis).atZone(zone).toLocalDate()))
        }
        for (i in 0..11) {
            months.add(nowYm.minusMonths(i.toLong()))
        }
        transactions.filter { it.categoryId == categoryId }.forEach { tx ->
            months.add(YearMonth.from(Instant.ofEpochMilli(tx.dateEpochMillis).atZone(zone).toLocalDate()))
        }
        months.sortedDescending()
    }

    val activeRange = remember(selectedOverrideMonth, startEpochMillis, endEpochMillis, periodLabel, zone) {
        val override = selectedOverrideMonth
        if (override != null) {
            val mStart = override.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val mEnd = override.atEndOfMonth().atTime(23, 59, 59, 999_000_000).atZone(zone).toInstant().toEpochMilli()
            val label = override.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))
            Triple(mStart, mEnd, label)
        } else {
            Triple(startEpochMillis, endEpochMillis, periodLabel)
        }
    }

    val activeStart = activeRange.first
    val activeEnd = activeRange.second
    val activePeriodLabel = activeRange.third

    val filteredTransactions = remember(transactions, categoryId, effectiveType, activeStart, activeEnd) {
        transactions.filter { tx ->
            tx.categoryId == categoryId &&
                tx.type == effectiveType &&
                tx.dateEpochMillis in activeStart..activeEnd
        }
    }

    val totalPeriodTypePaise = remember(transactions, effectiveType, activeStart, activeEnd) {
        transactions
            .filter { it.type == effectiveType && it.dateEpochMillis in activeStart..activeEnd }
            .sumOf { it.amountPaise }
    }

    val sortedTransactions = remember(filteredTransactions, sortOrder) {
        when (sortOrder) {
            CategorySortOrder.NEWEST -> filteredTransactions.sortedByDescending { it.dateEpochMillis }
            CategorySortOrder.OLDEST -> filteredTransactions.sortedBy { it.dateEpochMillis }
            CategorySortOrder.HIGHEST -> filteredTransactions.sortedByDescending { it.amountPaise }
            CategorySortOrder.LOWEST -> filteredTransactions.sortedBy { it.amountPaise }
        }
    }

    val totalAmountPaise = remember(filteredTransactions) {
        filteredTransactions.sumOf { it.amountPaise }
    }

    val averageAmountPaise = remember(filteredTransactions, totalAmountPaise) {
        if (filteredTransactions.isNotEmpty()) totalAmountPaise / filteredTransactions.size else 0L
    }

    // Matching category budget (only for expense categories)
    val matchingBudget = remember(budgets, categoryId, isIncomeCategory) {
        if (isIncomeCategory) null
        else budgets.find { b ->
            (b.scope == "CATEGORY" || b.scope == "ACCOUNT_CATEGORY") && b.categoryId == categoryId
        }
    }

    val budgetLimitPaise = matchingBudget?.amountLimitPaise ?: 0L
    val budgetUsagePct = if (budgetLimitPaise > 0L) {
        ((totalAmountPaise.toDouble() / budgetLimitPaise.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else 0

    val periodSharePct = if (totalPeriodTypePaise > 0L) {
        ((totalAmountPaise.toDouble() / totalPeriodTypePaise.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else 0

    val progressFraction = when {
        budgetLimitPaise > 0L -> (totalAmountPaise.toFloat() / budgetLimitPaise.toFloat()).coerceIn(0f, 1f)
        totalPeriodTypePaise > 0L -> (totalAmountPaise.toFloat() / totalPeriodTypePaise.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    // Date grouping
    val groupedTransactions = remember(sortedTransactions) {
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        sortedTransactions.groupBy { fmt.format(Date(it.dateEpochMillis)) }
    }
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.ENGLISH) }

    val metricAccentColor = if (isIncomeCategory) RedesignPalette.incomeText() else RedesignPalette.expenseText()
    val badgeBgColor = if (isIncomeCategory) RedesignPalette.pastelGreenSurface() else RedesignPalette.pastelPinkSurface()
    val badgeBorderColor = if (isIncomeCategory) RedesignPalette.pastelGreenBorder() else RedesignPalette.pastelPinkBorder()

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        topBar = {
            Surface(color = RedesignPalette.screenCanvas()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("category_tx_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RedesignPalette.primaryInk()
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = categoryName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RedesignPalette.primaryInk(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Transactions",
                            fontSize = 12.sp,
                            color = RedesignPalette.secondaryInk()
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box {
                        Surface(
                            onClick = { showMonthMenu = true },
                            shape = RoundedCornerShape(50),
                            color = RedesignPalette.pastelBlueSurface(),
                            border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder()),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("category_period_selector")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Change month",
                                    tint = RedesignPalette.accentBlue(),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = activePeriodLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RedesignPalette.accentBlue(),
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = RedesignPalette.accentBlue(),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showMonthMenu,
                            onDismissRequest = { showMonthMenu = false }
                        ) {
                            if (selectedOverrideMonth != null) {
                                DropdownMenuItem(
                                    text = { Text("Original ($periodLabel)", fontWeight = FontWeight.SemiBold) },
                                    onClick = {
                                        selectedOverrideMonth = null
                                        showMonthMenu = false
                                    }
                                )
                                HorizontalDivider()
                            }
                            availableMonths.forEach { ym ->
                                val ymLabel = ym.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = ymLabel,
                                            fontWeight = if (selectedOverrideMonth == ym) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedOverrideMonth == ym) RedesignPalette.accentBlue() else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        selectedOverrideMonth = ym
                                        showMonthMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(RedesignPalette.screenCanvas())
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Category Summary Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_summary_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    shadowElevation = if (isDark) 0.dp else 2.dp
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        // Top Row: Icon, Name + Subtitle, Type Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(catColor.copy(alpha = if (isDark) 0.24f else 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = catIcon,
                                        contentDescription = null,
                                        tint = catColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = categoryName,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = RedesignPalette.primaryInk(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isIncomeCategory) "Income Category" else "Expense Category",
                                        fontSize = 12.sp,
                                        color = RedesignPalette.secondaryInk()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = badgeBgColor,
                                border = BorderStroke(1.dp, badgeBorderColor)
                            ) {
                                Text(
                                    text = if (isIncomeCategory) "↑ Income" else "↓ Expense",
                                    color = metricAccentColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // 3-Column Metrics Row with Dividers
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isIncomeCategory) "Total Received" else "Total Spent",
                                    fontSize = 11.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = CurrencyFormatter.formatRupees(totalAmountPaise, hideAmounts = hideAmounts),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = metricAccentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("category_total_amount")
                                )
                            }

                            VerticalDivider(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                color = RedesignPalette.cardBorder()
                            )

                            Column(modifier = Modifier.weight(0.85f)) {
                                Text(
                                    text = "Transactions",
                                    fontSize = 11.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${filteredTransactions.size}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = RedesignPalette.primaryInk(),
                                    modifier = Modifier.testTag("category_tx_count")
                                )
                            }

                            VerticalDivider(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                color = RedesignPalette.cardBorder()
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isIncomeCategory) "Average" else "Average Spend",
                                    fontSize = 11.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = CurrencyFormatter.formatRupees(averageAmountPaise, hideAmounts = hideAmounts),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = RedesignPalette.primaryInk(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("category_avg_amount")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Gradient Progress Bar
                        val barGradient = if (isIncomeCategory) {
                            listOf(Color(0xFF34D399), Color(0xFF16A34A))
                        } else {
                            listOf(Color(0xFFFB7185), Color(0xFFE11D48))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFE6ECF7)
                                )
                        ) {
                            if (progressFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(progressFraction)
                                        .clip(RoundedCornerShape(50))
                                        .background(Brush.horizontalGradient(barGradient))
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    budgetLimitPaise > 0L -> "$budgetUsagePct% of Budget"
                                    periodSharePct > 0 -> "Period Total ($periodSharePct% share)"
                                    else -> "Period Total"
                                },
                                fontSize = 12.sp,
                                color = RedesignPalette.secondaryInk(),
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (budgetLimitPaise > 0L) {
                                    "${CurrencyFormatter.formatRupees(totalAmountPaise, hideAmounts = hideAmounts)} / ${CurrencyFormatter.formatRupees(budgetLimitPaise, hideAmounts = hideAmounts)}"
                                } else {
                                    CurrencyFormatter.formatRupees(totalAmountPaise, hideAmounts = hideAmounts)
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = RedesignPalette.primaryInk()
                            )
                        }
                    }
                }
            }

            // 2. Category Insight Banner
            item {
                RedesignedPromoBanner(
                    title = if (isIncomeCategory) "Track Your $categoryName Income" else "Manage Your $categoryName Spending",
                    subtitle = if (isIncomeCategory) {
                        "Review every $categoryName entry and monitor your inflows clearly."
                    } else {
                        "Track your $categoryName transactions and stay in control."
                    },
                    gradientColors = if (isDark) {
                        listOf(Color(0xFF1A2242), Color(0xFF281F44))
                    } else {
                        listOf(Color(0xFFEBF2FF), Color(0xFFF3EBFF))
                    },
                    borderColor = if (isDark) Color(0xFF2E3A68) else Color(0xFFDBE4FF),
                    illustration = { CategoryInsightIllustration() },
                    illustrationOnStart = true,
                    testTag = "category_promo_banner"
                )
            }

            // 3. Transactions Header Row with Count & 4-Way Sort Dropdown
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transactions (${filteredTransactions.size})",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = RedesignPalette.primaryInk()
                    )

                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showSortMenu = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("category_tx_sort_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Sort transactions",
                                modifier = Modifier.size(16.dp),
                                tint = RedesignPalette.accentBlue()
                            )
                            Text(
                                text = sortOrder.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedesignPalette.accentBlue()
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            CategorySortOrder.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (sortOrder == option) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sortOrder == option) RedesignPalette.accentBlue() else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when (option) {
                                                CategorySortOrder.NEWEST -> Icons.Default.ArrowDownward
                                                CategorySortOrder.OLDEST -> Icons.Default.ArrowUpward
                                                CategorySortOrder.HIGHEST -> Icons.Default.TrendingUp
                                                CategorySortOrder.LOWEST -> Icons.Default.TrendingDown
                                            },
                                            contentDescription = null,
                                            tint = if (sortOrder == option) RedesignPalette.accentBlue() else RedesignPalette.secondaryInk()
                                        )
                                    },
                                    onClick = {
                                        sortOrder = option
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Date-Grouped Transaction List
            if (sortedTransactions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_empty_state"),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = null,
                                tint = RedesignPalette.secondaryInk().copy(alpha = 0.6f),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No Transactions Found",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = RedesignPalette.primaryInk()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "No $categoryName transactions recorded for $activePeriodLabel.",
                                fontSize = 12.sp,
                                color = RedesignPalette.secondaryInk(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                groupedTransactions.forEach { (dateStr, txList) ->
                    val daySumPaise = txList.sumOf { it.amountPaise }
                    val dayPrefix = if (isIncomeCategory) "+" else "-"
                    item(key = "group_$dateStr") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dateStr,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                Text(
                                    text = "$dayPrefix${CurrencyFormatter.formatRupees(daySumPaise, hideAmounts = hideAmounts)}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = metricAccentColor
                                )
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = RedesignPalette.cardSurface(),
                                border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                                shadowElevation = if (isDark) 0.dp else 1.dp
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    txList.forEachIndexed { index, tx ->
                                        val acc = accountMap[tx.accountId]
                                        RedesignedGroupedTransactionRow(
                                            transaction = tx,
                                            category = category,
                                            accountName = acc?.name ?: "",
                                            formattedTime = timeFormatter.format(Date(tx.dateEpochMillis)),
                                            hideAmounts = hideAmounts,
                                            onClick = { onNavigateToDetails(tx.id) }
                                        )
                                        if (index < txList.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (transactionToDelete != null && onDeleteTransaction != null) {
        DeleteTransactionConfirmationDialog(
            transaction = transactionToDelete,
            onDismiss = { transactionToDelete = null },
            onConfirm = { tx -> onDeleteTransaction(tx) }
        )
    }
}

