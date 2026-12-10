package com.cnote.app.ui.editor

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Typeface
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.webkit.WebViewAssetLoader
import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.data.local.MediaStorageManager
import com.cnote.app.data.local.UserFontEntity
import com.cnote.app.data.model.AppSettingsState
import com.cnote.app.data.model.EditorSelectionState
import com.cnote.app.data.model.EditorSnapshot
import com.cnote.app.data.model.PaperStyleId
import com.cnote.app.data.model.StickerPresetId
import com.cnote.app.data.model.StickerStyleConfig
import com.cnote.app.theme.LocalCnoteThemeSpec
import com.cnote.app.util.AudioVoiceManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.json.JSONObject
import java.io.File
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

private val FONT_SIZE_LEVELS = listOf(13, 15, 16, 19, 22)
private val PAPER_WIDTH_OPTIONS = listOf(380 to "紧凑", 420 to "标准", 480 to "宽幅")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryEditorScreen(
    diary: DiaryEntity,
    settings: AppSettingsState,
    fonts: List<UserFontEntity>,
    mediaStorage: MediaStorageManager,
    onSaveDiary: suspend (DiaryEntity) -> Unit,
    onImportImage: suspend (Uri) -> String,
    onExportPdf: suspend (Bitmap, String, String?) -> Unit,
    onShowMessage: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeSpec = LocalCnoteThemeSpec.current
    val json = remember { Json { ignoreUnknownKeys = true } }
    val audioManager = remember { AudioVoiceManager(context) }
    val playingAudioId by audioManager.playingAudioId.collectAsState()

    var title by remember(diary.id) { mutableStateOf(diary.title) }
    var moodEmoji by remember(diary.id) { mutableStateOf(diary.moodEmoji) }
    var locationName by remember(diary.id) { mutableStateOf(diary.locationName) }
    var weatherIcon by remember(diary.id) { mutableStateOf(diary.weatherIcon) }
    var weatherLabel by remember(diary.id) { mutableStateOf(diary.weatherLabel) }
    var paperStyle by remember(diary.id) { mutableStateOf(PaperStyleId.fromWireId(diary.paperStyle)) }
    var paperWidth by remember(diary.id) { mutableIntStateOf(diary.paperWidth.coerceIn(360, 520)) }

    var latestDiary by remember(diary.id) { mutableStateOf(diary) }
    var wordCount by remember(diary.id) { mutableIntStateOf(diary.wordCount) }
    var saveStatusText by remember { mutableStateOf("已保存") }

    var selectionState by remember { mutableStateOf(EditorSelectionState()) }
    var activePanel by remember { mutableStateOf(EditorSubPanel.NONE) }

    var showTopMoreMenu by remember { mutableStateOf(false) }
    var showPdfExportDialog by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    var showMoodDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showWeatherDialog by remember { mutableStateOf(false) }
    var showVoiceRecorderDialog by remember { mutableStateOf(false) }
    var showTextColorDialog by remember { mutableStateOf(false) }
    var showHighlightColorDialog by remember { mutableStateOf(false) }
    var editingStickerTarget by remember { mutableStateOf<Pair<String, StickerStyleConfig>?>(null) }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isEditorReady by remember { mutableStateOf(false) }

    // Load default title FontFamily from built-in assets or imported user fonts
    val titleComposeFont = remember(settings.titleFontFamily, fonts) {
        val fontEntity = fonts.firstOrNull { it.cssFamilyName == settings.titleFontFamily }
        runCatching {
            val tf = when {
                fontEntity == null -> Typeface.createFromAsset(context.assets, "fonts/CnoteSong.ttf")
                fontEntity.isBuiltIn -> Typeface.createFromAsset(context.assets, "fonts/${fontEntity.fileName}")
                else -> {
                    val f = File(mediaStorage.userFontsDir, fontEntity.fileName)
                    if (f.exists()) Typeface.createFromFile(f) else Typeface.DEFAULT
                }
            }
            FontFamily(tf)
        }.getOrDefault(FontFamily.Default)
    }

    fun evalJs(script: String) {
        webViewRef?.post { webViewRef?.evaluateJavascript(script, null) }
    }

    fun execEditorCommand(command: String, payloadJson: String? = null) {
        val cmdQuoted = JSONObject.quote(command)
        val payloadArg = if (payloadJson != null) JSONObject.quote(payloadJson) else "undefined"
        evalJs("window.CnoteEditor && window.CnoteEditor.execCommand($cmdQuoted, $payloadArg);")
    }

    fun syncFontsToWebView() {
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

    fun buildCurrentDiary(base: DiaryEntity): DiaryEntity = base.copy(
        title = title,
        moodEmoji = moodEmoji,
        locationName = locationName,
        weatherIcon = weatherIcon,
        weatherLabel = weatherLabel,
        paperStyle = paperStyle.wireId,
        paperWidth = paperWidth
    )

    suspend fun flushAndSaveLatest(): DiaryEntity {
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
                buildCurrentDiary(latestDiary).copy(
                    contentJson = snap.contentJson,
                    plainTextPreview = snap.plainText.take(240),
                    wordCount = snap.wordCount,
                    coverImageFileName = mediaStorage.extractMediaFileNameFromUrl(snap.firstImageSrc)
                )
            } else {
                buildCurrentDiary(latestDiary)
            }
        } else {
            buildCurrentDiary(latestDiary)
        }
        latestDiary = updated
        onSaveDiary(updated)
        saveStatusText = "已保存"
        return updated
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
    LaunchedEffect(isEditorReady, fonts, settings.bodyFontFamily) {
        if (isEditorReady) syncFontsToWebView()
    }
    LaunchedEffect(isEditorReady, playingAudioId) {
        if (isEditorReady) {
            val idArg = JSONObject.quote(playingAudioId ?: "")
            evalJs("window.CnoteEditor && window.CnoteEditor.setPlayingAudio($idArg);")
        }
    }

    // Auto-save header/paper metadata edits
    LaunchedEffect(title, moodEmoji, locationName, weatherIcon, weatherLabel, paperStyle, paperWidth) {
        val next = buildCurrentDiary(latestDiary)
        if (next != latestDiary) {
            saveStatusText = "保存中…"
            delay(350)
            latestDiary = next
            onSaveDiary(next)
            saveStatusText = "已保存"
        }
    }

    BackHandler {
        scope.launch {
            flushAndSaveLatest()
            onNavigateBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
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
                            put("width", 220)
                            put("wrapMode", "block")
                        }.toString()
                        execEditorCommand("insertImage", payload)
                    }
                    .onFailure { onShowMessage(it.message ?: "图片插入失败") }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        scope.launch {
                            flushAndSaveLatest()
                            onNavigateBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = latestDiary.entryDate,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${wordCount}字 · $saveStatusText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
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
            // Diary Header: [ Mood Emoji ] [ Title Input ] [ Location ] [ Weather ]
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Mood emoji before title (Req 13)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                            .clickable { showMoodDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = moodEmoji.ifBlank { "😊" },
                            fontSize = 20.sp
                        )
                    }

                    // Title input styled with user's configured Title Font
                    Box(modifier = Modifier.weight(1f)) {
                        if (title.isEmpty()) {
                            Text(
                                text = "标题",
                                style = TextStyle(
                                    fontFamily = titleComposeFont,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            )
                        }
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = titleComposeFont,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Location chip after title (Req 12)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.clickable { showLocationDialog = true }
                    ) {
                        Text(
                            text = if (locationName.isNotBlank()) "📍${locationName.take(6)}" else "📍",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }

                    // Weather chip after title (Req 12)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.clickable { showWeatherDialog = true }
                    ) {
                        Text(
                            text = buildString {
                                append(weatherIcon.ifBlank { "🌤️" })
                                if (weatherLabel.isNotBlank()) {
                                    append(" ")
                                    append(weatherLabel.take(7))
                                }
                            },
                            fontSize = 12.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

            // Fixed-Width Continuous Paper Canvas (Offline WebView)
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
                                        syncFontsToWebView()
                                        applyPaperToWebView(paperStyle, paperWidth, preserveInk = false)
                                        val docArg = JSONObject.quote(latestDiary.contentJson)
                                        evaluateJavascript(
                                            "window.CnoteEditor && window.CnoteEditor.setDocument($docArg);",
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
                                        wordCount = words
                                        saveStatusText = "保存中…"
                                        val next = buildCurrentDiary(latestDiary).copy(
                                            contentJson = contentJson,
                                            plainTextPreview = plainText.take(240),
                                            wordCount = words,
                                            coverImageFileName = mediaStorage.extractMediaFileNameFromUrl(firstImageSrc)
                                        )
                                        latestDiary = next
                                        scope.launch {
                                            onSaveDiary(next)
                                            saveStatusText = "已保存"
                                        }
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
                                    // Layout hook
                                }
                            }

                            addJavascriptInterface(bridge, "AndroidBridge")
                            loadUrl("${MediaStorageManager.VIRTUAL_ORIGIN}/assets/editor/index.html")
                            webViewRef = this
                        }
                    }
                )
            }

            // Expandable detail sub-panels (only 1 open at a time, animated smoothly)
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

            // Compact Bottom Docked Toolbar:
            // [ 补充贴 (Emoji快捷 + ⋮) ] | [ 字体 (Emoji笔快捷 + Aa) , 格式 ] | [ 插入 (• + 🖼️ + ➕) ] | [ 纸张 ]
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
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // 1. 补充贴区: Emoji shortcuts (max 3) + vertical "..."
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
                            ToolbarPillButton(
                                active = activePanel == EditorSubPanel.STICKER,
                                onClick = {
                                    activePanel = if (activePanel == EditorSubPanel.STICKER) EditorSubPanel.NONE else EditorSubPanel.STICKER
                                }
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = null, modifier = Modifier.size(17.dp))
                            }
                        }

                        if (selectionState.activeStickerId != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.clickable { execEditorCommand("exitSticker") }
                            ) {
                                Text(
                                    text = "退出",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                )
                            }
                        }

                        VerticalDivider(modifier = Modifier.height(22.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        // 2. 字体 & 格式区: Quick fonts (up to 3 Emoji pens) + 字体 + 格式
                        settings.quickFonts.take(3).forEach { qf ->
                            val selected = selectionState.fontFamily.contains(qf.fontCssFamily, ignoreCase = true)
                            ToolbarPillButton(
                                active = selected,
                                onClick = {
                                    execEditorCommand(
                                        "setFontFamily",
                                        buildJsonObject { put("fontFamily", qf.fontCssFamily) }.toString()
                                    )
                                }
                            ) {
                                Text(qf.emojiIcon, fontSize = 16.sp)
                            }
                        }

                        ToolbarTextButton(
                            label = "字体",
                            active = activePanel == EditorSubPanel.FONT,
                            onClick = {
                                activePanel = if (activePanel == EditorSubPanel.FONT) EditorSubPanel.NONE else EditorSubPanel.FONT
                            }
                        )

                        ToolbarTextButton(
                            label = "格式",
                            active = activePanel == EditorSubPanel.FORMAT,
                            onClick = {
                                activePanel = if (activePanel == EditorSubPanel.FORMAT) EditorSubPanel.NONE else EditorSubPanel.FORMAT
                            }
                        )

                        VerticalDivider(modifier = Modifier.height(22.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        // 3. 插入区: Quick shortcuts (无序列表 + 图片) + 插入展开按钮
                        ToolbarPillButton(
                            active = selectionState.bulletList,
                            onClick = { execEditorCommand("toggleBulletList") }
                        ) {
                            Text("•≡", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        ToolbarPillButton(
                            active = false,
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Text("🖼️", fontSize = 16.sp)
                        }

                        ToolbarTextButton(
                            label = "插入",
                            active = activePanel == EditorSubPanel.INSERT,
                            onClick = {
                                activePanel = if (activePanel == EditorSubPanel.INSERT) EditorSubPanel.NONE else EditorSubPanel.INSERT
                            }
                        )

                        VerticalDivider(modifier = Modifier.height(22.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        // 4. 纸张区
                        ToolbarTextButton(
                            label = "${paperStyle.emoji} 纸张",
                            active = activePanel == EditorSubPanel.PAPER,
                            onClick = {
                                activePanel = if (activePanel == EditorSubPanel.PAPER) EditorSubPanel.NONE else EditorSubPanel.PAPER
                            }
                        )
                    }
                }
            }
        }
    }

    // Dialogs & Sheets
    if (showMoodDialog) {
        MoodPickerDialog(
            currentMood = moodEmoji,
            onDismiss = { showMoodDialog = false },
            onSelectMood = { moodEmoji = it }
        )
    }

    if (showLocationDialog) {
        LocationPickerDialog(
            currentLocation = locationName,
            onDismiss = { showLocationDialog = false },
            onConfirmLocation = { locationName = it }
        )
    }

    if (showWeatherDialog) {
        WeatherPickerDialog(
            currentIcon = weatherIcon,
            currentLabel = weatherLabel,
            onDismiss = { showWeatherDialog = false },
            onConfirmWeather = { icon, label ->
                weatherIcon = icon
                weatherLabel = label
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

    // PDF-only export dialog triggered from top-right "..." menu (Req 9)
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
                                val saved = flushAndSaveLatest()
                                val name = saved.title.ifBlank { saved.entryDate }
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
private fun ToolbarPillButton(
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
private fun ToolbarTextButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Simplified Font panel (Req 10):
 * Bold (Normal/Bold), Italic, Font Dropdown (common fonts first),
 * Vertical 5-step draggable Font Size popup, Text Color (default black + 5 Dopamine + More),
 * Background Color (default transparent + 5 Dopamine + More).
 */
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
            // Bold (only normal / bold)
            FilterChip(
                selected = selection.bold,
                onClick = onToggleBold,
                label = { Text("B", fontWeight = FontWeight.Bold) }
            )

            // Italic
            FilterChip(
                selected = selection.italic,
                onClick = onToggleItalic,
                label = { Text("I", fontStyle = androidx.compose.ui.text.font.FontStyle.Italic) }
            )

            // Font dropdown (built-in common fonts listed first)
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

            // Vertical 5-step draggable Font Size control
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
                            onSelectSize = { sz ->
                                onSelectFontSize(sz)
                            },
                            onFinish = { sizeSliderExpanded = false }
                        )
                    }
                }
            }

            // Text Color indicator (default black, click -> Dopamine palette + More)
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

            // Highlight Background Color indicator (default transparent)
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

/**
 * Vertical draggable 5-step font size bar (13 / 15 / 16 / 19 / 22 px).
 */
@Composable
private fun VerticalFiveStepSizePicker(
    currentSize: Int,
    onSelectSize: (Int) -> Unit,
    onFinish: () -> Unit
) {
    // Reversed so largest (22) is at top and smallest (13) is at bottom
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
                    detectVerticalDragGestures(
                        onDragEnd = { onFinish() }
                    ) { change, _ ->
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
                Text("首行缩进", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilterChip(
                    selected = selection.indentChars == 4,
                    onClick = { onSelectIndent(4) },
                    label = { Text("4字符", fontSize = 12.sp) }
                )
                FilterChip(
                    selected = selection.indentChars == 2,
                    onClick = { onSelectIndent(2) },
                    label = { Text("2字符", fontSize = 12.sp) }
                )
                FilterChip(
                    selected = selection.indentChars == 0,
                    onClick = { onSelectIndent(0) },
                    label = { Text("无", fontSize = 12.sp) }
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("对齐方式", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilterChip(
                    selected = selection.textAlign == "left",
                    onClick = { onSelectAlign("left") },
                    label = { Text("靠左", fontSize = 12.sp) }
                )
                FilterChip(
                    selected = selection.textAlign == "center",
                    onClick = { onSelectAlign("center") },
                    label = { Text("居中", fontSize = 12.sp) }
                )
                FilterChip(
                    selected = selection.textAlign == "right",
                    onClick = { onSelectAlign("right") },
                    label = { Text("靠右", fontSize = 12.sp) }
                )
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaperStyleId.entries.forEach { style ->
                    val selected = style == currentStyle
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(style.bgHex))
                            .border(
                                width = if (selected) 2.2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectStyle(style) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(style.emoji, fontSize = 16.sp)
                        Text(
                            text = style.displayName,
                            fontSize = 11.sp,
                            color = Color(style.inkHex),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}
