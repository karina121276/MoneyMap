package com.thecorporatedeveloper.moneymap.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thecorporatedeveloper.moneymap.ui.components.AddExpenseBannerIllustration
import com.thecorporatedeveloper.moneymap.ui.components.AddIncomeBannerIllustration
import com.thecorporatedeveloper.moneymap.ui.components.QuickCalculatorDialog
import com.thecorporatedeveloper.moneymap.ui.components.RedesignPalette
import com.thecorporatedeveloper.moneymap.ui.components.RedesignedPromoBanner
import com.thecorporatedeveloper.moneymap.ui.components.SmartEntryScanIllustration
import com.thecorporatedeveloper.moneymap.ui.components.TransactionHeroTransferIllustration
import com.thecorporatedeveloper.moneymap.ui.components.isMoneyMapDarkTheme
import com.thecorporatedeveloper.moneymap.core.model.AccountType
import com.thecorporatedeveloper.moneymap.core.model.CurrencyFormatter
import com.thecorporatedeveloper.moneymap.core.model.TransactionType
import com.thecorporatedeveloper.moneymap.data.entity.AccountEntity
import com.thecorporatedeveloper.moneymap.data.entity.CategoryEntity
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import com.thecorporatedeveloper.moneymap.ui.components.TransactionItemRow
import com.thecorporatedeveloper.moneymap.ui.components.DeleteTransactionConfirmationDialog
import com.thecorporatedeveloper.moneymap.ui.components.MoneySproutIllustration
import com.thecorporatedeveloper.moneymap.ui.components.PennyIllustration
import com.thecorporatedeveloper.moneymap.ui.components.getCategoryIcon
import com.thecorporatedeveloper.moneymap.ui.components.parseColorHex
import com.thecorporatedeveloper.moneymap.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.thecorporatedeveloper.moneymap.domain.FinancialCalculator
import kotlinx.coroutines.launch
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.thecorporatedeveloper.moneymap.data.entity.ReceiptEntity
import com.thecorporatedeveloper.moneymap.receipt.ReceiptStorageManager
import com.thecorporatedeveloper.moneymap.ui.components.KeyboardAwareActionBottomBar
import com.thecorporatedeveloper.moneymap.ui.components.bringIntoViewOnFocus
import java.io.File

sealed class CategoryChipItem {
    data class Category(val entity: CategoryEntity) : CategoryChipItem()
    object AddCategoryButton : CategoryChipItem()
}

private fun getEstimatedChipWidthDp(name: String): Int {
    return 52 + (name.length * 8)
}

