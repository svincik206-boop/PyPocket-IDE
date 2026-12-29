package com.pypocket.ide.data

import android.content.Context
import com.pypocket.ide.ui.theme.IdeThemeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("pypocket_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<IdeSettings> = _settings.asStateFlow()

    private fun load(): IdeSettings {
        val themeName = prefs.getString("theme_id", IdeThemeId.CATPPUCCIN.name)
        val themeId = runCatching { IdeThemeId.valueOf(themeName ?: "") }
            .getOrDefault(IdeThemeId.CATPPUCCIN)
        return IdeSettings(
            themeId = themeId,
            fontSizeSp = prefs.getInt("font_size_sp", 14).coerceIn(11, 24),
            tabSize = if (prefs.getInt("tab_size", 4) == 2) 2 else 4,
            wordWrap = prefs.getBoolean("word_wrap", false),
            showLineNumbers = prefs.getBoolean("show_line_numbers", true),
            showSymbolBar = prefs.getBoolean("show_symbol_bar", true),
            autoSave = prefs.getBoolean("auto_save", true),
            releaseRepo = prefs.getString("release_repo", "svincik206-boop/PyPocket-IDE")
                ?.takeIf { it.isNotBlank() } ?: "svincik206-boop/PyPocket-IDE"
        )
    }

    fun update(transform: (IdeSettings) -> IdeSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString("theme_id", next.themeId.name)
            .putInt("font_size_sp", next.fontSizeSp)
            .putInt("tab_size", next.tabSize)
            .putBoolean("word_wrap", next.wordWrap)
            .putBoolean("show_line_numbers", next.showLineNumbers)
            .putBoolean("show_symbol_bar", next.showSymbolBar)
            .putBoolean("auto_save", next.autoSave)
            .putString("release_repo", next.releaseRepo.trim())
            .apply()
    }
}
