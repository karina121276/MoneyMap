package com.thecorporatedeveloper.moneymap

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.thecorporatedeveloper.moneymap.core.model.AccountType
import com.thecorporatedeveloper.moneymap.core.model.TransactionType
import com.thecorporatedeveloper.moneymap.data.database.MoneyMapDatabase
import com.thecorporatedeveloper.moneymap.data.entity.AccountEntity
import com.thecorporatedeveloper.moneymap.data.entity.CategoryEntity
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import com.thecorporatedeveloper.moneymap.data.repository.MoneyMapRepository
import com.thecorporatedeveloper.moneymap.importer.SmartEntryParser
import com.thecorporatedeveloper.moneymap.ui.screens.AddEditTransactionScreen
import com.thecorporatedeveloper.moneymap.ui.screens.OcrReviewScreen
import com.thecorporatedeveloper.moneymap.ui.theme.MoneyMapTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KeyboardHandlingUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: MoneyMapDatabase
    private lateinit var repository: MoneyMapRepository

    private val testAccounts = listOf(
        AccountEntity(id = 1L, name = "HDFC Bank", type = AccountType.BANK, openingBalancePaise = 1000000L),
        AccountEntity(id = 2L, name = "Cash Wallet", type = AccountType.CASH, openingBalancePaise = 200000L)
    )

    private val testCategories = listOf(
        CategoryEntity(id = 10L, name = "Food & Dining", type = TransactionType.EXPENSE, iconName = "restaurant", colorHex = "#FF5722", isFavorite = true),
        CategoryEntity(id = 11L, name = "Salary", type = TransactionType.INCOME, iconName = "payments", colorHex = "#4CAF50", isFavorite = true)
    )

    private val verticalLazyListMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MoneyMapDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = MoneyMapRepository(db, context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun addTransaction_saveButtonRemainsVisibleAndWorksWithLongNoteOnConstrainedHeight() {
        var savedTransaction: TransactionEntity? = null
        val saveCount = AtomicInteger(0)

        composeTestRule.setContent {
            MoneyMapTheme {
                // Constrained height simulates open soft keyboard consuming ~half the display
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                ) {
                    AddEditTransactionScreen(
                        accounts = testAccounts,
                        categories = testCategories,
                        onSave = { tx ->
                            saveCount.incrementAndGet()
                            savedTransaction = tx
                            true
                        },
                        onBack = {}
                    )
                }
            }
        }

        // Sticky bottom action bar and Save button must be immediately visible above the bottom edge
        composeTestRule.onNodeWithTag("keyboard_aware_bottom_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_transaction_button").assertIsDisplayed().assertIsEnabled()

        // Enter amount
        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("amount_input_field"))
        composeTestRule.onNodeWithTag("amount_input_field").performClick()
        composeTestRule.onNodeWithTag("amount_input_field").performTextInput("450.75")

        // Scroll to Notes field, focus, and enter a long multi-line note
        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("transaction_note_field"))
        val longNote = "Team dinner with colleagues\nSplit bill across 4 people\nIncludes dessert and service charge"
        composeTestRule.onNodeWithTag("transaction_note_field").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("transaction_note_field").performTextInput(longNote)

        // Both Notes field and Save Transaction button remain visible & accessible while Notes is focused
        composeTestRule.onNodeWithTag("transaction_note_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_transaction_button").assertIsDisplayed().assertIsEnabled()

        // Tap Save Transaction directly without manually dismissing keyboard
        composeTestRule.onNodeWithTag("save_transaction_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 3000) { savedTransaction != null }
        assertEquals(1, saveCount.get())
        assertEquals(45075L, savedTransaction!!.amountPaise)
        assertEquals(longNote, savedTransaction!!.note)
    }

    @Test
    fun addTransaction_preventsDuplicateSubmissionWhileSaving() {
        val gate = CompletableDeferred<Boolean>()
        val saveCount = AtomicInteger(0)

        composeTestRule.setContent {
            MoneyMapTheme {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                ) {
                    AddEditTransactionScreen(
                        accounts = testAccounts,
                        categories = testCategories,
                        onSave = {
                            saveCount.incrementAndGet()
                            gate.await()
                        },
                        onBack = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("amount_input_field").performTextInput("250")
        composeTestRule.onNodeWithTag("save_transaction_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 2000) { saveCount.get() == 1 }

        // Attempting to click again while save is in flight must not create a second submission
        composeTestRule.onNodeWithTag("save_transaction_button").performClick()
        assertEquals(1, saveCount.get())

        gate.complete(true)
    }

    @Test
    fun smartEntryReview_preservesExtractedFieldsAndSavesWithNoteOnConstrainedHeight() {
        val extracted = SmartEntryParser.parseText(
            """
            Paid to Zomato
            ₹485.50
            Payment successful
            24 Oct 2026, 8:30 PM
            UPI Ref No: 429810573912
            Debited from HDFC Bank ****1234
            """.trimIndent(),
            testAccounts,
            testCategories
        )

        var savedTransaction: TransactionEntity? = null
        val saveCount = AtomicInteger(0)

        composeTestRule.setContent {
            MoneyMapTheme {
                // Constrained height simulates open soft keyboard on Smart Entry review screen
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                ) {
                    OcrReviewScreen(
                        initialExtracted = extracted,
                        imageUri = null,
                        accounts = testAccounts,
                        categories = testCategories,
                        repository = repository,
                        onSave = { tx ->
                            saveCount.incrementAndGet()
                            savedTransaction = tx
                            true
                        },
                        onBack = {}
                    )
                }
            }
        }

        // Wait for LaunchedEffect to transition OcrUiState -> Ready
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodes(hasTestTag("save_reviewed_transaction")).fetchSemanticsNodes().isNotEmpty()
        }

        // Sticky bottom action bar and Confirm & Save button must remain immediately visible
        composeTestRule.onNodeWithTag("keyboard_aware_bottom_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_reviewed_transaction").assertIsDisplayed().assertIsEnabled()

        // Verify extracted amount & merchant, then edit merchant
        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("ocr_amount_input_field"))
        composeTestRule.onNodeWithTag("ocr_amount_input_field").assertTextContains("485.50", substring = true)

        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("ocr_merchant_field"))
        composeTestRule.onNodeWithTag("ocr_merchant_field").assertTextContains("Zomato", substring = true)
        composeTestRule.onNodeWithTag("ocr_merchant_field").performTextClearance()
        composeTestRule.onNodeWithTag("ocr_merchant_field").performTextInput("Zomato Pro Dinner")

        // Scroll to Notes field, focus, and enter a multi-line note
        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("ocr_note_field"))
        val enteredNote = "Client dinner invoice #42\nReimbursable travel expense"
        composeTestRule.onNodeWithTag("ocr_note_field").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("ocr_note_field").performTextClearance()
        composeTestRule.onNodeWithTag("ocr_note_field").performTextInput(enteredNote)

        // Scroll back up to Merchant and verify extracted/edited values were not lost
        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("ocr_merchant_field"))
        composeTestRule.onNodeWithTag("ocr_merchant_field").assertTextContains("Zomato Pro Dinner", substring = true)

        // Scroll back to Notes and confirm Save button is still visible & clickable without closing keyboard
        composeTestRule.onNode(verticalLazyListMatcher).performScrollToNode(hasTestTag("ocr_note_field"))
        composeTestRule.onNodeWithTag("ocr_note_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_reviewed_transaction").assertIsDisplayed().assertIsEnabled()

        composeTestRule.onNodeWithTag("save_reviewed_transaction").performClick()

        composeTestRule.waitUntil(timeoutMillis = 3000) { savedTransaction != null }
        assertEquals(1, saveCount.get())
        assertNotNull(savedTransaction)
        assertEquals(48550L, savedTransaction!!.amountPaise)
        assertEquals("Zomato Pro Dinner", savedTransaction!!.merchantOrPayee)
        assertEquals("429810573912", savedTransaction!!.referenceId)
        assertEquals(enteredNote, savedTransaction!!.note)
        assertTrue(savedTransaction!!.isImported)
    }

    @Test
    fun smartEntryReview_preventsDuplicateSubmissionWhileSaving() {
        val extracted = SmartEntryParser.parseText(
            """
            Paid to Swiggy
            ₹620
            Transaction Successful
            UTR: 610293847561
            """.trimIndent(),
            testAccounts,
            testCategories
        )

        val gate = CompletableDeferred<Boolean>()
        val saveCount = AtomicInteger(0)

        composeTestRule.setContent {
            MoneyMapTheme {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                ) {
                    OcrReviewScreen(
                        initialExtracted = extracted,
                        imageUri = null,
                        accounts = testAccounts,
                        categories = testCategories,
                        repository = repository,
                        onSave = {
                            saveCount.incrementAndGet()
                            gate.await()
                        },
                        onBack = {}
                    )
                }
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodes(hasTestTag("save_reviewed_transaction")).fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("save_reviewed_transaction").performClick()
        composeTestRule.waitUntil(timeoutMillis = 2000) { saveCount.get() == 1 }

        composeTestRule.onNodeWithTag("save_reviewed_transaction").performClick()
        assertEquals(1, saveCount.get())

        gate.complete(true)
    }
}
