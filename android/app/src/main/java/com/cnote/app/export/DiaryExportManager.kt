package com.cnote.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.data.local.MediaStorageManager
import com.cnote.app.data.local.UserFontEntity
import com.cnote.app.data.model.BackupDiaryItem
import com.cnote.app.data.model.BackupFontItem
import com.cnote.app.data.model.CnoteBackupManifest
import com.cnote.app.data.model.TagBoxStyleId
import com.cnote.app.data.model.TagCatalog
import com.cnote.app.data.repository.DiaryRepository
import com.cnote.app.data.repository.SettingsRepository
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.min

class DiaryExportManager(
    private val context: Context,
    private val diaryRepository: DiaryRepository,
    private val settingsRepository: SettingsRepository,
    private val mediaStorage: MediaStorageManager
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private fun timestampTag(): String =
        LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))

    /**
     * Exports selected diaries (or all diaries if selectedIds is empty) as a ZIP
     * containing backup.json + referenced images/audio + custom fonts. Supports AES-256 password.
     */
    suspend fun exportDiariesBackupZip(
        diaries: List<DiaryEntity>,
        password: String?,
        includeAllAssets: Boolean = true
    ): File = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getCurrentSettings()
        val fonts = diaryRepository.getAllFontsOnce().filter { !it.isBuiltIn }

        val manifest = CnoteBackupManifest(
            schemaVersion = 3,
            exportedAt = System.currentTimeMillis(),
            nickname = settings.nickname,
            avatarEmoji = settings.avatarEmoji,
            themeId = settings.themeId,
            multiColorIndex = settings.multiColorIndex,
            darkMode = settings.darkMode,
            stickerShortcuts = settings.stickerShortcuts,
            tagBoxStyle = settings.tagBoxStyle.wireId,
            tagBoxColorHex = settings.tagBoxColorHex,
            usedTags = TagCatalog.deriveUsedTagsFromDiaries(diaries.map { it.tagsJson to it.updatedAt }),
            diaries = diaries.map { d ->
                BackupDiaryItem(
                    id = d.id,
                    entryDate = d.entryDate,
                    title = d.title,
                    tags = TagCatalog.decodeTags(d.tagsJson),
                    locationName = d.locationName,
                    weatherIcon = d.weatherIcon,
                    weatherLabel = d.weatherLabel,
                    paperStyle = d.paperStyle,
                    paperWidth = d.paperWidth,
                    contentJson = d.contentJson,
                    plainTextPreview = d.plainTextPreview,
                    wordCount = d.wordCount,
                    coverImageFileName = d.coverImageFileName,
                    visibility = d.visibility,
                    createdAt = d.createdAt,
                    updatedAt = d.updatedAt
                )
            },
            customFonts = fonts.map { f ->
                BackupFontItem(
                    id = f.id,
                    displayName = f.displayName,
                    cssFamilyName = f.cssFamilyName,
                    fileName = f.fileName,
                    isBuiltIn = false,
                    isPinned = f.isPinned
                )
            }
        )

        val tempManifest = File(mediaStorage.exportDir, "backup_${timestampTag()}.json")
        tempManifest.writeText(json.encodeToString(manifest))

        val entries = mutableListOf<Pair<String, File>>()
        entries += "backup.json" to tempManifest

        if (includeAllAssets) {
            mediaStorage.mediaDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                entries += "media/${file.name}" to file
            }
            mediaStorage.audioDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                entries += "audio/${file.name}" to file
            }
            mediaStorage.userFontsDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                entries += "user-fonts/${file.name}" to file
            }
        } else {
            val mediaRegex = Regex("""/media/([A-Za-z0-9._-]+)""")
            val audioRegex = Regex(""""fileName"\s*:\s*"(aud_[A-Za-z0-9._-]+)"""")
            val mediaNames = diaries.flatMap { d ->
                mediaRegex.findAll(d.contentJson).map { it.groupValues[1] }.toList()
            }.toSet()
            val audioNames = diaries.flatMap { d ->
                audioRegex.findAll(d.contentJson).map { it.groupValues[1] }.toList()
            }.toSet()
            mediaNames.forEach { name ->
                val f = File(mediaStorage.mediaDir, name)
                if (f.exists()) entries += "media/$name" to f
            }
            audioNames.forEach { name ->
                val f = File(mediaStorage.audioDir, name)
                if (f.exists()) entries += "audio/$name" to f
            }
        }

        val outZip = File(mediaStorage.exportDir, "Cnote_Export_${timestampTag()}.zip")
        try {
            BackupCryptoHelper.createZipArchive(outZip, entries, password)
        } finally {
            tempManifest.delete()
        }
    }

    suspend fun importFullBackupZip(uri: Uri, password: String?): Int = withContext(Dispatchers.IO) {
        val tempZip = File(mediaStorage.exportDir, "import_${System.currentTimeMillis()}.zip")
        val extractDir = File(mediaStorage.exportDir, "extract_${System.currentTimeMillis()}")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempZip.outputStream().use { output -> input.copyTo(output) }
            } ?: error("无法读取备份文件")

            BackupCryptoHelper.extractZipArchive(tempZip, extractDir, password)

            val manifestFile = File(extractDir, "backup.json")
            require(manifestFile.exists()) { "备份包内缺少 backup.json" }
            val manifest = json.decodeFromString<CnoteBackupManifest>(manifestFile.readText())

            File(extractDir, "media").listFiles()?.filter { it.isFile }?.forEach { src ->
                src.copyTo(File(mediaStorage.mediaDir, src.name), overwrite = true)
            }
            File(extractDir, "audio").listFiles()?.filter { it.isFile }?.forEach { src ->
                src.copyTo(File(mediaStorage.audioDir, src.name), overwrite = true)
            }
            File(extractDir, "user-fonts").listFiles()?.filter { it.isFile }?.forEach { src ->
                src.copyTo(File(mediaStorage.userFontsDir, src.name), overwrite = true)
            }

            val entities = manifest.diaries.map { item ->
                DiaryEntity(
                    id = item.id,
                    entryDate = item.entryDate,
                    title = item.title,
                    tagsJson = TagCatalog.encodeTags(item.tags),
                    locationName = item.locationName,
                    weatherIcon = item.weatherIcon,
                    weatherLabel = item.weatherLabel,
                    paperStyle = item.paperStyle,
                    paperWidth = item.paperWidth,
                    contentJson = item.contentJson,
                    plainTextPreview = item.plainTextPreview,
                    wordCount = item.wordCount,
                    coverImageFileName = item.coverImageFileName,
                    visibility = item.visibility,
                    createdAt = item.createdAt,
                    updatedAt = item.updatedAt
                )
            }
            diaryRepository.upsertDiaries(entities)

            manifest.customFonts.forEach { f ->
                val fontFile = File(mediaStorage.userFontsDir, f.fileName)
                if (fontFile.exists()) {
                    val fontEntity = UserFontEntity(
                        id = f.id,
                        displayName = f.displayName,
                        cssFamilyName = f.cssFamilyName,
                        fileName = f.fileName,
                        isBuiltIn = false,
                        isPinned = f.isPinned,
                        createdAt = System.currentTimeMillis()
                    )
                    restoreCustomFontRecord(fontEntity)
                }
            }

            settingsRepository.updateNickname(manifest.nickname)
            manifest.avatarEmoji?.let { settingsRepository.updateAvatarEmoji(it) }
            settingsRepository.updateThemeId(manifest.themeId)
            settingsRepository.updateMultiColorIndex(manifest.multiColorIndex)
            settingsRepository.updateDarkMode(manifest.darkMode)
            settingsRepository.updateStickerShortcuts(manifest.stickerShortcuts)
            settingsRepository.updateTagBoxStyle(TagBoxStyleId.fromWireId(manifest.tagBoxStyle))
            settingsRepository.updateTagBoxColorHex(manifest.tagBoxColorHex)

            entities.size
        } finally {
            tempZip.delete()
            extractDir.deleteRecursively()
        }
    }

    private suspend fun restoreCustomFontRecord(font: UserFontEntity) {
        val db = (context.applicationContext as com.cnote.app.CnoteApplication).database
        db.userFontDao().upsert(font)
    }

    suspend fun exportBitmapAsPdf(
        bitmap: Bitmap,
        diaryName: String,
        password: String?
    ): File = withContext(Dispatchers.IO) {
        val safeName = sanitizeName(diaryName)
        val outPdf = File(mediaStorage.exportDir, "Cnote_${safeName}_${timestampTag()}.pdf")

        val pageWidthPt = 420f
        val pageHeightPt = 595f
        val sliceHeightPx = ((bitmap.width.toFloat() / pageWidthPt) * pageHeightPt).toInt().coerceAtLeast(1)
        val pageCount = ceil(bitmap.height.toFloat() / sliceHeightPx.toFloat()).toInt().coerceAtLeast(1)

        PDDocument().use { document ->
            for (pageIndex in 0 until pageCount) {
                val topPx = pageIndex * sliceHeightPx
                val heightPx = min(sliceHeightPx, bitmap.height - topPx)
                if (heightPx <= 0) break

                val slice = Bitmap.createBitmap(bitmap, 0, topPx, bitmap.width, heightPx)
                try {
                    val drawHeightPt = (heightPx.toFloat() / bitmap.width.toFloat()) * pageWidthPt
                    val actualPageHeight = if (pageCount == 1) drawHeightPt.coerceAtLeast(240f) else pageHeightPt
                    val page = PDPage(PDRectangle(pageWidthPt, actualPageHeight))
                    document.addPage(page)

                    val pdImage = LosslessFactory.createFromImage(document, slice)
                    PDPageContentStream(document, page).use { content ->
                        val y = actualPageHeight - drawHeightPt
                        content.drawImage(pdImage, 0f, y, pageWidthPt, drawHeightPt)
                    }
                } finally {
                    slice.recycle()
                }
            }

            if (!password.isNullOrEmpty()) {
                val permission = AccessPermission().apply {
                    setCanPrint(true)
                    setCanModify(false)
                }
                val policy = StandardProtectionPolicy(password, password, permission).apply {
                    encryptionKeyLength = 128
                }
                document.protect(policy)
            }

            document.save(outPdf)
        }
        outPdf
    }

    fun shareExportedFile(file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "分享 / 保存")
            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(chooser)
    }

    private fun sanitizeName(raw: String): String =
        raw.replace(Regex("""[^\w\u4e00-\u9fa5-]"""), "_").take(28).ifBlank { "Diary" }
}
