package com.thecorporatedeveloper.moneymap.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thecorporatedeveloper.moneymap.R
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HomePromoSlide(
    val title: String,
    val subtitle: String,
    val type: String
)

private data class DashboardBudgetCardData(
    val budget: BudgetEntity,
    val result: BudgetSpendingResult,
    val scopeLabel: String,
    val category: CategoryEntity?
)

@Composable
fun DashboardScreen(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity> = emptyList(),
    userName: String = "",
    hideAmounts: Boolean,
    isDataLoaded: Boolean = true,
    onToggleHideAmounts: () -> Unit,
    onNavigateToAddTransaction: () -> Unit,
    onNavigateToAddAccount: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToTransactionDetails: (Long) -> Unit,
    onNavigateToBudgets: () -> Unit,
    onNavigateToSmartEntry: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToEditTransaction: ((Long) -> Unit)? = null,
    onDeleteTransaction: ((TransactionEntity) -> Unit)? = null,
    onNavigateToAddIncome: () -> Unit = onNavigateToAddTransaction,
    onNavigateToAddExpense: () -> Unit = onNavigateToAddTransaction,
    onNavigateToTransfer: () -> Unit = onNavigateToAddTransaction,
    onNavigateToBackup: () -> Unit = onNavigateToSettings,
    onNavigateToPrivacy: () -> Unit = onNavigateToSettings
) {
    var transactionToDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }

    // Total Balance strictly excludes savings accounts
    val totalBalancePaise = remember(accounts, transactions) {
        FinancialCalculator.calculateTotalBalance(accounts, transactions)
    }

    val savingsBalancePaise = remember(accounts, transactions) {
        FinancialCalculator.calculateSavingsBalance(accounts, transactions)
    }

    val recentTransactions = remember(transactions) {
        transactions.take(5)
    }

    val activeBudgetsWithResults = remember(budgets, transactions, accounts, categories) {
        val accMap = accounts.associateBy { it.id }
        val catMap = categories.associateBy { it.id }

        budgets.map { b ->
            val res = FinancialCalculator.calculateBudgetSpending(b, transactions)
            val cat = b.categoryId?.let { catMap[it] }
            val scopeLabel = when (b.scope) {
                "ACCOUNT" -> accMap[b.accountId]?.name ?: "Bank Account"
                "CATEGORY" -> cat?.name ?: "Category"
                "ACCOUNT_CATEGORY" -> "${accMap[b.accountId]?.name ?: "Account"} • ${cat?.name ?: "Category"}"
                else -> "All Accounts"
            }
            DashboardBudgetCardData(b, res, scopeLabel, cat)
        }.sortedWith(
            compareBy<DashboardBudgetCardData> {
                when (it.result.status) {
                    "ACTIVE" -> 0
                    "UPCOMING" -> 1
                    else -> 2
                }
            }.thenBy { it.budget.name }
        )
    }

    val promoSlides = remember {
        listOf(
            HomePromoSlide(
                title = "Track · Budget · Save\nAll in One Place",
                subtitle = "Take control of your money with MoneyMap.",
                type = "BUDGET"
            ),
            HomePromoSlide(
                title = "Scan Receipts & UPI\nin Seconds",
                subtitle = "Use Smart Entry to extract payment details fast.",
                type = "SMART_ENTRY"
            ),
            HomePromoSlide(
                title = "Offline First &\nPrivate by Design",
                subtitle = "Your financial records stay safely on your device.",
                type = "PRIVACY"
            ),
            HomePromoSlide(
                title = "Local Backup &\nSeamless Restore",
                subtitle = "Export and merge your data whenever you need.",
                type = "BACKUP"
            )
        )
    }
    val promoPagerState = rememberPagerState(initialPage = 0, pageCount = { promoSlides.size })
    val isDark = isMoneyMapDarkTheme()
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.ENGLISH) }

    val currentHour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val (greetingBase, greetingEmoji) = when (currentHour) {
        in 5..11 -> "Good morning" to "👋"
        in 12..16 -> "Good afternoon" to "👋"
        in 17..21 -> "Good evening" to "👋"
        else -> "Good night" to "🌙"
    }
    val greetingHeading = if (userName.isNotBlank()) "$greetingBase, $userName!" else "$greetingBase!"

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(RedesignPalette.screenCanvas())
                .padding(innerPadding)
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Top Brand Header: MoneyMap Logo + Wordmark + Smart Entry & Settings
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.moneymap_logo),
                            contentDescription = "MoneyMap Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Text(
                            text = "MoneyMap",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RedesignPalette.primaryInk()
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = onNavigateToSmartEntry,
                            shape = CircleShape,
                            color = RedesignPalette.cardSurface(),
                            border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("smart_entry_icon_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = "Smart Entry",
                                    tint = RedesignPalette.accentBlue(),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = onNavigateToSettings,
                            shape = CircleShape,
                            color = RedesignPalette.cardSurface(),
                            border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("dashboard_settings_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = RedesignPalette.primaryInk(),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Greeting Section with Native Illustration
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = greetingHeading,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = RedesignPalette.primaryInk(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = greetingEmoji, fontSize = 20.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Here's your financial snapshot",
                            fontSize = 13.sp,
                            color = RedesignPalette.secondaryInk(),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    HomeGreetingIllustration()
                }
            }

            // Loading or First-Account Onboarding
            if (!isDataLoaded) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = RedesignPalette.accentBlue())
                    }
                }
            } else if (accounts.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_first_account_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        shadowElevation = if (isDark) 0.dp else 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(RedesignPalette.pastelBlueSurface()),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = RedesignPalette.accentBlue(),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Welcome to MoneyMap",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedesignPalette.primaryInk()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Add your first bank account, cash wallet, or savings account to start tracking.",
                                fontSize = 13.sp,
                                color = RedesignPalette.secondaryInk(),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onNavigateToAddAccount,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RedesignPalette.accentBlue()),
                                modifier = Modifier.testTag("add_first_account_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Your First Account", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 3. Blue Gradient Total Balance Hero Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("total_balance_card"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF154CE8),
                                        Color(0xFF1E63F8),
                                        Color(0xFF2D8CFF)
                                    )
                                )
                            )
                    ) {
                        BalanceHeroWavesOverlay(modifier = Modifier.matchParentSize())

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total Balance",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                IconButton(
                                    onClick = onToggleHideAmounts,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("toggle_balance_visibility_button")
                                ) {
                                    Icon(
                                        imageVector = if (hideAmounts) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle Balance Visibility",
                                        tint = Color.White
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = CurrencyFormatter.formatRupees(totalBalancePaise, hideAmounts = hideAmounts),
                                color = Color.White,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("dashboard_total_balance_amount")
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF0E9F6E).copy(alpha = 0.88f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${accounts.size} Active Account${if (accounts.size == 1) "" else "s"}",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                if (savingsBalancePaise > 0L) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.18f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Savings,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Savings ${CurrencyFormatter.formatRupees(savingsBalancePaise, hideAmounts = hideAmounts)}",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Quick Actions Row: Add Income, Add Expense, Transfer, Smart Entry
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PastelQuickActionTile(
                        label = "Add\nIncome",
                        icon = Icons.Default.ArrowUpward,
                        iconColor = Color(0xFF0D9488),
                        containerColor = RedesignPalette.pastelBlueSurface(),
                        borderColor = RedesignPalette.pastelBlueBorder(),
                        onClick = onNavigateToAddIncome,
                        testTag = "quick_action_add_income",
                        modifier = Modifier.weight(1f)
                    )
                    PastelQuickActionTile(
                        label = "Add\nExpense",
                        icon = Icons.Default.ArrowDownward,
                        iconColor = Color(0xFFE11D48),
                        containerColor = RedesignPalette.pastelPinkSurface(),
                        borderColor = RedesignPalette.pastelPinkBorder(),
                        onClick = onNavigateToAddExpense,
                        testTag = "quick_action_add_expense",
                        modifier = Modifier.weight(1f)
                    )
                    PastelQuickActionTile(
                        label = "Transfer",
                        icon = Icons.AutoMirrored.Filled.CompareArrows,
                        iconColor = Color(0xFF6366F1),
                        containerColor = RedesignPalette.pastelPurpleSurface(),
                        borderColor = RedesignPalette.pastelPurpleBorder(),
                        onClick = onNavigateToTransfer,
                        testTag = "quick_action_transfer",
                        modifier = Modifier.weight(1f)
                    )
                    PastelQuickActionTile(
                        label = "Smart\nEntry",
                        icon = Icons.Default.QrCodeScanner,
                        iconColor = Color(0xFF16A34A),
                        containerColor = RedesignPalette.pastelGreenSurface(),
                        borderColor = RedesignPalette.pastelGreenBorder(),
                        onClick = onNavigateToSmartEntry,
                        testTag = "quick_action_smart_entry",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 5. Promotional / Information Carousel with Pager Dots
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalPager(
                        state = promoPagerState,
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_promo_carousel")
                    ) { pageIndex ->
                        val slide = promoSlides[pageIndex]
                        val (bgStart, bgEnd, borderCol) = when (slide.type) {
                            "SMART_ENTRY" -> Triple(
                                RedesignPalette.pastelGreenSurface(),
                                RedesignPalette.pastelBlueSurface(),
                                RedesignPalette.pastelGreenBorder()
                            )
                            "PRIVACY" -> Triple(
                                RedesignPalette.pastelPurpleSurface(),
                                RedesignPalette.pastelBlueSurface(),
                                RedesignPalette.pastelPurpleBorder()
                            )
                            "BACKUP" -> Triple(
                                RedesignPalette.pastelPeachSurface(),
                                RedesignPalette.pastelBlueSurface(),
                                RedesignPalette.pastelPeachBorder()
                            )
                            else -> Triple(
                                RedesignPalette.pastelBlueSurface(),
                                if (isDark) Color(0xFF1A2C4D) else Color(0xFFDFECFF),
                                RedesignPalette.pastelBlueBorder()
                            )
                        }

                        Surface(
                            onClick = {
                                when (slide.type) {
                                    "BUDGET" -> onNavigateToBudgets()
                                    "SMART_ENTRY" -> onNavigateToSmartEntry()
                                    "PRIVACY" -> onNavigateToPrivacy()
                                    "BACKUP" -> onNavigateToBackup()
                                }
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, borderCol),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.horizontalGradient(listOf(bgStart, bgEnd)))
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slide.title,
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RedesignPalette.primaryInk()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = slide.subtitle,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = RedesignPalette.secondaryInk()
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                when (slide.type) {
                                    "SMART_ENTRY" -> SmartEntryScanIllustration()
                                    "PRIVACY" -> PromoPrivacyShieldIllustration()
                                    "BACKUP" -> PromoBackupIllustration()
                                    else -> PromoChecklistIllustration()
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(promoSlides.size) { idx ->
                            val isSelected = promoPagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(7.dp)
                                    .width(if (isSelected) 18.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) RedesignPalette.accentBlue()
                                        else RedesignPalette.secondaryInk().copy(alpha = 0.25f)
                                    )
                            )
                        }
                    }
                }
            }

            // 6. My Budgets Section (Displays ALL active/applicable budgets)
            item {
                SectionHeaderRow(
                    title = "My Budgets",
                    actionLabel = "See All",
                    onActionClick = onNavigateToBudgets,
                    actionTestTag = "see_all_budgets_button"
                )
            }

            if (activeBudgetsWithResults.isEmpty()) {
                item {
                    Surface(
                        onClick = onNavigateToBudgets,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("empty_budgets_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        shadowElevation = if (isDark) 0.dp else 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(RedesignPalette.pastelPeachSurface()),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PieChart,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Set a Spending Budget",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RedesignPalette.primaryInk()
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Track monthly or category spending limits effortlessly",
                                    fontSize = 12.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Open Budgets",
                                tint = RedesignPalette.secondaryInk()
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(activeBudgetsWithResults, key = { _, item -> item.budget.id }) { _, item ->
                    val b = item.budget
                    val res = item.result
                    val cat = item.category
                    val iconColor = cat?.let { parseColorHex(it.colorHex, RedesignPalette.accentBlue()) }
                        ?: Color(0xFFF59E0B)
                    val iconVector = cat?.let { getCategoryIcon(it.iconName) } ?: Icons.Default.AccountBalanceWallet
                    val progressCol = when {
                        res.isOverBudget -> MoneyMapRed
                        res.isApproaching -> MoneyMapOrange
                        else -> Color(0xFF16A34A)
                    }

                    Surface(
                        onClick = onNavigateToBudgets,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_budget_card_${b.id}"),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        shadowElevation = if (isDark) 0.dp else 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(iconColor.copy(alpha = if (isDark) 0.20f else 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = null,
                                        tint = iconColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = b.name.ifBlank { item.scopeLabel },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedesignPalette.primaryInk(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${CurrencyFormatter.formatRupees(res.spentPaise, hideAmounts)} of ${CurrencyFormatter.formatRupees(res.limitPaise, hideAmounts)}",
                                        fontSize = 12.sp,
                                        color = RedesignPalette.secondaryInk(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
                                    text = "${res.usagePercentage}%",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (res.isOverBudget) MoneyMapRed else RedesignPalette.primaryInk()
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            LinearProgressIndicator(
                                progress = { res.usageFraction.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = progressCol,
                                trackColor = if (isDark) Color(0xFF23304A) else Color(0xFFE7EEF9)
                            )
                        }
                    }
                }
            }

            // 7. Recent Transactions Section (Preserved compact card list)
            item {
                SectionHeaderRow(
                    title = "Recent Transactions",
                    actionLabel = "See All",
                    onActionClick = onNavigateToHistory,
                    actionTestTag = "see_all_transactions_button"
                )
            }

            if (recentTransactions.isEmpty()) {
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
                            Text(
                                text = "No transactions yet",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedesignPalette.primaryInk()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Use the quick actions above or tap + to record your first entry.",
                                fontSize = 12.sp,
                                color = RedesignPalette.secondaryInk(),
                                textAlign = TextAlign.Center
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
                            recentTransactions.forEachIndexed { idx, tx ->
                                val cat = categoryMap[tx.categoryId]
                                val acc = accountMap[tx.accountId]
                                val iconColor = when (tx.type) {
                                    TransactionType.TRANSFER -> RedesignPalette.transferText()
                                    else -> cat?.let { parseColorHex(it.colorHex, RedesignPalette.accentBlue()) }
                                        ?: RedesignPalette.accentBlue()
                                }
                                val iconVector = when (tx.type) {
                                    TransactionType.TRANSFER -> Icons.AutoMirrored.Filled.CompareArrows
                                    else -> cat?.let { getCategoryIcon(it.iconName) } ?: Icons.Default.ReceiptLong
                                }
                                val amountColor = when (tx.type) {
                                    TransactionType.INCOME -> RedesignPalette.incomeText()
                                    TransactionType.EXPENSE -> RedesignPalette.expenseText()
                                    TransactionType.TRANSFER -> RedesignPalette.transferText()
                                }
                                val signedPrefix = when (tx.type) {
                                    TransactionType.INCOME -> "+"
                                    TransactionType.EXPENSE -> "-"
                                    TransactionType.TRANSFER -> ""
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigateToTransactionDetails(tx.id) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("dashboard_recent_tx_${tx.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(iconColor.copy(alpha = if (isDark) 0.20f else 0.13f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconVector,
                                            contentDescription = null,
                                            tint = iconColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tx.merchantOrPayee.ifBlank { cat?.name ?: tx.type.name },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = RedesignPalette.primaryInk(),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        val subText = buildString {
                                            val label = tx.note.ifBlank { acc?.name ?: cat?.name.orEmpty() }
                                            if (label.isNotBlank()) {
                                                append(label)
                                                append(" • ")
                                            }
                                            append(timeFmt.format(Date(tx.dateEpochMillis)))
                                        }
                                        Text(
                                            text = subText,
                                            fontSize = 12.sp,
                                            color = RedesignPalette.secondaryInk(),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Text(
                                        text = if (hideAmounts) "••••" else "$signedPrefix${CurrencyFormatter.formatRupees(tx.amountPaise)}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = amountColor
                                    )
                                }

                                if (idx < recentTransactions.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 14.dp),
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

    if (transactionToDelete != null && onDeleteTransaction != null) {
        DeleteTransactionConfirmationDialog(
            transaction = transactionToDelete,
            onDismiss = { transactionToDelete = null },
            onConfirm = { tx -> onDeleteTransaction(tx) }
        )
    }
}
