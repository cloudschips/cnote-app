package com.cnote.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cnote.app.CnoteApplication
import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.data.model.AppSettingsState
import com.cnote.app.theme.CnoteTheme
import com.cnote.app.theme.CnoteThemes
import com.cnote.app.ui.calendar.CalendarScreen
import com.cnote.app.ui.editor.DiaryEditorScreen
import com.cnote.app.ui.home.HomeScreen
import com.cnote.app.ui.lock.LockScreen
import com.cnote.app.ui.onboarding.OnboardingScreen
import com.cnote.app.ui.profile.ProfileScreen
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private sealed class TopTab(val route: String, val emoji: String, val label: String) {
    data object Home : TopTab("home", "🏠", "概览")
    data object Calendar : TopTab("calendar", "📅", "日历")
    data object Profile : TopTab("profile", "👤", "我的")
}

@Composable
fun CnoteApp(
    app: CnoteApplication,
    isLocked: Boolean,
    onUnlocked: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settingsFlowState = app.settingsRepository.settingsFlow.collectAsState(initial = null)
    val settings = settingsFlowState.value ?: return

    val fonts by app.diaryRepository.observeFonts().collectAsState(initial = emptyList())
    val allDiaries by app.diaryRepository.observeAllDiaries().collectAsState(initial = emptyList())
    val recentDiaries by app.diaryRepository.observeRecentDiaries(30).collectAsState(initial = emptyList())
    val totalCount by app.diaryRepository.observeTotalCount().collectAsState(initial = 0)
    val totalWords by app.diaryRepository.observeTotalWords().collectAsState(initial = 0)
    val activeDays by app.diaryRepository.observeActiveDaysCount().collectAsState(initial = 0)

    var displayedMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    val monthCountsList by app.diaryRepository.observeMonthCounts(displayedMonth)
        .collectAsState(initial = emptyList())
    val monthCountsMap = remember(monthCountsList) {
        monthCountsList.associate { it.entryDate to it.count }
    }
    val selectedDateDiaries by app.diaryRepository.observeDiariesByDate(selectedDate)
        .collectAsState(initial = emptyList())

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    CnoteTheme(
        themeId = settings.themeId,
        paletteIndex = settings.multiColorIndex,
        darkMode = settings.darkMode
    ) {
        AnimatedContent(
            targetState = when {
                !settings.hasCompletedOnboarding -> "onboarding"
                isLocked -> "locked"
                else -> "main"
            },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "rootGateAnim"
        ) { gate ->
            when (gate) {
                "onboarding" -> OnboardingScreen(
                    onImportAvatarPhoto = { uri -> app.mediaStorage.importAvatar(uri) },
                    resolveAvatarFile = { app.mediaStorage.getAvatarFile(it) },
                    onComplete = { nickname, avatarEmoji, avatarFileName ->
                        scope.launch {
                            app.settingsRepository.completeOnboarding(nickname, avatarEmoji, avatarFileName)
                        }
                    }
                )

                "locked" -> LockScreen(
                    settings = settings,
                    onVerifyCredential = { app.settingsRepository.verifyLockCredential(it) },
                    onVerifySecurityAnswer = { app.settingsRepository.verifySecurityAnswer(it) },
                    onResetLockAfterRecovery = { app.settingsRepository.disableLock() },
                    onUnlocked = onUnlocked
                )

                else -> {
                    val navController = rememberNavController()
                    val navBackStack by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStack?.destination?.route
                    val showBottomBar = currentRoute in setOf(
                        TopTab.Home.route, TopTab.Calendar.route, TopTab.Profile.route
                    )

                    fun openNewDiary(date: LocalDate) {
                        scope.launch {
                            val created = app.diaryRepository.createDraftDiary(date)
                            navController.navigate("editor/${created.id}")
                        }
                    }

                    Scaffold(
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (showBottomBar) {
                                NavigationBar {
                                    listOf(TopTab.Home, TopTab.Calendar, TopTab.Profile).forEach { tab ->
                                        NavigationBarItem(
                                            selected = currentRoute == tab.route,
                                            onClick = {
                                                navController.navigate(tab.route) {
                                                    popUpTo(TopTab.Home.route) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = { Text(tab.emoji, fontSize = 20.sp) },
                                            label = { Text(tab.label) }
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = TopTab.Home.route,
                            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                            composable(TopTab.Home.route) {
                                Box(modifier = Modifier.padding(top = innerPadding.calculateTopPadding())) {
                                    HomeScreen(
                                        totalDiaries = totalCount,
                                        totalWords = totalWords,
                                        activeDays = activeDays,
                                        recentDiaries = recentDiaries,
                                        resolveMediaFile = { app.mediaStorage.getMediaFile(it) },
                                        onCycleThemeColor = {
                                            scope.launch {
                                                app.settingsRepository.cycleNextMultiColor(
                                                    CnoteThemes.MULTI_COLOR_PALETTES.size
                                                )
                                            }
                                        },
                                        onCreateDiary = { openNewDiary(it) },
                                        onOpenDiary = { id -> navController.navigate("editor/$id") },
                                        onDeleteDiary = { id ->
                                            scope.launch {
                                                app.diaryRepository.deleteDiary(id)
                                                showMessage("已删除")
                                            }
                                        }
                                    )
                                }
                            }

                            composable(TopTab.Calendar.route) {
                                Box(modifier = Modifier.padding(top = innerPadding.calculateTopPadding())) {
                                    CalendarScreen(
                                        displayedMonth = displayedMonth,
                                        selectedDate = selectedDate,
                                        monthDiaryCounts = monthCountsMap,
                                        selectedDateDiaries = selectedDateDiaries,
                                        resolveMediaFile = { app.mediaStorage.getMediaFile(it) },
                                        onMonthChanged = { displayedMonth = it },
                                        onDateSelected = { selectedDate = it },
                                        onCreateDiaryForDate = { openNewDiary(it) },
                                        onOpenDiary = { id -> navController.navigate("editor/$id") },
                                        onDeleteDiary = { id ->
                                            scope.launch {
                                                app.diaryRepository.deleteDiary(id)
                                                showMessage("已删除")
                                            }
                                        }
                                    )
                                }
                            }

                            composable(TopTab.Profile.route) {
                                Box(modifier = Modifier.padding(top = innerPadding.calculateTopPadding())) {
                                    ProfileScreen(
                                        settings = settings,
                                        avatarFile = app.mediaStorage.getAvatarFile(settings.avatarFileName),
                                        totalDiaries = totalCount,
                                        activeDays = activeDays,
                                        totalWords = totalWords,
                                        allDiaries = allDiaries,
                                        fonts = fonts,
                                        onUpdateNickname = { nick ->
                                            scope.launch { app.settingsRepository.updateNickname(nick) }
                                        },
                                        onSelectAvatarEmoji = { emoji ->
                                            scope.launch {
                                                app.mediaStorage.clearAvatarFile()
                                                app.settingsRepository.updateAvatarEmoji(emoji)
                                            }
                                        },
                                        onPickAvatarPhoto = { uri ->
                                            scope.launch {
                                                runCatching { app.mediaStorage.importAvatar(uri) }
                                                    .onSuccess { fileName ->
                                                        app.settingsRepository.updateAvatarFileName(fileName)
                                                    }
                                                    .onFailure { showMessage("更换失败：${it.message}") }
                                            }
                                        },
                                        onSelectPaletteIndex = { idx ->
                                            scope.launch { app.settingsRepository.updateMultiColorIndex(idx) }
                                        },
                                        onToggleDarkMode = { dark ->
                                            scope.launch { app.settingsRepository.updateDarkMode(dark) }
                                        },
                                        onSetLockCredential = { type, secret ->
                                            scope.launch {
                                                app.settingsRepository.setLockCredential(type, secret)
                                                showMessage("已启用${type.displayName}")
                                            }
                                        },
                                        onDisableLock = {
                                            scope.launch {
                                                app.settingsRepository.disableLock()
                                                showMessage("已关闭密码")
                                            }
                                        },
                                        onToggleBiometric = { enabled ->
                                            scope.launch { app.settingsRepository.updateBiometricEnabled(enabled) }
                                        },
                                        onUpdateAutoLockSeconds = { sec ->
                                            scope.launch { app.settingsRepository.updateAutoLockSeconds(sec) }
                                        },
                                        onTogglePreventScreenshot = { enabled ->
                                            scope.launch { app.settingsRepository.updatePreventScreenshot(enabled) }
                                        },
                                        onSaveSecurityQuestion = { q, h, a ->
                                            scope.launch {
                                                app.settingsRepository.saveSecurityQuestion(q, h, a)
                                                showMessage("安全问题已保存")
                                            }
                                        },
                                        onImportFont = { uri ->
                                            scope.launch {
                                                runCatching { app.diaryRepository.importCustomFont(uri) }
                                                    .onSuccess { f -> showMessage("已导入「${f.displayName}」") }
                                                    .onFailure { showMessage("导入失败：${it.message}") }
                                            }
                                        },
                                        onDeleteCustomFont = { font ->
                                            scope.launch {
                                                app.diaryRepository.deleteCustomFont(font)
                                                showMessage("已移除「${font.displayName}」")
                                            }
                                        },
                                        onUpdateTitleFont = { css ->
                                            scope.launch { app.settingsRepository.updateTitleFont(css) }
                                        },
                                        onUpdateBodyFont = { css ->
                                            scope.launch { app.settingsRepository.updateBodyFont(css) }
                                        },
                                        onUpdateQuickFonts = { list ->
                                            scope.launch { app.settingsRepository.updateQuickFonts(list) }
                                        },
                                        onUpdateStickerShortcuts = { list ->
                                            scope.launch { app.settingsRepository.updateStickerShortcuts(list) }
                                        },
                                        onUpdateStickerDefault = { id, cfg ->
                                            scope.launch { app.settingsRepository.updateStickerDefault(id, cfg) }
                                        },
                                        onExportSelectedBackup = { diaries, pwd, includeAll ->
                                            scope.launch {
                                                runCatching {
                                                    app.exportManager.exportDiariesBackupZip(diaries, pwd, includeAll)
                                                }
                                                    .onSuccess { file ->
                                                        app.exportManager.shareExportedFile(file, "application/zip")
                                                    }
                                                    .onFailure { showMessage("导出失败：${it.message}") }
                                            }
                                        },
                                        onImportFullBackup = { uri, pwd ->
                                            scope.launch {
                                                runCatching { app.exportManager.importFullBackupZip(uri, pwd) }
                                                    .onSuccess { count -> showMessage("已恢复 $count 篇日记") }
                                                    .onFailure { showMessage("导入失败：${it.message}") }
                                            }
                                        }
                                    )
                                }
                            }

                            composable(
                                route = "editor/{diaryId}",
                                arguments = listOf(navArgument("diaryId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val diaryId = backStackEntry.arguments?.getString("diaryId") ?: return@composable
                                var loadedDiary by remember(diaryId) { mutableStateOf<DiaryEntity?>(null) }

                                LaunchedEffect(diaryId) {
                                    loadedDiary = app.diaryRepository.getDiaryById(diaryId)
                                }

                                val diary = loadedDiary
                                if (diary == null) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                } else {
                                    DiaryEditorScreen(
                                        diary = diary,
                                        settings = settings,
                                        fonts = fonts,
                                        mediaStorage = app.mediaStorage,
                                        onSaveDiary = { app.diaryRepository.saveDiary(it) },
                                        onImportImage = { uri -> app.mediaStorage.importDiaryImage(uri) },
                                        onExportPdf = { bitmap, name, pwd ->
                                            val file = app.exportManager.exportBitmapAsPdf(bitmap, name, pwd)
                                            app.exportManager.shareExportedFile(file, "application/pdf")
                                        },
                                        onShowMessage = { showMessage(it) },
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
