package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AppThemeMode

private val AtlasLightColorScheme = lightColorScheme(
    primary = AtlasNavy,
    onPrimary = Color.White,
    primaryContainer = OceanBlueSoft,
    onPrimaryContainer = AtlasNavy,
    secondary = GeographyTeal,
    onSecondary = Color.White,
    secondaryContainer = GeographyTealSoft,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = HistoryAmber,
    onTertiary = Color.White,
    tertiaryContainer = HistoryAmberSoft,
    onTertiaryContainer = Color(0xFF78350F),
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkSecondary,
    outline = BorderHairline,
    error = WrongRed,
    onError = Color.White,
    errorContainer = WrongRedSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val AtlasDarkColorScheme = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    onPrimary = Color(0xFF082F49),
    primaryContainer = Color(0xFF123452),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFFCD34D),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B131E),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF121E2D),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1C2B3D),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF283A50),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

private val AtlasShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SSTMapMasterTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) AtlasDarkColorScheme else AtlasLightColorScheme,
        typography = AppTypography,
        shapes = AtlasShapes,
        content = content
    )
}
