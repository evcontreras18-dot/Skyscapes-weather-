package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val SkyScapeDarkScheme = darkColorScheme(
    primary = SkyCyanPrimary,
    onPrimary = SkyObsidian,
    primaryContainer = Color(0xFF143C5E),
    onPrimaryContainer = TextPrimaryDark,
    secondary = SkyAzureSecondary,
    onSecondary = SkyObsidian,
    secondaryContainer = SkySurfaceVariant,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = SunGoldAccent,
    onTertiary = SkyObsidian,
    background = SkyObsidian,
    onBackground = TextPrimaryDark,
    surface = SkyDeepNavy,
    onSurface = TextPrimaryDark,
    surfaceVariant = SkySurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = SkyBorderSubtle,
    error = AlertCoral
)

private val SkyScapeLightScheme = lightColorScheme(
    primary = DayPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E6FA),
    onPrimaryContainer = DayOnSurface,
    secondary = DaySecondary,
    onSecondary = Color.White,
    secondaryContainer = DaySurfaceContainer,
    onSecondaryContainer = DayOnSurface,
    tertiary = DayTertiary,
    onTertiary = Color.White,
    background = DaySurface,
    onBackground = DayOnSurface,
    surface = Color.White,
    onSurface = DayOnSurface,
    surfaceVariant = DaySurfaceContainer,
    onSurfaceVariant = DayOnSurfaceVariant,
    outline = Color(0x330B5CAD),
    error = AlertCoral
)

val SkyScapeShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun SkyScapeTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> SkyScapeDarkScheme
        else -> SkyScapeLightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SkyScapeTypography,
        shapes = SkyScapeShapes,
        content = content
    )
}