private fun partitionCategoriesIntoPages(
    categories: List<CategoryEntity>,
    availableWidthDp: Int = 340
): List<List<CategoryChipItem>> {
    if (categories.isEmpty()) return emptyList()

    val items = categories.map { CategoryChipItem.Category(it) } + CategoryChipItem.AddCategoryButton
    val pages = mutableListOf<List<CategoryChipItem>>()
    var currentPageItems = mutableListOf<CategoryChipItem>()

    var currentRowWidth = 0
    var currentRowCount = 1
    val itemSpacing = 8

    for (item in items) {
        val itemWidth = when (item) {
            is CategoryChipItem.Category -> getEstimatedChipWidthDp(item.entity.name)
            is CategoryChipItem.AddCategoryButton -> 120
        }

        val spaceNeeded = if (currentRowWidth == 0) itemWidth else currentRowWidth + itemSpacing + itemWidth

        if (spaceNeeded <= availableWidthDp) {
            currentRowWidth = spaceNeeded
            currentPageItems.add(item)
        } else {
            if (currentRowCount < 3) {
                currentRowCount++
                currentRowWidth = itemWidth
                currentPageItems.add(item)
            } else {
                pages.add(currentPageItems)
                currentPageItems = mutableListOf(item)
                currentRowCount = 1
                currentRowWidth = itemWidth
            }
        }
    }

    if (currentPageItems.isNotEmpty()) {
        pages.add(currentPageItems)
    }

    return pages
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionScreen(
    initialTransaction: TransactionEntity? = null,
    preselectedType: TransactionType? = null,
    preselectedAccountId: Long? = null,
    duplicateSourceTransaction: TransactionEntity? = null,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    existingReceipts: List<ReceiptEntity> = emptyList(),
    initialPendingReceiptFiles: List<File> = emptyList(),
    defaultAccountId: Long = 0L,
    quickAmounts: List<Long> = listOf(100L, 500L, 1000L, 2000L, 5000L),
    onSetDefaultAccount: ((Long) -> Unit)? = null,
    onUpdateQuickAmounts: ((List<Long>) -> Unit)? = null,
    onSave: suspend (TransactionEntity) -> Boolean,
    onSaveWithReceipts: (suspend (TransactionEntity, List<File>) -> Boolean)? = null,
    onNavigateToAddAccount: () -> Unit = {},
    onNavigateToCategories: () -> Unit = {},
    onBack: () -> Unit
) {
    val isDark = isMoneyMapDarkTheme()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val seedTx = initialTransaction ?: duplicateSourceTransaction
    val isEditMode = initialTransaction != null
    val isDuplicateMode = initialTransaction == null && duplicateSourceTransaction != null

    var isSaving by remember { mutableStateOf(false) }
    var saveErrorMsg by remember { mutableStateOf<String?>(null) }
    var insufficientBalanceErrorMsg by remember { mutableStateOf<String?>(null) }
    var showPennySuccess by remember { mutableStateOf(false) }
    var showQuickAmountsConfigDialog by remember { mutableStateOf(false) }
    var showCalculatorDialog by remember { mutableStateOf(false) }

    // Receipts state
    var pendingReceiptFiles by remember(initialPendingReceiptFiles) { mutableStateOf<List<File>>(initialPendingReceiptFiles) }
    var currentExistingReceipts by remember(existingReceipts) { mutableStateOf(existingReceipts) }
    var showAddReceiptSheet by remember { mutableStateOf(false) }
    var tempCameraFile by remember { mutableStateOf<File?>(null) }
    var showCameraPermissionRationale by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraFile != null && tempCameraFile!!.exists()) {
            pendingReceiptFiles = pendingReceiptFiles + tempCameraFile!!
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val temp = ReceiptStorageManager.createTempReceiptFile(context)
            tempCameraFile = temp
            val uri = ReceiptStorageManager.getFileProviderUri(context, temp)
            try {
                cameraLauncher.launch(uri)
            } catch (e: Exception) {
                Toast.makeText(context, "Cannot open camera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            showCameraPermissionRationale = true
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            coroutineScope.launch {
                val copiedFiles = mutableListOf<File>()
                for (uri in uris) {
                    val temp = ReceiptStorageManager.copyUriToTempFile(context, uri)
                    if (temp != null) {
                        copiedFiles.add(temp)
                    }
                }
                if (copiedFiles.isNotEmpty()) {
                    pendingReceiptFiles = pendingReceiptFiles + copiedFiles
                }
            }
        }
    }

    val launchCameraCapture: () -> Unit = {
        val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            val temp = ReceiptStorageManager.createTempReceiptFile(context)
            tempCameraFile = temp
            val uri = ReceiptStorageManager.getFileProviderUri(context, temp)
            try {
                cameraLauncher.launch(uri)
            } catch (e: Exception) {
                Toast.makeText(context, "Cannot open camera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    val launchGalleryPick: () -> Unit = {
        try {
            pickMediaLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open gallery: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    var type by remember(seedTx?.id, preselectedType) {
        mutableStateOf(seedTx?.type ?: preselectedType ?: TransactionType.EXPENSE)
    }
    var amountInput by remember(seedTx?.id) {
        val formatted = seedTx?.amountPaise?.let { paise ->
            if (paise % 100L == 0L) (paise / 100L).toString()
            else String.format(Locale.ENGLISH, "%.2f", paise / 100.0)
        } ?: ""
        mutableStateOf(formatted)
    }
    var note by remember(seedTx?.id) { mutableStateOf(seedTx?.note ?: "") }
    var paymentMethod by remember(seedTx?.id) { mutableStateOf(seedTx?.paymentMethod ?: "UPI") }

    var selectedEpochMillis by remember(initialTransaction?.id, duplicateSourceTransaction?.id) {
        mutableLongStateOf(initialTransaction?.dateEpochMillis ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    var selectedAccountId by remember(seedTx?.id, preselectedAccountId) {
        val initialAcc = when {
            seedTx != null -> seedTx.accountId
            preselectedAccountId != null && preselectedAccountId > 0L && accounts.any { it.id == preselectedAccountId } -> preselectedAccountId
            defaultAccountId != 0L && accounts.any { it.id == defaultAccountId } -> defaultAccountId
            else -> accounts.firstOrNull()?.id ?: 0L
        }
        mutableStateOf(initialAcc)
    }
    var selectedToAccountId by remember(seedTx?.id, preselectedAccountId) {
        val initialTo = seedTx?.toAccountId?.takeIf { id -> accounts.any { it.id == id && it.id != selectedAccountId } }
            ?: accounts.firstOrNull { it.id != selectedAccountId }?.id
            ?: 0L
        mutableStateOf(initialTo)
    }

    var showFromAccountDropdown by remember { mutableStateOf(false) }
    var showToAccountDropdown by remember { mutableStateOf(false) }

    LaunchedEffect(accounts, defaultAccountId, preselectedAccountId) {
        if (selectedAccountId == 0L || accounts.none { it.id == selectedAccountId }) {
            selectedAccountId = when {
                preselectedAccountId != null && preselectedAccountId > 0L && accounts.any { it.id == preselectedAccountId } -> preselectedAccountId
                defaultAccountId != 0L && accounts.any { it.id == defaultAccountId } -> defaultAccountId
                else -> accounts.firstOrNull()?.id ?: 0L
            }
        }
        if (selectedToAccountId == 0L || selectedToAccountId == selectedAccountId || accounts.none { it.id == selectedToAccountId }) {
            selectedToAccountId = accounts.firstOrNull { it.id != selectedAccountId }?.id ?: 0L
        }
    }

    val defaultOtherCategory = remember(categories, type) {
        if (type == TransactionType.TRANSFER) null
        else categories.firstOrNull {
            it.type == type && !it.isArchived && it.name.trim().equals("Other", ignoreCase = true)
        }
    }

    val favoriteCategoriesForType = remember(categories, type, seedTx) {
        categories.filter {
            it.type == type && (!it.isArchived || it.id == seedTx?.categoryId) &&
                (it.isFavorite || it.id == seedTx?.categoryId)
        }.sortedWith(compareByDescending<CategoryEntity> { it.isFavorite }.thenBy { it.name })
    }

    var selectedCategoryId by remember(seedTx?.id) {
        val initialSelection = if (seedTx != null) {
            seedTx.categoryId
        } else if (type == TransactionType.TRANSFER) {
            null
        } else {
            defaultOtherCategory?.id
        }
        mutableStateOf(initialSelection)
    }

    // Include active default "Other" tile when selected so user clearly sees the default without duplicating it
    val filteredCategories = remember(favoriteCategoriesForType, defaultOtherCategory, selectedCategoryId) {
        val list = favoriteCategoriesForType.toMutableList()
        if (defaultOtherCategory != null &&
            selectedCategoryId == defaultOtherCategory.id &&
            list.none { it.id == defaultOtherCategory.id }
        ) {
            list.add(0, defaultOtherCategory)
        }
        list.distinctBy { it.id }
    }

    LaunchedEffect(type, categories) {
        if (type == TransactionType.TRANSFER) {
            selectedCategoryId = null
        } else {
            val isPreservedSeed = seedTx != null && type == seedTx.type
            if (isPreservedSeed && selectedCategoryId == seedTx?.categoryId) {
                return@LaunchedEffect
            }
            val currentBelongsToType = selectedCategoryId != null &&
                categories.any { it.id == selectedCategoryId && it.type == type && (!it.isArchived || it.id == seedTx?.categoryId) }
            if (!currentBelongsToType) {
                selectedCategoryId = defaultOtherCategory?.id
            }
        }
    }

    // Paginate visual 4x2 category grid (8 tiles per page)
    val categoryGridPages = remember(filteredCategories) {
        val items = mutableListOf<CategoryChipItem>()
        filteredCategories.forEach { items.add(CategoryChipItem.Category(it)) }
        items.add(CategoryChipItem.AddCategoryButton)
        items.chunked(8)
    }

    val pagerState = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = 0,
        pageCount = { categoryGridPages.size.coerceAtLeast(1) }
    )

    LaunchedEffect(type) {
        if (categoryGridPages.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }

    val modeTintBg = when (type) {
        TransactionType.EXPENSE -> RedesignPalette.pastelPinkSurface()
        TransactionType.INCOME -> RedesignPalette.pastelGreenSurface()
        TransactionType.TRANSFER -> RedesignPalette.pastelBlueSurface()
    }
    val modeBorder = when (type) {
        TransactionType.EXPENSE -> if (isDark) Color(0xFF9F2F49) else Color(0xFFFCA5A5)
        TransactionType.INCOME -> if (isDark) Color(0xFF1F6E48) else Color(0xFF86EFAC)
        TransactionType.TRANSFER -> if (isDark) Color(0xFF2E5AA8) else Color(0xFF93C5FD)
    }
    val modeAccent = when (type) {
        TransactionType.EXPENSE -> RedesignPalette.expenseText()
        TransactionType.INCOME -> RedesignPalette.incomeText()
        TransactionType.TRANSFER -> RedesignPalette.accentBlue()
    }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Top
        ),
        topBar = {
            Surface(color = RedesignPalette.screenCanvas()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("add_tx_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RedesignPalette.primaryInk()
                        )
                    }
                    Text(
                        text = when {
                            isEditMode -> "Edit Transaction"
                            isDuplicateMode -> "Duplicate Transaction"
                            else -> "Add Transaction"
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RedesignPalette.primaryInk()
                    )
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(RedesignPalette.screenCanvas())
                .padding(innerPadding)
        ) {
            val showModeBanner = maxHeight >= 480.dp
            Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1–4. Mode Banner, Segmented Type, Amount Input & Quick Amounts grouped compactly
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showModeBanner) {
                        when (type) {
                            TransactionType.EXPENSE -> RedesignedPromoBanner(
                                title = "Track Every Expense Easily!",
                                subtitle = "Log your spending and stay in control.",
                                gradientColors = if (isDark) {
                                    listOf(Color(0xFF281828), Color(0xFF17223B))
                                } else {
                                    listOf(Color(0xFFF3EEFF), Color(0xFFEAF3FF))
                                },
                                borderColor = if (isDark) Color(0xFF3E2944) else Color(0xFFE0E7FF),
                                illustration = { AddExpenseBannerIllustration(modifier = Modifier.size(width = 68.dp, height = 54.dp)) },
                                illustrationOnStart = false,
                                compact = true,
                                testTag = "add_tx_mode_banner"
                            )
                            TransactionType.INCOME -> RedesignedPromoBanner(
                                title = "Record Your Income!",
                                subtitle = "Keep track of your earnings and grow your savings.",
                                gradientColors = if (isDark) {
                                    listOf(Color(0xFF102A20), Color(0xFF163529))
                                } else {
                                    listOf(Color(0xFFE9FBF0), Color(0xFFE2F7EA))
                                },
                                borderColor = if (isDark) Color(0xFF1E4C39) else Color(0xFFC9F0D8),
                                illustration = { AddIncomeBannerIllustration(modifier = Modifier.size(width = 68.dp, height = 54.dp)) },
                                illustrationOnStart = false,
                                compact = true,
                                testTag = "add_tx_mode_banner"
                            )
                            TransactionType.TRANSFER -> RedesignedPromoBanner(
                                title = "Transfer Between Accounts",
                                subtitle = "Move money safely and keep balances updated.",
                                gradientColors = if (isDark) {
                                    listOf(Color(0xFF14233F), Color(0xFF1C2D52))
                                } else {
                                    listOf(Color(0xFFEBF3FF), Color(0xFFE5EEFF))
                                },
                                borderColor = if (isDark) Color(0xFF243F70) else Color(0xFFD2E4FF),
                                illustration = { TransactionHeroTransferIllustration(modifier = Modifier.size(width = 72.dp, height = 54.dp)) },
                                illustrationOnStart = false,
                                compact = true,
                                testTag = "add_tx_mode_banner"
                            )
                        }
                        }

                        // Segmented Type Selector (Expense / Income / Transfer)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = RedesignPalette.cardSurface(),
                            border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                        ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                TransactionType.EXPENSE to "↓ Expense",
                                TransactionType.INCOME to "↑ Income",
                                TransactionType.TRANSFER to "⇄ Transfer"
                            ).forEach { (t, label) ->
                                val isSel = type == t
                                val tabBg = when {
                                    !isSel -> Color.Transparent
                                    t == TransactionType.EXPENSE -> RedesignPalette.pastelPinkSurface()
                                    t == TransactionType.INCOME -> RedesignPalette.pastelGreenSurface()
                                    else -> RedesignPalette.pastelBlueSurface()
                                }
                                val tabBorder = when {
                                    !isSel -> Color.Transparent
                                    t == TransactionType.EXPENSE -> RedesignPalette.pastelPinkBorder()
                                    t == TransactionType.INCOME -> RedesignPalette.pastelGreenBorder()
                                    else -> RedesignPalette.pastelBlueBorder()
                                }
                                val tabInk = when {
                                    !isSel -> RedesignPalette.secondaryInk()
                                    t == TransactionType.EXPENSE -> RedesignPalette.expenseText()
                                    t == TransactionType.INCOME -> RedesignPalette.incomeText()
                                    else -> RedesignPalette.accentBlue()
                                }
                                Surface(
                                    onClick = { type = t },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 38.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = tabBg,
                                    border = if (isSel) BorderStroke(1.dp, tabBorder) else null
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                        Text(
                                            text = label,
                                            fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = tabInk,
                                            fontSize = 13.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        }

                        // Large Pastel Amount Input + Quick Calculator Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "₹",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = RedesignPalette.primaryInk()
                            )
                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = { amountInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                textStyle = LocalTextStyle.current.copy(
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RedesignPalette.primaryInk()
                                ),
                                placeholder = {
                                    Text(
                                        "0",
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedesignPalette.secondaryInk().copy(alpha = 0.6f)
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = modeTintBg,
                                    unfocusedContainerColor = modeTintBg,
                                    focusedBorderColor = modeAccent,
                                    unfocusedBorderColor = modeBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .bringIntoViewOnFocus()
                                    .testTag("amount_input_field"),
                                shape = RoundedCornerShape(16.dp)
                            )
                            Surface(
                                onClick = { showCalculatorDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                color = RedesignPalette.pastelBlueSurface(),
                                border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder()),
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("amount_calculator_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Calculate,
                                        contentDescription = "Open Quick Calculator",
                                        tint = RedesignPalette.accentBlue(),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        // Quick Amount Suggestion Pills + Custom
                        if (quickAmounts.isNotEmpty() || onUpdateQuickAmounts != null) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(quickAmounts) { quickVal ->
                                    val numStr = quickVal.toString()
                                    val formatted = CurrencyFormatter.formatRupees(quickVal * 100L)
                                    val isSel = amountInput == numStr
                                    Surface(
                                        onClick = { amountInput = numStr },
                                        shape = RoundedCornerShape(50),
                                        color = if (isSel) RedesignPalette.pastelBlueSurface() else RedesignPalette.cardSurface(),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSel) RedesignPalette.accentBlue() else RedesignPalette.cardBorder()
                                        )
                                    ) {
                                        Text(
                                            text = formatted,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSel) RedesignPalette.accentBlue() else RedesignPalette.primaryInk(),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                if (onUpdateQuickAmounts != null) {
                                    item {
                                        Surface(
                                            onClick = { showQuickAmountsConfigDialog = true },
                                            shape = RoundedCornerShape(50),
                                            color = RedesignPalette.pastelBlueSurface(),
                                            border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder()),
                                            modifier = Modifier.testTag("add_quick_amount_button")
                                        ) {
                                            Text(
                                                text = "+ Custom",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = RedesignPalette.accentBlue(),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Account Validation Banner if no accounts exist
                if (accounts.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("no_accounts_warning_card"),
                            shape = RoundedCornerShape(16.dp),
                            color = RedesignPalette.pastelPinkSurface(),
                            border = BorderStroke(1.dp, RedesignPalette.pastelPinkBorder())
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "No Accounts Found",
                                    fontWeight = FontWeight.Bold,
                                    color = RedesignPalette.expenseText()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Please add a bank, cash, or wallet account first to record transactions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RedesignPalette.secondaryInk(),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onNavigateToAddAccount,
                                    colors = ButtonDefaults.buttonColors(containerColor = RedesignPalette.accentBlue()),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Account")
                                }
                            }
                        }
                    }
                }

                // 5. Visual 4-Column Category Grid (for Expense and Income)
                if (type != TransactionType.TRANSFER) {
                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Category",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                Text(
                                    text = "Manage",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RedesignPalette.accentBlue(),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onNavigateToCategories)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                        .testTag("manage_categories_button")
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))

                            if (filteredCategories.isEmpty()) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("empty_category_state_card"),
                                    color = RedesignPalette.cardSurface(),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "No Favourite ${if (type == TransactionType.EXPENSE) "Expense" else "Income"} Categories",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = RedesignPalette.primaryInk(),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Text(
                                            text = "Add your own categories and mark your favourites to see them here.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RedesignPalette.secondaryInk(),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Button(
                                            onClick = onNavigateToCategories,
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(containerColor = RedesignPalette.accentBlue()),
                                            modifier = Modifier.testTag("empty_state_add_category_button")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("+ Add Category", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else {
                                @Composable
                                fun CategoryGridPageContent(pageItems: List<CategoryChipItem>) {
                                    val rows = pageItems.chunked(4)
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rows.forEach { rowItems ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                rowItems.forEach { gridItem ->
                                                        when (gridItem) {
                                                            is CategoryChipItem.Category -> {
                                                                val cat = gridItem.entity
                                                                val isSel = selectedCategoryId == cat.id
                                                                val catCol = parseColorHex(cat.colorHex, MoneyMapBlue)
                                                                val selectedBg = if (type == TransactionType.INCOME) {
                                                                    RedesignPalette.pastelGreenSurface()
                                                                } else {
                                                                    RedesignPalette.pastelPinkSurface()
                                                                }
                                                                val selectedBorder = if (type == TransactionType.INCOME) {
                                                                    RedesignPalette.incomeText()
                                                                } else {
                                                                    RedesignPalette.expenseText()
                                                                }

                                                                Box(modifier = Modifier.weight(1f)) {
                                                                    Surface(
                                                                        onClick = { selectedCategoryId = cat.id },
                                                                        shape = RoundedCornerShape(16.dp),
                                                                        color = if (isSel) selectedBg else RedesignPalette.cardSurface(),
                                                                        border = BorderStroke(
                                                                            if (isSel) 1.5.dp else 1.dp,
                                                                            if (isSel) selectedBorder else RedesignPalette.cardBorder()
                                                                        ),
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .height(74.dp)
                                                                    ) {
                                                                        Column(
                                                                            modifier = Modifier
                                                                                .fillMaxSize()
                                                                                .padding(horizontal = 4.dp, vertical = 6.dp),
                                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                                            verticalArrangement = Arrangement.Center
                                                                        ) {
                                                                            Box(
                                                                                modifier = Modifier
                                                                                    .size(34.dp)
                                                                                    .clip(CircleShape)
                                                                                    .background(catCol.copy(alpha = if (isDark) 0.24f else 0.14f)),
                                                                                contentAlignment = Alignment.Center
                                                                            ) {
                                                                                Icon(
                                                                                    imageVector = getCategoryIcon(cat.iconName),
                                                                                    contentDescription = null,
                                                                                    tint = catCol,
                                                                                    modifier = Modifier.size(18.dp)
                                                                                )
                                                                            }
                                                                            Spacer(modifier = Modifier.height(4.dp))
                                                                            Text(
                                                                                text = cat.name,
                                                                                fontSize = 11.sp,
                                                                                lineHeight = 13.sp,
                                                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                                                color = RedesignPalette.primaryInk(),
                                                                                maxLines = 2,
                                                                                overflow = TextOverflow.Ellipsis,
                                                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                                            )
                                                                        }
                                                                    }
                                                                    if (isSel) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .align(Alignment.TopEnd)
                                                                                .offset(x = (-4).dp, y = 4.dp)
                                                                                .size(18.dp)
                                                                                .clip(CircleShape)
                                                                                .background(selectedBorder),
                                                                            contentAlignment = Alignment.Center
                                                                        ) {
                                                                            Icon(
                                                                                imageVector = Icons.Default.Check,
                                                                                contentDescription = "Selected",
                                                                                tint = Color.White,
                                                                                modifier = Modifier.size(12.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            is CategoryChipItem.AddCategoryButton -> {
                                                                Surface(
                                                                    onClick = onNavigateToCategories,
                                                                    shape = RoundedCornerShape(16.dp),
                                                                    color = RedesignPalette.pastelBlueSurface().copy(alpha = 0.7f),
                                                                    border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder()),
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .height(74.dp)
                                                                ) {
                                                                    Column(
                                                                        modifier = Modifier
                                                                            .fillMaxSize()
                                                                            .padding(6.dp),
                                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                                        verticalArrangement = Arrangement.Center
                                                                    ) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .size(34.dp)
                                                                                .clip(CircleShape)
                                                                                .background(RedesignPalette.accentBlue().copy(alpha = 0.14f)),
                                                                            contentAlignment = Alignment.Center
                                                                        ) {
                                                                            Icon(
                                                                                imageVector = Icons.Default.Add,
                                                                                contentDescription = "Add Category",
                                                                                tint = RedesignPalette.accentBlue(),
                                                                                modifier = Modifier.size(18.dp)
                                                                            )
                                                                        }
                                                                        Spacer(modifier = Modifier.height(4.dp))
                                                                        Text(
                                                                            text = "+ Category",
                                                                            fontSize = 11.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = RedesignPalette.accentBlue(),
                                                                            maxLines = 1
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                }
                                                repeat(4 - rowItems.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (categoryGridPages.size <= 1) {
                                        CategoryGridPageContent(categoryGridPages.firstOrNull() ?: emptyList())
                                    } else {
                                        androidx.compose.foundation.pager.HorizontalPager(
                                            state = pagerState,
                                            modifier = Modifier.fillMaxWidth()
                                        ) { pageIndex ->
                                            CategoryGridPageContent(categoryGridPages.getOrNull(pageIndex) ?: emptyList())
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            repeat(categoryGridPages.size) { iteration ->
                                                val isSelected = pagerState.currentPage == iteration
                                                Box(
                                                    modifier = Modifier
                                                        .padding(horizontal = 3.dp)
                                                        .height(7.dp)
                                                        .width(if (isSelected) 18.dp else 7.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) RedesignPalette.accentBlue()
                                                            else RedesignPalette.cardBorder()
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Account Section (Pills for Expense/Income; Dropdowns for Transfer)
                if (type == TransactionType.TRANSFER) {
                    item {
                        val fromAcc = accounts.find { it.id == selectedAccountId }
                        val toAcc = accounts.find { it.id == selectedToAccountId }
                        val destinationCandidates = accounts.filter { it.id != selectedAccountId }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // From Account Dropdown Card
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "From Account",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        onClick = { showFromAccountDropdown = true },
                                        shape = RoundedCornerShape(16.dp),
                                        color = RedesignPalette.cardSurface(),
                                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("transfer_from_account_selector")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 13.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(RedesignPalette.pastelBlueSurface()),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AccountBalance,
                                                    contentDescription = null,
                                                    tint = RedesignPalette.accentBlue(),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = fromAcc?.name ?: "Select Account",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RedesignPalette.primaryInk(),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (fromAcc != null) {
                                                    val fromSub = buildString {
                                                        append(fromAcc.type.displayName)
                                                        if (fromAcc.accountNumberMasked.isNotBlank()) {
                                                            append(" •••• ${fromAcc.accountNumberMasked.takeLast(4)}")
                                                        }
                                                    }
                                                    Text(
                                                        text = fromSub,
                                                        fontSize = 12.sp,
                                                        color = RedesignPalette.secondaryInk()
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Choose From Account",
                                                tint = RedesignPalette.secondaryInk()
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showFromAccountDropdown,
                                        onDismissRequest = { showFromAccountDropdown = false },
                                        modifier = Modifier.fillMaxWidth(0.85f)
                                    ) {
                                        accounts.forEach { acc ->
                                            DropdownMenuItem(
                                                text = {
                                                    val sub = acc.type.displayName
                                                    Text(
                                                        "${acc.name} ($sub)",
                                                        fontWeight = if (acc.id == selectedAccountId) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                onClick = {
                                                    selectedAccountId = acc.id
                                                    if (selectedToAccountId == acc.id) {
                                                        selectedToAccountId = accounts.firstOrNull { it.id != acc.id }?.id ?: 0L
                                                    }
                                                    showFromAccountDropdown = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // To Account (Destination) Dropdown Card
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "To Account (Destination)",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        onClick = { showToAccountDropdown = true },
                                        shape = RoundedCornerShape(16.dp),
                                        color = RedesignPalette.cardSurface(),
                                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("transfer_to_account_selector")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 13.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(RedesignPalette.pastelPurpleSurface()),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AccountBalanceWallet,
                                                    contentDescription = null,
                                                    tint = RedesignPalette.transferText(),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = toAcc?.name ?: "Select Destination Account",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RedesignPalette.primaryInk(),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (toAcc != null) {
                                                    val toSub = buildString {
                                                        append(toAcc.type.displayName)
                                                        if (toAcc.accountNumberMasked.isNotBlank()) {
                                                            append(" •••• ${toAcc.accountNumberMasked.takeLast(4)}")
                                                        }
                                                    }
                                                    Text(
                                                        text = toSub,
                                                        fontSize = 12.sp,
                                                        color = RedesignPalette.secondaryInk()
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Choose To Account",
                                                tint = RedesignPalette.secondaryInk()
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showToAccountDropdown,
                                        onDismissRequest = { showToAccountDropdown = false },
                                        modifier = Modifier.fillMaxWidth(0.85f)
                                    ) {
                                        if (destinationCandidates.isEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("Add another account to transfer") },
                                                onClick = {
                                                    showToAccountDropdown = false
                                                    onNavigateToAddAccount()
                                                }
                                            )
                                        } else {
                                            destinationCandidates.forEach { acc ->
                                                DropdownMenuItem(
                                                    text = {
                                                        val sub = acc.type.displayName
                                                        Text(
                                                            "${acc.name} ($sub)",
                                                            fontWeight = if (acc.id == selectedToAccountId) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    },
                                                    onClick = {
                                                        selectedToAccountId = acc.id
                                                        showToAccountDropdown = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Account",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                if (selectedAccountId != 0L) {
                                    val isDefault = selectedAccountId == defaultAccountId
                                    TextButton(
                                        onClick = {
                                            if (!isDefault) {
                                                onSetDefaultAccount?.invoke(selectedAccountId)
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("set_default_account_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isDefault) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = null,
                                            tint = if (isDefault) Color(0xFFF59E0B) else RedesignPalette.accentBlue(),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isDefault) "Default Account" else "Select Default",
                                            fontSize = 12.sp,
                                            color = if (isDefault) Color(0xFFD97706) else RedesignPalette.accentBlue(),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            androidx.compose.foundation.lazy.LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(accounts, key = { it.id }) { acc ->
                                    val isSel = selectedAccountId == acc.id
                                    val isDefault = acc.id == defaultAccountId
                                    Surface(
                                        onClick = { selectedAccountId = acc.id },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSel) RedesignPalette.pastelGreenSurface() else RedesignPalette.cardSurface(),
                                        border = BorderStroke(
                                            if (isSel) 1.5.dp else 1.dp,
                                            if (isSel) RedesignPalette.incomeText() else RedesignPalette.cardBorder()
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (isDefault) {
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = "Default Account",
                                                    tint = Color(0xFFF59E0B),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = acc.name,
                                                fontSize = 13.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (isSel) RedesignPalette.incomeText() else RedesignPalette.primaryInk()
                                            )
                                        }
                                    }
                                }
                                item {
                                    Surface(
                                        onClick = onNavigateToAddAccount,
                                        shape = RoundedCornerShape(12.dp),
                                        color = RedesignPalette.pastelBlueSurface(),
                                        border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder())
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                tint = RedesignPalette.accentBlue(),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Account",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = RedesignPalette.accentBlue()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Note Input (Optional)
                item {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = { Text("Add Note (Optional)", color = RedesignPalette.secondaryInk()) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = null,
                                tint = RedesignPalette.secondaryInk()
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RedesignPalette.cardSurface(),
                            unfocusedContainerColor = RedesignPalette.cardSurface(),
                            focusedBorderColor = RedesignPalette.accentBlue(),
                            unfocusedBorderColor = RedesignPalette.cardBorder()
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocus()
                            .testTag("transaction_note_field"),
                        shape = RoundedCornerShape(16.dp),
                        maxLines = 4
                    )
                }

                // 8. Receipt Attachment Card
                item {
                    if (pendingReceiptFiles.isEmpty() && currentExistingReceipts.isEmpty()) {
                        Surface(
                            onClick = { showAddReceiptSheet = true },
                            shape = RoundedCornerShape(16.dp),
                            color = RedesignPalette.cardSurface(),
                            border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_receipt_button_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(RedesignPalette.pastelBlueSurface()),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = RedesignPalette.accentBlue(),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Add Receipt (Optional)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = RedesignPalette.primaryInk()
                                    )
                                    Text(
                                        text = "Take a photo or choose from gallery",
                                        fontSize = 12.sp,
                                        color = RedesignPalette.secondaryInk()
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = RedesignPalette.secondaryInk(),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = RedesignPalette.cardSurface(),
                            border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("attached_receipts_card")
                        ) {
                            Box(modifier = Modifier.padding(14.dp)) {
                                AttachedReceiptsRow(
                                    receiptFiles = pendingReceiptFiles,
                                    receiptEntities = currentExistingReceipts,
                                    onAddMore = { showAddReceiptSheet = true },
                                    onReceiptClick = { _ -> },
                                    onRemoveReceipt = { index ->
                                        if (pendingReceiptFiles.isNotEmpty() && index < pendingReceiptFiles.size) {
                                            pendingReceiptFiles = pendingReceiptFiles.toMutableList().apply { removeAt(index) }
                                        } else if (currentExistingReceipts.isNotEmpty()) {
                                            currentExistingReceipts = currentExistingReceipts.toMutableList().apply { removeAt(index) }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // 9. Date & Time Selector Card
                item {
                    val dateTimeFmt = remember { SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.ENGLISH) }
                    Surface(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(16.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        modifier = Modifier.fillMaxWidth()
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
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(RedesignPalette.pastelBlueSurface()),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = RedesignPalette.accentBlue(),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = dateTimeFmt.format(Date(selectedEpochMillis)),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = RedesignPalette.primaryInk(),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = { showDatePicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = RedesignPalette.pastelBlueSurface(),
                                    modifier = Modifier.testTag("date_picker_button")
                                ) {
                                    Text(
                                        text = "Date",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedesignPalette.accentBlue(),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    onClick = { showTimePicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = RedesignPalette.pastelBlueSurface(),
                                    modifier = Modifier.testTag("time_picker_button")
                                ) {
                                    Text(
                                        text = "Time",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedesignPalette.accentBlue(),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 10. Sticky Keyboard-Aware Save Button
            KeyboardAwareActionBottomBar {
                Button(
                    onClick = {
                        if (isSaving) return@Button
                        val paise = CurrencyFormatter.parseInputToPaise(amountInput)
                        if (paise <= 0L) return@Button
                        if (accounts.isEmpty() || selectedAccountId == 0L) return@Button
                        if (type == TransactionType.TRANSFER && (selectedToAccountId == 0L || selectedToAccountId == selectedAccountId)) return@Button

                        val resolvedCategoryId = if (type == TransactionType.TRANSFER) {
                            null
                        } else if (seedTx != null && type == seedTx.type && selectedCategoryId == seedTx.categoryId) {
                            seedTx.categoryId
                        } else {
                            selectedCategoryId ?: defaultOtherCategory?.id
                        }
                        val selectedCat = categories.find { it.id == resolvedCategoryId }
                        val defaultTitle = when (type) {
                            TransactionType.TRANSFER -> "Transfer"
                            TransactionType.INCOME -> selectedCat?.name ?: "Other"
                            TransactionType.EXPENSE -> selectedCat?.name ?: "Other"
                        }

                        val resolvedMerchant = when {
                            initialTransaction != null && initialTransaction.merchantOrPayee.isNotBlank() -> initialTransaction.merchantOrPayee
                            duplicateSourceTransaction != null && duplicateSourceTransaction.merchantOrPayee.isNotBlank() -> duplicateSourceTransaction.merchantOrPayee
                            else -> defaultTitle
                        }

                        val baseTx = initialTransaction ?: TransactionEntity(
                            type = type,
                            amountPaise = paise,
                            accountId = selectedAccountId,
                            dateEpochMillis = selectedEpochMillis,
                            merchantOrPayee = resolvedMerchant
                        )
                        val tx = baseTx.copy(
                            type = type,
                            amountPaise = paise,
                            categoryId = resolvedCategoryId,
                            accountId = selectedAccountId,
                            toAccountId = if (type == TransactionType.TRANSFER) selectedToAccountId else null,
                            merchantOrPayee = resolvedMerchant,
                            note = note,
                            paymentMethod = paymentMethod,
                            dateEpochMillis = selectedEpochMillis
                        )
                        isSaving = true
                        coroutineScope.launch {
                            try {
                                val success = if (onSaveWithReceipts != null) {
                                    onSaveWithReceipts(tx, pendingReceiptFiles)
                                } else {
                                    onSave(tx)
                                }
                                if (success) {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    showPennySuccess = true
                                    kotlinx.coroutines.delay(700)
                                    onBack()
                                } else {
                                    isSaving = false
                                    saveErrorMsg = "Your transaction was not saved. Your entered details are still available to retry."
                                }
                            } catch (e: Exception) {
                                isSaving = false
                                val msg = e.message ?: ""
                                if (msg.contains("Insufficient balance")) {
                                    insufficientBalanceErrorMsg = msg
                                } else {
                                    saveErrorMsg = if (com.thecorporatedeveloper.moneymap.core.util.StorageSafety.isStorageOrDatabaseError(e)) {
                                        "Not enough storage to save this transaction. Free some device space and try again."
                                    } else {
                                        "Your transaction was not saved. Your entered details are still available to retry."
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_transaction_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RedesignPalette.accentBlue(),
                        contentColor = Color.White
                    ),
                    enabled = accounts.isNotEmpty() && !isSaving
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (isSaving) "Saving..." else "Save Transaction",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            }
        }
    }

    if (showCalculatorDialog) {
        QuickCalculatorDialog(
            initialValue = amountInput,
            onDismiss = { showCalculatorDialog = false },
            onConfirmAmount = { computed ->
                amountInput = computed
                showCalculatorDialog = false
            }
        )
    }


    if (showPennySuccess) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PennyIllustration(size = 64.dp)
                    Text("Saved Successfully!", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MoneyMapNavy)
                }
            }
        }
    }

    if (insufficientBalanceErrorMsg != null) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { insufficientBalanceErrorMsg = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = MoneyMapRed)
                    Text("Insufficient Balance", fontWeight = FontWeight.Bold)
                }
            },
            text = { Text(insufficientBalanceErrorMsg!!) },
            confirmButton = {
                TextButton(
                    onClick = { insufficientBalanceErrorMsg = null },
                    modifier = Modifier.testTag("insufficient_balance_change_account")
                ) {
                    Text("Change Account", fontWeight = FontWeight.Bold, color = MoneyMapNavy)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { insufficientBalanceErrorMsg = null },
                    modifier = Modifier.testTag("insufficient_balance_not_now")
                ) {
                    Text("Not Now", color = TextSecondary)
                }
            }
        )
    }

    if (saveErrorMsg != null) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { saveErrorMsg = null },
            title = { Text("Save Failed", fontWeight = FontWeight.Bold) },
            text = { Text(saveErrorMsg!!) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val errorMsg = saveErrorMsg
                        saveErrorMsg = null
                        coroutineScope.launch {
                            try {
                                val paise = CurrencyFormatter.parseInputToPaise(amountInput)
                                val selectedCat = categories.find { it.id == selectedCategoryId }
                                val defaultTitle = when (type) {
                                    TransactionType.TRANSFER -> "Transfer"
                                    TransactionType.INCOME -> selectedCat?.name ?: "Income"
                                    TransactionType.EXPENSE -> selectedCat?.name ?: "Expense"
                                }
                                val tx = (initialTransaction ?: TransactionEntity(
                                    type = type,
                                    amountPaise = paise,
                                    accountId = selectedAccountId,
                                    dateEpochMillis = selectedEpochMillis,
                                    merchantOrPayee = defaultTitle
                                )).copy(
                                    type = type,
                                    amountPaise = paise,
                                    categoryId = if (type == TransactionType.TRANSFER) null else selectedCategoryId,
                                    accountId = selectedAccountId,
                                    toAccountId = if (type == TransactionType.TRANSFER) selectedToAccountId else null,
                                    merchantOrPayee = defaultTitle,
                                    note = note,
                                    paymentMethod = paymentMethod,
                                    dateEpochMillis = selectedEpochMillis
                                )
                                val success = onSave(tx)
                                if (success) {
                                    onBack()
                                } else {
                                    saveErrorMsg = errorMsg
                                }
                            } catch (e: Exception) {
                                saveErrorMsg = errorMsg
                            }
                        }
                    },
                    modifier = Modifier.testTag("retry_save_button")
                ) {
                    Text("Retry", fontWeight = FontWeight.Bold, color = MoneyMapNavy)
                }
            },
            dismissButton = {
                TextButton(onClick = { saveErrorMsg = null }) {
                    Text("Not now")
                }
            }
        )
    }

    if (showDatePicker) {
        val initialUtc = remember(selectedEpochMillis) {
            val localCal = Calendar.getInstance().apply { timeInMillis = selectedEpochMillis }
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(localCal.get(Calendar.YEAR), localCal.get(Calendar.MONTH), localCal.get(Calendar.DAY_OF_MONTH))
            }
            utcCal.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtc)

        DatePickerDialog(
            colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val year = utcCal.get(Calendar.YEAR)
                            val month = utcCal.get(Calendar.MONTH)
                            val day = utcCal.get(Calendar.DAY_OF_MONTH)

                            val updatedCal = Calendar.getInstance().apply {
                                timeInMillis = selectedEpochMillis
                                set(Calendar.YEAR, year)
                                set(Calendar.MONTH, month)
                                set(Calendar.DAY_OF_MONTH, day)
                            }
                            selectedEpochMillis = updatedCal.timeInMillis
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("date_picker_confirm_button")
                ) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val localCal = remember(selectedEpochMillis) {
            Calendar.getInstance().apply { timeInMillis = selectedEpochMillis }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = localCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = localCal.get(Calendar.MINUTE),
            is24Hour = false
        )

        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updatedCal = Calendar.getInstance().apply {
                            timeInMillis = selectedEpochMillis
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        selectedEpochMillis = updatedCal.timeInMillis
                        showTimePicker = false
                    },
                    modifier = Modifier.testTag("time_picker_confirm_button")
                ) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            },
            title = { Text("Select Time", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timePickerState)
                }
            }
        )
    }

    if (showCameraPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showCameraPermissionRationale = false },
            title = { Text("Camera Permission Required", fontWeight = FontWeight.Bold) },
            text = { Text("MoneyMap needs camera access to capture receipt photos.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCameraPermissionRationale = false
                        cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                    }
                ) {
                    Text("Grant Permission", fontWeight = FontWeight.Bold, color = MoneyMapNavy)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCameraPermissionRationale = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showQuickAmountsConfigDialog && onUpdateQuickAmounts != null) {
        com.thecorporatedeveloper.moneymap.ui.screens.QuickAmountsConfigDialog(
            currentAmounts = quickAmounts,
            onSave = { updated ->
                onUpdateQuickAmounts(updated)
                showQuickAmountsConfigDialog = false
            },
            onDismiss = { showQuickAmountsConfigDialog = false }
        )
    }

    if (showAddReceiptSheet) {
        AddReceiptBottomSheet(
            onDismiss = { showAddReceiptSheet = false },
            onTakePhoto = { launchCameraCapture() },
            onChooseGallery = { launchGalleryPick() }
        )
    }
}

private enum class HistoryPeriodFilter(val label: String) {
    ALL_TIME("All Time"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    THIS_YEAR("This Year")
}

private data class TransactionDayGroup(
    val headingText: String,
    val transactions: List<TransactionEntity>,
    val dayNetPaise: Long
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionHistoryScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    hideAmounts: Boolean,
    isDataLoaded: Boolean = true,
    initialAccountFilterId: Long? = null,
    onNavigateToDetails: (Long) -> Unit,
    onNavigateToAdd: () -> Unit,
    onNavigateToFavorites: () -> Unit = {},
    onToggleFavorite: ((TransactionEntity) -> Unit)? = null,
    onNavigateToEdit: ((Long) -> Unit)? = null,
    onDeleteTransaction: ((TransactionEntity) -> Unit)? = null,
    onNavigateToSmartEntry: () -> Unit = {}
) {
    val isDark = isMoneyMapDarkTheme()
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var selectedPeriodFilter by remember { mutableStateOf(HistoryPeriodFilter.ALL_TIME) }
    var selectedAccountFilterId by remember(initialAccountFilterId) { mutableStateOf<Long?>(initialAccountFilterId) }
    var favoritesOnlyFilter by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var transactionToDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.ENGLISH) }

    val zone = remember { ZoneId.systemDefault() }
    val currentMonth = remember { YearMonth.now() }
    val rangeDateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH) }
    val rangeShortFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH) }

    // Period bounds used for filtering (when a specific period is selected) and for the Period Summary Card
    val periodBounds = remember(selectedPeriodFilter, currentMonth) {
        when (selectedPeriodFilter) {
            HistoryPeriodFilter.THIS_MONTH -> {
                val startDate = currentMonth.atDay(1)
                val endDate = currentMonth.atEndOfMonth()
                Triple(
                    startDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                    endDate.atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli(),
                    "${startDate.format(rangeShortFmt)} – ${endDate.format(rangeDateFmt)}"
                )
            }
            HistoryPeriodFilter.LAST_MONTH -> {
                val lastMonth = currentMonth.minusMonths(1)
                val startDate = lastMonth.atDay(1)
                val endDate = lastMonth.atEndOfMonth()
                Triple(
                    startDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                    endDate.atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli(),
                    "${startDate.format(rangeShortFmt)} – ${endDate.format(rangeDateFmt)}"
                )
            }
            HistoryPeriodFilter.THIS_YEAR -> {
                val year = LocalDate.now().year
                val startDate = LocalDate.of(year, 1, 1)
                val endDate = LocalDate.of(year, 12, 31)
                Triple(
                    startDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                    endDate.atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli(),
                    "1 Jan – 31 Dec $year"
                )
            }
            HistoryPeriodFilter.ALL_TIME -> {
                // Summary card displays "This Month" overview when viewing All Time
                val startDate = currentMonth.atDay(1)
                val endDate = currentMonth.atEndOfMonth()
                Triple(
                    startDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                    endDate.atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli(),
                    "${startDate.format(rangeShortFmt)} – ${endDate.format(rangeDateFmt)}"
                )
            }
        }
    }

    val filteredList = remember(
        transactions,
        searchQuery,
        selectedTypeFilter,
        selectedPeriodFilter,
        selectedAccountFilterId,
        favoritesOnlyFilter,
        periodBounds,
        categoryMap,
        accountMap
    ) {
        transactions.filter { tx ->
            val matchesType = selectedTypeFilter == null || tx.type == selectedTypeFilter
            val matchesPeriod = selectedPeriodFilter == HistoryPeriodFilter.ALL_TIME ||
                tx.dateEpochMillis in periodBounds.first..periodBounds.second
            val matchesAccount = selectedAccountFilterId == null ||
                tx.accountId == selectedAccountFilterId ||
                tx.toAccountId == selectedAccountFilterId
            val matchesFavorite = !favoritesOnlyFilter || tx.isFavorite

            val matchesQuery = if (searchQuery.isBlank()) {
                true
            } else {
                val q = searchQuery.trim().lowercase(Locale.ENGLISH)
                val matchesMerchant = tx.merchantOrPayee.lowercase(Locale.ENGLISH).contains(q)
                val matchesNote = tx.note.lowercase(Locale.ENGLISH).contains(q)
                val catName = categoryMap[tx.categoryId]?.name?.lowercase(Locale.ENGLISH) ?: ""
                val matchesCat = catName.contains(q)
                val accName = accountMap[tx.accountId]?.name?.lowercase(Locale.ENGLISH) ?: ""
                val matchesAcc = accName.contains(q)

                val cleanQ = q.replace("₹", "").replace("rs", "").replace(",", "").replace(" ", "").trim()
                val qAmount = cleanQ.toDoubleOrNull()
                val matchesAmount = if (qAmount != null) {
                    val txRupees = tx.amountPaise / 100.0
                    kotlin.math.abs(txRupees - qAmount) < 0.01 || tx.amountPaise.toString().contains(cleanQ)
                } else {
                    cleanQ.isNotEmpty() && (tx.amountPaise.toString().contains(cleanQ) || (tx.amountPaise / 100.0).toString().contains(cleanQ))
                }

                val txDate = Date(tx.dateEpochMillis)
                val fmt1 = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(txDate).lowercase(Locale.ENGLISH)
                val fmt2 = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(txDate)
                val fmt3 = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).format(txDate)
                val fmt4 = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(txDate)
                val matchesDate = fmt1.contains(q) || fmt2.contains(q) || fmt3.contains(q) || fmt4.contains(q)

                matchesMerchant || matchesNote || matchesCat || matchesAcc || matchesAmount || matchesDate
            }
            matchesType && matchesPeriod && matchesAccount && matchesFavorite && matchesQuery
        }
    }

    // Real Net Flow for the Period Summary Card
    val summaryTitle = if (selectedPeriodFilter == HistoryPeriodFilter.ALL_TIME) "This Month" else selectedPeriodFilter.label
    val summarySubtitle = periodBounds.third
    val summaryNetFlowPaise = remember(filteredList, selectedPeriodFilter, periodBounds) {
        val targetTxs = if (selectedPeriodFilter == HistoryPeriodFilter.ALL_TIME) {
            filteredList.filter { it.dateEpochMillis in periodBounds.first..periodBounds.second }
        } else {
            filteredList
        }
        FinancialCalculator.calculatePeriodSummary(targetTxs).netCashFlowPaise
    }

    val hasActiveAdvancedFilter = selectedPeriodFilter != HistoryPeriodFilter.ALL_TIME ||
        selectedAccountFilterId != null ||
        favoritesOnlyFilter

    val groupedGroups = remember(filteredList) {
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

        filteredList
            .sortedByDescending { it.dateEpochMillis }
            .groupBy { tx ->
                Instant.ofEpochMilli(tx.dateEpochMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
            }
            .toSortedMap(comparator = Comparator.reverseOrder())
            .map { (localDate, txs) ->
                val formattedDate = localDate.format(dateFormatter)
                val heading = when (localDate) {
                    today -> "Today – $formattedDate"
                    yesterday -> "Yesterday – $formattedDate"
                    else -> formattedDate
                }
                val expenseSum = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
                val incomeSum = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise }
                val net = incomeSum - expenseSum
                TransactionDayGroup(
                    headingText = heading,
                    transactions = txs.sortedByDescending { it.dateEpochMillis },
                    dayNetPaise = if (expenseSum > 0 && incomeSum == 0L) -expenseSum else net
                )
            }
    }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RedesignPalette.screenCanvas())
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transaction History",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RedesignPalette.primaryInk()
                    )

                    Surface(
                        onClick = onNavigateToFavorites,
                        shape = CircleShape,
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("history_favorites_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Favorite Transactions",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search Bar + Filter Button Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Search transactions...",
                                fontSize = 14.sp,
                                color = RedesignPalette.secondaryInk()
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Search",
                                tint = RedesignPalette.secondaryInk(),
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RedesignPalette.cardSurface(),
                            unfocusedContainerColor = RedesignPalette.cardSurface(),
                            focusedBorderColor = RedesignPalette.accentBlue(),
                            unfocusedBorderColor = RedesignPalette.cardBorder()
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("history_search_field"),
                        shape = RoundedCornerShape(50),
                        singleLine = true
                    )

                    Surface(
                        onClick = { showFilterDialog = true },
                        shape = CircleShape,
                        color = if (hasActiveAdvancedFilter) RedesignPalette.accentBlue() else RedesignPalette.cardSurface(),
                        border = if (hasActiveAdvancedFilter) null else BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("history_filter_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filter Transactions",
                                tint = if (hasActiveAdvancedFilter) Color.White else RedesignPalette.primaryInk(),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Type Filter Pills: All, Expenses, Income, Transfers
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val isSel = selectedTypeFilter == null
                        Surface(
                            onClick = { selectedTypeFilter = null },
                            shape = RoundedCornerShape(50),
                            color = if (isSel) RedesignPalette.accentBlue() else RedesignPalette.cardSurface(),
                            border = if (isSel) null else BorderStroke(1.dp, RedesignPalette.cardBorder()),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("history_filter_all")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = "All",
                                    fontSize = 12.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) Color.White else RedesignPalette.primaryInk()
                                )
                            }
                        }
                    }
                    item {
                        val isSel = selectedTypeFilter == TransactionType.EXPENSE
                        Surface(
                            onClick = { selectedTypeFilter = TransactionType.EXPENSE },
                            shape = RoundedCornerShape(50),
                            color = if (isSel) RedesignPalette.accentBlue() else RedesignPalette.cardSurface(),
                            border = if (isSel) null else BorderStroke(1.dp, RedesignPalette.cardBorder()),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("history_filter_expense")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = if (isSel) Color.White else RedesignPalette.expenseText(),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Expenses",
                                    fontSize = 12.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) Color.White else RedesignPalette.primaryInk()
                                )
                            }
                        }
                    }
                    item {
                        val isSel = selectedTypeFilter == TransactionType.INCOME
                        Surface(
                            onClick = { selectedTypeFilter = TransactionType.INCOME },
                            shape = RoundedCornerShape(50),
                            color = if (isSel) RedesignPalette.accentBlue() else RedesignPalette.cardSurface(),
                            border = if (isSel) null else BorderStroke(1.dp, RedesignPalette.cardBorder()),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("history_filter_income")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    Icons.Default.ArrowUpward,
                                    contentDescription = null,
                                    tint = if (isSel) Color.White else RedesignPalette.incomeText(),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Income",
                                    fontSize = 12.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) Color.White else RedesignPalette.primaryInk()
                                )
                            }
                        }
                    }
                    item {
                        val isSel = selectedTypeFilter == TransactionType.TRANSFER
                        Surface(
                            onClick = { selectedTypeFilter = TransactionType.TRANSFER },
                            shape = RoundedCornerShape(50),
                            color = if (isSel) RedesignPalette.accentBlue() else RedesignPalette.cardSurface(),
                            border = if (isSel) null else BorderStroke(1.dp, RedesignPalette.cardBorder()),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("history_filter_transfer")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.CompareArrows,
                                    contentDescription = null,
                                    tint = if (isSel) Color.White else RedesignPalette.transferText(),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Transfers",
                                    fontSize = 12.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) Color.White else RedesignPalette.primaryInk()
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (!isDataLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = RedesignPalette.accentBlue())
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RedesignPalette.screenCanvas())
                    .padding(innerPadding)
                    .padding(horizontal = 18.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Period Summary Card (Real Net Flow)
                item {
                    Surface(
                        onClick = { showFilterDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_period_summary_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.pastelBlueSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder())
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDark) RedesignPalette.accentBlue().copy(alpha = 0.22f)
                                            else Color.White.copy(alpha = 0.85f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = RedesignPalette.accentBlue(),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = summaryTitle,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedesignPalette.primaryInk()
                                    )
                                    Text(
                                        text = summarySubtitle,
                                        fontSize = 12.sp,
                                        color = RedesignPalette.secondaryInk(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.formatRupees(
                                        paise = summaryNetFlowPaise,
                                        showSign = true,
                                        hideAmounts = hideAmounts
                                    ),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (summaryNetFlowPaise >= 0) RedesignPalette.incomeText() else RedesignPalette.expenseText(),
                                    modifier = Modifier.testTag("history_period_net_flow")
                                )
                                Text(
                                    text = "Net Flow",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = RedesignPalette.secondaryInk()
                                )
                            }
                        }
                    }
                }

                // 2. Empty state OR Date-wise Grouped Transactions (NO star icons on rows)
                if (groupedGroups.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_empty_state"),
                            shape = RoundedCornerShape(20.dp),
                            color = RedesignPalette.cardSurface(),
                            border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MoneySproutIllustration(size = 64.dp)
                                Text(
                                    text = "No transactions found",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RedesignPalette.primaryInk()
                                )
                                Text(
                                    text = if (searchQuery.isNotBlank() || hasActiveAdvancedFilter || selectedTypeFilter != null) {
                                        "Try adjusting your search or active filters."
                                    } else {
                                        "Tap + below or use Smart Entry to record your first transaction."
                                    },
                                    fontSize = 12.sp,
                                    color = RedesignPalette.secondaryInk(),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                if (hasActiveAdvancedFilter || selectedTypeFilter != null || searchQuery.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            searchQuery = ""
                                            selectedTypeFilter = null
                                            selectedPeriodFilter = HistoryPeriodFilter.ALL_TIME
                                            selectedAccountFilterId = null
                                            favoritesOnlyFilter = false
                                        }
                                    ) {
                                        Text("Reset Filters", color = RedesignPalette.accentBlue(), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    groupedGroups.forEach { group ->
                        item(key = "group_${group.headingText}") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = group.headingText,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedesignPalette.primaryInk()
                                    )
                                    if (group.dayNetPaise != 0L) {
                                        val formattedTotal = CurrencyFormatter.formatRupees(
                                            paise = kotlin.math.abs(group.dayNetPaise),
                                            showSign = false,
                                            hideAmounts = hideAmounts
                                        )
                                        val signedStr = if (hideAmounts) "••••" else {
                                            if (group.dayNetPaise < 0) "-$formattedTotal" else "+$formattedTotal"
                                        }
                                        Text(
                                            text = signedStr,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (group.dayNetPaise < 0) RedesignPalette.expenseText() else RedesignPalette.incomeText()
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = RedesignPalette.cardSurface(),
                                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                                    shadowElevation = if (isDark) 0.dp else 1.dp
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        group.transactions.forEachIndexed { idx, tx ->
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
                                                    .clickable { onNavigateToDetails(tx.id) }
                                                    .padding(horizontal = 14.dp, vertical = 13.dp)
                                                    .testTag("history_tx_row_${tx.id}"),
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
                                                        contentDescription = cat?.name ?: tx.type.name,
                                                        tint = iconColor,
                                                        modifier = Modifier.size(21.dp)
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
                                                    val secondaryLabel = tx.note.ifBlank { cat?.name ?: acc?.name.orEmpty() }
                                                    val timeStr = timeFmt.format(Date(tx.dateEpochMillis))
                                                    Text(
                                                        text = if (secondaryLabel.isNotBlank()) "$secondaryLabel • $timeStr" else timeStr,
                                                        fontSize = 12.sp,
                                                        color = RedesignPalette.secondaryInk(),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(10.dp))

                                                Text(
                                                    text = if (hideAmounts) "••••" else "$signedPrefix${CurrencyFormatter.formatRupees(tx.amountPaise)}",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = amountColor
                                                )
                                            }

                                            if (idx < group.transactions.lastIndex) {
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

                // 3. Smart Entry Promotion Card
                item {
                    Surface(
                        onClick = onNavigateToSmartEntry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_smart_entry_promo_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder())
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
                            SmartEntryScanIllustration()

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Add Transactions Faster ⚡",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RedesignPalette.primaryInk()
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Use Smart Entry to scan UPI/SMS screenshots.",
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Open Smart Entry",
                                tint = RedesignPalette.accentBlue(),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Filter Options Dialog
    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Filter Transactions", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Period", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RedesignPalette.secondaryInk())
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HistoryPeriodFilter.entries.forEach { period ->
                            FilterChip(
                                selected = selectedPeriodFilter == period,
                                onClick = { selectedPeriodFilter = period },
                                label = { Text(period.label, fontSize = 12.sp) }
                            )
                        }
                    }

                    if (accounts.isNotEmpty()) {
                        Text("Account", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RedesignPalette.secondaryInk())
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedAccountFilterId == null,
                                onClick = { selectedAccountFilterId = null },
                                label = { Text("All Accounts", fontSize = 12.sp) }
                            )
                            accounts.forEach { acc ->
                                FilterChip(
                                    selected = selectedAccountFilterId == acc.id,
                                    onClick = { selectedAccountFilterId = acc.id },
                                    label = { Text(acc.name, fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Favorites only", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = favoritesOnlyFilter,
                            onCheckedChange = { favoritesOnlyFilter = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFilterDialog = false }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedPeriodFilter = HistoryPeriodFilter.ALL_TIME
                        selectedAccountFilterId = null
                        favoritesOnlyFilter = false
                        showFilterDialog = false
                    }
                ) {
                    Text("Reset")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailsScreen(
    transaction: TransactionEntity,
    category: CategoryEntity?,
    account: AccountEntity?,
    toAccount: AccountEntity?,
    receipts: List<ReceiptEntity> = emptyList(),
    hideAmounts: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit = {},
    onViewReceipt: (ReceiptEntity) -> Unit = {},
    onViewAllReceipts: () -> Unit = {},
    onAddReceiptFile: (File) -> Unit = {},
    onDeleteReceipt: (ReceiptEntity) -> Unit = {},
    onShareReceipt: (ReceiptEntity) -> Unit = {},
    onDownloadReceipt: (ReceiptEntity) -> Unit = {},
    onReplaceReceipt: (ReceiptEntity, File) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // Receipts states
    var receiptToRemove by remember { mutableStateOf<ReceiptEntity?>(null) }
    var showAddReceiptSheet by remember { mutableStateOf(false) }
    var tempCameraFile by remember { mutableStateOf<File?>(null) }
    var receiptToReplace by remember { mutableStateOf<ReceiptEntity?>(null) }
    var showCameraPermissionRationale by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraFile != null && tempCameraFile!!.exists()) {
            if (receiptToReplace != null) {
                onReplaceReceipt(receiptToReplace!!, tempCameraFile!!)
                receiptToReplace = null
            } else {
                onAddReceiptFile(tempCameraFile!!)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val temp = ReceiptStorageManager.createTempReceiptFile(context)
            tempCameraFile = temp
            val uri = ReceiptStorageManager.getFileProviderUri(context, temp)
            try {
                cameraLauncher.launch(uri)
            } catch (e: Exception) {
                Toast.makeText(context, "Cannot open camera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            showCameraPermissionRationale = true
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            coroutineScope.launch {
                val copiedFiles = mutableListOf<File>()
                for (uri in uris) {
                    val temp = ReceiptStorageManager.copyUriToTempFile(context, uri)
                    if (temp != null) {
                        copiedFiles.add(temp)
                    }
                }
                if (copiedFiles.isNotEmpty()) {
                    if (receiptToReplace != null && copiedFiles.isNotEmpty()) {
                        onReplaceReceipt(receiptToReplace!!, copiedFiles.first())
                        receiptToReplace = null
                    } else {
                        for (file in copiedFiles) {
                            onAddReceiptFile(file)
                        }
                    }
                }
            }
        }
    }

    val launchCameraCapture: () -> Unit = {
        val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            val temp = ReceiptStorageManager.createTempReceiptFile(context)
            tempCameraFile = temp
            val uri = ReceiptStorageManager.getFileProviderUri(context, temp)
            try {
                cameraLauncher.launch(uri)
            } catch (e: Exception) {
                Toast.makeText(context, "Cannot open camera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    val launchGalleryPick: () -> Unit = {
        try {
            pickMediaLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open gallery: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val isDark = isMoneyMapDarkTheme()
    val catColor = category?.let { parseColorHex(it.colorHex, RedesignPalette.accentBlue()) } ?: RedesignPalette.accentBlue()
    val catIcon = category?.iconName?.let { getCategoryIcon(it) } ?: Icons.Default.ReceiptLong
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.ENGLISH) }
    val dateStr = dateFmt.format(Date(transaction.dateEpochMillis))

    val heroBgColor = when (transaction.type) {
        TransactionType.INCOME -> RedesignPalette.pastelGreenSurface()
        TransactionType.EXPENSE -> RedesignPalette.pastelPinkSurface()
        TransactionType.TRANSFER -> RedesignPalette.pastelBlueSurface()
    }
    val heroBorderColor = when (transaction.type) {
        TransactionType.INCOME -> RedesignPalette.pastelGreenBorder()
        TransactionType.EXPENSE -> RedesignPalette.pastelPinkBorder()
        TransactionType.TRANSFER -> RedesignPalette.pastelBlueBorder()
    }
    val typeAccentColor = when (transaction.type) {
        TransactionType.INCOME -> RedesignPalette.incomeText()
        TransactionType.EXPENSE -> RedesignPalette.expenseText()
        TransactionType.TRANSFER -> RedesignPalette.accentBlue()
    }
    val typeBadgeLabel = when (transaction.type) {
        TransactionType.INCOME -> "↑ Income"
        TransactionType.EXPENSE -> "↓ Expense"
        TransactionType.TRANSFER -> "⇄ Transfer"
    }
    val signedAmountText = if (hideAmounts) {
        "••••"
    } else {
        val formatted = CurrencyFormatter.formatRupees(transaction.amountPaise, showSign = false, hideAmounts = false)
        when (transaction.type) {
            TransactionType.INCOME -> "+$formatted"
            TransactionType.EXPENSE -> "-$formatted"
            TransactionType.TRANSFER -> formatted
        }
    }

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
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("transaction_details_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RedesignPalette.primaryInk()
                        )
                    }
                    Text(
                        text = "Transaction Details",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RedesignPalette.primaryInk(),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("details_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (transaction.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (transaction.isFavorite) "Remove from Favorites" else "Mark as Favorite",
                            tint = if (transaction.isFavorite) Color(0xFFF59E0B) else RedesignPalette.secondaryInk()
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirmDialog = true },
                        modifier = Modifier.testTag("details_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = RedesignPalette.expenseText()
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
                .navigationBarsPadding()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Transaction Summary Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_details_hero_card"),
                    shape = RoundedCornerShape(24.dp),
                    color = heroBgColor,
                    border = BorderStroke(1.dp, heroBorderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when (transaction.type) {
                            TransactionType.INCOME -> com.thecorporatedeveloper.moneymap.ui.components.TransactionHeroIncomeIllustration()
                            TransactionType.EXPENSE -> com.thecorporatedeveloper.moneymap.ui.components.TransactionHeroExpenseIllustration()
                            TransactionType.TRANSFER -> com.thecorporatedeveloper.moneymap.ui.components.TransactionHeroTransferIllustration()
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) typeAccentColor.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, typeAccentColor.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = typeBadgeLabel,
                                color = typeAccentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = signedAmountText,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = typeAccentColor,
                            modifier = Modifier.testTag("transaction_details_amount")
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val primarySubtitle = when {
                            transaction.merchantOrPayee.isNotBlank() && category != null &&
                                !transaction.merchantOrPayee.equals(category.name, ignoreCase = true) ->
                                "${transaction.merchantOrPayee} • ${category.name}"
                            category != null -> category.name
                            transaction.merchantOrPayee.isNotBlank() -> transaction.merchantOrPayee
                            else -> transaction.type.displayName
                        }
                        Text(
                            text = primarySubtitle,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RedesignPalette.secondaryInk(),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 2. Transaction Info Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_details_info_card"),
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
                                text = "Transaction Info",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedesignPalette.primaryInk()
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val hasPayment = transaction.paymentMethod.isNotBlank()
                        val hasRef = !transaction.referenceId.isNullOrBlank()
                        val hasNote = transaction.note.isNotBlank()
                        val hasCategory = transaction.type != TransactionType.TRANSFER && category != null
                        val hasToAccount = transaction.type == TransactionType.TRANSFER && toAccount != null

                        com.thecorporatedeveloper.moneymap.ui.components.RedesignedInfoRow(
                            label = if (transaction.type == TransactionType.TRANSFER) "From Account" else "Account",
                            value = account?.name ?: "Account",
                            leadingIcon = Icons.Default.AccountBalance,
                            leadingIconTint = RedesignPalette.accentBlue(),
                            showDivider = true
                        )
                        if (hasToAccount) {
                            com.thecorporatedeveloper.moneymap.ui.components.RedesignedInfoRow(
                                label = "To Account",
                                value = toAccount!!.name,
                                leadingIcon = Icons.Default.AccountBalance,
                                leadingIconTint = RedesignPalette.incomeText(),
                                showDivider = true
                            )
                        }
                        if (hasCategory) {
                            com.thecorporatedeveloper.moneymap.ui.components.RedesignedInfoRow(
                                label = "Category",
                                value = category!!.name,
                                leadingIcon = catIcon,
                                leadingIconTint = catColor,
                                showDivider = true
                            )
                        }
                        com.thecorporatedeveloper.moneymap.ui.components.RedesignedInfoRow(
                            label = "Date & Time",
                            value = dateStr,
                            showDivider = hasPayment || hasRef || hasNote
                        )
                        if (hasPayment) {
                            com.thecorporatedeveloper.moneymap.ui.components.RedesignedInfoRow(
                                label = "Payment Method",
                                value = transaction.paymentMethod,
                                showDivider = hasRef || hasNote
                            )
                        }
                        if (hasRef) {
                            com.thecorporatedeveloper.moneymap.ui.components.RedesignedInfoRow(
                                label = "Reference ID",
                                value = transaction.referenceId!!,
                                showDivider = hasNote
                            )
                        }
                        if (hasNote) {
                            com.thecorporatedeveloper.moneymap.ui.components.RedesignedInfoRow(
                                label = "Note",
                                value = transaction.note,
                                showDivider = false
                            )
                        }
                    }
                }
            }

            // 3. Receipts Section
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (receipts.isNotEmpty()) "transaction_receipts_card" else "empty_receipts_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    shadowElevation = if (isDark) 0.dp else 1.dp
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .let { if (receipts.isNotEmpty()) it.clickable { onViewAllReceipts() } else it }
                                .testTag("view_all_receipts_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (receipts.isNotEmpty()) "Receipts (${receipts.size})" else "Receipts",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = RedesignPalette.primaryInk()
                            )
                            if (receipts.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "View all receipts",
                                    tint = RedesignPalette.secondaryInk(),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (receipts.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(receipts, key = { _, r -> r.id }) { index, r ->
                                    val thumbFile = ReceiptStorageManager.getReceiptThumbnailFile(context, r)
                                    Box(
                                        modifier = Modifier
                                            .size(width = 86.dp, height = 94.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(1.dp, RedesignPalette.cardBorder(), RoundedCornerShape(14.dp))
                                            .clickable { onViewReceipt(r) }
                                            .testTag("detail_receipt_thumb_$index")
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context).data(thumbFile).crossfade(true).build(),
                                            contentDescription = "Receipt ${index + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )

                                        Box(
                                            modifier = Modifier
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.65f))
                                                .clickable { receiptToRemove = r }
                                                .align(Alignment.TopEnd)
                                                .testTag("detail_remove_receipt_$index"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }

                                // Add More tile
                                item {
                                    Surface(
                                        onClick = { showAddReceiptSheet = true },
                                        modifier = Modifier
                                            .size(width = 86.dp, height = 94.dp)
                                            .testTag("details_add_more_receipt_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = RedesignPalette.pastelBlueSurface().copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder())
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add More",
                                                tint = RedesignPalette.accentBlue(),
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Add More",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = RedesignPalette.accentBlue()
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                onClick = { showAddReceiptSheet = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("details_add_receipt_button"),
                                shape = RoundedCornerShape(14.dp),
                                color = RedesignPalette.pastelBlueSurface().copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder())
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = RedesignPalette.accentBlue(),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Add Receipt",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = RedesignPalette.accentBlue()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Bottom Action Buttons: Edit Transaction & Duplicate
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onEdit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("edit_transaction_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RedesignPalette.accentBlue())
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Edit Transaction", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                    }

                    OutlinedButton(
                        onClick = onDuplicate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("duplicate_transaction_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = RedesignPalette.cardSurface(),
                            contentColor = RedesignPalette.accentBlue()
                        ),
                        border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder())
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Duplicate", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete Transaction?", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently remove this record and update your account balance.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDelete()
                    },
                    modifier = Modifier.testTag("confirm_delete_transaction_button")
                ) {
                    Text("Delete", color = RedesignPalette.expenseText(), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (receiptToRemove != null) {
        RemoveReceiptDialog(
            onDismiss = { receiptToRemove = null },
            onConfirm = {
                val toDelete = receiptToRemove!!
                receiptToRemove = null
                onDeleteReceipt(toDelete)
            }
        )
    }

    if (showCameraPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showCameraPermissionRationale = false },
            title = { Text("Camera Permission Required", fontWeight = FontWeight.Bold) },
            text = { Text("MoneyMap needs camera access to capture receipt photos.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCameraPermissionRationale = false
                        cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                    }
                ) {
                    Text("Grant Permission", fontWeight = FontWeight.Bold, color = RedesignPalette.accentBlue())
                }
            },
            dismissButton = {
                TextButton(onClick = { showCameraPermissionRationale = false }) {
                    Text("Cancel", color = RedesignPalette.secondaryInk())
                }
            }
        )
    }

    if (showAddReceiptSheet) {
        AddReceiptBottomSheet(
            onDismiss = {
                showAddReceiptSheet = false
                receiptToReplace = null
            },
            onTakePhoto = { launchCameraCapture() },
            onChooseGallery = { launchGalleryPick() }
        )
    }
}
