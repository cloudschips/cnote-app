package com.cnote.app.ui.editor

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.core.content.ContextCompat
import androidx.webkit.WebViewAssetLoader
import com.cnote.app.data.local.DiaryDraftManager
import com.cnote.app.data.local.DiaryDraftPayload
import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.data.local.MediaStorageManager
import com.cnote.app.data.local.UserFontEntity
import com.cnote.app.data.model.AppSettingsState
import com.cnote.app.data.model.EditorSelectionState
import com.cnote.app.data.model.EditorSnapshot
import com.cnote.app.data.model.PaperStyleId
import com.cnote.app.data.model.StickerPresetId
import com.cnote.app.data.model.StickerStyleConfig
import com.cnote.app.data.model.TagBoxStyleId
import com.cnote.app.data.model.TagCatalog
import com.cnote.app.data.model.UsedTagRecord
import com.cnote.app.theme.LocalCnoteAtmosphere
import com.cnote.app.theme.LocalCnoteThemeSpec
import com.cnote.app.ui.components.TagPickerDialog
import com.cnote.app.ui.components.WheelDatePickerDialog
import com.cnote.app.util.AudioVoiceManager
import com.cnote.app.util.LocationWeatherHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.math.roundToInt

private enum class EditorSubPanel {
    NONE, STICKER, FONT, FORMAT, INSERT, PAPER
}

@Serializable
private data class FontBridgeItem(
    val id: String,
    val displayName: String,
    val cssFamilyName: String,
    val url: String
)

@Serializable
private data class ReadHeaderBridgePayload(
    val title: String,
    val date: String,
    val tags: List<String>,
    val tagBoxStyle: String,
    val tagBoxColorHex: String,
    val locationCity: String,
    val weatherIcon: String,
    val titleFontFamily: String
)

