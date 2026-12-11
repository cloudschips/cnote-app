package com.cnote.app.ui.editor

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.cnote.app.data.local.MediaStorageManager
import com.cnote.app.util.AudioVoiceManager
import com.cnote.app.util.LocationWeatherHelper
import com.cnote.app.util.WeatherOption
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 5 Dopamine Colors (Red, Green, Blue, Yellow, Purple)
val DOPAMINE_TEXT_COLORS = listOf(
    "#FF3B6B" to "红",
    "#10C972" to "绿",
    "#257CFF" to "蓝",
    "#FFC300" to "黄",
    "#9B51E0" to "紫"
)

val DOPAMINE_HIGHLIGHT_COLORS = listOf(
    "#FFD6E2" to "红",
    "#C8F7DC" to "绿",
    "#CCE4FF" to "蓝",
    "#FFF2AD" to "黄",
    "#E9D5FF" to "紫"
)

val EXTENDED_FINE_COLORS = listOf(
    "#1F2328", "#4B5563", "#9CA3AF", "#B91C1C", "#EF4444", "#FB7185",
    "#C2410C", "#F97316", "#F59E0B", "#CA8A04", "#65A30D", "#16A34A",
    "#059669", "#0D9488", "#0284C7", "#1D4ED8", "#4F46E5", "#7C3AED",
    "#9333EA", "#DB2777", "#78350F", "#3B2F1E", "#FFE4E6", "#DCFCE7"
)

