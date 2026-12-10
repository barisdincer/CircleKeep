package com.barisdincer.circlekeep.data

data class UserPreferences(
    val displayName: String = "",
    val initials: String = "",
    val avatarColorKey: String = "sage",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.SAGE,
    val searchButtonEnabled: Boolean = true,
) {
    val displayInitials: String
        get() = initials.trim()
            .ifBlank { displayName.turkishInitials(maxChars = 2) }
            .ifBlank { "CK" }
            .take(3)
            .toTurkishUppercase()
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class ThemePalette(val key: String) {
    SAGE("sage"),
    INK("ink"),
    OLIVE("olive"),
    PLUM("plum");

    companion object {
        fun fromKey(key: String?): ThemePalette {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) || it.name.equals(key, ignoreCase = true) }
                ?: SAGE
        }
    }
}
