package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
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

private val LightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = PaleMint,
    onPrimaryContainer = DeepForest,
    secondary = LeafGreen,
    onSecondary = Color.White,
    secondaryContainer = SageSurfaceVariant,
    onSecondaryContainer = ForestEmerald,
    tertiary = MintAccent,
    onTertiary = Color.White,
    background = SageSurface,
    onBackground = DeepForest,
    surface = WarmWhite,
    onSurface = DeepForest,
    surfaceVariant = SageSurfaceVariant,
    onSurfaceVariant = Color(0xFF3E5647),
    outline = Color(0xFFB7C9BE),
    outlineVariant = Color(0xFFDDE7E0),
    error = DiseaseCrimson,
    onError = Color.White,
    errorContainer = DiseaseCrimsonContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftSage,
    onPrimary = DeepForest,
    primaryContainer = LeafGreen,
    onPrimaryContainer = PaleMint,
    secondary = MintAccent,
    onSecondary = Color.White,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = LightSageText,
    tertiary = SoftSage,
    onTertiary = DeepForest,
    background = DarkForestBg,
    onBackground = LightSageText,
    surface = DarkSurface,
    onSurface = LightSageText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = MutedSageText,
    outline = DarkOutline,
    outlineVariant = Color(0xFF23382C),
    error = DiseaseCrimsonDark,
    onError = Color(0xFF450A0A),
    errorContainer = DiseaseCrimsonContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

val PhytoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PhytoScanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PhytoShapes,
        content = content
    )
}
