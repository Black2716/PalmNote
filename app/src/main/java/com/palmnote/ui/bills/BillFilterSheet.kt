package com.palmnote.ui.bills

import androidx.compose.foundation.layout.*
import com.palmnote.domain.model.BillType
import com.palmnote.domain.model.PaymentMethod
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.palmnote.app.R
import com.palmnote.data.db.entity.Bill
import com.palmnote.domain.model.toYuanString
import com.palmnote.ui.components.AppBottomSheet
import com.palmnote.ui.components.CategoryItem
import com.palmnote.ui.components.CategoryPicker
import com.palmnote.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillFilterSheet(
    onDismiss: () -> Unit,
    onApply: (BillFilter) -> Unit,
    currentFilter: BillFilter = BillFilter(),
    expenseCategories: List<CategoryItem> = emptyList(),
    incomeCategories: List<CategoryItem> = emptyList(),
    onManageCategories: ((String) -> Unit)? = null,
    presetOverrides: Map<String, String> = emptyMap(),
    wallets: Map<Long, String> = emptyMap()
) {
    var selectedCategory by remember { mutableStateOf(currentFilter.category) }
    var amountMin by remember { mutableStateOf(currentFilter.amountMin?.toYuanString() ?: "") }
    var amountMax by remember { mutableStateOf(currentFilter.amountMax?.toYuanString() ?: "") }
    var selectedType by remember { mutableStateOf(currentFilter.type) }
    var selectedWalletId by remember { mutableStateOf(currentFilter.walletId) }

    // 切换类型时重置分类选择（避免跨类型残留导致空结果）。
    // 首帧不能重置：否则带着分类筛选重新打开面板时筛选被静默清掉
    val initialType = remember { selectedType }
    LaunchedEffect(selectedType) {
        if (selectedType != initialType) selectedCategory = null
    }

    val applyFilter = {
        onApply(
            BillFilter(
                type = selectedType,
                category = selectedCategory,
                walletId = selectedWalletId,
                amountMin = com.palmnote.domain.model.Money.parse(amountMin)?.cents,
                amountMax = com.palmnote.domain.model.Money.parse(amountMax)?.cents
            )
        )
        onDismiss()
    }
    val actions = BillFilterSheetActions(
        onTypeSelected = { selectedType = it },
        onCategorySelected = { selectedCategory = if (it == selectedCategory) null else it },
        onAmountMinChanged = { amountMin = it },
        onAmountMaxChanged = { amountMax = it },
        onWalletSelected = { selectedWalletId = it },
        onApply = applyFilter,
        onClear = {
            onApply(BillFilter())
            onDismiss()
        }
    )
    val contentState = BillFilterSheetContentState(
        selectedType = selectedType,
        selectedCategory = selectedCategory,
        amountMin = amountMin,
        amountMax = amountMax,
        selectedWalletId = selectedWalletId,
        wallets = wallets,
        hasActiveFilter = currentFilter.isActive
    )
    val contentOptions = BillFilterSheetContentOptions(
        expenseCategories = expenseCategories,
        incomeCategories = incomeCategories,
        onManageCategories = onManageCategories,
        presetOverrides = presetOverrides
    )

    AppBottomSheet(onDismissRequest = onDismiss) {
        BillFilterSheetContent(contentState, contentOptions, actions, onDismiss)
    }
}

private data class BillFilterSheetActions(
    val onTypeSelected: (BillType?) -> Unit,
    val onCategorySelected: (String?) -> Unit,
    val onAmountMinChanged: (String) -> Unit,
    val onAmountMaxChanged: (String) -> Unit,
    val onWalletSelected: (Long?) -> Unit,
    val onApply: () -> Unit,
    val onClear: () -> Unit
)

private data class BillFilterSheetContentState(
    val selectedType: BillType?,
    val selectedCategory: String?,
    val amountMin: String,
    val amountMax: String,
    val selectedWalletId: Long?,
    val wallets: Map<Long, String>,
    val hasActiveFilter: Boolean
)

private data class BillFilterSheetContentOptions(
    val expenseCategories: List<CategoryItem>,
    val incomeCategories: List<CategoryItem>,
    val onManageCategories: ((String) -> Unit)?,
    val presetOverrides: Map<String, String>
)

