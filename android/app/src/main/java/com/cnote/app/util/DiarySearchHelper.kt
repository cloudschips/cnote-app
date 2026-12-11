package com.cnote.app.util

import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.data.model.TagCatalog
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

object DiarySearchHelper {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Filters diaries by optional whitespace-separated keywords (matching title, preview, full
     * TipTap body text, tags, location, or date) and optional required tags (AND semantics).
     */
    fun filterDiaries(
        diaries: List<DiaryEntity>,
        query: String,
        selectedTags: Set<String>
    ): List<DiaryEntity> {
        val tokens = query.trim()
            .split(Regex("\\s+"))
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }

        if (tokens.isEmpty() && selectedTags.isEmpty()) return emptyList()

        return diaries.filter { diary ->
            val diaryTags = TagCatalog.decodeTags(diary.tagsJson)
            if (selectedTags.isNotEmpty() && !selectedTags.all { req -> diaryTags.any { it == req } }) {
                return@filter false
            }
            if (tokens.isEmpty()) return@filter true

            val quickHaystack = buildString {
                append(diary.title)
                append('\n')
                append(diary.plainTextPreview)
                append('\n')
                append(diary.locationName)
                append('\n')
                append(diary.entryDate)
                append('\n')
                diaryTags.forEach {
                    append(it)
                    append(' ')
                }
            }.lowercase()

            if (tokens.all { quickHaystack.contains(it) }) {
                return@filter true
            }

            // Fallback to full document text inside contentJson for diaries longer than preview length
            val fullBody = extractPlainTextFromContentJson(diary.contentJson).lowercase()
            val fullHaystack = "$quickHaystack\n$fullBody"
            tokens.all { fullHaystack.contains(it) }
        }.sortedWith(
            compareByDescending<DiaryEntity> { it.entryDate }
                .thenByDescending { it.updatedAt }
        )
    }

    fun extractPlainTextFromContentJson(contentJson: String): String {
        if (contentJson.isBlank()) return ""
        val root = runCatching { json.parseToJsonElement(contentJson) }.getOrNull() ?: return ""
        val sb = StringBuilder()
        collectTextNodes(root, sb)
        return sb.toString()
    }

    private fun collectTextNodes(el: JsonElement, out: StringBuilder) {
        when (el) {
            is JsonObject -> {
                val textPrim = el["text"] as? JsonPrimitive
                textPrim?.contentOrNull?.let {
                    out.append(it)
                    out.append(' ')
                }
                el["content"]?.let { collectTextNodes(it, out) }
            }
            is JsonArray -> el.forEach { collectTextNodes(it, out) }
            else -> Unit
        }
    }
}
