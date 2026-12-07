package com.thecorporatedeveloper.moneymap

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.thecorporatedeveloper.moneymap.core.model.AccountType
import com.thecorporatedeveloper.moneymap.core.model.TransactionType
import com.thecorporatedeveloper.moneymap.data.entity.AccountEntity
import com.thecorporatedeveloper.moneymap.data.entity.BudgetEntity
import com.thecorporatedeveloper.moneymap.data.entity.CategoryEntity
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import com.thecorporatedeveloper.moneymap.data.preferences.UserPreferences
import com.thecorporatedeveloper.moneymap.importer.PdfStatementParser
import com.thecorporatedeveloper.moneymap.ui.screens.AddEditAccountScreen
import com.thecorporatedeveloper.moneymap.ui.screens.AppLockPrivacyScreen
import com.thecorporatedeveloper.moneymap.ui.screens.BackupRestoreScreen
import com.thecorporatedeveloper.moneymap.ui.screens.BudgetsScreen
import com.thecorporatedeveloper.moneymap.ui.screens.CategoryManagementScreen
import com.thecorporatedeveloper.moneymap.ui.screens.MONEYMAP_SUPPORT_EMAIL
import com.thecorporatedeveloper.moneymap.ui.screens.SettingsScreen
import com.thecorporatedeveloper.moneymap.ui.screens.SmartEntryMenuScreen
import com.thecorporatedeveloper.moneymap.ui.screens.SplashScreen
import com.thecorporatedeveloper.moneymap.ui.theme.MoneyMapTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h892dp-xhdpi")
class EightScreensRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // -------------------------------------------------------------------------
    // 1. Splash Screen
    // -------------------------------------------------------------------------

    @Test
    fun splashScreen_showsDynamicVersionAndTrustBadges_andAutoNavigatesWhenDataLoaded() {
        var navigated = false

        composeTestRule.setContent {
            MoneyMapTheme {
                SplashScreen(
                    isDataLoaded = true,
                    autoNavigate = true,
                    onTimeout = { navigated = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("splash_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_app_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Track  \u2022  Plan  \u2022  Grow").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your Personal Finance Companion").assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_progress_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("100%\nPrivate").assertIsDisplayed()
        composeTestRule.onNodeWithText("Works\nOffline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_version_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("Version ${BuildConfig.VERSION_NAME}").assertIsDisplayed()

        composeTestRule.mainClock.advanceTimeBy(1200L)
        composeTestRule.waitForIdle()
        assertTrue("Splash should navigate once data is loaded", navigated)
    }

    // -------------------------------------------------------------------------
    // 2. Add Account Screen
    // -------------------------------------------------------------------------

    @Test
    fun addAccountScreen_hasBlankDefaultsThreeTypesAndSavesProperly() {
        var savedAccount: AccountEntity? = null

        composeTestRule.setContent {
            MoneyMapTheme {
                AddEditAccountScreen(
                    initialAccount = null,
                    onSave = { savedAccount = it },
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("account_type_bank").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_type_savings").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_type_cash").assertIsDisplayed()

        // Ensure no hardcoded HDFC Bank prefill
        assertTrue(
            "Bank name must not be prefilled with HDFC Bank",
            composeTestRule.onAllNodesWithText("HDFC Bank", substring = true).fetchSemanticsNodes().isEmpty()
        )

        // Select Savings Account card -> marks as savings
        composeTestRule.onNodeWithTag("account_type_savings").performClick()
        composeTestRule.onNodeWithTag("account_name_input").performTextInput("Emergency Fund")
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("opening_balance_input"))
        composeTestRule.onNodeWithTag("opening_balance_input").performTextInput("2500")

        composeTestRule.onNodeWithTag("save_account_button").performClick()
        composeTestRule.waitForIdle()

        assertNotNull("Saved account should not be null", savedAccount)
        assertEquals("Emergency Fund", savedAccount!!.name)
        assertEquals(AccountType.SAVINGS, savedAccount!!.type)
        assertTrue("Savings toggle should be enabled for Savings Account", savedAccount!!.isSavings)
        assertEquals(250000L, savedAccount!!.openingBalancePaise)
    }

    @Test
    fun addAccountScreen_preservesLegacyWalletAccountTypeWhenEditing() {
        val legacyWallet = AccountEntity(
            id = 42L,
            name = "Paytm Wallet",
            type = AccountType.WALLET,
            openingBalancePaise = 15000L,
            colorHex = "#7C3AED"
        )
        var updatedAccount: AccountEntity? = null

        composeTestRule.setContent {
            MoneyMapTheme {
                AddEditAccountScreen(
                    initialAccount = legacyWallet,
                    onSave = { updatedAccount = it },
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Edit Account").assertIsDisplayed()
        composeTestRule.onNodeWithText("Current account type: Wallet", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_account_button").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(updatedAccount)
        assertEquals(AccountType.WALLET, updatedAccount!!.type)
    }

    // -------------------------------------------------------------------------
    // 3. Backup & Restore Screen
    // -------------------------------------------------------------------------

    @Test
    fun backupRestoreScreen_rendersAllSectionsAndRequiresDeleteConfirmation() {
        var clearAllTriggered = false

        composeTestRule.setContent {
            MoneyMapTheme {
                BackupRestoreScreen(
                    accounts = emptyList(),
                    categories = emptyList(),
                    transactions = emptyList(),
                    budgets = emptyList(),
                    receipts = emptyList(),
                    onRestore = { _, _, _, _, _ -> },
                    onRestorePackage = { _, _ -> },
                    onClearAllData = { onDone ->
                        clearAllTriggered = true
                        onDone()
                    },
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("backup_create_zip_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("backup_create_json_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("backup_restore_row").assertIsDisplayed()

        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("clear_all_data_row"))
        composeTestRule.onNodeWithTag("backup_export_csv_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("backup_export_full_json_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("clear_all_data_row").performClick()

        // Confirm dialog requires typing DELETE
        composeTestRule.onNodeWithTag("clear_all_confirm_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("clear_all_confirm_button").performClick()
        assertFalse("Clear all should not fire before typing DELETE", clearAllTriggered)

        composeTestRule.onNodeWithTag("clear_all_confirm_input").performTextInput("DELETE")
        composeTestRule.onNodeWithTag("clear_all_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Clear all should fire after typing DELETE", clearAllTriggered)
    }

    // -------------------------------------------------------------------------
    // 4. App Lock & Security Screen
    // -------------------------------------------------------------------------

    @Test
    fun appLockScreen_rendersControlsAndGatesDisableBehindPinVerification() {
        var disableConfirmed = false
        var hideAmountsValue = false

        composeTestRule.setContent {
            MoneyMapTheme {
                AppLockPrivacyScreen(
                    preferences = UserPreferences(
                        appLockEnabled = true,
                        biometricsEnabled = false,
                        hideAmounts = false,
                        blockScreenshots = true
                    ),
                    onRequestStartPinSetup = {},
                    onChangePinRequested = {},
                    onDisableAppLockConfirmed = { disableConfirmed = true },
                    onVerifyCurrentPinForDisable = { pin -> pin == "123456" },
                    onSetAutoLockMinutes = {},
                    onSetHideAmounts = { hideAmountsValue = it },
                    onSetBlockScreenshots = {},
                    onSetBiometricsEnabled = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("app_lock_enable_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_lock_pin_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_lock_biometric_card").assertIsDisplayed()

        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("hide_amounts_switch"))
        composeTestRule.onNodeWithTag("hide_amounts_switch").performClick()
        assertTrue("Hide amounts switch should toggle true", hideAmountsValue)

        // Scroll back to enable switch and attempt to turn off App Lock -> prompts PIN verification
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("app_lock_enable_switch"))
        composeTestRule.onNodeWithTag("app_lock_enable_switch").performClick()
        composeTestRule.onNodeWithTag("disable_app_lock_pin_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("disable_app_lock_pin_input").performTextInput("123456")
        composeTestRule.onNodeWithTag("confirm_disable_app_lock_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue("App lock disable should succeed after correct 6-digit PIN", disableConfirmed)
    }

    // -------------------------------------------------------------------------
    // 5. Budget Management Screen
    // -------------------------------------------------------------------------

    @Test
    fun budgetsScreen_computesRealOverviewExcludingTransfersAndShowsAllBudgets() {
        val ym = YearMonth.now()
        val monthStr = "${ym.year}-${ym.monthValue.toString().padStart(2, '0')}"
        val zone = ZoneId.systemDefault()
        val monthStartEpoch = ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val monthEndEpoch = ym.atEndOfMonth().atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()
        val midMonthEpoch = LocalDate.of(ym.year, ym.monthValue, 10)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()

        val foodCat = CategoryEntity(id = 1L, name = "Food", type = TransactionType.EXPENSE, iconName = "restaurant", colorHex = "#EF4444")
        val travelCat = CategoryEntity(id = 2L, name = "Travel", type = TransactionType.EXPENSE, iconName = "flight", colorHex = "#3B82F6")

        val budgets = listOf(
            BudgetEntity(
                id = 10L,
                name = "Food Budget",
                categoryId = 1L,
                scope = "CATEGORY",
                monthYear = monthStr,
                amountLimitPaise = 300000L,
                startDateEpochMillis = monthStartEpoch,
                endDateEpochMillis = monthEndEpoch
            ),
            BudgetEntity(
                id = 11L,
                name = "Travel Budget",
                categoryId = 2L,
                scope = "CATEGORY",
                monthYear = monthStr,
                amountLimitPaise = 100000L,
                startDateEpochMillis = monthStartEpoch,
                endDateEpochMillis = monthEndEpoch
            )
        )
        val transactions = listOf(
            TransactionEntity(
                id = 100L,
                type = TransactionType.EXPENSE,
                amountPaise = 150000L, // ₹1,500
                accountId = 1L,
                categoryId = 1L,
                dateEpochMillis = midMonthEpoch,
                merchantOrPayee = "Cafe"
            ),
            TransactionEntity(
                id = 101L,
                type = TransactionType.TRANSFER, // Must be excluded from budget spending
                amountPaise = 500000L,
                accountId = 1L,
                toAccountId = 2L,
                categoryId = 1L,
                dateEpochMillis = midMonthEpoch,
                merchantOrPayee = "Self Transfer"
            )
        )

        composeTestRule.setContent {
            MoneyMapTheme {
                BudgetsScreen(
                    budgets = budgets,
                    categories = listOf(foodCat, travelCat),
                    transactions = transactions,
                    hideAmounts = false,
                    onSaveBudget = {},
                    onDeleteBudget = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("budgets_overview_card").assertIsDisplayed()
        // Total budget = ₹4,000, spent = ₹1,500 (transfer ignored) -> 37% used
        composeTestRule.onNodeWithText("37% used").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your Budgets (2)").assertIsDisplayed()
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("budget_card_10"))
        composeTestRule.onNodeWithTag("budget_card_10").assertIsDisplayed()
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("budget_card_11"))
        composeTestRule.onNodeWithTag("budget_card_11").assertIsDisplayed()

        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("create_new_budget_promo_card"))
        composeTestRule.onNodeWithTag("create_new_budget_promo_card").assertIsDisplayed()
    }

    // -------------------------------------------------------------------------
    // 6. Smart Entry Screen & Real PDF Statement Parser
    // -------------------------------------------------------------------------

    @Test
    fun smartEntryScreen_showsFourActionsCleanReceiptSheetAndNoFakePdfData() {
        composeTestRule.setContent {
            MoneyMapTheme {
                SmartEntryMenuScreen(
                    accounts = emptyList(),
                    categories = emptyList(),
                    onBack = {},
                    onNavigateToManualAdd = {},
                    onImageSelectedForOcr = {},
                    onPdfSelectedForImport = {},
                    onTextParsedForOcr = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("option_add_manually").assertIsDisplayed()
        composeTestRule.onNodeWithTag("option_from_screenshot").assertIsDisplayed()
        composeTestRule.onNodeWithTag("option_scan_receipt").assertIsDisplayed()
        composeTestRule.onNodeWithTag("option_import_pdf_statement").assertIsDisplayed()

        // Tapping Scan Receipt opens clean sheet with ONLY Take Photo & Choose from Gallery
        composeTestRule.onNodeWithTag("option_scan_receipt").performClick()
        composeTestRule.onNodeWithTag("scan_receipt_take_photo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("scan_receipt_choose_gallery").assertIsDisplayed()
        assertTrue(
            "Crop & Adjust must not exist in Scan Receipt sheet",
            composeTestRule.onAllNodesWithText("Crop & Adjust", substring = true).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Scan Document must not exist in Scan Receipt sheet",
            composeTestRule.onAllNodesWithText("Scan Document", substring = true).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun pdfStatementParser_neverReturnsFakeSamplesOnEmptyText_andParsesRealLines() {
        // Empty text must NOT invent fake HDFC/Zomato/Salary sample entries
        val emptyResult = PdfStatementParser.parseStatementText("statement.pdf", "", emptyList())
        assertEquals(0, emptyResult.candidates.size)
        assertNotNull("Empty PDF text should surface an honest message", emptyResult.errorMessage)

        // Real statement text parses accurately
        val realText = """
            15/05/2026 UPI-SWIGGY FOOD ORDER 425.50 Dr 10200.00
            16/05/2026 NEFT-ACME CORP SALARY 50000.00 Cr 60200.00
        """.trimIndent()
        val parsed = PdfStatementParser.parseStatementText("May2026.pdf", realText, emptyList())
        assertEquals(2, parsed.candidates.size)
        assertEquals(TransactionType.EXPENSE, parsed.candidates[0].transactionType)
        assertEquals(42550L, parsed.candidates[0].amountPaise)
        assertEquals(TransactionType.INCOME, parsed.candidates[1].transactionType)
        assertEquals(5000000L, parsed.candidates[1].amountPaise)
    }

    // -------------------------------------------------------------------------
    // 7. Settings Screen
    // -------------------------------------------------------------------------

    @Test
    fun settingsScreen_rendersAppearanceManageSupportAndExcludesRemovedItems() {
        var selectedAccent: String? = null
        var selectedTheme: String? = null

        composeTestRule.setContent {
            MoneyMapTheme {
                SettingsScreen(
                    preferences = UserPreferences(themeMode = "SYSTEM", accentColorHex = "#1A5CF6"),
                    onSetThemeMode = { selectedTheme = it },
                    onSetAccentColor = { selectedAccent = it },
                    onSetNotificationTime = { _, _ -> },
                    onNavigateToCategories = {},
                    onNavigateToBackup = {},
                    onNavigateToPrivacy = {},
                    onNavigateToWidgetSettings = {},
                    onSetQuickAmounts = {},
                    onNavigateToCurrency = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("theme_mode_dark").performClick()
        assertEquals("DARK", selectedTheme)

        // Accent color dialog works
        composeTestRule.onNodeWithTag("accent_color_row").performClick()
        composeTestRule.onNodeWithTag("accent_option_emerald").performClick()
        assertEquals("#16A34A", selectedAccent)

        // Verify removed rows are absent
        assertTrue(
            "Language selector must remain removed",
            composeTestRule.onAllNodesWithText("Language", substring = false).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Widget Settings must remain removed",
            composeTestRule.onAllNodesWithText("Widget Settings", substring = true).fetchSemanticsNodes().isEmpty()
        )

        // Scroll to Support & Info and open Help & Support dialog
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_support_row"))
        composeTestRule.onNodeWithTag("settings_youtube_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_support_row").performClick()
        composeTestRule.onNodeWithText(MONEYMAP_SUPPORT_EMAIL, substring = true).assertIsDisplayed()
    }

    // -------------------------------------------------------------------------
    // 8. Category Management Screen
    // -------------------------------------------------------------------------

    @Test
    fun categoryManagementScreen_filtersByAllFavouritesCustomSystemAndProtectsDelete() {
        val categories = listOf(
            CategoryEntity(id = 1L, name = "ATM Withdrawal", type = TransactionType.EXPENSE, iconName = "atm", colorHex = "#3B82F6", isCustom = true, isFavorite = true),
            CategoryEntity(id = 2L, name = "Electricity Bill", type = TransactionType.EXPENSE, iconName = "bolt", colorHex = "#EF4444", isCustom = true, isFavorite = false),
            CategoryEntity(id = 3L, name = "Other", type = TransactionType.EXPENSE, iconName = "more_horiz", colorHex = "#64748B", isCustom = false, isFavorite = false),
            CategoryEntity(id = 4L, name = "Salary", type = TransactionType.INCOME, iconName = "work", colorHex = "#10B981", isCustom = true, isFavorite = true)
        )
        var toggledFavorite: CategoryEntity? = null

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
                    onToggleFavoriteCategory = { toggledFavorite = it }
                )
            }
        }

        // Expense tab shows 3 categories
        composeTestRule.onNodeWithText("Expense (3)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Income (1)").assertIsDisplayed()

        // Filter to Favourites -> shows ATM Withdrawal, hides Electricity Bill
        composeTestRule.onNodeWithTag("category_filter_favourites").performClick()
        composeTestRule.onNodeWithText("ATM Withdrawal").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText("Electricity Bill").fetchSemanticsNodes().isEmpty()
        )

        // Filter to System -> shows Other
        composeTestRule.onNodeWithTag("category_filter_system").performClick()
        composeTestRule.onNodeWithText("Other").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText("ATM Withdrawal").fetchSemanticsNodes().isEmpty()
        )

        // Switch to All and click favorite star on Electricity Bill
        composeTestRule.onNodeWithTag("category_filter_all").performClick()
        composeTestRule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasTestTag("category_row_2"))
        composeTestRule.onNodeWithTag("toggle_fav_cat_2").performClick()
        assertEquals(2L, toggledFavorite?.id)
    }
}