@Composable
private fun BillFilterSheetContent(
    state: BillFilterSheetContentState,
    options: BillFilterSheetContentOptions,
    actions: BillFilterSheetActions,
    onDismiss: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        BillFilterSheetHeader(onDismiss)
        BillFilterTypeSelector(state.selectedType, actions.onTypeSelected)
        Spacer(modifier = Modifier.height(12.dp))
        BillFilterAccountSelector(state.selectedWalletId, state.wallets, actions.onWalletSelected)
        Spacer(modifier = Modifier.height(12.dp))
        BillFilterAmountFields(state.amountMin, state.amountMax, actions.onAmountMinChanged, actions.onAmountMaxChanged)
        Spacer(modifier = Modifier.height(12.dp))
        if (state.selectedType != BillType.TRANSFER) {
            BillFilterCategorySelector(
                state.selectedType,
                state.selectedCategory,
                options.expenseCategories,
                options.incomeCategories,
                options.onManageCategories,
                options.presetOverrides,
                actions.onCategorySelected
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        BillFilterActionButtons(state.hasActiveFilter, actions.onClear, actions.onApply)
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun BillFilterSheetHeader(onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.bill_filter_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun BillFilterTypeSelector(selectedType: BillType?, onTypeSelected: (BillType?) -> Unit) {
    Text(stringResource(R.string.bill_filter_type), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BillFilterTypeChip(
            type = BillType.EXPENSE,
            selectedType = selectedType,
            label = stringResource(R.string.bill_filter_type_expense),
            color = ExpenseRed,
            onTypeSelected = onTypeSelected
        )
        BillFilterTypeChip(
            type = BillType.INCOME,
            selectedType = selectedType,
            label = stringResource(R.string.bill_filter_type_income),
            color = StatusActive,
            onTypeSelected = onTypeSelected
        )
        BillFilterTypeChip(
            type = BillType.TRANSFER,
            selectedType = selectedType,
            label = stringResource(R.string.bill_transfer),
            color = InfoBlue,
            onTypeSelected = onTypeSelected
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun BillFilterTypeChip(
    type: BillType,
    selectedType: BillType?,
    label: String,
    color: Color,
    onTypeSelected: (BillType?) -> Unit
) {
    FilterChip(
        selected = selectedType == type,
        onClick = { onTypeSelected(if (selectedType == type) null else type) },
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Transparent,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = color.copy(alpha = 0.15f),
            selectedLabelColor = color,
            selectedLeadingIconColor = color
        )
    )
}

@Composable
private fun BillFilterAccountSelector(
    selectedWalletId: Long?,
    wallets: Map<Long, String>,
    onWalletSelected: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val allAccountsLabel = stringResource(R.string.bill_filter_all_accounts)
    val unavailableAccountLabel = stringResource(R.string.bill_filter_account_unavailable)
    val selectedAccountLabel = selectedWalletId?.let { wallets[it] ?: unavailableAccountLabel } ?: allAccountsLabel

    Text(stringResource(R.string.bill_filter_account), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
    Text(
        text = stringResource(R.string.bill_filter_account_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(8.dp))
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth().testTag("bill_filter_account_dropdown")
        ) {
            Text(selectedAccountLabel)
            Spacer(modifier = Modifier.weight(1f))
            Text("▾")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 280.dp)
        ) {
            DropdownMenuItem(
                text = { Text(allAccountsLabel) },
                onClick = {
                    onWalletSelected(null)
                    expanded = false
                },
                modifier = Modifier.testTag("bill_filter_all_accounts")
            )
            wallets.forEach { (walletId, walletName) ->
                DropdownMenuItem(
                    text = { Text(walletName) },
                    onClick = {
                        onWalletSelected(walletId)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun BillFilterAmountFields(
    amountMin: String,
    amountMax: String,
    onAmountMinChanged: (String) -> Unit,
    onAmountMaxChanged: (String) -> Unit
) {
    Text(stringResource(R.string.bill_filter_amount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = amountMin,
            onValueChange = onAmountMinChanged,
            label = { Text(stringResource(R.string.bill_filter_amount_min)) },
            modifier = Modifier.weight(1f),
            singleLine = true
        )
        OutlinedTextField(
            value = amountMax,
            onValueChange = onAmountMaxChanged,
            label = { Text(stringResource(R.string.bill_filter_amount_max)) },
            modifier = Modifier.weight(1f),
            singleLine = true
        )
    }
}

@Composable
private fun BillFilterCategorySelector(
    selectedType: BillType?,
    selectedCategory: String?,
    expenseCategories: List<CategoryItem>,
    incomeCategories: List<CategoryItem>,
    onManageCategories: ((String) -> Unit)?,
    presetOverrides: Map<String, String>,
    onCategorySelected: (String?) -> Unit
) {
    val context = LocalContext.current
    val categories = if (selectedType == BillType.INCOME) incomeCategories else expenseCategories
    val categoryType = if (selectedType == BillType.INCOME) "BILL_INCOME" else "BILL_EXPENSE"

    Text(stringResource(R.string.bill_filter_category), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
    Spacer(modifier = Modifier.height(8.dp))
    CategoryPicker(
        selected = selectedCategory ?: "",
        onSelected = onCategorySelected,
        categories = categories,
        rows = 3,
        columns = 5,
        onManageCategories = onManageCategories?.let { { it(categoryType) } },
        getDisplayName = { resolvePresetCategoryName(presetOverrides, it, (selectedType ?: BillType.EXPENSE).value, context) }
    )
}

@Composable
private fun BillFilterActionButtons(hasActiveFilter: Boolean, onClear: () -> Unit, onApply: () -> Unit) {
    if (hasActiveFilter) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onClear,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.bill_filter_clear), fontWeight = FontWeight.Medium)
            }
            Button(
                onClick = onApply,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.bill_filter_apply), fontWeight = FontWeight.Bold)
            }
        }
    } else {
        Button(
            onClick = onApply,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(stringResource(R.string.bill_filter_apply), fontWeight = FontWeight.Bold)
        }
    }
}

@Stable
data class BillFilter(
    val type: BillType? = null,
    val category: String? = null,
    val paymentMethod: PaymentMethod? = null,
    val amountMin: Long? = null, // 金额（分）
    val amountMax: Long? = null, // 金额（分）
    val walletId: Long? = null
) {
    val isActive: Boolean
        get() = type != null || category != null || paymentMethod != null || amountMin != null || amountMax != null || walletId != null

    /** 空账户表示不筛选；选定账户只匹配对应账户的收支，排除转账。 */
    fun matchesAccount(bill: Bill): Boolean =
        walletId == null || (bill.type != BillType.TRANSFER && bill.walletId == walletId)

    fun matchesBill(bill: Bill): Boolean =
        (type == null || bill.type == type) &&
            (category == null || bill.category == category) &&
            (paymentMethod == null || bill.paymentMethod == paymentMethod) &&
            (amountMin == null || bill.amount >= amountMin) &&
            (amountMax == null || bill.amount <= amountMax) &&
            matchesAccount(bill)
}