private val FONT_SIZE_LEVELS = listOf(13, 15, 16, 19, 22)
private val PAPER_WIDTH_OPTIONS = listOf(380 to "紧凑", 420 to "标准", 480 to "宽幅")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryEditorScreen(
    diary: DiaryEntity,
    startInEditMode: Boolean,
    isNewlyCreated: Boolean,
    settings: AppSettingsState,
    fonts: List<UserFontEntity>,
    usedTags: List<UsedTagRecord>,
    mediaStorage: MediaStorageManager,
    draftManager: DiaryDraftManager,
    onSaveDiary: suspend (DiaryEntity) -> Unit,
    onDiscardNewDiary: suspend (String) -> Unit,
    onImportImage: suspend (Uri) -> String,
    onSaveLastMapCoords: (Double, Double) -> Unit,
    onUpdateTagBoxStyle: (TagBoxStyleId) -> Unit,
    onUpdateTagBoxColorHex: (String) -> Unit,
    onExportPdf: suspend (Bitmap, String, String?) -> Unit,
    onShowMessage: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeSpec = LocalCnoteThemeSpec.current
    val atmosphere = LocalCnoteAtmosphere.current
    val json = remember { Json { ignoreUnknownKeys = true } }
    val audioManager = remember { AudioVoiceManager(context) }
    val playingAudioId by audioManager.playingAudioId.collectAsState()

    // Check crash/uncommitted draft on open
    val restoredDraft = remember(diary.id) { draftManager.loadDraft(diary.id) }
    var isEditMode by remember(diary.id) { mutableStateOf(startInEditMode || restoredDraft != null) }
    var hasUnsavedChanges by remember(diary.id) { mutableStateOf(restoredDraft != null) }
    var hasEverCommittedToDb by remember(diary.id) { mutableStateOf(!isNewlyCreated) }

    var entryDate by remember(diary.id) {
        mutableStateOf(restoredDraft?.entryDate?.ifBlank { diary.entryDate } ?: diary.entryDate)
    }
    var title by remember(diary.id) { mutableStateOf(restoredDraft?.title ?: diary.title) }
    var tags by remember(diary.id) {
        mutableStateOf(TagCatalog.decodeTags(restoredDraft?.tagsJson ?: diary.tagsJson))
    }
    var locationName by remember(diary.id) { mutableStateOf(restoredDraft?.locationName ?: diary.locationName) }
    var weatherIcon by remember(diary.id) { mutableStateOf(restoredDraft?.weatherIcon ?: diary.weatherIcon) }
    var weatherLabel by remember(diary.id) { mutableStateOf(restoredDraft?.weatherLabel ?: diary.weatherLabel) }
    var paperStyle by remember(diary.id) {
        mutableStateOf(PaperStyleId.fromWireId(restoredDraft?.paperStyle ?: diary.paperStyle))
    }
    var paperWidth by remember(diary.id) {
        mutableIntStateOf((restoredDraft?.paperWidth ?: diary.paperWidth).coerceIn(360, 520))
    }

    var workingDiary by remember(diary.id) {
        mutableStateOf(
            if (restoredDraft != null) {
                diary.copy(
                    entryDate = restoredDraft.entryDate.ifBlank { diary.entryDate },
                    title = restoredDraft.title,
                    tagsJson = restoredDraft.tagsJson,
                    locationName = restoredDraft.locationName,
                    weatherIcon = restoredDraft.weatherIcon,
                    weatherLabel = restoredDraft.weatherLabel,
                    paperStyle = restoredDraft.paperStyle,
                    paperWidth = restoredDraft.paperWidth,
                    contentJson = restoredDraft.contentJson,
                    plainTextPreview = restoredDraft.plainTextPreview,
                    wordCount = restoredDraft.wordCount,
                    coverImageFileName = restoredDraft.coverImageFileName
                )
            } else {
                diary
            }
        )
    }

    var selectionState by remember { mutableStateOf(EditorSelectionState()) }
    var activePanel by remember { mutableStateOf(EditorSubPanel.NONE) }

    var showTopMoreMenu by remember { mutableStateOf(false) }
    var showPdfExportDialog by remember { mutableStateOf(false) }
    var showUnsavedExitDialog by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    var showDateDialog by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showWeatherDialog by remember { mutableStateOf(false) }
    var showVoiceRecorderDialog by remember { mutableStateOf(false) }
    var showTextColorDialog by remember { mutableStateOf(false) }
    var showHighlightColorDialog by remember { mutableStateOf(false) }
    var editingStickerTarget by remember { mutableStateOf<Pair<String, StickerStyleConfig>?>(null) }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isEditorReady by remember { mutableStateOf(false) }

    LaunchedEffect(restoredDraft) {
        if (restoredDraft != null) {
            onShowMessage("已恢复草稿")
        }
    }

    // Auto-fetch location & weather when creating a new diary if enabled in Editor Settings
    val autoFetchPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                val loc = LocationWeatherHelper.fetchCurrentLocation(context)
                if (loc != null) {
                    if (locationName.isBlank()) locationName = loc.displayName
                    onSaveLastMapCoords(loc.latitude, loc.longitude)
                    val w = LocationWeatherHelper.fetchWeatherByCoords(loc.latitude, loc.longitude)
                    if (w != null && weatherIcon.isBlank()) {
                        weatherIcon = w.icon
                        weatherLabel = w.label
                    }
                }
            }
        }
    }

    LaunchedEffect(diary.id, isNewlyCreated, settings.autoFetchLocationWeather) {
        if (isNewlyCreated && restoredDraft == null && settings.autoFetchLocationWeather) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                val loc = LocationWeatherHelper.fetchCurrentLocation(context)
                if (loc != null) {
                    if (locationName.isBlank()) locationName = loc.displayName
                    onSaveLastMapCoords(loc.latitude, loc.longitude)
                    val w = LocationWeatherHelper.fetchWeatherByCoords(loc.latitude, loc.longitude)
                    if (w != null && weatherIcon.isBlank()) {
                        weatherIcon = w.icon
                        weatherLabel = w.label
                    }
                }
            } else {
                autoFetchPermLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    )
                )
            }
        }
    }

    fun evalJs(script: String) {
        webViewRef?.post { webViewRef?.evaluateJavascript(script, null) }
    }

    fun execEditorCommand(command: String, payloadJson: String? = null) {
        val cmdQuoted = JSONObject.quote(command)
        val payloadArg = if (payloadJson != null) JSONObject.quote(payloadJson) else "undefined"
        evalJs("window.CnoteEditor && window.CnoteEditor.execCommand($cmdQuoted, $payloadArg);")
    }

    fun syncFontsAndDefaultsToWebView() {
        if (!isEditorReady) return
        val customFontsPayload = fonts.filter { !it.isBuiltIn }.map { f ->
            FontBridgeItem(
                id = f.id,
                displayName = f.displayName,
                cssFamilyName = f.cssFamilyName,
                url = mediaStorage.toWebUserFontUrl(f.fileName)
            )
        }
        val encoded = JSONObject.quote(json.encodeToString(customFontsPayload))
        evalJs("window.CnoteEditor && window.CnoteEditor.registerFonts($encoded);")
        val bodyFontQuoted = JSONObject.quote(settings.bodyFontFamily)
        evalJs("window.CnoteEditor && window.CnoteEditor.setDefaultBodyFont($bodyFontQuoted);")
        evalJs("window.CnoteEditor && window.CnoteEditor.setDefaultIndent(${settings.defaultIndentChars});")
    }

    fun syncThemeToWebView() {
        if (!isEditorReady) return
        val encoded = JSONObject.quote(themeSpec.toPaperThemeJson())
        evalJs("window.CnoteEditor && window.CnoteEditor.setTheme($encoded);")
    }

    fun applyPaperToWebView(style: PaperStyleId, width: Int, preserveInk: Boolean) {
        if (!isEditorReady) return
        val styleQ = JSONObject.quote(style.wireId)
        evalJs("window.CnoteEditor && window.CnoteEditor.setPaperConfig($styleQ, $width, $preserveInk);")
    }

    fun syncReadHeaderToWebView() {
        if (!isEditorReady) return
        val payload = json.encodeToString(
            ReadHeaderBridgePayload(
                title = title,
                date = entryDate,
                tags = tags,
                tagBoxStyle = settings.tagBoxStyle.wireId,
                tagBoxColorHex = settings.tagBoxColorHex,
                locationCity = LocationWeatherHelper.extractCityDisplay(locationName),
                weatherIcon = weatherIcon,
                titleFontFamily = settings.titleFontFamily
            )
        )
        val arg = JSONObject.quote(payload)
        evalJs("window.CnoteEditor && window.CnoteEditor.setReadHeader($arg);")
    }

    fun buildCurrentDiary(base: DiaryEntity): DiaryEntity = base.copy(
        entryDate = entryDate,
        title = title,
        tagsJson = TagCatalog.encodeTags(tags),
        locationName = locationName,
        weatherIcon = weatherIcon,
        weatherLabel = weatherLabel,
        paperStyle = paperStyle.wireId,
        paperWidth = paperWidth
    )

    fun persistCrashDraft(entity: DiaryEntity) {
        draftManager.saveDraft(
            DiaryDraftPayload(
                diaryId = entity.id,
                entryDate = entity.entryDate,
                title = entity.title,
                tagsJson = entity.tagsJson,
                locationName = entity.locationName,
                weatherIcon = entity.weatherIcon,
                weatherLabel = entity.weatherLabel,
                paperStyle = entity.paperStyle,
                paperWidth = entity.paperWidth,
                contentJson = entity.contentJson,
                plainTextPreview = entity.plainTextPreview,
                wordCount = entity.wordCount,
                coverImageFileName = entity.coverImageFileName
            )
        )
    }

    suspend fun snapshotLatestEntity(): DiaryEntity {
        val wv = webViewRef
        val updated = if (wv != null && isEditorReady) {
            val rawSnap = suspendCoroutine<String?> { cont ->
                wv.post {
                    wv.evaluateJavascript("window.CnoteEditor ? window.CnoteEditor.getSnapshot() : ''") { result ->
                        cont.resume(result)
                    }
                }
            }
            val unquoted = rawSnap?.let { raw ->
                runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrNull()
            }
            val snap = unquoted?.takeIf { it.isNotBlank() }?.let {
                runCatching { json.decodeFromString<EditorSnapshot>(it) }.getOrNull()
            }
            if (snap != null) {
                val latestTitle = snap.headerTitle ?: title
                if (latestTitle != title) {
                    title = latestTitle
                }
                buildCurrentDiary(workingDiary).copy(
                    title = latestTitle,
                    contentJson = snap.contentJson,
                    plainTextPreview = snap.plainText.take(240),
                    wordCount = snap.wordCount,
                    coverImageFileName = mediaStorage.extractMediaFileNameFromUrl(snap.firstImageSrc)
                )
            } else {
                buildCurrentDiary(workingDiary)
            }
        } else {
            buildCurrentDiary(workingDiary)
        }
        workingDiary = updated
        return updated
    }

    suspend fun commitSave(exitEditMode: Boolean): DiaryEntity {
        val latest = snapshotLatestEntity()
        onSaveDiary(latest)
        draftManager.clearDraft(latest.id)
        hasUnsavedChanges = false
        hasEverCommittedToDb = true
        if (exitEditMode) {
            isEditMode = false
            activePanel = EditorSubPanel.NONE
        }
        return latest
    }

    fun requestExit() {
        if (isEditMode && hasUnsavedChanges) {
            showUnsavedExitDialog = true
        } else if (isNewlyCreated && !hasEverCommittedToDb) {
            scope.launch {
                draftManager.clearDraft(diary.id)
                onDiscardNewDiary(diary.id)
                onNavigateBack()
            }
        } else {
            onNavigateBack()
        }
    }

    suspend fun capturePaperBitmap(): Bitmap? {
        val wv = webViewRef ?: return null
        val heightStr = suspendCoroutine<String?> { cont ->
            wv.post {
                wv.evaluateJavascript("window.CnoteEditor ? window.CnoteEditor.prepareForExport(true) : 680") { res ->
                    cont.resume(res)
                }
            }
        }
        val logicalHeight = heightStr?.toFloatOrNull()?.roundToInt()?.coerceIn(240, 12000) ?: 680
        delay(220)

        return suspendCoroutine { cont ->
            wv.post {
                val origWidth = wv.width
                val origHeight = wv.height
                val origScrollX = wv.scrollX
                val origScrollY = wv.scrollY
                try {
                    val density = wv.resources.displayMetrics.density
                    val targetWidthPx = (paperWidth.toFloat() * density).roundToInt().coerceAtLeast(380)
                    val targetHeightPx = (logicalHeight * density).roundToInt().coerceAtLeast(300)

                    wv.scrollTo(0, 0)
                    wv.measure(
                        View.MeasureSpec.makeMeasureSpec(targetWidthPx, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(targetHeightPx, View.MeasureSpec.EXACTLY)
                    )
                    wv.layout(0, 0, targetWidthPx, targetHeightPx)

                    val outWidth = paperWidth * 2
                    val outScale = outWidth.toFloat() / targetWidthPx.toFloat()
                    val outHeight = (targetHeightPx * outScale).roundToInt().coerceIn(240, 16000)

                    val bmp = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    canvas.scale(outScale, outScale)
                    wv.draw(canvas)
                    cont.resume(bmp)
                } catch (_: Throwable) {
                    cont.resume(null)
                } finally {
                    if (origWidth > 0 && origHeight > 0) {
                        wv.measure(
                            View.MeasureSpec.makeMeasureSpec(origWidth, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(origHeight, View.MeasureSpec.EXACTLY)
                        )
                        wv.layout(0, 0, origWidth, origHeight)
                        wv.scrollTo(origScrollX, origScrollY)
                    }
                    wv.evaluateJavascript("window.CnoteEditor && window.CnoteEditor.prepareForExport(false);", null)
                }
            }
        }
    }

    LaunchedEffect(isEditorReady, themeSpec) {
        if (isEditorReady) syncThemeToWebView()
    }
    LaunchedEffect(isEditorReady, fonts, settings.bodyFontFamily, settings.defaultIndentChars) {
        if (isEditorReady) syncFontsAndDefaultsToWebView()
    }
    LaunchedEffect(isEditorReady, isEditMode) {
        if (isEditorReady) {
            syncReadHeaderToWebView()
            evalJs("window.CnoteEditor && window.CnoteEditor.setReadOnly(${!isEditMode});")
        }
    }
    LaunchedEffect(
        isEditorReady,
        title,
        tags,
        settings.tagBoxStyle,
        settings.tagBoxColorHex,
        locationName,
        weatherIcon,
        settings.titleFontFamily,
        entryDate
    ) {
        if (isEditorReady) syncReadHeaderToWebView()
    }
    LaunchedEffect(isEditorReady, playingAudioId) {
        if (isEditorReady) {
            val idArg = JSONObject.quote(playingAudioId ?: "")
            evalJs("window.CnoteEditor && window.CnoteEditor.setPlayingAudio($idArg);")
        }
    }

    // Auto-persist crash draft whenever metadata changes in edit mode
    LaunchedEffect(entryDate, title, tags, locationName, weatherIcon, weatherLabel, paperStyle, paperWidth) {
        if (!isEditMode) return@LaunchedEffect
        val next = buildCurrentDiary(workingDiary)
        if (next != workingDiary) {
            workingDiary = next
            hasUnsavedChanges = true
            delay(350)
            persistCrashDraft(workingDiary)
        }
    }

    BackHandler { requestExit() }

    DisposableEffect(Unit) {
        onDispose {
            // If abnormally disposed while editing with unsaved edits, ensure draft is safely on disk
            if (isEditMode && hasUnsavedChanges) {
                persistCrashDraft(buildCurrentDiary(workingDiary))
            }
            audioManager.release()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { onImportImage(uri) }
                    .onSuccess { fileName ->
                        val url = mediaStorage.toWebMediaUrl(fileName)
                        val payload = buildJsonObject {
                            put("src", url)
                            put("width", 200)
                            put("wrapMode", "block")
                        }.toString()
                        execEditorCommand("insertImage", payload)
                    }
                    .onFailure { onShowMessage(it.message ?: "图片插入失败") }
            }
        }
    }

    Scaffold(
        containerColor = if (atmosphere.isActive) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (atmosphere.isActive) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                navigationIcon = {
                    IconButton(onClick = { requestExit() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                title = {},
                actions = {
                    if (isEditMode) {
                        IconButton(
                            onClick = { execEditorCommand("undo") },
                            enabled = selectionState.canUndo
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null)
                        }
                        IconButton(
                            onClick = { execEditorCommand("redo") },
                            enabled = selectionState.canRedo
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = null)
                        }
                        TextButton(onClick = {
                            scope.launch {
                                commitSave(exitEditMode = true)
                                onShowMessage("已保存")
                            }
                        }) {
                            Text("保存", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        TextButton(onClick = { isEditMode = true }) {
                            Text("编辑", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showTopMoreMenu = true },
                            enabled = !isExporting
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = showTopMoreMenu,
                            onDismissRequest = { showTopMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("📤 分享 / 导出 PDF") },
                                onClick = {
                                    showTopMoreMenu = false
                                    showPdfExportDialog = true
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Fixed-Width Continuous Paper Canvas (unified stationery zones in both Edit & Reading modes)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                @SuppressLint("SetJavaScriptEnabled")
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val assetLoader = WebViewAssetLoader.Builder()
                            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(ctx))
                            .addPathHandler("/media/", WebViewAssetLoader.InternalStoragePathHandler(ctx, mediaStorage.mediaDir))
                            .addPathHandler("/user-fonts/", WebViewAssetLoader.InternalStoragePathHandler(ctx, mediaStorage.userFontsDir))
                            .build()

                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            this.settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = false
                                allowContentAccess = false
                                builtInZoomControls = false
                                displayZoomControls = false
                                cacheMode = WebSettings.LOAD_DEFAULT
                            }
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)

                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView,
                                    request: WebResourceRequest
                                ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)
                            }

                            val bridge = object {
                                @JavascriptInterface
                                fun onEditorReady() {
                                    post {
                                        isEditorReady = true
                                        syncThemeToWebView()
                                        syncFontsAndDefaultsToWebView()
                                        applyPaperToWebView(paperStyle, paperWidth, preserveInk = false)
                                        syncReadHeaderToWebView()
                                        val docArg = JSONObject.quote(workingDiary.contentJson)
                                        evaluateJavascript(
                                            "window.CnoteEditor && window.CnoteEditor.setDocument($docArg);",
                                            null
                                        )
                                        evaluateJavascript(
                                            "window.CnoteEditor && window.CnoteEditor.setReadOnly(${!isEditMode});",
                                            null
                                        )
                                    }
                                }

                                @JavascriptInterface
                                fun onContentChanged(
                                    contentJson: String,
                                    plainText: String,
                                    words: Int,
                                    firstImageSrc: String
                                ) {
                                    post {
                                        if (!isEditMode) return@post
                                        val next = buildCurrentDiary(workingDiary).copy(
                                            contentJson = contentJson,
                                            plainTextPreview = plainText.take(240),
                                            wordCount = words,
                                            coverImageFileName = mediaStorage.extractMediaFileNameFromUrl(firstImageSrc)
                                        )
                                        workingDiary = next
                                        hasUnsavedChanges = true
                                        persistCrashDraft(next)
                                    }
                                }

                                @JavascriptInterface
                                fun onSelectionStateChanged(stateJson: String) {
                                    post {
                                        runCatching {
                                            json.decodeFromString<EditorSelectionState>(stateJson)
                                        }.onSuccess { selectionState = it }
                                    }
                                }

                                @JavascriptInterface
                                fun onRequestStickerSettings(stickerId: String, styleJson: String) {
                                    post {
                                        if (!isEditMode) return@post
                                        val parsed = runCatching {
                                            json.decodeFromString<StickerStyleConfig>(styleJson)
                                        }.getOrDefault(StickerStyleConfig())
                                        editingStickerTarget = stickerId to parsed
                                    }
                                }

                                @JavascriptInterface
                                fun onTogglePlayAudio(audioId: String, fileName: String) {
                                    post {
                                        val file = mediaStorage.getAudioFile(fileName)
                                        if (file != null) {
                                            audioManager.togglePlay(audioId, file)
                                        } else {
                                            onShowMessage("找不到语音文件")
                                        }
                                    }
                                }

                                @JavascriptInterface
                                fun onPageHeightChanged(heightPx: Int) {
                                    // Layout callback
                                }

                                @JavascriptInterface
                                fun onHeaderTitleChanged(nextTitle: String) {
                                    post {
                                        if (!isEditMode) return@post
                                        if (title != nextTitle) {
                                            title = nextTitle
                                        }
                                    }
                                }

                                @JavascriptInterface
                                fun onRequestEditDate() {
                                    post {
                                        if (isEditMode) showDateDialog = true
                                    }
                                }

                                @JavascriptInterface
                                fun onRequestEditTags() {
                                    post {
                                        if (isEditMode) showTagDialog = true
                                    }
                                }

                                @JavascriptInterface
                                fun onRequestEditLocation() {
                                    post {
                                        if (isEditMode) showLocationDialog = true
                                    }
                                }

                                @JavascriptInterface
                                fun onRequestEditWeather() {
                                    post {
                                        if (isEditMode) showWeatherDialog = true
                                    }
                                }
                            }

                            addJavascriptInterface(bridge, "AndroidBridge")
                            loadUrl("${MediaStorageManager.VIRTUAL_ORIGIN}/assets/editor/index.html")
                            webViewRef = this
                        }
                    }
                )
            }

            // Editing panels & compact 4-section toolbar (only shown in Edit Mode!)
            AnimatedVisibility(
                visible = isEditMode,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AnimatedVisibility(
                        visible = activePanel != EditorSubPanel.NONE,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        when (activePanel) {
                            EditorSubPanel.STICKER -> StickerQuickChooserPanel(
                                stickerDefaults = settings.stickerDefaults,
                                onInsertSticker = { cfg ->
                                    activePanel = EditorSubPanel.NONE
                                    execEditorCommand("insertSticker", json.encodeToString(cfg))
                                }
                            )

                            EditorSubPanel.FONT -> SimplifiedFontPanel(
                                fonts = fonts,
                                selection = selectionState,
                                onToggleBold = { execEditorCommand("toggleBold") },
                                onToggleItalic = { execEditorCommand("toggleItalic") },
                                onSelectFontFamily = { family ->
                                    execEditorCommand("setFontFamily", buildJsonObject { put("fontFamily", family) }.toString())
                                },
                                onSelectFontSize = { sz ->
                                    execEditorCommand("setFontSize", buildJsonObject { put("fontSize", sz) }.toString())
                                },
                                onOpenTextColor = { showTextColorDialog = true },
                                onOpenHighlightColor = { showHighlightColorDialog = true }
                            )

                            EditorSubPanel.FORMAT -> FormatSubPanel(
                                selection = selectionState,
                                onSelectIndent = { chars ->
                                    execEditorCommand("setIndentChars", buildJsonObject { put("chars", chars) }.toString())
                                },
                                onSelectAlign = { align ->
                                    execEditorCommand("setTextAlign", buildJsonObject { put("align", align) }.toString())
                                }
                            )

                            EditorSubPanel.INSERT -> InsertSubPanel(
                                onInsertImage = {
                                    activePanel = EditorSubPanel.NONE
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onToggleBulletList = {
                                    activePanel = EditorSubPanel.NONE
                                    execEditorCommand("toggleBulletList")
                                },
                                onToggleOrderedList = {
                                    activePanel = EditorSubPanel.NONE
                                    execEditorCommand("toggleOrderedList")
                                },
                                onOpenVoiceRecorder = {
                                    activePanel = EditorSubPanel.NONE
                                    showVoiceRecorderDialog = true
                                }
                            )

                            EditorSubPanel.PAPER -> PaperSubPanel(
                                currentStyle = paperStyle,
                                currentWidth = paperWidth,
                                onSelectStyle = { nextStyle ->
                                    paperStyle = nextStyle
                                    applyPaperToWebView(nextStyle, paperWidth, preserveInk = true)
                                },
                                onSelectWidth = { nextWidth ->
                                    paperWidth = nextWidth
                                    applyPaperToWebView(paperStyle, nextWidth, preserveInk = false)
                                }
                            )

                            EditorSubPanel.NONE -> Unit
                        }
                    }

                    // Bottom Toolbar:
                    // [补充贴: Emoji快捷+⋮] | [快捷字体整体] [Tt] [P] | [•≡ 🖼️ ➕] | [📄]
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 6.dp
                    ) {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // 1. 补充贴区 (Emoji shortcuts + ⋮, no exit button)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                        .padding(horizontal = 4.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    settings.stickerShortcuts.take(3).forEach { wireId ->
                                        val preset = StickerPresetId.fromWireId(wireId)
                                        val cfg = settings.stickerDefaults[wireId] ?: preset.defaultStyle()
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(preset.previewBgHex))
                                                .border(1.dp, Color(preset.previewBorderHex), RoundedCornerShape(8.dp))
                                                .clickable {
                                                    activePanel = EditorSubPanel.NONE
                                                    execEditorCommand("insertSticker", json.encodeToString(cfg))
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(preset.emoji, fontSize = 15.sp)
                                        }
                                    }
                                    ToolbarIconBox(
                                        active = activePanel == EditorSubPanel.STICKER,
                                        onClick = {
                                            activePanel = if (activePanel == EditorSubPanel.STICKER) EditorSubPanel.NONE else EditorSubPanel.STICKER
                                        }
                                    ) {
                                        Icon(Icons.Default.MoreVert, contentDescription = null, modifier = Modifier.size(17.dp))
                                    }
                                }

                                VerticalDivider(modifier = Modifier.height(22.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                                // 2. 字体 & 格式区: Quick Font unified group + Tt + P
                                if (settings.quickFonts.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                            .padding(horizontal = 4.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        settings.quickFonts.take(3).forEach { qf ->
                                            val selected = selectionState.fontFamily.contains(qf.fontCssFamily, ignoreCase = true) &&
                                                selectionState.fontSize.roundToInt() == qf.fontSize &&
                                                selectionState.bold == qf.bold &&
                                                selectionState.italic == qf.italic &&
                                                selectionState.textColor.equals(qf.textColor, ignoreCase = true) &&
                                                selectionState.highlightColor.equals(qf.highlightColor, ignoreCase = true)
                                            ToolbarIconBox(
                                                active = selected,
                                                onClick = {
                                                    val payload = buildJsonObject {
                                                        put("fontFamily", qf.fontCssFamily)
                                                        put("fontSize", qf.fontSize)
                                                        put("textColor", qf.textColor)
                                                        put("highlightColor", qf.highlightColor)
                                                        put("bold", qf.bold)
                                                        put("italic", qf.italic)
                                                    }.toString()
                                                    execEditorCommand("applyQuickFont", payload)
                                                }
                                            ) {
                                                Text(qf.emojiIcon, fontSize = 15.sp)
                                            }
                                        }
                                    }
                                }

                                ToolbarSymbolButton(
                                    symbol = "Tt",
                                    active = activePanel == EditorSubPanel.FONT,
                                    onClick = {
                                        activePanel = if (activePanel == EditorSubPanel.FONT) EditorSubPanel.NONE else EditorSubPanel.FONT
                                    }
                                )

                                ToolbarSymbolButton(
                                    symbol = "P",
                                    active = activePanel == EditorSubPanel.FORMAT,
                                    onClick = {
                                        activePanel = if (activePanel == EditorSubPanel.FORMAT) EditorSubPanel.NONE else EditorSubPanel.FORMAT
                                    }
                                )

                                VerticalDivider(modifier = Modifier.height(22.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                                // 3. 插入区: Icon-only (•≡, 🖼️, ➕)
                                ToolbarIconBox(
                                    active = selectionState.bulletList,
                                    onClick = { execEditorCommand("toggleBulletList") }
                                ) {
                                    Text("•≡", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }

                                ToolbarIconBox(
                                    active = false,
                                    onClick = {
                                        imagePicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                ) {
                                    Text("🖼️", fontSize = 16.sp)
                                }

                                ToolbarIconBox(
                                    active = activePanel == EditorSubPanel.INSERT,
                                    onClick = {
                                        activePanel = if (activePanel == EditorSubPanel.INSERT) EditorSubPanel.NONE else EditorSubPanel.INSERT
                                    }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                                }

                                VerticalDivider(modifier = Modifier.height(22.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                                // 4. 纸张区: Icon-only
                                ToolbarIconBox(
                                    active = activePanel == EditorSubPanel.PAPER,
                                    onClick = {
                                        activePanel = if (activePanel == EditorSubPanel.PAPER) EditorSubPanel.NONE else EditorSubPanel.PAPER
                                    }
                                ) {
                                    Text(
                                        text = if (paperStyle == PaperStyleId.WHITE) "📄" else paperStyle.emoji,
                                        fontSize = 17.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs & Sheets
    if (showDateDialog) {
        val currentLocalDate = remember(entryDate) {
            runCatching { LocalDate.parse(entryDate) }.getOrElse { LocalDate.now() }
        }
        WheelDatePickerDialog(
            title = "选择日期",
            initialDate = currentLocalDate,
            onDismiss = { showDateDialog = false },
            onConfirmDate = { picked ->
                entryDate = picked.toString()
                showDateDialog = false
            }
        )
    }

    if (showTagDialog) {
        TagPickerDialog(
            initialSelectedTags = tags,
            usedTags = usedTags,
            currentBoxStyle = settings.tagBoxStyle,
            currentBoxColorHex = settings.tagBoxColorHex,
            onSelectBoxStyle = onUpdateTagBoxStyle,
            onSelectBoxColorHex = onUpdateTagBoxColorHex,
            onDismiss = { showTagDialog = false },
            onConfirmTags = { tags = it }
        )
    }

    if (showLocationDialog) {
        LocationPickerDialog(
            currentLocation = locationName,
            lastMapLat = settings.lastMapLat,
            lastMapLon = settings.lastMapLon,
            onSaveLastMapCoords = onSaveLastMapCoords,
            onDismiss = { showLocationDialog = false },
            onConfirmLocation = { locStr, syncedWeather ->
                locationName = locStr
                if (syncedWeather != null) {
                    weatherIcon = syncedWeather.icon
                    weatherLabel = syncedWeather.label
                }
            }
        )
    }

    if (showWeatherDialog) {
        WeatherPickerDialog(
            currentIcon = weatherIcon,
            currentLabel = weatherLabel,
            onSaveLastMapCoords = onSaveLastMapCoords,
            onDismiss = { showWeatherDialog = false },
            onConfirmWeather = { icon, label, syncedLocation ->
                weatherIcon = icon
                weatherLabel = label
                if (!syncedLocation.isNullOrBlank()) {
                    locationName = syncedLocation
                }
            }
        )
    }

    if (showVoiceRecorderDialog) {
        VoiceRecorderDialog(
            audioManager = audioManager,
            mediaStorage = mediaStorage,
            onDismiss = { showVoiceRecorderDialog = false },
            onRecorded = { fileName, durationSec ->
                val audioId = "aud_${UUID.randomUUID().toString().take(8)}"
                val payload = buildJsonObject {
                    put("audioId", audioId)
                    put("fileName", fileName)
                    put("durationSec", durationSec)
                }.toString()
                execEditorCommand("insertVoiceNote", payload)
            }
        )
    }

    if (showTextColorDialog) {
        DopamineColorPickerDialog(
            title = "🎨 字体颜色",
            isHighlight = false,
            currentHex = selectionState.textColor,
            onDismiss = { showTextColorDialog = false },
            onSelectColor = { hex ->
                execEditorCommand("setTextColor", buildJsonObject { put("color", hex) }.toString())
            }
        )
    }

    if (showHighlightColorDialog) {
        DopamineColorPickerDialog(
            title = "🖍️ 背景颜色",
            isHighlight = true,
            currentHex = selectionState.highlightColor,
            onDismiss = { showHighlightColorDialog = false },
            onSelectColor = { hex ->
                execEditorCommand("setHighlightColor", buildJsonObject { put("color", hex) }.toString())
            }
        )
    }

    editingStickerTarget?.let { (stickerId, currentStyle) ->
        StickerInstanceSettingsSheet(
            initialStyle = currentStyle,
            fonts = fonts,
            onDismiss = { editingStickerTarget = null },
            onApply = { updatedStyle ->
                val payload = buildJsonObject {
                    put("stickerId", stickerId)
                    put("style", json.parseToJsonElement(json.encodeToString(updatedStyle)))
                }.toString()
                execEditorCommand("updateStickerStyle", payload)
                editingStickerTarget = null
            }
        )
    }

    // Unsaved Exit Prompt Dialog
    if (showUnsavedExitDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedExitDialog = false },
            title = { Text("是否保存修改？") },
            confirmButton = {
                Button(onClick = {
                    showUnsavedExitDialog = false
                    scope.launch {
                        commitSave(exitEditMode = true)
                        onNavigateBack()
                    }
                }) { Text("保存") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showUnsavedExitDialog = false
                        scope.launch {
                            draftManager.clearDraft(diary.id)
                            hasUnsavedChanges = false
                            if (isNewlyCreated && !hasEverCommittedToDb) {
                                onDiscardNewDiary(diary.id)
                            }
                            onNavigateBack()
                        }
                    }) {
                        Text("不保存", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { showUnsavedExitDialog = false }) { Text("取消") }
                }
            }
        )
    }

    // PDF-only export dialog triggered from top-right "..." menu
    if (showPdfExportDialog) {
        var password by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!isExporting) showPdfExportDialog = false },
            title = { Text("📄 导出 PDF") },
            text = {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("密码（可选）") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = !isExporting,
                    onClick = {
                        val pwd = password.ifBlank { null }
                        scope.launch {
                            isExporting = true
                            showPdfExportDialog = false
                            try {
                                val snap = snapshotLatestEntity()
                                val name = snap.title.ifBlank { snap.entryDate }
                                val bmp = capturePaperBitmap() ?: error("渲染 PDF 失败")
                                try {
                                    onExportPdf(bmp, name, pwd)
                                } finally {
                                    bmp.recycle()
                                }
                            } catch (e: Throwable) {
                                onShowMessage("导出失败：${e.message}")
                            } finally {
                                isExporting = false
                            }
                        }
                    }
                ) { Text(if (isExporting) "导出中…" else "导出") }
            },
            dismissButton = {
                TextButton(enabled = !isExporting, onClick = { showPdfExportDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun ToolbarIconBox(
    active: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun ToolbarSymbolButton(
    symbol: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 34.dp, height = 32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SimplifiedFontPanel(
    fonts: List<UserFontEntity>,
    selection: EditorSelectionState,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onSelectFontFamily: (String) -> Unit,
    onSelectFontSize: (Int) -> Unit,
    onOpenTextColor: () -> Unit,
    onOpenHighlightColor: () -> Unit
) {
    var fontDropdownExpanded by remember { mutableStateOf(false) }
    var sizeSliderExpanded by remember { mutableStateOf(false) }

    val activeFontLabel = fonts.firstOrNull {
        selection.fontFamily.contains(it.cssFamilyName, ignoreCase = true)
    }?.displayName ?: "字体"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selection.bold,
                onClick = onToggleBold,
                label = { Text("B", fontWeight = FontWeight.Bold) }
            )

            FilterChip(
                selected = selection.italic,
                onClick = onToggleItalic,
                label = { Text("I", fontStyle = FontStyle.Italic) }
            )

            Box {
                FilterChip(
                    selected = fontDropdownExpanded,
                    onClick = { fontDropdownExpanded = true },
                    label = { Text("$activeFontLabel ▾", fontSize = 12.sp) }
                )
                DropdownMenu(
                    expanded = fontDropdownExpanded,
                    onDismissRequest = { fontDropdownExpanded = false }
                ) {
                    fonts.forEach { font ->
                        DropdownMenuItem(
                            text = { Text(font.displayName) },
                            onClick = {
                                onSelectFontFamily(font.cssFamilyName)
                                fontDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Box {
                FilterChip(
                    selected = sizeSliderExpanded,
                    onClick = { sizeSliderExpanded = !sizeSliderExpanded },
                    label = { Text("${selection.fontSize.roundToInt()}px ▾", fontSize = 12.sp) }
                )
                if (sizeSliderExpanded) {
                    Popup(
                        alignment = Alignment.BottomCenter,
                        onDismissRequest = { sizeSliderExpanded = false }
                    ) {
                        VerticalFiveStepSizePicker(
                            currentSize = selection.fontSize.roundToInt(),
                            onSelectSize = onSelectFontSize,
                            onFinish = { sizeSliderExpanded = false }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .clickable(onClick = onOpenTextColor)
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(
                            if (selection.textColor.isBlank()) Color(0xFF1F2328)
                            else parseHexColor(selection.textColor)
                        )
                        .border(1.dp, Color.LightGray, CircleShape)
                )
                Text("字色", fontSize = 12.sp)
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .clickable(onClick = onOpenHighlightColor)
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (selection.highlightColor.isBlank()) Color.Transparent
                            else parseHexColor(selection.highlightColor)
                        )
                        .border(1.dp, Color.Gray, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (selection.highlightColor.isBlank()) Text("∅", fontSize = 9.sp)
                }
                Text("背景", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun VerticalFiveStepSizePicker(
    currentSize: Int,
    onSelectSize: (Int) -> Unit,
    onFinish: () -> Unit
) {
    val reversedLevels = remember { FONT_SIZE_LEVELS.reversed() }
    val nearestIndex = reversedLevels.indices.minByOrNull { kotlin.math.abs(reversedLevels[it] - currentSize) } ?: 2
    var activeIndex by remember(currentSize) { mutableIntStateOf(nearestIndex) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = Modifier.padding(bottom = 44.dp)
    ) {
        Column(
            modifier = Modifier
                .width(64.dp)
                .padding(vertical = 10.dp, horizontal = 6.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(onDragEnd = { onFinish() }) { change, _ ->
                        change.consume()
                        val fraction = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        val idx = (fraction * (reversedLevels.size - 1)).roundToInt()
                            .coerceIn(0, reversedLevels.lastIndex)
                        if (idx != activeIndex) {
                            activeIndex = idx
                            onSelectSize(reversedLevels[idx])
                        }
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            reversedLevels.forEachIndexed { idx, sz ->
                val selected = idx == activeIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                        .clickable {
                            activeIndex = idx
                            onSelectSize(sz)
                            onFinish()
                        }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$sz",
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatSubPanel(
    selection: EditorSelectionState,
    onSelectIndent: (Int) -> Unit,
    onSelectAlign: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("缩进", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilterChip(selected = selection.indentChars == 4, onClick = { onSelectIndent(4) }, label = { Text("4字符", fontSize = 12.sp) })
                FilterChip(selected = selection.indentChars == 2, onClick = { onSelectIndent(2) }, label = { Text("2字符", fontSize = 12.sp) })
                FilterChip(selected = selection.indentChars == 0, onClick = { onSelectIndent(0) }, label = { Text("无", fontSize = 12.sp) })
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("对齐", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilterChip(selected = selection.textAlign == "left", onClick = { onSelectAlign("left") }, label = { Text("靠左", fontSize = 12.sp) })
                FilterChip(selected = selection.textAlign == "center", onClick = { onSelectAlign("center") }, label = { Text("居中", fontSize = 12.sp) })
                FilterChip(selected = selection.textAlign == "right", onClick = { onSelectAlign("right") }, label = { Text("靠右", fontSize = 12.sp) })
            }
        }
    }
}

@Composable
private fun InsertSubPanel(
    onInsertImage: () -> Unit,
    onToggleBulletList: () -> Unit,
    onToggleOrderedList: () -> Unit,
    onOpenVoiceRecorder: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            InsertActionCard("🖼️", "图片", onInsertImage)
            InsertActionCard("•≡", "无序列表", onToggleBulletList)
            InsertActionCard("1.", "有序列表", onToggleOrderedList)
            InsertActionCard("🎙️", "语音", onOpenVoiceRecorder)
        }
    }
}

@Composable
private fun InsertActionCard(icon: String, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(3.dp))
        Text(label, fontSize = 11.sp)
    }
}

@Composable
private fun PaperSubPanel(
    currentStyle: PaperStyleId,
    currentWidth: Int,
    onSelectStyle: (PaperStyleId) -> Unit,
    onSelectWidth: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("大小", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PAPER_WIDTH_OPTIONS.forEach { (w, label) ->
                    FilterChip(
                        selected = currentWidth == w,
                        onClick = { onSelectWidth(w) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaperStyleId.entries.forEach { style ->
                    val selected = style == currentStyle
                    Column(
                        modifier = Modifier
                            .width(66.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectStyle(style) }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PaperStationeryThumbnail(
                            style = style,
                            selected = selected
                        )
                        Text(
                            text = style.displayName,
                            fontSize = 11.sp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaperStationeryThumbnail(
    style: PaperStyleId,
    selected: Boolean
) {
    val accent = MaterialTheme.colorScheme.primary
    val borderColor = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.34f)
    Box(
        modifier = Modifier
            .size(width = 62.dp, height = 78.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(Color(style.bgHex))
            .border(
                width = if (selected) 2.2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(9.dp)
            )
    ) {
        ComposeCanvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val padX = w * 0.11f
            val padTop = h * 0.10f
            val innerW = w - padX * 2f
            val headerH = h * 0.31f
            val ink = Color(style.inkHex)

            // Paper-specific background ambiance & header zone box
            when (style) {
                PaperStyleId.WHITE -> {
                    // Top & double bottom editorial hairlines
                    drawLine(
                        color = ink.copy(alpha = 0.16f),
                        start = Offset(padX, padTop),
                        end = Offset(w - padX, padTop),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = ink.copy(alpha = 0.24f),
                        start = Offset(padX, padTop + headerH),
                        end = Offset(w - padX, padTop + headerH),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = ink.copy(alpha = 0.16f),
                        start = Offset(padX, padTop + headerH + 2.2.dp.toPx()),
                        end = Offset(w - padX, padTop + headerH + 2.2.dp.toPx()),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    // Micro-dot body field
                    val dotColor = ink.copy(alpha = 0.13f)
                    var y = padTop + headerH + h * 0.11f
                    while (y < h - h * 0.08f) {
                        var x = padX + 2.dp.toPx()
                        while (x < w - padX) {
                            drawCircle(dotColor, radius = 0.65.dp.toPx(), center = Offset(x, y))
                            x += 7.5.dp.toPx()
                        }
                        y += 7.5.dp.toPx()
                    }
                }

                PaperStyleId.YELLOW -> {
                    // Framed vintage diary ledger box
                    val sepia = Color(0xFF9A7A48)
                    drawRoundRect(
                        color = sepia.copy(alpha = 0.09f),
                        topLeft = Offset(padX, padTop),
                        size = Size(innerW, headerH),
                        cornerRadius = CornerRadius(2.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = sepia.copy(alpha = 0.42f),
                        topLeft = Offset(padX, padTop),
                        size = Size(innerW, headerH),
                        cornerRadius = CornerRadius(2.5.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    // Ruled horizontal writing lines below header box
                    var y = padTop + headerH + h * 0.10f
                    while (y < h - h * 0.08f) {
                        drawLine(
                            color = sepia.copy(alpha = 0.28f),
                            start = Offset(padX, y),
                            end = Offset(w - padX, y),
                            strokeWidth = 0.85.dp.toPx()
                        )
                        y += h * 0.105f
                    }
                }

                PaperStyleId.GREEN -> {
                    // Botanical header card with left sage stripe
                    val sage = Color(0xFF2D6A4F)
                    drawRoundRect(
                        color = sage.copy(alpha = 0.09f),
                        topLeft = Offset(padX, padTop),
                        size = Size(innerW, headerH),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                    drawRect(
                        color = sage.copy(alpha = 0.65f),
                        topLeft = Offset(padX, padTop),
                        size = Size(2.4.dp.toPx(), headerH)
                    )
                    // Subtle vertical left guide + sage dots
                    val bodyTop = padTop + headerH + h * 0.08f
                    drawLine(
                        color = sage.copy(alpha = 0.22f),
                        start = Offset(padX + 1.dp.toPx(), bodyTop),
                        end = Offset(padX + 1.dp.toPx(), h - h * 0.08f),
                        strokeWidth = 0.85.dp.toPx()
                    )
                    var y = bodyTop + 2.dp.toPx()
                    while (y < h - h * 0.08f) {
                        var x = padX + 6.dp.toPx()
                        while (x < w - padX) {
                            drawCircle(sage.copy(alpha = 0.18f), radius = 0.7.dp.toPx(), center = Offset(x, y))
                            x += 7.5.dp.toPx()
                        }
                        y += 7.5.dp.toPx()
                    }
                }

                PaperStyleId.LEAVES -> {
                    // Autumn top-right watercolor leaf accent
                    val amber = Color(0xFFC47034)
                    val leafPath = Path().apply {
                        moveTo(w * 0.88f, h * 0.04f)
                        quadraticTo(w * 0.98f, h * 0.12f, w * 0.87f, h * 0.22f)
                        quadraticTo(w * 0.77f, h * 0.14f, w * 0.88f, h * 0.04f)
                        close()
                    }
                    drawPath(leafPath, color = amber.copy(alpha = 0.24f))
                    // Warm terracotta top & bottom rules around header
                    drawRect(
                        color = Color(0xFFFFFAF3).copy(alpha = 0.6f),
                        topLeft = Offset(padX, padTop),
                        size = Size(innerW, headerH)
                    )
                    drawLine(
                        color = amber.copy(alpha = 0.52f),
                        start = Offset(padX, padTop),
                        end = Offset(w - padX, padTop),
                        strokeWidth = 1.4.dp.toPx()
                    )
                    drawLine(
                        color = amber.copy(alpha = 0.36f),
                        start = Offset(padX, padTop + headerH),
                        end = Offset(w - padX, padTop + headerH),
                        strokeWidth = 1.dp.toPx()
                    )
                    // Delicate bottom-left leaf
                    val leaf2 = Path().apply {
                        moveTo(w * 0.08f, h * 0.86f)
                        quadraticTo(w * 0.20f, h * 0.80f, w * 0.24f, h * 0.92f)
                        quadraticTo(w * 0.13f, h * 0.95f, w * 0.08f, h * 0.86f)
                        close()
                    }
                    drawPath(leaf2, color = Color(0xFFD99134).copy(alpha = 0.25f))
                }

                PaperStyleId.CLOUDS -> {
                    // Soft top sky wash + corner cloud + frosted stationery header card
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFBFDBFE).copy(alpha = 0.42f), Color.Transparent),
                            startY = 0f,
                            endY = h * 0.52f
                        ),
                        size = Size(w, h * 0.52f)
                    )
                    val cloudColor = Color(0xFF93C5FD).copy(alpha = 0.40f)
                    drawCircle(cloudColor, radius = 5.5.dp.toPx(), center = Offset(w * 0.77f, h * 0.11f))
                    drawCircle(cloudColor, radius = 6.5.dp.toPx(), center = Offset(w * 0.88f, h * 0.09f))
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.86f),
                        topLeft = Offset(padX, padTop),
                        size = Size(innerW, headerH),
                        cornerRadius = CornerRadius(5.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFF3B82F6).copy(alpha = 0.26f),
                        topLeft = Offset(padX, padTop),
                        size = Size(innerW, headerH),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }
            }

            // Miniature 4 Stationery Zones inside header block:
            // Top-left: Title bar | Top-right: Location & Weather badge
            val innerPad = 3.5.dp.toPx()
            val topY = padTop + headerH * 0.30f
            drawLine(
                color = ink.copy(alpha = 0.62f),
                start = Offset(padX + innerPad, topY),
                end = Offset(padX + innerW * 0.56f, topY),
                strokeWidth = 2.1.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = ink.copy(alpha = 0.18f),
                topLeft = Offset(padX + innerW * 0.66f, topY - 2.3.dp.toPx()),
                size = Size(innerW * 0.28f, 4.6.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx())
            )
            // Mid hairline separating Top (Title/Env) and Bottom (Date/Tags)
            val midY = padTop + headerH * 0.57f
            drawLine(
                color = ink.copy(alpha = 0.14f),
                start = Offset(padX + innerPad, midY),
                end = Offset(w - padX - innerPad, midY),
                strokeWidth = 0.7.dp.toPx(),
                pathEffect = if (style == PaperStyleId.YELLOW || style == PaperStyleId.CLOUDS) {
                    PathEffect.dashPathEffect(floatArrayOf(3f, 2.5f))
                } else null
            )
            // Bottom-left: Date bar | vsep | Bottom-right: Tag pill
            val botY = padTop + headerH * 0.79f
            drawLine(
                color = ink.copy(alpha = 0.38f),
                start = Offset(padX + innerPad, botY),
                end = Offset(padX + innerW * 0.36f, botY),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.34f),
                topLeft = Offset(padX + innerW * 0.45f, botY - 2.dp.toPx()),
                size = Size(innerW * 0.38f, 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx())
            )

            // Subtle miniature body text lines (for non-ruled papers too, clean & airy)
            val bodyStart = padTop + headerH + h * 0.13f
            val lineAlpha = if (style == PaperStyleId.YELLOW) 0.15f else 0.12f
            val widths = listOf(0.84f, 0.92f, 0.68f)
            widths.forEachIndexed { idx, frac ->
                val ly = bodyStart + idx * (h * 0.115f)
                if (ly < h - h * 0.10f) {
                    drawLine(
                        color = ink.copy(alpha = lineAlpha),
                        start = Offset(padX + 2.dp.toPx(), ly),
                        end = Offset(padX + innerW * frac, ly),
                        strokeWidth = 1.3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
