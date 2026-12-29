package com.pypocket.ide.ui.files

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pypocket.ide.data.FileItem
import com.pypocket.ide.ui.IdeUiState
import com.pypocket.ide.ui.theme.LocalIdePalette
import java.io.File

@Composable
fun FilesScreen(
    state: IdeUiState,
    onSelectProject: (File) -> Unit,
    onCreateProject: (String) -> Unit,
    onDeleteProject: (File) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenFile: (File) -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameItem: (File, String) -> Unit,
    onDuplicateItem: (File) -> Unit,
    onDeleteItem: (File) -> Unit,
    onImportFile: () -> Unit,
    onImportZip: () -> Unit,
    onExportZip: () -> Unit
) {
    val palette = LocalIdePalette.current
    var showProjectMenu by remember { mutableStateOf(false) }
    var dialogMode by remember { mutableStateOf<FileDialogMode?>(null) }
    var dialogInput by remember { mutableStateOf("") }
    var targetFile by remember { mutableStateOf<File?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        // Project Selector Header
        Surface(color = palette.surface, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surfaceAlt)
                            .clickable { showProjectMenu = true }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FolderOpen, null, tint = palette.warning, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = state.activeProject?.name ?: "Проєкти",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = showProjectMenu,
                        onDismissRequest = { showProjectMenu = false },
                        modifier = Modifier.background(palette.surfaceAlt)
                    ) {
                        state.projects.forEach { proj ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        proj.name,
                                        color = if (proj == state.activeProject) palette.accent else palette.textPrimary,
                                        fontWeight = if (proj == state.activeProject) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Folder, null, tint = palette.warning) },
                                onClick = { showProjectMenu = false; onSelectProject(proj) }
                            )
                        }
                        HorizontalDivider(color = palette.border)
                        DropdownMenuItem(
                            text = { Text("+ Новий проєкт", color = palette.accent) },
                            onClick = {
                                showProjectMenu = false
                                dialogInput = ""
                                dialogMode = FileDialogMode.NEW_PROJECT
                            }
                        )
                        if (state.activeProject != null && state.projects.size > 1) {
                            DropdownMenuItem(
                                text = { Text("Видалити поточний", color = palette.error) },
                                onClick = {
                                    showProjectMenu = false
                                    state.activeProject.let(onDeleteProject)
                                }
                            )
                        }
                    }
                }

                IconButton(onClick = {
                    dialogInput = ""
                    dialogMode = FileDialogMode.NEW_FILE
                }) {
                    Icon(Icons.AutoMirrored.Filled.NoteAdd, "Новий файл", tint = palette.accent)
                }
                IconButton(onClick = {
                    dialogInput = ""
                    dialogMode = FileDialogMode.NEW_FOLDER
                }) {
                    Icon(Icons.Default.CreateNewFolder, "Нова папка", tint = palette.warning)
                }
            }
        }

        // Import / Export Action Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FileActionButton("Імпорт", Icons.Default.UploadFile, palette.accent, Modifier.weight(1f), onImportFile)
            FileActionButton("ZIP ↓", Icons.Default.Unarchive, palette.warning, Modifier.weight(1f), onImportZip)
            FileActionButton("ZIP ↑", Icons.Default.Archive, palette.success, Modifier.weight(1f), onExportZip)
        }

        // Filter Input
        OutlinedTextField(
            value = state.fileSearchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Фільтр файлів...", color = palette.textSecondary, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = palette.textSecondary, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        )

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            items(state.fileItems, key = { it.file.absolutePath }) { item ->
                FileRow(
                    item = item,
                    isOpen = item.file.absolutePath == state.activeTab?.file?.absolutePath,
                    onClick = { if (!item.isDirectory) onOpenFile(item.file) },
                    onRename = {
                        targetFile = item.file
                        dialogInput = item.name
                        dialogMode = FileDialogMode.RENAME
                    },
                    onDuplicate = { onDuplicateItem(item.file) },
                    onDelete = { onDeleteItem(item.file) }
                )
            }
        }
    }

    dialogMode?.let { mode ->
        val title = when (mode) {
            FileDialogMode.NEW_FILE -> "Новий файл"
            FileDialogMode.NEW_FOLDER -> "Нова папка"
            FileDialogMode.NEW_PROJECT -> "Новий проєкт"
            FileDialogMode.RENAME -> "Перейменувати"
        }
        AlertDialog(
            onDismissRequest = { dialogMode = null },
            containerColor = palette.surface,
            title = { Text(title, color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = dialogInput,
                    onValueChange = { dialogInput = it },
                    placeholder = {
                        Text(
                            when (mode) {
                                FileDialogMode.NEW_FILE -> "utils.py або data/config.json"
                                FileDialogMode.NEW_FOLDER -> "src"
                                FileDialogMode.NEW_PROJECT -> "MyPythonApp"
                                FileDialogMode.RENAME -> "Нова назва"
                            },
                            color = palette.textSecondary
                        )
                    },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = dialogInput.trim()
                        if (trimmed.isNotEmpty()) {
                            when (mode) {
                                FileDialogMode.NEW_FILE -> onCreateFile(trimmed)
                                FileDialogMode.NEW_FOLDER -> onCreateFolder(trimmed)
                                FileDialogMode.NEW_PROJECT -> onCreateProject(trimmed)
                                FileDialogMode.RENAME -> targetFile?.let { onRenameItem(it, trimmed) }
                            }
                            dialogMode = null
                        }
                    }
                ) { Text("OK", color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { dialogMode = null }) {
                    Text("Скасувати", color = palette.textSecondary)
                }
            }
        )
    }
}

private enum class FileDialogMode { NEW_FILE, NEW_FOLDER, NEW_PROJECT, RENAME }

@Composable
private fun FileActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalIdePalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceAlt)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun FileRow(
    item: FileItem,
    isOpen: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalIdePalette.current
    var menuExpanded by remember { mutableStateOf(false) }

    val (icon, iconTint) = when {
        item.isDirectory -> Icons.Default.Folder to palette.warning
        item.extension == "py" -> Icons.Default.Code to palette.accent
        item.extension == "json" -> Icons.Default.DataObject to palette.warning
        item.extension == "zip" -> Icons.Default.FolderZip to palette.syntax.keyword
        else -> Icons.Default.Description to palette.textSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isOpen) palette.accentMuted.copy(alpha = 0.6f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = (12 + item.depth * 18).dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                color = palette.textPrimary,
                fontSize = 14.sp,
                fontWeight = if (isOpen) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!item.isDirectory) {
                Text(
                    text = formatBytes(item.sizeBytes),
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Box {
            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.MoreVert, "Дії", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.background(palette.surfaceAlt)
            ) {
                DropdownMenuItem(
                    text = { Text("Перейменувати", color = palette.textPrimary) },
                    leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, null, tint = palette.textPrimary) },
                    onClick = { menuExpanded = false; onRename() }
                )
                if (!item.isDirectory) {
                    DropdownMenuItem(
                        text = { Text("Дублювати", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.FileCopy, null, tint = palette.textPrimary) },
                        onClick = { menuExpanded = false; onDuplicate() }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Видалити", color = palette.error) },
                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = palette.error) },
                    onClick = { menuExpanded = false; onDelete() }
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes Б"
    bytes < 1024 * 1024 -> "${bytes / 1024} КБ"
    else -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} МБ"
}
