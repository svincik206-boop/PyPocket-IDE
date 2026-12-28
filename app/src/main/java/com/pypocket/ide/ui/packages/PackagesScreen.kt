package com.pypocket.ide.ui.packages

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pypocket.ide.python.PythonPackageInfo
import com.pypocket.ide.ui.IdeUiState
import com.pypocket.ide.ui.theme.LocalIdePalette

@Composable
fun PackagesScreen(
    state: IdeUiState,
    onSearch: (String) -> Unit,
    onInstall: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val palette = LocalIdePalette.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = PyPI Search, 1 = Installed
    var directSpec by remember { mutableStateOf("") }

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
                Icon(Icons.Default.Inventory2, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Менеджер пакетів PyPI",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                if (state.isPackageBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accent)
                } else {
                    IconButton(onClick = onRefresh, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Refresh, "Оновити", tint = palette.textSecondary)
                    }
                }
            }
        }

        // Tabs: PyPI / Installed
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surfaceAlt)
                .padding(3.dp)
        ) {
            listOf("Каталог PyPI", "Встановлені (${state.installedPackages.size})").forEachIndexed { idx, title ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) palette.accent else Color.Transparent)
                        .clickable { selectedTab = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (active) Color(0xFF11111B) else palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Direct install input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = directSpec,
                onValueChange = {
                    directSpec = it
                    if (selectedTab == 0) onSearch(it)
                },
                placeholder = { Text("напр. requests або tabulate==0.9.0", color = palette.textSecondary, fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = palette.textSecondary, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                color = if (directSpec.isNotBlank() && !state.isPackageBusy) palette.accent else palette.surfaceAlt,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(52.dp)
                    .clickable(enabled = directSpec.isNotBlank() && !state.isPackageBusy) {
                        onInstall(directSpec.trim())
                    }
            ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "pip +",
                        color = if (directSpec.isNotBlank() && !state.isPackageBusy) Color(0xFF11111B) else palette.textSecondary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Install logs panel
        if (state.packageLogs.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                state.packageLogs.takeLast(5).forEach { line ->
                    val col = when {
                        line.startsWith("✓") -> palette.success
                        line.startsWith("✗") -> palette.error
                        line.startsWith("⚠") -> palette.warning
                        else -> palette.textSecondary
                    }
                    Text(line, color = col, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        } else {
            Text(
                text = "Встановлює pure-Python пакети (*-none-any.whl) з PyPI напряму на пристрій. Нативні C/Rust пакети додаються у app/build.gradle.kts (Chaquopy pip).",
                color = palette.textSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }

        val itemsList = if (selectedTab == 0) state.searchPackagesResult else state.installedPackages
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(itemsList, key = { "${selectedTab}_${it.name}" }) { pkg ->
                PackageCard(
                    pkg = pkg,
                    isInstalledTab = selectedTab == 1,
                    busy = state.isPackageBusy,
                    onInstall = { onInstall(pkg.name) },
                    onUninstall = { onUninstall(pkg.name) }
                )
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PackageCard(
    pkg: PythonPackageInfo,
    isInstalledTab: Boolean,
    busy: Boolean,
    onInstall: () -> Unit,
    onUninstall: () -> Unit
) {
    val palette = LocalIdePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = pkg.name,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp
                )
                if (pkg.version.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = pkg.version,
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                if (!pkg.isPurePython) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "native",
                        color = palette.warning,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .background(palette.warning.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            if (pkg.summary.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = pkg.summary,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        if (isInstalledTab) {
            if (pkg.isUserInstalled) {
                IconButton(onClick = onUninstall, enabled = !busy) {
                    Icon(Icons.Default.Delete, "Видалити", tint = palette.error)
                }
            } else {
                Text(
                    text = "stdlib",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        } else {
            Surface(
                color = if (!busy) palette.accentMuted else palette.surfaceAlt,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable(enabled = !busy, onClick = onInstall)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Download, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Вст.", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
