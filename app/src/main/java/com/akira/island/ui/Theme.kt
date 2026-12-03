package com.akira.island.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Тёмная тема с лавандовым акцентом, как на скриншотах. */
object Ui {
    val Bg = Color(0xFF14151B)
    val Card = Color(0xFF202127)
    val CardBorder = Color(0xFF303139)
    val IconBg = Color(0xFF2F3039)
    val Primary = Color(0xFFC9ACFF)
    val OnPrimary = Color(0xFF30253E)
    val Text = Color(0xFFF5F4FC)
    val Sub = Color(0xFFC0BFCA)
    val Divider = Color(0xFF34353D)
    val Nav = Color(0xFF1C1D25)
    val Pink = Color(0xFFFBDDF4)
    val Outline = Color(0xFF878593)
    val InactiveTrack = Color(0xFF51515D)
    val ValueBg = Color(0xFF35303F)
    val PreviewStart = Color(0xFF353044)
    val PreviewEnd = Color(0xFF292533)
    val PreviewLight = Color(0xFF55476D)
    val PreviewBorder = Color(0xFF584C69)
}

/** Цвета значков у пунктов настроек — как в «Настройках» iPhone: у каждой категории свой. */
object Tile {
    val Blue = Color(0xFF0A84FF)
    val Green = Color(0xFF34C759)
    val Orange = Color(0xFFFF9F0A)
    val Red = Color(0xFFFF453A)
    val Purple = Color(0xFFBF5AF2)
    val Pink = Color(0xFFFF2D78)
    val Teal = Color(0xFF30B0C7)
    val Indigo = Color(0xFF5E5CE6)
    val Yellow = Color(0xFFFFB800)
    val Gray = Color(0xFF8E8E93)
    val Battery = Color(0xFF9BDBB3)
    val Connection = Color(0xFF9FCFFF)
    val Music = Color(0xFFEAAACF)
    val Time = Color(0xFFF2CA94)
    val Device = Color(0xFF99D4DB)
}

@Composable
fun IslandTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Ui.Primary,
            onPrimary = Ui.OnPrimary,
            secondary = Ui.Primary,
            background = Ui.Bg,
            onBackground = Ui.Text,
            surface = Ui.Card,
            onSurface = Ui.Text,
            surfaceVariant = Ui.IconBg,
            onSurfaceVariant = Ui.Sub,
            surfaceContainerHigh = Ui.Card,
            outline = Ui.Outline,
            outlineVariant = Ui.CardBorder,
        ),
        typography = InterTypography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(20.dp),
            extraLarge = RoundedCornerShape(22.dp),
        ),
        content = content,
    )
}
