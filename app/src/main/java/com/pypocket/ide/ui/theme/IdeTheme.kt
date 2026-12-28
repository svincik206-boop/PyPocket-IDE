package com.pypocket.ide.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class IdeThemeId(val displayName: String) {
    CATPPUCCIN("Catppuccin Mocha"),
    ONE_DARK("One Dark"),
    DRACULA("Dracula"),
    SOLARIZED_LIGHT("Solarized Light")
}

data class SyntaxColors(
    val plain: Color,
    val keyword: Color,
    val builtin: Color,
    val string: Color,
    val comment: Color,
    val number: Color,
    val decorator: Color,
    val functionName: Color,
    val className: Color,
    val operator: Color,
    val searchMatchBg: Color,
    val searchActiveBg: Color
)

data class IdePalette(
    val id: IdeThemeId,
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val gutterBg: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentMuted: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val currentLineBg: Color,
    val errorLineBg: Color,
    val syntax: SyntaxColors
)

val CatppuccinMocha = IdePalette(
    id = IdeThemeId.CATPPUCCIN,
    isDark = true,
    bg = Color(0xFF1E1E2E),
    surface = Color(0xFF181825),
    surfaceAlt = Color(0xFF313244),
    gutterBg = Color(0xFF1B1B29),
    border = Color(0xFF45475A),
    textPrimary = Color(0xFFCDD6F4),
    textSecondary = Color(0xFF9399B2),
    accent = Color(0xFF89B4FA),
    accentMuted = Color(0xFF36415E),
    success = Color(0xFFA6E3A1),
    warning = Color(0xFFF9E2AF),
    error = Color(0xFFF38BA8),
    currentLineBg = Color(0xFF26273A),
    errorLineBg = Color(0x3DF38BA8),
    syntax = SyntaxColors(
        plain = Color(0xFFCDD6F4),
        keyword = Color(0xFFCBA6F7),
        builtin = Color(0xFFFAB387),
        string = Color(0xFFA6E3A1),
        comment = Color(0xFF6C7086),
        number = Color(0xFFF9E2AF),
        decorator = Color(0xFFF5C2E7),
        functionName = Color(0xFF89B4FA),
        className = Color(0xFFF9E2AF),
        operator = Color(0xFF89DCEB),
        searchMatchBg = Color(0x55F9E2AF),
        searchActiveBg = Color(0xAAF9E2AF)
    )
)

val OneDarkPalette = IdePalette(
    id = IdeThemeId.ONE_DARK,
    isDark = true,
    bg = Color(0xFF282C34),
    surface = Color(0xFF21252B),
    surfaceAlt = Color(0xFF323842),
    gutterBg = Color(0xFF242830),
    border = Color(0xFF3E4451),
    textPrimary = Color(0xFFABB2BF),
    textSecondary = Color(0xFF7F848E),
    accent = Color(0xFF61AFEF),
    accentMuted = Color(0xFF2C3E50),
    success = Color(0xFF98C379),
    warning = Color(0xFFE5C07B),
    error = Color(0xFFE06C75),
    currentLineBg = Color(0xFF2F343E),
    errorLineBg = Color(0x3DE06C75),
    syntax = SyntaxColors(
        plain = Color(0xFFABB2BF),
        keyword = Color(0xFFC678DD),
        builtin = Color(0xFFE5C07B),
        string = Color(0xFF98C379),
        comment = Color(0xFF5C6370),
        number = Color(0xFFD19A66),
        decorator = Color(0xFF56B6C2),
        functionName = Color(0xFF61AFEF),
        className = Color(0xFFE5C07B),
        operator = Color(0xFF56B6C2),
        searchMatchBg = Color(0x55E5C07B),
        searchActiveBg = Color(0xAAE5C07B)
    )
)

val DraculaPalette = IdePalette(
    id = IdeThemeId.DRACULA,
    isDark = true,
    bg = Color(0xFF282A36),
    surface = Color(0xFF21222C),
    surfaceAlt = Color(0xFF343746),
    gutterBg = Color(0xFF242632),
    border = Color(0xFF44475A),
    textPrimary = Color(0xFFF8F8F2),
    textSecondary = Color(0xFF9299B5),
    accent = Color(0xFFBD93F9),
    accentMuted = Color(0xFF3E3554),
    success = Color(0xFF50FA7B),
    warning = Color(0xFFF1FA8C),
    error = Color(0xFFFF5555),
    currentLineBg = Color(0xFF333647),
    errorLineBg = Color(0x3DFF5555),
    syntax = SyntaxColors(
        plain = Color(0xFFF8F8F2),
        keyword = Color(0xFFFF79C6),
        builtin = Color(0xFF8BE9FD),
        string = Color(0xFFF1FA8C),
        comment = Color(0xFF6272A4),
        number = Color(0xFFBD93F9),
        decorator = Color(0xFF50FA7B),
        functionName = Color(0xFF50FA7B),
        className = Color(0xFF8BE9FD),
        operator = Color(0xFFFF79C6),
        searchMatchBg = Color(0x55F1FA8C),
        searchActiveBg = Color(0xAAF1FA8C)
    )
)

val SolarizedLightPalette = IdePalette(
    id = IdeThemeId.SOLARIZED_LIGHT,
    isDark = false,
    bg = Color(0xFFFDF6E3),
    surface = Color(0xFFEEE8D5),
    surfaceAlt = Color(0xFFE5DFCB),
    gutterBg = Color(0xFFF4EDE0),
    border = Color(0xFFD3CBB7),
    textPrimary = Color(0xFF3B4A50),
    textSecondary = Color(0xFF657B83),
    accent = Color(0xFF268BD2),
    accentMuted = Color(0xFFD8E8F5),
    success = Color(0xFF5E7A00),
    warning = Color(0xFFB58900),
    error = Color(0xFFDC322F),
    currentLineBg = Color(0xFFF3ECD8),
    errorLineBg = Color(0x28DC322F),
    syntax = SyntaxColors(
        plain = Color(0xFF3B4A50),
        keyword = Color(0xFF859900),
        builtin = Color(0xFFCB4B16),
        string = Color(0xFF2AA198),
        comment = Color(0xFF93A1A1),
        number = Color(0xFFD33682),
        decorator = Color(0xFF6C71C4),
        functionName = Color(0xFF268BD2),
        className = Color(0xFFB58900),
        operator = Color(0xFF657B83),
        searchMatchBg = Color(0x55B58900),
        searchActiveBg = Color(0x99B58900)
    )
)

fun paletteFor(id: IdeThemeId): IdePalette = when (id) {
    IdeThemeId.CATPPUCCIN -> CatppuccinMocha
    IdeThemeId.ONE_DARK -> OneDarkPalette
    IdeThemeId.DRACULA -> DraculaPalette
    IdeThemeId.SOLARIZED_LIGHT -> SolarizedLightPalette
}

val LocalIdePalette = staticCompositionLocalOf { CatppuccinMocha }

private fun IdePalette.toColorScheme(): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF11111B),
            primaryContainer = accentMuted,
            onPrimaryContainer = textPrimary,
            secondary = success,
            background = bg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceAlt,
            onSurfaceVariant = textSecondary,
            outline = border,
            error = error
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accentMuted,
            onPrimaryContainer = textPrimary,
            secondary = success,
            background = bg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceAlt,
            onSurfaceVariant = textSecondary,
            outline = border,
            error = error
        )
    }
}

private val IdeTypography = Typography(
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun PyPocketTheme(
    themeId: IdeThemeId,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeId)
    CompositionLocalProvider(LocalIdePalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = IdeTypography,
            content = content
        )
    }
}
