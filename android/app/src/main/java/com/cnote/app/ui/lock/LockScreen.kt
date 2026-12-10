package com.cnote.app.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.cnote.app.data.model.AppSettingsState
import com.cnote.app.data.model.LockType
import com.cnote.app.security.BiometricHelper
import com.cnote.app.ui.components.InteractiveCnoteAppIcon
import kotlinx.coroutines.launch

@Composable
fun LockScreen(
    settings: AppSettingsState,
    onVerifyCredential: suspend (String) -> Boolean,
    onVerifySecurityAnswer: suspend (String) -> Boolean,
    onResetLockAfterRecovery: suspend () -> Unit,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    var pinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    val canUseBiometric = remember(settings.biometricEnabled, activity) {
        settings.biometricEnabled && activity != null && BiometricHelper.isBiometricAvailable(context)
    }

    fun triggerBiometric() {
        if (activity == null) return
        BiometricHelper.authenticate(
            activity = activity,
            onSuccess = onUnlocked,
            onError = { msg -> errorMessage = msg }
        )
    }

    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric) {
            triggerBiometric()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                InteractiveCnoteAppIcon(compact = false, accentBarColor = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = if (settings.lockType == LockType.PATTERN) "🔐 绘制图案" else "🔐 输入密码",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                errorMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (settings.lockType == LockType.PATTERN) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    PatternLockCanvas(
                        isError = errorMessage != null,
                        onPatternComplete = { pattern ->
                            scope.launch {
                                if (onVerifyCredential(pattern)) {
                                    errorMessage = null
                                    onUnlocked()
                                } else {
                                    errorMessage = "图案不正确"
                                }
                            }
                        }
                    )
                }
            } else {
                PinLockPad(
                    pin = pinInput,
                    maxLength = 6,
                    onDigit = { digit ->
                        errorMessage = null
                        if (pinInput.length < 6) {
                            pinInput += digit
                            if (pinInput.length >= 4) {
                                val candidate = pinInput
                                scope.launch {
                                    if (onVerifyCredential(candidate)) {
                                        pinInput = ""
                                        onUnlocked()
                                    } else if (candidate.length == 6) {
                                        pinInput = ""
                                        errorMessage = "密码错误"
                                    }
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                    },
                    onConfirm = {
                        if (pinInput.isNotEmpty()) {
                            val candidate = pinInput
                            scope.launch {
                                if (onVerifyCredential(candidate)) {
                                    pinInput = ""
                                    onUnlocked()
                                } else {
                                    pinInput = ""
                                    errorMessage = "密码错误"
                                }
                            }
                        }
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canUseBiometric) {
                    TextButton(onClick = { triggerBiometric() }) {
                        Text("👆 指纹解锁")
                    }
                }
                if (settings.securityQuestion.isNotBlank() && settings.hasSecurityAnswer) {
                    TextButton(onClick = { showRecoveryDialog = true }) {
                        Text("🔑 忘记密码")
                    }
                }
            }
        }
    }

    if (showRecoveryDialog) {
        SecurityQuestionRecoveryDialog(
            question = settings.securityQuestion,
            hint = settings.securityHint,
            onDismiss = { showRecoveryDialog = false },
            onVerify = onVerifySecurityAnswer,
            onRecovered = {
                scope.launch {
                    onResetLockAfterRecovery()
                    showRecoveryDialog = false
                    onUnlocked()
                }
            }
        )
    }
}

@Composable
fun PinLockPad(
    pin: String,
    maxLength: Int = 6,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onConfirm: (() -> Unit)? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(maxLength) { index ->
                val filled = index < pin.length
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (filled) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .border(
                            width = 1.5.dp,
                            color = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("OK", "0", "DEL")
        )
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    row.forEach { key ->
                        when (key) {
                            "OK" -> {
                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = onConfirm != null && pin.length >= 4) {
                                            onConfirm?.invoke()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (onConfirm != null) {
                                        Text(
                                            text = "确认",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (pin.length >= 4) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        )
                                    }
                                }
                            }
                            "DEL" -> {
                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .clickable { onBackspace() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            else -> {
                                Surface(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .clickable { onDigit(key) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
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

@Composable
private fun SecurityQuestionRecoveryDialog(
    question: String,
    hint: String,
    onDismiss: () -> Unit,
    onVerify: suspend (String) -> Boolean,
    onRecovered: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var answer by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🔑 安全问题") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = question, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                if (hint.isNotBlank()) {
                    Text(
                        text = "提示：$hint",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = answer,
                    onValueChange = {
                        answer = it
                        error = null
                    },
                    label = { Text("答案") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        if (onVerify(answer)) onRecovered() else error = "答案不正确"
                    }
                },
                enabled = answer.isNotBlank()
            ) { Text("验证") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
