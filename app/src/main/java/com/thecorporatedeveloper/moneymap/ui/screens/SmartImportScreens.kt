package com.thecorporatedeveloper.moneymap.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.thecorporatedeveloper.moneymap.core.model.CurrencyFormatter
import com.thecorporatedeveloper.moneymap.core.model.TransactionType
import com.thecorporatedeveloper.moneymap.data.entity.AccountEntity
import com.thecorporatedeveloper.moneymap.data.entity.CategoryEntity
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import com.thecorporatedeveloper.moneymap.data.repository.MoneyMapRepository
import com.thecorporatedeveloper.moneymap.importer.*
import com.thecorporatedeveloper.moneymap.receipt.ReceiptStorageManager
import com.thecorporatedeveloper.moneymap.ui.components.*
import com.thecorporatedeveloper.moneymap.ui.theme.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class SmartEntrySourceMode {
    SCREENSHOT,
    SMS_TEXT
}

@Composable
private fun SmartEntryHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RedesignPalette.accentBlue())
                Text("How Smart Entry Works", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "1. UPI / Payment Screenshot: Pick or share a screenshot from Google Pay, PhonePe, Paytm, or bank apps. On-device OCR extracts amount, payee, date, and reference ID.",
                    fontSize = 13.sp,
                    color = RedesignPalette.secondaryInk()
                )
                Text(
                    text = "2. SMS / Text Scan: Paste any bank or UPI alert text without granting SMS permissions. MoneyMap parses the transaction locally.",
                    fontSize = 13.sp,
                    color = RedesignPalette.secondaryInk()
                )
                Text(
                    text = "3. Privacy First: All reading and parsing happens 100% offline on your device. Nothing is uploaded.",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RedesignPalette.primaryInk()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got it", fontWeight = FontWeight.Bold, color = RedesignPalette.accentBlue())
            }
        }
    )
}

