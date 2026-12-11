package com.cnote.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cnote.app.CnoteApplication
import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.data.model.TagCatalog
import com.cnote.app.theme.AtmosphereEngine
import com.cnote.app.theme.CnoteTheme
import com.cnote.app.theme.CnoteThemes
import com.cnote.app.ui.calendar.CalendarScreen
import com.cnote.app.ui.components.AtmosphereBackdrop
import com.cnote.app.ui.components.CnoteAnimatedBottomBar
import com.cnote.app.ui.editor.DiaryEditorScreen
import com.cnote.app.ui.home.HomeScreen
import com.cnote.app.ui.lock.LockScreen
import com.cnote.app.ui.onboarding.OnboardingScreen
import com.cnote.app.ui.profile.ProfileScreen
import com.cnote.app.util.LocationWeatherHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

private object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val PROFILE = "profile"
    const val EDITOR_PATTERN = "editor/{diaryId}?edit={edit}&isNew={isNew}"

    fun editor(diaryId: String, edit: Boolean, isNew: Boolean): String =
        "editor/$diaryId?edit=$edit&isNew=$isNew"

    fun order(route: String?): Int = when {
        route == HOME -> 0
        route == CALENDAR -> 1
        route == PROFILE -> 2
        route?.startsWith("editor/") == true -> 10
        else -> 0
    }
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

    // Periodic clock tick for real-time Four-Seasons atmosphere (every 5 min)
    var currentDateTime by remember { mutableStateOf(LocalDateTime.now()) }
    var atmosphereBurstCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5 * 60_000L)
            currentDateTime = LocalDateTime.now()
        }
    }

    suspend fun refreshRealTimeWeather(showFeedback: Boolean) {
        val hasPerm = ContextCompat.checkSelfPermission(
            app, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                app, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        val gpsLoc = if (hasPerm) LocationWeatherHelper.fetchCurrentLocation(app) else null
        val lat = gpsLoc?.latitude ?: settings.lastMapLat ?: LocationWeatherHelper.CHENGDU_LAT
        val lon = gpsLoc?.longitude ?: settings.lastMapLon ?: LocationWeatherHelper.CHENGDU_LON
        val fetched = LocationWeatherHelper.fetchAtmosphereWeatherByCoords(lat, lon)
        if (fetched != null) {
            app.settingsRepository.saveCachedAtmosphereWeather(fetched.wireId)
            if (showFeedback) showMessage("已更新实时天气：${fetched.emoji}${fetched.displayName}")
        } else if (showFeedback) {
            showMessage("当前离线，保持最近天气")
        }
    }

    // Auto-refresh real-time weather cache every 45 min while Four-Seasons theme is active
    LaunchedEffect(settings.themeId, settings.cachedWeatherAt) {
        if (settings.themeId == AtmosphereEngine.THEME_ID_FOUR_SEASONS) {
            val stale = System.currentTimeMillis() - settings.cachedWeatherAt > 45 * 60_000L
            if (stale) {
                refreshRealTimeWeather(showFeedback = false)
            }
        }
    }

    val atmosphere = remember(
        settings.themeId,
        settings.seasonOverride,
        settings.periodOverride,
        settings.weatherOverride,
        settings.cachedWeatherWireId,
        currentDateTime
    ) {
        AtmosphereEngine.resolve(
            themeId = settings.themeId,
            seasonOverride = settings.seasonOverride,
            periodOverride = settings.periodOverride,
            weatherOverride = settings.weatherOverride,
            cachedWeatherWireId = settings.cachedWeatherWireId,
            now = currentDateTime
        )
    }

    CnoteTheme(
        themeId = settings.themeId,
        paletteIndex = settings.multiColorIndex,
        darkMode = settings.darkMode,
        atmosphere = atmosphere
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
                    val tabRoutes = listOf(Routes.HOME, Routes.CALENDAR, Routes.PROFILE)
                    val selectedTabIndex = tabRoutes.indexOf(currentRoute)
                    val showBottomBar = selectedTabIndex >= 0

                    fun createAndOpenNewDiary(date: LocalDate) {
                        scope.launch {
                            val created = app.diaryRepository.createDraftDiary(
                                entryDate = date,
                                defaultIndentChars = settings.defaultIndentChars
                            )
                            navController.navigate(Routes.editor(created.id, edit = true, isNew = true))
                        }
                    }

                    fun quickWriteLatestToday() {
                        scope.launch {
                            val today = LocalDate.now()
                            val existing = app.diaryRepository.getLatestDiaryByDate(today)
                            if (existing != null) {
                                navController.navigate(Routes.editor(existing.id, edit = true, isNew = false))
                            } else {
                                val created = app.diaryRepository.createDraftDiary(
                                    entryDate = today,
                                    defaultIndentChars = settings.defaultIndentChars
                                )
                                navController.navigate(Routes.editor(created.id, edit = true, isNew = true))
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (atmosphere.isActive) {
                            AtmosphereBackdrop(
                                atmosphere = atmosphere,
                                burstTrigger = atmosphereBurstCount,
                                subtleMode = !showBottomBar
                            )
                        }

                        Scaffold(
                            containerColor = if (atmosphere.isActive) Color.Transparent else MaterialTheme.colorScheme.background,
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            bottomBar = {
                                if (showBottomBar) {
                                    CnoteAnimatedBottomBar(
                                        selectedIndex = selectedTabIndex,
                                        onSelectIndex = { idx ->
                                            val target = tabRoutes[idx]
                                            navController.navigate(target) {
                                                popUpTo(Routes.HOME) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                                enterTransition = {
                                    val from = Routes.order(initialState.destination.route)
                                    val to = Routes.order(targetState.destination.route)
                                    when {
                                        to == 10 -> slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 12 } +
                                            scaleIn(tween(280), initialScale = 0.96f) + fadeIn(tween(220))
                                        to > from -> slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 5 } + fadeIn(tween(210))
                                        else -> slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 5 } + fadeIn(tween(210))
                                    }
                                },
                                exitTransition = {
                                    val from = Routes.order(initialState.destination.route)
                                    val to = Routes.order(targetState.destination.route)
                                    when {
                                        to == 10 -> scaleOut(tween(260), targetScale = 0.96f) + fadeOut(tween(200))
                                        to > from -> slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 5 } + fadeOut(tween(190))
                                        else -> slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(190))
                                    }
                                },
                                popEnterTransition = {
                                    val from = Routes.order(initialState.destination.route)
                                    val to = Routes.order(targetState.destination.route)
                                    when {
                                        from == 10 -> scaleIn(tween(240), initialScale = 0.96f) + fadeIn(tween(210))
                                        to < from -> slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 5 } + fadeIn(tween(210))
                                        else -> slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 5 } + fadeIn(tween(210))
                                    }
                                },
                                popExitTransition = {
                                    val from = Routes.order(initialState.destination.route)
                                    val to = Routes.order(targetState.destination.route)
                                    when {
                                        from == 10 -> slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it / 12 } +
                                            scaleOut(tween(240), targetScale = 0.96f) + fadeOut(tween(190))
                                        to < from -> slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(190))
                                        else -> slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 5 } + fadeOut(tween(190))
                                    }
                                }
                            ) {
                                composable(Routes.HOME) {
                                    Box(modifier = Modifier.padding(top = innerPadding.calculateTopPadding())) {
                                        HomeScreen(
                                            totalDiaries = totalCount,
                                            totalWords = totalWords,
                                            activeDays = activeDays,
                                            recentDiaries = recentDiaries,
                                            tagBoxStyle = settings.tagBoxStyle,
                                            tagBoxColorHex = settings.tagBoxColorHex,
                                            onCycleThemeColor = {
                                                if (atmosphere.isActive) {
                                                    atmosphereBurstCount++
                                                } else {
                                                    scope.launch {
                                                        app.settingsRepository.cycleNextMultiColor(
                                                            CnoteThemes.MULTI_COLOR_PALETTES.size
                                                        )
                                                    }
                                                }
                                            },
                                        onQuickWriteToday = { quickWriteLatestToday() },
                                        onCreateDiaryForDate = { createAndOpenNewDiary(it) },
                                        onOpenDiaryRead = { id ->
                                            navController.navigate(Routes.editor(id, edit = false, isNew = false))
                                        },
                                        onOpenDiaryEdit = { id ->
                                            navController.navigate(Routes.editor(id, edit = true, isNew = false))
                                        },
                                        onDeleteDiary = { id ->
                                            scope.launch {
                                                app.draftManager.clearDraft(id)
                                                app.diaryRepository.deleteDiary(id)
                                                showMessage("已删除")
                                            }
                                        }
                                    )
                                }
                            }

                            composable(Routes.CALENDAR) {
                                Box(modifier = Modifier.padding(top = innerPadding.calculateTopPadding())) {
                                    CalendarScreen(
                                        displayedMonth = displayedMonth,
                                        selectedDate = selectedDate,
                                        monthDiaryCounts = monthCountsMap,
                                        selectedDateDiaries = selectedDateDiaries,
                                        allDiaries = allDiaries,
                                        tagBoxStyle = settings.tagBoxStyle,
                                        tagBoxColorHex = settings.tagBoxColorHex,
                                        onMonthChanged = { displayedMonth = it },
                                        onDateSelected = { selectedDate = it },
                                        onCreateDiaryForDate = { createAndOpenNewDiary(it) },
                                        onOpenDiaryRead = { id ->
                                            navController.navigate(Routes.editor(id, edit = false, isNew = false))
                                        },
                                        onOpenDiaryEdit = { id ->
                                            navController.navigate(Routes.editor(id, edit = true, isNew = false))
                                        },
                                        onDeleteDiary = { id ->
                                            scope.launch {
                                                app.draftManager.clearDraft(id)
                                                app.diaryRepository.deleteDiary(id)
                                                showMessage("已删除")
                                            }
                                        }
                                    )
                                }
                            }

                            composable(Routes.PROFILE) {
                                Box(modifier = Modifier.padding(top = innerPadding.calculateTopPadding())) {
                                    ProfileScreen(
                                        settings = settings,
                                        avatarFile = app.mediaStorage.getAvatarFile(settings.avatarFileName),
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
                                        onSelectThemeId = { themeId ->
                                            scope.launch { app.settingsRepository.updateThemeId(themeId) }
                                        },
                                        onUpdateSeasonOverride = { s ->
                                            scope.launch { app.settingsRepository.updateSeasonOverride(s) }
                                        },
                                        onUpdatePeriodOverride = { p ->
                                            scope.launch { app.settingsRepository.updatePeriodOverride(p) }
                                        },
                                        onUpdateWeatherOverride = { w ->
                                            scope.launch { app.settingsRepository.updateWeatherOverride(w) }
                                        },
                                        onResetAtmosphereOverrides = {
                                            scope.launch { app.settingsRepository.resetAllAtmosphereOverrides() }
                                        },
                                        onRefreshLiveWeather = {
                                            scope.launch { refreshRealTimeWeather(showFeedback = true) }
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
                                        onUpdateDefaultIndent = { chars ->
                                            scope.launch { app.settingsRepository.updateDefaultIndentChars(chars) }
                                        },
                                        onUpdateAutoFetchLocationWeather = { enabled ->
                                            scope.launch { app.settingsRepository.updateAutoFetchLocationWeather(enabled) }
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
                                        },
                                        onShowMessage = { showMessage(it) }
                                    )
                                }
                            }

                            composable(
                                route = Routes.EDITOR_PATTERN,
                                arguments = listOf(
                                    navArgument("diaryId") { type = NavType.StringType },
                                    navArgument("edit") { type = NavType.BoolType; defaultValue = false },
                                    navArgument("isNew") { type = NavType.BoolType; defaultValue = false }
                                )
                            ) { backStackEntry ->
                                val diaryId = backStackEntry.arguments?.getString("diaryId") ?: return@composable
                                val startInEdit = backStackEntry.arguments?.getBoolean("edit") ?: false
                                val isNew = backStackEntry.arguments?.getBoolean("isNew") ?: false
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
                                    val usedTagsFromDiaries = remember(allDiaries) {
                                        TagCatalog.deriveUsedTagsFromDiaries(
                                            allDiaries.map { it.tagsJson to it.updatedAt }
                                        )
                                    }
                                    DiaryEditorScreen(
                                        diary = diary,
                                        startInEditMode = startInEdit,
                                        isNewlyCreated = isNew,
                                        settings = settings,
                                        fonts = fonts,
                                        usedTags = usedTagsFromDiaries,
                                        mediaStorage = app.mediaStorage,
                                        draftManager = app.draftManager,
                                        onSaveDiary = { app.diaryRepository.saveDiary(it) },
                                        onDiscardNewDiary = { app.diaryRepository.deleteDiary(it) },
                                        onImportImage = { uri -> app.mediaStorage.importDiaryImage(uri) },
                                        onSaveLastMapCoords = { lat, lon ->
                                            scope.launch { app.settingsRepository.updateLastMapCoords(lat, lon) }
                                        },
                                        onUpdateTagBoxStyle = { style ->
                                            scope.launch { app.settingsRepository.updateTagBoxStyle(style) }
                                        },
                                        onUpdateTagBoxColorHex = { colorHex ->
                                            scope.launch { app.settingsRepository.updateTagBoxColorHex(colorHex) }
                                        },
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
}
