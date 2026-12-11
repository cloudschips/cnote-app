package com.cnote.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cnote.app.data.model.AppSettingsState
import com.cnote.app.data.model.DEFAULT_QUICK_FONTS
import com.cnote.app.data.model.DEFAULT_STICKER_SHORTCUTS
import com.cnote.app.data.model.LockType
import com.cnote.app.data.model.QuickFontShortcut
import com.cnote.app.data.model.StickerPresetId
import com.cnote.app.data.model.StickerStyleConfig
import com.cnote.app.data.model.TagBoxStyleId
import com.cnote.app.data.model.TagCatalog
import com.cnote.app.security.SecurityVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "cnote_settings")

class SettingsRepository(
    private val context: Context,
    private val securityVault: SecurityVault
) {
    private val json = Json { ignoreUnknownKeys = true }

    val settingsFlow: Flow<AppSettingsState> = context.settingsDataStore.data.map { prefs ->
        val defaultStickerMap = StickerPresetId.entries.associate { it.wireId to it.defaultStyle() }
        val storedDefaults = prefs[KEY_STICKER_DEFAULTS]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, StickerStyleConfig>>(raw) }.getOrNull()
        } ?: emptyMap()

        val shortcuts = prefs[KEY_STICKER_SHORTCUTS]?.let { raw ->
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrNull()
        } ?: DEFAULT_STICKER_SHORTCUTS

        val quickFonts = prefs[KEY_QUICK_FONTS]?.let { raw ->
            runCatching { json.decodeFromString<List<QuickFontShortcut>>(raw) }.getOrNull()
        } ?: DEFAULT_QUICK_FONTS

        AppSettingsState(
            hasCompletedOnboarding = prefs[KEY_ONBOARDING_DONE] ?: false,
            nickname = prefs[KEY_NICKNAME] ?: "Cnote",
            avatarEmoji = prefs[KEY_AVATAR_EMOJI] ?: "🦊",
            avatarFileName = prefs[KEY_AVATAR_FILE],
            themeId = prefs[KEY_THEME_ID] ?: "multi_color",
            multiColorIndex = prefs[KEY_MULTI_COLOR_INDEX] ?: 0,
            darkMode = prefs[KEY_DARK_MODE] ?: false,
            lockType = LockType.fromWireId(prefs[KEY_LOCK_TYPE]),
            biometricEnabled = prefs[KEY_BIOMETRIC_ENABLED] ?: false,
            autoLockSeconds = prefs[KEY_AUTO_LOCK_SECONDS] ?: 60,
            preventScreenshot = prefs[KEY_PREVENT_SCREENSHOT] ?: false,
            securityQuestion = prefs[KEY_SECURITY_QUESTION] ?: "",
            securityHint = prefs[KEY_SECURITY_HINT] ?: "",
            hasSecurityAnswer = securityVault.hasSecurityAnswer(),
            titleFontFamily = prefs[KEY_TITLE_FONT] ?: "CnoteSong",
            bodyFontFamily = prefs[KEY_BODY_FONT] ?: "CnoteHei",
            defaultIndentChars = prefs[KEY_DEFAULT_INDENT] ?: 4,
            autoFetchLocationWeather = prefs[KEY_AUTO_FETCH_LOC_WEATHER] ?: false,
            quickFonts = quickFonts.take(3),
            stickerShortcuts = shortcuts.take(3),
            stickerDefaults = defaultStickerMap + storedDefaults,
            lastMapLat = prefs[KEY_LAST_MAP_LAT],
            lastMapLon = prefs[KEY_LAST_MAP_LON],
            tagBoxStyle = TagBoxStyleId.fromWireId(prefs[KEY_TAG_BOX_STYLE]),
            tagBoxColorHex = TagCatalog.normalizeOptionalHex(prefs[KEY_TAG_BOX_COLOR]),
            seasonOverride = prefs[KEY_SEASON_OVERRIDE]?.takeIf { it.isNotBlank() },
            periodOverride = prefs[KEY_PERIOD_OVERRIDE]?.takeIf { it.isNotBlank() },
            weatherOverride = prefs[KEY_WEATHER_OVERRIDE]?.takeIf { it.isNotBlank() },
            cachedWeatherWireId = prefs[KEY_CACHED_WEATHER]?.takeIf { it.isNotBlank() },
            cachedWeatherAt = prefs[KEY_CACHED_WEATHER_AT] ?: 0L
        )
    }

    suspend fun getCurrentSettings(): AppSettingsState = settingsFlow.first()

    suspend fun completeOnboarding(nickname: String, avatarEmoji: String?, avatarFileName: String?) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_DONE] = true
            prefs[KEY_NICKNAME] = nickname.trim().ifBlank { "Cnote" }
            if (avatarEmoji != null) {
                prefs[KEY_AVATAR_EMOJI] = avatarEmoji
                prefs.remove(KEY_AVATAR_FILE)
            } else if (avatarFileName != null) {
                prefs[KEY_AVATAR_FILE] = avatarFileName
                prefs.remove(KEY_AVATAR_EMOJI)
            }
        }
    }

    suspend fun updateNickname(nickname: String) {
        context.settingsDataStore.edit { it[KEY_NICKNAME] = nickname.trim().ifBlank { "Cnote" } }
    }

    suspend fun updateAvatarEmoji(emoji: String) {
        context.settingsDataStore.edit {
            it[KEY_AVATAR_EMOJI] = emoji
            it.remove(KEY_AVATAR_FILE)
        }
    }

    suspend fun updateAvatarFileName(fileName: String?) {
        context.settingsDataStore.edit {
            if (fileName == null) {
                it.remove(KEY_AVATAR_FILE)
            } else {
                it[KEY_AVATAR_FILE] = fileName
                it.remove(KEY_AVATAR_EMOJI)
            }
        }
    }

    suspend fun updateThemeId(themeId: String) {
        context.settingsDataStore.edit { it[KEY_THEME_ID] = themeId }
    }

    suspend fun updateMultiColorIndex(index: Int) {
        context.settingsDataStore.edit { it[KEY_MULTI_COLOR_INDEX] = index }
    }

    suspend fun cycleNextMultiColor(paletteCount: Int) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[KEY_MULTI_COLOR_INDEX] ?: 0
            prefs[KEY_MULTI_COLOR_INDEX] = (current + 1) % paletteCount.coerceAtLeast(1)
        }
    }

    suspend fun updateDarkMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_DARK_MODE] = enabled }
    }

    suspend fun updateTitleFont(cssFamily: String) {
        context.settingsDataStore.edit { it[KEY_TITLE_FONT] = cssFamily }
    }

    suspend fun updateBodyFont(cssFamily: String) {
        context.settingsDataStore.edit { it[KEY_BODY_FONT] = cssFamily }
    }

    suspend fun updateDefaultIndentChars(chars: Int) {
        context.settingsDataStore.edit { it[KEY_DEFAULT_INDENT] = if (chars == 4) 4 else if (chars == 2) 2 else 0 }
    }

    suspend fun updateAutoFetchLocationWeather(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_AUTO_FETCH_LOC_WEATHER] = enabled }
    }

    suspend fun updateLastMapCoords(lat: Double, lon: Double) {
        context.settingsDataStore.edit {
            it[KEY_LAST_MAP_LAT] = lat
            it[KEY_LAST_MAP_LON] = lon
        }
    }

    suspend fun updateTagBoxStyle(style: TagBoxStyleId) {
        context.settingsDataStore.edit { it[KEY_TAG_BOX_STYLE] = style.wireId }
    }

    suspend fun updateTagBoxColorHex(colorHex: String) {
        context.settingsDataStore.edit {
            it[KEY_TAG_BOX_COLOR] = TagCatalog.normalizeOptionalHex(colorHex)
        }
    }

    suspend fun updateSeasonOverride(wireId: String?) {
        context.settingsDataStore.edit {
            if (wireId.isNullOrBlank()) it.remove(KEY_SEASON_OVERRIDE)
            else it[KEY_SEASON_OVERRIDE] = wireId
        }
    }

    suspend fun updatePeriodOverride(wireId: String?) {
        context.settingsDataStore.edit {
            if (wireId.isNullOrBlank()) it.remove(KEY_PERIOD_OVERRIDE)
            else it[KEY_PERIOD_OVERRIDE] = wireId
        }
    }

    suspend fun updateWeatherOverride(wireId: String?) {
        context.settingsDataStore.edit {
            if (wireId.isNullOrBlank()) it.remove(KEY_WEATHER_OVERRIDE)
            else it[KEY_WEATHER_OVERRIDE] = wireId
        }
    }

    suspend fun resetAllAtmosphereOverrides() {
        context.settingsDataStore.edit {
            it.remove(KEY_SEASON_OVERRIDE)
            it.remove(KEY_PERIOD_OVERRIDE)
            it.remove(KEY_WEATHER_OVERRIDE)
        }
    }

    suspend fun saveCachedAtmosphereWeather(wireId: String, fetchedAt: Long = System.currentTimeMillis()) {
        context.settingsDataStore.edit {
            it[KEY_CACHED_WEATHER] = wireId
            it[KEY_CACHED_WEATHER_AT] = fetchedAt
        }
    }

    suspend fun updateQuickFonts(shortcuts: List<QuickFontShortcut>) {
        context.settingsDataStore.edit {
            it[KEY_QUICK_FONTS] = json.encodeToString(shortcuts.take(3))
        }
    }

    suspend fun updateStickerShortcuts(presetIds: List<String>) {
        context.settingsDataStore.edit {
            it[KEY_STICKER_SHORTCUTS] = json.encodeToString(presetIds.distinct().take(3))
        }
    }

    suspend fun updateStickerDefault(presetWireId: String, config: StickerStyleConfig) {
        val current = getCurrentSettings().stickerDefaults.toMutableMap()
        current[presetWireId] = config.copy(preset = presetWireId)
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_STICKER_DEFAULTS] = json.encodeToString(current)
        }
    }

    suspend fun updateAutoLockSeconds(seconds: Int) {
        context.settingsDataStore.edit { it[KEY_AUTO_LOCK_SECONDS] = seconds }
    }

    suspend fun updatePreventScreenshot(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_PREVENT_SCREENSHOT] = enabled }
    }

    suspend fun updateBiometricEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setLockCredential(type: LockType, rawSecret: String) = withContext(Dispatchers.IO) {
        if (type == LockType.NONE) {
            securityVault.clearLockCredential()
            context.settingsDataStore.edit {
                it[KEY_LOCK_TYPE] = LockType.NONE.wireId
                it[KEY_BIOMETRIC_ENABLED] = false
            }
        } else {
            securityVault.saveLockCredential(rawSecret)
            context.settingsDataStore.edit { it[KEY_LOCK_TYPE] = type.wireId }
        }
    }

    suspend fun disableLock() = withContext(Dispatchers.IO) {
        securityVault.clearLockCredential()
        context.settingsDataStore.edit {
            it[KEY_LOCK_TYPE] = LockType.NONE.wireId
            it[KEY_BIOMETRIC_ENABLED] = false
        }
    }

    suspend fun verifyLockCredential(rawSecret: String): Boolean = withContext(Dispatchers.IO) {
        securityVault.verifyLockCredential(rawSecret)
    }

    suspend fun hasLockConfigured(): Boolean = withContext(Dispatchers.IO) {
        val type = getCurrentSettings().lockType
        type != LockType.NONE && securityVault.hasLockCredential()
    }

    suspend fun saveSecurityQuestion(question: String, hint: String, answer: String) =
        withContext(Dispatchers.IO) {
            securityVault.saveSecurityAnswer(answer)
            context.settingsDataStore.edit {
                it[KEY_SECURITY_QUESTION] = question.trim()
                it[KEY_SECURITY_HINT] = hint.trim()
            }
        }

    suspend fun verifySecurityAnswer(answer: String): Boolean = withContext(Dispatchers.IO) {
        securityVault.verifySecurityAnswer(answer)
    }

    companion object {
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_NICKNAME = stringPreferencesKey("nickname")
        private val KEY_AVATAR_EMOJI = stringPreferencesKey("avatar_emoji")
        private val KEY_AVATAR_FILE = stringPreferencesKey("avatar_file")
        private val KEY_THEME_ID = stringPreferencesKey("theme_id")
        private val KEY_MULTI_COLOR_INDEX = intPreferencesKey("multi_color_index")
        private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
        private val KEY_LOCK_TYPE = stringPreferencesKey("lock_type")
        private val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        private val KEY_AUTO_LOCK_SECONDS = intPreferencesKey("auto_lock_seconds")
        private val KEY_PREVENT_SCREENSHOT = booleanPreferencesKey("prevent_screenshot")
        private val KEY_SECURITY_QUESTION = stringPreferencesKey("security_question")
        private val KEY_SECURITY_HINT = stringPreferencesKey("security_hint")
        private val KEY_TITLE_FONT = stringPreferencesKey("title_font")
        private val KEY_BODY_FONT = stringPreferencesKey("body_font")
        private val KEY_DEFAULT_INDENT = intPreferencesKey("default_indent_chars")
        private val KEY_AUTO_FETCH_LOC_WEATHER = booleanPreferencesKey("auto_fetch_loc_weather")
        private val KEY_QUICK_FONTS = stringPreferencesKey("quick_fonts")
        private val KEY_STICKER_SHORTCUTS = stringPreferencesKey("sticker_shortcuts")
        private val KEY_STICKER_DEFAULTS = stringPreferencesKey("sticker_defaults")
        private val KEY_LAST_MAP_LAT = doublePreferencesKey("last_map_lat")
        private val KEY_LAST_MAP_LON = doublePreferencesKey("last_map_lon")
        private val KEY_TAG_BOX_STYLE = stringPreferencesKey("tag_box_style")
        private val KEY_TAG_BOX_COLOR = stringPreferencesKey("tag_box_color")
        private val KEY_SEASON_OVERRIDE = stringPreferencesKey("season_override")
        private val KEY_PERIOD_OVERRIDE = stringPreferencesKey("period_override")
        private val KEY_WEATHER_OVERRIDE = stringPreferencesKey("weather_override")
        private val KEY_CACHED_WEATHER = stringPreferencesKey("cached_atmosphere_weather")
        private val KEY_CACHED_WEATHER_AT = longPreferencesKey("cached_atmosphere_weather_at")
    }
}
