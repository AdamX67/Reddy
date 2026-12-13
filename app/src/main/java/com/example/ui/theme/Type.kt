package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val ShantellSansFontFamily =
  FontFamily(
    Font(R.font.shantell_sans, FontWeight.Normal),
    Font(R.font.shantell_sans, FontWeight.Medium),
    Font(R.font.shantell_sans, FontWeight.SemiBold),
    Font(R.font.shantell_sans, FontWeight.Bold),
  )

fun buildShantellTypography(scale: Float = 1.0f): Typography =
  Typography(
    displayLarge =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (52f * scale).sp,
        lineHeight = (60f * scale).sp,
        letterSpacing = (-0.25).sp,
      ),
    displayMedium =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (40f * scale).sp,
        lineHeight = (48f * scale).sp,
      ),
    displaySmall =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (32f * scale).sp,
        lineHeight = (40f * scale).sp,
      ),
    headlineLarge =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (28f * scale).sp,
        lineHeight = (36f * scale).sp,
      ),
    headlineMedium =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (24f * scale).sp,
        lineHeight = (32f * scale).sp,
      ),
    headlineSmall =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (21f * scale).sp,
        lineHeight = (28f * scale).sp,
      ),
    titleLarge =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (19f * scale).sp,
        lineHeight = (26f * scale).sp,
      ),
    titleMedium =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (16f * scale).sp,
        lineHeight = (23f * scale).sp,
        letterSpacing = 0.1.sp,
      ),
    titleSmall =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (14f * scale).sp,
        lineHeight = (20f * scale).sp,
        letterSpacing = 0.1.sp,
      ),
    bodyLarge =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (15.5f * scale).sp,
        lineHeight = (23f * scale).sp,
        letterSpacing = 0.15.sp,
      ),
    bodyMedium =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (14f * scale).sp,
        lineHeight = (20f * scale).sp,
        letterSpacing = 0.15.sp,
      ),
    bodySmall =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (12f * scale).sp,
        lineHeight = (17f * scale).sp,
        letterSpacing = 0.2.sp,
      ),
    labelLarge =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (14f * scale).sp,
        lineHeight = (20f * scale).sp,
        letterSpacing = 0.1.sp,
      ),
    labelMedium =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (12f * scale).sp,
        lineHeight = (16f * scale).sp,
        letterSpacing = 0.3.sp,
      ),
    labelSmall =
      TextStyle(
        fontFamily = ShantellSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (11f * scale).sp,
        lineHeight = (15f * scale).sp,
        letterSpacing = 0.3.sp,
      ),
  )
