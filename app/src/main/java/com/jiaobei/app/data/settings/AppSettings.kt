package com.jiaobei.app.data.settings

enum class ThemeId(val storageKey: String) {
    CINNABAR("cinnabar"),
    INDIGO("indigo"),
    LACQUER("lacquer"),
    SANDALWOOD("sandalwood"),
    ;

    companion object {
        val DEFAULT: ThemeId = CINNABAR

        fun fromStorageKey(value: String?): ThemeId =
            entries.firstOrNull { it.storageKey == value } ?: DEFAULT
    }
}

/**
 * The single persisted settings model. DataStore is the only owner of these values;
 * UI state is derived from [SettingsRepository.settings] and nothing keeps a second copy.
 */
data class AppSettings(
    val theme: ThemeId = ThemeId.DEFAULT,
    val shakeEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
)