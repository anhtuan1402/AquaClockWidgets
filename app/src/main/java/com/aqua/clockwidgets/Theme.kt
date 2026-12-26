package com.aqua.clockwidgets

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

fun useDark(mode: ThemeMode, system: Boolean) =
    when (mode) {
        ThemeMode.SYSTEM -> system
        ThemeMode.LIGHT -> false
        else -> true
    }

@Composable
fun AquaTheme(settings: Settings, content: @Composable () -> Unit) {
    val dark = useDark(settings.theme, isSystemInDarkTheme())
    val context = LocalContext.current
    val scheme =
        when {
            settings.dynamic && Build.VERSION.SDK_INT >= 31 ->
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            dark ->
                darkColorScheme(
                    primary = Color(0xff81ead5),
                    onPrimary = Color(0xff00382f),
                    secondaryContainer = Color(0xff174841),
                    onSecondaryContainer = Color(0xffafffec),
                    background = Color(0xff0d1719),
                    surface = Color(0xff0d1719),
                    surfaceContainer = Color(0xff182628),
                    surfaceContainerLow = Color(0xff131f21),
                    outlineVariant = Color(0xff354748),
                    surfaceVariant = Color(0xff223233),
                    onSurface = Color(0xffeaf6f2),
                    onSurfaceVariant = Color(0xffb4c9c6),
                )
            else ->
                lightColorScheme(
                    primary = Color(0xff00695d),
                    onPrimary = Color.White,
                    secondaryContainer = Color(0xffc5f5e9),
                    onSecondaryContainer = Color(0xff064c42),
                    background = Color(0xfff5f9f8),
                    surface = Color(0xfff5f9f8),
                    surfaceContainer = Color(0xffeaf2f0),
                    surfaceContainerLow = Color(0xffedf5f2),
                    outlineVariant = Color(0xffd1dfdc),
                    surfaceVariant = Color(0xffddeae8),
                    onSurface = Color(0xff102628),
                    onSurfaceVariant = Color(0xff475d5c),
                )
        }
    MaterialTheme(
        colorScheme =
            if (settings.theme == ThemeMode.BLACK)
                scheme.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceContainer = Color(0xff101010),
                    surfaceContainerLow = Color(0xff090909),
                )
            else scheme,
        content = content,
    )
}
