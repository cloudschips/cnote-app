package com.cnote.app.ui.profile

import android.net.Uri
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.cnote.app.theme.AtmosphereEngine
import com.cnote.app.theme.AtmosphereWeather
import com.cnote.app.theme.CnoteThemes
import com.cnote.app.theme.DayPeriodType
import com.cnote.app.theme.LocalCnoteAtmosphere
import com.cnote.app.theme.LocalCnoteThemeSpec
import com.cnote.app.theme.SeasonType
import com.cnote.app.ui.components.EmojiAvatarPickerGrid
import com.cnote.app.ui.components.SunMoonModeToggle
import com.cnote.app.ui.components.UserAvatarView
import com.cnote.app.ui.components.seasonalCardDecoration
import com.cnote.app.ui.lock.PatternLockCanvas
import com.cnote.app.ui.lock.PinLockPad
import java.io.File

private enum class SettingsAccordionSection {
    THEME, PRIVACY, EDITOR
}

@Composable
fun ProfileScreen(
    settings: AppSettingsState,
    avatarFile: File?,
    allDiaries: List<DiaryEntity>,
    fonts: List<UserFontEntity>,
    onUpdateNickname: (String) -> Unit,
    onSelectAvatarEmoji: (String) -> Unit,
    onPickAvatarPhoto: (Uri) -> Unit,
    onSelectPaletteIndex: (Int) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectThemeId: (String) -> Unit,
    onUpdateSeasonOverride: (String?) -> Unit,
    onUpdatePeriodOverride: (String?) -> Unit,
    onUpdateWeatherOverride: (String?) -> Unit,
    onResetAtmosphereOverrides: () -> Unit,
    onRefreshLiveWeather: () -> Unit,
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
    onUpdateDefaultIndent: (Int) -> Unit,
    onUpdateAutoFetchLocationWeather: (Boolean) -> Unit,
    onUpdateQuickFonts: (List<QuickFontShortcut>) -> Unit,
    onUpdateStickerShortcuts: (List<String>) -> Unit,
    onUpdateStickerDefault: (String, StickerStyleConfig) -> Unit,
    onExportSelectedBackup: (diaries: List<DiaryEntity>, password: String?, includeAllAssets: Boolean) -> Unit,
    onImportFullBackup: (uri: Uri, password: String?) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val themeSpec = LocalCnoteThemeSpec.current
    val atmosphere = LocalCnoteAtmosphere.current
    val biometricSupported = remember { BiometricHelper.isBiometricAvailable(context) }
    val cardContainerColor = if (atmosphere.isActive) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    // Only ONE top-level accordion section can be expanded at a time!
    var expandedSection by remember { mutableStateOf<SettingsAccordionSection?>(null) }

    var showProfileEditDialog by remember { mutableStateOf(false) }
    var showSetupPinDialog by remember { mutableStateOf(false) }
    var showSetupPatternDialog by remember { mutableStateOf(false) }
    var showInlineSecurityQuestion by remember { mutableStateOf(false) }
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
            .background(if (atmosphere.isActive) Color.Transparent else MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Top: Player info (no stats shown)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .seasonalCardDecoration(atmosphere, cornerRadius = 22.dp, isHeroCard = true)
                    .clickable { showProfileEditDialog = true },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = cardContainerColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatarView(
                        avatarFile = avatarFile,
                        avatarEmoji = settings.avatarEmoji,
                        sizeDp = 60
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = settings.nickname,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text("✏️", fontSize = 17.sp)
                }
            }
        }

        // 2. Vertical Single-Open Accordion Settings Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardContainerColor)
            ) {
                Column {
                    // Section A: 主题设置 (Multi-Color & Four-Seasons Real-Time)
                    AccordionHeaderRow(
                        emoji = "🎨",
                        title = "主题设置",
                        trailingHint = null,
                        expanded = expandedSection == SettingsAccordionSection.THEME,
                        onClick = {
                            expandedSection = if (expandedSection == SettingsAccordionSection.THEME) null else SettingsAccordionSection.THEME
                        }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SettingsAccordionSection.THEME,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        val isFourSeasons = settings.themeId == AtmosphereEngine.THEME_ID_FOUR_SEASONS
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Theme selector: 多色主题 vs 四季实时
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeChoicePill(
                                    modifier = Modifier.weight(1f),
                                    emoji = "🎨",
                                    label = "多色主题",
                                    selected = !isFourSeasons,
                                    onClick = { onSelectThemeId(AtmosphereEngine.THEME_ID_MULTI_COLOR) }
                                )
                                ThemeChoicePill(
                                    modifier = Modifier.weight(1f),
                                    emoji = "🌿",
                                    label = "四季实时",
                                    selected = isFourSeasons,
                                    onClick = { onSelectThemeId(AtmosphereEngine.THEME_ID_FOUR_SEASONS) }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                            if (!isFourSeasons) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("显示模式", style = MaterialTheme.typography.bodyMedium)
                                    SunMoonModeToggle(
                                        isDarkMode = settings.darkMode,
                                        onToggle = onToggleDarkMode
                                    )
                                }

                                // Vertical list of Multi-Color palettes
                                CnoteThemes.MULTI_COLOR_PALETTES.forEachIndexed { idx, palette ->
                                    val selected = idx == themeSpec.paletteIndex
                                    val dotColor = if (settings.darkMode) palette.primaryDark else palette.primaryLight
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                else MaterialTheme.colorScheme.background.copy(alpha = 0.45f)
                                            )
                                            .clickable { onSelectPaletteIndex(idx) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = palette.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Four-Seasons Real-Time status + manual override/preview switchers
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = buildString {
                                            append("${atmosphere.season.emoji}${atmosphere.season.displayName}")
                                            if (atmosphere.solarTermName.isNotBlank() && settings.seasonOverride == null) {
                                                append("(${atmosphere.solarTermName})")
                                            }
                                            append(" · ${atmosphere.dayPeriod.emoji}${atmosphere.dayPeriod.displayName}")
                                            append(" · ${atmosphere.weather.emoji}${atmosphere.weather.displayName}")
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (atmosphere.isOverridden) {
                                        TextButton(
                                            onClick = onResetAtmosphereOverrides,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            Text("恢复实时", fontSize = 12.sp)
                                        }
                                    }
                                    IconButton(
                                        onClick = onRefreshLiveWeather,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "刷新天气",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                AtmosphereOptionStrip(
                                    title = "季节",
                                    selectedKey = settings.seasonOverride,
                                    options = listOf(null to "实时") + SeasonType.entries.map {
                                        it.wireId to "${it.emoji}${it.displayName}"
                                    },
                                    onSelect = onUpdateSeasonOverride
                                )

                                AtmosphereOptionStrip(
                                    title = "时段",
                                    selectedKey = settings.periodOverride,
                                    options = listOf(null to "实时") + DayPeriodType.entries.map {
                                        it.wireId to "${it.emoji}${it.displayName}"
                                    },
                                    onSelect = onUpdatePeriodOverride
                                )

                                AtmosphereOptionStrip(
                                    title = "天气",
                                    selectedKey = settings.weatherOverride,
                                    options = listOf(null to "实时") + AtmosphereWeather.entries.map {
                                        it.wireId to "${it.emoji}${it.displayName}"
                                    },
                                    onSelect = onUpdateWeatherOverride
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )

                    // Section B: 安全和隐私 (trailing hint ONLY when no password is set: "未设置密码"; blank when set!)
                    AccordionHeaderRow(
                        emoji = "🔒",
                        title = "安全和隐私",
                        trailingHint = if (settings.lockType == LockType.NONE) "未设置密码" else null,
                        expanded = expandedSection == SettingsAccordionSection.PRIVACY,
                        onClick = {
                            expandedSection = if (expandedSection == SettingsAccordionSection.PRIVACY) null else SettingsAccordionSection.PRIVACY
                        }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SettingsAccordionSection.PRIVACY,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LockType.entries.forEach { mode ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            when (mode) {
                                                LockType.NONE -> onDisableLock()
                                                LockType.PIN -> showSetupPinDialog = true
                                                LockType.PATTERN -> showSetupPatternDialog = true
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
                                                LockType.PIN -> showSetupPinDialog = true
                                                LockType.PATTERN -> showSetupPatternDialog = true
                                            }
                                        }
                                    )
                                    Text(mode.displayName, style = MaterialTheme.typography.bodyMedium)
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("指纹解锁", style = MaterialTheme.typography.bodyMedium)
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
                                Text("防截屏", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = settings.preventScreenshot,
                                    onCheckedChange = onTogglePreventScreenshot
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                            // Inline expandable security question form
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showInlineSecurityQuestion = !showInlineSecurityQuestion }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("安全问题", style = MaterialTheme.typography.bodyMedium)
                                Icon(
                                    imageVector = if (showInlineSecurityQuestion) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = showInlineSecurityQuestion) {
                                var q by remember(settings.securityQuestion) { mutableStateOf(settings.securityQuestion) }
                                var h by remember(settings.securityHint) { mutableStateOf(settings.securityHint) }
                                var a by remember { mutableStateOf("") }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = q,
                                        onValueChange = { q = it },
                                        label = { Text("问题") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = h,
                                        onValueChange = { h = it },
                                        label = { Text("提示") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = a,
                                        onValueChange = { a = it },
                                        label = { Text("答案") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            onSaveSecurityQuestion(q, h, a)
                                            a = ""
                                            showInlineSecurityQuestion = false
                                        },
                                        enabled = q.isNotBlank() && a.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text("保存安全问题") }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                            // Vertical auto-lock options
                            Text("自动锁定", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val timeouts = listOf(0 to "立即", 60 to "1分钟", 300 to "5分钟", -1 to "仅冷启动")
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                timeouts.forEach { (sec, label) ->
                                    val active = settings.autoLockSeconds == sec
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                else MaterialTheme.colorScheme.background.copy(alpha = 0.45f)
                                            )
                                            .clickable { onUpdateAutoLockSeconds(sec) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(label, style = MaterialTheme.typography.bodySmall)
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )

                    // Section C: 编辑设置 (no trailing hint, vertical inline accordion with 默认设置 / 快捷方式设置 / 字体管理)
                    AccordionHeaderRow(
                        emoji = "🛠️",
                        title = "编辑设置",
                        trailingHint = null,
                        expanded = expandedSection == SettingsAccordionSection.EDITOR,
                        onClick = {
                            expandedSection = if (expandedSection == SettingsAccordionSection.EDITOR) null else SettingsAccordionSection.EDITOR
                        }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SettingsAccordionSection.EDITOR,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        EditorSettingsAccordionContent(
                            settings = settings,
                            fonts = fonts,
                            onImportFont = onImportFont,
                            onDeleteCustomFont = onDeleteCustomFont,
                            onUpdateTitleFont = onUpdateTitleFont,
                            onUpdateBodyFont = onUpdateBodyFont,
                            onUpdateDefaultIndent = onUpdateDefaultIndent,
                            onUpdateAutoFetchLocationWeather = onUpdateAutoFetchLocationWeather,
                            onUpdateQuickFonts = onUpdateQuickFonts,
                            onUpdateStickerShortcuts = onUpdateStickerShortcuts,
                            onUpdateStickerDefault = onUpdateStickerDefault,
                            onShowMessage = onShowMessage
                        )
                    }
                }
            }
        }

        // 3. Backup & Export Card (two action buttons at the bottom)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardContainerColor)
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
                        ) { Text("📤 导出") }
                        OutlinedButton(
                            onClick = { backupPicker.launch(arrayOf("application/zip", "*/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("📥 导入恢复") }
                    }
                }
            }
        }
    }

    // Profile Edit Dialog
    if (showProfileEditDialog) {
        var nickText by remember { mutableStateOf(settings.nickname) }
        AlertDialog(
            onDismissRequest = { showProfileEditDialog = false },
            title = { Text("个人信息") },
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
                        }) { Text("🖼️ 相册") }
                    }
                    EmojiAvatarPickerGrid(
                        selectedEmoji = settings.avatarEmoji,
                        onSelectEmoji = onSelectAvatarEmoji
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

    pendingImportUri?.let { uri ->
        var password by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("导入恢复") },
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
private fun AccordionHeaderRow(
    emoji: String,
    title: String,
    trailingHint: String?,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 19.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (!trailingHint.isNullOrBlank()) {
            Text(
                text = trailingHint,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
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

@Composable
private fun ThemeChoicePill(
    modifier: Modifier = Modifier,
    emoji: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
            )
            .border(
                width = if (selected) 1.3.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(emoji, fontSize = 15.sp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AtmosphereOptionStrip(
    title: String,
    selectedKey: String?,
    options: List<Pair<String?, String>>,
    onSelect: (String?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (key, label) ->
                val isSelected = selectedKey == key
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.background.copy(alpha = 0.55f)
                        )
                        .border(
                            width = if (isSelected) 1.2.dp else 0.7.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(9.dp)
                        )
                        .clickable { onSelect(key) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
