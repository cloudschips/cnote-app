package com.cnote.app.export

import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionLevel
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import java.io.File

/**
 * Pure JVM helper for creating and extracting plain or AES-256 encrypted ZIP archives.
 */
object BackupCryptoHelper {

    fun createZipArchive(
        outputZip: File,
        entries: List<Pair<String, File>>,
        password: String?
    ): File {
        if (outputZip.exists()) outputZip.delete()
        val zipFile = if (!password.isNullOrEmpty()) {
            ZipFile(outputZip, password.toCharArray())
        } else {
            ZipFile(outputZip)
        }

        entries.forEach { (archivePath, sourceFile) ->
            if (!sourceFile.exists() || !sourceFile.isFile) return@forEach
            val params = ZipParameters().apply {
                fileNameInZip = archivePath.replace('\\', '/')
                compressionMethod = CompressionMethod.DEFLATE
                compressionLevel = CompressionLevel.NORMAL
                if (!password.isNullOrEmpty()) {
                    isEncryptFiles = true
                    encryptionMethod = EncryptionMethod.AES
                    aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
                }
            }
            zipFile.addFile(sourceFile, params)
        }
        return outputZip
    }

    fun extractZipArchive(
        inputZip: File,
        destinationDir: File,
        password: String?
    ) {
        destinationDir.mkdirs()
        val zipFile = ZipFile(inputZip)
        if (zipFile.isEncrypted) {
            require(!password.isNullOrEmpty()) { "该备份文件已加密，请输入正确的密码" }
            zipFile.setPassword(password.toCharArray())
        }
        zipFile.extractAll(destinationDir.absolutePath)
    }
}
