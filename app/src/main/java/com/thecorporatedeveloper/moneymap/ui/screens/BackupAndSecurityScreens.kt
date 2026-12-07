package com.thecorporatedeveloper.moneymap.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.thecorporatedeveloper.moneymap.backup.BackupManager
import com.thecorporatedeveloper.moneymap.data.entity.AccountEntity
import com.thecorporatedeveloper.moneymap.data.entity.BudgetEntity
import com.thecorporatedeveloper.moneymap.data.entity.CategoryEntity
import com.thecorporatedeveloper.moneymap.data.entity.ReceiptEntity
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import com.thecorporatedeveloper.moneymap.data.preferences.UserPreferences
import com.thecorporatedeveloper.moneymap.security.BiometricAuthHelper
import com.thecorporatedeveloper.moneymap.ui.components.*
import com.thecorporatedeveloper.moneymap.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    receipts: List<ReceiptEntity> = emptyList(),
    onRestore: (Boolean, List<AccountEntity>, List<CategoryEntity>, List<TransactionEntity>, List<BudgetEntity>) -> Unit,
    onRestorePackage: ((Boolean, BackupManager.BackupPackageData) -> Unit)? = null,
    onClearAllData: (onFinished: () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isDark = isMoneyMapDarkTheme()
    val accent = RedesignPalette.accentBlue()

    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var pendingPackageData by remember { mutableStateOf<BackupManager.BackupPackageData?>(null) }

    // SAF file launchers
    val createZipDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        uri?.let {
            val res = BackupManager.createZipBackup(context, it, accounts, categories, transactions, budgets, receipts)
            if (res.isSuccess) {
                Toast.makeText(context, "Full backup with receipts saved successfully!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Backup failed: ${res.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val createJsonDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let {
            val json = BackupManager.createJsonBackup(accounts, categories, transactions, budgets, receipts)
            val result = BackupManager.writeToUriSafely(context, it, json)
            if (result.isSuccess) {
                Toast.makeText(context, "JSON backup saved successfully!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    context,
                    "Backup failed because the file could not be written. Your existing data was not modified.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val createCsvDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        uri?.let {
            val accMap = accounts.associateBy { it.id }
            val catMap = categories.associateBy { it.id }
            val csv = BackupManager.createCsvExport(transactions, accMap, catMap)
            val success = BackupManager.writeToUri(context, it, csv)
            Toast.makeText(
                context,
                if (success) "CSV exported successfully!" else "Failed to export CSV",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val openRestoreDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val res = BackupManager.readBackupPackage(context, it)
            if (res.isSuccess) {
                pendingPackageData = res.getOrNull()
                showRestoreConfirmDialog = true
            } else {
                Toast.makeText(
                    context,
                    "Error validating backup: ${res.exceptionOrNull()?.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            RedesignedScreenTopBar(
                title = "Backup & Restore",
                onBack = onBack,
                backTestTag = "backup_back_button"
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
            // 1. Hero Banner
            item {
                RedesignedPromoBanner(
                    title = "Keep Your Data Safe",
                    subtitle = "Create a backup, restore anytime and never lose your transactions.",
                    gradientColors = if (isDark) {
                        listOf(Color(0xFF142442), Color(0xFF1A2044))
                    } else {
                        listOf(Color(0xFFEAF3FF), Color(0xFFF3EEFF))
                    },
                    borderColor = RedesignPalette.pastelBlueBorder(),
                    illustration = { BackupCloudCoinsIllustration() },
                    illustrationOnStart = false,
                    testTag = "backup_hero_banner"
                )
            }

            // 2. Backup Section
            item {
                Text(
                    text = "Backup",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = RedesignPalette.primaryInk()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    shadowElevation = if (isDark) 0.dp else 1.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        RedesignedActionListRow(
                            icon = Icons.Default.Inventory2,
                            iconTint = accent,
                            iconBg = RedesignPalette.pastelBlueSurface(),
                            title = "Create Backup (ZIP)",
                            subtitle = "Full data with receipts (recommended)",
                            onClick = {
                                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).format(Date())
                                createZipDocLauncher.launch("MoneyMap_Backup_$timestamp.zip")
                            },
                            testTag = "backup_create_zip_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                        )
                        RedesignedActionListRow(
                            icon = Icons.Default.Code,
                            iconTint = RedesignPalette.transferText(),
                            iconBg = RedesignPalette.pastelPurpleSurface(),
                            title = "Create Backup (JSON)",
                            subtitle = "Export data as a JSON file (lightweight)",
                            onClick = {
                                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).format(Date())
                                createJsonDocLauncher.launch("MoneyMap_Backup_$timestamp.json")
                            },
                            testTag = "backup_create_json_row"
                        )
                    }
                }
            }

            // 3. Restore Section
            item {
                Text(
                    text = "Restore",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = RedesignPalette.primaryInk()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    shadowElevation = if (isDark) 0.dp else 1.dp
                ) {
                    RedesignedActionListRow(
                        icon = Icons.Default.CloudUpload,
                        iconTint = accent,
                        iconBg = RedesignPalette.pastelBlueSurface(),
                        title = "Restore Backup",
                        subtitle = "Restore from ZIP or JSON file",
                        onClick = { openRestoreDocLauncher.launch("*/*") },
                        testTag = "backup_restore_row"
                    )
                }
            }

            // 4. Export Data Section
            item {
                Text(
                    text = "Export Data",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = RedesignPalette.primaryInk()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    shadowElevation = if (isDark) 0.dp else 1.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        RedesignedActionListRow(
                            icon = Icons.Default.TableChart,
                            iconTint = RedesignPalette.incomeText(),
                            iconBg = RedesignPalette.pastelGreenSurface(),
                            title = "Export Transactions (CSV)",
                            subtitle = "Export transactions to CSV (Excel)",
                            onClick = {
                                val timestamp = SimpleDateFormat("yyyyMMdd", Locale.ENGLISH).format(Date())
                                createCsvDocLauncher.launch("MoneyMap_Transactions_$timestamp.csv")
                            },
                            testTag = "backup_export_csv_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                        )
                        RedesignedActionListRow(
                            icon = Icons.Default.DataObject,
                            iconTint = RedesignPalette.transferText(),
                            iconBg = RedesignPalette.pastelPurpleSurface(),
                            title = "Export Full Data (JSON)",
                            subtitle = "Export complete app data as JSON",
                            onClick = {
                                val timestamp = SimpleDateFormat("yyyyMMdd", Locale.ENGLISH).format(Date())
                                createJsonDocLauncher.launch("MoneyMap_FullExport_$timestamp.json")
                            },
                            testTag = "backup_export_full_json_row"
                        )
                    }
                }
            }

            // 5. Destructive Clear All Data Card
            item {
                Surface(
                    onClick = { showClearAllDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_all_data_row"),
                    shape = RoundedCornerShape(20.dp),
                    color = RedesignPalette.pastelPinkSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.pastelPinkBorder())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RedesignPalette.expenseText().copy(alpha = if (isDark) 0.24f else 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = "Clear All Data",
                                tint = RedesignPalette.expenseText(),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Clear All Data",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = RedesignPalette.expenseText()
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Permanently delete all locally stored MoneyMap data from this device.",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = RedesignPalette.secondaryInk()
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = RedesignPalette.expenseText().copy(alpha = 0.7f)
                        )
                    }
                }
            }

            // 6. Truthful On-Device Guarantee Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_privacy_guarantee_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = RedesignPalette.pastelBlueSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder())
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = if (isDark) 0.24f else 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Your Data Stays on Your Device",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = RedesignPalette.primaryInk()
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "No cloud, no bank logins, no data upload. You are in full control.",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = RedesignPalette.secondaryInk()
                            )
                        }
                    }
                }
            }
        }
    }

    // Restore Confirmation Dialog (Merge / Replace)
    if (showRestoreConfirmDialog && pendingPackageData != null) {
        val pkg = pendingPackageData!!
        var isMerge by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            title = { Text("Restore Data", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val receiptText = if (pkg.receipts.isNotEmpty()) ", and ${pkg.receipts.size} receipt images" else ""
                    val budgetText = if (pkg.budgets.isNotEmpty()) ", ${pkg.budgets.size} budgets" else ""
                    Text("Found ${pkg.accounts.size} accounts, ${pkg.categories.size} categories, ${pkg.transactions.size} transactions$budgetText$receiptText.")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isMerge = true }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = isMerge, onClick = { isMerge = true })
                        Text("Merge (Keep existing data)", fontSize = 14.sp)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isMerge = false }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = !isMerge, onClick = { isMerge = false })
                        Text("Replace (Delete existing data)", fontSize = 14.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onRestorePackage != null) {
                            onRestorePackage(isMerge, pkg)
                        } else {
                            onRestore(isMerge, pkg.accounts, pkg.categories, pkg.transactions, pkg.budgets)
                        }
                        showRestoreConfirmDialog = false
                        Toast.makeText(context, "Database restored successfully!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Restore", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Clear All Data Confirmation Dialog
    if (showClearAllDialog) {
        var confirmInput by remember { mutableStateOf("") }
        var isClearing by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isClearing) showClearAllDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp),
            title = { Text("Clear all data?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This will permanently delete all your MoneyMap accounts, transactions, categories, budgets, receipts, and locally stored records. This action cannot be undone. Export a backup first if you want to keep your records.",
                        fontSize = 13.sp
                    )
                    Text(
                        "Type DELETE below to confirm:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MoneyMapRed
                    )
                    OutlinedTextField(
                        value = confirmInput,
                        onValueChange = { confirmInput = it },
                        placeholder = { Text("DELETE") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_all_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (confirmInput.trim() == "DELETE" && !isClearing) {
                            isClearing = true
                            onClearAllData {
                                isClearing = false
                                showClearAllDialog = false
                            }
                        }
                    },
                    enabled = confirmInput.trim() == "DELETE" && !isClearing,
                    colors = ButtonDefaults.buttonColors(containerColor = MoneyMapRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("clear_all_confirm_button")
                ) {
                    if (isClearing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Text("Clear All Data", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearAllDialog = false },
                    enabled = !isClearing
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLockPrivacyScreen(
    preferences: UserPreferences,
    onRequestStartPinSetup: () -> Unit = {},
    onChangePinRequested: () -> Unit = {},
    onDisableAppLockConfirmed: () -> Unit = {},
    onVerifyCurrentPinForDisable: suspend (String) -> Boolean = { true },
    onSetBiometricsEnabled: (Boolean) -> Unit = {},
    onSetAutoLockMinutes: (Int) -> Unit = {},
    onSetHideAmounts: (Boolean) -> Unit = {},
    onSetBlockScreenshots: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = isMoneyMapDarkTheme()
    val accent = RedesignPalette.accentBlue()

    var showDisableConfirmDialog by remember { mutableStateOf(false) }
    var disablePinInput by remember { mutableStateOf("") }
    var disablePinError by remember { mutableStateOf<String?>(null) }
    var isVerifyingDisable by remember { mutableStateOf(false) }
    var autoLockMenuExpanded by remember { mutableStateOf(false) }

    val biometricAvailable = remember(context) {
        try {
            BiometricAuthHelper.isBiometricHardwareAvailable(context)
        } catch (_: Exception) {
            false
        }
    }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            RedesignedScreenTopBar(
                title = "App Lock & Security",
                onBack = onBack,
                backTestTag = "app_lock_back_button"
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
            // 1. Hero Banner
            item {
                RedesignedPromoBanner(
                    title = "Protect Your Finances \uD83D\uDD12",
                    subtitle = "Keep your MoneyMap app private with a PIN or your device's biometric.",
                    gradientColors = if (isDark) {
                        listOf(Color(0xFF142442), Color(0xFF1A2246))
                    } else {
                        listOf(Color(0xFFEAF3FF), Color(0xFFF3EEFF))
                    },
                    borderColor = RedesignPalette.pastelBlueBorder(),
                    illustration = { AppLockShieldIllustration() },
                    illustrationOnStart = false,
                    testTag = "app_lock_hero_banner"
                )
            }

            // 2. App Lock Section
            item {
                Text(
                    text = "App Lock",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = RedesignPalette.primaryInk()
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Enable App Lock Toggle Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    shadowElevation = if (isDark) 0.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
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
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable App Lock",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = RedesignPalette.primaryInk()
                            )
                            Text(
                                text = "Require a 6-digit PIN or biometric to open MoneyMap",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = RedesignPalette.secondaryInk()
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = preferences.appLockEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    onRequestStartPinSetup()
                                } else {
                                    showDisableConfirmDialog = true
                                }
                            },
                            modifier = Modifier.testTag("app_lock_enable_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Two Selectable Method Cards: PIN Lock & Biometric
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val isPinSelected = preferences.appLockEnabled
                    SecurityMethodCard(
                        icon = Icons.Default.Dialpad,
                        iconTint = accent,
                        title = "PIN Lock",
                        subtitle = if (preferences.appLockEnabled) "6-digit PIN (Active)" else "6-digit PIN",
                        isSelected = isPinSelected,
                        onClick = {
                            if (preferences.appLockEnabled) {
                                onChangePinRequested()
                            } else {
                                onRequestStartPinSetup()
                            }
                        },
                        testTag = "app_lock_pin_card",
                        modifier = Modifier.weight(1f)
                    )

                    val isBiometricSelected = preferences.appLockEnabled && preferences.biometricsEnabled && biometricAvailable
                    SecurityMethodCard(
                        icon = Icons.Default.Fingerprint,
                        iconTint = RedesignPalette.transferText(),
                        title = "Biometric",
                        subtitle = when {
                            !biometricAvailable -> "Not enrolled on device"
                            isBiometricSelected -> "Fingerprint / Face (On)"
                            else -> "Fingerprint / Face"
                        },
                        isSelected = isBiometricSelected,
                        onClick = {
                            if (!biometricAvailable) {
                                Toast.makeText(
                                    context,
                                    "No biometric authentication is enrolled on this device.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else if (!preferences.appLockEnabled) {
                                Toast.makeText(
                                    context,
                                    "Set up a 6-digit PIN first to enable Biometric unlock.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                onRequestStartPinSetup()
                            } else {
                                onSetBiometricsEnabled(!preferences.biometricsEnabled)
                            }
                        },
                        testTag = "app_lock_biometric_card",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Additional PIN controls when App Lock is active
                if (preferences.appLockEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        shadowElevation = if (isDark) 0.dp else 1.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            RedesignedActionListRow(
                                icon = Icons.Default.Pin,
                                iconTint = accent,
                                iconBg = RedesignPalette.pastelBlueSurface(),
                                title = "Change PIN",
                                subtitle = "Update your 6-digit app lock PIN",
                                onClick = onChangePinRequested,
                                testTag = "change_pin_row"
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(RedesignPalette.pastelPurpleSurface()),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = RedesignPalette.transferText(),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-Lock Timeout",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = RedesignPalette.primaryInk()
                                    )
                                    Text(
                                        text = "Lock automatically when backgrounded",
                                        fontSize = 12.sp,
                                        color = RedesignPalette.secondaryInk()
                                    )
                                }
                                Box {
                                    OutlinedButton(
                                        onClick = { autoLockMenuExpanded = true },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("autolock_timeout_button")
                                    ) {
                                        Text(
                                            when (preferences.autoLockMinutes) {
                                                0 -> "Immediately"
                                                1 -> "1 min"
                                                5 -> "5 min"
                                                else -> "15 min"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = autoLockMenuExpanded,
                                        onDismissRequest = { autoLockMenuExpanded = false }
                                    ) {
                                        listOf(
                                            0 to "Immediately",
                                            1 to "After 1 minute",
                                            5 to "After 5 minutes",
                                            15 to "After 15 minutes"
                                        ).forEach { (mins, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label) },
                                                onClick = {
                                                    onSetAutoLockMinutes(mins)
                                                    autoLockMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Privacy Options Section
            item {
                Text(
                    text = "Privacy Options",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = RedesignPalette.primaryInk()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    shadowElevation = if (isDark) 0.dp else 1.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RedesignPalette.pastelPurpleSurface()),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    tint = RedesignPalette.transferText(),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hide Amounts",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                Text(
                                    text = "Show •••• instead of real amounts",
                                    fontSize = 12.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = preferences.hideAmounts,
                                onCheckedChange = onSetHideAmounts,
                                modifier = Modifier.testTag("hide_amounts_switch")
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RedesignPalette.pastelPurpleSurface()),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HideImage,
                                    contentDescription = null,
                                    tint = RedesignPalette.transferText(),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Block Screenshots",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                Text(
                                    text = "Prevent screenshots and hide preview in recent apps",
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = preferences.blockScreenshots,
                                onCheckedChange = onSetBlockScreenshots,
                                modifier = Modifier.testTag("block_screenshots_switch")
                            )
                        }
                    }
                }
            }

            // 4. Truthful Privacy Highlights Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("privacy_priority_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = RedesignPalette.pastelGreenSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.pastelGreenBorder())
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(RedesignPalette.incomeText().copy(alpha = if (isDark) 0.25f else 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = RedesignPalette.incomeText(),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = "Your Privacy is Our Priority",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = RedesignPalette.primaryInk()
                            )
                        }

                        PrivacyBulletRow("All data stored locally on your device")
                        PrivacyBulletRow("Salted 6-digit PIN hash (PBKDF2)")
                        PrivacyBulletRow("Uses AndroidX BiometricPrompt")
                        PrivacyBulletRow("No data shared or uploaded anywhere")
                    }
                }
            }
        }
    }

    // Disable App Lock Confirmation Dialog (PIN Verification Gate)
    if (showDisableConfirmDialog) {
        AlertDialog(
            onDismissRequest = {
                showDisableConfirmDialog = false
                disablePinInput = ""
                disablePinError = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp),
            title = { Text("Disable App Lock?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter your current 6-digit PIN to confirm disabling App Lock. MoneyMap will no longer require authentication to open.")
                    OutlinedTextField(
                        value = disablePinInput,
                        onValueChange = { if (it.length <= 6) disablePinInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Current 6-digit PIN") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("disable_app_lock_pin_input")
                    )
                    if (!disablePinError.isNullOrBlank()) {
                        Text(
                            text = disablePinError!!,
                            color = MoneyMapRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (disablePinInput.length == 6 && !isVerifyingDisable) {
                            isVerifyingDisable = true
                            val candidate = disablePinInput
                            coroutineScope.launch {
                                val isValid = onVerifyCurrentPinForDisable(candidate)
                                isVerifyingDisable = false
                                if (isValid) {
                                    onDisableAppLockConfirmed()
                                    showDisableConfirmDialog = false
                                    disablePinInput = ""
                                    disablePinError = null
                                } else {
                                    disablePinError = "Incorrect PIN. Try again."
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoneyMapRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_disable_app_lock_button")
                ) {
                    Text("Disable Lock", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDisableConfirmDialog = false
                        disablePinInput = ""
                        disablePinError = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SecurityMethodCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isDark = isMoneyMapDarkTheme()
    val accent = RedesignPalette.accentBlue()

    Box(modifier = modifier) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(18.dp),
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
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp)
                .testTag(testTag)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = RedesignPalette.primaryInk(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = RedesignPalette.secondaryInk(),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-8).dp, y = 8.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Active",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun PrivacyBulletRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = RedesignPalette.incomeText(),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            fontSize = 13.sp,
            color = RedesignPalette.primaryInk(),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
internal fun RedesignedActionListRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = RedesignPalette.primaryInk(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = RedesignPalette.secondaryInk(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = RedesignPalette.secondaryInk().copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}
