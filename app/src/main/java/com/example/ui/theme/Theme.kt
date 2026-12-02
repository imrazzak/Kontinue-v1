package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode

@Immutable
data class KontinueExtendedColors(
    val bg: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    val line: Color,
    val accentStart: Color,
    val accentEnd: Color,
    val soft: Color,
    val danger: Color,
    val isDark: Boolean
)

val LocalKontinueColors = staticCompositionLocalOf {
    KontinueExtendedColors(
        bg = BgLight,
        card = CardLight,
        text = TextLight,
        muted = MutedLight,
        line = LineLight,
        accentStart = TealPrimaryLight,
        accentEnd = TealSecondaryLight,
        soft = TealSoftLight,
        danger = DangerLight,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = TealSoftLight,
    onPrimaryContainer = TealPrimaryLight,
    secondary = TealSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = TealSoftLight,
    onSecondaryContainer = TextLight,
    background = BgLight,
    onBackground = TextLight,
    surface = CardLight,
    onSurface = TextLight,
    surfaceVariant = BgLight,
    onSurfaceVariant = MutedLight,
    outline = LineLight,
    outlineVariant = LineLight,
    error = DangerLight,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = Color(0xFF042420),
    primaryContainer = TealSoftDark,
    onPrimaryContainer = TealPrimaryDark,
    secondary = TealSecondaryDark,
    onSecondary = Color.White,
    secondaryContainer = TealSoftDark,
    onSecondaryContainer = TextDark,
    background = BgDark,
    onBackground = TextDark,
    surface = CardDark,
    onSurface = TextDark,
    surfaceVariant = BgDark,
    onSurfaceVariant = MutedDark,
    outline = LineDark,
    outlineVariant = LineDark,
    error = DangerDark,
    onError = Color(0xFF2B0705)
)

private val KontinueShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun KontinueTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extended = if (useDark) {
        KontinueExtendedColors(
            bg = BgDark,
            card = CardDark,
            text = TextDark,
            muted = MutedDark,
            line = LineDark,
            accentStart = TealPrimaryDark,
            accentEnd = TealSecondaryDark,
            soft = TealSoftDark,
            danger = DangerDark,
            isDark = true
        )
    } else {
        KontinueExtendedColors(
            bg = BgLight,
            card = CardLight,
            text = TextLight,
            muted = MutedLight,
            line = LineLight,
            accentStart = TealPrimaryLight,
            accentEnd = TealSecondaryLight,
            soft = TealSoftLight,
            danger = DangerLight,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalKontinueColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KontinueTypography,
            shapes = KontinueShapes,
            content = content
        )
    }
}
