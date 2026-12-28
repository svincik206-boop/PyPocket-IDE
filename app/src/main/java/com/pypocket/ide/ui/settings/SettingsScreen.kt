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
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pypocket.ide.editor.PythonSyntaxHighlighter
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
    onAutoSaveChange: (Boolean) -> Unit
) {
    val palette = LocalIdePalette.current
    val settings = state.settings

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
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme Selector
            SectionCard(title = "Тема оформлення", icon = Icons.Default.Palette) {
                IdeThemeId.entries.chunked(2).forEach { rowThemes ->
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
                                Text(
                                    text = id.displayName,
                                    color = preview.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    listOf(
                                        preview.syntax.keyword,
                                        preview.syntax.functionName,
                                        preview.syntax.string,
                                        preview.syntax.number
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
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            // Editor Options
            SectionCard(title = "Редактор коду") {
                val previewCode = "def hello(name):\n    # Прев’ю шрифту\n    return f\"Привіт, {name}!\"  # 42"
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
                                    color = if (active) androidx.compose.ui.graphics.Color(0xFF11111B) else palette.textPrimary,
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

            // Runtime Info
            SectionCard(title = "Середовище Python", icon = Icons.Default.Memory) {
                val info = state.runtimeInfo
                InfoRow("Інтерпретатор", "${info?.implementation ?: "CPython"} ${info?.pythonVersion ?: "3.12"}")
                InfoRow("Платформа", "${info?.platform ?: "android"} (${info?.machine ?: "arm64"})")
                InfoRow("Встановлені пакети", "${state.installedPackages.size}")
                InfoRow("Активний проєкт", state.activeProject?.name ?: "—")
            }
        }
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