@Composable
private fun SmartEntrySourceSelectorRow(
    selectedMode: SmartEntrySourceMode,
    onSelectScreenshot: () -> Unit,
    onSelectSmsText: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SmartEntrySourceCard(
            title = "UPI / Payment\nScreenshot",
            icon = Icons.Default.Image,
            isSelected = selectedMode == SmartEntrySourceMode.SCREENSHOT,
            onClick = onSelectScreenshot,
            testTag = "smart_source_screenshot",
            modifier = Modifier.weight(1f)
        )
        SmartEntrySourceCard(
            title = "SMS / Text\nScan",
            icon = Icons.Default.Sms,
            isSelected = selectedMode == SmartEntrySourceMode.SMS_TEXT,
            onClick = onSelectSmsText,
            testTag = "smart_source_text",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SmartEntrySourceCard(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isDark = isMoneyMapDarkTheme()
    Box(modifier = modifier) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(18.dp),
            color = if (isSelected) RedesignPalette.pastelBlueSurface().copy(alpha = if (isDark) 0.85f else 0.65f) else RedesignPalette.cardSurface(),
            border = BorderStroke(
                if (isSelected) 1.5.dp else 1.dp,
                if (isSelected) RedesignPalette.accentBlue() else RedesignPalette.cardBorder()
            ),
            shadowElevation = if (isDark) 0.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .testTag(testTag)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isSelected) RedesignPalette.accentBlue() else RedesignPalette.primaryInk(),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = title,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = RedesignPalette.primaryInk(),
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-6).dp, y = 6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(RedesignPalette.accentBlue()),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected source",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartEntryMenuScreen(
    accounts: List<AccountEntity> = emptyList(),
    categories: List<CategoryEntity> = emptyList(),
    onBack: () -> Unit,
    onNavigateToManualAdd: () -> Unit,
    onImageSelectedForOcr: (Uri) -> Unit,
    onPdfSelectedForImport: (Uri) -> Unit,
    onTextParsedForOcr: ((ExtractedTransaction) -> Unit)? = null
) {
    val context = LocalContext.current
    val isDark = isMoneyMapDarkTheme()
    val accent = RedesignPalette.accentBlue()

    var showSmsPasteCard by remember { mutableStateOf(false) }
    var smsTextInput by remember { mutableStateOf("") }
    var smsParseError by remember { mutableStateOf<String?>(null) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showScanReceiptSheet by remember { mutableStateOf(false) }
    var tempCameraReceiptFile by remember { mutableStateOf<File?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { onImageSelectedForOcr(it) }
    }

    val receiptGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { onImageSelectedForOcr(it) }
    }

    val receiptCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val file = tempCameraReceiptFile
        if (success && file != null && file.exists()) {
            onImageSelectedForOcr(Uri.fromFile(file))
        }
    }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { onPdfSelectedForImport(it) }
    }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            RedesignedScreenTopBar(
                title = "Smart Entry",
                onBack = onBack,
                backTestTag = "smart_entry_back_button",
                actions = {
                    IconButton(
                        onClick = { showHelpDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("smart_entry_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Smart Entry Help",
                            tint = RedesignPalette.primaryInk()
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Pastel Smart Entry Hero Banner
            item {
                RedesignedPromoBanner(
                    title = "Add Transactions\nin Seconds \u26A1",
                    subtitle = "Scan UPI, SMS, receipts or import statements.",
                    gradientColors = if (isDark) {
                        listOf(Color(0xFF211C3B), Color(0xFF142442))
                    } else {
                        listOf(Color(0xFFF3EEFF), Color(0xFFEAF3FF))
                    },
                    borderColor = RedesignPalette.pastelPurpleBorder(),
                    illustration = { SmartEntryScanIllustration() },
                    illustrationOnStart = false,
                    testTag = "smart_entry_hero_banner"
                )
            }

            // 2. Primary 4 Action Cards (Reference Image 2)
            item {
                SmartEntryActionCard(
                    title = "Add Manually",
                    subtitle = "Enter income, expense or transfer",
                    icon = Icons.Default.Edit,
                    iconTint = accent,
                    iconBg = RedesignPalette.pastelBlueSurface(),
                    onClick = onNavigateToManualAdd,
                    testTag = "option_add_manually"
                )
            }

            item {
                SmartEntryActionCard(
                    title = "From Screenshot \uD83D\uDC51",
                    subtitle = "Upload UPI / payment screenshot",
                    icon = Icons.Default.QrCodeScanner,
                    iconTint = RedesignPalette.transferText(),
                    iconBg = RedesignPalette.pastelPurpleSurface(),
                    onClick = { photoPickerLauncher.launch("image/*") },
                    testTag = "option_from_screenshot"
                )
            }

            item {
                SmartEntryActionCard(
                    title = "Scan Receipt",
                    subtitle = "Take a photo or choose from gallery",
                    icon = Icons.Default.PhotoCamera,
                    iconTint = RedesignPalette.incomeText(),
                    iconBg = RedesignPalette.pastelGreenSurface(),
                    onClick = { showScanReceiptSheet = true },
                    testTag = "option_scan_receipt"
                )
            }

            item {
                SmartEntryActionCard(
                    title = "Import PDF Statement",
                    subtitle = "Import bank statement (PDF)",
                    icon = Icons.Default.PictureAsPdf,
                    iconTint = RedesignPalette.expenseText(),
                    iconBg = RedesignPalette.pastelPinkSurface(),
                    onClick = { docPickerLauncher.launch("application/pdf") },
                    testTag = "option_import_pdf_statement"
                )
            }

            // 3. Optional Paste SMS / Payment Alert Text Card (On-Device Text Parser)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_source_text"),
                    onClick = { showSmsPasteCard = !showSmsPasteCard },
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
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(RedesignPalette.pastelBlueSurface()),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sms,
                                    contentDescription = "Paste SMS or Payment Text",
                                    tint = accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Paste SMS / Payment Text",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                Text(
                                    text = "Paste bank or UPI alert text without SMS permissions",
                                    fontSize = 12.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                            }
                            Icon(
                                imageVector = if (showSmsPasteCard) Icons.Default.ExpandLess else Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = RedesignPalette.secondaryInk()
                            )
                        }

                        if (showSmsPasteCard) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                                    .testTag("smart_sms_paste_card"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = smsTextInput,
                                    onValueChange = {
                                        smsTextInput = it
                                        smsParseError = null
                                    },
                                    placeholder = {
                                        Text(
                                            "e.g. Rs.250 debited from A/c XX1116 to Zomato via UPI Ref 614057380921",
                                            fontSize = 13.sp,
                                            color = RedesignPalette.secondaryInk()
                                        )
                                    },
                                    minLines = 3,
                                    maxLines = 5,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("smart_sms_text_input")
                                )
                                if (smsParseError != null) {
                                    Text(
                                        text = smsParseError!!,
                                        fontSize = 12.sp,
                                        color = RedesignPalette.expenseText()
                                    )
                                }
                                Button(
                                    onClick = {
                                        val trimmed = smsTextInput.trim()
                                        if (trimmed.isBlank()) {
                                            smsParseError = "Please paste a bank SMS or UPI message to scan."
                                        } else {
                                            val parsed = SmartEntryParser.parseText(trimmed, accounts, categories)
                                            if (onTextParsedForOcr != null) {
                                                onTextParsedForOcr(parsed)
                                            } else {
                                                smsParseError = "Review flow unavailable."
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("smart_scan_text_button"),
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Scan & Review Details", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Your Data Stays Private Green Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_entry_privacy_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = RedesignPalette.pastelGreenSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.pastelGreenBorder())
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(RedesignPalette.incomeText().copy(alpha = if (isDark) 0.25f else 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = RedesignPalette.incomeText(),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Your Data Stays Private \uD83D\uDD12",
                                fontWeight = FontWeight.ExtraBold,
                                color = RedesignPalette.primaryInk(),
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Everything is processed on your device. No bank login, no cloud upload.",
                                color = RedesignPalette.secondaryInk(),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // 5. Tips for Best Results Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_entry_tips_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    shadowElevation = if (isDark) 0.dp else 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Tips for Best Results",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = RedesignPalette.primaryInk()
                            )
                        }
                        SmartEntryTipRow("Use clear screenshots or receipts.", accent)
                        SmartEntryTipRow("Ensure the transaction amount is visible.", accent)
                        SmartEntryTipRow("Review and confirm details before saving.", accent)
                    }
                }
            }
        }
    }

    // Clean Scan Receipt Bottom Sheet (Take Photo or Choose from Gallery — NO Crop & Adjust, NO Scan Document)
    if (showScanReceiptSheet) {
        ModalBottomSheet(
            onDismissRequest = { showScanReceiptSheet = false },
            containerColor = RedesignPalette.cardSurface(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Scan Receipt",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RedesignPalette.primaryInk()
                )
                Text(
                    text = "Choose how to add your receipt image for on-device extraction.",
                    fontSize = 13.sp,
                    color = RedesignPalette.secondaryInk()
                )
                SmartEntryActionCard(
                    title = "Take Photo",
                    subtitle = "Capture a receipt with your camera",
                    icon = Icons.Default.PhotoCamera,
                    iconTint = RedesignPalette.incomeText(),
                    iconBg = RedesignPalette.pastelGreenSurface(),
                    onClick = {
                        showScanReceiptSheet = false
                        try {
                            val temp = ReceiptStorageManager.createTempReceiptFile(context)
                            tempCameraReceiptFile = temp
                            val uri = ReceiptStorageManager.getFileProviderUri(context, temp)
                            receiptCameraLauncher.launch(uri)
                        } catch (e: Exception) {
                            android.widget.Toast.makeText(
                                context,
                                "Cannot open camera: ${e.message}",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    testTag = "scan_receipt_take_photo"
                )
                SmartEntryActionCard(
                    title = "Choose from Gallery",
                    subtitle = "Pick a saved receipt photo from your device",
                    icon = Icons.Default.PhotoLibrary,
                    iconTint = accent,
                    iconBg = RedesignPalette.pastelBlueSurface(),
                    onClick = {
                        showScanReceiptSheet = false
                        try {
                            receiptGalleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } catch (_: Exception) {
                            photoPickerLauncher.launch("image/*")
                        }
                    },
                    testTag = "scan_receipt_choose_gallery"
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showHelpDialog) {
        SmartEntryHelpDialog(onDismiss = { showHelpDialog = false })
    }
}

@Composable
private fun SmartEntryActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val isDark = isMoneyMapDarkTheme()
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = RedesignPalette.cardSurface(),
        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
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
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = RedesignPalette.primaryInk(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = RedesignPalette.secondaryInk(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = RedesignPalette.secondaryInk().copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun SmartEntryTipRow(text: String, checkColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = checkColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            fontSize = 13.sp,
            color = RedesignPalette.primaryInk()
        )
    }
}

sealed class OcrUiState {
    object Idle : OcrUiState()
    data class Processing(val stepMessage: String) : OcrUiState()
    data class Ready(
        val extracted: ExtractedTransaction,
        val rawText: String,
        val duplicateCandidate: TransactionEntity? = null
    ) : OcrUiState()
    data class Error(val message: String, val canRetry: Boolean) : OcrUiState()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrReviewScreen(
    initialExtracted: ExtractedTransaction? = null,
    imageUri: Uri?,
    initialPendingFiles: List<File> = emptyList(),
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    repository: MoneyMapRepository,
    onSave: suspend (TransactionEntity) -> Boolean = { true },
    onSaveWithReceipts: (suspend (TransactionEntity, List<File>) -> Boolean)? = null,
    onNavigateToManualAdd: ((ExtractedTransaction?, List<File>) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var currentImageUri by remember(imageUri) { mutableStateOf(imageUri) }
    var uiState by remember {
        mutableStateOf<OcrUiState>(
            if (imageUri == null && initialExtracted != null) {
                OcrUiState.Ready(
                    extracted = initialExtracted,
                    rawText = initialExtracted.rawText,
                    duplicateCandidate = null
                )
            } else {
                OcrUiState.Idle
            }
        )
    }
    var activeSourceMode by remember(imageUri, initialExtracted) {
        mutableStateOf(
            if (imageUri == null && initialExtracted != null) SmartEntrySourceMode.SMS_TEXT
            else SmartEntrySourceMode.SCREENSHOT
        )
    }
    var showSmsPasteDialog by remember { mutableStateOf(false) }
    var smsDialogText by remember { mutableStateOf("") }
    var showHelpDialog by remember { mutableStateOf(false) }

    var pendingReceiptFiles by remember(initialPendingFiles, imageUri) {
        val initial = if (initialPendingFiles.isNotEmpty()) {
            initialPendingFiles
        } else if (imageUri != null && imageUri.scheme == "file") {
            val f = imageUri.path?.let { File(it) }
            if (f != null && f.exists()) listOf(f) else emptyList()
        } else {
            emptyList()
        }
        mutableStateOf<List<File>>(initial)
    }

    var showAddReceiptSheet by remember { mutableStateOf(false) }
    var cropFileToProcess by remember { mutableStateOf<File?>(null) }
    var tempCameraFile by remember { mutableStateOf<File?>(null) }
    var isDocumentScanMode by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraFile != null && tempCameraFile!!.exists()) {
            if (isDocumentScanMode) {
                coroutineScope.launch {
                    val enhanced = ReceiptStorageManager.enhanceDocumentImage(tempCameraFile!!)
                    cropFileToProcess = enhanced ?: tempCameraFile
                }
            } else {
                cropFileToProcess = tempCameraFile
            }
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
                    if (temp != null) copiedFiles.add(temp)
                }
                if (copiedFiles.size == 1) {
                    cropFileToProcess = copiedFiles.first()
                } else if (copiedFiles.isNotEmpty()) {
                    pendingReceiptFiles = pendingReceiptFiles + copiedFiles
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { pickedUri: Uri? ->
        if (pickedUri != null) {
            activeSourceMode = SmartEntrySourceMode.SCREENSHOT
            currentImageUri = pickedUri
            coroutineScope.launch {
                val copied = ReceiptStorageManager.copyUriToTempFile(context, pickedUri)
                if (copied != null) {
                    pendingReceiptFiles = listOf(copied)
                }
            }
        }
    }

    // Trigger on-device OCR automatically whenever currentImageUri changes
    LaunchedEffect(currentImageUri, initialExtracted) {
        val uri = currentImageUri
        if (uri != null) {
            uiState = OcrUiState.Processing("Reading shared screenshot...")
            val result = OcrProcessor.processImageUri(context, uri, accounts, categories)
            when (result) {
                is OcrResult.Success -> {
                    val candidate = try {
                        repository.checkDuplicate(
                            referenceId = result.extracted.referenceId.value,
                            amountPaise = result.extracted.amountPaise.value,
                            dateMillis = result.extracted.dateEpochMillis.value
                        )
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                    uiState = OcrUiState.Ready(
                        extracted = result.extracted,
                        rawText = result.rawText,
                        duplicateCandidate = candidate
                    )
                }
                is OcrResult.Error -> {
                    uiState = OcrUiState.Error(
                        message = result.message,
                        canRetry = result.canRetry
                    )
                }
            }
        } else if (initialExtracted != null) {
            val candidate = try {
                repository.checkDuplicate(
                    referenceId = initialExtracted.referenceId.value,
                    amountPaise = initialExtracted.amountPaise.value,
                    dateMillis = initialExtracted.dateEpochMillis.value
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            uiState = OcrUiState.Ready(
                extracted = initialExtracted,
                rawText = initialExtracted.rawText,
                duplicateCandidate = candidate
            )
        } else {
            uiState = OcrUiState.Idle
        }
    }

    if (cropFileToProcess != null) {
        CropAndAdjustScreen(
            imageFile = cropFileToProcess!!,
            onCancel = { cropFileToProcess = null },
            onDone = { confirmedFile ->
                val existingIndex = pendingReceiptFiles.indexOf(cropFileToProcess)
                if (existingIndex != -1) {
                    pendingReceiptFiles = pendingReceiptFiles.toMutableList().apply { set(existingIndex, confirmedFile) }
                } else if (!pendingReceiptFiles.contains(confirmedFile)) {
                    pendingReceiptFiles = pendingReceiptFiles + confirmedFile
                }
                cropFileToProcess = null
            }
        )
        return
    }

    if (showAddReceiptSheet) {
        AddReceiptBottomSheet(
            onDismiss = { showAddReceiptSheet = false },
            onTakePhoto = {
                showAddReceiptSheet = false
                isDocumentScanMode = false
                val temp = ReceiptStorageManager.createTempReceiptFile(context)
                tempCameraFile = temp
                val uri = ReceiptStorageManager.getFileProviderUri(context, temp)
                try {
                    cameraLauncher.launch(uri)
                } catch (e: Exception) {
                    android.widget.Toast.makeText(context, "Cannot open camera: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            onChooseGallery = {
                showAddReceiptSheet = false
                try {
                    pickMediaLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } catch (e: Exception) {
                    android.widget.Toast.makeText(context, "Cannot open gallery: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            onScanDocument = {
                showAddReceiptSheet = false
                isDocumentScanMode = true
                val temp = ReceiptStorageManager.createTempReceiptFile(context)
                tempCameraFile = temp
                val uri = ReceiptStorageManager.getFileProviderUri(context, temp)
                try {
                    cameraLauncher.launch(uri)
                } catch (e: Exception) {
                    android.widget.Toast.makeText(context, "Cannot open camera: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            Surface(color = RedesignPalette.screenCanvas()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ocr_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RedesignPalette.primaryInk()
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = RedesignPalette.transferText(),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Smart Entry",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RedesignPalette.primaryInk()
                        )
                    }
                    IconButton(
                        onClick = { showHelpDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ocr_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Smart Entry Help",
                            tint = RedesignPalette.primaryInk()
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RedesignPalette.screenCanvas())
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                is OcrUiState.Idle -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        SmartEntryScanIllustration(modifier = Modifier.size(width = 110.dp, height = 84.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("No Screenshot Selected", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = RedesignPalette.primaryInk())
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Pick a payment screenshot or paste an SMS alert to automatically fill transaction details.",
                            color = RedesignPalette.secondaryInk(),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Button(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = RedesignPalette.accentBlue())
                        ) {
                            Text("Pick Screenshot from Gallery")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showSmsPasteDialog = true },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Paste SMS / Text")
                        }
                    }
                }

                is OcrUiState.Processing -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = RedesignPalette.accentBlue(),
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = state.stepMessage,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = RedesignPalette.primaryInk()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Extracting amount, merchant, and reference ID on-device. No data is uploaded.",
                            fontSize = 12.sp,
                            color = RedesignPalette.secondaryInk(),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is OcrUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = RedesignPalette.expenseText(),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Could Not Read Transaction",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = RedesignPalette.primaryInk()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.message,
                            fontSize = 13.sp,
                            color = RedesignPalette.secondaryInk(),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        if (state.canRetry && currentImageUri != null) {
                            Button(
                                onClick = {
                                    val temp = currentImageUri
                                    currentImageUri = null
                                    currentImageUri = temp
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = RedesignPalette.accentBlue())
                            ) {
                                Text("Retry OCR")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        OutlinedButton(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Choose Another Image")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { onNavigateToManualAdd?.invoke(null, pendingReceiptFiles) }) {
                            Text("Enter Transaction Manually")
                        }
                    }
                }

                is OcrUiState.Ready -> {
                    OcrReviewForm(
                        extracted = state.extracted,
                        imageUri = currentImageUri,
                        activeSourceMode = activeSourceMode,
                        pendingReceiptFiles = pendingReceiptFiles,
                        onPendingReceiptFilesChange = { pendingReceiptFiles = it },
                        onClearScreenshot = {
                            currentImageUri = null
                            pendingReceiptFiles = emptyList()
                        },
                        onSelectScreenshotSource = {
                            activeSourceMode = SmartEntrySourceMode.SCREENSHOT
                            photoPickerLauncher.launch("image/*")
                        },
                        onSelectSmsTextSource = {
                            activeSourceMode = SmartEntrySourceMode.SMS_TEXT
                            showSmsPasteDialog = true
                        },
                        onAddMoreReceipts = { showAddReceiptSheet = true },
                        onReceiptClick = { index ->
                            if (index in pendingReceiptFiles.indices) {
                                cropFileToProcess = pendingReceiptFiles[index]
                            }
                        },
                        duplicateCandidate = state.duplicateCandidate,
                        accounts = accounts,
                        categories = categories,
                        onSave = onSave,
                        onSaveWithReceipts = onSaveWithReceipts,
                        onNavigateToManualAdd = {
                            onNavigateToManualAdd?.invoke(state.extracted, pendingReceiptFiles)
                        }
                    )
                }
            }
        }
    }

    if (showHelpDialog) {
        SmartEntryHelpDialog(onDismiss = { showHelpDialog = false })
    }

    if (showSmsPasteDialog) {
        AlertDialog(
            onDismissRequest = { showSmsPasteDialog = false },
            title = { Text("Paste SMS / Payment Text", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = smsDialogText,
                    onValueChange = { smsDialogText = it },
                    placeholder = { Text("Paste bank alert or UPI confirmation text...") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ocr_sms_dialog_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = smsDialogText.trim()
                        if (trimmed.isNotBlank()) {
                            val parsed = SmartEntryParser.parseText(trimmed, accounts, categories)
                            currentImageUri = null
                            activeSourceMode = SmartEntrySourceMode.SMS_TEXT
                            coroutineScope.launch {
                                val dup = repository.checkDuplicate(
                                    referenceId = parsed.referenceId.value,
                                    amountPaise = parsed.amountPaise.value,
                                    dateMillis = parsed.dateEpochMillis.value
                                )
                                uiState = OcrUiState.Ready(
                                    extracted = parsed,
                                    rawText = trimmed,
                                    duplicateCandidate = dup
                                )
                            }
                            showSmsPasteDialog = false
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = RedesignPalette.accentBlue())
                ) {
                    Text("Extract")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSmsPasteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OcrReviewForm(
    extracted: ExtractedTransaction,
    imageUri: Uri?,
    activeSourceMode: SmartEntrySourceMode,
    pendingReceiptFiles: List<File>,
    onPendingReceiptFilesChange: (List<File>) -> Unit,
    onClearScreenshot: () -> Unit,
    onSelectScreenshotSource: () -> Unit,
    onSelectSmsTextSource: () -> Unit,
    onAddMoreReceipts: () -> Unit,
    onReceiptClick: (Int) -> Unit,
    duplicateCandidate: TransactionEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onSave: suspend (TransactionEntity) -> Boolean,
    onSaveWithReceipts: (suspend (TransactionEntity, List<File>) -> Boolean)? = null,
    onNavigateToManualAdd: (() -> Unit)? = null
) {
    val isDark = isMoneyMapDarkTheme()
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var isSaving by remember { mutableStateOf(false) }

    var txType by remember(extracted) { mutableStateOf(extracted.transactionType.value) }
    var amountInput by remember(extracted) {
        mutableStateOf(
            if (extracted.amountPaise.value > 0) {
                if (extracted.amountPaise.value % 100 == 0L) {
                    (extracted.amountPaise.value / 100).toString()
                } else {
                    String.format(Locale.ENGLISH, "%.2f", extracted.amountPaise.value / 100.0)
                }
            } else ""
        )
    }
    var merchant by remember(extracted) { mutableStateOf(extracted.merchantOrPayee.value) }
    var referenceId by remember(extracted) { mutableStateOf(extracted.referenceId.value ?: "") }
    var note by remember(extracted) { mutableStateOf(extracted.note.value) }
    var selectedEpochMillis by remember(extracted) { mutableLongStateOf(extracted.dateEpochMillis.value) }
    var selectedAccountId by remember(extracted, accounts) {
        mutableStateOf(extracted.suggestedAccountId ?: accounts.firstOrNull()?.id ?: 0L)
    }
    var selectedToAccountId by remember(extracted, accounts, selectedAccountId) {
        mutableStateOf(accounts.firstOrNull { it.id != selectedAccountId }?.id ?: 0L)
    }

    var showCategoryDropdown by remember { mutableStateOf(false) }
    var showAccountDropdown by remember { mutableStateOf(false) }
    var showToAccountDropdown by remember { mutableStateOf(false) }
    var showCalculatorDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDuplicateConfirmDialog by remember { mutableStateOf(false) }

    val typeFilteredCategories = remember(txType, categories) {
        categories
            .filter { it.type == txType && !it.isArchived }
            .sortedWith(compareByDescending<CategoryEntity> { it.isFavorite }.thenBy { it.name })
    }
    val defaultOtherCategoryId = remember(txType, typeFilteredCategories) {
        typeFilteredCategories.firstOrNull { it.name.trim().equals("Other", ignoreCase = true) }?.id
    }
    var selectedCategoryId by remember(txType, extracted, typeFilteredCategories) {
        mutableStateOf(
            if (txType == TransactionType.TRANSFER) {
                null
            } else {
                extracted.suggestedCategoryId?.takeIf { id -> typeFilteredCategories.any { it.id == id } }
                    ?: defaultOtherCategoryId
                    ?: typeFilteredCategories.firstOrNull()?.id
            }
        )
    }

    val selectedCategory = typeFilteredCategories.find { it.id == selectedCategoryId }
    val selectedAccount = accounts.find { it.id == selectedAccountId }
    val selectedToAccount = accounts.find { it.id == selectedToAccountId }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH) }
    val formattedDate = remember(selectedEpochMillis) { dateFormat.format(Date(selectedEpochMillis)) }
    val hasDetectedDetails = extracted.amountPaise.value > 0L || extracted.merchantOrPayee.value.isNotBlank() || !extracted.referenceId.value.isNullOrBlank()

    fun submitTransaction() {
        if (isSaving) return
        val paise = CurrencyFormatter.parseInputToPaise(amountInput)
        if (paise <= 0L) return
        if (accounts.isEmpty() || selectedAccountId == 0L) return
        if (txType == TransactionType.TRANSFER && (selectedToAccountId == 0L || selectedToAccountId == selectedAccountId)) return

        val resolvedCategoryId = if (txType == TransactionType.TRANSFER) {
            null
        } else {
            selectedCategoryId ?: defaultOtherCategoryId
        }

        val tx = TransactionEntity(
            type = txType,
            amountPaise = paise,
            categoryId = resolvedCategoryId,
            accountId = selectedAccountId,
            toAccountId = if (txType == TransactionType.TRANSFER) selectedToAccountId else null,
            dateEpochMillis = selectedEpochMillis,
            merchantOrPayee = merchant.ifBlank { selectedCategory?.name ?: "UPI Transaction" },
            note = note,
            referenceId = referenceId.ifBlank { null },
            isImported = true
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
                } else {
                    isSaving = false
                }
            } catch (_: Exception) {
                isSaving = false
            }
        }
    }

    if (showDuplicateConfirmDialog && duplicateCandidate != null) {
        AlertDialog(
            onDismissRequest = { showDuplicateConfirmDialog = false },
            title = { Text("Save Possible Duplicate?") },
            text = {
                val candidateDate = dateFormat.format(Date(duplicateCandidate.dateEpochMillis))
                Text(
                    "An existing transaction of ₹${duplicateCandidate.amountPaise / 100} (${duplicateCandidate.merchantOrPayee}) on $candidateDate was already recorded.\n\nDo you want to save this transaction anyway?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDuplicateConfirmDialog = false
                        submitTransaction()
                    },
                    enabled = !isSaving
                ) {
                    Text("Save Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDuplicateConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Pastel Smart Entry Hero Banner
            item {
                RedesignedPromoBanner(
                    title = "Add Transaction from Screenshot",
                    subtitle = "Auto-read UPI, SMS or receipt and fill details for you.",
                    gradientColors = if (isDark) {
                        listOf(Color(0xFF211C3B), Color(0xFF142442))
                    } else {
                        listOf(Color(0xFFF3EEFF), Color(0xFFEAF3FF))
                    },
                    borderColor = if (isDark) Color(0xFF342D5C) else Color(0xFFDCE5FF),
                    illustration = { SmartEntryScanIllustration() },
                    illustrationOnStart = false
                )
            }

            // 2. Source Mode Selector Cards
            item {
                SmartEntrySourceSelectorRow(
                    selectedMode = activeSourceMode,
                    onSelectScreenshot = onSelectScreenshotSource,
                    onSelectSmsText = onSelectSmsTextSource
                )
            }

            // 3. Screenshot Thumbnail Preview + Green "Details Detected" Pill (only after actual extraction)
            item {
                val previewModel: Any? = pendingReceiptFiles.firstOrNull() ?: imageUri
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (previewModel != null) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("ocr_screenshot_preview")
                        ) {
                            Surface(
                                onClick = {
                                    if (pendingReceiptFiles.isNotEmpty()) onReceiptClick(0)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = RedesignPalette.cardSurface(),
                                border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                AsyncImage(
                                    model = previewModel,
                                    contentDescription = "Imported screenshot thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-4).dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1E293B))
                                    .clickable { onClearScreenshot() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove screenshot",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    if (hasDetectedDetails) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = RedesignPalette.pastelGreenSurface(),
                            border = BorderStroke(1.dp, RedesignPalette.pastelGreenBorder()),
                            modifier = Modifier.testTag("ocr_details_detected_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = RedesignPalette.incomeText(),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Details Detected",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RedesignPalette.incomeText()
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (onNavigateToManualAdd != null) {
                        TextButton(
                            onClick = onNavigateToManualAdd,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Full Form",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedesignPalette.accentBlue()
                            )
                        }
                    }
                }
            }

            // Payment Status Warning Banner
            if (!extracted.paymentStatusWarning.isNullOrBlank()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = RedesignPalette.pastelPinkSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.pastelPinkBorder())
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = RedesignPalette.expenseText())
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Payment Status Warning", fontWeight = FontWeight.Bold, color = RedesignPalette.expenseText(), fontSize = 13.sp)
                                Text(extracted.paymentStatusWarning, fontSize = 12.sp, color = RedesignPalette.expenseText())
                            }
                        }
                    }
                }
            }

            // Duplicate Warning Banner
            if (duplicateCandidate != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = RedesignPalette.pastelPeachSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.pastelPeachBorder())
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFD97706))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Possible Duplicate Detected", fontWeight = FontWeight.Bold, color = Color(0xFF92400E), fontSize = 13.sp)
                                Text(
                                    "A transaction of ₹${duplicateCandidate.amountPaise / 100} exists on ${dateFormat.format(Date(duplicateCandidate.dateEpochMillis))}. You can still save if this was a separate payment.",
                                    fontSize = 12.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                            }
                        }
                    }
                }
            }

            // 4. Transaction Type Segmented Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Transaction Type", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = RedesignPalette.primaryInk())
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
                                val isSel = txType == t
                                val tabBg = when {
                                    !isSel -> Color.Transparent
                                    t == TransactionType.EXPENSE -> RedesignPalette.pastelPinkSurface()
                                    t == TransactionType.INCOME -> RedesignPalette.pastelGreenSurface()
                                    else -> RedesignPalette.pastelBlueSurface()
                                }
                                val tabInk = when {
                                    !isSel -> RedesignPalette.secondaryInk()
                                    t == TransactionType.EXPENSE -> RedesignPalette.expenseText()
                                    t == TransactionType.INCOME -> RedesignPalette.incomeText()
                                    else -> RedesignPalette.accentBlue()
                                }
                                Surface(
                                    onClick = { txType = t },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = tabBg
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                            color = tabInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (extracted.isTypeUncertain) {
                        Text(
                            text = "Please verify whether this was an expense, income, or transfer.",
                            fontSize = 11.sp,
                            color = RedesignPalette.secondaryInk()
                        )
                    }
                }
            }

            // 5. Amount Field + Quick Calculator
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Amount", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = RedesignPalette.primaryInk())
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        prefix = { Text("₹ ", fontWeight = FontWeight.ExtraBold, color = RedesignPalette.accentBlue()) },
                        trailingIcon = {
                            IconButton(
                                onClick = { showCalculatorDialog = true },
                                modifier = Modifier.testTag("ocr_calculator_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = "Open Quick Calculator",
                                    tint = RedesignPalette.accentBlue()
                                )
                            }
                        },
                        isError = amountInput.isBlank() || amountInput == "0",
                        supportingText = if (amountInput.isBlank() || amountInput == "0") {
                            { Text("Please enter a valid amount", color = RedesignPalette.expenseText()) }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RedesignPalette.cardSurface(),
                            unfocusedContainerColor = RedesignPalette.cardSurface(),
                            focusedBorderColor = RedesignPalette.accentBlue(),
                            unfocusedBorderColor = RedesignPalette.cardBorder()
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocus()
                            .testTag("ocr_amount_input_field"),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }

            // 6. Merchant / Description
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (txType == TransactionType.INCOME) "Sender / Description" else "Merchant / Description",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = RedesignPalette.primaryInk()
                    )
                    OutlinedTextField(
                        value = merchant,
                        onValueChange = { merchant = it },
                        placeholder = { Text("e.g. Store name, Zomato, Salary", color = RedesignPalette.secondaryInk()) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = RedesignPalette.accentBlue()
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RedesignPalette.cardSurface(),
                            unfocusedContainerColor = RedesignPalette.cardSurface(),
                            focusedBorderColor = RedesignPalette.accentBlue(),
                            unfocusedBorderColor = RedesignPalette.cardBorder()
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocus()
                            .testTag("ocr_merchant_field"),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }

            // 7. Category Dropdown (for Expense & Income)
            if (txType != TransactionType.TRANSFER && typeFilteredCategories.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Category", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = RedesignPalette.primaryInk())
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val catColor = selectedCategory?.let { parseColorHex(it.colorHex, MoneyMapBlue) } ?: RedesignPalette.accentBlue()
                            Surface(
                                onClick = { showCategoryDropdown = true },
                                shape = RoundedCornerShape(16.dp),
                                color = RedesignPalette.cardSurface(),
                                border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ocr_category_selector")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(catColor.copy(alpha = if (isDark) 0.24f else 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = selectedCategory?.iconName?.let { getCategoryIcon(it) } ?: Icons.Default.Category,
                                            contentDescription = null,
                                            tint = catColor,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = selectedCategory?.name ?: "Other",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedesignPalette.primaryInk(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Choose category",
                                        tint = RedesignPalette.secondaryInk()
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showCategoryDropdown,
                                onDismissRequest = { showCategoryDropdown = false },
                                modifier = Modifier.fillMaxWidth(0.85f)
                            ) {
                                typeFilteredCategories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                cat.name,
                                                fontWeight = if (cat.id == selectedCategoryId) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            selectedCategoryId = cat.id
                                            showCategoryDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8. Account Dropdown (and Destination Account for Transfer)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (txType == TransactionType.TRANSFER) "From Account" else "Account",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = RedesignPalette.primaryInk()
                        )
                        if (accounts.isEmpty()) {
                            Text("No accounts found. Please create an account first.", color = RedesignPalette.expenseText(), fontSize = 12.sp)
                        } else {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    onClick = { showAccountDropdown = true },
                                    shape = RoundedCornerShape(16.dp),
                                    color = RedesignPalette.cardSurface(),
                                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ocr_account_selector")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(RedesignPalette.pastelBlueSurface()),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AccountBalance,
                                                contentDescription = null,
                                                tint = RedesignPalette.accentBlue(),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = selectedAccount?.name ?: "Select Account",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = RedesignPalette.primaryInk(),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Choose account",
                                            tint = RedesignPalette.secondaryInk()
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showAccountDropdown,
                                    onDismissRequest = { showAccountDropdown = false },
                                    modifier = Modifier.fillMaxWidth(0.85f)
                                ) {
                                    accounts.forEach { acc ->
                                        DropdownMenuItem(
                                            text = {
                                                val accSub = buildString {
                                                    append(acc.type.displayName)
                                                    if (acc.accountNumberMasked.isNotBlank()) {
                                                        append(" •••• ${acc.accountNumberMasked.takeLast(4)}")
                                                    }
                                                }
                                                Text(
                                                    "${acc.name} ($accSub)",
                                                    fontWeight = if (acc.id == selectedAccountId) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                selectedAccountId = acc.id
                                                if (selectedToAccountId == acc.id) {
                                                    selectedToAccountId = accounts.firstOrNull { it.id != acc.id }?.id ?: 0L
                                                }
                                                showAccountDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (txType == TransactionType.TRANSFER && accounts.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("To Account (Destination)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = RedesignPalette.primaryInk())
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    onClick = { showToAccountDropdown = true },
                                    shape = RoundedCornerShape(16.dp),
                                    color = RedesignPalette.cardSurface(),
                                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = RedesignPalette.transferText(), modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = selectedToAccount?.name ?: "Select Destination",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = RedesignPalette.primaryInk(),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = RedesignPalette.secondaryInk())
                                    }
                                }
                                DropdownMenu(
                                    expanded = showToAccountDropdown,
                                    onDismissRequest = { showToAccountDropdown = false },
                                    modifier = Modifier.fillMaxWidth(0.85f)
                                ) {
                                    accounts.filter { it.id != selectedAccountId }.forEach { acc ->
                                        DropdownMenuItem(
                                            text = { Text(acc.name) },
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

            // 9. Interactive Date & Time Card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Date & Time", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = RedesignPalette.primaryInk())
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
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = RedesignPalette.accentBlue(),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = formattedDate,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedesignPalette.primaryInk(),
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = { showDatePicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = RedesignPalette.pastelBlueSurface(),
                                    modifier = Modifier.testTag("ocr_date_picker_button")
                                ) {
                                    Text(
                                        text = "Date",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedesignPalette.accentBlue(),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                                Surface(
                                    onClick = { showTimePicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = RedesignPalette.pastelBlueSurface(),
                                    modifier = Modifier.testTag("ocr_time_picker_button")
                                ) {
                                    Text(
                                        text = "Time",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedesignPalette.accentBlue(),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (!extracted.isDateDetected) {
                        Text(
                            text = "Date was not detected — defaulted to now. Tap to change.",
                            fontSize = 11.sp,
                            color = RedesignPalette.secondaryInk()
                        )
                    }
                }
            }

            // 10. UPI Reference ID
            item {
                OutlinedTextField(
                    value = referenceId,
                    onValueChange = { referenceId = it },
                    label = { Text("Reference ID (Optional)") },
                    placeholder = { Text("e.g. 614057380921") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RedesignPalette.cardSurface(),
                        unfocusedContainerColor = RedesignPalette.cardSurface(),
                        focusedBorderColor = RedesignPalette.accentBlue(),
                        unfocusedBorderColor = RedesignPalette.cardBorder()
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus()
                        .testTag("ocr_reference_field"),
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // 11. Note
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
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RedesignPalette.cardSurface(),
                        unfocusedContainerColor = RedesignPalette.cardSurface(),
                        focusedBorderColor = RedesignPalette.accentBlue(),
                        unfocusedBorderColor = RedesignPalette.cardBorder()
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus()
                        .testTag("ocr_note_field"),
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // 12. Optional Extra Receipts Section
            if (pendingReceiptFiles.isNotEmpty()) {
                item {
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
                                receiptEntities = emptyList(),
                                onAddMore = onAddMoreReceipts,
                                onReceiptClick = onReceiptClick,
                                onRemoveReceipt = { index ->
                                    if (index in pendingReceiptFiles.indices) {
                                        val removed = pendingReceiptFiles[index]
                                        val updated = pendingReceiptFiles.toMutableList().apply { removeAt(index) }
                                        onPendingReceiptFilesChange(updated)
                                        ReceiptStorageManager.deleteTempFile(removed)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Sticky Keyboard-Aware Confirm & Save Button
        KeyboardAwareActionBottomBar {
            Button(
                onClick = {
                    if (isSaving) return@Button
                    val paise = CurrencyFormatter.parseInputToPaise(amountInput)
                    if (paise <= 0L) return@Button
                    if (accounts.isEmpty() || selectedAccountId == 0L) return@Button

                    if (duplicateCandidate != null) {
                        showDuplicateConfirmDialog = true
                    } else {
                        submitTransaction()
                    }
                },
                enabled = !isSaving && accounts.isNotEmpty() && amountInput.isNotBlank() && CurrencyFormatter.parseInputToPaise(amountInput) > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_reviewed_transaction"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RedesignPalette.accentBlue(),
                    contentColor = Color.White
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (isSaving) "Saving..." else "Confirm & Save Transaction",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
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
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
                            val updatedCal = Calendar.getInstance().apply {
                                timeInMillis = selectedEpochMillis
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            }
                            selectedEpochMillis = updatedCal.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) { Text("OK", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val currentCal = remember(selectedEpochMillis) { Calendar.getInstance().apply { timeInMillis = selectedEpochMillis } }
        val timePickerState = rememberTimePickerState(
            initialHour = currentCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = currentCal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time", fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updatedCal = Calendar.getInstance().apply {
                            timeInMillis = selectedEpochMillis
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                        }
                        selectedEpochMillis = updatedCal.timeInMillis
                        showTimePicker = false
                    }
                ) { Text("OK", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfStatementImportScreen(
    fileName: String = "Bank Statement",
    fileSizeFormatted: String = "",
    pageCount: Int = 0,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    candidates: List<StatementCandidate>,
    onImportSelected: (List<StatementCandidate>) -> Unit,
    onNavigateToDuplicateResolution: (StatementCandidate) -> Unit,
    onBack: () -> Unit
) {
    val accent = RedesignPalette.accentBlue()
    val candidateList = remember(candidates) { mutableStateListOf(*candidates.toTypedArray()) }
    val selectedCount = candidateList.count { it.isSelected }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            RedesignedScreenTopBar(
                title = "Import Preview",
                onBack = onBack,
                backTestTag = "pdf_import_back_button"
            )
        },
        bottomBar = {
            if (!isLoading && candidateList.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("$selectedCount selected", fontWeight = FontWeight.Bold, color = RedesignPalette.primaryInk())
                            Text("Ready to import", fontSize = 12.sp, color = RedesignPalette.secondaryInk())
                        }

                        Button(
                            onClick = {
                                val selected = candidateList.filter { it.isSelected }
                                if (selected.isNotEmpty()) {
                                    onImportSelected(selected)
                                }
                            },
                            enabled = selectedCount > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("pdf_import_selected_button")
                        ) {
                            Text("Import Selected", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RedesignPalette.screenCanvas())
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    CircularProgressIndicator(color = accent)
                    Text(
                        text = "Reading PDF statement on-device...",
                        fontWeight = FontWeight.Bold,
                        color = RedesignPalette.primaryInk()
                    )
                    Text(
                        text = "Extracting transactions locally with zero cloud upload.",
                        fontSize = 12.sp,
                        color = RedesignPalette.secondaryInk(),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RedesignPalette.screenCanvas())
                    .padding(innerPadding)
                    .padding(horizontal = 18.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Real File Info Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = RedesignPalette.pastelBlueSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder())
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = RedesignPalette.expenseText(), modifier = Modifier.size(34.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(fileName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = RedesignPalette.primaryInk())
                                val metaParts = buildList {
                                    if (pageCount > 0) add("$pageCount page${if (pageCount == 1) "" else "s"}")
                                    if (fileSizeFormatted.isNotBlank()) add(fileSizeFormatted)
                                    add("${candidateList.size} extracted")
                                }
                                Text(metaParts.joinToString(" • "), fontSize = 12.sp, color = RedesignPalette.secondaryInk())
                            }
                        }
                    }
                }

                if (candidateList.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_import_empty_state"),
                            shape = RoundedCornerShape(20.dp),
                            color = RedesignPalette.cardSurface(),
                            border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = RedesignPalette.secondaryInk(),
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "No Transactions Extracted",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                Text(
                                    text = errorMessage ?: "No recognizable transaction rows were found in this PDF statement.",
                                    fontSize = 13.sp,
                                    color = RedesignPalette.secondaryInk(),
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(onClick = onBack, shape = RoundedCornerShape(50)) {
                                    Text("Go Back")
                                }
                            }
                        }
                    }
                } else {
                    items(candidateList, key = { it.tempId }) { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = RedesignPalette.cardSurface(),
                            border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.isSelected,
                                    onCheckedChange = { checked ->
                                        val idx = candidateList.indexOf(item)
                                        if (idx >= 0) {
                                            candidateList[idx] = item.copy(isSelected = checked)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = item.merchantOrDescription,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = RedesignPalette.primaryInk(),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (item.status == CandidateStatus.POSSIBLE_DUPLICATE) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Duplicate",
                                                color = MoneyMapOrange,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MoneyMapOrangeLight)
                                                    .clickable { onNavigateToDuplicateResolution(item) }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${item.dateFormatted} • ${item.categoryName}",
                                        fontSize = 12.sp,
                                        color = RedesignPalette.secondaryInk()
                                    )
                                }

                                val amtFormatted = CurrencyFormatter.formatRupees(item.amountPaise)
                                Text(
                                    text = if (item.transactionType == TransactionType.INCOME) "+$amtFormatted" else "-$amtFormatted",
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.transactionType == TransactionType.INCOME) RedesignPalette.incomeText() else RedesignPalette.expenseText()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
