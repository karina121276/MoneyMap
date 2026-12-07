package com.thecorporatedeveloper.moneymap.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thecorporatedeveloper.moneymap.core.model.TransactionType
import com.thecorporatedeveloper.moneymap.data.entity.CategoryEntity
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import com.thecorporatedeveloper.moneymap.ui.components.*
import com.thecorporatedeveloper.moneymap.ui.theme.*

private enum class CategoryFilterOption(val label: String, val tag: String) {
    ALL("All", "category_filter_all"),
    FAVOURITES("Favourites", "category_filter_favourites"),
    CUSTOM("Custom", "category_filter_custom"),
    SYSTEM("System", "category_filter_system")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagementScreen(
    categories: List<CategoryEntity>,
    transactions: List<TransactionEntity>,
    onBack: () -> Unit,
    onAddCategory: (CategoryEntity) -> Unit,
    onUpdateCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity, Long?) -> Unit,
    onArchiveCategory: (Long) -> Unit,
    onToggleFavoriteCategory: (CategoryEntity) -> Unit = {},
    onMakeAllCategoriesFavorite: () -> Unit = {},
    onRemoveAllCategoriesFromFavorites: () -> Unit = {}
) {
    val isDark = isMoneyMapDarkTheme()
    val accent = RedesignPalette.accentBlue()

    var selectedTab by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedFilter by remember { mutableStateOf(CategoryFilterOption.ALL) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var categoryToDelete by remember { mutableStateOf<CategoryEntity?>(null) }
    var deleteTxCount by remember { mutableStateOf(0) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showMakeAllFavConfirm by remember { mutableStateOf(false) }
    var showRemoveAllFavConfirm by remember { mutableStateOf(false) }

    val activeCategories = remember(categories) { categories.filter { !it.isArchived } }
    val expenseCount = remember(activeCategories) { activeCategories.count { it.type == TransactionType.EXPENSE } }
    val incomeCount = remember(activeCategories) { activeCategories.count { it.type == TransactionType.INCOME } }

    val tabCategories = remember(activeCategories, selectedTab) {
        activeCategories.filter { it.type == selectedTab }.sortedBy { it.name.lowercase() }
    }

    val filteredCategories = remember(tabCategories, selectedFilter) {
        when (selectedFilter) {
            CategoryFilterOption.ALL -> tabCategories
            CategoryFilterOption.FAVOURITES -> tabCategories.filter { it.isFavorite }
            CategoryFilterOption.CUSTOM -> tabCategories.filter { it.isCustom }
            CategoryFilterOption.SYSTEM -> tabCategories.filter { !it.isCustom }
        }
    }

    val sectionLabel = if (selectedTab == TransactionType.EXPENSE) {
        "Expense Categories (${filteredCategories.size})"
    } else {
        "Income Categories (${filteredCategories.size})"
    }

    Scaffold(
        containerColor = RedesignPalette.screenCanvas(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        topBar = {
            RedesignedScreenTopBar(
                title = "Categories",
                onBack = onBack,
                backTestTag = "categories_back_button",
                actions = {
                    IconButton(
                        onClick = {
                            editingCategory = null
                            showAddEditDialog = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("add_category_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Category",
                            tint = accent
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("categories_more_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Category Options",
                                tint = RedesignPalette.primaryInk()
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Make All Categories Favourite") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B)
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showMakeAllFavConfirm = true
                                },
                                modifier = Modifier.testTag("menu_make_all_categories_favourite")
                            )
                            DropdownMenuItem(
                                text = { Text("Remove All Categories from Favourites") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.StarOutline,
                                        contentDescription = null,
                                        tint = RedesignPalette.secondaryInk()
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showRemoveAllFavConfirm = true
                                },
                                modifier = Modifier.testTag("menu_remove_all_categories_favourites")
                            )
                        }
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
            // 1. Segmented Expense / Income Tabs
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RedesignPalette.cardSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CategoryTypeSegmentTab(
                            label = "Expense ($expenseCount)",
                            isSelected = selectedTab == TransactionType.EXPENSE,
                            onClick = { selectedTab = TransactionType.EXPENSE },
                            testTag = "category_tab_expense",
                            modifier = Modifier.weight(1f)
                        )
                        CategoryTypeSegmentTab(
                            label = "Income ($incomeCount)",
                            isSelected = selectedTab == TransactionType.INCOME,
                            onClick = { selectedTab = TransactionType.INCOME },
                            testTag = "category_tab_income",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. Filter Pills: All, Favourites, Custom, System
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryFilterOption.entries.forEach { filter ->
                        val isSel = selectedFilter == filter
                        val chipBg = when {
                            isSel && filter == CategoryFilterOption.ALL -> RedesignPalette.pastelGreenSurface()
                            isSel -> RedesignPalette.pastelBlueSurface()
                            else -> RedesignPalette.cardSurface()
                        }
                        val chipBorder = when {
                            isSel && filter == CategoryFilterOption.ALL -> RedesignPalette.incomeText()
                            isSel -> accent
                            else -> RedesignPalette.cardBorder()
                        }
                        val chipTextColor = when {
                            isSel && filter == CategoryFilterOption.ALL -> RedesignPalette.incomeText()
                            isSel -> accent
                            else -> RedesignPalette.primaryInk()
                        }
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = RoundedCornerShape(50),
                            color = chipBg,
                            border = BorderStroke(if (isSel) 1.5.dp else 1.dp, chipBorder),
                            modifier = Modifier.testTag(filter.tag)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                when (filter) {
                                    CategoryFilterOption.FAVOURITES -> Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    CategoryFilterOption.CUSTOM -> Icon(
                                        Icons.Default.LocalOffer,
                                        contentDescription = null,
                                        tint = RedesignPalette.transferText(),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    CategoryFilterOption.SYSTEM -> Icon(
                                        Icons.Default.Inventory2,
                                        contentDescription = null,
                                        tint = RedesignPalette.transferText(),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    CategoryFilterOption.ALL -> Unit
                                }
                                Text(
                                    text = filter.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                    color = chipTextColor
                                )
                            }
                        }
                    }
                }
            }

            // 3. Organize Your Spending Pastel Banner
            item {
                RedesignedPromoBanner(
                    title = "Organize Your Spending\nwith Categories \u2728",
                    subtitle = "Create, customize and mark favourite categories for faster entry.",
                    gradientColors = if (isDark) {
                        listOf(Color(0xFF211C3B), Color(0xFF142442))
                    } else {
                        listOf(Color(0xFFF3EEFF), Color(0xFFEAF3FF))
                    },
                    borderColor = RedesignPalette.pastelPurpleBorder(),
                    illustration = { CategoriesBoxIllustration() },
                    illustrationOnStart = true,
                    testTag = "categories_hero_banner"
                )
            }

            // 4. Category Section Header
            item {
                Text(
                    text = sectionLabel,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RedesignPalette.primaryInk(),
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .testTag("categories_section_header")
                )
            }

            // 5. Category Rows or Empty State
            if (filteredCategories.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("categories_empty_state"),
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
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = null,
                                tint = RedesignPalette.secondaryInk().copy(alpha = 0.6f),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = when (selectedFilter) {
                                    CategoryFilterOption.FAVOURITES -> "No favourite categories yet"
                                    CategoryFilterOption.CUSTOM -> "No custom categories yet"
                                    CategoryFilterOption.SYSTEM -> "No system categories found"
                                    CategoryFilterOption.ALL -> "No categories found"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = RedesignPalette.primaryInk()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when (selectedFilter) {
                                    CategoryFilterOption.FAVOURITES -> "Tap the star icon on any category to mark it as favourite."
                                    CategoryFilterOption.CUSTOM -> "Tap '+' above to create a custom category."
                                    else -> "Tap '+' above to add a category."
                                },
                                fontSize = 12.sp,
                                color = RedesignPalette.secondaryInk()
                            )
                        }
                    }
                }
            } else {
                items(filteredCategories, key = { it.id }) { category ->
                    val catColor = parseColorHex(category.colorHex, accent)
                    val isDefaultOther = category.name.equals("Other", ignoreCase = true) && !category.isCustom

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_row_${category.id}"),
                        shape = RoundedCornerShape(18.dp),
                        color = RedesignPalette.cardSurface(),
                        border = BorderStroke(1.dp, RedesignPalette.cardBorder()),
                        shadowElevation = if (isDark) 0.dp else 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Icon Circle
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(catColor.copy(alpha = if (isDark) 0.22f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = getCategoryIcon(category.iconName),
                                    contentDescription = category.name,
                                    tint = catColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Title + Custom/System & Favourite Tags
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = RedesignPalette.primaryInk(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = if (category.isCustom) "Custom" else "System",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = RedesignPalette.secondaryInk()
                                    )
                                    if (category.isFavorite) {
                                        Text(
                                            text = "•",
                                            fontSize = 12.sp,
                                            color = RedesignPalette.secondaryInk()
                                        )
                                        Text(
                                            text = "Favourite",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFD97706)
                                        )
                                    }
                                }
                            }

                            // Star Favorite Toggle
                            IconButton(
                                onClick = { onToggleFavoriteCategory(category) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("toggle_fav_cat_${category.id}")
                            ) {
                                Icon(
                                    imageVector = if (category.isFavorite) Icons.Default.Star else Icons.Default.StarOutline,
                                    contentDescription = if (category.isFavorite) "Remove from favourites" else "Mark as favourite",
                                    tint = if (category.isFavorite) Color(0xFFF59E0B) else RedesignPalette.secondaryInk(),
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            // Edit Button
                            IconButton(
                                onClick = {
                                    editingCategory = category
                                    showAddEditDialog = true
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("edit_cat_${category.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit ${category.name}",
                                    tint = RedesignPalette.primaryInk(),
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            // Delete Button (Safe delete check; protect system default "Other")
                            if (!isDefaultOther) {
                                IconButton(
                                    onClick = {
                                        deleteTxCount = transactions.count { it.categoryId == category.id }
                                        categoryToDelete = category
                                    },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("delete_cat_${category.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete ${category.name}",
                                        tint = RedesignPalette.expenseText(),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Category Dialog
    if (showAddEditDialog) {
        AddEditCategoryDialog(
            initialCategory = editingCategory,
            defaultType = selectedTab,
            existingCategories = categories,
            onDismiss = { showAddEditDialog = false },
            onSave = { cat ->
                if (editingCategory == null) {
                    onAddCategory(cat)
                } else {
                    onUpdateCategory(cat)
                }
                showAddEditDialog = false
            }
        )
    }

    // Safe Delete / Reassign / Archive Dialog
    if (categoryToDelete != null) {
        val cat = categoryToDelete!!
        val replacementOptions = categories.filter { it.type == cat.type && it.id != cat.id && !it.isArchived }
        var selectedReassignId by remember(cat) { mutableStateOf(replacementOptions.firstOrNull()?.id) }

        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Delete '${cat.name}'?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (deleteTxCount > 0) {
                        Text(
                            text = "This category is used in $deleteTxCount transaction${if (deleteTxCount > 1) "s" else ""}. You can archive it or reassign existing transactions before deleting.",
                            fontSize = 13.sp
                        )
                        if (replacementOptions.isNotEmpty()) {
                            Text("Reassign transactions to:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                replacementOptions.take(5).forEach { opt ->
                                    val isSel = selectedReassignId == opt.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedReassignId = opt.id }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = isSel, onClick = { selectedReassignId = opt.id })
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(opt.name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    } else {
                        Text("This category has no linked transactions and can be safely deleted.")
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (deleteTxCount > 0) {
                        OutlinedButton(
                            onClick = {
                                onArchiveCategory(cat.id)
                                categoryToDelete = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("archive_category_confirm_button")
                        ) {
                            Text("Archive")
                        }
                    }
                    Button(
                        onClick = {
                            onDeleteCategory(cat, if (deleteTxCount > 0) selectedReassignId else null)
                            categoryToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MoneyMapRed),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("delete_category_confirm_button")
                    ) {
                        Text(if (deleteTxCount > 0) "Reassign & Delete" else "Delete", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Confirm Make All Categories Favourite
    if (showMakeAllFavConfirm) {
        AlertDialog(
            onDismissRequest = { showMakeAllFavConfirm = false },
            title = { Text("Make All Categories Favourite?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "All existing Expense and Income categories will be marked as favourite and will appear in quick selection on the Add Transaction screen."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMakeAllCategoriesFavorite()
                        showMakeAllFavConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_make_all_fav_button")
                ) {
                    Text("Confirm", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMakeAllFavConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Confirm Remove All Categories from Favourites
    if (showRemoveAllFavConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveAllFavConfirm = false },
            title = { Text("Remove All Categories from Favourites?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "All Expense and Income categories will be removed from favourites. Your categories and saved transactions will remain intact."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveAllCategoriesFromFavorites()
                        showRemoveAllFavConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoneyMapRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_remove_all_fav_button")
                ) {
                    Text("Confirm", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveAllFavConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CategoryTypeSegmentTab(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val accent = RedesignPalette.accentBlue()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) accent else Color.Transparent,
        modifier = modifier
            .height(42.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else RedesignPalette.primaryInk(),
                maxLines = 1
            )
        }
    }
}

@Composable
fun AddEditCategoryDialog(
    initialCategory: CategoryEntity?,
    defaultType: TransactionType,
    existingCategories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (CategoryEntity) -> Unit
) {
    val accent = RedesignPalette.accentBlue()
    var name by remember { mutableStateOf(initialCategory?.name ?: "") }
    var type by remember { mutableStateOf(initialCategory?.type ?: defaultType) }
    var selectedIcon by remember { mutableStateOf(initialCategory?.iconName ?: "category") }
    var selectedColor by remember { mutableStateOf(initialCategory?.colorHex ?: "#1E56F0") }
    var isFavorite by remember { mutableStateOf(initialCategory?.isFavorite ?: false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val iconOptions = listOf(
        "restaurant", "shopping_bag", "directions_car", "bolt", "movie",
        "local_hospital", "shopping_cart", "school", "home", "subscriptions",
        "payments", "business_center", "card_giftcard", "trending_up", "atm", "category"
    )
    val colorOptions = listOf(
        "#1E56F0", "#10B981", "#EF4444", "#F59E0B",
        "#8B5CF6", "#EC4899", "#06B6D4", "#64748B"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialCategory == null) "Add Category" else "Edit Category",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Groceries, Rent") },
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { err -> { Text(err, color = MoneyMapRed) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )

                // Type selector (only changeable for new categories)
                if (initialCategory == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = type == TransactionType.EXPENSE,
                            onClick = { type = TransactionType.EXPENSE },
                            label = { Text("Expense") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = type == TransactionType.INCOME,
                            onClick = { type = TransactionType.INCOME },
                            label = { Text("Income") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Favourite Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                        Text("Mark as Favourite", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
                }

                // Color Row
                Text("Color", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    colorOptions.forEach { hex ->
                        val col = parseColorHex(hex)
                        val isSel = selectedColor.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (isSel) 2.5.dp else 0.dp,
                                    color = if (isSel) RedesignPalette.primaryInk() else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSel) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                // Icon Row
                Text("Icon", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeCol = parseColorHex(selectedColor, accent)
                    iconOptions.forEach { iconKey ->
                        val isSel = selectedIcon == iconKey
                        Surface(
                            onClick = { selectedIcon = iconKey },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSel) activeCol.copy(alpha = 0.16f) else RedesignPalette.cardSurface(),
                            border = BorderStroke(
                                if (isSel) 1.5.dp else 1.dp,
                                if (isSel) activeCol else RedesignPalette.cardBorder()
                            ),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = getCategoryIcon(iconKey),
                                    contentDescription = iconKey,
                                    tint = if (isSel) activeCol else RedesignPalette.secondaryInk(),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isBlank()) {
                        errorMsg = "Category name is required"
                        return@Button
                    }
                    val duplicate = existingCategories.any {
                        !it.isArchived &&
                            it.type == type &&
                            it.name.equals(trimmed, ignoreCase = true) &&
                            it.id != initialCategory?.id
                    }
                    if (duplicate) {
                        errorMsg = "A category with this name already exists"
                        return@Button
                    }
                    val result = (initialCategory ?: CategoryEntity(
                        name = trimmed,
                        type = type,
                        iconName = selectedIcon,
                        colorHex = selectedColor,
                        isCustom = true,
                        isFavorite = isFavorite
                    )).copy(
                        name = trimmed,
                        iconName = selectedIcon,
                        colorHex = selectedColor,
                        isFavorite = isFavorite
                    )
                    onSave(result)
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("save_category_dialog_button")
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
