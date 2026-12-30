package com.truecamhd.myapp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Primary SLT Mobitel-inspired blue-and-white palette
val BrandNavy = Color(0xFF002B5C)
val BrandBlue = Color(0xFF0066CC)
val BrandBlueBright = Color(0xFF147CE5)
val BrandCyan = Color(0xFF00A8E8)
val BrandBlueSoft = Color(0xFFEAF3FF)
val BrandBlueTint = Color(0xFFD6E8FF)

val SurfaceBg = Color(0xFFF3F7FC)
val CardWhite = Color(0xFFFFFFFF)
val TextPrimary = Color(0xFF0F1E33)
val TextSecondary = Color(0xFF56677F)
val TextTertiary = Color(0xFF8393A8)
val BorderSoft = Color(0xFFE0E8F2)

val WarningAmber = Color(0xFFD97706)
val WarningAmberSoft = Color(0xFFFEF3C7)
val SuccessGreen = Color(0xFF059669)
val SuccessGreenSoft = Color(0xFFD1FAE5)
val DangerRed = Color(0xFFDC2626)
val DangerRedSoft = Color(0xFFFEE2E2)

private val TrueCamColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoft,
    onPrimaryContainer = BrandNavy,
    secondary = BrandCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F4FC),
    onSecondaryContainer = BrandNavy,
    tertiary = BrandNavy,
    onTertiary = Color.White,
    background = SurfaceBg,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFEBF1F8),
    onSurfaceVariant = TextSecondary,
    outline = BorderSoft,
    outlineVariant = Color(0xFFEBF0F7),
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

// Generous line heights ensure crisp legibility in both Sinhala and English scripts
private val TrueCamTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
        color = TextPrimary
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp,
        color = TextPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
        color = TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = TextPrimary
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = TextSecondary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = TextSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        color = TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.3.sp,
        color = TextTertiary
    )
)

@Composable
fun MyTrueCamHDTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TrueCamColorScheme,
        typography = TrueCamTypography,
        content = content
    )
}
