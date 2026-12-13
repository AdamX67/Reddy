package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.PaletteStyle
import com.example.data.model.ThemeCustomization
import com.example.data.model.ThemeMode

@Composable
fun ReadPureTheme(
  customization: ThemeCustomization = ThemeCustomization(),
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark =
    when (customization.themeMode) {
      ThemeMode.SYSTEM -> systemDark
      ThemeMode.LIGHT -> false
      ThemeMode.DARK,
      ThemeMode.AMOLED -> true
    }

  val context = LocalContext.current
  val baseScheme =
    when (customization.paletteStyle) {
      PaletteStyle.DYNAMIC -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
          if (isDark) TerracottaDark else TerracottaLight
        }
      }
      PaletteStyle.TERRACOTTA -> if (isDark) TerracottaDark else TerracottaLight
      PaletteStyle.SAGE -> if (isDark) SageDark else SageLight
      PaletteStyle.COBALT -> if (isDark) CobaltDark else CobaltLight
      PaletteStyle.LAVENDER -> if (isDark) LavenderDark else LavenderLight
    }

  val colorScheme =
    if (customization.themeMode == ThemeMode.AMOLED) baseScheme.withAmoledBlack()
    else baseScheme

  val shapes =
    remember(customization.cornerStyle) {
      val cardDp = customization.cornerStyle.cardRadiusDp.dp
      val chipDp = customization.cornerStyle.chipRadiusDp.dp
      Shapes(
        extraSmall = RoundedCornerShape((chipDp - 4.dp).coerceAtLeast(4.dp)),
        small = RoundedCornerShape(chipDp),
        medium = RoundedCornerShape(cardDp),
        large = RoundedCornerShape(cardDp + 4.dp),
        extraLarge = RoundedCornerShape(cardDp + 8.dp),
      )
    }

  val typography =
    remember(customization.fontScale) {
      buildShantellTypography(customization.fontScale.multiplier)
    }

  MaterialTheme(
    colorScheme = colorScheme,
    shapes = shapes,
    typography = typography,
    content = content,
  )
}
