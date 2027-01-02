package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossified.filemanager.core.common.ByteSizeFormatter
import org.fossified.filemanager.core.common.DateFormatter
import org.fossified.filemanager.core.common.FileNameValidator
import org.fossified.filemanager.core.designsystem.theme.DashboardFilesActiveYellow
import org.fossified.filemanager.core.model.ConflictStrategy
import org.fossified.filemanager.core.model.FileDetailsInfo
import org.fossified.filemanager.core.model.FileEntry
import org.fossified.filemanager.core.model.FileOperationType
import org.fossified.filemanager.core.model.FileTag
import org.fossified.filemanager.core.model.OperationConflict
import org.fossified.filemanager.core.model.OperationProgress
import org.fossified.filemanager.core.model.TagColorKey

fun TagColorKey.toComposeColor(): Color = when (this) {
    TagColorKey.RED -> Color(0xFFEF4444)
    TagColorKey.BLUE -> Color(0xFF3398FF)
    TagColorKey.GREEN -> Color(0xFF10B981)
    TagColorKey.YELLOW -> Color(0xFFEAB800)
    TagColorKey.PURPLE -> Color(0xFF9152F8)
}

@Composable
fun DeleteConfirmDialog(
    items: List<FileEntry>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title = if (items.size == 1) {
        "Delete \"${items.first().name}\"?"
    } else {
        "Delete ${items.size} selected items?"
    }
    val body = if (items.size == 1 && items.first().isDirectory) {
        "This folder and everything inside it will be permanently deleted."
    } else {
        "Selected items will be permanently deleted from storage."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Text(
                text = body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFDC2626),
                    contentColor = Color.White,
                ),
            ) {
                Text("Delete", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
            }
        },
    )
}

@Composable
fun RenameEntryDialog(
    entry: FileEntry,
    siblingNames: Set<String>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialEnd = remember(entry.name, entry.isDirectory) {
        FileNameValidator.stemSelectionEnd(entry.name, entry.isDirectory)
    }
    var fieldValue by remember(entry.path) {
        mutableStateOf(
            TextFieldValue(
                text = entry.name,
                selection = TextRange(0, initialEnd),
            ),
        )
    }
    val focusRequester = remember { FocusRequester() }
    val validation = remember(fieldValue.text, siblingNames, entry.name) {
        FileNameValidator.validate(
            name = fieldValue.text,
            existingNames = siblingNames,
            currentName = entry.name,
        )
    }
    val errorText = (validation as? FileNameValidator.ValidationResult.Invalid)?.message

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Rename",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = fieldValue,
                    onValueChange = { fieldValue = it },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = if (errorText != null) {
                        { Text(errorText) }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(fieldValue.text) },
                enabled = validation is FileNameValidator.ValidationResult.Valid,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DashboardFilesActiveYellow,
                    contentColor = Color(0xFF1A1C1E),
                ),
            ) {
                Text("Rename", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
            }
        },
    )
}

