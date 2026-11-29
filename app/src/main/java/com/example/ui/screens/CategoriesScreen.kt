package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.domain.model.TransactionType
import com.example.domain.util.CategoryIcons
import com.example.domain.util.ValidationUtils
import com.example.ui.components.CategoryBadge
import kotlinx.coroutines.launch

private data class ReassignPrompt(
    val sourceCategory: CategoryEntity,
    val transactionCount: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    categories: List<CategoryEntity>,
    onCountUsage: suspend (Long) -> Int,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteUnusedCategory: (Long) -> Unit,
    onReassignAndDeleteCategory: (sourceId: Long, targetId: Long) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var unusedDeleteCandidate by remember { mutableStateOf<CategoryEntity?>(null) }
    var reassignPrompt by remember { mutableStateOf<ReassignPrompt?>(null) }
    var lastCategoryWarning by remember { mutableStateOf(false) }

    val visibleCategories = remember(categories, selectedType) {
        categories.filter { it.type == selectedType }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Categories") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("categories_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_category_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add category")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                TransactionType.entries.forEachIndexed { idx, type ->
                    SegmentedButton(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                    ) {
                        Text("${type.label} (${categories.count { it.type == type }})")
                    }
                }
            }

            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            LazyColumn(
                contentPadding = PaddingValues(top = 6.dp, bottom = navBarBottom + 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = visibleCategories,
                    key = { it.id }
                ) { cat ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryBadge(iconKey = cat.iconKey, colorArgb = cat.colorArgb)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (cat.isDefault) "Default" else "Custom",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { editingCategory = cat }) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit ${cat.name}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (visibleCategories.size <= 1) {
                                        lastCategoryWarning = true
                                    } else {
                                        scope.launch {
                                            val count = onCountUsage(cat.id)
                                            if (count > 0) {
                                                reassignPrompt = ReassignPrompt(cat, count)
                                            } else {
                                                unusedDeleteCandidate = cat
                                            }
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete ${cat.name}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CategoryEditorDialog(
            initial = null,
            type = selectedType,
            existingNames = visibleCategories.map { it.name }.toSet(),
            onDismiss = { showCreateDialog = false },
            onSave = { name, iconKey, colorArgb ->
                onSaveCategory(
                    CategoryEntity(
                        name = name.trim(),
                        type = selectedType,
                        iconKey = iconKey,
                        colorArgb = colorArgb,
                        isDefault = false,
                        sortOrder = visibleCategories.size
                    )
                )
                showCreateDialog = false
            }
        )
    }

    editingCategory?.let { cat ->
        CategoryEditorDialog(
            initial = cat,
            type = cat.type,
            existingNames = visibleCategories.filter { it.id != cat.id }.map { it.name }.toSet(),
            onDismiss = { editingCategory = null },
            onSave = { name, iconKey, colorArgb ->
                onSaveCategory(
                    cat.copy(
                        name = name.trim(),
                        iconKey = iconKey,
                        colorArgb = colorArgb
                    )
                )
                editingCategory = null
            }
        )
    }

    unusedDeleteCandidate?.let { cat ->
        AlertDialog(
            onDismissRequest = { unusedDeleteCandidate = null },
            title = { Text("Delete \"${cat.name}\"?") },
            text = { Text("No transactions use this category. It will be permanently removed.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteUnusedCategory(cat.id)
                    unusedDeleteCandidate = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { unusedDeleteCandidate = null }) { Text("Cancel") }
            }
        )
    }

    reassignPrompt?.let { prompt ->
        val alternatives = visibleCategories.filter { it.id != prompt.sourceCategory.id }
        var targetId by remember(prompt) { mutableStateOf(alternatives.firstOrNull()?.id) }

        AlertDialog(
            onDismissRequest = { reassignPrompt = null },
            title = { Text("Move transactions first") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "\"${prompt.sourceCategory.name}\" is used by ${prompt.transactionCount} transaction${if (prompt.transactionCount == 1) "" else "s"}. Choose another ${prompt.sourceCategory.type.label.lowercase()} category to move them to before deleting.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    alternatives.forEach { alt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { targetId = alt.id }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = targetId == alt.id, onClick = { targetId = alt.id })
                            CategoryBadge(iconKey = alt.iconKey, colorArgb = alt.colorArgb, size = 30.dp, iconSize = 16.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(alt.name, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = targetId != null,
                    onClick = {
                        targetId?.let { target ->
                            onReassignAndDeleteCategory(prompt.sourceCategory.id, target)
                        }
                        reassignPrompt = null
                    }
                ) {
                    Text("Move & Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { reassignPrompt = null }) { Text("Cancel") }
            }
        )
    }

    if (lastCategoryWarning) {
        AlertDialog(
            onDismissRequest = { lastCategoryWarning = false },
            title = { Text("Cannot delete category") },
            text = { Text("You must keep at least one ${selectedType.label.lowercase()} category.") },
            confirmButton = {
                TextButton(onClick = { lastCategoryWarning = false }) { Text("OK") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorDialog(
    initial: CategoryEntity?,
    type: TransactionType,
    existingNames: Set<String>,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, colorArgb: Long) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "category") }
    var colorArgb by remember { mutableStateOf(initial?.colorArgb ?: CategoryIcons.colorPalette.first()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New ${type.label} Category" else "Edit Category") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CategoryBadge(iconKey = iconKey, colorArgb = colorArgb, size = 50.dp, iconSize = 26.dp)
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            if (it.length <= ValidationUtils.MAX_CATEGORY_NAME_LENGTH) {
                                name = it
                                error = null
                            }
                        },
                        label = { Text("Name") },
                        singleLine = true,
                        isError = error != null,
                        supportingText = error?.let { msg -> { Text(msg) } },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Text("Color", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIcons.colorPalette.forEach { argb ->
                        val c = Color(argb.toInt())
                        val selected = colorArgb == argb
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable { colorArgb = argb },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text("Icon", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIcons.allOptions.forEach { opt ->
                        val selected = iconKey == opt.key
                        val activeColor = Color(colorArgb.toInt())
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) activeColor.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .then(
                                    if (selected) Modifier.border(1.5.dp, activeColor, RoundedCornerShape(12.dp))
                                    else Modifier
                                )
                                .clickable { iconKey = opt.key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = opt.label,
                                tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val err = ValidationUtils.validateCategoryName(name, existingNames)
                if (err != null) {
                    error = err
                } else {
                    onSave(name.trim(), iconKey, colorArgb)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
