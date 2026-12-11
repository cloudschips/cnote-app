package com.cnote.app.data.model

import kotlinx.serialization.Serializable

enum class StickerPresetId(
    val wireId: String,
    val emoji: String,
    val displayName: String,
    val sampleText: String,
    val previewBgHex: Long,
    val previewBorderHex: Long,
    val defaultFontFamily: String,
    val defaultFontWeight: String,
    val defaultFontSize: Float,
    val defaultTextColor: String,
    val isDashedBorder: Boolean = false
) {
    RIVER(
        wireId = "river",
        emoji = "🌊",
        displayName = "河流",
        sampleText = "像河水一样流过的念头",
        previewBgHex = 0xFFE3F4FF,
        previewBorderHex = 0x550E84C7,
        defaultFontFamily = "CnoteKai",
        defaultFontWeight = "400",
        defaultFontSize = 14f,
        defaultTextColor = "#0C4A6E"
    ),
    MEADOW(
        wireId = "meadow",
        emoji = "🌿",
        displayName = "草地",
        sampleText = "风吹过草坪的小确幸",
        previewBgHex = 0xFFEAF9E6,
        previewBorderHex = 0x5543A047,
        defaultFontFamily = "CnoteKai",
        defaultFontWeight = "400",
        defaultFontSize = 14f,
        defaultTextColor = "#1B4D27"
    ),
    FOREST(
        wireId = "forest",
        emoji = "🌲",
        displayName = "树林",
        sampleText = "藏在林荫里的悄悄话",
        previewBgHex = 0xFFD4ECDC,
        previewBorderHex = 0x551B5E3A,
        defaultFontFamily = "CnoteSong",
        defaultFontWeight = "500",
        defaultFontSize = 14f,
        defaultTextColor = "#0E3422"
    ),
    SKY(
        wireId = "sky",
        emoji = "☁️",
        displayName = "天空",
        sampleText = "抬头看见一朵路过的云",
        previewBgHex = 0xFFE6F3FF,
        previewBorderHex = 0x553B82F6,
        defaultFontFamily = "CnoteHei",
        defaultFontWeight = "400",
        defaultFontSize = 14f,
        defaultTextColor = "#1E40AF"
    ),
    FABRIC(
        wireId = "fabric",
        emoji = "🧵",
        displayName = "布料补丁",
        sampleText = "缝在日记边上的小补丁",
        previewBgHex = 0xFFF6ECE0,
        previewBorderHex = 0x66966438,
        defaultFontFamily = "CnoteKai",
        defaultFontWeight = "400",
        defaultFontSize = 14f,
        defaultTextColor = "#5B3E2B",
        isDashedBorder = true
    ),
    GRAY_CODE(
        wireId = "gray_code",
        emoji = "💻",
        displayName = "浅灰代码块",
        sampleText = "// 当时闪过的一行批注",
        previewBgHex = 0xFFF0F2F5,
        previewBorderHex = 0x66B4BCC8,
        defaultFontFamily = "CnoteHei",
        defaultFontWeight = "400",
        defaultFontSize = 13.5f,
        defaultTextColor = "#374151"
    );

    fun defaultStyle(): StickerStyleConfig = StickerStyleConfig(
        preset = wireId,
        fontFamily = defaultFontFamily,
        fontWeight = defaultFontWeight,
        italic = false,
        fontSize = defaultFontSize,
        textColor = defaultTextColor
    )

    companion object {
        fun fromWireId(wireId: String): StickerPresetId =
            entries.firstOrNull { it.wireId == wireId } ?: RIVER
    }
}

enum class PaperStyleId(
    val wireId: String,
    val emoji: String,
    val displayName: String,
    val bgHex: Long,
    val inkHex: Long
) {
    WHITE("white", "⬜", "素白", 0xFFFDFDFB, 0xFF1F2328),
    YELLOW("yellow", "🟨", "暖黄", 0xFFFBF4DF, 0xFF3B2F1E),
    GREEN("green", "🟩", "护眼绿", 0xFFEDF6EC, 0xFF1E3324),
    LEAVES("leaves", "🍂", "落叶", 0xFFFAF4EA, 0xFF3A2B1F),
    CLOUDS("clouds", "☁️", "云朵", 0xFFF3F8FE, 0xFF1E2D42);

    companion object {
        fun fromWireId(id: String?): PaperStyleId =
            entries.firstOrNull { it.wireId == id } ?: WHITE
    }
}

@Serializable
data class StickerStyleConfig(
    val preset: String = StickerPresetId.RIVER.wireId,
    val fontFamily: String = "CnoteKai",
    val fontWeight: String = "400",
    val italic: Boolean = false,
    val fontSize: Float = 14f,
    val textColor: String = "#0C4A6E"
) {
    fun presetEnum(): StickerPresetId = StickerPresetId.fromWireId(preset)
}

@Serializable
data class QuickFontShortcut(
    val fontCssFamily: String,
    val fontDisplayName: String,
    val emojiIcon: String,
    val fontSize: Int = 16,
    val textColor: String = "",
    val highlightColor: String = "",
    val bold: Boolean = false,
    val italic: Boolean = false
)

@Serializable
data class EditorSelectionState(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val fontFamily: String = "",
    val fontWeight: String = "400",
    val fontSize: Float = 16f,
    val textColor: String = "",
    val highlightColor: String = "",
    val indentChars: Int = 0,
    val textAlign: String = "left",
    val bulletList: Boolean = false,
    val orderedList: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val activeStickerId: String? = null,
    val activeStickerPreset: String? = null
)

@Serializable
data class EditorSnapshot(
    val contentJson: String = "",
    val plainText: String = "",
    val wordCount: Int = 0,
    val firstImageSrc: String = "",
    val headerTitle: String? = null
)