@Composable
fun LocationPickerDialog(
    currentLocation: String,
    lastMapLat: Double?,
    lastMapLon: Double?,
    onSaveLastMapCoords: (Double, Double) -> Unit,
    onDismiss: () -> Unit,
    onConfirmLocation: (location: String, syncedWeather: WeatherOption?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var locationInput by remember { mutableStateOf(currentLocation) }
    var syncedWeather by remember { mutableStateOf<WeatherOption?>(null) }
    var isLocating by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }
    var mapInitLat by remember { mutableDoubleStateOf(lastMapLat ?: LocationWeatherHelper.CHENGDU_LAT) }
    var mapInitLon by remember { mutableDoubleStateOf(lastMapLon ?: LocationWeatherHelper.CHENGDU_LON) }
    var mapReadyKey by remember { mutableIntStateOf(0) }
    var statusTip by remember { mutableStateOf<String?>(null) }

    fun runAutoLocate(alsoOpenMap: Boolean = false) {
        scope.launch {
            isLocating = true
            statusTip = null
            val res = LocationWeatherHelper.fetchCurrentLocation(context)
            if (res != null) {
                mapInitLat = res.latitude
                mapInitLon = res.longitude
                onSaveLastMapCoords(res.latitude, res.longitude)
                if (!alsoOpenMap) {
                    locationInput = res.displayName
                    syncedWeather = LocationWeatherHelper.fetchWeatherByCoords(res.latitude, res.longitude)
                }
            } else {
                mapInitLat = lastMapLat ?: LocationWeatherHelper.CHENGDU_LAT
                mapInitLon = lastMapLon ?: LocationWeatherHelper.CHENGDU_LON
                if (!alsoOpenMap) statusTip = "未能获取定位，可地图选点或手动输入"
            }
            isLocating = false
            if (alsoOpenMap) {
                mapReadyKey++
                showMapPicker = true
            }
        }
    }

    var pendingOpenMapAfterPerm by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            runAutoLocate(alsoOpenMap = pendingOpenMapAfterPerm)
        } else {
            if (pendingOpenMapAfterPerm) {
                mapInitLat = lastMapLat ?: LocationWeatherHelper.CHENGDU_LAT
                mapInitLon = lastMapLon ?: LocationWeatherHelper.CHENGDU_LON
                mapReadyKey++
                showMapPicker = true
            } else {
                statusTip = "未授予定位权限"
            }
        }
    }

    fun requestLocationOrRun(openMap: Boolean) {
        pendingOpenMapAfterPerm = openMap
        val hasPerm = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            runAutoLocate(alsoOpenMap = openMap)
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("📍 位置") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { requestLocationOrRun(openMap = false) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        } else {
                            Text("🎯 自动获取", fontSize = 12.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (showMapPicker) {
                                showMapPicker = false
                            } else {
                                requestLocationOrRun(openMap = true)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (showMapPicker) "收起地图" else "🗺️ 地图选点", fontSize = 12.sp)
                    }
                }

                if (showMapPicker) {
                    InlineOsmMapPicker(
                        keyToken = mapReadyKey,
                        initialLat = mapInitLat,
                        initialLon = mapInitLon,
                        onPickLatLon = { lat, lon ->
                            onSaveLastMapCoords(lat, lon)
                            scope.launch {
                                val resolved = LocationWeatherHelper.reverseGeocode(context, lat, lon)
                                    ?: String.format("%.4f, %.4f", lat, lon)
                                locationInput = resolved
                            }
                        }
                    )
                }

                OutlinedTextField(
                    value = locationInput,
                    onValueChange = { locationInput = it },
                    label = { Text("位置") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                syncedWeather?.let { w ->
                    Text(
                        text = "${w.icon} ${w.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                statusTip?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirmLocation(locationInput.trim(), syncedWeather)
                onDismiss()
            }) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = {
                onConfirmLocation("", null)
                onDismiss()
            }) { Text("清除") }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InlineOsmMapPicker(
    keyToken: Int,
    initialLat: Double,
    initialLon: Double,
    onPickLatLon: (Double, Double) -> Unit
) {
    val html = remember(keyToken, initialLat, initialLon) {
        """
        <!doctype html><html><head>
        <meta name="viewport" content="width=device-width,initial-scale=1.0"/>
        <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
        <style>html,body,#map{margin:0;padding:0;width:100%;height:100%;background:#eef2f7;}</style>
        </head><body><div id="map"></div>
        <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
        <script>
          if (typeof L !== 'undefined') {
            var map = L.map('map').setView([$initialLat, $initialLon], 12);
            L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 18 }).addTo(map);
            var marker = L.marker([$initialLat, $initialLon]).addTo(map);
            map.on('click', function(e) {
              marker.setLatLng(e.latlng);
              if (window.MapBridge) window.MapBridge.onPick(e.latlng.lat, e.latlng.lng);
            });
          } else {
            document.body.innerHTML = '<div style="padding:16px;font-size:13px;color:#666;">离线状态无法加载地图</div>';
          }
        </script></body></html>
        """.trimIndent()
    }

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(12.dp)),
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                this.settings.javaScriptEnabled = true
                this.settings.domStorageEnabled = true
                webViewClient = WebViewClient()
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onPick(lat: Double, lon: Double) {
                            post { onPickLatLon(lat, lon) }
                        }
                    },
                    "MapBridge"
                )
                loadDataWithBaseURL("https://unpkg.com/", html, "text/html", "UTF-8", null)
            }
        },
        update = { wv ->
            wv.loadDataWithBaseURL("https://unpkg.com/", html, "text/html", "UTF-8", null)
        }
    )
}

