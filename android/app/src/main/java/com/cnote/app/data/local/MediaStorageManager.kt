package com.cnote.app.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.UUID

class MediaStorageManager(private val context: Context) {

    val mediaDir: File = File(context.filesDir, "media").apply { mkdirs() }
    val audioDir: File = File(context.filesDir, "audio").apply { mkdirs() }
    val userFontsDir: File = File(context.filesDir, "user-fonts").apply { mkdirs() }
    val profileDir: File = File(context.filesDir, "profile").apply { mkdirs() }
    val exportDir: File = File(context.cacheDir, "exports").apply { mkdirs() }

    fun importDiaryImage(uri: Uri): String {
        val ext = guessImageExtension(uri)
        val fileName = "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$ext"
        val target = File(mediaDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: error("无法读取所选图片")
        return fileName
    }

    fun createNewAudioFile(): Pair<String, File> {
        val fileName = "aud_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.m4a"
        return fileName to File(audioDir, fileName)
    }

    fun getAudioFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val file = File(audioDir, fileName)
        return if (file.exists()) file else null
    }

    fun importAvatar(uri: Uri): String {
        val ext = guessImageExtension(uri)
        val fileName = "avatar_${System.currentTimeMillis()}.$ext"
        val target = File(profileDir, fileName)
        profileDir.listFiles()?.forEach { it.delete() }
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: error("无法读取头像图片")
        return fileName
    }

    fun clearAvatarFile() {
        profileDir.listFiles()?.forEach { it.delete() }
    }

    fun getAvatarFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val file = File(profileDir, fileName)
        return if (file.exists()) file else null
    }

    fun getMediaFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val file = File(mediaDir, fileName)
        return if (file.exists()) file else null
    }

    fun importCustomFont(uri: Uri): Pair<String, String> {
        val originalName = queryDisplayName(uri) ?: "CustomFont.ttf"
        val ext = originalName.substringAfterLast('.', "ttf").lowercase()
        require(ext in setOf("ttf", "otf", "woff2", "woff")) {
            "仅支持导入 .ttf / .otf / .woff2 字体文件"
        }
        val cleanDisplayName = originalName.substringBeforeLast('.').ifBlank { "自定义字体" }
        val storedFileName = "font_${UUID.randomUUID().toString().take(8)}.$ext"
        val target = File(userFontsDir, storedFileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: error("无法读取字体文件")
        return cleanDisplayName to storedFileName
    }

    fun deleteUserFontFile(fileName: String) {
        val file = File(userFontsDir, fileName)
        if (file.exists()) file.delete()
    }

    fun toWebMediaUrl(fileName: String): String = "$VIRTUAL_ORIGIN/media/$fileName"

    fun toWebUserFontUrl(fileName: String): String = "$VIRTUAL_ORIGIN/user-fonts/$fileName"

    fun extractMediaFileNameFromUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val prefix = "$VIRTUAL_ORIGIN/media/"
        return if (url.startsWith(prefix)) url.removePrefix(prefix).substringBefore('?') else null
    }

    private fun guessImageExtension(uri: Uri): String {
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        return when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            mime.contains("gif") -> "gif"
            else -> "jpg"
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) return cursor.getString(0)
            }
        return null
    }

    companion object {
        const val VIRTUAL_ORIGIN = "https://appassets.androidplatform.net"
    }
}
