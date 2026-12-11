package com.cnote.app

import android.app.Application
import android.webkit.WebView
import com.cnote.app.data.local.CnoteDatabase
import com.cnote.app.data.local.DiaryDraftManager
import com.cnote.app.data.local.MediaStorageManager
import com.cnote.app.data.repository.DiaryRepository
import com.cnote.app.data.repository.SettingsRepository
import com.cnote.app.export.DiaryExportManager
import com.cnote.app.security.SecurityVault
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CnoteApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: CnoteDatabase
        private set
    lateinit var mediaStorage: MediaStorageManager
        private set
    lateinit var draftManager: DiaryDraftManager
        private set
    lateinit var securityVault: SecurityVault
        private set
    lateinit var diaryRepository: DiaryRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var exportManager: DiaryExportManager
        private set

    override fun onCreate() {
        super.onCreate()
        WebView.enableSlowWholeDocumentDraw()
        PDFBoxResourceLoader.init(applicationContext)

        database = CnoteDatabase.create(this)
        mediaStorage = MediaStorageManager(this)
        draftManager = DiaryDraftManager(this)
        securityVault = SecurityVault(this)
        diaryRepository = DiaryRepository(
            diaryDao = database.diaryDao(),
            userFontDao = database.userFontDao(),
            mediaStorage = mediaStorage
        )
        settingsRepository = SettingsRepository(this, securityVault)
        exportManager = DiaryExportManager(
            context = this,
            diaryRepository = diaryRepository,
            settingsRepository = settingsRepository,
            mediaStorage = mediaStorage
        )

        appScope.launch {
            diaryRepository.ensureBuiltInFontsSeeded()
        }
    }
}