@Composable
fun WeatherPickerDialog(
    currentIcon: String,
    currentLabel: String,
    onSaveLastMapCoords: (Double, Double) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    onConfirmWeather: (icon: String, label: String, syncedLocation: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedIcon by remember { mutableStateOf(currentIcon) }
    var labelInput by remember { mutableStateOf(currentLabel) }
    var syncedLocation by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var statusTip by remember { mutableStateOf<String?>(null) }

    fun runAutoWeather() {
        scope.launch {
            isLoading = true
            statusTip = null
            val loc = LocationWeatherHelper.fetchCurrentLocation(context)
            if (loc != null) {
                onSaveLastMapCoords(loc.latitude, loc.longitude)
                syncedLocation = loc.displayName
            }
            val lat = loc?.latitude ?: LocationWeatherHelper.CHENGDU_LAT
            val lon = loc?.longitude ?: LocationWeatherHelper.CHENGDU_LON
            val weather = LocationWeatherHelper.fetchWeatherByCoords(lat, lon)
            isLoading = false
            if (weather != null) {
                selectedIcon = weather.icon
                labelInput = weather.label
            } else {
                statusTip = "未能自动获取天气"
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) runAutoWeather() else statusTip = "未授予定位权限"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🌤️ 天气") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            runAutoWeather()
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                    } else {
                        Text("🎯 自动获取", fontSize = 13.sp)
                    }
                }

                val rows = LocationWeatherHelper.WEATHER_OPTIONS.chunked(4)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { opt ->
                                val selected = selectedIcon == opt.icon
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        )
                                        .clickable {
                                            selectedIcon = opt.icon
                                            labelInput = opt.label
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(opt.icon, fontSize = 20.sp)
                                    Text(opt.label, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    label = { Text("天气详情") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                syncedLocation?.takeIf { it.isNotBlank() }?.let { locStr ->
                    Text(
                        text = "📍${LocationWeatherHelper.extractCityDisplay(locStr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                statusTip?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirmWeather(selectedIcon, labelInput.trim(), syncedLocation)
                onDismiss()
            }) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = {
                onConfirmWeather("", "", null)
                onDismiss()
            }) { Text("清除") }
        }
    )
}

@Composable
fun VoiceRecorderDialog(
    audioManager: AudioVoiceManager,
    mediaStorage: MediaStorageManager,
    onDismiss: () -> Unit,
    onRecorded: (fileName: String, durationSec: Int) -> Unit
) {
    val context = LocalContext.current
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var activeFileName by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun beginRecording() {
        runCatching {
            val (name, file) = mediaStorage.createNewAudioFile()
            audioManager.startRecording(file)
            activeFileName = name
            elapsedSec = 0
            isRecording = true
            errorMsg = null
        }.onFailure {
            errorMsg = "无法启动录音：${it.message}"
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) beginRecording() else errorMsg = "未授予麦克风权限"
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1000)
            elapsedSec += 1
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) audioManager.cancelRecording()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isRecording) 1.18f else 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "pulseScale"
    )

    AlertDialog(
        onDismissRequest = {
            if (isRecording) audioManager.cancelRecording()
            onDismiss()
        },
        title = { Text("🎙️ 语音") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            if (isRecording) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                        .clickable {
                            if (!isRecording) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) beginRecording()
                                else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isRecording) "🔴" else "🎙️", fontSize = 30.sp)
                }

                Text(
                    text = String.format("%d:%02d", elapsedSec / 60, elapsedSec % 60),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            if (isRecording) {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    onClick = {
                        val name = activeFileName
                        val dur = audioManager.stopRecording()
                        isRecording = false
                        if (name != null) onRecorded(name, dur)
                        onDismiss()
                    }
                ) { Text("插入") }
            } else {
                Button(onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) beginRecording()
                    else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) { Text("录音") }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (isRecording) audioManager.cancelRecording()
                onDismiss()
            }) { Text("取消") }
        }
    )
}

@Composable
fun DopamineColorPickerDialog(
    title: String,
    isHighlight: Boolean,
    currentHex: String,
    onDismiss: () -> Unit,
    onSelectColor: (String) -> Unit
) {
    var showMoreColors by remember { mutableStateOf(false) }
    val primaryChoices = if (isHighlight) DOPAMINE_HIGHLIGHT_COLORS else DOPAMINE_TEXT_COLORS

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            onSelectColor("")
                            onDismiss()
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (isHighlight) Color.Transparent else Color(0xFF1F2328))
                                .border(
                                    width = if (currentHex.isEmpty()) 2.5.dp else 1.dp,
                                    color = if (currentHex.isEmpty()) MaterialTheme.colorScheme.primary else Color.Gray,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isHighlight) Text("∅", fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(if (isHighlight) "透明" else "黑", fontSize = 11.sp)
                    }

                    primaryChoices.forEach { (hex, name) ->
                        val selected = currentHex.equals(hex, ignoreCase = true)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                onSelectColor(hex)
                                onDismiss()
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                        shape = CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(name, fontSize = 11.sp)
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = { showMoreColors = !showMoreColors }) {
                        Text(if (showMoreColors) "收起" else "更多")
                    }
                }

                if (showMoreColors) {
                    val rows = EXTENDED_FINE_COLORS.chunked(6)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                row.forEach { hex ->
                                    val selected = currentHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(hex))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                onSelectColor(hex)
                                                onDismiss()
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
