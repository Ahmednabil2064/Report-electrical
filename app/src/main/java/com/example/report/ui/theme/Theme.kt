package com.example.report.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.R

object AppColors {
    val PrimaryDeep = Color(0xFF0C1E35)
    val Primary = Color(0xFF163254)
    val PrimaryDark = Color(0xFF0E223B)
    val PrimaryLight = Color(0xFF234B7A)
    val PrimarySoft = Color(0xFFEAF0F7)

    val Accent = Color(0xFFD97706)
    val AccentBright = Color(0xFFF59E0B)
    val AccentGold = Color(0xFFFCD34D)
    val AccentSoft = Color(0xFFFEF3C7)

    val WhatsApp = Color(0xFF16A34A)
    val WhatsAppDark = Color(0xFF15803D)

    val Background = Color(0xFFF2F5FA)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceMuted = Color(0xFFF7F9FC)
    val SurfaceTint = Color(0xFFEDF2F8)
    val Border = Color(0xFFDCE3EC)
    val BorderSubtle = Color(0xFFE8EDF4)

    val TextDark = Color(0xFF0B1626)
    val TextSecondary = Color(0xFF334155)
    val TextMuted = Color(0xFF64748B)
    val HeaderSub = Color(0xFFC6D4E6)

    val SuccessBg = Color(0xFFECFDF5)
    val SuccessBorder = Color(0xFF10B981)
    val SuccessText = Color(0xFF065F46)

    val WarningBg = Color(0xFFFFFBEB)
    val WarningBorder = Color(0xFFF59E0B)
    val WarningText = Color(0xFF92400E)

    val ErrorBg = Color(0xFFFEF2F2)
    val ErrorBorder = Color(0xFFFCA5A5)
    val ErrorText = Color(0xFFB91C1C)

    val InfoTeal = Color(0xFF0D9488)
    val InfoBlue = Color(0xFF0284C7)

    val HeroGradient: Brush
        get() = Brush.linearGradient(
            colors = listOf(PrimaryDeep, Primary, PrimaryLight),
        )

    val NameplateGradient: Brush
        get() = Brush.linearGradient(
            colors = listOf(Color(0xFF0E2036), Color(0xFF1B3A5E)),
        )
}

val CairoFontFamily = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
)

val DisplayFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold),
)

val MonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold),
)

private val ReportColorScheme = lightColorScheme(
    primary = AppColors.Primary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7F4),
    onPrimaryContainer = AppColors.PrimaryDeep,
    secondary = AppColors.Accent,
    onSecondary = Color.White,
    secondaryContainer = AppColors.AccentSoft,
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = AppColors.InfoTeal,
    onTertiary = Color.White,
    background = AppColors.Background,
    onBackground = AppColors.TextDark,
    surface = AppColors.Surface,
    onSurface = AppColors.TextDark,
    surfaceVariant = AppColors.SurfaceMuted,
    onSurfaceVariant = AppColors.TextMuted,
    outline = AppColors.Border,
    outlineVariant = AppColors.BorderSubtle,
    error = Color(0xFFDC2626),
    onError = Color.White,
)

private val ReportShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private val ReportTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 12.sp,
    ),
)

@Composable
fun ReportTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ReportColorScheme,
        typography = ReportTypography,
        shapes = ReportShapes,
        content = content,
    )
}
