package com.thecorporatedeveloper.moneymap

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thecorporatedeveloper.moneymap.ui.components.parseColorHex
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.thecorporatedeveloper.moneymap.core.model.AccountType
import com.thecorporatedeveloper.moneymap.core.model.TransactionType
import com.thecorporatedeveloper.moneymap.data.database.MoneyMapDatabase
import com.thecorporatedeveloper.moneymap.data.entity.AccountEntity
import com.thecorporatedeveloper.moneymap.data.entity.BudgetEntity
import com.thecorporatedeveloper.moneymap.data.entity.CategoryEntity
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import com.thecorporatedeveloper.moneymap.data.preferences.AppPreferences
import com.thecorporatedeveloper.moneymap.data.preferences.UserPreferences
import com.thecorporatedeveloper.moneymap.data.repository.MoneyMapRepository
import com.thecorporatedeveloper.moneymap.importer.ExtractedTransaction
import com.thecorporatedeveloper.moneymap.importer.PdfStatementParser
import com.thecorporatedeveloper.moneymap.importer.SmartEntryParser
import com.thecorporatedeveloper.moneymap.security.PinSecurityManager
import com.thecorporatedeveloper.moneymap.receipt.ReceiptStorageManager
import com.thecorporatedeveloper.moneymap.data.entity.ReceiptEntity
import android.widget.Toast
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thecorporatedeveloper.moneymap.ui.screens.*
import com.thecorporatedeveloper.moneymap.ui.theme.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var repository: MoneyMapRepository
    private lateinit var appPreferences: AppPreferences
    private lateinit var pinSecurityManager: PinSecurityManager

    private val widgetRouteState = mutableStateOf<String?>(null)
    private val widgetTypeExtraState = mutableStateOf<String?>(null)
    private val widgetTxIdExtraState = mutableStateOf<Long?>(null)
    private val sharedImageUriState = mutableStateOf<Uri?>(null)

    private val isAppLockedState = mutableStateOf(false)
    private var lastBackgroundTimeMillis: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = MoneyMapDatabase.getDatabase(this)
        repository = MoneyMapRepository(db, this)
        appPreferences = AppPreferences(this)
        pinSecurityManager = PinSecurityManager(this)

        extractImageUri(intent)
        extractWidgetExtras(intent)

        lifecycleScope.launch {
            if (pinSecurityManager.isPinSet()) {
                val prefs = appPreferences.userPreferencesFlow.first()
                if (prefs.appLockEnabled) {
                    isAppLockedState.value = true
                }
            }
        }

        setContent {
            val userPrefs by appPreferences.userPreferencesFlow.collectAsState(initial = UserPreferences())
            val isLocked by remember { isAppLockedState }

            // Apply FLAG_SECURE if screenshot blocking or app lock is active
            LaunchedEffect(userPrefs.blockScreenshots, isLocked, userPrefs.appLockEnabled) {
                if (userPrefs.blockScreenshots || (userPrefs.appLockEnabled && isLocked)) {
                    window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(userPrefs.currency) {
                com.thecorporatedeveloper.moneymap.core.model.CurrencyFormatter.setActiveCurrency(userPrefs.currency)
            }

            val isDark = when (userPrefs.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            val accentColor = remember(userPrefs.accentColorHex) {
                parseColorHex(userPrefs.accentColorHex, MoneyMapBlue)
            }

            val currentWidgetRoute by remember { widgetRouteState }
            val currentWidgetType by remember { widgetTypeExtraState }
            val currentWidgetTxId by remember { widgetTxIdExtraState }
            val currentSharedImageUri by remember { sharedImageUriState }

            MoneyMapTheme(darkTheme = isDark, accentColor = accentColor) {
                if (userPrefs.appLockEnabled && isLocked) {
                    AppUnlockScreen(
                        biometricsEnabled = userPrefs.biometricsEnabled,
                        deviceCredentialEnabled = userPrefs.deviceCredentialEnabled,
                        onVerifyPin = { pin -> pinSecurityManager.verifyPin(pin) },
                        onUnlockSuccess = { isAppLockedState.value = false }
                    )
                } else {
                    MoneyMapApp(
                        repository = repository,
                        appPreferences = appPreferences,
                        userPreferences = userPrefs,
                        pinSecurityManager = pinSecurityManager,
                        incomingImageUri = currentSharedImageUri,
                        onClearSharedImageUri = { sharedImageUriState.value = null },
                        widgetRoute = currentWidgetRoute,
                        widgetType = currentWidgetType,
                        widgetTxId = currentWidgetTxId,
                        onClearWidgetRoute = {
                            widgetRouteState.value = null
                            widgetTypeExtraState.value = null
                            widgetTxIdExtraState.value = null
                        }
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        lastBackgroundTimeMillis = android.os.SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        if (lastBackgroundTimeMillis > 0L) {
            val elapsed = android.os.SystemClock.elapsedRealtime() - lastBackgroundTimeMillis
            lifecycleScope.launch {
                val prefs = appPreferences.userPreferencesFlow.first()
                if (prefs.appLockEnabled && pinSecurityManager.isPinSet()) {
                    val timeoutMillis = prefs.autoLockMinutes * 60 * 1000L
                    if (prefs.autoLockMinutes == 0 || elapsed >= timeoutMillis) {
                        isAppLockedState.value = true
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractImageUri(intent)
        extractWidgetExtras(intent)
    }

    private fun extractWidgetExtras(intent: Intent?) {
        val route = intent?.getStringExtra("route")
        if (!route.isNullOrBlank()) {
            widgetRouteState.value = route
        }
        val typeExtra = intent?.getStringExtra("type")
        if (!typeExtra.isNullOrBlank()) {
            widgetTypeExtraState.value = typeExtra
        }
        if (intent?.hasExtra("txId") == true) {
            val id = intent.getLongExtra("txId", -1L)
            if (id != -1L) {
                widgetTxIdExtraState.value = id
            }
        }
    }

    private fun extractImageUri(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val type = intent.type

        val isSendAction = action == Intent.ACTION_SEND || action == Intent.ACTION_SEND_MULTIPLE
        val isImageType = type == null || type.startsWith("image/") || type == "*/*"

        if (!isSendAction || !isImageType) return

        var extractedUri: Uri? = null

        // 1. Try EXTRA_STREAM parcelable single
        try {
            extractedUri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        } catch (e: Exception) {
            // Ignore
        }

        // 2. Try EXTRA_STREAM parcelable list (ACTION_SEND_MULTIPLE)
        if (extractedUri == null) {
            try {
                val list = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                extractedUri = list?.firstOrNull()
            } catch (e: Exception) {
                // Ignore
            }
        }

        // 3. Try ClipData
        if (extractedUri == null && intent.clipData != null) {
            val clipData = intent.clipData
            if (clipData != null && clipData.itemCount > 0) {
                for (i in 0 until clipData.itemCount) {
                    val uri = clipData.getItemAt(i).uri
                    if (uri != null) {
                        extractedUri = uri
                        break
                    }
                }
            }
        }

        // 4. Try intent.data
        if (extractedUri == null) {
            extractedUri = intent.data
        }

        if (extractedUri != null) {
            val safeUri = copySharedUriToCache(extractedUri) ?: extractedUri
            sharedImageUriState.value = safeUri

            // Clear intent action to prevent re-triggering on activity recreation/rotation
            intent.action = null
            intent.removeExtra(Intent.EXTRA_STREAM)
            intent.clipData = null
        }
    }

    private fun copySharedUriToCache(sourceUri: Uri): Uri? {
        return try {
            if (sourceUri.scheme == "file") return sourceUri

            val contentResolver = applicationContext.contentResolver
            val mimeType = contentResolver.getType(sourceUri) ?: ""
            val ext = if (mimeType.contains("png")) "png" else "jpg"
            val cacheFile = java.io.File(cacheDir, "shared_import_${System.currentTimeMillis()}.$ext")

            contentResolver.openInputStream(sourceUri)?.use { input ->
                java.io.FileOutputStream(cacheFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (cacheFile.exists() && cacheFile.length() > 0) {
                Uri.fromFile(cacheFile)
            } else null
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error copying shared URI", e)
            sourceUri
        }
    }
}

sealed class Screen(val route: String, val title: String = "", val icon: ImageVector? = null) {
    object Splash : Screen("splash")
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Accounts : Screen("accounts", "Accounts", Icons.Default.AccountBalance)
    object Add : Screen("add", "Add", Icons.Default.Add)
    object History : Screen("history", "History", Icons.Default.History)
    object Reports : Screen("reports", "Reports", Icons.Default.BarChart)

    object AccountDetails : Screen("account_details/{accountId}") {
        fun createRoute(id: Long) = "account_details/$id"
    }
    object AddAccount : Screen("add_account?savings={savings}") {
        fun createRoute(preselectSavings: Boolean = false) = "add_account?savings=$preselectSavings"
    }
    object EditAccount : Screen("edit_account/{accountId}") {
        fun createRoute(id: Long) = "edit_account/$id"
    }

    object AddTransaction : Screen("add_transaction?type={type}&accountId={accountId}&duplicateTxId={duplicateTxId}") {
        fun createRoute(
            type: String? = null,
            accountId: Long? = null,
            duplicateTxId: Long? = null
        ): String {
            val params = buildList {
                if (!type.isNullOrBlank()) add("type=$type")
                if (accountId != null && accountId > 0L) add("accountId=$accountId")
                if (duplicateTxId != null && duplicateTxId > 0L) add("duplicateTxId=$duplicateTxId")
            }
            return if (params.isEmpty()) "add_transaction" else "add_transaction?${params.joinToString("&")}"
        }
    }
    object EditTransaction : Screen("edit_transaction/{txId}") {
        fun createRoute(id: Long) = "edit_transaction/$id"
    }
    object TransactionDetails : Screen("transaction_details/{txId}") {
        fun createRoute(id: Long) = "transaction_details/$id"
    }
    object MultipleReceipts : Screen("multiple_receipts/{txId}") {
        fun createRoute(txId: Long) = "multiple_receipts/$txId"
    }
    object ReceiptViewer : Screen("receipt_viewer/{txId}?receiptId={receiptId}") {
        fun createRoute(txId: Long, receiptId: Long? = null) =
            if (receiptId != null) "receipt_viewer/$txId?receiptId=$receiptId" else "receipt_viewer/$txId"
    }

    object Favorites : Screen("favorites", "Favorites", Icons.Default.Star)
    object CategoryTransactions : Screen("category_transactions/{categoryId}?start={start}&end={end}&periodLabel={periodLabel}") {
        fun createRoute(categoryId: Long, start: Long, end: Long, periodLabel: String) =
            "category_transactions/$categoryId?start=$start&end=$end&periodLabel=${Uri.encode(periodLabel)}"
    }
    object Categories : Screen("categories")
    object Calendar : Screen("calendar")
    object Budgets : Screen("budgets")
    object SmartEntry : Screen("smart_entry")
    object OcrReview : Screen("ocr_review")
    object PdfImport : Screen("pdf_import")
    object Settings : Screen("settings")
    object CurrencySelection : Screen("currency_selection")
    object Backup : Screen("backup")
    object Privacy : Screen("privacy")
    object PinSetup : Screen("pin_setup")
    object ChangePin : Screen("change_pin")
}

@Composable
fun MoneyMapApp(
    repository: MoneyMapRepository,
    appPreferences: AppPreferences,
    userPreferences: UserPreferences,
    pinSecurityManager: PinSecurityManager,
    incomingImageUri: Uri?,
    onClearSharedImageUri: () -> Unit = {},
    widgetRoute: String?,
    widgetType: String? = null,
    widgetTxId: Long? = null,
    onClearWidgetRoute: () -> Unit
) {
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    val accounts by repository.allAccounts.collectAsState(initial = emptyList())
    val categories by repository.allCategories.collectAsState(initial = emptyList())
    val transactions by repository.allTransactions.collectAsState(initial = emptyList())
    val favoriteTransactions by repository.favoriteTransactions.collectAsState(initial = emptyList())
    val budgets by repository.allBudgets.collectAsState(initial = emptyList())

    var isDataLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                repository.cleanUnusedPredefinedCategories()
                repository.ensureDefaultOtherCategories()
                repository.allAccounts.first()
            } catch (e: Exception) {}
        }
        isDataLoaded = true
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pendingParsedTransaction by remember { mutableStateOf<ExtractedTransaction?>(null) }
    var historyInitialAccountFilterId by remember { mutableStateOf<Long?>(null) }

    // Handle initial incoming shared image or widget deep link
    LaunchedEffect(incomingImageUri) {
        if (incomingImageUri != null) {
            pendingParsedTransaction = null
            selectedImageUri = incomingImageUri
            navController.navigate(Screen.OcrReview.route) {
                popUpTo(Screen.Home.route) { saveState = true }
            }
        }
    }

    LaunchedEffect(widgetRoute, widgetType, widgetTxId) {
        if (!widgetRoute.isNullOrBlank()) {
            when (widgetRoute) {
                "home" -> navController.navigate(Screen.Home.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                }
                "add_transaction", "add" -> {
                    val targetRoute = if (!widgetType.isNullOrBlank()) {
                        Screen.AddTransaction.createRoute(widgetType)
                    } else {
                        Screen.AddTransaction.createRoute()
                    }
                    navController.navigate(targetRoute)
                }
                "transaction_details" -> {
                    if (widgetTxId != null && widgetTxId != -1L) {
                        navController.navigate(Screen.TransactionDetails.createRoute(widgetTxId))
                    } else {
                        navController.navigate(Screen.History.route)
                    }
                }
                "history" -> navController.navigate(Screen.History.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                }
                "reports" -> navController.navigate(Screen.Reports.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                }
                "settings" -> navController.navigate(Screen.Settings.route)
                "smart_entry" -> navController.navigate(Screen.SmartEntry.route)
            }
            onClearWidgetRoute()
        }
    }

    val bottomNavRoutes = listOf(
        Screen.Home,
        Screen.Accounts,
        Screen.Add,
        Screen.History,
        Screen.Reports
    )

    val showBottomBar = currentRoute != null &&
        currentRoute != Screen.Splash.route &&
        currentRoute in bottomNavRoutes.map { it.route }

    val usesOwnSystemInsets = currentRoute == Screen.Splash.route ||
        currentRoute?.startsWith("add_transaction") == true ||
        currentRoute?.startsWith("edit_transaction") == true ||
        currentRoute == Screen.OcrReview.route

    Scaffold(
        contentWindowInsets = if (usesOwnSystemInsets) {
            WindowInsets(0, 0, 0, 0)
        } else {
            ScaffoldDefaults.contentWindowInsets
        },
        bottomBar = {
            if (showBottomBar) {
                MoneyMapBottomBar(
                    currentRoute = currentRoute ?: Screen.Home.route,
                    onNavigate = { screen ->
                        if (screen == Screen.Add) {
                            navController.navigate(Screen.AddTransaction.route)
                        } else {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Splash Screen
            composable(Screen.Splash.route) {
                SplashScreen(
                    isDataLoaded = isDataLoaded,
                    onTimeout = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            // Home / Dashboard
            composable(Screen.Home.route) {
                DashboardScreen(
                    accounts = accounts,
                    categories = categories,
                    transactions = transactions,
                    budgets = budgets,
                    userName = userPreferences.userName,
                    hideAmounts = userPreferences.hideAmounts,
                    isDataLoaded = isDataLoaded,
                    onToggleHideAmounts = {
                        coroutineScope.launch {
                            appPreferences.setHideAmounts(!userPreferences.hideAmounts)
                        }
                    },
                    onNavigateToAddTransaction = { navController.navigate(Screen.AddTransaction.createRoute()) },
                    onNavigateToAddIncome = { navController.navigate(Screen.AddTransaction.createRoute("INCOME")) },
                    onNavigateToAddExpense = { navController.navigate(Screen.AddTransaction.createRoute("EXPENSE")) },
                    onNavigateToTransfer = { navController.navigate(Screen.AddTransaction.createRoute("TRANSFER")) },
                    onNavigateToAddAccount = { navController.navigate(Screen.AddAccount.createRoute(false)) },
                    onNavigateToHistory = {
                        navController.navigate(Screen.History.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToTransactionDetails = { id ->
                        navController.navigate(Screen.TransactionDetails.createRoute(id))
                    },
                    onNavigateToBudgets = { navController.navigate(Screen.Budgets.route) },
                    onNavigateToSmartEntry = { navController.navigate(Screen.SmartEntry.route) },
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                    onNavigateToBackup = { navController.navigate(Screen.Backup.route) },
                    onNavigateToPrivacy = { navController.navigate(Screen.Privacy.route) },
                    onNavigateToEditTransaction = { id -> navController.navigate(Screen.EditTransaction.createRoute(id)) },
                    onDeleteTransaction = { tx -> coroutineScope.launch { repository.deleteTransaction(tx) } }
                )
            }

            // Accounts Overview
            composable(Screen.Accounts.route) {
                AccountsOverviewScreen(
                    accounts = accounts,
                    transactions = transactions,
                    hideAmounts = userPreferences.hideAmounts,
                    isDataLoaded = isDataLoaded,
                    onNavigateToAddAccount = { navController.navigate(Screen.AddAccount.createRoute(false)) },
                    onNavigateToAddSavingsAccount = { navController.navigate(Screen.AddAccount.createRoute(true)) },
                    onNavigateToAccountDetails = { id ->
                        navController.navigate(Screen.AccountDetails.createRoute(id))
                    },
                    onNavigateToBudgets = { navController.navigate(Screen.Budgets.route) }
                )
            }

            // Account Details
            composable(
                route = Screen.AccountDetails.route,
                arguments = listOf(navArgument("accountId") { type = NavType.LongType })
            ) { backStackEntry ->
                val accId = backStackEntry.arguments?.getLong("accountId") ?: 0L
                val account = accounts.find { it.id == accId }
                if (account != null) {
                    AccountDetailsScreen(
                        account = account,
                        transactions = transactions,
                        categories = categories,
                        hideAmounts = userPreferences.hideAmounts,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Screen.EditAccount.createRoute(accId)) },
                        onToggleHideAmounts = {
                            coroutineScope.launch { appPreferences.setHideAmounts(!userPreferences.hideAmounts) }
                        },
                        onNavigateToAddMoney = {
                            navController.navigate(Screen.AddTransaction.createRoute(type = "INCOME", accountId = accId))
                        },
                        onNavigateToTransfer = {
                            navController.navigate(Screen.AddTransaction.createRoute(type = "TRANSFER", accountId = accId))
                        },
                        onNavigateToAddExpense = {
                            navController.navigate(Screen.AddTransaction.createRoute(type = "EXPENSE", accountId = accId))
                        },
                        onNavigateToStatement = { navController.navigate(Screen.PdfImport.route) },
                        onNavigateToSeeAllTransactions = {
                            historyInitialAccountFilterId = accId
                            navController.navigate(Screen.History.route)
                        },
                        onDeleteAccount = { toDelete ->
                            coroutineScope.launch {
                                repository.deleteAccount(toDelete)
                                navController.popBackStack()
                            }
                        },
                        onNavigateToTransactionDetails = { txId ->
                            navController.navigate(Screen.TransactionDetails.createRoute(txId))
                        },
                        onNavigateToEditTransaction = { id -> navController.navigate(Screen.EditTransaction.createRoute(id)) },
                        onDeleteTransaction = { tx -> coroutineScope.launch { repository.deleteTransaction(tx) } }
                    )
                }
            }

            // Add Account
            composable(
                route = Screen.AddAccount.route,
                arguments = listOf(navArgument("savings") { type = NavType.BoolType; defaultValue = false })
            ) { backStackEntry ->
                val preselectSavings = backStackEntry.arguments?.getBoolean("savings") ?: false
                AddEditAccountScreen(
                    initialAccount = null,
                    preselectSavings = preselectSavings,
                    onSave = { newAccount ->
                        coroutineScope.launch {
                            repository.insertAccount(newAccount)
                            navController.popBackStack()
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // Edit Account
            composable(
                route = Screen.EditAccount.route,
                arguments = listOf(navArgument("accountId") { type = NavType.LongType })
            ) { backStackEntry ->
                val accId = backStackEntry.arguments?.getLong("accountId") ?: 0L
                val account = accounts.find { it.id == accId }
                AddEditAccountScreen(
                    initialAccount = account,
                    onSave = { updated ->
                        coroutineScope.launch {
                            repository.updateAccount(updated)
                            navController.popBackStack()
                        }
                    },
                    onDelete = { toDelete ->
                        coroutineScope.launch {
                            repository.deleteAccount(toDelete)
                            navController.navigate(Screen.Accounts.route) {
                                popUpTo(Screen.Accounts.route) { inclusive = true }
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // Add Transaction
            composable(
                route = Screen.AddTransaction.route,
                arguments = listOf(
                    navArgument("type") { nullable = true; defaultValue = null },
                    navArgument("accountId") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("duplicateTxId") { type = NavType.LongType; defaultValue = -1L }
                )
            ) { backStackEntry ->
                val typeParam = backStackEntry.arguments?.getString("type")
                val accountIdParam = backStackEntry.arguments?.getLong("accountId")?.takeIf { it > 0L }
                val duplicateTxIdParam = backStackEntry.arguments?.getLong("duplicateTxId")?.takeIf { it > 0L }
                val duplicateSourceTx = duplicateTxIdParam?.let { id -> transactions.find { it.id == id } }
                val preselectedType = when (typeParam?.uppercase()) {
                    "INCOME" -> TransactionType.INCOME
                    "TRANSFER" -> TransactionType.TRANSFER
                    "EXPENSE" -> TransactionType.EXPENSE
                    else -> null
                }
                AddEditTransactionScreen(
                    initialTransaction = null,
                    preselectedType = preselectedType,
                    preselectedAccountId = accountIdParam,
                    duplicateSourceTransaction = duplicateSourceTx,
                    accounts = accounts,
                    categories = categories,
                    defaultAccountId = userPreferences.defaultAccountId,
                    quickAmounts = userPreferences.quickAmountsList,
                    onSetDefaultAccount = { accId ->
                        coroutineScope.launch { appPreferences.setDefaultAccountId(accId) }
                    },
                    onUpdateQuickAmounts = { list ->
                        coroutineScope.launch { appPreferences.setQuickAmounts(list) }
                    },
                    onSave = { newTx ->
                        try {
                            val resolvedTx = if (newTx.type != TransactionType.TRANSFER && newTx.categoryId == null) {
                                val otherCat = repository.getOrCreateOtherCategory(newTx.type)
                                newTx.copy(categoryId = otherCat?.id)
                            } else newTx
                            repository.insertTransaction(resolvedTx)
                            true
                        } catch (e: Exception) {
                            false
                        }
                    },
                    onSaveWithReceipts = { newTx, tempReceipts ->
                        try {
                            val resolvedTx = if (newTx.type != TransactionType.TRANSFER && newTx.categoryId == null) {
                                val otherCat = repository.getOrCreateOtherCategory(newTx.type)
                                newTx.copy(categoryId = otherCat?.id)
                            } else newTx
                            repository.insertTransactionWithReceipts(resolvedTx, tempReceipts)
                            true
                        } catch (e: Exception) {
                            false
                        }
                    },
                    onNavigateToAddAccount = { navController.navigate(Screen.AddAccount.createRoute(false)) },
                    onNavigateToCategories = { navController.navigate(Screen.Categories.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // Edit Transaction
            composable(
                route = Screen.EditTransaction.route,
                arguments = listOf(navArgument("txId") { type = NavType.LongType })
            ) { backStackEntry ->
                val txId = backStackEntry.arguments?.getLong("txId") ?: 0L
                val tx = transactions.find { it.id == txId }
                val existingReceipts by repository.getReceiptsForTransaction(txId).collectAsStateWithLifecycle(initialValue = emptyList())
                AddEditTransactionScreen(
                    initialTransaction = tx,
                    accounts = accounts,
                    categories = categories,
                    existingReceipts = existingReceipts,
                    defaultAccountId = userPreferences.defaultAccountId,
                    quickAmounts = userPreferences.quickAmountsList,
                    onSetDefaultAccount = { accId ->
                        coroutineScope.launch { appPreferences.setDefaultAccountId(accId) }
                    },
                    onUpdateQuickAmounts = { list ->
                        coroutineScope.launch { appPreferences.setQuickAmounts(list) }
                    },
                    onSave = { updated ->
                        try {
                            repository.updateTransaction(updated)
                            true
                        } catch (e: Exception) {
                            false
                        }
                    },
                    onSaveWithReceipts = { updated, tempReceipts ->
                        try {
                            repository.updateTransaction(updated)
                            for (f in tempReceipts) {
                                repository.attachReceiptToTransaction(updated.id, f)
                            }
                            true
                        } catch (e: Exception) {
                            false
                        }
                    },
                    onNavigateToAddAccount = { navController.navigate(Screen.AddAccount.createRoute(false)) },
                    onNavigateToCategories = { navController.navigate(Screen.Categories.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // History
            composable(Screen.History.route) {
                TransactionHistoryScreen(
                    transactions = transactions,
                    categories = categories,
                    accounts = accounts,
                    hideAmounts = userPreferences.hideAmounts,
                    isDataLoaded = isDataLoaded,
                    initialAccountFilterId = historyInitialAccountFilterId,
                    onNavigateToDetails = { id ->
                        navController.navigate(Screen.TransactionDetails.createRoute(id))
                    },
                    onNavigateToAdd = { navController.navigate(Screen.AddTransaction.createRoute()) },
                    onNavigateToFavorites = { navController.navigate(Screen.Favorites.route) },
                    onToggleFavorite = { tx ->
                        coroutineScope.launch { repository.toggleFavorite(tx) }
                    },
                    onNavigateToEdit = { id -> navController.navigate(Screen.EditTransaction.createRoute(id)) },
                    onDeleteTransaction = { tx -> coroutineScope.launch { repository.deleteTransaction(tx) } },
                    onNavigateToSmartEntry = { navController.navigate(Screen.SmartEntry.route) }
                )
            }

            // Favorites
            composable(Screen.Favorites.route) {
                FavoritesScreen(
                    favoriteTransactions = favoriteTransactions,
                    categories = categories,
                    accounts = accounts,
                    hideAmounts = userPreferences.hideAmounts,
                    onToggleFavorite = { tx ->
                        coroutineScope.launch { repository.toggleFavorite(tx) }
                    },
                    onNavigateToDetails = { id ->
                        navController.navigate(Screen.TransactionDetails.createRoute(id))
                    },
                    onNavigateToHistory = {
                        navController.navigate(Screen.History.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        }
                    },
                    onBack = { navController.popBackStack() },
                    onNavigateToEdit = { id -> navController.navigate(Screen.EditTransaction.createRoute(id)) },
                    onDeleteTransaction = { tx -> coroutineScope.launch { repository.deleteTransaction(tx) } }
                )
            }

            // Transaction Details
            composable(
                route = Screen.TransactionDetails.route,
                arguments = listOf(navArgument("txId") { type = NavType.LongType })
            ) { backStackEntry ->
                val txId = backStackEntry.arguments?.getLong("txId") ?: 0L
                val tx = transactions.find { it.id == txId }
                val txReceipts by repository.getReceiptsForTransaction(txId).collectAsStateWithLifecycle(initialValue = emptyList())
                if (tx != null) {
                    val cat = categories.find { it.id == tx.categoryId }
                    val acc = accounts.find { it.id == tx.accountId }
                    val toAcc = tx.toAccountId?.let { targetId -> accounts.find { it.id == targetId } }

                    TransactionDetailsScreen(
                        transaction = tx,
                        category = cat,
                        account = acc,
                        toAccount = toAcc,
                        receipts = txReceipts,
                        hideAmounts = userPreferences.hideAmounts,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Screen.EditTransaction.createRoute(txId)) },
                        onDuplicate = {
                            navController.navigate(Screen.AddTransaction.createRoute(duplicateTxId = txId))
                        },
                        onDelete = {
                            coroutineScope.launch {
                                repository.deleteTransaction(tx)
                                navController.popBackStack()
                            }
                        },
                        onToggleFavorite = {
                            coroutineScope.launch {
                                repository.toggleFavorite(tx)
                            }
                        },
                        onViewReceipt = { receipt ->
                            navController.navigate(Screen.ReceiptViewer.createRoute(txId, receipt.id))
                        },
                        onViewAllReceipts = {
                            navController.navigate(Screen.MultipleReceipts.createRoute(txId))
                        },
                        onAddReceiptFile = { file ->
                            coroutineScope.launch {
                                repository.attachReceiptToTransaction(txId, file)
                            }
                        },
                        onDeleteReceipt = { receipt ->
                            coroutineScope.launch {
                                repository.deleteReceipt(receipt)
                            }
                        },
                        onShareReceipt = { receipt ->
                            try {
                                val shareUri = ReceiptStorageManager.getShareableUri(context, receipt)
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/jpeg"
                                    putExtra(Intent.EXTRA_STREAM, shareUri)
                                    clipData = android.content.ClipData.newRawUri("Receipt", shareUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                val chooser = Intent.createChooser(shareIntent, "Share Receipt").apply {
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(chooser)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Could not share receipt: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDownloadReceipt = { receipt ->
                            coroutineScope.launch {
                                val res = ReceiptStorageManager.downloadReceiptToPublicStorage(context, receipt)
                                if (res.isSuccess) {
                                    Toast.makeText(context, res.getOrNull() ?: "Receipt saved to Pictures", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Failed to download receipt", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onReplaceReceipt = { receipt, newFile ->
                            coroutineScope.launch {
                                repository.replaceReceiptImage(receipt, newFile)
                            }
                        }
                    )
                }
            }

            // Multiple Receipts Screen (Screen 9)
            composable(
                route = Screen.MultipleReceipts.route,
                arguments = listOf(navArgument("txId") { type = NavType.LongType })
            ) { backStackEntry ->
                val txId = backStackEntry.arguments?.getLong("txId") ?: 0L
                val txReceipts by repository.getReceiptsForTransaction(txId).collectAsStateWithLifecycle(initialValue = emptyList())
                MultipleReceiptsScreen(
                    receipts = txReceipts,
                    onBack = { navController.popBackStack() },
                    onAddMore = {
                        navController.navigate(Screen.TransactionDetails.createRoute(txId))
                    },
                    onSelectReceipt = { r ->
                        navController.navigate(Screen.ReceiptViewer.createRoute(txId, r.id))
                    },
                    onDeleteReceipt = { r ->
                        coroutineScope.launch { repository.deleteReceipt(r) }
                    }
                )
            }

            // Receipt Viewer Screen (Screen 8)
            composable(
                route = Screen.ReceiptViewer.route,
                arguments = listOf(
                    navArgument("txId") { type = NavType.LongType },
                    navArgument("receiptId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { backStackEntry ->
                val txId = backStackEntry.arguments?.getLong("txId") ?: 0L
                val receiptId = backStackEntry.arguments?.getLong("receiptId")?.takeIf { it != -1L }
                val txReceipts by repository.getReceiptsForTransaction(txId).collectAsStateWithLifecycle(initialValue = emptyList())

                ReceiptViewerScreen(
                    receipts = txReceipts,
                    initialReceiptId = receiptId,
                    onBack = { navController.popBackStack() },
                    onDeleteReceipt = { r ->
                        coroutineScope.launch { repository.deleteReceipt(r) }
                    },
                    onShareReceipt = { receipt ->
                        try {
                            val shareUri = ReceiptStorageManager.getShareableUri(context, receipt)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/jpeg"
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                clipData = android.content.ClipData.newRawUri("Receipt", shareUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            val chooser = Intent.createChooser(shareIntent, "Share Receipt").apply {
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(chooser)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Could not share receipt: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDownloadReceipt = { receipt ->
                        coroutineScope.launch {
                            val res = ReceiptStorageManager.downloadReceiptToPublicStorage(context, receipt)
                            if (res.isSuccess) {
                                Toast.makeText(context, res.getOrNull() ?: "Saved to Pictures", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Failed to download receipt", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }

            // Reports
            composable(Screen.Reports.route) {
                ReportsScreen(
                    transactions = transactions,
                    categories = categories,
                    hideAmounts = userPreferences.hideAmounts,
                    firstDayOfWeek = userPreferences.firstDayOfWeek,
                    onNavigateToCategoryBreakdown = { navController.navigate(Screen.Categories.route) },
                    onNavigateToCalendar = { navController.navigate(Screen.Calendar.route) },
                    onNavigateToCategoryTransactions = { catId, start, end, label ->
                        navController.navigate(Screen.CategoryTransactions.createRoute(catId, start, end, label))
                    }
                )
            }

            // Category Transactions (Filtered by Report Date Bounds)
            composable(
                route = Screen.CategoryTransactions.route,
                arguments = listOf(
                    navArgument("categoryId") { type = NavType.LongType },
                    navArgument("start") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("end") { type = NavType.LongType; defaultValue = Long.MAX_VALUE },
                    navArgument("periodLabel") { type = NavType.StringType; defaultValue = "All Time" }
                )
            ) { backStackEntry ->
                val catId = backStackEntry.arguments?.getLong("categoryId") ?: 0L
                val start = backStackEntry.arguments?.getLong("start") ?: 0L
                val end = backStackEntry.arguments?.getLong("end") ?: Long.MAX_VALUE
                val rawLabel = backStackEntry.arguments?.getString("periodLabel") ?: "All Time"
                val periodLabel = Uri.decode(rawLabel)

                val cat = categories.find { it.id == catId }
                val catName = cat?.name ?: "Category"

                CategoryTransactionsScreen(
                    categoryId = catId,
                    categoryName = catName,
                    periodLabel = periodLabel,
                    startEpochMillis = start,
                    endEpochMillis = end,
                    transactions = transactions,
                    categories = categories,
                    accounts = accounts,
                    budgets = budgets,
                    hideAmounts = userPreferences.hideAmounts,
                    onBack = { navController.popBackStack() },
                    onNavigateToDetails = { id ->
                        navController.navigate(Screen.TransactionDetails.createRoute(id))
                    },
                    onNavigateToEditTransaction = { id -> navController.navigate(Screen.EditTransaction.createRoute(id)) },
                    onDeleteTransaction = { tx -> coroutineScope.launch { repository.deleteTransaction(tx) } }
                )
            }

            // Calendar
            composable(Screen.Calendar.route) {
                CalendarScreen(
                    transactions = transactions,
                    categories = categories,
                    accounts = accounts,
                    hideAmounts = userPreferences.hideAmounts,
                    onBack = { navController.popBackStack() },
                    onNavigateToTransactionDetails = { id ->
                        navController.navigate(Screen.TransactionDetails.createRoute(id))
                    }
                )
            }

            // Budgets
            composable(Screen.Budgets.route) {
                BudgetsScreen(
                    budgets = budgets,
                    accounts = accounts,
                    categories = categories,
                    transactions = transactions,
                    hideAmounts = userPreferences.hideAmounts,
                    onSaveBudget = { newBudget ->
                        coroutineScope.launch {
                            repository.insertBudget(newBudget)
                        }
                    },
                    onUpdateBudget = { updatedBudget ->
                        coroutineScope.launch {
                            repository.updateBudget(updatedBudget)
                        }
                    },
                    onDeleteBudget = { budgetToDelete ->
                        coroutineScope.launch {
                            repository.deleteBudget(budgetToDelete)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // Categories
            composable(Screen.Categories.route) {
                CategoryManagementScreen(
                    categories = categories,
                    transactions = transactions,
                    onBack = { navController.popBackStack() },
                    onAddCategory = { newCat ->
                        coroutineScope.launch {
                            repository.insertCategory(newCat)
                        }
                    },
                    onUpdateCategory = { updatedCat ->
                        coroutineScope.launch {
                            repository.updateCategory(updatedCat)
                        }
                    },
                    onDeleteCategory = { catToDelete, reassignToId ->
                        coroutineScope.launch {
                            repository.deleteCategory(catToDelete, reassignToId)
                        }
                    },
                    onArchiveCategory = { catId ->
                        coroutineScope.launch {
                            repository.archiveCategory(catId)
                        }
                    },
                    onToggleFavoriteCategory = { cat ->
                        coroutineScope.launch {
                            repository.toggleCategoryFavorite(cat)
                        }
                    },
                    onMakeAllCategoriesFavorite = {
                        coroutineScope.launch {
                            repository.setAllCategoriesFavorite(true)
                        }
                    },
                    onRemoveAllCategoriesFromFavorites = {
                        coroutineScope.launch {
                            repository.setAllCategoriesFavorite(false)
                        }
                    }
                )
            }

            // Smart Entry Menu
            composable(Screen.SmartEntry.route) {
                SmartEntryMenuScreen(
                    accounts = accounts,
                    categories = categories,
                    onBack = { navController.popBackStack() },
                    onNavigateToManualAdd = { navController.navigate(Screen.AddTransaction.createRoute()) },
                    onImageSelectedForOcr = { uri ->
                        pendingParsedTransaction = null
                        selectedImageUri = uri
                        navController.navigate(Screen.OcrReview.route)
                    },
                    onPdfSelectedForImport = { uri ->
                        selectedPdfUri = uri
                        navController.navigate(Screen.PdfImport.route)
                    },
                    onTextParsedForOcr = { parsed ->
                        selectedImageUri = null
                        pendingParsedTransaction = parsed
                        navController.navigate(Screen.OcrReview.route)
                    }
                )
            }

            // OCR Review
            composable(Screen.OcrReview.route) {
                OcrReviewScreen(
                    initialExtracted = pendingParsedTransaction,
                    imageUri = selectedImageUri ?: incomingImageUri,
                    accounts = accounts,
                    categories = categories,
                    repository = repository,
                    onSave = { tx ->
                        try {
                            val resolvedTx = if (tx.type != TransactionType.TRANSFER && tx.categoryId == null) {
                                val otherCat = repository.getOrCreateOtherCategory(tx.type)
                                tx.copy(categoryId = otherCat?.id)
                            } else tx
                            repository.insertTransaction(resolvedTx)
                            selectedImageUri = null
                            pendingParsedTransaction = null
                            onClearSharedImageUri()
                            navController.navigate(Screen.History.route) {
                                popUpTo(Screen.Home.route)
                            }
                            true
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                e.message ?: "Your transaction was not saved. Please try again.",
                                Toast.LENGTH_LONG
                            ).show()
                            false
                        }
                    },
                    onSaveWithReceipts = { tx, tempReceipts ->
                        try {
                            val resolvedTx = if (tx.type != TransactionType.TRANSFER && tx.categoryId == null) {
                                val otherCat = repository.getOrCreateOtherCategory(tx.type)
                                tx.copy(categoryId = otherCat?.id)
                            } else tx
                            repository.insertTransactionWithReceipts(resolvedTx, tempReceipts)
                            selectedImageUri = null
                            pendingParsedTransaction = null
                            onClearSharedImageUri()
                            navController.navigate(Screen.History.route) {
                                popUpTo(Screen.Home.route)
                            }
                            true
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                e.message ?: "Your transaction was not saved. Please try again.",
                                Toast.LENGTH_LONG
                            ).show()
                            false
                        }
                    },
                    onNavigateToManualAdd = { _, _ ->
                        navController.navigate(Screen.AddTransaction.createRoute())
                    },
                    onBack = {
                        selectedImageUri = null
                        pendingParsedTransaction = null
                        onClearSharedImageUri()
                        navController.popBackStack()
                    }
                )
            }

            // PDF Import
            composable(Screen.PdfImport.route) {
                var isParsingPdf by remember(selectedPdfUri) { mutableStateOf(selectedPdfUri != null) }
                var parseResult by remember(selectedPdfUri) { mutableStateOf<com.thecorporatedeveloper.moneymap.importer.StatementParseResult?>(null) }

                LaunchedEffect(selectedPdfUri) {
                    val uri = selectedPdfUri
                    if (uri == null) {
                        isParsingPdf = false
                        parseResult = com.thecorporatedeveloper.moneymap.importer.StatementParseResult(
                            fileName = "No PDF selected",
                            fileSizeFormatted = "",
                            pageCount = 0,
                            totalCount = 0,
                            validCount = 0,
                            needReviewCount = 0,
                            duplicateCount = 0,
                            failedCount = 0,
                            candidates = emptyList(),
                            errorMessage = "Select a PDF bank statement from Smart Entry to extract transactions."
                        )
                    } else {
                        isParsingPdf = true
                        parseResult = PdfStatementParser.extractAndParsePdfUri(context, uri, transactions)
                        isParsingPdf = false
                    }
                }

                PdfStatementImportScreen(
                    fileName = parseResult?.fileName ?: "Bank Statement",
                    fileSizeFormatted = parseResult?.fileSizeFormatted ?: "",
                    pageCount = parseResult?.pageCount ?: 0,
                    isLoading = isParsingPdf,
                    errorMessage = parseResult?.errorMessage,
                    candidates = parseResult?.candidates ?: emptyList(),
                    onImportSelected = { selectedCandidates ->
                        val targetAccount = accounts.firstOrNull { !it.isArchived } ?: accounts.firstOrNull()
                        if (targetAccount == null) {
                            Toast.makeText(
                                context,
                                "Please create an account first before importing statement transactions.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            coroutineScope.launch {
                                val txList = selectedCandidates.map { cand ->
                                    val matchedCat = categories.firstOrNull {
                                        it.type == cand.transactionType &&
                                            it.name.equals(cand.categoryName, ignoreCase = true)
                                    } ?: repository.getOrCreateOtherCategory(cand.transactionType)
                                    TransactionEntity(
                                        type = cand.transactionType,
                                        amountPaise = cand.amountPaise,
                                        accountId = targetAccount.id,
                                        categoryId = matchedCat?.id,
                                        dateEpochMillis = cand.dateEpochMillis,
                                        merchantOrPayee = cand.merchantOrDescription,
                                        referenceId = cand.referenceId,
                                        isImported = true
                                    )
                                }
                                repository.insertTransactions(txList)
                                selectedPdfUri = null
                                Toast.makeText(
                                    context,
                                    "Imported ${txList.size} transaction(s) into ${targetAccount.name}.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                navController.navigate(Screen.History.route) {
                                    popUpTo(Screen.Home.route)
                                }
                            }
                        }
                    },
                    onNavigateToDuplicateResolution = { candidate ->
                        val existingId = candidate.matchedExistingTransactionId
                        if (existingId != null) {
                            navController.navigate(Screen.TransactionDetails.createRoute(existingId))
                        }
                    },
                    onBack = {
                        selectedPdfUri = null
                        navController.popBackStack()
                    }
                )
            }

            // Settings
            composable(Screen.Settings.route) {
                SettingsScreen(
                    preferences = userPreferences,
                    onSetThemeMode = { mode ->
                        coroutineScope.launch { appPreferences.setThemeMode(mode) }
                    },
                    onSetAccentColor = { hex ->
                        coroutineScope.launch { appPreferences.setAccentColor(hex) }
                    },
                    onSetNotificationTime = { h, m ->
                        coroutineScope.launch { appPreferences.setNotificationTime(h, m) }
                    },
                    onNavigateToCategories = { navController.navigate(Screen.Categories.route) },
                    onNavigateToBackup = { navController.navigate(Screen.Backup.route) },
                    onNavigateToPrivacy = { navController.navigate(Screen.Privacy.route) },
                    onNavigateToWidgetSettings = { navController.navigate(Screen.Settings.route) },
                    onSetQuickAmounts = { list ->
                        coroutineScope.launch { appPreferences.setQuickAmounts(list) }
                    },
                    onNavigateToCurrency = { navController.navigate(Screen.CurrencySelection.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // Currency Selection Screen
            composable(Screen.CurrencySelection.route) {
                CurrencySelectionScreen(
                    currentCurrencyCode = userPreferences.currency,
                    onSelectCurrency = { code ->
                        coroutineScope.launch {
                            appPreferences.setCurrency(code)
                            navController.popBackStack()
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // Backup & Restore
            composable(Screen.Backup.route) {
                val allReceiptsList by repository.allReceipts.collectAsStateWithLifecycle(initialValue = emptyList())
                BackupRestoreScreen(
                    accounts = accounts,
                    categories = categories,
                    transactions = transactions,
                    budgets = budgets,
                    receipts = allReceiptsList,
                    onRestore = { isMerge, restoredAccs, restoredCats, restoredTxs, restoredBudgets ->
                        coroutineScope.launch {
                            repository.restoreAllData(isMerge, restoredAccs, restoredCats, restoredTxs, restoredBudgets)
                        }
                    },
                    onRestorePackage = { isMerge, pkg ->
                        coroutineScope.launch {
                            repository.restoreAllData(
                                isMerge,
                                pkg.accounts,
                                pkg.categories,
                                pkg.transactions,
                                pkg.budgets,
                                pkg.receipts
                            )
                        }
                    },
                    onClearAllData = { onFinished ->
                        coroutineScope.launch {
                            repository.clearAllData()
                            repository.ensureDefaultOtherCategories()
                            onFinished()
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // Privacy & App Lock
            composable(Screen.Privacy.route) {
                AppLockPrivacyScreen(
                    preferences = userPreferences,
                    onRequestStartPinSetup = {
                        coroutineScope.launch {
                            if (pinSecurityManager.isPinSet()) {
                                appPreferences.setAppLockEnabled(true)
                            } else {
                                navController.navigate(Screen.PinSetup.route)
                            }
                        }
                    },
                    onChangePinRequested = {
                        navController.navigate(Screen.ChangePin.route)
                    },
                    onDisableAppLockConfirmed = {
                        coroutineScope.launch {
                            appPreferences.setAppLockEnabled(false)
                        }
                    },
                    onVerifyCurrentPinForDisable = { pin ->
                        pinSecurityManager.verifyPin(pin)
                    },
                    onSetAutoLockMinutes = { mins ->
                        coroutineScope.launch { appPreferences.setAutoLockMinutes(mins) }
                    },
                    onSetHideAmounts = { hide ->
                        coroutineScope.launch { appPreferences.setHideAmounts(hide) }
                    },
                    onSetBlockScreenshots = { block ->
                        coroutineScope.launch { appPreferences.setBlockScreenshots(block) }
                    },
                    onSetBiometricsEnabled = { enabled ->
                        coroutineScope.launch { appPreferences.setBiometricsEnabled(enabled) }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // PIN Setup Flow
            composable(Screen.PinSetup.route) {
                PinSetupScreen(
                    onPinSetupComplete = { newPin ->
                        coroutineScope.launch {
                            pinSecurityManager.savePin(newPin)
                            appPreferences.setAppLockEnabled(true)
                            navController.popBackStack()
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // Change PIN Flow
            composable(Screen.ChangePin.route) {
                ChangePinScreen(
                    onVerifyCurrentPin = { pin -> pinSecurityManager.verifyPin(pin) },
                    onChangePinComplete = { newPin ->
                        coroutineScope.launch {
                            pinSecurityManager.savePin(newPin)
                            navController.popBackStack()
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
fun MoneyMapBottomBar(
    currentRoute: String,
    onNavigate: (Screen) -> Unit
) {
    val isDark = com.thecorporatedeveloper.moneymap.ui.components.isMoneyMapDarkTheme()
    val accentBlue = com.thecorporatedeveloper.moneymap.ui.components.RedesignPalette.accentBlue()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = com.thecorporatedeveloper.moneymap.ui.components.RedesignPalette.cardSurface(),
        shadowElevation = if (isDark) 0.dp else 10.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = com.thecorporatedeveloper.moneymap.ui.components.RedesignPalette.cardBorder()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Home
                BottomNavItem(
                    screen = Screen.Home,
                    isSelected = currentRoute == Screen.Home.route,
                    onClick = { onNavigate(Screen.Home) }
                )

                // Accounts
                BottomNavItem(
                    screen = Screen.Accounts,
                    isSelected = currentRoute == Screen.Accounts.route,
                    onClick = { onNavigate(Screen.Accounts) }
                )

                // Prominent Circular Center '+' Button
                Surface(
                    onClick = { onNavigate(Screen.Add) },
                    shape = CircleShape,
                    color = Color.Transparent,
                    shadowElevation = if (isDark) 0.dp else 6.dp,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("bottom_nav_add_button")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    colors = listOf(accentBlue, accentBlue.copy(alpha = 0.82f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Transaction",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // History
                BottomNavItem(
                    screen = Screen.History,
                    isSelected = currentRoute == Screen.History.route,
                    onClick = { onNavigate(Screen.History) }
                )

                // Reports
                BottomNavItem(
                    screen = Screen.Reports,
                    isSelected = currentRoute == Screen.Reports.route,
                    onClick = { onNavigate(Screen.Reports) }
                )
            }
        }
    }
}

@Composable
fun BottomNavItem(
    screen: Screen,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = com.thecorporatedeveloper.moneymap.ui.components.RedesignPalette.accentBlue()
    val inactiveColor = com.thecorporatedeveloper.moneymap.ui.components.RedesignPalette.secondaryInk()

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("nav_${screen.route}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        screen.icon?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = screen.title,
                tint = if (isSelected) activeColor else inactiveColor,
                modifier = Modifier.size(23.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = screen.title,
            color = if (isSelected) activeColor else inactiveColor,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp
        )
    }
}
