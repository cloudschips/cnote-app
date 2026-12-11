package com.cnote.app.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

enum class TagBoxStyleId(val wireId: String, val displayName: String) {
    TAG("tag", "吊牌"),
    PILL("pill", "胶囊"),
    OUTLINE("outline", "线框"),
    UNDERLINE("underline", "下划线"),
    RIBBON("ribbon", "丝带"),
    SOFT_CARD("soft_card", "便签条");

    companion object {
        fun fromWireId(raw: String?): TagBoxStyleId =
            entries.firstOrNull { it.wireId == raw } ?: TAG
    }
}

@Serializable
data class UsedTagRecord(
    val name: String,
    val useCount: Int = 1,
    val lastUsedAt: Long = 0L
)

object TagCatalog {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Preset tint colors for the Tag Box container ("" means follow current theme primary color).
     */
    val BOX_TINT_PRESETS: List<Pair<String, String>> = listOf(
        "" to "主题",
        "#3B82F6" to "晴蓝",
        "#10B981" to "青绿",
        "#F59E0B" to "琥珀",
        "#EF4444" to "珊瑚",
        "#8B5CF6" to "鸢尾",
        "#64748B" to "岩灰"
    )

    /**
     * Decodes tagsJson cleanly. Supports both new string array ["旅行","日常"]
     * and legacy object array [{"name":"旅行","colorHex":"#3B82F6"}].
     */
    fun decodeTags(tagsJson: String?): List<String> {
        if (tagsJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val elem = json.parseToJsonElement(tagsJson)
            if (elem !is JsonArray) return@runCatching emptyList()
            elem.mapNotNull { item ->
                when (item) {
                    is JsonPrimitive -> item.contentOrNull?.trim()
                    is JsonObject -> (item["name"] as? JsonPrimitive)?.contentOrNull?.trim()
                    else -> null
                }?.takeIf { it.isNotBlank() }
            }.distinct()
        }.getOrDefault(emptyList())
    }

    fun encodeTags(tags: List<String>): String {
        val cleaned = tags
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        return json.encodeToString(cleaned)
    }

    fun normalizeOptionalHex(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isEmpty()) return ""
        val valid = Regex("^#?[0-9A-Fa-f]{6}$").matches(cleaned)
        if (!valid) return ""
        return if (cleaned.startsWith("#")) cleaned.uppercase() else "#${cleaned.uppercase()}"
    }

    /**
     * Sorts used tags by usage frequency descending, then by most recently used timestamp descending.
     */
    fun sortUsedTags(records: List<UsedTagRecord>): List<UsedTagRecord> =
        records
            .filter { it.name.isNotBlank() }
            .sortedWith(
                compareByDescending<UsedTagRecord> { it.useCount }
                    .thenByDescending { it.lastUsedAt }
                    .thenBy { it.name }
            )

    /**
     * Derives used tags exclusively from saved diaries (pair of tagsJson and updatedAt),
     * sorted by frequency descending, then most recently used timestamp descending.
     */
    fun deriveUsedTagsFromDiaries(
        diaryTagSnapshots: List<Pair<String, Long>>
    ): List<UsedTagRecord> {
        data class Acc(var count: Int, var lastAt: Long)
        val accMap = LinkedHashMap<String, Acc>()
        for ((tagsJson, timestamp) in diaryTagSnapshots) {
            val tags = decodeTags(tagsJson)
            for (tag in tags) {
                val cleanName = tag.trim()
                if (cleanName.isEmpty()) continue
                val prev = accMap[cleanName]
                if (prev == null) {
                    accMap[cleanName] = Acc(count = 1, lastAt = timestamp)
                } else {
                    prev.count += 1
                    if (timestamp > prev.lastAt) {
                        prev.lastAt = timestamp
                    }
                }
            }
        }
        return sortUsedTags(
            accMap.entries.map { (name, acc) ->
                UsedTagRecord(
                    name = name,
                    useCount = acc.count,
                    lastUsedAt = acc.lastAt
                )
            }
        )
    }
}
