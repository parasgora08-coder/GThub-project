package com.paras.contactbook.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.paras.contactbook.core.designsystem.AppAccent
import com.paras.contactbook.core.designsystem.AvatarFrameStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.customizationDataStore by preferencesDataStore(name = "ui_customization")

enum class ContactViewMode(val displayName: String) {
    CARDS("Futuristic Cards"),
    COMPACT("Compact List"),
    GRID("Photo Grid")
}

enum class AppThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

data class UserCustomization(
    val accent: AppAccent = AppAccent.CYBER_CYAN,
    val avatarStyle: AvatarFrameStyle = AvatarFrameStyle.SQUIRCLE,
    val viewMode: ContactViewMode = ContactViewMode.CARDS,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val fontScale: Float = 1.0f,
    val confirmBeforeCall: Boolean = false,
    val showPhoneInList: Boolean = true
)

class CustomizationStore(private val context: Context) {
    private object Keys {
        val ACCENT = stringPreferencesKey("accent")
        val AVATAR_STYLE = stringPreferencesKey("avatar_style")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED = booleanPreferencesKey("amoled")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val CONFIRM_CALL = booleanPreferencesKey("confirm_call")
        val SHOW_PHONE = booleanPreferencesKey("show_phone")
    }

    val customizationFlow: Flow<UserCustomization> = context.customizationDataStore.data.map { prefs ->
        UserCustomization(
            accent = prefs[Keys.ACCENT]?.let { runCatching { AppAccent.valueOf(it) }.getOrNull() }
                ?: AppAccent.CYBER_CYAN,
            avatarStyle = prefs[Keys.AVATAR_STYLE]?.let {
                runCatching { AvatarFrameStyle.valueOf(it) }.getOrNull()
            } ?: AvatarFrameStyle.SQUIRCLE,
            viewMode = prefs[Keys.VIEW_MODE]?.let {
                runCatching { ContactViewMode.valueOf(it) }.getOrNull()
            } ?: ContactViewMode.CARDS,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { AppThemeMode.valueOf(it) }.getOrNull()
            } ?: AppThemeMode.SYSTEM,
            amoledBlack = prefs[Keys.AMOLED] ?: false,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            confirmBeforeCall = prefs[Keys.CONFIRM_CALL] ?: false,
            showPhoneInList = prefs[Keys.SHOW_PHONE] ?: true
        )
    }

    suspend fun setAccent(accent: AppAccent) {
        context.customizationDataStore.edit { it[Keys.ACCENT] = accent.name }
    }

    suspend fun setAvatarStyle(style: AvatarFrameStyle) {
        context.customizationDataStore.edit { it[Keys.AVATAR_STYLE] = style.name }
    }

    suspend fun setViewMode(mode: ContactViewMode) {
        context.customizationDataStore.edit { it[Keys.VIEW_MODE] = mode.name }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.customizationDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.customizationDataStore.edit { it[Keys.AMOLED] = enabled }
    }

    suspend fun setFontScale(scale: Float) {
        context.customizationDataStore.edit { it[Keys.FONT_SCALE] = scale }
    }

    suspend fun setConfirmBeforeCall(enabled: Boolean) {
        context.customizationDataStore.edit { it[Keys.CONFIRM_CALL] = enabled }
    }

    suspend fun setShowPhoneInList(enabled: Boolean) {
        context.customizationDataStore.edit { it[Keys.SHOW_PHONE] = enabled }
    }
}