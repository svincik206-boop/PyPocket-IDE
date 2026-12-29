package com.pypocket.ide.ui.settings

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pypocket.ide.BuildConfig
import com.pypocket.ide.editor.PythonSyntaxHighlighter
import com.pypocket.ide.python.PythonVersionCatalog
import com.pypocket.ide.python.PythonVersionSpec
import com.pypocket.ide.ui.IdeUiState
import com.pypocket.ide.ui.theme.IdeThemeId
import com.pypocket.ide.ui.theme.LocalIdePalette
import com.pypocket.ide.ui.theme.paletteFor

@Composable
fun SettingsScreen(
    state: IdeUiState,
    onThemeChange: (IdeThemeId) -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onTabSizeChange: (Int) -> Unit,
    onWordWrapChange: (Boolean) -> Unit,
    onLineNumbersChange: (Boolean) -> Unit,
    onSymbolBarChange: (Boolean) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onReleaseRepoChange: (String) -> Unit,
    onInstallVersionFromRepo: (String) -> Unit,
    onInstallVersionFromUrl: (String) -> Unit,
    onInstallVersionFromLocalApk: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalIdePalette.current
    val settings = state.settings
    var themeFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Dark, 2=Light
    var showUrlDialog by remember { mutableStateOf(false) }
    var directApkUrl by remember { mutableStateOf("") }
    var repoDraft by remember(settings.releaseRepo) { mutableStateOf(settings.releaseRepo) }

    val filteredThemes = remember(themeFilter) {
        when (themeFilter) {
            1 -> IdeThemeId.entries.filter { it.isDark }
            2 -> IdeThemeId.entries.filter { !it.isDark }
            else -> IdeThemeId.entries
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        Surface(color = palette.surface, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Settings, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Налаштування IDE", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme Selector (16 themes with filter chips)
            SectionCard(title = "Тема оформлення (${IdeThemeId.entries.size})", icon = Icons.Default.Palette) {
                val darkCount = IdeThemeId.entries.count { it.isDark }
                val lightCount = IdeThemeId.entries.count { !it.isDark }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Усі (${IdeThemeId.entries.size})",
                        "Темні ($darkCount)",
                        "Світлі ($lightCount)"
                    ).forEachIndexed { idx, label ->
                        val active = themeFilter == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) palette.accent else palette.surfaceAlt)
                                .clickable { themeFilter = idx }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color(0xFF11111B) else palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                filteredThemes.chunked(2).forEach { rowThemes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowThemes.forEach { id ->
                            val preview = paletteFor(id)
                            val selected = settings.themeId == id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(preview.bg)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) palette.accent else preview.border,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onThemeChange(id) }
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = id.displayName,
                                        color = preview.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Обрано",
                                            tint = preview.accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(7.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    listOf(
                                        preview.syntax.keyword,
                                        preview.syntax.functionName,
                                        preview.syntax.string,
                                        preview.syntax.number,
                                        preview.syntax.builtin
                                    ).forEach { dot ->
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(dot)
                                        )
                                    }
                                }
                            }
                        }
                        if (rowThemes.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            // Editor Options
            SectionCard(title = "Редактор коду") {
                val previewCode = "def hello(name):\n    # Розумний Backspace стирає весь відступ\n    return f\"Привіт, {name}!\"  # 42"
                val previewAnnotated = PythonSyntaxHighlighter.highlight(previewCode, palette.syntax)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.bg)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = previewAnnotated,
                        fontFamily = FontFamily.Monospace,
                        fontSize = settings.fontSizeSp.sp,
                        lineHeight = (settings.fontSizeSp * 1.45f).sp
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Розмір шрифту", color = palette.textPrimary, fontSize = 13.sp)
                    Text("${settings.fontSizeSp} sp", color = palette.accent, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                }
                Slider(
                    value = settings.fontSizeSp.toFloat(),
                    onValueChange = { onFontSizeChange(it.toInt()) },
                    valueRange = 11f..24f,
                    steps = 12,
                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Розмір відступу (Tab)", color = palette.textPrimary, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 4).forEach { size ->
                            val active = settings.tabSize == size
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) palette.accent else palette.surfaceAlt)
                                    .clickable { onTabSizeChange(size) }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "$size пробіли",
                                    color = if (active) Color(0xFF11111B) else palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                ToggleRow("Номери рядків", settings.showLineNumbers, onLineNumbersChange)
                ToggleRow("Перенос довгих рядків", settings.wordWrap, onWordWrapChange)
                ToggleRow("Панель спецсимволів", settings.showSymbolBar, onSymbolBarChange)
                ToggleRow("Автозбереження", settings.autoSave, onAutoSaveChange)
            }

            // Python Interpreter Version Manager
            SectionCard(title = "Версії інтерпретатора Python", icon = Icons.Default.SystemUpdateAlt) {
                Text(
                    text = "Поточний рантайм: CPython ${state.runtimeInfo?.pythonVersion ?: BuildConfig.PYTHON_FLAVOR_VERSION}. " +
                        "Через обмеження Android (SELinux / W^X) кожна гілка CPython постачається як окрема APK-збірка того самого додатка — " +
                        "оновлення відбувається поверх без втрати ваших проєктів і налаштувань.",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                Spacer(Modifier.height(10.dp))

                // Quick source actions (local APK / URL / GitHub Actions)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactActionChip(
                        label = "З APK файлу",
                        icon = Icons.Default.FolderOpen,
                        modifier = Modifier.weight(1f),
                        enabled = !state.isInstallingVersion,
                        onClick = onInstallVersionFromLocalApk
                    )
                    CompactActionChip(
                        label = "За URL",
                        icon = Icons.Default.Link,
                        modifier = Modifier.weight(1f),
                        enabled = !state.isInstallingVersion,
                        onClick = { showUrlDialog = true }
                    )
                    CompactActionChip(
                        label = "Actions",
                        icon = Icons.Default.OpenInBrowser,
                        modifier = Modifier.weight(1f),
                        enabled = true,
                        onClick = { onOpenUrl("https://github.com/${settings.releaseRepo}/actions") }
                    )
                }

                if (state.isInstallingVersion) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { state.versionInstallProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.accent,
                        trackColor = palette.surfaceAlt
                    )
                }
                if (state.versionInstallMessage.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.bg)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .padding(9.dp)
                    ) {
                        Text(
                            text = state.versionInstallMessage,
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        state.versionFallbackActionsUrl?.let { url ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Відкрити GitHub Actions →",
                                color = palette.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onOpenUrl(url) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                PythonVersionCatalog.ALL.forEach { spec ->
                    val installed = PythonVersionCatalog.isInstalled(spec)
                    PythonVersionRow(
                        spec = spec,
                        isInstalled = installed,
                        isBusy = state.isInstallingVersion,
                        isDownloadingThis = state.installingVersion == spec.version,
                        onInstall = { onInstallVersionFromRepo(spec.version) }
                    )
                    Spacer(Modifier.height(7.dp))
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = repoDraft,
                        onValueChange = { repoDraft = it },
                        label = { Text("GitHub репозиторій для Releases", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onReleaseRepoChange(repoDraft) },
                        enabled = repoDraft.trim() != settings.releaseRepo && repoDraft.contains('/')
                    ) {
                        Text("OK", color = palette.accent, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Runtime Info
            SectionCard(title = "Середовище Python", icon = Icons.Default.Memory) {
                val info = state.runtimeInfo
                InfoRow("Інтерпретатор", "${info?.implementation ?: "CPython"} ${info?.pythonVersion ?: BuildConfig.PYTHON_FLAVOR_VERSION}")
                InfoRow("Flavor збірки", "py${BuildConfig.PYTHON_FLAVOR_VERSION.replace(".", "")}")
                InfoRow("Платформа", "${info?.platform ?: "android"} (${info?.machine ?: "arm64"})")
                InfoRow("Встановлені пакети", "${state.installedPackages.size}")
                InfoRow("Активний проєкт", state.activeProject?.name ?: "—")
            }
        }
    }

    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            containerColor = palette.surface,
            title = { Text("Пряме посилання на APK", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = directApkUrl,
                    onValueChange = { directApkUrl = it },
                    placeholder = { Text("https://.../PyPocketIDE-py3.13.apk", color = palette.textSecondary) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (directApkUrl.isNotBlank()) {
                            onInstallVersionFromUrl(directApkUrl.trim())
                            showUrlDialog = false
                            directApkUrl = ""
                        }
                    }
                ) { Text("Завантажити", color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) {
                    Text("Скасувати", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun PythonVersionRow(
    spec: PythonVersionSpec,
    isInstalled: Boolean,
    isBusy: Boolean,
    isDownloadingThis: Boolean,
    onInstall: () -> Unit
) {
    val palette = LocalIdePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isInstalled) palette.accentMuted.copy(alpha = 0.55f) else palette.bg)
            .border(
                width = if (isInstalled) 1.5.dp else 1.dp,
                color = if (isInstalled) palette.accent else palette.border,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Python ${spec.version}",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = spec.patchHint,
                    color = palette.textSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = spec.badge,
                    color = if (spec.recommendedFor16Kb) palette.success else palette.warning,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .background(
                            (if (spec.recommendedFor16Kb) palette.success else palette.warning).copy(alpha = 0.16f),
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = spec.description,
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        if (isInstalled) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.success.copy(alpha = 0.18f))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Check, null, tint = palette.success, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("Активна", color = palette.success, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Surface(
                color = if (!isBusy) palette.accentMuted else palette.surfaceAlt,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable(enabled = !isBusy, onClick = onInstall)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Download, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isDownloadingThis) "..." else "Вст.",
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalIdePalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceAlt)
            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = palette.accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalIdePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalIdePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = palette.textPrimary, fontSize = 13.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = palette.accent, checkedTrackColor = palette.accentMuted)
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val palette = LocalIdePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = palette.textSecondary, fontSize = 12.sp)
        Text(value, color = palette.textPrimary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }
}
