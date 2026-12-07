package com.thecorporatedeveloper.moneymap

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.thecorporatedeveloper.moneymap.core.model.AccountType
import com.thecorporatedeveloper.moneymap.core.model.TransactionType
import com.thecorporatedeveloper.moneymap.data.database.MoneyMapDatabase
import com.thecorporatedeveloper.moneymap.data.entity.AccountEntity
import com.thecorporatedeveloper.moneymap.data.entity.CategoryEntity
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import com.thecorporatedeveloper.moneymap.data.repository.MoneyMapRepository
import com.thecorporatedeveloper.moneymap.importer.ExtractedTransaction
import com.thecorporatedeveloper.moneymap.importer.SmartEntryParser
import com.thecorporatedeveloper.moneymap.ui.screens.AccountDetailsScreen
import com.thecorporatedeveloper.moneymap.ui.screens.AddEditTransactionScreen
import com.thecorporatedeveloper.moneymap.ui.screens.CalendarScreen
import com.thecorporatedeveloper.moneymap.ui.screens.CategoryTransactionsScreen
import com.thecorporatedeveloper.moneymap.ui.screens.OcrReviewScreen
import com.thecorporatedeveloper.moneymap.ui.screens.SmartEntryMenuScreen
import com.thecorporatedeveloper.moneymap.ui.screens.TransactionDetailsScreen
import com.thecorporatedeveloper.moneymap.ui.theme.MoneyMapTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h892dp-xhdpi")
class SecondaryScreensRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: MoneyMapDatabase
    private lateinit var repository: MoneyMapRepository

    private val sbiAccount = AccountEntity(
        id = 1L,
        name = "SBI R",
        type = AccountType.BANK,
        bankName = "SBI Bank",
        accountNumberMasked = "1116",
        openingBalancePaise = 500000L, // ₹5,000
        colorHex = "#1E56F0"
    )
    private val cashAccount = AccountEntity(
        id = 2L,
        name = "Cash Wallet",
        type = AccountType.CASH,
        openingBalancePaise = 100000L, // ₹1,000
        colorHex = "#0EA5E9"
    )
    private val testAccounts = listOf(sbiAccount, cashAccount)

    private val foodCategory = CategoryEntity(
        id = 10L,
        name = "Food",
        type = TransactionType.EXPENSE,
        iconName = "restaurant",
        colorHex = "#EF4444",
        isFavorite = true
    )
    private val atmCategory = CategoryEntity(
        id = 11L,
        name = "ATM Withdrawal",
        type = TransactionType.EXPENSE,
        iconName = "atm",
        colorHex = "#3B82F6",
        isFavorite = true
    )
    private val otherExpenseCategory = CategoryEntity(
        id = 12L,
        name = "Other",
        type = TransactionType.EXPENSE,
        iconName = "more_horiz",
        colorHex = "#64748B",
        isFavorite = true
    )
    private val salaryCategory = CategoryEntity(
        id = 20L,
        name = "Salary",
        type = TransactionType.INCOME,
        iconName = "work",
        colorHex = "#10B981",
        isFavorite = true
    )
    private val otherIncomeCategory = CategoryEntity(
        id = 21L,
        name = "Other",
        type = TransactionType.INCOME,
        iconName = "more_horiz",
        colorHex = "#10B981",
        isFavorite = true
    )
    private val testCategories = listOf(
        foodCategory,
        atmCategory,
        otherExpenseCategory,
        salaryCategory,
        otherIncomeCategory
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, MoneyMapDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = MoneyMapRepository(db, context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // -------------------------------------------------------------------------
    // 1. Account Details Screen
    // -------------------------------------------------------------------------

    @Test
    fun accountDetails_showsRealBalanceNoFakeStatementAndWiresRealActions() {
        val now = System.currentTimeMillis()
        val transactions = listOf(
            TransactionEntity(
                id = 101L,
                type = TransactionType.EXPENSE,
                amountPaise = 25000L, // ₹250
                categoryId = foodCategory.id,
                accountId = sbiAccount.id,
                dateEpochMillis = now,
                merchantOrPayee = "Fresh Mart",
                note = "groceries"
            )
        )
        // Opening ₹5,000 - ₹250 expense = ₹4,750
        var editClicked = false
        var addMoneyClicked = false
        var transferClicked = false
        var seeAllClicked = false
        var openedTxId: Long? = null

        composeTestRule.setContent {
            MoneyMapTheme {
                AccountDetailsScreen(
                    account = sbiAccount,
                    transactions = transactions,
                    categories = testCategories,
                    hideAmounts = false,
                    onBack = {},
                    onEdit = { editClicked = true },
                    onNavigateToAddMoney = { addMoneyClicked = true },
                    onNavigateToTransfer = { transferClicked = true },
                    onNavigateToTransactionDetails = { openedTxId = it },
                    onNavigateToSeeAllTransactions = { seeAllClicked = true }
                )
            }
        }

        // Balance card displays real computed balance ₹4,750
        composeTestRule.onNodeWithTag("account_details_balance")
            .assertIsDisplayed()
            .assertTextContains("₹4,750", substring = true)

        // Statement button must NOT exist anywhere on Account Details
        assertTrue(
            "Fake Statement action must not be rendered on Account Details",
            composeTestRule.onAllNodesWithText("Statement").fetchSemanticsNodes().isEmpty()
        )

        // Quick Actions work
        composeTestRule.onNodeWithTag("account_action_add_money").performClick()
        assertTrue(addMoneyClicked)

        composeTestRule.onNodeWithTag("account_action_transfer").performClick()
        assertTrue(transferClicked)

        composeTestRule.onNodeWithTag("account_details_edit_button").performClick()
        assertTrue(editClicked)

        // Scroll to Recent Transactions card and verify See All + row click
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("account_recent_see_all"))
        composeTestRule.onNodeWithTag("account_recent_see_all").performClick()
        assertTrue(seeAllClicked)

        composeTestRule.onNodeWithText("Fresh Mart").performClick()
        assertEquals(101L, openedTxId)
    }

    // -------------------------------------------------------------------------
    // 2. Transaction Details Screen & Safe Duplicate Route
    // -------------------------------------------------------------------------

    @Test
    fun transactionDetails_rendersHeroInfoFavoriteDeleteConfirmAndDuplicateCallback() {
        val tx = TransactionEntity(
            id = 42L,
            type = TransactionType.INCOME,
            amountPaise = 1000000L, // ₹10,000
            categoryId = salaryCategory.id,
            accountId = sbiAccount.id,
            dateEpochMillis = System.currentTimeMillis(),
            merchantOrPayee = "Monthly Salary",
            note = "November payout",
            referenceId = "072147727213",
            isFavorite = false
        )

        var favoriteToggled = false
        var editClicked = false
        var duplicateClicked = false
        var deleted = false

        composeTestRule.setContent {
            MoneyMapTheme {
                TransactionDetailsScreen(
                    transaction = tx,
                    category = salaryCategory,
                    account = sbiAccount,
                    toAccount = null,
                    receipts = emptyList(),
                    hideAmounts = false,
                    onBack = {},
                    onEdit = { editClicked = true },
                    onDuplicate = { duplicateClicked = true },
                    onDelete = { deleted = true },
                    onToggleFavorite = { favoriteToggled = true }
                )
            }
        }

        // Hero card & Transaction Info
        composeTestRule.onNodeWithTag("transaction_details_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("+₹10,000").assertIsDisplayed()
        composeTestRule.onNodeWithText("072147727213").assertIsDisplayed()
        composeTestRule.onNodeWithText("November payout").assertIsDisplayed()

        // Favorite toggle
        composeTestRule.onNodeWithTag("details_favorite_button").performClick()
        assertTrue(favoriteToggled)

        // Edit & Duplicate actions
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("duplicate_transaction_button"))
        composeTestRule.onNodeWithTag("edit_transaction_button").performClick()
        assertTrue(editClicked)
        composeTestRule.onNodeWithTag("duplicate_transaction_button").performClick()
        assertTrue(duplicateClicked)

        // Delete requires confirmation dialog before deleting
        composeTestRule.onNodeWithTag("details_delete_button").performClick()
        assertFalse("Delete must wait for confirmation", deleted)
        composeTestRule.onNodeWithText("Delete").performClick()
        assertTrue("Confirming delete dialog must trigger deletion", deleted)

        // Duplicate route formats safely with duplicateTxId query parameter
        val dupRoute = Screen.AddTransaction.createRoute(duplicateTxId = 42L)
        assertTrue(dupRoute.contains("duplicateTxId=42"))
    }

    // -------------------------------------------------------------------------
    // 3. Category-Wise Transactions Screen
    // -------------------------------------------------------------------------

    @Test
    fun categoryTransactions_filtersStrictlySupportsIncomeAndSortsAccurately() {
        val zone = ZoneId.systemDefault()
        val ym = YearMonth.now()
        val monthStart = ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val monthEnd = ym.atEndOfMonth().atTime(23, 59, 59, 999_000_000).atZone(zone).toInstant().toEpochMilli()

        val day2Millis = ym.atDay(2).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val day5Millis = ym.atDay(5).atTime(18, 0).atZone(zone).toInstant().toEpochMilli()

        val transactions = listOf(
            TransactionEntity(
                id = 1L,
                type = TransactionType.EXPENSE,
                amountPaise = 20000L, // ₹200
                categoryId = atmCategory.id,
                accountId = sbiAccount.id,
                dateEpochMillis = day2Millis,
                merchantOrPayee = "SBI ATM Main"
            ),
            TransactionEntity(
                id = 2L,
                type = TransactionType.EXPENSE,
                amountPaise = 80000L, // ₹800
                categoryId = atmCategory.id,
                accountId = sbiAccount.id,
                dateEpochMillis = day5Millis,
                merchantOrPayee = "HDFC ATM Plaza"
            ),
            // Different category — must NEVER appear
            TransactionEntity(
                id = 3L,
                type = TransactionType.EXPENSE,
                amountPaise = 45000L,
                categoryId = foodCategory.id,
                accountId = sbiAccount.id,
                dateEpochMillis = day5Millis,
                merchantOrPayee = "Pizza Corner"
            )
        )

        var openedId: Long? = null
        composeTestRule.setContent {
            MoneyMapTheme {
                CategoryTransactionsScreen(
                    categoryId = atmCategory.id,
                    categoryName = atmCategory.name,
                    periodLabel = ym.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)),
                    startEpochMillis = monthStart,
                    endEpochMillis = monthEnd,
                    transactions = transactions,
                    categories = testCategories,
                    accounts = testAccounts,
                    hideAmounts = false,
                    onBack = {},
                    onNavigateToDetails = { openedId = it }
                )
            }
        }

        // Exact metrics: Total ₹1,000, Count 2, Average ₹500
        composeTestRule.onNodeWithTag("category_total_amount").assertTextContains("₹1,000", substring = true)
        composeTestRule.onNodeWithTag("category_tx_count").assertTextContains("2", substring = false)
        composeTestRule.onNodeWithTag("category_avg_amount").assertTextContains("₹500", substring = true)

        // Other category must not leak
        assertTrue(composeTestRule.onAllNodesWithText("Pizza Corner").fetchSemanticsNodes().isEmpty())

        // Interactive Sort menu switches to Lowest Amount
        composeTestRule.onNodeWithTag("category_tx_sort_button").performClick()
        composeTestRule.onNodeWithText("Lowest Amount").performClick()
        composeTestRule.onNodeWithTag("category_tx_sort_button").assertTextContains("Lowest Amount", substring = true)

        // Clicking a transaction row navigates to details
        composeTestRule.onNodeWithText("SBI ATM Main").performClick()
        assertEquals(1L, openedId)
    }

    @Test
    fun categoryTransactions_supportsIncomeCategories() {
        val zone = ZoneId.systemDefault()
        val ym = YearMonth.now()
        val monthStart = ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val monthEnd = ym.atEndOfMonth().atTime(23, 59, 59, 999_000_000).atZone(zone).toInstant().toEpochMilli()
        val day1Millis = ym.atDay(1).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()

        val transactions = listOf(
            TransactionEntity(
                id = 55L,
                type = TransactionType.INCOME,
                amountPaise = 2500000L, // ₹25,000
                categoryId = salaryCategory.id,
                accountId = sbiAccount.id,
                dateEpochMillis = day1Millis,
                merchantOrPayee = "Acme Corp Payroll"
            )
        )

        composeTestRule.setContent {
            MoneyMapTheme {
                CategoryTransactionsScreen(
                    categoryId = salaryCategory.id,
                    categoryName = salaryCategory.name,
                    periodLabel = ym.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)),
                    startEpochMillis = monthStart,
                    endEpochMillis = monthEnd,
                    transactions = transactions,
                    categories = testCategories,
                    accounts = testAccounts,
                    hideAmounts = false,
                    onBack = {},
                    onNavigateToDetails = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Income Category").assertIsDisplayed()
        composeTestRule.onNodeWithText("Total Received").assertIsDisplayed()
        composeTestRule.onNodeWithTag("category_total_amount").assertTextContains("₹25,000", substring = true)
        composeTestRule.onNodeWithText("Acme Corp Payroll").assertIsDisplayed()
    }

    // -------------------------------------------------------------------------
    // 4. Calendar Screen
    // -------------------------------------------------------------------------

    @Test
    fun calendarScreen_rendersMonthSummaryExcludesTransfersShowsDotsAndUpdatesSelectedDay() {
        val zone = ZoneId.systemDefault()
        val ym = YearMonth.now()
        val day3Millis = ym.atDay(3).atTime(11, 0).atZone(zone).toInstant().toEpochMilli()
        val day5Millis = ym.atDay(5).atTime(15, 0).atZone(zone).toInstant().toEpochMilli()

        val transactions = listOf(
            // Day 3 has BOTH income and expense
            TransactionEntity(
                id = 201L,
                type = TransactionType.INCOME,
                amountPaise = 500000L, // ₹5,000
                categoryId = salaryCategory.id,
                accountId = sbiAccount.id,
                dateEpochMillis = day3Millis,
                merchantOrPayee = "Client Retainer"
            ),
            TransactionEntity(
                id = 202L,
                type = TransactionType.EXPENSE,
                amountPaise = 120000L, // ₹1,200
                categoryId = foodCategory.id,
                accountId = sbiAccount.id,
                dateEpochMillis = day3Millis,
                merchantOrPayee = "Team Lunch"
            ),
            // Day 5 has a TRANSFER — must NOT inflate Income or Expenses summary cards
            TransactionEntity(
                id = 203L,
                type = TransactionType.TRANSFER,
                amountPaise = 300000L, // ₹3,000
                categoryId = null,
                accountId = sbiAccount.id,
                toAccountId = cashAccount.id,
                dateEpochMillis = day5Millis,
                merchantOrPayee = "Transfer to Cash"
            )
        )

        var openedTxId: Long? = null
        composeTestRule.setContent {
            MoneyMapTheme {
                CalendarScreen(
                    transactions = transactions,
                    categories = testCategories,
                    accounts = testAccounts,
                    hideAmounts = false,
                    onBack = {},
                    onNavigateToTransactionDetails = { openedTxId = it }
                )
            }
        }

        // Real monthly summary excludes transfer (Income ₹5,000, Expenses ₹1,200, Net ₹3,800)
        composeTestRule.onNodeWithTag("calendar_income_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calendar_expense_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calendar_net_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("₹5,000").assertIsDisplayed()
        composeTestRule.onNodeWithText("₹1,200").assertIsDisplayed()
        composeTestRule.onNodeWithText("₹3,800").assertIsDisplayed()

        // Day 3 shows BOTH distinct green income dot and red expense dot
        composeTestRule.onNodeWithTag("calendar_dot_income_3", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("calendar_dot_expense_3", useUnmergedTree = true).assertIsDisplayed()

        // Selecting Day 3 updates selected day list and tapping opens details
        composeTestRule.onNodeWithTag("calendar_day_3").performClick()
        val monthName = ym.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)
        composeTestRule.onNodeWithTag("calendar_selected_day_header")
            .assertTextContains("Transactions on 3 $monthName", substring = true)

        composeTestRule.onNode(hasScrollAction()).performScrollToNode(androidx.compose.ui.test.hasText("Team Lunch"))
        composeTestRule.onNodeWithText("Team Lunch").performClick()
        assertEquals(202L, openedTxId)

        // Navigating to previous month updates month label
        val expectedPrevMonth = ym.minusMonths(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("calendar_prev_month"))
        composeTestRule.onNodeWithTag("calendar_prev_month").performClick()
        composeTestRule.onNodeWithTag("calendar_month_title").assertTextContains(expectedPrevMonth, substring = true)
    }

    // -------------------------------------------------------------------------
    // 5. Add Transaction (Calculator, Preselected Account & Safe Duplicate)
    // -------------------------------------------------------------------------

    @Test
    fun addTransaction_quickCalculatorEvaluatesExpressionAndPreselectedAccountApplies() {
        var savedTx: TransactionEntity? = null

        composeTestRule.setContent {
            MoneyMapTheme {
                AddEditTransactionScreen(
                    accounts = testAccounts,
                    categories = testCategories,
                    preselectedType = TransactionType.INCOME,
                    preselectedAccountId = cashAccount.id,
                    onSave = { tx ->
                        savedTx = tx
                        true
                    },
                    onBack = {}
                )
            }
        }

        // Open Quick Calculator, type 100+150, apply -> 250
        composeTestRule.onNodeWithTag("amount_calculator_button").performClick()
        composeTestRule.onNodeWithTag("quick_calc_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calc_key_1").performClick()
        composeTestRule.onNodeWithTag("calc_key_0").performClick()
        composeTestRule.onNodeWithTag("calc_key_0").performClick()
        composeTestRule.onNodeWithTag("calc_key_+").performClick()
        composeTestRule.onNodeWithTag("calc_key_1").performClick()
        composeTestRule.onNodeWithTag("calc_key_5").performClick()
        composeTestRule.onNodeWithTag("calc_key_0").performClick()
        composeTestRule.onNodeWithTag("calc_apply_button").performClick()

        composeTestRule.onNodeWithTag("amount_input_field").assertTextContains("250", substring = true)
        composeTestRule.onNodeWithTag("save_transaction_button").performClick()

        composeTestRule.waitUntil(3000) { savedTx != null }
        assertEquals(25000L, savedTx!!.amountPaise)
        assertEquals(TransactionType.INCOME, savedTx!!.type)
        assertEquals(cashAccount.id, savedTx!!.accountId)
    }

    @Test
    fun addTransaction_duplicatePrefillsAndSavesAsNewTransactionOnlyOnConfirm() {
        val original = TransactionEntity(
            id = 99L,
            type = TransactionType.EXPENSE,
            amountPaise = 42500L, // ₹425
            categoryId = foodCategory.id,
            accountId = sbiAccount.id,
            dateEpochMillis = System.currentTimeMillis() - 86_400_000L,
            merchantOrPayee = "Cafe Coffee",
            note = "Morning brew"
        )
        var savedTx: TransactionEntity? = null

        composeTestRule.setContent {
            MoneyMapTheme {
                AddEditTransactionScreen(
                    accounts = testAccounts,
                    categories = testCategories,
                    duplicateSourceTransaction = original,
                    onSave = { tx ->
                        savedTx = tx
                        true
                    },
                    onBack = {}
                )
            }
        }

        // Must NOT auto-save before user confirms
        assertEquals(null, savedTx)
        composeTestRule.onNodeWithText("Duplicate Transaction").assertIsDisplayed()
        composeTestRule.onNodeWithTag("amount_input_field").assertTextContains("425", substring = true)

        composeTestRule.onNodeWithTag("save_transaction_button").performClick()
        composeTestRule.waitUntil(3000) { savedTx != null }

        assertEquals("Duplicated transaction must be inserted with id = 0", 0L, savedTx!!.id)
        assertEquals(42500L, savedTx!!.amountPaise)
        assertEquals(foodCategory.id, savedTx!!.categoryId)
        assertEquals("Morning brew", savedTx!!.note)
    }

    // -------------------------------------------------------------------------
    // 6. Smart Entry (Menu SMS Scan + Review Screen)
    // -------------------------------------------------------------------------

    @Test
    fun smartEntryMenu_smsTextScanParsesRealUpiTextAndOpensHelpDialog() {
        var parsedResult: ExtractedTransaction? = null

        composeTestRule.setContent {
            MoneyMapTheme {
                SmartEntryMenuScreen(
                    accounts = testAccounts,
                    categories = testCategories,
                    onBack = {},
                    onNavigateToManualAdd = {},
                    onImageSelectedForOcr = {},
                    onPdfSelectedForImport = {},
                    onTextParsedForOcr = { parsedResult = it }
                )
            }
        }

        // Help dialog opens and dismisses
        composeTestRule.onNodeWithTag("smart_entry_help_button").performClick()
        composeTestRule.onNodeWithText("How Smart Entry Works").assertIsDisplayed()
        composeTestRule.onNodeWithText("Got it").performClick()

        // Switch to SMS / Text Scan source card and parse a real UPI SMS alert
        composeTestRule.onNodeWithTag("smart_source_text").performClick()
        composeTestRule.onNodeWithTag("smart_sms_text_input").performTextInput(
            "Paid ₹350 to Swiggy on 05 Dec 2026. UPI Ref No: 998877665544."
        )
        composeTestRule.onNodeWithTag("smart_scan_text_button").performClick()

        assertNotNull(parsedResult)
        assertEquals(35000L, parsedResult!!.amountPaise.value)
        assertEquals("998877665544", parsedResult!!.referenceId.value)
    }

    @Test
    fun ocrReviewScreen_showsDetailsDetectedPillSupportsCalculatorAndSavesEditedEntry() {
        val extracted = SmartEntryParser.parseText(
            """
            Paid to Fresh Bakery
            ₹250
            Payment Successful
            UPI Ref No: 554433221100
            """.trimIndent(),
            testAccounts,
            testCategories
        )

        var savedTx: TransactionEntity? = null

        composeTestRule.setContent {
            MoneyMapTheme {
                OcrReviewScreen(
                    initialExtracted = extracted,
                    imageUri = null,
                    accounts = testAccounts,
                    categories = testCategories,
                    repository = repository,
                    onSave = { tx ->
                        savedTx = tx
                        true
                    },
                    onBack = {}
                )
            }
        }

        // Green Details Detected pill is shown for real extracted details
        composeTestRule.onNodeWithTag("ocr_details_detected_pill").assertIsDisplayed()

        // Edit amount via Quick Calculator (clear 250 -> 300)
        composeTestRule.onNodeWithTag("ocr_calculator_button").performClick()
        composeTestRule.onNodeWithTag("calc_key_C").performClick()
        composeTestRule.onNodeWithTag("calc_key_3").performClick()
        composeTestRule.onNodeWithTag("calc_key_0").performClick()
        composeTestRule.onNodeWithTag("calc_key_0").performClick()
        composeTestRule.onNodeWithTag("calc_apply_button").performClick()

        composeTestRule.onNodeWithTag("ocr_amount_input_field").assertTextContains("300", substring = true)

        // Update merchant & save
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("ocr_merchant_field"))
        composeTestRule.onNodeWithTag("ocr_merchant_field").performTextClearance()
        composeTestRule.onNodeWithTag("ocr_merchant_field").performTextInput("Fresh Bakery & Cafe")

        composeTestRule.onNodeWithTag("save_reviewed_transaction").performClick()
        composeTestRule.waitUntil(3000) { savedTx != null }

        assertEquals(30000L, savedTx!!.amountPaise)
        assertEquals("Fresh Bakery & Cafe", savedTx!!.merchantOrPayee)
        assertEquals("554433221100", savedTx!!.referenceId)
        assertTrue(savedTx!!.isImported)
    }
}
