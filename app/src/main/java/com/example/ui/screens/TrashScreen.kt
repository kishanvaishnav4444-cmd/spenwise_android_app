package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserBankEntity
import com.example.domain.model.DateFormatOption
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.ui.components.BankEmblemForKey
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    deletedTransactions: List<TransactionEntity>,
    categoriesById: Map<Long, CategoryEntity>,
    knownBanks: List<UserBankEntity>,
    dateFormat: DateFormatOption,
    onBack: () -> Unit,
    onRestore: (TransactionEntity) -> Unit,
    onDeletePermanently: (TransactionEntity) -> Unit,
    onEmptyTrash: () -> Unit
) {
    var pendingPermanentDelete by remember { mutableStateOf<TransactionEntity?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var visibleCount by remember { mutableIntStateOf(20) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Column {
                        Text("Trash / Bin", style = MaterialTheme.typography.titleLarge)
                        if (deletedTransactions.isNotEmpty()) {
                            Text(
                                text = "${deletedTransactions.size} deleted item${if (deletedTransactions.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("trash_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (deletedTransactions.isNotEmpty()) {
                        IconButton(
                            onClick = { showEmptyTrashConfirm = true },
                            modifier = Modifier.testTag("empty_trash_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = "Empty trash",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (deletedTransactions.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                EmptyLedgerCard(
                    title = "Trash is empty",
                    subtitle = "Deleted transactions move here first so you can restore them anytime or remove them permanently.",
                    showIllustration = false
                )
            }
        } else {
            val shownItems = remember(deletedTransactions, visibleCount) { deletedTransactions.take(visibleCount) }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Items in Trash are excluded from your totals, budgets, analytics, reports, and home widget until restored.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                items(shownItems, key = { it.id }) { tx ->
                    val category = categoriesById[tx.categoryId]
                    val semantic = SpendWiseThemeExtras.colors
                    val isIncome = tx.type == TransactionType.INCOME
                    val amountText = if (isIncome) {
                        MoneyFormatter.formatInr(tx.amountPaise, showPlusSign = true)
                    } else {
                        "-${MoneyFormatter.formatInr(tx.amountPaise)}"
                    }
                    val amountColor = if (isIncome) semantic.income else MaterialTheme.colorScheme.onSurface

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trash_item_${tx.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryBadge(
                                    iconKey = category?.iconKey ?: "category",
                                    colorArgb = category?.colorArgb ?: 0xFF64748B
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.displayTitle.ifBlank { category?.name ?: tx.type.label },
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (tx.bankKey.isNotBlank()) {
                                            BankEmblemForKey(
                                                bankKey = tx.bankKey,
                                                bankNameFallback = tx.bankName,
                                                knownBanks = knownBanks,
                                                size = 18.dp
                                            )
                                        }
                                        Text(
                                            text = "${category?.name ?: "Uncategorized"} · ${tx.displayPaymentWithBank}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "Date: ${DateUtils.formatDate(tx.timestampMillis, dateFormat)}" +
                                            (tx.deletedAtMillis?.let { " · Deleted ${DateUtils.formatDate(it, dateFormat)}" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = amountText,
                                    style = SpendWiseTextStyles.AmountRow,
                                    color = amountColor,
                                    maxLines = 1
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onRestore(tx) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("trash_restore_${tx.id}")
                                ) {
                                    Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Restore")
                                }
                                Button(
                                    onClick = { pendingPermanentDelete = tx },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("trash_delete_permanent_${tx.id}")
                                ) {
                                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Delete Forever")
                                }
                            }
                        }
                    }
                }
                if (visibleCount < deletedTransactions.size) {
                    item(key = "trash_load_more") {
                        OutlinedButton(
                            onClick = { visibleCount += 20 },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("trash_load_more_button")
                        ) {
                            Text("Load more (${visibleCount.coerceAtMost(deletedTransactions.size)} of ${deletedTransactions.size})")
                        }
                    }
                }
            }
        }
    }

    pendingPermanentDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { pendingPermanentDelete = null },
            title = { Text("Delete Permanently?") },
            text = {
                Text(
                    "\"${tx.displayTitle.ifBlank { categoriesById[tx.categoryId]?.name ?: tx.type.label }}\" (${MoneyFormatter.formatInr(tx.amountPaise)}) will be permanently removed and cannot be restored."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeletePermanently(tx)
                        pendingPermanentDelete = null
                    },
                    modifier = Modifier.testTag("confirm_permanent_delete_button")
                ) { Text("Delete Forever") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPermanentDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showEmptyTrashConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            title = { Text("Empty Trash?") },
            text = {
                Text("All ${deletedTransactions.size} deleted transaction${if (deletedTransactions.size == 1) "" else "s"} in Trash will be permanently deleted. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onEmptyTrash()
                        showEmptyTrashConfirm = false
                    },
                    modifier = Modifier.testTag("confirm_empty_trash_button")
                ) { Text("Empty Trash") }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
