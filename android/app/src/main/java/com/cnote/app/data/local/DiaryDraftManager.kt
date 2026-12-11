package com.cnote.app.data.local

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class DiaryDraftPayload(
    val diaryId: String,
    val entryDate: String,
    val title: String,
    val tagsJson: String = "[]",
    val locationName: String,
    val weatherIcon: String,
    val weatherLabel: String,
    val paperStyle: String,
    val paperWidth: Int,
    val contentJson: String,
    val plainTextPreview: String,
    val wordCount: Int,
    val coverImageFileName: String? = null,
    val savedAt: Long = System.currentTimeMillis()
)

/**
 * Persists uncommitted editing drafts atomically on disk so abnormal process termination
 * never loses in-progress diary content.
 */
class DiaryDraftManager(context: Context) {

    private val draftsDir: File = File(context.filesDir, "drafts").apply { mkdirs() }
    private val json = Json { ignoreUnknownKeys = true }

    fun saveDraft(payload: DiaryDraftPayload) {
        val target = draftFile(payload.diaryId)
        val tmp = File(draftsDir, "${payload.diaryId}.tmp")
        tmp.writeText(json.encodeToString(payload))
        if (target.exists()) target.delete()
        tmp.renameTo(target)
    }

    fun loadDraft(diaryId: String): DiaryDraftPayload? {
        val file = draftFile(diaryId)
        if (!file.exists()) return null
        return runCatching {
            json.decodeFromString<DiaryDraftPayload>(file.readText())
        }.getOrNull()
    }

    fun hasDraft(diaryId: String): Boolean = draftFile(diaryId).exists()

    fun clearDraft(diaryId: String) {
        val file = draftFile(diaryId)
        if (file.exists()) file.delete()
    }

    private fun draftFile(diaryId: String): File = File(draftsDir, "$diaryId.json")
}
