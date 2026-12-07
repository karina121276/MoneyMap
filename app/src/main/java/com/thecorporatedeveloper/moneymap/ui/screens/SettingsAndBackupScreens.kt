package com.thecorporatedeveloper.moneymap.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thecorporatedeveloper.moneymap.BuildConfig
import com.thecorporatedeveloper.moneymap.core.model.CurrencyFormatter
import com.thecorporatedeveloper.moneymap.core.model.CurrencyRepository
import com.thecorporatedeveloper.moneymap.data.preferences.UserPreferences
import com.thecorporatedeveloper.moneymap.ui.components.*
import com.thecorporatedeveloper.moneymap.ui.theme.*

const val MONEYMAP_YOUTUBE_URL = "https://youtube.com/@thecorporatedeveloper-yt?si=C8TMVT9e4umO6Af3"
const val MONEYMAP_SUPPORT_EMAIL = "thecorporatedeveloper@gmail.com"
const val MONEYMAP_PRIVACY_POLICY_URL =
    "https://doc-hosting.flycricket.io/moneymap-privacy-policy/01d50b25-5834-403b-be59-1c0967a0c3d4/privacy"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onSetThemeMode: (String) -> Unit,
    onSetAccentColor: (String) -> Unit = {},
    onSetNotificationTime: (Int, Int) -> Unit = { _, _ -> },
    onNavigateToCategories: () -> Unit = {},
    onNavigateToBackup: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToWidgetSettings: () -> Unit = {},
    onSetQuickAmounts: (List<Long>) -> Unit = {},
    onNavigateToCurrency: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isDark = isMoneyMapDarkTheme()
    val accent = RedesignPalette.accentBlue()
    val currentAccentSwatch = parseColorHex(preferences.accentColorHex, MoneyMapBlue)
    val currentCurr = remember(preferences.currency) { CurrencyRepository.getCurrency(preferences.currency) }

    var showQuickAmountsDialog by remember { mutableStateOf(false) }
    var showAccentDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            RedesignedScreenTopBar(
                title = "Settings",
                onBack = onBack,
                backTestTag = "settings_back_button"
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
            // 1. Personalize Hero Banner (Gear illustration on start)
            item {
                RedesignedPromoBanner(
                    title = "Personalize Your MoneyMap \u2728",
                    subtitle = "Customize the app, secure your data and make it yours.",
                    gradientColors = if (isDark) {
                        listOf(Color(0xFF1F1B3A), Color(0xFF142442))
                    } else {
                        listOf(Color(0xFFF3EEFF), Color(0xFFEAF3FF))
                    },
                    borderColor = RedesignPalette.pastelPurpleBorder(),
                    illustration = { SettingsGearIllustration() },
                    illustrationOnStart = true,
                    testTag = "settings_hero_banner"
                )
            }

            // 2. Appearance Section
            item {
                Text(
                    text = "Appearance",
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
                        // Theme Mode segmented pill row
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
                                    imageVector = Icons.Default.DarkMode,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Theme Mode",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                Text(
                                    text = "Light, Dark or System",
                                    fontSize = 12.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))

                            // Compact Light / Dark / System Segmented Control
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF1F5FB),
                                border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                            ) {
                                Row(
                                    modifier = Modifier.padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(
                                        Triple("LIGHT", Icons.Default.LightMode, "theme_mode_light"),
                                        Triple("DARK", Icons.Default.DarkMode, "theme_mode_dark"),
                                        Triple("SYSTEM", Icons.Default.Smartphone, "theme_mode_system")
                                    ).forEach { (mode, icon, tag) ->
                                        val isSel = preferences.themeMode.equals(mode, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .size(width = 36.dp, height = 32.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(if (isSel) accent else Color.Transparent)
                                                .clickable { onSetThemeMode(mode) }
                                                .testTag(tag),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = "$mode theme",
                                                tint = if (isSel) Color.White else RedesignPalette.secondaryInk(),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                        )

                        // Accent Color Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAccentDialog = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("accent_color_row"),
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
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = "Accent Color",
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Accent Color",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = RedesignPalette.primaryInk()
                                )
                                Text(
                                    text = accentColorDisplayName(preferences.accentColorHex),
                                    fontSize = 12.sp,
                                    color = RedesignPalette.secondaryInk()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(currentAccentSwatch)
                                    .border(1.dp, RedesignPalette.cardBorder(), RoundedCornerShape(7.dp))
                            )
                        }
                    }
                }
            }

            // 3. Manage Section
            item {
                Text(
                    text = "Manage",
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
                            icon = Icons.Default.CurrencyExchange,
                            iconTint = accent,
                            iconBg = RedesignPalette.pastelBlueSurface(),
                            title = "Currency",
                            subtitle = "${currentCurr.name} (${currentCurr.symbol} ${currentCurr.code})",
                            onClick = onNavigateToCurrency,
                            testTag = "settings_currency_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                        )
                        RedesignedActionListRow(
                            icon = Icons.Default.GridView,
                            iconTint = accent,
                            iconBg = RedesignPalette.pastelBlueSurface(),
                            title = "Category Management",
                            subtitle = "Add, edit and organize categories",
                            onClick = onNavigateToCategories,
                            testTag = "settings_categories_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                        )
                        RedesignedActionListRow(
                            icon = Icons.Default.Bolt,
                            iconTint = Color(0xFFF59E0B),
                            iconBg = RedesignPalette.pastelPeachSurface(),
                            title = "Quick Amount Buttons",
                            subtitle = preferences.quickAmountsList.joinToString(", ") {
                                "${currentCurr.symbol}$it"
                            },
                            onClick = { showQuickAmountsDialog = true },
                            testTag = "settings_quick_amounts_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                        )
                        RedesignedActionListRow(
                            icon = Icons.Default.CloudSync,
                            iconTint = accent,
                            iconBg = RedesignPalette.pastelBlueSurface(),
                            title = "Backup & Restore",
                            subtitle = "Export or import your data",
                            onClick = onNavigateToBackup,
                            testTag = "settings_backup_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                        )
                        RedesignedActionListRow(
                            icon = Icons.Default.Shield,
                            iconTint = RedesignPalette.transferText(),
                            iconBg = RedesignPalette.pastelPurpleSurface(),
                            title = "App Lock & Security",
                            subtitle = "PIN and biometric protection",
                            onClick = onNavigateToPrivacy,
                            testTag = "settings_security_row"
                        )
                    }
                }
            }

            // 4. Support & Info Section
            item {
                Text(
                    text = "Support & Info",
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
                            icon = Icons.Default.PlayCircleFilled,
                            iconTint = Color(0xFFDC2626),
                            iconBg = RedesignPalette.pastelPinkSurface(),
                            title = "YouTube",
                            subtitle = "The Corporate Developer",
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(MONEYMAP_YOUTUBE_URL))
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    Toast.makeText(context, "No browser available to open YouTube", Toast.LENGTH_SHORT).show()
                                }
                            },
                            testTag = "settings_youtube_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = RedesignPalette.cardBorder().copy(alpha = 0.7f)
                        )
                        RedesignedActionListRow(
                            icon = Icons.Default.HelpOutline,
                            iconTint = accent,
                            iconBg = RedesignPalette.pastelBlueSurface(),
                            title = "Help & Support / FAQ",
                            subtitle = "FAQs, privacy info & email support",
                            onClick = { showSupportDialog = true },
                            testTag = "settings_support_row"
                        )
                    }
                }
            }

            // Subtle Footer with Real BuildConfig Version
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "MoneyMap v${BuildConfig.VERSION_NAME}",
                        fontWeight = FontWeight.Bold,
                        color = RedesignPalette.secondaryInk(),
                        fontSize = 13.sp,
                        modifier = Modifier.testTag("settings_version_text")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Offline-first Personal Finance  •  Track  •  Plan  •  Grow",
                        color = RedesignPalette.secondaryInk().copy(alpha = 0.8f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    // Accent Color Picker Dialog
    if (showAccentDialog) {
        AlertDialog(
            onDismissRequest = { showAccentDialog = false },
            title = { Text("Choose Accent Color", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Select your primary highlight color across MoneyMap.",
                        fontSize = 13.sp,
                        color = RedesignPalette.secondaryInk()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MoneyMapAccentOptions.forEach { option ->
                        val isSel = preferences.accentColorHex.equals(option.hex, ignoreCase = true)
                        Surface(
                            onClick = {
                                onSetAccentColor(option.hex)
                                showAccentDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) option.previewColor.copy(alpha = 0.12f) else RedesignPalette.cardSurface(),
                            border = BorderStroke(
                                if (isSel) 1.5.dp else 1.dp,
                                if (isSel) option.previewColor else RedesignPalette.cardBorder()
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("accent_option_${option.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(option.previewColor)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = option.name,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = RedesignPalette.primaryInk(),
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = option.previewColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccentDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Help & Support / FAQ Dialog (includes Support Email, Privacy Policy & About info)
    if (showSupportDialog) {
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Help & Support / FAQ", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. How do I backup my financial data?\nGo to Settings > Backup & Restore to export a ZIP package (with receipts) or lightweight JSON file.",
                        fontSize = 13.sp
                    )
                    Text(
                        text = "2. Where is my data stored?\n100% locally on your device. No accounts, no bank logins, and no cloud uploads.",
                        fontSize = 13.sp
                    )
                    Text(
                        text = "3. What if I forget my App Lock PIN?\nPINs are stored using a salted PBKDF2 hash on-device. Keep a backup before resetting app storage.",
                        fontSize = 13.sp
                    )
                    HorizontalDivider(color = RedesignPalette.cardBorder())
                    Text(
                        text = "Support Email: $MONEYMAP_SUPPORT_EMAIL",
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:$MONEYMAP_SUPPORT_EMAIL")
                                    putExtra(Intent.EXTRA_SUBJECT, "MoneyMap App - Support Request")
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    Toast.makeText(context, "No email application installed", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(vertical = 4.dp)
                            .testTag("support_email_link")
                    )
                    Text(
                        text = "Read Privacy Policy",
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(MONEYMAP_PRIVACY_POLICY_URL))
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    Toast.makeText(context, "No browser available to open Privacy Policy", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(vertical = 4.dp)
                    )
                    Text(
                        text = "MoneyMap v${BuildConfig.VERSION_NAME} • By The Corporate Developer",
                        fontSize = 11.sp,
                        color = RedesignPalette.secondaryInk()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSupportDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showQuickAmountsDialog) {
        QuickAmountsConfigDialog(
            currentAmounts = preferences.quickAmountsList,
            onDismiss = { showQuickAmountsDialog = false },
            onSave = { updatedList ->
                onSetQuickAmounts(updatedList)
                showQuickAmountsDialog = false
            }
        )
    }
}

@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    RedesignedActionListRow(
        icon = icon,
        iconTint = RedesignPalette.accentBlue(),
        iconBg = RedesignPalette.pastelBlueSurface(),
        title = title,
        subtitle = subtitle,
        onClick = onClick
    )
}

@Composable
fun QuickAmountsConfigDialog(
    currentAmounts: List<Long>,
    onDismiss: () -> Unit,
    onSave: (List<Long>) -> Unit
) {
    val accent = RedesignPalette.accentBlue()
    val sym = remember {
        CurrencyRepository.getCurrency(CurrencyFormatter.getActiveCurrency()).symbol
    }
    var amounts by remember { mutableStateOf(currentAmounts) }
    var newAmountText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Amount Buttons", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Configure presets shown under the transaction amount field. Add, reorder, or delete amounts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RedesignPalette.secondaryInk()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newAmountText,
                        onValueChange = {
                            newAmountText = it.filter { ch -> ch.isDigit() }
                            errorText = null
                        },
                        label = { Text("Amount ($sym)") },
                        placeholder = { Text("e.g. 250") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_quick_amount_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Button(
                        onClick = {
                            val parsed = newAmountText.toLongOrNull()
                            if (parsed == null || parsed <= 0L) {
                                errorText = "Enter an amount > 0"
                            } else if (amounts.contains(parsed)) {
                                errorText = "$sym$parsed already exists"
                            } else {
                                amounts = amounts + parsed
                                newAmountText = ""
                                errorText = null
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier.testTag("add_quick_amount_button")
                    ) {
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }

                errorText?.let {
                    Text(text = it, color = MoneyMapRed, fontSize = 12.sp)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (amounts.isEmpty()) {
                        Text(
                            text = "No quick amounts set",
                            style = MaterialTheme.typography.bodySmall,
                            color = RedesignPalette.secondaryInk(),
                            modifier = Modifier.padding(8.dp)
                        )
                    } else {
                        amounts.forEachIndexed { index, amt ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RedesignPalette.cardSurface(),
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$sym$amt",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (index > 0) {
                                                val mutable = amounts.toMutableList()
                                                val item = mutable.removeAt(index)
                                                mutable.add(index - 1, item)
                                                amounts = mutable
                                            }
                                        },
                                        enabled = index > 0,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (index < amounts.size - 1) {
                                                val mutable = amounts.toMutableList()
                                                val item = mutable.removeAt(index)
                                                mutable.add(index + 1, item)
                                                amounts = mutable
                                            }
                                        },
                                        enabled = index < amounts.size - 1,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (amounts.size > 1) {
                                                amounts = amounts.toMutableList().also { it.removeAt(index) }
                                            } else {
                                                errorText = "Keep at least one quick amount"
                                            }
                                        },
                                        enabled = amounts.size > 1,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = if (amounts.size > 1) MoneyMapRed else Color.LightGray,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                TextButton(
                    onClick = {
                        amounts = listOf(100L, 500L, 1000L, 2000L, 5000L)
                        errorText = null
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset to Defaults (100, 500, 1000, 2000, 5000)", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(amounts) },
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("save_quick_amounts_button")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
