package com.example.data.model

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
  AMOLED("AMOLED"),
}

enum class PaletteStyle(val label: String) {
  DYNAMIC("Wallpaper"),
  TERRACOTTA("Terracotta"),
  SAGE("Forest Sage"),
  COBALT("Ocean"),
  LAVENDER("Lavender"),
}

enum class FeedDensity(val label: String) {
  COZY("Cozy"),
  COMPACT("Compact"),
  EDITORIAL("Editorial"),
}

enum class CornerStyle(val label: String, val cardRadiusDp: Int, val chipRadiusDp: Int) {
  SHARP("Crisp", 12, 8),
  BALANCED("Balanced", 20, 12),
  PILLOWY("Pillowy", 28, 16),
}

enum class FontScalePreset(val label: String, val multiplier: Float) {
  SMALL("Compact", 0.92f),
  DEFAULT("Standard", 1.0f),
  LARGE("Relaxed", 1.12f),
}

data class ThemeCustomization(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val paletteStyle: PaletteStyle = PaletteStyle.TERRACOTTA,
  val feedDensity: FeedDensity = FeedDensity.COZY,
  val cornerStyle: CornerStyle = CornerStyle.BALANCED,
  val fontScale: FontScalePreset = FontScalePreset.DEFAULT,
)
