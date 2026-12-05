package com.nabdh.storagecleaner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import com.nabdh.storagecleaner.ui.i18n.LocalAppStrings
import com.nabdh.storagecleaner.ui.i18n.stringsFor

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = SlateSecondary,
    onSecondary = SlateOnSecondary,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = SlateOnSecondaryContainer,
    tertiary = AmberTertiary,
    tertiaryContainer = AmberTertiaryContainer,
    error = DangerRed,
    errorContainer = DangerContainer,
    background = SurfaceLight,
    surface = SurfaceCardLight,
    surfaceVariant = Color(0xFFE7F0EC)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF67DBB1),
    onPrimary = Color(0xFF003826),
    primaryContainer = Color(0xFF005139),
    onPrimaryContainer = Color(0xFF85F8CC),
    secondary = Color(0xFF9CCBD8),
    onSecondary = Color(0xFF003540),
    secondaryContainer = Color(0xFF1A4B57),
    onSecondaryContainer = Color(0xFFB8E7F5),
    tertiary = Color(0xFFFFB869),
    tertiaryContainer = Color(0xFF744200),
    background = SurfaceDark,
    surface = SurfaceCardDark,
    surfaceVariant = Color(0xFF25312C)
)

@Composable
fun NabdhStorageCleanerTheme(
    language: AppLanguage = AppLanguage.EN,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalLayoutDirection provides language.layoutDirection,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
