package com.ellellsee.ladybug.domain.model

enum class ThemeMode(val label: String, val description: String) {
    LIGHT(
        label = "Light",
        description = "Always use Ladybug's warm linen light theme"
    ),
    DARK(
        label = "Dark",
        description = "Always use Ladybug's deep espresso dark theme"
    ),
    SYSTEM(
        label = "Auto",
        description = "Follows your device's light or dark theme setting"
    )
}
