package com.jiaobei.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiaobei.app.data.settings.ThemeId

@Immutable
data class JbPalette(
    val id: ThemeId,
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean,
    val paper: Color,
    val paperDeep: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val ink: Color,
    val inkMuted: Color,
    val cinnabar: Color,
    val cinnabarDeep: Color,
    val gold: Color,
    val goldSoft: Color,
    val jade: Color,
    val wood: Color,
    val woodDark: Color,
    val woodLight: Color,
    val shadow: Color,
    val highlight: Color,
    val onCinnabar: Color,
    val onGold: Color,
    val onWood: Color,
)

object JbPalettes {
    val Cinnabar = JbPalette(
        id = ThemeId.CINNABAR,
        displayName = "朱砂笺",
        subtitle = "暖纸 · 朱砂 · 鎏金边",
        isDark = false,
        paper = Color(0xFFF3E5CC),
        paperDeep = Color(0xFFE5CFA9),
        surface = Color(0xFFF7ECD7),
        surfaceRaised = Color(0xFFFCF5E8),
        ink = Color(0xFF2B1A12),
        inkMuted = Color(0xFF6E5644),
        cinnabar = Color(0xFFB53328),
        cinnabarDeep = Color(0xFF7E2019),
        gold = Color(0xFFB4863C),
        goldSoft = Color(0xFFD9B676),
        jade = Color(0xFF3E7168),
        wood = Color(0xFF9A6338),
        woodDark = Color(0xFF57351F),
        woodLight = Color(0xFFD7A66B),
        shadow = Color(0xFF3A2416),
        highlight = Color(0xFFFFFAF0),
        onCinnabar = Color(0xFFFFF6E6),
        onGold = Color(0xFF34200F),
        onWood = Color(0xFFFFF4E2),
    )

    val Indigo = JbPalette(
        id = ThemeId.INDIGO,
        displayName = "青黛卷",
        subtitle = "冷纸 · 青黛 · 松烟墨",
        isDark = false,
        paper = Color(0xFFE7ECE6),
        paperDeep = Color(0xFFCFDBD5),
        surface = Color(0xFFF0F4EE),
        surfaceRaised = Color(0xFFF8FAF5),
        ink = Color(0xFF152B31),
        inkMuted = Color(0xFF50676C),
        cinnabar = Color(0xFFA53A32),
        cinnabarDeep = Color(0xFF70231E),
        gold = Color(0xFF9B7C3D),
        goldSoft = Color(0xFFC8AF77),
        jade = Color(0xFF2D6C66),
        wood = Color(0xFF7A5238),
        woodDark = Color(0xFF3F2C20),
        woodLight = Color(0xFFB98B62),
        shadow = Color(0xFF1B3036),
        highlight = Color(0xFFFAFDF8),
        onCinnabar = Color(0xFFF8F3E8),
        onGold = Color(0xFF1B2A2D),
        onWood = Color(0xFFF7F2E7),
    )

    val Lacquer = JbPalette(
        id = ThemeId.LACQUER,
        displayName = "玄漆描金",
        subtitle = "玄漆 · 描金 · 朱砂印",
        isDark = true,
        paper = Color(0xFF17110E),
        paperDeep = Color(0xFF0D0907),
        surface = Color(0xFF231A15),
        surfaceRaised = Color(0xFF2E211A),
        ink = Color(0xFFF2E2C4),
        inkMuted = Color(0xFFB9A58A),
        cinnabar = Color(0xFFD85543),
        cinnabarDeep = Color(0xFF9B3328),
        gold = Color(0xFFD6AA57),
        goldSoft = Color(0xFF8D6B35),
        jade = Color(0xFF67A798),
        wood = Color(0xFFB37A45),
        woodDark = Color(0xFF4A2C1A),
        woodLight = Color(0xFFE0B17A),
        shadow = Color(0xFF000000),
        highlight = Color(0xFF4D3728),
        onCinnabar = Color(0xFF1C0F0B),
        onGold = Color(0xFF20150D),
        onWood = Color(0xFF1A110C),
    )

    val Sandalwood = JbPalette(
        id = ThemeId.SANDALWOOD,
        displayName = "檀木简",
        subtitle = "檀木 · 米色 · 松绿",
        isDark = false,
        paper = Color(0xFFE9DBC3),
        paperDeep = Color(0xFFD8C3A1),
        surface = Color(0xFFF1E6D2),
        surfaceRaised = Color(0xFFF9F0E0),
        ink = Color(0xFF342116),
        inkMuted = Color(0xFF725943),
        cinnabar = Color(0xFF9E3B2D),
        cinnabarDeep = Color(0xFF6C251B),
        gold = Color(0xFFAD8444),
        goldSoft = Color(0xFFD3B37B),
        jade = Color(0xFF4E6E51),
        wood = Color(0xFF86562F),
        woodDark = Color(0xFF4A2B16),
        woodLight = Color(0xFFCFA06A),
        shadow = Color(0xFF34200F),
        highlight = Color(0xFFFFF8EB),
        onCinnabar = Color(0xFFFFF5E4),
        onGold = Color(0xFF2E1D10),
        onWood = Color(0xFFFFF4E2),
    )

    fun of(id: ThemeId): JbPalette = when (id) {
        ThemeId.CINNABAR -> Cinnabar
        ThemeId.INDIGO -> Indigo
        ThemeId.LACQUER -> Lacquer
        ThemeId.SANDALWOOD -> Sandalwood
    }

    val all: List<JbPalette> = listOf(Cinnabar, Indigo, Lacquer, Sandalwood)
}

val LocalJbPalette = staticCompositionLocalOf { JbPalettes.Cinnabar }

object JbTheme {
    val palette: JbPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalJbPalette.current
}

private val JbSerif = FontFamily.Serif
private val JbSans = FontFamily.SansSerif

private val JbTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = JbSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        letterSpacing = 2.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = JbSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        letterSpacing = 1.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = JbSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 33.sp,
        letterSpacing = 0.6.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = JbSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 29.sp,
        letterSpacing = 0.4.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = JbSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = JbSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 23.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = JbSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = JbSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 26.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = JbSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = JbSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = JbSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.4.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = JbSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = JbSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    ),
)

private val JbShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun JiaoBeiTheme(
    themeId: ThemeId,
    content: @Composable () -> Unit,
) {
    val palette = JbPalettes.of(themeId)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.cinnabar,
            onPrimary = palette.onCinnabar,
            secondary = palette.gold,
            onSecondary = palette.onGold,
            background = palette.paper,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceRaised,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.goldSoft,
            error = palette.cinnabar,
            onError = palette.onCinnabar,
        )
    } else {
        lightColorScheme(
            primary = palette.cinnabar,
            onPrimary = palette.onCinnabar,
            secondary = palette.gold,
            onSecondary = palette.onGold,
            background = palette.paper,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceRaised,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.goldSoft,
            error = palette.cinnabar,
            onError = palette.onCinnabar,
        )
    }
    CompositionLocalProvider(LocalJbPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JbTypography,
            shapes = JbShapes,
            content = content,
        )
    }
}