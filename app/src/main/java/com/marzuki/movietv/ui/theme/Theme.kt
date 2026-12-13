package com.marzuki.movietv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val MarzukiGold = Color(0xFFE8B44F)
val MarzukiGoldSoft = Color(0xFFFFD98A)
val MarzukiBlack = Color(0xFF08080B)
val MarzukiSurface = Color(0xFF14141A)
val MarzukiSurfaceHigh = Color(0xFF22222B)
val MarzukiText = Color(0xFFF2F2F7)
val MarzukiTextDim = Color(0xFFA8A8B6)

private val MarzukiTypography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = 42.sp,
            lineHeight = 46.sp,
        ),
        headlineMedium = headlineMedium.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
        ),
        titleLarge = titleLarge.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
        ),
        titleMedium = titleMedium.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
        ),
        bodyMedium = bodyMedium.copy(lineHeight = 21.sp),
    )
}

@Composable
fun MarzukiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = MarzukiGold,
            onPrimary = Color(0xFF231803),
            secondary = MarzukiGoldSoft,
            onSecondary = Color(0xFF231803),
            background = MarzukiBlack,
            onBackground = MarzukiText,
            surface = MarzukiSurface,
            onSurface = MarzukiText,
            surfaceVariant = MarzukiSurfaceHigh,
            onSurfaceVariant = MarzukiTextDim,
            outline = Color(0xFF3A3A46),
        ),
        typography = MarzukiTypography,
        content = content,
    )
}
