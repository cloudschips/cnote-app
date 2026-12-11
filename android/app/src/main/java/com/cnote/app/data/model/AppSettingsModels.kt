package com.cnote.app.data.model

import kotlinx.serialization.Serializable

enum class LockType(val wireId: String, val displayName: String) {
    NONE("none", "未设置密码"),
    PIN("pin", "数字密码"),
    PATTERN("pattern", "图案密码");

    companion object {
        fun fromWireId(id: String?): LockType =
            entries.firstOrNull { it.wireId == id } ?: NONE
    }
}

val DEFAULT_QUICK_FONTS: List<QuickFontShortcut> = listOf(
    QuickFontShortcut("CnoteKai", "楷体", "🖋️", fontSize = 16, textColor = "", highlightColor = ""),
    QuickFontShortcut("CnoteSong", "宋体", "✏️", fontSize = 16, textColor = "", highlightColor = ""),
    QuickFontShortcut("CnoteHei", "黑体", "🖊️", fontSize = 16, textColor = "", highlightColor = "")
)

val DEFAULT_STICKER_SHORTCUTS: List<String> = listOf(
    StickerPresetId.RIVER.wireId,
    StickerPresetId.FABRIC.wireId,
    StickerPresetId.MEADOW.wireId
)

data class AppSettingsState(
    val hasCompletedOnboarding: Boolean = false,
    val nickname: String = "Cnote",
    val avatarEmoji: String? = "🦊",
    val avatarFileName: String? = null,
    val themeId: String = "multi_color",
    val multiColorIndex: Int = 0,
    val darkMode: Boolean = false,
    val lockType: LockType = LockType.NONE,
    val biometricEnabled: Boolean = false,
    val autoLockSeconds: Int = 60,
    val preventScreenshot: Boolean = false,
    val securityQuestion: String = "",
    val securityHint: String = "",
    val hasSecurityAnswer: Boolean = false,
    val titleFontFamily: String = "CnoteSong",
    val bodyFontFamily: String = "CnoteHei",
    val defaultIndentChars: Int = 4,
    val autoFetchLocationWeather: Boolean = false,
    val quickFonts: List<QuickFontShortcut> = DEFAULT_QUICK_FONTS,
    val stickerShortcuts: List<String> = DEFAULT_STICKER_SHORTCUTS,
    val stickerDefaults: Map<String, StickerStyleConfig> = StickerPresetId.entries.associate {
        it.wireId to it.defaultStyle()
    },
    val lastMapLat: Double? = null,
    val lastMapLon: Double? = null,
    val tagBoxStyle: TagBoxStyleId = TagBoxStyleId.TAG,
    val tagBoxColorHex: String = "",
    val seasonOverride: String? = null,
    val periodOverride: String? = null,
    val weatherOverride: String? = null,
    val cachedWeatherWireId: String? = null,
    val cachedWeatherAt: Long = 0L
)

@Serializable
data class BackupDiaryItem(
    val id: String,
    val entryDate: String,
    val title: String,
    val tags: List<String> = emptyList(),
    val locationName: String = "",
    val weatherIcon: String = "",
    val weatherLabel: String = "",
    val paperStyle: String = "white",
    val paperWidth: Int = 420,
    val contentJson: String,
    val plainTextPreview: String,
    val wordCount: Int,
    val coverImageFileName: String? = null,
    val visibility: String = "shared",
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupFontItem(
    val id: String,
    val displayName: String,
    val cssFamilyName: String,
    val fileName: String,
    val isBuiltIn: Boolean,
    val isPinned: Boolean
)

@Serializable
data class CnoteBackupManifest(
    val schemaVersion: Int = 3,
    val exportedAt: Long,
    val nickname: String,
    val avatarEmoji: String? = null,
    val themeId: String = "multi_color",
    val multiColorIndex: Int = 0,
    val darkMode: Boolean = false,
    val stickerShortcuts: List<String> = DEFAULT_STICKER_SHORTCUTS,
    val tagBoxStyle: String = TagBoxStyleId.TAG.wireId,
    val tagBoxColorHex: String = "",
    val usedTags: List<UsedTagRecord> = emptyList(),
    val diaries: List<BackupDiaryItem>,
    val customFonts: List<BackupFontItem> = emptyList()
)
