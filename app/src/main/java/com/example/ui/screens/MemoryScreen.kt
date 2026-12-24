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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.MemoryCategory
import com.example.data.local.MemoryRecordEntity
import com.example.ui.components.GlassCard
import com.example.ui.state.JarvisUiState
import com.example.ui.theme.JarvisThemeAccess
import com.example.ui.theme.OrbitronFontFamily

@Composable
fun MemoryScreen(
    uiState: JarvisUiState,
    onSelectCategory: (MemoryCategory?) -> Unit,
    onAddMemory: (MemoryCategory, String, String, Boolean) -> Unit,
    onUpdateMemory: (MemoryRecordEntity) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onSummarizeHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JarvisThemeAccess.colors
    var editingRecord by remember { mutableStateOf<MemoryRecordEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filteredMemories = remember(uiState.memories, uiState.selectedMemoryCategory) {
        val cat = uiState.selectedMemoryCategory
        if (cat == null) uiState.memories else uiState.memories.filter { it.category == cat.name }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = colors.electricCyan,
                contentColor = colors.voidBlack,
                modifier = Modifier.testTag("add_memory_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.memory_add_cd))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.memory_title),
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = 3.sp,
                color = colors.iceCyan
            )
            Text(
                text = stringResource(R.string.memory_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )

            Spacer(Modifier.height(10.dp))

            // Security assurance chip
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = colors.connectedGreen.copy(alpha = 0.55f),
                contentPadding = 10.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = colors.connectedGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.memory_security_notice),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.iceCyan
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Category filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = uiState.selectedMemoryCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text(stringResource(R.string.cat_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.electricCyan.copy(alpha = 0.22f),
                            selectedLabelColor = colors.electricCyan
                        ),
                        modifier = Modifier.testTag("filter_cat_all")
                    )
                }
                items(MemoryCategory.entries) { category ->
                    FilterChip(
                        selected = uiState.selectedMemoryCategory == category,
                        onClick = { onSelectCategory(category) },
                        label = { Text(category.labelTe) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.electricCyan.copy(alpha = 0.22f),
                            selectedLabelColor = colors.electricCyan
                        ),
                        modifier = Modifier.testTag("filter_cat_${category.name.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stringResource(R.string.memory_records_header)} (${filteredMemories.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.electricCyan
                        )
                    }
                }

                if (filteredMemories.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.Memory,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    stringResource(R.string.memory_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.iceCyan
                                )
                                Text(
                                    stringResource(R.string.memory_empty_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(items = filteredMemories, key = { it.id }) { record ->
                        MemoryRecordCard(
                            record = record,
                            onEdit = { editingRecord = record },
                            onDelete = { onDeleteMemory(record.id) }
                        )
                    }
                }

                // Conversation History management section
                item {
                    Spacer(Modifier.height(8.dp))
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = colors.hudBorder
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.memory_history_header),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.iceCyan
                                )
                                Text(
                                    text = "${uiState.messages.size} messages in SQLite",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSummarizeHistory,
                                enabled = uiState.messages.size > 4 && !uiState.isSummarizing,
                                border = BorderStroke(1.dp, colors.electricCyan.copy(alpha = 0.7f)),
                                modifier = Modifier.weight(1f).testTag("summarize_history_button")
                            ) {
                                if (uiState.isSummarizing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.electricCyan
                                    )
                                } else {
                                    Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.memory_summarize_history))
                            }
                            OutlinedButton(
                                onClick = { showClearConfirm = true },
                                enabled = uiState.messages.isNotEmpty(),
                                border = BorderStroke(1.dp, colors.errorCoral.copy(alpha = 0.7f)),
                                modifier = Modifier.weight(1f).testTag("clear_history_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = colors.errorCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    stringResource(R.string.memory_clear_history),
                                    color = colors.errorCoral
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MemoryEditorDialog(
            title = stringResource(R.string.memory_dialog_add),
            initialCategory = uiState.selectedMemoryCategory ?: MemoryCategory.USER_PREFERENCE,
            initialTitle = "",
            initialContent = "",
            onDismiss = { showAddDialog = false },
            onSave = { cat, t, c ->
                onAddMemory(cat, t, c, false)
                showAddDialog = false
            }
        )
    }

    editingRecord?.let { rec ->
        val cat = runCatching { MemoryCategory.valueOf(rec.category) }
            .getOrDefault(MemoryCategory.USER_PREFERENCE)
        MemoryEditorDialog(
            title = stringResource(R.string.memory_dialog_edit),
            initialCategory = cat,
            initialTitle = rec.title,
            initialContent = rec.content,
            onDismiss = { editingRecord = null },
            onSave = { newCat, t, c ->
                onUpdateMemory(rec.copy(category = newCat.name, title = t, content = c))
                editingRecord = null
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = colors.panelElevated,
            title = { Text(stringResource(R.string.memory_confirm_clear_title), color = colors.iceCyan) },
            text = { Text(stringResource(R.string.memory_confirm_clear_body), color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onClearHistory()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.errorCoral, contentColor = colors.voidBlack)
                ) {
                    Text(stringResource(R.string.memory_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.memory_cancel), color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun MemoryRecordCard(
    record: MemoryRecordEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = JarvisThemeAccess.colors
    val categoryLabel = runCatching { MemoryCategory.valueOf(record.category).labelTe }
        .getOrDefault(record.category)

    GlassCard(
        modifier = Modifier.fillMaxWidth().testTag("memory_item_card"),
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.arcBlue.copy(alpha = 0.25f)
                ) {
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.electricCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.iceCyan,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = record.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_memory_button")) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.memory_edit_cd),
                        tint = colors.electricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_memory_button")) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.memory_delete_cd),
                        tint = colors.errorCoral,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MemoryEditorDialog(
    title: String,
    initialCategory: MemoryCategory,
    initialTitle: String,
    initialContent: String,
    onDismiss: () -> Unit,
    onSave: (MemoryCategory, String, String) -> Unit
) {
    val colors = JarvisThemeAccess.colors
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var titleText by remember { mutableStateOf(initialTitle) }
    var contentText by remember { mutableStateOf(initialContent) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.panelElevated,
        title = { Text(title, color = colors.iceCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MemoryCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.labelTe) }
                        )
                    }
                }
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text(stringResource(R.string.memory_field_title)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricCyan,
                        unfocusedBorderColor = colors.hudBorder,
                        focusedTextColor = colors.iceCyan,
                        unfocusedTextColor = colors.iceCyan
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("memory_title_input")
                )
                OutlinedTextField(
                    value = contentText,
                    onValueChange = { contentText = it },
                    label = { Text(stringResource(R.string.memory_field_content)) },
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricCyan,
                        unfocusedBorderColor = colors.hudBorder,
                        focusedTextColor = colors.iceCyan,
                        unfocusedTextColor = colors.iceCyan
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("memory_content_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedCategory, titleText, contentText) },
                enabled = titleText.isNotBlank() && contentText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.electricCyan, contentColor = colors.voidBlack),
                modifier = Modifier.testTag("save_memory_dialog_button")
            ) {
                Text(stringResource(R.string.hud_memory_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.memory_cancel), color = colors.textSecondary)
            }
        }
    )
}