@Composable
fun CompressArchiveDialog(
    items: List<FileEntry>,
    siblingNames: Set<String>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val defaultBase = remember(items) {
        if (items.size == 1) {
            val single = items.first()
            val end = FileNameValidator.stemSelectionEnd(single.name, single.isDirectory)
            single.name.substring(0, end).ifBlank { "Archive" }
        } else {
            "Archive"
        }
    }
    val initialName = "$defaultBase.zip"
    var fieldValue by remember(initialName) {
        mutableStateOf(
            TextFieldValue(
                text = initialName,
                selection = TextRange(0, defaultBase.length),
            ),
        )
    }
    val focusRequester = remember { FocusRequester() }
    val normalizedName = remember(fieldValue.text) {
        if (fieldValue.text.isBlank()) "" else FileNameValidator.ensureZipExtension(fieldValue.text)
    }
    val validation = remember(normalizedName, siblingNames) {
        FileNameValidator.validate(name = normalizedName, existingNames = siblingNames)
    }
    val errorText = (validation as? FileNameValidator.ValidationResult.Invalid)?.message

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text("Compress to ZIP", fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column {
                Text(
                    text = if (items.size == 1) {
                        "Create a ZIP archive from \"${items.first().name}\""
                    } else {
                        "Create a ZIP archive containing ${items.size} items"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = fieldValue,
                    onValueChange = { fieldValue = it },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = if (errorText != null) {
                        { Text(errorText) }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(normalizedName) },
                enabled = validation is FileNameValidator.ValidationResult.Valid,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DashboardFilesActiveYellow,
                    contentColor = Color(0xFF1A1C1E),
                ),
            ) {
                Text("Compress", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
            }
        },
    )
}

@Composable
fun ConflictResolutionDialog(
    conflict: OperationConflict,
    onResolve: (strategy: ConflictStrategy, applyToAll: Boolean) -> Unit,
    onCancelAll: () -> Unit,
) {
    var applyToAll by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onCancelAll,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text("Item already exists", fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column {
                Text(
                    text = "\"${conflict.sourceName}\" already exists in this folder. What would you like to do?",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { applyToAll = !applyToAll }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = applyToAll,
                        onCheckedChange = { applyToAll = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = DashboardFilesActiveYellow,
                            checkmarkColor = Color.White,
                        ),
                    )
                    Text(
                        text = "Apply to all remaining conflicts",
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { onResolve(ConflictStrategy.SKIP, applyToAll) }) {
                    Text("Skip", color = MaterialTheme.colorScheme.onSurface)
                }
                TextButton(onClick = { onResolve(ConflictStrategy.REPLACE, applyToAll) }) {
                    Text("Replace", color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { onResolve(ConflictStrategy.KEEP_BOTH, applyToAll) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardFilesActiveYellow,
                        contentColor = Color(0xFF1A1C1E),
                    ),
                ) {
                    Text("Keep both", fontWeight = FontWeight.SemiBold)
                }
            }
        },
    )
}

@Composable
fun OperationProgressDialog(
    progress: OperationProgress,
    onCancel: () -> Unit,
) {
    val title = when (progress.type) {
        FileOperationType.COPY -> "Copying items…"
        FileOperationType.MOVE -> "Moving items…"
        FileOperationType.DELETE -> "Deleting items…"
        FileOperationType.COMPRESS -> "Compressing to ZIP…"
        FileOperationType.RENAME -> "Renaming…"
    }

    AlertDialog(
        onDismissRequest = {},
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(title, fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column {
                Text(
                    text = progress.currentName,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${progress.currentIndex} of ${progress.totalItems}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                val fraction = progress.fraction
                if (fraction != null) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = DashboardFilesActiveYellow,
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(
                        color = DashboardFilesActiveYellow,
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCancel) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
            }
        },
    )
}

@Composable
fun TagsEditorDialog(
    selectedPaths: Set<String>,
    allTags: List<FileTag>,
    assignments: Map<String, Set<String>>,
    onToggleTag: (tagId: String, assign: Boolean) -> Unit,
    onCreateTag: (name: String, colorKey: TagColorKey) -> Unit,
    onDeleteCustomTag: (tagId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newTagName by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(TagColorKey.BLUE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (selectedPaths.size == 1) "Tags" else "Tags (${selectedPaths.size} items)",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                allTags.forEach { tag ->
                    val assignedCount = selectedPaths.count { path ->
                        assignments[path]?.contains(tag.id) == true
                    }
                    val allAssigned = selectedPaths.isNotEmpty() && assignedCount == selectedPaths.size
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleTag(tag.id, !allAssigned) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(tag.colorKey.toComposeColor()),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = tag.name,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (!tag.isPreset) {
                            Text(
                                text = "Remove",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable { onDeleteCustomTag(tag.id) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        SelectionCheckboxGlyph(
                            checked = allAssigned,
                            uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                            size = 20.dp,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "New tag",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = { if (it.length <= 32) newTagName = it },
                    placeholder = { Text("Tag name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TagColorKey.entries.forEach { colorKey ->
                            val isSelected = selectedColor == colorKey
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(colorKey.toComposeColor())
                                    .border(
                                        width = if (isSelected) 2.5.dp else 0.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            Color.Transparent
                                        },
                                        shape = CircleShape,
                                    )
                                    .clickable { selectedColor = colorKey },
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            onCreateTag(newTagName, selectedColor)
                            newTagName = ""
                        },
                        enabled = newTagName.isNotBlank(),
                    ) {
                        Text("Add", fontWeight = FontWeight.SemiBold, color = DashboardFilesActiveYellow)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DashboardFilesActiveYellow,
                    contentColor = Color(0xFF1A1C1E),
                ),
            ) {
                Text("Done", fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
fun FileDetailsDialog(
    details: FileDetailsInfo,
    assignedTags: List<FileTag>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Details",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DetailRow(label = "Name", value = details.displayName)
                DetailRow(label = "Type", value = details.typeLabel)
                if (!details.mimeType.isNullOrBlank()) {
                    DetailRow(label = "MIME", value = details.mimeType)
                }
                DetailRow(label = "Location", value = details.path)

                if (details.isCalculatingSize) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Size",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(84.dp),
                        )
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = DashboardFilesActiveYellow,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Calculating…", fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (details.sizeBytes != null) {
                    val human = ByteSizeFormatter.format(details.sizeBytes)
                    DetailRow(label = "Size", value = "$human (${details.sizeBytes} bytes)")
                }

                if (!details.isMultiple && details.typeLabel == "Folder" && !details.isCalculatingSize) {
                    DetailRow(
                        label = "Contents",
                        value = "${details.folderCount} folders, ${details.fileCount} files",
                    )
                }

                details.lastModifiedMillis?.let { ts ->
                    DetailRow(label = "Modified", value = DateFormatter.formatTimestamp(ts))
                }

                if (!details.isMultiple) {
                    val perms = buildList {
                        if (details.isReadable) add("Readable")
                        if (details.isWritable) add("Writable")
                        if (details.isHidden) add("Hidden")
                    }.joinToString(" · ").ifEmpty { "None" }
                    DetailRow(label = "Attributes", value = perms)
                }

                if (assignedTags.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Tags",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(84.dp),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            assignedTags.forEach { tag ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(tag.colorKey.toComposeColor().copy(alpha = 0.14f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(tag.colorKey.toComposeColor()),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tag.name,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DashboardFilesActiveYellow,
                    contentColor = Color(0xFF1A1C1E),
                ),
            ) {
                Text("Close", fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(84.dp),
        )
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
