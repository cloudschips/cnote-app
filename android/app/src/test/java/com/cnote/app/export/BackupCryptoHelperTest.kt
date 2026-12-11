package com.cnote.app.export

import com.cnote.app.data.model.BackupDiaryItem
import com.cnote.app.data.model.CnoteBackupManifest
import com.cnote.app.data.model.DEFAULT_STICKER_SHORTCUTS
import com.cnote.app.data.model.TagBoxStyleId
import com.cnote.app.data.model.UsedTagRecord
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BackupCryptoHelperTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    @Test
    fun encryptedZip_roundTripsManifestAndRejectsWrongPassword() {
        val srcDir = tempFolder.newFolder("src")
        val manifestFile = File(srcDir, "backup.json")
        val imgFile = File(srcDir, "sample.png").apply { writeBytes(byteArrayOf(1, 2, 3, 4, 5)) }

        val manifest = CnoteBackupManifest(
            exportedAt = 1765363200000L,
            nickname = "测试作者",
            avatarEmoji = "🦊",
            themeId = "multi_color",
            multiColorIndex = 2,
            darkMode = true,
            stickerShortcuts = DEFAULT_STICKER_SHORTCUTS,
            tagBoxStyle = TagBoxStyleId.RIBBON.wireId,
            tagBoxColorHex = "#10B981",
            usedTags = listOf(UsedTagRecord("日常", useCount = 3, lastUsedAt = 1000L)),
            diaries = listOf(
                BackupDiaryItem(
                    id = "d-1",
                    entryDate = "2026-12-10",
                    title = "第一篇测试日记",
                    tags = listOf("日常", "旅行"),
                    locationName = "上海",
                    weatherIcon = "☀️",
                    weatherLabel = "晴 16°C",
                    paperStyle = "leaves",
                    paperWidth = 420,
                    contentJson = """{"type":"doc","content":[]}""",
                    plainTextPreview = "测试正文",
                    wordCount = 4,
                    createdAt = 100L,
                    updatedAt = 200L
                )
            )
        )
        manifestFile.writeText(json.encodeToString(manifest))

        val zipOut = File(tempFolder.root, "encrypted_backup.zip")
        BackupCryptoHelper.createZipArchive(
            outputZip = zipOut,
            entries = listOf("backup.json" to manifestFile, "media/sample.png" to imgFile),
            password = "MySecretPassword#2026"
        )
        assertTrue(zipOut.exists() && zipOut.length() > 0)

        val badDir1 = tempFolder.newFolder("extract_missing_pwd")
        assertTrue(runCatching { BackupCryptoHelper.extractZipArchive(zipOut, badDir1, null) }.isFailure)

        val badDir2 = tempFolder.newFolder("extract_wrong_pwd")
        assertTrue(runCatching { BackupCryptoHelper.extractZipArchive(zipOut, badDir2, "wrong-password") }.isFailure)

        val okDir = tempFolder.newFolder("extract_ok")
        BackupCryptoHelper.extractZipArchive(zipOut, okDir, "MySecretPassword#2026")

        val restoredManifest = json.decodeFromString<CnoteBackupManifest>(
            File(okDir, "backup.json").readText()
        )
        assertEquals("测试作者", restoredManifest.nickname)
        assertEquals("🦊", restoredManifest.avatarEmoji)
        assertEquals(2, restoredManifest.multiColorIndex)
        assertEquals(true, restoredManifest.darkMode)
        assertEquals(1, restoredManifest.diaries.size)
        assertEquals(2, restoredManifest.diaries.first().tags.size)
        assertEquals("日常", restoredManifest.diaries.first().tags.first())
        assertEquals(TagBoxStyleId.RIBBON.wireId, restoredManifest.tagBoxStyle)
        assertEquals("#10B981", restoredManifest.tagBoxColorHex)
        assertEquals(1, restoredManifest.usedTags.size)
        assertEquals("leaves", restoredManifest.diaries.first().paperStyle)
        assertEquals(5, File(okDir, "media/sample.png").readBytes().size)
    }

    @Test
    fun plainZip_roundTripsWithoutPassword() {
        val srcFile = File(tempFolder.newFolder("plain_src"), "diary.json").apply {
            writeText("""{"title":"hello"}""")
        }
        val zipOut = File(tempFolder.root, "plain.zip")
        BackupCryptoHelper.createZipArchive(zipOut, listOf("diary.json" to srcFile), null)

        val outDir = tempFolder.newFolder("plain_out")
        BackupCryptoHelper.extractZipArchive(zipOut, outDir, null)
        assertEquals("""{"title":"hello"}""", File(outDir, "diary.json").readText())
    }
}
