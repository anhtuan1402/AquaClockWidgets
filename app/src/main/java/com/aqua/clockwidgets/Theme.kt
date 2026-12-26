package com.aqua.clockwidgets

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

fun useDark(mode: ThemeMode, system: Boolean) =
    when (mode) {
        ThemeMode.SYSTEM -> system
        ThemeMode.LIGHT -> false
        else -> true
    }

// Aqua Studio: restrained ink surfaces, mineral accents and editorial scale.
private val studioType = Typography(
    displaySmall = TextStyle(fontSize = 38.sp, lineHeight = 42.sp, fontWeight = FontWeight.Light, letterSpacing = (-1.6).sp),
    headlineLarge = TextStyle(fontSize = 30.sp, lineHeight = 35.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.1).sp),
    headlineSmall = TextStyle(fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium, letterSpacing = (-.6).sp),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
)
private val studioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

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
                    background = Color(0xff101116),
                    surface = Color(0xff101116),
                    surfaceContainer = Color(0xff20222b),
                    surfaceContainerLow = Color(0xff191b23),
                    outlineVariant = Color(0xff393d49),
                    surfaceVariant = Color(0xff292c36),
                    onSurface = Color(0xffeaf6f2),
                    onSurfaceVariant = Color(0xffb4c9c6),
                )
            else ->
                lightColorScheme(
                    primary = Color(0xff00695d),
                    onPrimary = Color.White,
                    secondaryContainer = Color(0xffc5f5e9),
                    onSecondaryContainer = Color(0xff064c42),
                    background = Color(0xfff7f6f2),
                    surface = Color(0xfff7f6f2),
                    surfaceContainer = Color(0xffecebe5),
                    surfaceContainerLow = Color(0xfff0efe9),
                    outlineVariant = Color(0xffd9d8d0),
                    surfaceVariant = Color(0xffe5e4dc),
                    onSurface = Color(0xff212525),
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
        typography = studioType,
        shapes = studioShapes,
        content = content,
    )
}
