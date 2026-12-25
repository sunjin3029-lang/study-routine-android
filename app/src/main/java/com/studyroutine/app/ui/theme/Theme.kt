package com.studyroutine.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.studyroutine.app.data.SubjectTag

object StudyPalette {
    val CanvasLight = Color(0xFFF4F6FA)
    val CardLight = Color(0xFFFFFFFF)
    val BorderLight = Color(0xFFE2E8F0)
    val Navy = Color(0xFF0F172A)
    val NavySoft = Color(0xFF1E293B)
    val TextPrimaryLight = Color(0xFF0F172A)
    val TextSecondaryLight = Color(0xFF475569)

    val CanvasDark = Color(0xFF0B1120)
    val CardDark = Color(0xFF141C2F)
    val BorderDark = Color(0xFF26324B)
    val TextPrimaryDark = Color(0xFFF1F5F9)
    val TextSecondaryDark = Color(0xFF94A3B8)

    val MathBlue = Color(0xFF2563EB)
    val MathBlueBg = Color(0xFFEFF6FF)
    val EnglishTeal = Color(0xFF0D9488)
    val EnglishTealBg = Color(0xFFF0FDFA)
    val KoreanAmber = Color(0xFFD97706)
    val KoreanAmberBg = Color(0xFFFFFBEB)
    val MixedViolet = Color(0xFF7C3AED)
    val MixedVioletBg = Color(0xFFF5F3FF)
    val BrunchSky = Color(0xFF0284C7)
    val BrunchSkyBg = Color(0xFFF0F9FF)
    val RestSlate = Color(0xFF64748B)
    val RestSlateBg = Color(0xFFF8FAFC)
    val DangerRed = Color(0xFFDC2626)
    val DangerRedBg = Color(0xFFFEF2F2)
    val SuccessGreen = Color(0xFF16A34A)
    val SuccessGreenBg = Color(0xFFF0FDF4)
}

data class SubjectColors(
    val accent: Color,
    val softBg: Color
)

fun subjectColors(tag: SubjectTag): SubjectColors = when (tag) {
    SubjectTag.MATH -> SubjectColors(StudyPalette.MathBlue, StudyPalette.MathBlueBg)
    SubjectTag.ENGLISH -> SubjectColors(StudyPalette.EnglishTeal, StudyPalette.EnglishTealBg)
    SubjectTag.KOREAN -> SubjectColors(StudyPalette.KoreanAmber, StudyPalette.KoreanAmberBg)
    SubjectTag.MIXED_KOR_ENG -> SubjectColors(StudyPalette.MixedViolet, StudyPalette.MixedVioletBg)
    SubjectTag.SHIFT_MORNING -> SubjectColors(StudyPalette.MathBlue, StudyPalette.MathBlueBg)
    SubjectTag.SHIFT_BRUNCH -> SubjectColors(StudyPalette.BrunchSky, StudyPalette.BrunchSkyBg)
    SubjectTag.SHIFT_LUNCH -> SubjectColors(StudyPalette.EnglishTeal, StudyPalette.EnglishTealBg)
    SubjectTag.SHIFT_DINNER -> SubjectColors(StudyPalette.KoreanAmber, StudyPalette.KoreanAmberBg)
    SubjectTag.REST -> SubjectColors(StudyPalette.RestSlate, StudyPalette.RestSlateBg)
}

private val LightColorScheme = lightColorScheme(
    primary = StudyPalette.MathBlue,
    onPrimary = Color.White,
    primaryContainer = StudyPalette.MathBlueBg,
    onPrimaryContainer = StudyPalette.Navy,
    secondary = StudyPalette.EnglishTeal,
    onSecondary = Color.White,
    secondaryContainer = StudyPalette.EnglishTealBg,
    onSecondaryContainer = StudyPalette.Navy,
    tertiary = StudyPalette.MixedViolet,
    background = StudyPalette.CanvasLight,
    onBackground = StudyPalette.TextPrimaryLight,
    surface = StudyPalette.CardLight,
    onSurface = StudyPalette.TextPrimaryLight,
    surfaceVariant = Color(0xFFEFF2F7),
    onSurfaceVariant = StudyPalette.TextSecondaryLight,
    outline = StudyPalette.BorderLight,
    error = StudyPalette.DangerRed,
    errorContainer = StudyPalette.DangerRedBg
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = StudyPalette.Navy,
    primaryContainer = Color(0xFF172554),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF2DD4BF),
    onSecondary = StudyPalette.Navy,
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFA78BFA),
    background = StudyPalette.CanvasDark,
    onBackground = StudyPalette.TextPrimaryDark,
    surface = StudyPalette.CardDark,
    onSurface = StudyPalette.TextPrimaryDark,
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = StudyPalette.TextSecondaryDark,
    outline = StudyPalette.BorderDark,
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF450A0A)
)

private val StudyTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 17.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 14.sp
    )
)

@Composable
fun StudyRoutineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = StudyTypography,
        content = content
    )
}
