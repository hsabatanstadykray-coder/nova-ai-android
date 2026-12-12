package app.nova.chat.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

val NovaViolet = Color(0xFF8B7CFF)
val NovaMint = Color(0xFF22D3A6)
val NovaAmber = Color(0xFFFFB454)
val NovaCoral = Color(0xFFFF7A90)
val NovaBlue = Color(0xFF4EA7FF)
val NovaBg = Color(0xFF08090F)
val NovaSurface = Color(0xFF10121B)
val NovaSurfaceVariant = Color(0xFF181B28)
val NovaText = Color(0xFFF6F7FB)
val NovaMuted = Color(0xFF8E95A8)
val NovaLine = Color(0x1FFFFFFF)

private val DarkColors = darkColorScheme(
    primary = NovaViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2A2452),
    onPrimaryContainer = Color(0xFFECE9FF),
    secondary = NovaMint,
    onSecondary = Color(0xFF002118),
    secondaryContainer = Color(0xFF073B31),
    onSecondaryContainer = Color(0xFFB9FFE9),
    tertiary = NovaAmber,
    onTertiary = Color(0xFF2B1A00),
    background = NovaBg,
    onBackground = NovaText,
    surface = NovaSurface,
    onSurface = NovaText,
    surfaceVariant = NovaSurfaceVariant,
    onSurfaceVariant = Color(0xFFC4C9D8),
    outline = Color(0xFF353A4C),
    outlineVariant = NovaLine,
    error = NovaCoral,
    onError = Color(0xFF2B0710),
    errorContainer = Color(0xFF4B1726),
    onErrorContainer = Color(0xFFFFD9E0)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5F4BDB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E4FF),
    onPrimaryContainer = Color(0xFF1D154D),
    secondary = Color(0xFF087F68),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC8F7EB),
    onSecondaryContainer = Color(0xFF00251D),
    tertiary = Color(0xFF8B5B00),
    onTertiary = Color.White,
    background = Color(0xFFF7F7FB),
    onBackground = Color(0xFF171921),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF171921),
    surfaceVariant = Color(0xFFEDEFF5),
    onSurfaceVariant = Color(0xFF505669),
    outline = Color(0xFFC2C6D2),
    outlineVariant = Color(0xFFE1E4EC),
    error = Color(0xFFB3263E),
    onError = Color.White,
    errorContainer = Color(0xFFFFD9E0),
    onErrorContainer = Color(0xFF41000E)
)

private val NovaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 44.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 36.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 30.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 26.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 18.sp
    )
)

@Composable
fun NovaTheme(
    themeMode: String,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "light" -> false
        "system" -> systemDark
        else -> true
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (useDark) DarkColors else LightColors,
            typography = NovaTypography,
            content = content
        )
    }
}
