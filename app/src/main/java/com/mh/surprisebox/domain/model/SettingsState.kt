package com.mh.surprisebox.domain.model

data class SettingsState(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)
