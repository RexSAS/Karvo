package com.karvo.data

/** Saved by name, so the order here is only the order in the picker. Alpine Glass is Alpine Night with frosted glass tiles. */
enum class ThemeChoice { ALPINE_GLASS, ALPINE_NIGHT, CLASSIC }

/** Parses a stored theme name; missing or unknown values fall back to Alpine Glass (the default). */
fun themeChoiceOf(name: String?): ThemeChoice =
    ThemeChoice.entries.firstOrNull { it.name == name } ?: ThemeChoice.ALPINE_GLASS
