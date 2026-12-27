package ca.directdemocracycanada.android.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalDDColors = staticCompositionLocalOf { DDLightColors }
val LocalDDSpacing = staticCompositionLocalOf { DDSpacing() }
val LocalDDTypography = staticCompositionLocalOf { DDTypography() }
val LocalDDMotion = staticCompositionLocalOf { DDMotion() }

object DDTheme {
    val colors: DDColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDDColors.current

    val spacing: DDSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalDDSpacing.current

    val typography: DDTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalDDTypography.current

    val motion: DDMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalDDMotion.current
}

/**
 * DirectDemocracy theme wrapper. Material 3 is used strictly as a substrate;
 * dynamic wallpaper colors are NEVER enabled.
 */
@Composable
fun DirectDemocracyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentStyle: DDProfileAvatarStyle = DDProfileAvatarStyle.CLASSIC,
    content: @Composable () -> Unit,
) {
    val baseColors = if (darkTheme) DDDarkColors else DDLightColors
    val ddColors = baseColors.withAccent(accentStyle)
    val spacing = DDSpacing()
    val typography = DDTypography()
    val motion = DDMotion()

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = ddColors.brandPurple,
            onPrimary = ddColors.onInk,
            background = ddColors.background,
            onBackground = ddColors.textPrimary,
            surface = ddColors.cardBackground,
            onSurface = ddColors.textPrimary,
            surfaceVariant = ddColors.secondaryBackground,
            onSurfaceVariant = ddColors.textSecondary,
            error = ddColors.red,
            outline = ddColors.borderSubtle,
        )
    } else {
        lightColorScheme(
            primary = ddColors.brandPurple,
            onPrimary = ddColors.onInk,
            background = ddColors.background,
            onBackground = ddColors.textPrimary,
            surface = ddColors.cardBackground,
            onSurface = ddColors.textPrimary,
            surfaceVariant = ddColors.secondaryBackground,
            onSurfaceVariant = ddColors.textSecondary,
            error = ddColors.red,
            outline = ddColors.borderSubtle,
        )
    }

    CompositionLocalProvider(
        LocalDDColors provides ddColors,
        LocalDDSpacing provides spacing,
        LocalDDTypography provides typography,
        LocalDDMotion provides motion,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content,
        )
    }
}
