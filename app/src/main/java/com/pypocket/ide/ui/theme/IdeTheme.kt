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

enum class IdeThemeId(val displayName: String, val isDark: Boolean) {
    // Dark themes (12)
    CATPPUCCIN("Catppuccin Mocha", true),
    CATPPUCCIN_MACCHIATO("Catppuccin Macchiato", true),
    ONE_DARK("One Dark", true),
    DRACULA("Dracula", true),
    TOKYO_NIGHT("Tokyo Night", true),
    NORD("Nord", true),
    GRUVBOX_DARK("Gruvbox Dark", true),
    MONOKAI_PRO("Monokai Pro", true),
    GITHUB_DARK("GitHub Dark", true),
    SOLARIZED_DARK("Solarized Dark", true),
    ROSE_PINE("Rosé Pine", true),
    AYU_DARK("Ayu Dark", true),

    // Light themes (4)
    CATPPUCCIN_LATTE("Catppuccin Latte", false),
    GRUVBOX_LIGHT("Gruvbox Light", false),
    GITHUB_LIGHT("GitHub Light", false),
    SOLARIZED_LIGHT("Solarized Light", false)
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

val CatppuccinMacchiato = IdePalette(
    id = IdeThemeId.CATPPUCCIN_MACCHIATO,
    isDark = true,
    bg = Color(0xFF24273A),
    surface = Color(0xFF1E2030),
    surfaceAlt = Color(0xFF363A4F),
    gutterBg = Color(0xFF202334),
    border = Color(0xFF494D64),
    textPrimary = Color(0xFFCAD3F5),
    textSecondary = Color(0xFF939AB7),
    accent = Color(0xFF8AADF4),
    accentMuted = Color(0xFF364261),
    success = Color(0xFFA6DA95),
    warning = Color(0xFFEED49F),
    error = Color(0xFFED8796),
    currentLineBg = Color(0xFF2C3046),
    errorLineBg = Color(0x3DED8796),
    syntax = SyntaxColors(
        plain = Color(0xFFCAD3F5),
        keyword = Color(0xFFC6A0F6),
        builtin = Color(0xFFF5A97F),
        string = Color(0xFFA6DA95),
        comment = Color(0xFF6E738D),
        number = Color(0xFFEED49F),
        decorator = Color(0xFFF5BDE6),
        functionName = Color(0xFF8AADF4),
        className = Color(0xFFEED49F),
        operator = Color(0xFF91D7E3),
        searchMatchBg = Color(0x55EED49F),
        searchActiveBg = Color(0xAAEED49F)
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

val TokyoNightPalette = IdePalette(
    id = IdeThemeId.TOKYO_NIGHT,
    isDark = true,
    bg = Color(0xFF1A1B26),
    surface = Color(0xFF16161E),
    surfaceAlt = Color(0xFF24283B),
    gutterBg = Color(0xFF171822),
    border = Color(0xFF3B4261),
    textPrimary = Color(0xFFC0CAF5),
    textSecondary = Color(0xFF787C99),
    accent = Color(0xFF7AA2F7),
    accentMuted = Color(0xFF283457),
    success = Color(0xFF9ECE6A),
    warning = Color(0xFFE0AF68),
    error = Color(0xFFF7768E),
    currentLineBg = Color(0xFF232535),
    errorLineBg = Color(0x3DF7768E),
    syntax = SyntaxColors(
        plain = Color(0xFFC0CAF5),
        keyword = Color(0xFFBB9AF7),
        builtin = Color(0xFF2AC3DE),
        string = Color(0xFF9ECE6A),
        comment = Color(0xFF565F89),
        number = Color(0xFFFF9E64),
        decorator = Color(0xFF7DCFFF),
        functionName = Color(0xFF7AA2F7),
        className = Color(0xFFE0AF68),
        operator = Color(0xFF89DDFF),
        searchMatchBg = Color(0x55E0AF68),
        searchActiveBg = Color(0xAAE0AF68)
    )
)

val NordPalette = IdePalette(
    id = IdeThemeId.NORD,
    isDark = true,
    bg = Color(0xFF2E3440),
    surface = Color(0xFF272C36),
    surfaceAlt = Color(0xFF3B4252),
    gutterBg = Color(0xFF2A303B),
    border = Color(0xFF4C566A),
    textPrimary = Color(0xFFD8DEE9),
    textSecondary = Color(0xFF8F9AA9),
    accent = Color(0xFF88C0D0),
    accentMuted = Color(0xFF384959),
    success = Color(0xFFA3BE8C),
    warning = Color(0xFFEBCB8B),
    error = Color(0xFFBF616A),
    currentLineBg = Color(0xFF363D4B),
    errorLineBg = Color(0x3DBF616A),
    syntax = SyntaxColors(
        plain = Color(0xFFD8DEE9),
        keyword = Color(0xFF81A1C1),
        builtin = Color(0xFF8FBCBB),
        string = Color(0xFFA3BE8C),
        comment = Color(0xFF616E88),
        number = Color(0xFFB48EAD),
        decorator = Color(0xFFD08770),
        functionName = Color(0xFF88C0D0),
        className = Color(0xFFEBCB8B),
        operator = Color(0xFF81A1C1),
        searchMatchBg = Color(0x55EBCB8B),
        searchActiveBg = Color(0xAAEBCB8B)
    )
)

val GruvboxDarkPalette = IdePalette(
    id = IdeThemeId.GRUVBOX_DARK,
    isDark = true,
    bg = Color(0xFF282828),
    surface = Color(0xFF1D2021),
    surfaceAlt = Color(0xFF3C3836),
    gutterBg = Color(0xFF232323),
    border = Color(0xFF504945),
    textPrimary = Color(0xFFEBDBB2),
    textSecondary = Color(0xFFA89984),
    accent = Color(0xFF83A598),
    accentMuted = Color(0xFF3D4B47),
    success = Color(0xFFB8BB26),
    warning = Color(0xFFFABD2F),
    error = Color(0xFFFB4934),
    currentLineBg = Color(0xFF32302F),
    errorLineBg = Color(0x3DFB4934),
    syntax = SyntaxColors(
        plain = Color(0xFFEBDBB2),
        keyword = Color(0xFFFB4934),
        builtin = Color(0xFFFE8019),
        string = Color(0xFFB8BB26),
        comment = Color(0xFF928374),
        number = Color(0xFFD3869B),
        decorator = Color(0xFF8EC07C),
        functionName = Color(0xFFFABD2F),
        className = Color(0xFF83A598),
        operator = Color(0xFFFE8019),
        searchMatchBg = Color(0x55FABD2F),
        searchActiveBg = Color(0xAAFABD2F)
    )
)

val MonokaiProPalette = IdePalette(
    id = IdeThemeId.MONOKAI_PRO,
    isDark = true,
    bg = Color(0xFF2D2A2E),
    surface = Color(0xFF221F22),
    surfaceAlt = Color(0xFF403E41),
    gutterBg = Color(0xFF272428),
    border = Color(0xFF5B595C),
    textPrimary = Color(0xFFFCFCFA),
    textSecondary = Color(0xFF939293),
    accent = Color(0xFFFFD866),
    accentMuted = Color(0xFF4C4331),
    success = Color(0xFFA9DC76),
    warning = Color(0xFFFC9867),
    error = Color(0xFFFF6188),
    currentLineBg = Color(0xFF38353A),
    errorLineBg = Color(0x3DFF6188),
    syntax = SyntaxColors(
        plain = Color(0xFFFCFCFA),
        keyword = Color(0xFFFF6188),
        builtin = Color(0xFF78DCE8),
        string = Color(0xFFFFD866),
        comment = Color(0xFF727072),
        number = Color(0xFFAB9DF2),
        decorator = Color(0xFFFC9867),
        functionName = Color(0xFFA9DC76),
        className = Color(0xFF78DCE8),
        operator = Color(0xFFFF6188),
        searchMatchBg = Color(0x55FFD866),
        searchActiveBg = Color(0xAAFFD866)
    )
)

val GitHubDarkPalette = IdePalette(
    id = IdeThemeId.GITHUB_DARK,
    isDark = true,
    bg = Color(0xFF0D1117),
    surface = Color(0xFF010409),
    surfaceAlt = Color(0xFF161B22),
    gutterBg = Color(0xFF090D12),
    border = Color(0xFF30363D),
    textPrimary = Color(0xFFE6EDF3),
    textSecondary = Color(0xFF8B949E),
    accent = Color(0xFF58A6FF),
    accentMuted = Color(0xFF1F3654),
    success = Color(0xFF3FB950),
    warning = Color(0xFFD29922),
    error = Color(0xFFF85149),
    currentLineBg = Color(0xFF161B22),
    errorLineBg = Color(0x3DF85149),
    syntax = SyntaxColors(
        plain = Color(0xFFE6EDF3),
        keyword = Color(0xFFFF7B72),
        builtin = Color(0xFFFFA657),
        string = Color(0xFFA5D6FF),
        comment = Color(0xFF8B949E),
        number = Color(0xFF79C0FF),
        decorator = Color(0xFFD2A8FF),
        functionName = Color(0xFFD2A8FF),
        className = Color(0xFFFFA657),
        operator = Color(0xFFFF7B72),
        searchMatchBg = Color(0x55D29922),
        searchActiveBg = Color(0xAAD29922)
    )
)

val SolarizedDarkPalette = IdePalette(
    id = IdeThemeId.SOLARIZED_DARK,
    isDark = true,
    bg = Color(0xFF002B36),
    surface = Color(0xFF00212B),
    surfaceAlt = Color(0xFF073642),
    gutterBg = Color(0xFF002630),
    border = Color(0xFF234B56),
    textPrimary = Color(0xFF93A1A1),
    textSecondary = Color(0xFF657B83),
    accent = Color(0xFF268BD2),
    accentMuted = Color(0xFF0F4463),
    success = Color(0xFF859900),
    warning = Color(0xFFB58900),
    error = Color(0xFFDC322F),
    currentLineBg = Color(0xFF073642),
    errorLineBg = Color(0x3DDC322F),
    syntax = SyntaxColors(
        plain = Color(0xFF93A1A1),
        keyword = Color(0xFF859900),
        builtin = Color(0xFFCB4B16),
        string = Color(0xFF2AA198),
        comment = Color(0xFF586E75),
        number = Color(0xFFD33682),
        decorator = Color(0xFF6C71C4),
        functionName = Color(0xFF268BD2),
        className = Color(0xFFB58900),
        operator = Color(0xFF839496),
        searchMatchBg = Color(0x55B58900),
        searchActiveBg = Color(0xAAB58900)
    )
)

val RosePinePalette = IdePalette(
    id = IdeThemeId.ROSE_PINE,
    isDark = true,
    bg = Color(0xFF191724),
    surface = Color(0xFF14121E),
    surfaceAlt = Color(0xFF26233A),
    gutterBg = Color(0xFF161421),
    border = Color(0xFF403D52),
    textPrimary = Color(0xFFE0DEF4),
    textSecondary = Color(0xFF908CAA),
    accent = Color(0xFFC4A7E7),
    accentMuted = Color(0xFF392E4F),
    success = Color(0xFF9CCFD8),
    warning = Color(0xFFF6C177),
    error = Color(0xFFEB6F92),
    currentLineBg = Color(0xFF211E31),
    errorLineBg = Color(0x3DEB6F92),
    syntax = SyntaxColors(
        plain = Color(0xFFE0DEF4),
        keyword = Color(0xFF31748F),
        builtin = Color(0xFFEBBCBA),
        string = Color(0xFFF6C177),
        comment = Color(0xFF6E6A86),
        number = Color(0xFFEB6F92),
        decorator = Color(0xFFC4A7E7),
        functionName = Color(0xFFEBBCBA),
        className = Color(0xFF9CCFD8),
        operator = Color(0xFF908CAA),
        searchMatchBg = Color(0x55F6C177),
        searchActiveBg = Color(0xAAF6C177)
    )
)

val AyuDarkPalette = IdePalette(
    id = IdeThemeId.AYU_DARK,
    isDark = true,
    bg = Color(0xFF0B0E14),
    surface = Color(0xFF080A0F),
    surfaceAlt = Color(0xFF161B26),
    gutterBg = Color(0xFF090C11),
    border = Color(0xFF2A3140),
    textPrimary = Color(0xFFBFBDB6),
    textSecondary = Color(0xFF6C7380),
    accent = Color(0xFFE6B450),
    accentMuted = Color(0xFF3B3220),
    success = Color(0xFF7FD962),
    warning = Color(0xFFFFB454),
    error = Color(0xFFD95757),
    currentLineBg = Color(0xFF131721),
    errorLineBg = Color(0x3DD95757),
    syntax = SyntaxColors(
        plain = Color(0xFFBFBDB6),
        keyword = Color(0xFFFF8F40),
        builtin = Color(0xFFFFB454),
        string = Color(0xFFAAD94C),
        comment = Color(0xFF636A72),
        number = Color(0xFFD2A6FF),
        decorator = Color(0xFF39BAE6),
        functionName = Color(0xFFFFB454),
        className = Color(0xFF59C2FF),
        operator = Color(0xFFF29668),
        searchMatchBg = Color(0x55E6B450),
        searchActiveBg = Color(0xAAE6B450)
    )
)

val CatppuccinLatte = IdePalette(
    id = IdeThemeId.CATPPUCCIN_LATTE,
    isDark = false,
    bg = Color(0xFFEFF1F5),
    surface = Color(0xFFE6E9EF),
    surfaceAlt = Color(0xFFDCE0E8),
    gutterBg = Color(0xFFE8EBF0),
    border = Color(0xFFBCC0CC),
    textPrimary = Color(0xFF4C4F69),
    textSecondary = Color(0xFF6C6F85),
    accent = Color(0xFF1E66F5),
    accentMuted = Color(0xFFCFDEFA),
    success = Color(0xFF40A02B),
    warning = Color(0xFFDF8E1D),
    error = Color(0xFFD20F39),
    currentLineBg = Color(0xFFE3E6EE),
    errorLineBg = Color(0x28D20F39),
    syntax = SyntaxColors(
        plain = Color(0xFF4C4F69),
        keyword = Color(0xFF8839EF),
        builtin = Color(0xFFFE640B),
        string = Color(0xFF40A02B),
        comment = Color(0xFF8C8FA1),
        number = Color(0xFFDF8E1D),
        decorator = Color(0xFFEA76CB),
        functionName = Color(0xFF1E66F5),
        className = Color(0xFFDF8E1D),
        operator = Color(0xFF04A5E5),
        searchMatchBg = Color(0x55DF8E1D),
        searchActiveBg = Color(0x99DF8E1D)
    )
)

val GruvboxLightPalette = IdePalette(
    id = IdeThemeId.GRUVBOX_LIGHT,
    isDark = false,
    bg = Color(0xFFFBF1C7),
    surface = Color(0xFFF2E5BC),
    surfaceAlt = Color(0xFFEBDBB2),
    gutterBg = Color(0xFFF4E9C0),
    border = Color(0xFFD5C4A1),
    textPrimary = Color(0xFF3C3836),
    textSecondary = Color(0xFF665C54),
    accent = Color(0xFF076678),
    accentMuted = Color(0xFFCCE0E3),
    success = Color(0xFF79740E),
    warning = Color(0xFFB57614),
    error = Color(0xFF9D0006),
    currentLineBg = Color(0xFFF0E4BC),
    errorLineBg = Color(0x289D0006),
    syntax = SyntaxColors(
        plain = Color(0xFF3C3836),
        keyword = Color(0xFF9D0006),
        builtin = Color(0xFFAF3A03),
        string = Color(0xFF79740E),
        comment = Color(0xFF928374),
        number = Color(0xFF8F3F71),
        decorator = Color(0xFF427B58),
        functionName = Color(0xFFB57614),
        className = Color(0xFF076678),
        operator = Color(0xFFAF3A03),
        searchMatchBg = Color(0x55B57614),
        searchActiveBg = Color(0x99B57614)
    )
)

val GitHubLightPalette = IdePalette(
    id = IdeThemeId.GITHUB_LIGHT,
    isDark = false,
    bg = Color(0xFFFFFFFF),
    surface = Color(0xFFF6F8FA),
    surfaceAlt = Color(0xFFEFF2F5),
    gutterBg = Color(0xFFF8FAFC),
    border = Color(0xFFD0D7DE),
    textPrimary = Color(0xFF1F2328),
    textSecondary = Color(0xFF57606A),
    accent = Color(0xFF0969DA),
    accentMuted = Color(0xFFDDF4FF),
    success = Color(0xFF1A7F37),
    warning = Color(0xFF9A6700),
    error = Color(0xFFCF222E),
    currentLineBg = Color(0xFFF3F6F9),
    errorLineBg = Color(0x28CF222E),
    syntax = SyntaxColors(
        plain = Color(0xFF1F2328),
        keyword = Color(0xFFCF222E),
        builtin = Color(0xFF953800),
        string = Color(0xFF0A3069),
        comment = Color(0xFF6E7781),
        number = Color(0xFF0550AE),
        decorator = Color(0xFF8250DF),
        functionName = Color(0xFF8250DF),
        className = Color(0xFF953800),
        operator = Color(0xFFCF222E),
        searchMatchBg = Color(0x55FFF8C5),
        searchActiveBg = Color(0xAAFFDF5D)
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
    IdeThemeId.CATPPUCCIN_MACCHIATO -> CatppuccinMacchiato
    IdeThemeId.ONE_DARK -> OneDarkPalette
    IdeThemeId.DRACULA -> DraculaPalette
    IdeThemeId.TOKYO_NIGHT -> TokyoNightPalette
    IdeThemeId.NORD -> NordPalette
    IdeThemeId.GRUVBOX_DARK -> GruvboxDarkPalette
    IdeThemeId.MONOKAI_PRO -> MonokaiProPalette
    IdeThemeId.GITHUB_DARK -> GitHubDarkPalette
    IdeThemeId.SOLARIZED_DARK -> SolarizedDarkPalette
    IdeThemeId.ROSE_PINE -> RosePinePalette
    IdeThemeId.AYU_DARK -> AyuDarkPalette
    IdeThemeId.CATPPUCCIN_LATTE -> CatppuccinLatte
    IdeThemeId.GRUVBOX_LIGHT -> GruvboxLightPalette
    IdeThemeId.GITHUB_LIGHT -> GitHubLightPalette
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
