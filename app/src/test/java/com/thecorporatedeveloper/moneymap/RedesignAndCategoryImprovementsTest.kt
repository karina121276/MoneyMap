package com.thecorporatedeveloper.moneymap

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.thecorporatedeveloper.moneymap.backup.BackupManager
import com.thecorporatedeveloper.moneymap.core.model.AccountType
import com.thecorporatedeveloper.moneymap.core.model.TransactionType
import com.thecorporatedeveloper.moneymap.data.database.MoneyMapDatabase
import com.thecorporatedeveloper.moneymap.data.entity.AccountEntity
import com.thecorporatedeveloper.moneymap.data.entity.BudgetEntity
import com.thecorporatedeveloper.moneymap.data.entity.CategoryEntity
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import com.thecorporatedeveloper.moneymap.data.repository.MoneyMapRepository
import com.thecorporatedeveloper.moneymap.ui.screens.AccountsOverviewScreen
import com.thecorporatedeveloper.moneymap.ui.screens.AddEditTransactionScreen
import com.thecorporatedeveloper.moneymap.ui.screens.CategoryManagementScreen
import com.thecorporatedeveloper.moneymap.ui.screens.DashboardScreen
import com.thecorporatedeveloper.moneymap.ui.screens.ReportsScreen
import com.thecorporatedeveloper.moneymap.ui.screens.TransactionHistoryScreen
import com.thecorporatedeveloper.moneymap.ui.theme.MoneyMapTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RedesignAndCategoryImprovementsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: MoneyMapDatabase
    private lateinit var repository: MoneyMapRepository

    private val verticalLazyListMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, MoneyMapDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = MoneyMapRepository(db, context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // =========================================================================
    // 1. DEFAULT "OTHER" CATEGORY TESTS (Repository + DAO)
    // =========================================================================

    @Test
    fun ensureDefaultOtherCategories_createsExpenseAndIncomeOtherWithoutDuplicates() = runBlocking {
        repository.ensureDefaultOtherCategories()
        repository.ensureDefaultOtherCategories()
        repository.cleanUnusedPredefinedCategories()

        val allCategories = db.categoryDao().getAllCategoriesList()
        val expenseOthers = allCategories.filter {
            it.type == TransactionType.EXPENSE && it.name.equals("Other", ignoreCase = true)
        }
        val incomeOthers = allCategories.filter {
            it.type == TransactionType.INCOME && it.name.equals("Other", ignoreCase = true)
        }

        assertEquals("Exactly one Expense Other category must exist", 1, expenseOthers.size)
        assertEquals("Exactly one Income Other category must exist", 1, incomeOthers.size)
        assertFalse(expenseOthers.first().isArchived)
        assertFalse(incomeOthers.first().isArchived)
    }

    @Test
    fun getOrCreateOtherCategory_unarchivesExistingAndReturnsNullForTransfer() = runBlocking {
        val archivedOtherId = repository.insertCategory(
            CategoryEntity(
                name = "Other",
                type = TransactionType.EXPENSE,
                iconName = "more_horiz",
                colorHex = "#64748B",
                isArchived = true
            )
        )

        val resolvedExpenseOther = repository.getOrCreateOtherCategory(TransactionType.EXPENSE)
        assertEquals(archivedOtherId, resolvedExpenseOther?.id)
        assertFalse(db.categoryDao().getCategoryById(archivedOtherId)!!.isArchived)

        val resolvedTransfer = repository.getOrCreateOtherCategory(TransactionType.TRANSFER)
        assertNull("Transfer transactions must not be forced into a category", resolvedTransfer)
    }

    // =========================================================================
    // 2. BULK CATEGORY FAVOURITE MANAGEMENT TESTS
    // =========================================================================

    @Test
    fun bulkCategoryFavorites_updatesAllCategoriesWhilePreservingMetadataAndTransactions() = runBlocking {
        val accId = repository.insertAccount(
            AccountEntity(name = "Main Bank", type = AccountType.BANK, openingBalancePaise = 100000L)
        )
        val foodId = repository.insertCategory(
            CategoryEntity(name = "Food", type = TransactionType.EXPENSE, iconName = "restaurant", colorHex = "#EF4444", isFavorite = false)
        )
        val salaryId = repository.insertCategory(
            CategoryEntity(name = "Salary", type = TransactionType.INCOME, iconName = "payments", colorHex = "#10B981", isFavorite = false)
        )
        val travelId = repository.insertCategory(
            CategoryEntity(name = "Travel", type = TransactionType.EXPENSE, iconName = "directions_car", colorHex = "#3B82F6", isFavorite = true)
        )

        val txId = repository.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaise = 25000L,
                accountId = accId,
                categoryId = foodId,
                merchantOrPayee = "Cafe",
                dateEpochMillis = System.currentTimeMillis()
            )
        )

        // Make All Categories Favourite
        repository.setAllCategoriesFavorite(true)
        val afterFavAll = repository.allCategories.first()
        assertEquals(3, afterFavAll.size)
        assertTrue("Every Expense and Income category must be marked favourite", afterFavAll.all { it.isFavorite })

        // Verify metadata & linked transaction untouched
        val foodAfterFav = db.categoryDao().getCategoryById(foodId)!!
        assertEquals("Food", foodAfterFav.name)
        assertEquals("restaurant", foodAfterFav.iconName)
        assertEquals("#EF4444", foodAfterFav.colorHex)
        assertEquals(foodId, repository.getTransactionById(txId)?.categoryId)

        // Remove All Categories from Favourites
        repository.setAllCategoriesFavorite(false)
        val afterUnfavAll = repository.allCategories.first()
        assertEquals(3, afterUnfavAll.size)
        assertTrue("Every Expense and Income category must be unfavorited", afterUnfavAll.none { it.isFavorite })
        assertEquals(travelId, afterUnfavAll.find { it.name == "Travel" }?.id)
        assertEquals(salaryId, afterUnfavAll.find { it.name == "Salary" }?.id)
        assertEquals(25000L, repository.getTransactionById(txId)?.amountPaise)
    }

    // =========================================================================
    // 3. BACKUP & RESTORE METADATA PRESERVATION & DEDUPLICATION
    // =========================================================================

    @Test
    fun backupJson_preservesCategoryFavoritesAndSavingsFlagAndDeduplicatesOtherOnMerge() = runBlocking {
        repository.ensureDefaultOtherCategories()
        val savingsAccId = repository.insertAccount(
            AccountEntity(name = "Emergency Fund", type = AccountType.BANK, isSavings = true, openingBalancePaise = 500000L)
        )
        val favCatId = repository.insertCategory(
            CategoryEntity(name = "Groceries", type = TransactionType.EXPENSE, iconName = "shopping_cart", colorHex = "#10B981", isFavorite = true)
        )
        repository.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaise = 12000L,
                accountId = savingsAccId,
                categoryId = favCatId,
                merchantOrPayee = "Fresh Mart",
                dateEpochMillis = 1730000000000L,
                isFavorite = true
            )
        )

        val json = BackupManager.createJsonBackup(
            accounts = db.accountDao().getAllAccountsList(),
            categories = db.categoryDao().getAllCategoriesList(),
            transactions = db.transactionDao().getAllTransactionsList(),
            budgets = emptyList(),
            receipts = emptyList()
        )
        val parsedResult = BackupManager.parseJsonBackup(json)
        assertTrue("Backup JSON must parse cleanly", parsedResult.isSuccess)
        val (parsedAccounts, parsedCategories, parsedTransactions) = parsedResult.getOrThrow()

        // Restore with merge into a database that already has default "Other" categories
        val db2 = Room.inMemoryDatabaseBuilder(context, MoneyMapDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo2 = MoneyMapRepository(db2, context)
            repo2.ensureDefaultOtherCategories()
            repo2.restoreAllData(
                isMerge = true,
                accounts = parsedAccounts,
                categories = parsedCategories,
                transactions = parsedTransactions,
                budgets = emptyList(),
                receipts = emptyList()
            )

            val restoredCats = db2.categoryDao().getAllCategoriesList()
            val expenseOthers = restoredCats.filter { it.type == TransactionType.EXPENSE && it.name.equals("Other", true) }
            val incomeOthers = restoredCats.filter { it.type == TransactionType.INCOME && it.name.equals("Other", true) }
            val restoredGroceries = restoredCats.find { it.name == "Groceries" }
            val restoredAcc = db2.accountDao().getAllAccountsList().find { it.name == "Emergency Fund" }
            val restoredTx = db2.transactionDao().getAllTransactionsList().find { it.merchantOrPayee == "Fresh Mart" }

            assertEquals("Merge restore must not duplicate Expense Other", 1, expenseOthers.size)
            assertEquals("Merge restore must not duplicate Income Other", 1, incomeOthers.size)
            assertTrue("Category isFavorite must be preserved across backup/restore", restoredGroceries?.isFavorite == true)
            assertTrue("Account isSavings must be preserved across backup/restore", restoredAcc?.isSavings == true)
            assertTrue("Transaction isFavorite must be preserved across backup/restore", restoredTx?.isFavorite == true)
        } finally {
            db2.close()
        }
    }

    // =========================================================================
    // 4. ADD / EDIT TRANSACTION "OTHER" CATEGORY DEFAULTING UI TESTS
    // =========================================================================

    @Test
    fun addEditTransaction_newExpenseDefaultsToExpenseOther() {
        val accounts = listOf(
            AccountEntity(id = 1L, name = "SBI Bank", type = AccountType.BANK, openingBalancePaise = 500000L)
        )
        val categories = listOf(
            CategoryEntity(id = 10L, name = "Food", type = TransactionType.EXPENSE, iconName = "restaurant", colorHex = "#EF4444", isFavorite = true),
            CategoryEntity(id = 11L, name = "Other", type = TransactionType.EXPENSE, iconName = "more_horiz", colorHex = "#64748B", isFavorite = true),
            CategoryEntity(id = 20L, name = "Salary", type = TransactionType.INCOME, iconName = "payments", colorHex = "#10B981", isFavorite = true),
            CategoryEntity(id = 21L, name = "Other", type = TransactionType.INCOME, iconName = "more_horiz", colorHex = "#64748B", isFavorite = true)
        )

        var savedExpense: TransactionEntity? = null
        composeTestRule.setContent {
            MoneyMapTheme {
                AddEditTransactionScreen(
                    accounts = accounts,
                    categories = categories,
                    preselectedType = TransactionType.EXPENSE,
                    onSave = { tx ->
                        savedExpense = tx
                        true
                    },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("amount_input_field").performTextInput("150")
        composeTestRule.onNodeWithTag("save_transaction_button").performClick()
        composeTestRule.waitUntil(3000) { savedExpense != null }
        assertEquals("New Expense must default to Expense Other category", 11L, savedExpense!!.categoryId)
    }

    @Test
    fun addEditTransaction_switchingToIncomeSwitchesDefaultToIncomeOther() {
        val accounts = listOf(
            AccountEntity(id = 1L, name = "SBI Bank", type = AccountType.BANK, openingBalancePaise = 500000L)
        )
        val categories = listOf(
            CategoryEntity(id = 10L, name = "Food", type = TransactionType.EXPENSE, iconName = "restaurant", colorHex = "#EF4444", isFavorite = true),
            CategoryEntity(id = 11L, name = "Other", type = TransactionType.EXPENSE, iconName = "more_horiz", colorHex = "#64748B", isFavorite = true),
            CategoryEntity(id = 20L, name = "Salary", type = TransactionType.INCOME, iconName = "payments", colorHex = "#10B981", isFavorite = true),
            CategoryEntity(id = 21L, name = "Other", type = TransactionType.INCOME, iconName = "more_horiz", colorHex = "#64748B", isFavorite = true)
        )

        var savedIncome: TransactionEntity? = null
        composeTestRule.setContent {
            MoneyMapTheme {
                AddEditTransactionScreen(
                    accounts = accounts,
                    categories = categories,
                    preselectedType = TransactionType.EXPENSE,
                    onSave = { tx ->
                        savedIncome = tx
                        true
                    },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("↑ Income").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("amount_input_field").performTextInput("500")
        composeTestRule.onNodeWithTag("save_transaction_button").performClick()
        composeTestRule.waitUntil(3000) { savedIncome != null }
        assertEquals(TransactionType.INCOME, savedIncome!!.type)
        assertEquals("Switching to Income must default to Income Other category", 21L, savedIncome!!.categoryId)
    }

    @Test
    fun addEditTransaction_manualCategorySelectionOverridesDefaultOther() {
        val accounts = listOf(
            AccountEntity(id = 1L, name = "SBI Bank", type = AccountType.BANK, openingBalancePaise = 500000L)
        )
        val categories = listOf(
            CategoryEntity(id = 10L, name = "Food", type = TransactionType.EXPENSE, iconName = "restaurant", colorHex = "#EF4444", isFavorite = true),
            CategoryEntity(id = 11L, name = "Other", type = TransactionType.EXPENSE, iconName = "more_horiz", colorHex = "#64748B", isFavorite = true)
        )

        var savedTx: TransactionEntity? = null
        composeTestRule.setContent {
            MoneyMapTheme {
                AddEditTransactionScreen(
                    accounts = accounts,
                    categories = categories,
                    preselectedType = TransactionType.EXPENSE,
                    onSave = { tx ->
                        savedTx = tx
                        true
                    },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("amount_input_field").performTextInput("275")
        composeTestRule.onNodeWithText("Food").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_transaction_button").performClick()
        composeTestRule.waitUntil(3000) { savedTx != null }
        assertEquals("Manual category choice must be preserved", 10L, savedTx!!.categoryId)
    }

    @Test
    fun addEditTransaction_editingExistingTransactionPreservesSavedCategory() {
        val accounts = listOf(
            AccountEntity(id = 1L, name = "SBI Bank", type = AccountType.BANK, openingBalancePaise = 500000L)
        )
        val categories = listOf(
            CategoryEntity(id = 10L, name = "Food", type = TransactionType.EXPENSE, iconName = "restaurant", colorHex = "#EF4444", isFavorite = true),
            CategoryEntity(id = 11L, name = "Other", type = TransactionType.EXPENSE, iconName = "more_horiz", colorHex = "#64748B", isFavorite = true)
        )
        val existingTx = TransactionEntity(
            id = 99L,
            type = TransactionType.EXPENSE,
            amountPaise = 32000L,
            accountId = 1L,
            categoryId = 10L,
            merchantOrPayee = "Lunch",
            dateEpochMillis = System.currentTimeMillis()
        )

        var savedEdited: TransactionEntity? = null
        composeTestRule.setContent {
            MoneyMapTheme {
                AddEditTransactionScreen(
                    accounts = accounts,
                    categories = categories,
                    initialTransaction = existingTx,
                    onSave = { tx ->
                        savedEdited = tx
                        true
                    },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_transaction_button").performClick()
        composeTestRule.waitUntil(3000) { savedEdited != null }
        assertEquals("Editing existing transaction must keep its original category", 10L, savedEdited!!.categoryId)
    }

    // =========================================================================
    // 5. CATEGORY MANAGEMENT BULK FAVOURITES MENU UI TEST
    // =========================================================================

    @Test
    fun categoryManagementScreen_overflowMenuTriggersBulkFavouriteConfirmations() {
        val categories = listOf(
            CategoryEntity(id = 1L, name = "Food", type = TransactionType.EXPENSE, iconName = "restaurant", colorHex = "#EF4444", isFavorite = false),
            CategoryEntity(id = 2L, name = "Other", type = TransactionType.EXPENSE, iconName = "more_horiz", colorHex = "#64748B", isFavorite = false)
        )
        var makeAllCalled = false
        var removeAllCalled = false

        composeTestRule.setContent {
            MoneyMapTheme {
                CategoryManagementScreen(
                    categories = categories,
                    transactions = emptyList(),
                    onBack = {},
                    onAddCategory = {},
                    onUpdateCategory = {},
                    onDeleteCategory = { _, _ -> },
                    onArchiveCategory = {},
                    onToggleFavoriteCategory = {},
                    onMakeAllCategoriesFavorite = { makeAllCalled = true },
                    onRemoveAllCategoriesFromFavorites = { removeAllCalled = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Trigger Make All Categories Favourite
        composeTestRule.onNodeWithTag("categories_more_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("menu_make_all_categories_favourite").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_make_all_fav_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue("Make All Categories Favourite callback must fire after confirmation", makeAllCalled)

        // Trigger Remove All Categories from Favourites
        composeTestRule.onNodeWithTag("categories_more_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("menu_remove_all_categories_favourites").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_remove_all_fav_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue("Remove All Categories from Favourites callback must fire after confirmation", removeAllCalled)
    }

    // =========================================================================
    // 6. REDESIGNED HOME DASHBOARD UI TEST
    // =========================================================================

    @Test
    fun dashboardScreen_showsTotalBalanceExcludingSavingsQuickActionsAndAllBudgets() {
        val now = System.currentTimeMillis()
        val currentMonthYear = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        val accounts = listOf(
            AccountEntity(id = 1L, name = "SBI Bank", type = AccountType.BANK, openingBalancePaise = 400000L),
            AccountEntity(id = 2L, name = "Vault Savings", type = AccountType.SAVINGS, openingBalancePaise = 900000L)
        )
        val categories = listOf(
            CategoryEntity(id = 10L, name = "Food & Dining", type = TransactionType.EXPENSE, iconName = "restaurant", colorHex = "#F97316"),
            CategoryEntity(id = 11L, name = "Transport", type = TransactionType.EXPENSE, iconName = "directions_car", colorHex = "#3B82F6")
        )
        val transactions = listOf(
            TransactionEntity(id = 1L, type = TransactionType.EXPENSE, amountPaise = 50000L, accountId = 1L, categoryId = 10L, merchantOrPayee = "Cafe", dateEpochMillis = now)
        )
        val budgets = listOf(
            BudgetEntity(
                id = 101L,
                name = "Food Budget",
                monthYear = currentMonthYear,
                period = "MONTHLY",
                amountLimitPaise = 300000L,
                scope = "CATEGORY",
                categoryId = 10L
            ),
            BudgetEntity(
                id = 102L,
                name = "Transport Budget",
                monthYear = currentMonthYear,
                period = "MONTHLY",
                amountLimitPaise = 150000L,
                scope = "CATEGORY",
                categoryId = 11L
            )
        )

        var incomeClicked = false
        var expenseClicked = false
        var transferClicked = false
        var smartEntryClicked = false

        composeTestRule.setContent {
            MoneyMapTheme {
                DashboardScreen(
                    accounts = accounts,
                    categories = categories,
                    transactions = transactions,
                    budgets = budgets,
                    hideAmounts = false,
                    onToggleHideAmounts = {},
                    onNavigateToAddTransaction = {},
                    onNavigateToAddAccount = {},
                    onNavigateToHistory = {},
                    onNavigateToTransactionDetails = {},
                    onNavigateToBudgets = {},
                    onNavigateToSmartEntry = { smartEntryClicked = true },
                    onNavigateToSettings = {},
                    onNavigateToAddIncome = { incomeClicked = true },
                    onNavigateToAddExpense = { expenseClicked = true },
                    onNavigateToTransfer = { transferClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Total balance must be 4,000 - 500 = ₹3,500 (excluding ₹9,000 savings)
        composeTestRule.onNodeWithTag("dashboard_total_balance_amount").assertTextContains("3,500", substring = true)

        // All 4 quick actions work
        composeTestRule.onNodeWithTag("quick_action_add_income").performClick()
        composeTestRule.onNodeWithTag("quick_action_add_expense").performClick()
        composeTestRule.onNodeWithTag("quick_action_transfer").performClick()
        composeTestRule.onNodeWithTag("quick_action_smart_entry").performClick()
        assertTrue(incomeClicked && expenseClicked && transferClicked && smartEntryClicked)

        // Both budgets appear in My Budgets
        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("dashboard_budget_card_101"))
        composeTestRule.onNodeWithTag("dashboard_budget_card_101").assertIsDisplayed()
        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("dashboard_budget_card_102"))
        composeTestRule.onNodeWithTag("dashboard_budget_card_102").assertIsDisplayed()
    }

    // =========================================================================
    // 7. REDESIGNED ACCOUNTS SCREEN UI TEST
    // =========================================================================

    @Test
    fun accountsScreen_excludesSavingsFromTotalFiltersDynamicallyAndHasNoFakeBadge() {
        val accounts = listOf(
            AccountEntity(id = 1L, name = "SBI Primary", type = AccountType.BANK, openingBalancePaise = 300000L),
            AccountEntity(id = 2L, name = "Wallet Cash", type = AccountType.CASH, openingBalancePaise = 50000L),
            AccountEntity(id = 3L, name = "Goal Vault", type = AccountType.SAVINGS, openingBalancePaise = 800000L)
        )
        var addSavingsClicked = false

        composeTestRule.setContent {
            MoneyMapTheme {
                AccountsOverviewScreen(
                    accounts = accounts,
                    transactions = emptyList(),
                    hideAmounts = false,
                    onNavigateToAddAccount = {},
                    onNavigateToAccountDetails = {},
                    onNavigateToBudgets = {},
                    onNavigateToAddSavingsAccount = { addSavingsClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Total balance excludes savings: ₹3,000 + ₹500 = ₹3,500
        composeTestRule.onNodeWithTag("accounts_headline_balance").assertTextContains("3,500", substring = true)

        // Fake +8% badge from reference mockup must NOT exist
        assertEquals(0, composeTestRule.onAllNodesWithText("+8%", substring = true).fetchSemanticsNodes().size)

        // Filter chips show accurate live counts and filter cards
        composeTestRule.onNodeWithTag("accounts_filter_all").assertTextContains("All (3)")
        composeTestRule.onNodeWithTag("accounts_filter_bank").assertTextContains("Bank (1)")
        composeTestRule.onNodeWithTag("accounts_filter_cash").assertTextContains("Cash (1)")
        composeTestRule.onNodeWithTag("accounts_filter_savings").assertTextContains("Savings (1)")

        composeTestRule.onNodeWithTag("accounts_filter_cash").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("account_card_2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_card_1").assertDoesNotExist()

        // Start Saving Today CTA works
        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("savings_promo_card"))
        composeTestRule.onNodeWithTag("add_savings_account_button").performClick()
        assertTrue(addSavingsClicked)
    }

    // =========================================================================
    // 8. REDESIGNED TRANSACTION HISTORY SCREEN UI TEST
    // =========================================================================

    @Test
    fun transactionHistoryScreen_filtersCorrectlyOmitsRowStarsAndOpensSmartEntry() {
        val now = System.currentTimeMillis()
        val accounts = listOf(AccountEntity(id = 1L, name = "HDFC Bank", type = AccountType.BANK))
        val categories = listOf(
            CategoryEntity(id = 10L, name = "Food", type = TransactionType.EXPENSE, iconName = "restaurant", colorHex = "#EF4444"),
            CategoryEntity(id = 20L, name = "Salary", type = TransactionType.INCOME, iconName = "payments", colorHex = "#10B981")
        )
        val transactions = listOf(
            TransactionEntity(id = 101L, type = TransactionType.INCOME, amountPaise = 500000L, accountId = 1L, categoryId = 20L, merchantOrPayee = "Monthly Salary", dateEpochMillis = now),
            TransactionEntity(id = 102L, type = TransactionType.EXPENSE, amountPaise = 120000L, accountId = 1L, categoryId = 10L, merchantOrPayee = "Swiggy Order", dateEpochMillis = now)
        )
        var smartEntryClicked = false

        composeTestRule.setContent {
            MoneyMapTheme {
                TransactionHistoryScreen(
                    transactions = transactions,
                    categories = categories,
                    accounts = accounts,
                    hideAmounts = false,
                    onNavigateToDetails = {},
                    onNavigateToAdd = {},
                    onNavigateToSmartEntry = { smartEntryClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Net flow = +₹5,000 - ₹1,200 = +₹3,800
        composeTestRule.onNodeWithTag("history_period_net_flow", useUnmergedTree = true).assertTextContains("3,800", substring = true)

        // Verify NO star icons inside transaction rows (favorite toggle removed from rows)
        assertEquals(
            0,
            composeTestRule.onAllNodes(hasContentDescription("Mark as Favorite")).fetchSemanticsNodes().size
        )

        // Filter to Expenses only
        composeTestRule.onNodeWithTag("history_filter_expense").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_tx_row_102").assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_tx_row_101").assertDoesNotExist()

        // Smart Entry promo card works
        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("history_smart_entry_promo_card"))
        composeTestRule.onNodeWithTag("history_smart_entry_promo_card").performClick()
        assertTrue(smartEntryClicked)
    }

    // =========================================================================
    // 9. REDESIGNED REPORTS SCREEN UI TEST
    // =========================================================================

    @Test
    fun reportsScreen_showsRealSummarySwitchesPeriodsAndOpensCategoryTransactions() {
        val todayMillis = LocalDate.now().atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val categories = listOf(
            CategoryEntity(id = 10L, name = "Food & Dining", type = TransactionType.EXPENSE, iconName = "restaurant", colorHex = "#EF4444"),
            CategoryEntity(id = 20L, name = "Salary", type = TransactionType.INCOME, iconName = "payments", colorHex = "#10B981")
        )
        val transactions = listOf(
            TransactionEntity(id = 1L, type = TransactionType.INCOME, amountPaise = 500000L, accountId = 1L, categoryId = 20L, merchantOrPayee = "Salary", dateEpochMillis = todayMillis),
            TransactionEntity(id = 2L, type = TransactionType.EXPENSE, amountPaise = 180000L, accountId = 1L, categoryId = 10L, merchantOrPayee = "Dinner", dateEpochMillis = todayMillis)
        )

        var clickedCategoryId = -1L
        var clickedStart = 0L
        var clickedEnd = 0L

        composeTestRule.setContent {
            MoneyMapTheme {
                ReportsScreen(
                    transactions = transactions,
                    categories = categories,
                    hideAmounts = false,
                    onNavigateToCategoryBreakdown = {},
                    onNavigateToCalendar = {},
                    onNavigateToCategoryTransactions = { catId, start, end, _ ->
                        clickedCategoryId = catId
                        clickedStart = start
                        clickedEnd = end
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Summary cards reflect real transactions (Income ₹5,000, Expenses ₹1,800, Net Flow ₹3,200)
        composeTestRule.onNodeWithTag("reports_income_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reports_expenses_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reports_net_flow_card").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("5,000", substring = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("1,800", substring = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("3,200", substring = true).fetchSemanticsNodes().isNotEmpty())

        // Period tab switching works
        composeTestRule.onNodeWithTag("reports_period_week").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reports_period_month").performClick()
        composeTestRule.waitForIdle()

        // Clicking top spending category navigates with categoryId and valid period bounds
        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("top_category_item_10"))
        composeTestRule.onNodeWithTag("top_category_item_10").performClick()
        assertEquals(10L, clickedCategoryId)
        assertTrue("Period bounds must be valid", clickedStart > 0L && clickedEnd > clickedStart)
    }
}
