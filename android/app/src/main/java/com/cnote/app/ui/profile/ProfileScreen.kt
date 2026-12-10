package com.cnote.app.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.data.local.UserFontEntity
import com.cnote.app.data.model.AppSettingsState
import com.cnote.app.data.model.LockType
import com.cnote.app.data.model.QuickFontShortcut
import com.cnote.app.data.model.StickerStyleConfig
import com.cnote.app.security.BiometricHelper
import com.cnote.app.theme.CnoteThemes
import com.cnote.app.theme.LocalCnoteThemeSpec
import com.cnote.app.ui.components.EmojiAvatarPickerGrid
import com.cnote.app.ui.components.UserAvatarView
import com.cnote.app.ui.lock.PatternLockCanvas
import com.cnote.app.ui.lock.PinLockPad
import java.io.File

@Composable
fun ProfileScreen(
    settings: AppSettingsState,
    avatarFile: File?,
    totalDiaries: Int,
    activeDays: Int,
    totalWords: Int,
    allDiaries: List<DiaryEntity>,
    fonts: List<UserFontEntity>,
    onUpdateNickname: (String) -> Unit,
    onSelectAvatarEmoji: (String) -> Unit,
    onPickAvatarPhoto: (Uri) -> Unit,
    onSelectPaletteIndex: (Int) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSetLockCredential: (LockType, String) -> Unit,
    onDisableLock: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onUpdateAutoLockSeconds: (Int) -> Unit,
    onTogglePreventScreenshot: (Boolean) -> Unit,
    onSaveSecurityQuestion: (question: String, hint: String, answer: String) -> Unit,
    onImportFont: (Uri) -> Unit,
    onDeleteCustomFont: (UserFontEntity) -> Unit,
    onUpdateTitleFont: (String) -> Unit,
    onUpdateBodyFont: (String) -> Unit,
    onUpdateQuickFonts: (List<QuickFontShortcut>) -> Unit,
    onUpdateStickerShortcuts: (List<String>) -> Unit,
    onUpdateStickerDefault: (String, StickerStyleConfig) -> Unit,
    onExportSelectedBackup: (diaries: List<DiaryEntity>, password: String?, includeAllAssets: Boolean) -> Unit,
    onImportFullBackup: (uri: Uri, password: String?) -> Unit
) {
    val context = LocalContext.current
    val themeSpec = LocalCnoteThemeSpec.current
    val biometricSupported = remember { BiometricHelper.isBiometricAvailable(context) }

    var showProfileEditDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showEditorSettingsSheet by remember { mutableStateOf(false) }
    var showSetupPinDialog by remember { mutableStateOf(false) }
    var showSetupPatternDialog by remember { mutableStateOf(false) }
    var showSecurityQuestionDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickAvatarPhoto(uri)
    }

    val backupPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImportUri = uri
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top: Player info + stats
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showProfileEditDialog = true },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatarView(
                            avatarFile = avatarFile,
                            avatarEmoji = settings.avatarEmoji,
                            sizeDp = 62
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.nickname,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${themeSpec.paletteEmoji} ${themeSpec.paletteName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("✏️", fontSize = 18.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PlayerMetricItem("📖", totalDiaries.toString(), "篇数")
                        PlayerMetricItem("📅", activeDays.toString(), "天数")
                        PlayerMetricItem(
                            "🪶",
                            if (totalWords >= 10000) String.format("%.1fw", totalWords / 10000f) else totalWords.toString(),
                            "字数"
                        )
                    }
                }
            }
        }

        // 2. Settings Menu Group (Theme, Security & Privacy, Editor Settings)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    SettingsNavRow(
                        emoji = "🎨",
                        title = "主题设置",
                        trailingText = "多色 · ${if (settings.darkMode) "黑夜" else "白天"}",
                        onClick = { showThemeDialog = true }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                    SettingsNavRow(
                        emoji = "🔒",
                        title = "安全和隐私",
                        trailingText = settings.lockType.displayName,
                        onClick = { showPrivacyDialog = true }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                    SettingsNavRow(
                        emoji = "🛠️",
                        title = "编辑设置",
                        trailingText = "字体 · 补充贴",
                        onClick = { showEditorSettingsSheet = true }
                    )
                }
            }
        }

        // 3. Backup & Export Card (two action buttons at the bottom)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "📦 备份和导出",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showExportDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("📤 导出")
                        }
                        OutlinedButton(
                            onClick = { backupPicker.launch(arrayOf("application/zip", "*/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("📥 导入恢复")
                        }
                    }
                }
            }
        }
    }

    // Profile Edit Dialog (Nickname + Emoji Avatar or Photo)
    if (showProfileEditDialog) {
        var nickText by remember { mutableStateOf(settings.nickname) }
        AlertDialog(
            onDismissRequest = { showProfileEditDialog = false },
            title = { Text("🎭 个人信息") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nickText,
                        onValueChange = { nickText = it },
                        label = { Text("昵称") },
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("头像", style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = {
                            avatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }) {
                            Text("🖼️ 相册")
                        }
                    }
                    EmojiAvatarPickerGrid(
                        selectedEmoji = settings.avatarEmoji,
                        onSelectEmoji = { onSelectAvatarEmoji(it) }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateNickname(nickText)
                    showProfileEditDialog = false
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showProfileEditDialog = false }) { Text("取消") }
            }
        )
    }

    // Theme Settings Dialog (Multi-color theme + Light/Dark mode)
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("🎨 主题设置") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("显示模式", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = !settings.darkMode,
                            onClick = { onToggleDarkMode(false) },
                            label = { Text("☀️ 白天") }
                        )
                        FilterChip(
                            selected = settings.darkMode,
                            onClick = { onToggleDarkMode(true) },
                            label = { Text("🌙 黑夜") }
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("多色主题", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "🍂 四季实时 · 规划中",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val rows = CnoteThemes.MULTI_COLOR_PALETTES.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEachIndexed { rIdx, row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEachIndexed { cIdx, palette ->
                                    val idx = rIdx * 3 + cIdx
                                    val selected = idx == themeSpec.paletteIndex
                                    val dotColor = if (settings.darkMode) palette.primaryDark else palette.primaryLight
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { onSelectPaletteIndex(idx) }
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(palette.displayName, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("完成") }
            }
        )
    }

    // Security & Privacy Dialog
    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("🔒 安全和隐私") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LockType.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    when (mode) {
                                        LockType.NONE -> onDisableLock()
                                        LockType.PIN -> {
                                            showPrivacyDialog = false
                                            showSetupPinDialog = true
                                        }
                                        LockType.PATTERN -> {
                                            showPrivacyDialog = false
                                            showSetupPatternDialog = true
                                        }
                                    }
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.lockType == mode,
                                onClick = {
                                    when (mode) {
                                        LockType.NONE -> onDisableLock()
                                        LockType.PIN -> {
                                            showPrivacyDialog = false
                                            showSetupPinDialog = true
                                        }
                                        LockType.PATTERN -> {
                                            showPrivacyDialog = false
                                            showSetupPatternDialog = true
                                        }
                                    }
                                }
                            )
                            Text(mode.displayName)
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("👆 指纹解锁", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.biometricEnabled,
                            enabled = biometricSupported && settings.lockType != LockType.NONE,
                            onCheckedChange = onToggleBiometric
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("🛡️ 防截屏", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.preventScreenshot,
                            onCheckedChange = onTogglePreventScreenshot
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                showPrivacyDialog = false
                                showSecurityQuestionDialog = true
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("🔑 安全问题", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (settings.hasSecurityAnswer) "已设置 ▸" else "未设置 ▸",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider()

                    Text("⏱️ 自动锁定", style = MaterialTheme.typography.labelLarge)
                    val timeouts = listOf(0 to "立即", 60 to "1分钟", 300 to "5分钟", -1 to "冷启动")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        timeouts.forEach { (sec, label) ->
                            val active = settings.autoLockSeconds == sec
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { onUpdateAutoLockSeconds(sec) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("完成") }
            }
        )
    }

    // Editor Settings Sheet (Fonts + Quick Fonts + Sticker Settings)
    if (showEditorSettingsSheet) {
        EditorSettingsSheet(
            settings = settings,
            fonts = fonts,
            onDismiss = { showEditorSettingsSheet = false },
            onImportFont = onImportFont,
            onDeleteCustomFont = onDeleteCustomFont,
            onUpdateTitleFont = onUpdateTitleFont,
            onUpdateBodyFont = onUpdateBodyFont,
            onUpdateQuickFonts = onUpdateQuickFonts,
            onUpdateStickerShortcuts = onUpdateStickerShortcuts,
            onUpdateStickerDefault = onUpdateStickerDefault
        )
    }

    // Setup PIN / Pattern / Security Question
    if (showSetupPinDialog) {
        SetupPinDialog(
            onDismiss = { showSetupPinDialog = false },
            onConfirmed = { pin ->
                onSetLockCredential(LockType.PIN, pin)
                showSetupPinDialog = false
            }
        )
    }

    if (showSetupPatternDialog) {
        SetupPatternDialog(
            onDismiss = { showSetupPatternDialog = false },
            onConfirmed = { pattern ->
                onSetLockCredential(LockType.PATTERN, pattern)
                showSetupPatternDialog = false
            }
        )
    }

    if (showSecurityQuestionDialog) {
        var question by remember { mutableStateOf(settings.securityQuestion) }
        var hint by remember { mutableStateOf(settings.securityHint) }
        var answer by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showSecurityQuestionDialog = false },
            title = { Text("🔑 安全问题") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text("问题") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = hint,
                        onValueChange = { hint = it },
                        label = { Text("提示") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it },
                        label = { Text("答案") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveSecurityQuestion(question, hint, answer)
                        showSecurityQuestionDialog = false
                    },
                    enabled = question.isNotBlank() && answer.isNotBlank()
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showSecurityQuestionDialog = false }) { Text("取消") }
            }
        )
    }

    // Selective Export Dialog (Date range + Diary selection + Password)
    if (showExportDialog) {
        SelectiveExportDialog(
            allDiaries = allDiaries,
            onDismiss = { showExportDialog = false },
            onExportSelected = { diaries, pwd, fullAssets ->
                showExportDialog = false
                onExportSelectedBackup(diaries, pwd, fullAssets)
            }
        )
    }

    // Import Backup Password Dialog
    pendingImportUri?.let { uri ->
        var password by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("📥 导入恢复") },
            text = {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("密码（未加密留空）") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val pwd = password.ifBlank { null }
                    pendingImportUri = null
                    onImportFullBackup(uri, pwd)
                }) { Text("导入") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun PlayerMetricItem(emoji: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "$emoji $label",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsNavRow(
    emoji: String,
    title: String,
    trailingText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 20.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = trailingText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SetupPinDialog(
    onDismiss: () -> Unit,
    onConfirmed: (String) -> Unit
) {
    var firstPin by remember { mutableStateOf<String?>(null) }
    var currentPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (firstPin == null) "设置数字密码（4~6位）" else "再次确认") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                PinLockPad(
                    pin = currentPin,
                    maxLength = 6,
                    onDigit = { d ->
                        error = null
                        if (currentPin.length < 6) currentPin += d
                    },
                    onBackspace = { if (currentPin.isNotEmpty()) currentPin = currentPin.dropLast(1) },
                    onConfirm = {
                        if (currentPin.length < 4) {
                            error = "至少 4 位"
                        } else if (firstPin == null) {
                            firstPin = currentPin
                            currentPin = ""
                        } else if (firstPin == currentPin) {
                            onConfirmed(currentPin)
                        } else {
                            error = "两次不一致"
                            firstPin = null
                            currentPin = ""
                        }
                    }
                )
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun SetupPatternDialog(
    onDismiss: () -> Unit,
    onConfirmed: (String) -> Unit
) {
    var firstPattern by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (firstPattern == null) "绘制图案（≥4点）" else "再次绘制") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                }
                PatternLockCanvas(
                    isError = error != null,
                    onPatternComplete = { pattern ->
                        val dotCount = pattern.split("-").size
                        if (dotCount < 4) {
                            error = "至少连接 4 点"
                        } else if (firstPattern == null) {
                            firstPattern = pattern
                            error = null
                        } else if (firstPattern == pattern) {
                            onConfirmed(pattern)
                        } else {
                            error = "两次不一致"
                            firstPattern = null
                        }
                    }
                )
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
