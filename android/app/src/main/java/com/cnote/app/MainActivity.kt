package com.cnote.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.cnote.app.ui.CnoteApp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private var lockStateResolved by mutableStateOf(false)
    private var isLocked by mutableStateOf(false)
    private var backgroundTimestampMs: Long = 0L

    private val cnoteApp: CnoteApplication
        get() = application as CnoteApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            if (!lockStateResolved) {
                isLocked = cnoteApp.settingsRepository.hasLockConfigured()
                lockStateResolved = true
            }
        }

        lifecycleScope.launch {
            cnoteApp.settingsRepository.settingsFlow.collectLatest { settings ->
                if (settings.preventScreenshot) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }

        setContent {
            if (!lockStateResolved) {
                Box(modifier = Modifier.fillMaxSize())
            } else {
                CnoteApp(
                    app = cnoteApp,
                    isLocked = isLocked,
                    onUnlocked = { isLocked = false }
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            backgroundTimestampMs = System.currentTimeMillis()
        }
    }

    override fun onStart() {
        super.onStart()
        val pausedAt = backgroundTimestampMs
        if (pausedAt > 0L) {
            backgroundTimestampMs = 0L
            lifecycleScope.launch {
                val settings = cnoteApp.settingsRepository.getCurrentSettings()
                val timeoutSec = settings.autoLockSeconds
                if (timeoutSec >= 0 && cnoteApp.settingsRepository.hasLockConfigured()) {
                    val elapsedSec = (System.currentTimeMillis() - pausedAt) / 1000L
                    if (elapsedSec >= timeoutSec) {
                        isLocked = true
                    }
                }
            }
        }
    }
}
