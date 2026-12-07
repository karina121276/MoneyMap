package com.thecorporatedeveloper.moneymap.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thecorporatedeveloper.moneymap.core.model.AccountType
import com.thecorporatedeveloper.moneymap.core.model.CurrencyFormatter
import com.thecorporatedeveloper.moneymap.core.model.CurrencyRepository
import com.thecorporatedeveloper.moneymap.core.model.TransactionType
import com.thecorporatedeveloper.moneymap.data.entity.AccountEntity
import com.thecorporatedeveloper.moneymap.data.entity.CategoryEntity
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import com.thecorporatedeveloper.moneymap.domain.FinancialCalculator
import com.thecorporatedeveloper.moneymap.ui.components.*
import com.thecorporatedeveloper.moneymap.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AccountListFilter(val label: String, val tag: String) {
    ALL("All", "accounts_filter_all"),
    BANK("Bank", "accounts_filter_bank"),
    CASH("Cash", "accounts_filter_cash"),
    SAVINGS("Savings", "accounts_filter_savings"),
    OTHER("Other", "accounts_filter_other")
}

@Composable
fun AccountsOverviewScreen(
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity>,
    hideAmounts: Boolean,
    isDataLoaded: Boolean = true,
    onNavigateToAddAccount: () -> Unit,
    onNavigateToAccountDetails: (Long) -> Unit,
    onNavigateToBudgets: () -> Unit,
    onNavigateToAddSavingsAccount: () -> Unit = onNavigateToAddAccount
) {
    val isDark = isMoneyMapDarkTheme()
    var selectedFilter by remember { mutableStateOf(AccountListFilter.ALL) }

    // Total Balance strictly excludes savings accounts
    val totalBalancePaise = remember(accounts, transactions) {
        FinancialCalculator.calculateTotalBalance(accounts, transactions)
    }

    val savingsBalancePaise = remember(accounts, transactions) {
        FinancialCalculator.calculateSavingsBalance(accounts, transactions)
    }

    val bankAccounts = remember(accounts) {
        accounts.filter { !it.isSavingsAccount && it.type == AccountType.BANK }
    }
    val cashAccounts = remember(accounts) {
        accounts.filter { !it.isSavingsAccount && it.type == AccountType.CASH }
    }
    val savingsAccounts = remember(accounts) {
        accounts.filter { it.isSavingsAccount }
    }
    val otherAccounts = remember(accounts) {
        accounts.filter { !it.isSavingsAccount && it.type != AccountType.BANK && it.type != AccountType.CASH }
    }

    val filteredAccounts = remember(selectedFilter, accounts, bankAccounts, cashAccounts, savingsAccounts, otherAccounts) {
        when (selectedFilter) {
            AccountListFilter.ALL -> accounts
            AccountListFilter.BANK -> bankAccounts
            AccountListFilter.CASH -> cashAccounts
            AccountListFilter.SAVINGS -> savingsAccounts
            AccountListFilter.OTHER -> otherAccounts
        }
    }

    val filterChipEntries = remember(accounts, bankAccounts, cashAccounts, savingsAccounts, otherAccounts) {
        buildList {
            add(AccountListFilter.ALL to accounts.size)
            add(AccountListFilter.BANK to bankAccounts.size)
            add(AccountListFilter.CASH to cashAccounts.size)
            add(AccountListFilter.SAVINGS to savingsAccounts.size)
            if (otherAccounts.isNotEmpty()) {
                add(AccountListFilter.OTHER to otherAccounts.size)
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
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Accounts",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RedesignPalette.primaryInk()
                )

                Button(
                    onClick = onNavigateToAddAccount,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RedesignPalette.accentBlue(),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("add_account_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Account",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Add",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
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
            // 1. Indigo-Purple to Blue Gradient Total Balance Card (No fake percentages)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accounts_total_balance_card"),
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
                                        Color(0xFF7058F5),
                                        Color(0xFF6373F8),
                                        Color(0xFF4D89FC)
                                    )
                                )
                            )
                    ) {
                        BalanceHeroWavesOverlay(modifier = Modifier.matchParentSize())

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Total Balance",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.testTag("accounts_headline_title")
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = CurrencyFormatter.formatRupees(totalBalancePaise, hideAmounts = hideAmounts),
                                    color = Color.White,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("accounts_headline_balance")
                                )
                                if (savingsAccounts.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.20f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Savings,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Savings: ${CurrencyFormatter.formatRupees(savingsBalancePaise, hideAmounts = hideAmounts)}",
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

                            Spacer(modifier = Modifier.width(8.dp))
                            AccountsBankIllustration()
                        }
                    }
                }
            }

            // 2. Dynamic Filter Chips: All (N), Bank (N), Cash (N), Savings (N)
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filterChipEntries, key = { it.first.name }) { (filter, count) ->
                        val isSelected = selectedFilter == filter
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) RedesignPalette.accentBlue() else RedesignPalette.cardSurface(),
                            border = if (isSelected) null else BorderStroke(1.dp, RedesignPalette.cardBorder()),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag(filter.tag)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "${filter.label} ($count)",
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else RedesignPalette.primaryInk()
                                )
                            }
                        }
                    }
                }
            }

            // 3. Loading / Empty / Filtered Account List
            if (!isDataLoaded) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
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
                            .testTag("empty_accounts_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MoneySproutIllustration(size = 68.dp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No accounts yet",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedesignPalette.primaryInk()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add your bank accounts, cash wallet, or savings to start tracking your finances.",
                                fontSize = 13.sp,
                                color = RedesignPalette.secondaryInk(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onNavigateToAddAccount,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RedesignPalette.accentBlue())
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Account", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else if (filteredAccounts.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("empty_filtered_accounts_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No ${selectedFilter.label.lowercase()} accounts yet",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedesignPalette.primaryInk()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (selectedFilter == AccountListFilter.SAVINGS) {
                                    "Tap below to create your first savings account."
                                } else {
                                    "Add a new account or switch back to All."
                                },
                                fontSize = 12.sp,
                                color = RedesignPalette.secondaryInk()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            TextButton(onClick = { selectedFilter = AccountListFilter.ALL }) {
                                Text("Show All Accounts", color = RedesignPalette.accentBlue(), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                items(filteredAccounts, key = { it.id }) { acc ->
                    val balancePaise = remember(acc, transactions) {
                        FinancialCalculator.calculateAccountBalance(acc, transactions)
                    }
                    val accColor = parseColorHex(acc.colorHex, RedesignPalette.accentBlue())
                    val icon = getCategoryIcon(acc.iconName)

                    val (cardBg, cardBorder) = when {
                        acc.isSavingsAccount -> RedesignPalette.pastelGreenSurface() to RedesignPalette.pastelGreenBorder()
                        acc.type == AccountType.CASH -> RedesignPalette.pastelPeachSurface() to RedesignPalette.pastelPeachBorder()
                        acc.type == AccountType.BANK -> RedesignPalette.pastelBlueSurface() to RedesignPalette.pastelBlueBorder()
                        else -> RedesignPalette.pastelPurpleSurface() to RedesignPalette.pastelPurpleBorder()
                    }

                    Surface(
                        onClick = { onNavigateToAccountDetails(acc.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_card_${acc.id}"),
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        shadowElevation = if (isDark) 0.dp else 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isDark) accColor.copy(alpha = 0.22f)
                                        else Color.White.copy(alpha = 0.90f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (acc.isSavingsAccount) Icons.Default.Savings else icon,
                                    contentDescription = acc.name,
                                    tint = if (acc.isSavingsAccount) Color(0xFF16A34A) else accColor,
                                    modifier = Modifier.size(23.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = acc.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedesignPalette.primaryInk(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (acc.isSavingsAccount) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFF16A34A).copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "Savings",
                                                color = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                val typeLabel = if (acc.accountNumberMasked.isNotBlank()) {
                                    "${acc.type.displayName} • ${acc.accountNumberMasked}"
                                } else {
                                    acc.type.displayName
                                }
                                Text(
                                    text = typeLabel,
                                    fontSize = 12.sp,
                                    color = RedesignPalette.secondaryInk(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = CurrencyFormatter.formatRupees(balancePaise, hideAmounts = hideAmounts),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (acc.type.isLiability) RedesignPalette.expenseText() else RedesignPalette.primaryInk()
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "View ${acc.name}",
                                tint = RedesignPalette.secondaryInk(),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 4. Savings Account Promotion Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_promo_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = RedesignPalette.pastelGreenSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.pastelGreenBorder()),
                    shadowElevation = if (isDark) 0.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SavingsJarIllustration()

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Start Saving Today! 🌱",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = RedesignPalette.primaryInk()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Create a savings account and grow your money for future goals.",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = RedesignPalette.secondaryInk()
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onNavigateToAddSavingsAccount,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF0E9F6E),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("add_savings_account_button")
                            ) {
                                Text(
                                    text = "Add Savings Account",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun maskAccountNumberSafely(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    val digits = trimmed.filter { it.isDigit() }
    return if (digits.length > 4) {
        "•••• ${digits.takeLast(4)}"
    } else if (trimmed.contains("*") || trimmed.contains("•")) {
        trimmed
    } else if (digits.isNotEmpty()) {
        "•••• $digits"
    } else {
        trimmed
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailsScreen(
    account: AccountEntity,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    hideAmounts: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onNavigateToAddMoney: () -> Unit,
    onNavigateToTransfer: () -> Unit,
    onNavigateToStatement: () -> Unit = {},
    onNavigateToTransactionDetails: (Long) -> Unit,
    onNavigateToEditTransaction: ((Long) -> Unit)? = null,
    onDeleteTransaction: ((TransactionEntity) -> Unit)? = null,
    onToggleHideAmounts: (() -> Unit)? = null,
    onNavigateToAddExpense: (() -> Unit)? = null,
    onNavigateToSeeAllTransactions: (() -> Unit)? = null,
    onDeleteAccount: ((AccountEntity) -> Unit)? = null
) {
    val isDark = isMoneyMapDarkTheme()
    var transactionToDelete by remember { mutableStateOf<TransactionEntity?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showAllTransactionsInline by remember { mutableStateOf(false) }
    var localHideBalance by remember(hideAmounts) { mutableStateOf(hideAmounts) }

    val effectiveHide = if (onToggleHideAmounts != null) hideAmounts else localHideBalance

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val balancePaise = remember(account, transactions) {
        FinancialCalculator.calculateAccountBalance(account, transactions)
    }

    val accTransactions = remember(transactions, account.id) {
        transactions
            .filter { it.accountId == account.id || it.toAccountId == account.id }
            .sortedByDescending { it.dateEpochMillis }
    }

    val displayedTransactions = remember(accTransactions, showAllTransactionsInline) {
        if (showAllTransactionsInline) accTransactions else accTransactions.take(5)
    }

    val maskedDisplay = remember(account.accountNumberMasked) {
        maskAccountNumberSafely(account.accountNumberMasked)
    }
    val headerSubtitle = remember(account.type, maskedDisplay) {
        if (maskedDisplay.isNotBlank()) "${account.type.displayName} $maskedDisplay" else account.type.displayName
    }
    val accColor = parseColorHex(account.colorHex, RedesignPalette.accentBlue())
    val accountIcon = when {
        account.isSavingsAccount -> Icons.Default.Savings
        account.type == AccountType.CASH -> Icons.Default.AccountBalanceWallet
        account.type == AccountType.CREDIT_CARD -> Icons.Default.CreditCard
        account.type == AccountType.WALLET -> Icons.Default.Smartphone
        else -> Icons.Default.AccountBalance
    }
    val dateTimeFmt = remember { SimpleDateFormat("dd MMM • h:mm a", Locale.ENGLISH) }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            Surface(
                color = RedesignPalette.screenCanvas(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("account_details_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RedesignPalette.primaryInk()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = accountIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RedesignPalette.primaryInk(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("account_details_name")
                        )
                        Text(
                            text = headerSubtitle,
                            fontSize = 12.sp,
                            color = RedesignPalette.secondaryInk(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        onClick = onEdit,
                        shape = RoundedCornerShape(50),
                        color = RedesignPalette.pastelBlueSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder()),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("account_details_edit_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Edit",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedesignPalette.accentBlue()
                            )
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
            // 1. Current Balance Hero Card
            item {
                val gradientColors = if (account.isSavingsAccount) {
                    listOf(Color(0xFF059669), Color(0xFF0D9488), Color(0xFF0284C7))
                } else {
                    listOf(Color(0xFF0E4BF1), Color(0xFF1F6AF9), Color(0xFF428DFF))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(gradientColors))
                        .testTag("account_details_balance_card")
                ) {
                    BalanceHeroWavesOverlay(modifier = Modifier.matchParentSize())

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Current Balance",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = CurrencyFormatter.formatRupees(balancePaise, hideAmounts = effectiveHide),
                                color = Color.White,
                                fontSize = 31.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("account_details_balance")
                            )
                            if (account.isSavingsAccount) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.2f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Savings,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Savings Account",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (onToggleHideAmounts != null) {
                                        onToggleHideAmounts()
                                    } else {
                                        localHideBalance = !localHideBalance
                                    }
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .testTag("account_details_visibility_toggle")
                            ) {
                                Icon(
                                    imageVector = if (effectiveHide) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (effectiveHide) "Show Balance" else "Hide Balance",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (account.isSavingsAccount) {
                                SavingsJarIllustration(modifier = Modifier.size(width = 76.dp, height = 74.dp))
                            } else {
                                AccountsBankIllustration(modifier = Modifier.size(width = 92.dp, height = 66.dp))
                            }
                        }
                    }
                }
            }

            // 2. Quick Actions Row (Real working actions only — Statement stays removed)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AccountQuickActionTile(
                        label = "Add Money",
                        icon = Icons.Default.Add,
                        iconTint = RedesignPalette.incomeText(),
                        onClick = onNavigateToAddMoney,
                        testTag = "account_action_add_money",
                        modifier = Modifier.weight(1f)
                    )
                    AccountQuickActionTile(
                        label = "Transfer",
                        icon = Icons.AutoMirrored.Filled.CompareArrows,
                        iconTint = RedesignPalette.accentBlue(),
                        onClick = onNavigateToTransfer,
                        testTag = "account_action_transfer",
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        AccountQuickActionTile(
                            label = "More",
                            icon = Icons.Default.MoreHoriz,
                            iconTint = RedesignPalette.transferText(),
                            onClick = { showMoreMenu = true },
                            testTag = "account_action_more",
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit Account") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    onEdit()
                                },
                                modifier = Modifier.testTag("account_more_edit")
                            )
                            if (onNavigateToAddExpense != null) {
                                DropdownMenuItem(
                                    text = { Text("Add Expense") },
                                    leadingIcon = { Icon(Icons.Default.RemoveCircleOutline, contentDescription = null, tint = RedesignPalette.expenseText()) },
                                    onClick = {
                                        showMoreMenu = false
                                        onNavigateToAddExpense()
                                    },
                                    modifier = Modifier.testTag("account_more_add_expense")
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (effectiveHide) "Show Balances" else "Hide Balances") },
                                leadingIcon = {
                                    Icon(
                                        if (effectiveHide) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    if (onToggleHideAmounts != null) {
                                        onToggleHideAmounts()
                                    } else {
                                        localHideBalance = !localHideBalance
                                    }
                                }
                            )
                            if (onDeleteAccount != null) {
                                DropdownMenuItem(
                                    text = { Text("Delete Account", color = RedesignPalette.expenseText()) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = RedesignPalette.expenseText()) },
                                    onClick = {
                                        showMoreMenu = false
                                        showDeleteAccountDialog = true
                                    },
                                    modifier = Modifier.testTag("account_more_delete")
                                )
                            }
                        }
                    }
                }
            }

            // 3. Account Details Info Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_details_info_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    shadowElevation = if (isDark) 0.dp else 1.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RedesignPalette.pastelBlueSurface()),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = RedesignPalette.accentBlue(),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "Account Details",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedesignPalette.primaryInk()
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        RedesignedInfoRow(
                            label = "Account Type",
                            value = account.type.displayName
                        )
                        RedesignedInfoRow(
                            label = "Savings Account",
                            value = if (account.isSavingsAccount) "Enabled (Tracked in Savings)" else "Disabled",
                            valueColor = if (account.isSavingsAccount) RedesignPalette.incomeText() else RedesignPalette.primaryInk()
                        )
                        if (account.bankName.isNotBlank()) {
                            RedesignedInfoRow(label = "Bank Name", value = account.bankName)
                        }
                        if (maskedDisplay.isNotBlank()) {
                            RedesignedInfoRow(label = "Account Number", value = maskedDisplay)
                        }
                        if (account.ifscCode.isNotBlank()) {
                            RedesignedInfoRow(label = "IFSC Code", value = account.ifscCode)
                        }
                        if (account.accountHolder.isNotBlank()) {
                            RedesignedInfoRow(label = "Account Holder", value = account.accountHolder)
                        }
                        RedesignedInfoRow(
                            label = "Opening Balance",
                            value = CurrencyFormatter.formatRupees(account.openingBalancePaise, hideAmounts = effectiveHide)
                        )
                        RedesignedInfoRow(
                            label = "Current Balance",
                            value = CurrencyFormatter.formatRupees(balancePaise, hideAmounts = effectiveHide),
                            valueColor = RedesignPalette.accentBlue(),
                            showDivider = false
                        )
                    }
                }
            }

            // 4. Information Banner
            item {
                RedesignedPromoBanner(
                    title = "Keep Your Accounts\nUp to Date",
                    subtitle = "Track balances, add money and manage transfers easily.",
                    gradientColors = listOf(
                        RedesignPalette.pastelPurpleSurface(),
                        RedesignPalette.pastelBlueSurface()
                    ),
                    borderColor = RedesignPalette.pastelPurpleBorder(),
                    illustration = { AccountShieldIllustration() },
                    illustrationOnStart = true,
                    testTag = "account_details_info_banner"
                )
            }

            // 5. Recent Transactions Section
            item {
                SectionHeaderRow(
                    title = "Recent Transactions",
                    actionLabel = when {
                        onNavigateToSeeAllTransactions != null && accTransactions.isNotEmpty() -> "See All"
                        accTransactions.size > 5 -> if (showAllTransactionsInline) "Show Less" else "See All"
                        else -> null
                    },
                    onActionClick = {
                        if (onNavigateToSeeAllTransactions != null) {
                            onNavigateToSeeAllTransactions()
                        } else {
                            showAllTransactionsInline = !showAllTransactionsInline
                        }
                    },
                    actionTestTag = "account_recent_see_all"
                )
            }

            if (accTransactions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_empty_transactions_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 26.dp, horizontal = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = null,
                                tint = RedesignPalette.secondaryInk(),
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No transactions yet",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedesignPalette.primaryInk()
                            )
                            Text(
                                text = "Use Add Money or Transfer above to record activity for this account.",
                                fontSize = 12.sp,
                                color = RedesignPalette.secondaryInk(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
                            displayedTransactions.forEachIndexed { idx, tx ->
                                val cat = categoryMap[tx.categoryId]
                                val iconColor = when (tx.type) {
                                    TransactionType.TRANSFER -> RedesignPalette.transferText()
                                    else -> cat?.let { parseColorHex(it.colorHex, RedesignPalette.accentBlue()) }
                                        ?: RedesignPalette.accentBlue()
                                }
                                val iconVector = when (tx.type) {
                                    TransactionType.TRANSFER -> Icons.AutoMirrored.Filled.CompareArrows
                                    else -> cat?.let { getCategoryIcon(it.iconName) } ?: Icons.Default.ReceiptLong
                                }
                                val isIncomingTransfer = tx.type == TransactionType.TRANSFER && tx.toAccountId == account.id
                                val amountColor = when {
                                    tx.type == TransactionType.INCOME || isIncomingTransfer -> RedesignPalette.incomeText()
                                    tx.type == TransactionType.EXPENSE -> RedesignPalette.expenseText()
                                    else -> RedesignPalette.transferText()
                                }
                                val prefix = when {
                                    tx.type == TransactionType.INCOME || isIncomingTransfer -> "+"
                                    tx.type == TransactionType.EXPENSE || (tx.type == TransactionType.TRANSFER && tx.accountId == account.id) -> "-"
                                    else -> ""
                                }
                                val subtitleParts = buildList {
                                    val desc = tx.note.ifBlank { cat?.name.orEmpty() }
                                    if (desc.isNotBlank()) add(desc)
                                    add(dateTimeFmt.format(Date(tx.dateEpochMillis)))
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigateToTransactionDetails(tx.id) }
                                        .padding(horizontal = 14.dp, vertical = 13.dp)
                                        .testTag("account_tx_row_${tx.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(iconColor.copy(alpha = if (isDark) 0.22f else 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconVector,
                                            contentDescription = cat?.name ?: tx.type.name,
                                            tint = iconColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tx.merchantOrPayee.ifBlank { cat?.name ?: tx.type.displayName },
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
                                        text = if (effectiveHide) "••••" else "$prefix${CurrencyFormatter.formatRupees(tx.amountPaise)}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = amountColor
                                    )
                                }

                                if (idx < displayedTransactions.lastIndex) {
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

    if (showDeleteAccountDialog && onDeleteAccount != null) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete ${account.name}? Transactions linked to this account may be affected.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount(account)
                    },
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("Delete", color = RedesignPalette.expenseText(), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (transactionToDelete != null && onDeleteTransaction != null) {
        DeleteTransactionConfirmationDialog(
            transaction = transactionToDelete,
            onDismiss = { transactionToDelete = null },
            onConfirm = { tx -> onDeleteTransaction(tx) }
        )
    }
}

@Composable
private fun AccountQuickActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(74.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = RedesignPalette.cardSurface(),
        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
        shadowElevation = if (isMoneyMapDarkTheme()) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = RedesignPalette.primaryInk(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextSecondary, fontSize = 13.sp)
        Text(value, fontWeight = FontWeight.Medium, fontSize = 13.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAccountScreen(
    initialAccount: AccountEntity? = null,
    preselectSavings: Boolean = false,
    onSave: (AccountEntity) -> Unit,
    onDelete: ((AccountEntity) -> Unit)? = null,
    onBack: () -> Unit
) {
    val isDark = isMoneyMapDarkTheme()
    val accent = RedesignPalette.accentBlue()
    val currencySymbol = remember {
        CurrencyRepository.getCurrency(CurrencyFormatter.getActiveCurrency()).symbol
    }

    var type by remember {
        mutableStateOf(
            initialAccount?.type
                ?: if (preselectSavings) AccountType.SAVINGS else AccountType.BANK
        )
    }
    var isSavings by remember {
        mutableStateOf(
            initialAccount?.isSavings
                ?: if (initialAccount != null) (initialAccount.type == AccountType.SAVINGS) else preselectSavings
        )
    }
    var name by remember { mutableStateOf(initialAccount?.name ?: "") }
    var bankName by remember { mutableStateOf(initialAccount?.bankName ?: "") }
    var accountNumber by remember { mutableStateOf(initialAccount?.accountNumberMasked ?: "") }
    var ifscCode by remember { mutableStateOf(initialAccount?.ifscCode ?: "") }
    var openingBalanceInput by remember {
        mutableStateOf(
            if (initialAccount != null) {
                val whole = initialAccount.openingBalancePaise / 100
                val frac = kotlin.math.abs(initialAccount.openingBalancePaise % 100)
                if (frac == 0L) whole.toString() else "$whole.${String.format("%02d", frac)}"
            } else {
                ""
            }
        )
    }
    var selectedColor by remember {
        mutableStateOf(
            initialAccount?.colorHex ?: if (preselectSavings) "#10B981" else "#1E56F0"
        )
    }
    var selectedIcon by remember {
        mutableStateOf(
            initialAccount?.iconName ?: if (preselectSavings) "savings" else "bank"
        )
    }
    var nameError by remember { mutableStateOf<String?>(null) }
    var iconMenuExpanded by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val colorsList = listOf("#1E56F0", "#10B981", "#EF4444", "#F59E0B", "#8B5CF6", "#06B6D4", "#EC4899")
    val iconOptions = listOf(
        "bank" to ("Bank" to Icons.Default.AccountBalance),
        "savings" to ("Savings" to Icons.Default.Savings),
        "wallet" to ("Cash / Wallet" to Icons.Default.AccountBalanceWallet),
        "payments" to ("Payments" to Icons.Default.Payments),
        "credit_card" to ("Card" to Icons.Default.CreditCard)
    )

    val activeIconVector = iconOptions.find { it.first == selectedIcon }?.second?.second
        ?: when (type) {
            AccountType.SAVINGS -> Icons.Default.Savings
            AccountType.CASH, AccountType.WALLET -> Icons.Default.AccountBalanceWallet
            AccountType.CREDIT_CARD -> Icons.Default.CreditCard
            else -> Icons.Default.AccountBalance
        }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = RedesignPalette.cardSurface(),
        unfocusedContainerColor = RedesignPalette.cardSurface(),
        focusedBorderColor = accent,
        unfocusedBorderColor = RedesignPalette.cardBorder()
    )

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            RedesignedScreenTopBar(
                title = if (initialAccount == null) "Add Account" else "Edit Account",
                onBack = onBack,
                backTestTag = "add_account_back_button",
                actions = {
                    if (initialAccount != null && onDelete != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete Account",
                                tint = RedesignPalette.expenseText()
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(RedesignPalette.screenCanvas())
                .padding(innerPadding)
                .imePadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Hero Promo Banner
                item {
                    RedesignedPromoBanner(
                        title = if (initialAccount == null) "Add Your Account" else "Update Your Account",
                        subtitle = "Track bank, savings or cash accounts in one place.",
                        gradientColors = if (isDark) {
                            listOf(Color(0xFF142442), Color(0xFF1A2246))
                        } else {
                            listOf(Color(0xFFEAF3FF), Color(0xFFF3EEFF))
                        },
                        borderColor = RedesignPalette.pastelBlueBorder(),
                        illustration = { AccountsBankIllustration(modifier = Modifier.size(width = 96.dp, height = 74.dp)) },
                        illustrationOnStart = false,
                        testTag = "add_account_banner"
                    )
                }

                // 2. Account Type 3-Card Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Account Type",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = RedesignPalette.primaryInk()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AccountTypeOptionCard(
                                label = "Bank\nAccount",
                                icon = Icons.Default.AccountBalance,
                                iconTint = accent,
                                isSelected = type == AccountType.BANK,
                                onClick = {
                                    type = AccountType.BANK
                                    if (initialAccount == null) {
                                        isSavings = false
                                        selectedIcon = "bank"
                                    }
                                },
                                testTag = "account_type_bank",
                                modifier = Modifier.weight(1f)
                            )
                            AccountTypeOptionCard(
                                label = "Savings\nAccount",
                                icon = Icons.Default.Savings,
                                iconTint = Color(0xFFEC4899),
                                isSelected = type == AccountType.SAVINGS,
                                onClick = {
                                    type = AccountType.SAVINGS
                                    isSavings = true
                                    if (initialAccount == null) {
                                        selectedIcon = "savings"
                                    }
                                },
                                testTag = "account_type_savings",
                                modifier = Modifier.weight(1f)
                            )
                            AccountTypeOptionCard(
                                label = "Cash\nAccount",
                                icon = Icons.Default.AccountBalanceWallet,
                                iconTint = Color(0xFFF59E0B),
                                isSelected = type == AccountType.CASH,
                                onClick = {
                                    type = AccountType.CASH
                                    if (initialAccount == null) {
                                        isSavings = false
                                        selectedIcon = "wallet"
                                    }
                                },
                                testTag = "account_type_cash",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Preserve compatibility badge when editing legacy Wallet or Credit Card accounts
                        if (type == AccountType.WALLET || type == AccountType.CREDIT_CARD) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RedesignPalette.pastelPurpleSurface(),
                                border = BorderStroke(1.dp, RedesignPalette.pastelPurpleBorder())
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = RedesignPalette.transferText(),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Current account type: ${type.displayName}. Tap a card above to change.",
                                        fontSize = 12.sp,
                                        color = RedesignPalette.primaryInk()
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Account Name
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            nameError = null
                        },
                        label = { Text("Account Name") },
                        placeholder = { Text("e.g. SBI Primary") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        isError = nameError != null,
                        supportingText = nameError?.let { err -> { Text(err, color = RedesignPalette.expenseText()) } },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocus()
                            .testTag("account_name_input")
                    )
                }

                // 4. Bank / Institution Name, Account Number & IFSC (for Bank / Savings / Credit Card)
                if (type == AccountType.BANK || type == AccountType.SAVINGS || type == AccountType.CREDIT_CARD) {
                    item {
                        OutlinedTextField(
                            value = bankName,
                            onValueChange = { bankName = it },
                            label = { Text("Bank / Institution Name") },
                            placeholder = { Text("e.g. SBI Bank") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.AssuredWorkload,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewOnFocus()
                                .testTag("account_bank_name_input")
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = accountNumber,
                            onValueChange = { accountNumber = it },
                            label = { Text("Account Number (Optional)") },
                            placeholder = { Text("e.g. 1116 or **** 5678") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.CreditCard,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewOnFocus()
                                .testTag("account_number_input")
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = ifscCode,
                            onValueChange = { ifscCode = it.uppercase() },
                            label = { Text("IFSC Code (Optional)") },
                            placeholder = { Text("e.g. SBIN0001234") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.QrCode,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewOnFocus()
                                .testTag("account_ifsc_input")
                        )
                    }
                }

                // 5. Mark as Savings Account Toggle Card
                if (!type.isLiability) {
                    item {
                        val activeSavings = isSavings || type == AccountType.SAVINGS
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = if (activeSavings) {
                                RedesignPalette.pastelGreenSurface()
                            } else {
                                RedesignPalette.cardSurface()
                            },
                            border = BorderStroke(
                                1.dp,
                                if (activeSavings) RedesignPalette.pastelGreenBorder() else RedesignPalette.cardBorder()
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(RedesignPalette.incomeText().copy(alpha = if (isDark) 0.22f else 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Eco,
                                        contentDescription = null,
                                        tint = RedesignPalette.incomeText(),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Mark as Savings Account",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = RedesignPalette.primaryInk()
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Track this account's balance as your savings (e.g. Emergency Fund, FD, etc.)",
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        color = RedesignPalette.secondaryInk()
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = activeSavings,
                                    onCheckedChange = { checked ->
                                        if (type == AccountType.SAVINGS && !checked) {
                                            type = AccountType.BANK
                                            isSavings = false
                                        } else {
                                            isSavings = checked
                                        }
                                    },
                                    modifier = Modifier.testTag("mark_savings_switch")
                                )
                            }
                        }
                    }
                }

                // 6. Opening Balance Field
                item {
                    OutlinedTextField(
                        value = openingBalanceInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { ch -> ch.isDigit() || ch == '.' }
                            if (filtered.count { it == '.' } <= 1) {
                                openingBalanceInput = filtered
                            }
                        },
                        label = { Text("Opening Balance ($currencySymbol)") },
                        placeholder = { Text("0") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        supportingText = {
                            Text(
                                text = "Initial starting capital — not recorded as an income transaction.",
                                fontSize = 11.sp,
                                color = RedesignPalette.secondaryInk()
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocus()
                            .testTag("opening_balance_input")
                    )
                }

                // 7. Color & Icon Picker Row
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Color & Icon",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = RedesignPalette.primaryInk()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                colorsList.forEachIndexed { idx, hex ->
                                    val col = parseColorHex(hex)
                                    val isSel = selectedColor.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(col)
                                            .border(
                                                width = if (isSel) 2.5.dp else 0.dp,
                                                color = if (isSel) RedesignPalette.primaryInk() else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .clickable { selectedColor = hex }
                                            .testTag("account_color_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSel) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected color",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Box {
                                Surface(
                                    onClick = { iconMenuExpanded = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = RedesignPalette.cardSurface(),
                                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                                    modifier = Modifier
                                        .height(42.dp)
                                        .testTag("account_icon_picker_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = activeIconVector,
                                            contentDescription = "Select Account Icon",
                                            tint = parseColorHex(selectedColor, accent),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = RedesignPalette.secondaryInk(),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = iconMenuExpanded,
                                    onDismissRequest = { iconMenuExpanded = false }
                                ) {
                                    iconOptions.forEach { (key, labelIcon) ->
                                        DropdownMenuItem(
                                            text = { Text(labelIcon.first) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = labelIcon.second,
                                                    contentDescription = null,
                                                    tint = parseColorHex(selectedColor, accent)
                                                )
                                            },
                                            onClick = {
                                                selectedIcon = key
                                                iconMenuExpanded = false
                                            },
                                            modifier = Modifier.testTag("account_icon_option_$key")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. Sticky Keyboard-Aware Save Account CTA
            KeyboardAwareActionBottomBar {
                Button(
                    onClick = {
                        if (isSaving) return@Button
                        val trimmedName = name.trim()
                        if (trimmedName.isBlank()) {
                            nameError = "Please enter an account name"
                            return@Button
                        }
                        isSaving = true
                        val paise = CurrencyFormatter.parseInputToPaise(openingBalanceInput)
                        val effectiveIsSavings = (isSavings || type == AccountType.SAVINGS) && !type.isLiability
                        val account = (initialAccount ?: AccountEntity(
                            name = trimmedName,
                            type = type,
                            isSavings = effectiveIsSavings
                        )).copy(
                            name = trimmedName,
                            type = type,
                            isSavings = effectiveIsSavings,
                            bankName = if (type == AccountType.CASH || type == AccountType.WALLET) "" else bankName.trim(),
                            accountNumberMasked = if (type == AccountType.CASH || type == AccountType.WALLET) "" else accountNumber.trim(),
                            ifscCode = if (type == AccountType.CASH || type == AccountType.WALLET) "" else ifscCode.trim(),
                            openingBalancePaise = paise,
                            colorHex = selectedColor,
                            iconName = selectedIcon
                        )
                        onSave(account)
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_account_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (initialAccount == null) "Save Account" else "Update Account",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && initialAccount != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete '${initialAccount.name}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialAccount)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoneyMapRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AccountTypeOptionCard(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isDark = isMoneyMapDarkTheme()
    val accent = RedesignPalette.accentBlue()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            RedesignPalette.pastelBlueSurface().copy(alpha = if (isDark) 0.9f else 0.72f)
        } else {
            RedesignPalette.cardSurface()
        },
        border = BorderStroke(
            width = if (isSelected) 1.75.dp else 1.dp,
            color = if (isSelected) accent else RedesignPalette.cardBorder()
        ),
        shadowElevation = if (isDark) 0.dp else 1.dp,
        modifier = modifier
            .height(92.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.replace("\n", " "),
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) accent else RedesignPalette.primaryInk(),
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
