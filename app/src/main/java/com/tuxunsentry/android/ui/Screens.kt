package com.tuxunsentry.android.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuxunsentry.android.BuildConfig
import com.tuxunsentry.android.logic.Strings
import com.tuxunsentry.android.model.Detection
import com.tuxunsentry.android.model.RecordResult
import com.tuxunsentry.android.model.UsbEventRecord
import com.tuxunsentry.android.model.UsbMode
import com.tuxunsentry.android.model.Verdict
import com.tuxunsentry.android.service.SentryState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatTime(millis: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(millis))

private fun formatFullTime(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(millis))

// ---------------------------------------------------------------- 确认卡
// 设计卡第 2 节：屏幕中间一张圆角大卡。设备图标 + 设备名、当前模式
// （大字）、可疑警告条（有才显示，红色）、厂商 / 类型 / 时间三行小字，
// 底部两个大按钮。点后按钮变加载态，成功打勾收起，失败留在窗上写清原因。

@Composable
fun ConfirmCard(
    detection: Detection,
    isOtg: Boolean,
    otgKindLabel: String,
    busy: Boolean,
    onAllow: () -> Unit,
    onDeny: () -> Unit,
) {
    val suspicious = detection.verdict == Verdict.SUSPICIOUS
    val warning = detection.verdict == Verdict.WARNING
    val containerColor = when {
        suspicious -> MaterialTheme.colorScheme.errorContainer
        warning -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val onContainer = when {
        suspicious -> MaterialTheme.colorScheme.onErrorContainer
        warning -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = MaterialTheme.shapes.extraLargeIncreased,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when {
                        suspicious -> Icons.Filled.WarningAmber
                        warning -> Icons.Filled.WarningAmber
                        else -> Icons.Filled.Usb
                    },
                    contentDescription = null,
                    tint = if (suspicious) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.size(12.dp))
                Column {
                    Text(
                        text = when {
                            suspicious -> Strings.confirmTitleSuspicious
                            isOtg -> otgKindLabel
                            else -> Strings.confirmTitle
                        },
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = onContainer,
                    )
                    Text(
                        text = detection.deviceName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = onContainer,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isOtg) otgKindLabel else Strings.modeName(detection.mode),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = onContainer,
            )
            if (detection.reasons.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                for (reason in detection.reasons) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = if (suspicious) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = Strings.reasonText(reason),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onContainer,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            if (detection.detailLines.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                for ((k, v) in detection.detailLines) {
                    DetailRow(label = k, value = v, color = onContainer)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (busy) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.size(12.dp))
                    Text(
                        text = Strings.switchingBack,
                        style = MaterialTheme.typography.bodyMedium,
                        color = onContainer,
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = onDeny,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(Strings.denyButton)
                    }
                    Button(
                        onClick = onAllow,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (isOtg) Strings.allowOtgButton else Strings.allowButton)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = color)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = color,
        )
    }
}

// ---------------------------------------------------------------- 首启权限页
// 设计卡「权限清单」：首启一张页，一次要齐悬浮窗、无障碍、通知、USB、
// 存储 / 全部文件访问，逐项写清用途，没开的逐项带去开。不申请联网、
// 不申请位置。进入按钮一直能点，不拿权限卡人。

data class OnboardingItem(
    val title: String,
    val desc: String,
    val isOn: Boolean,
    val onOpen: () -> Unit,
)

@Composable
fun OnboardingScreen(
    items: List<OnboardingItem>,
    onEnter: () -> Unit,
    onOpenAll: (() -> Unit)? = null,
) {
    val remaining = items.count { !it.isOn }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp),
            )
        }
        item {
            Text(
                text = Strings.onboardingTitle,
                style = MaterialTheme.typography.headlineMediumEmphasized,
            )
        }
        item {
            Text(text = Strings.onboardingBody, style = MaterialTheme.typography.bodyLarge)
        }
        items(items) { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (item.isOn) Strings.permOn else Strings.permOff,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (item.isOn) Color(0xFF1B7A3D) else MaterialTheme.colorScheme.error,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = item.desc, style = MaterialTheme.typography.bodyMedium)
                    if (!item.isOn) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = item.onOpen) {
                            Text(Strings.tapToOpenSettings)
                        }
                    }
                }
            }
        }
        item {
            if (remaining > 0) {
                Text(
                    text = Strings.onboardingRemaining.format(remaining),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // 全部去开启：点一下打开第一个没开的权限，回来再点开下一个。
        if (remaining > 0 && onOpenAll != null) {
            item {
                OutlinedButton(
                    onClick = onOpenAll,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(Strings.onboardingOpenAll)
                }
            }
        }
        item {
            Button(
                onClick = onEnter,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(Strings.onboardingEnter)
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

// ---------------------------------------------------------------- 主页
// 设计卡第 1 节：顶部大状态卡（未连接灰 / 仅充电绿 / 传文件橙 / 可疑红）
// + 电流电压功率 + 本次连接设备信息 + 今日记录入口，全部可滚动。

@Composable
fun HomeScreen(
    detection: Detection,
    powerText: String,
    isCharging: Boolean,
    todayPlugged: Int,
    todayDenied: Int,
    pending: SentryState.PendingConfirm?,
    storageScan: SentryState.StorageScanState?,
    crashNotice: Boolean = false,
    onCrashNoticeDismiss: () -> Unit = {},
    onGoRecords: () -> Unit,
    onGoConfirm: () -> Unit,
) {
    val statusColor = when (detection.verdict) {
        Verdict.SAFE -> if (detection.mode == UsbMode.DISCONNECTED) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            Color(0xFF1B7A3D)
        }
        Verdict.NEEDS_CONFIRM -> Color(0xFFB26A00)
        Verdict.WARNING -> Color(0xFF8C6D00)
        Verdict.SUSPICIOUS -> MaterialTheme.colorScheme.error
    }
    val statusText = when {
        detection.mode == UsbMode.DISCONNECTED -> Strings.statusNotConnected
        detection.verdict == Verdict.SUSPICIOUS -> Strings.statusSuspicious
        detection.verdict == Verdict.WARNING -> Strings.statusWarning
        detection.mode.isDataMode -> Strings.statusData
        else -> Strings.statusCharging
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }
        // 上次启动崩过：顶部提示一句，崩溃信息已自动复制到剪贴板。
        if (crashNotice) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                    shape = MaterialTheme.shapes.extraLargeIncreased,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(
                            text = Strings.crashNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onCrashNoticeDismiss) {
                            Text(Strings.crashNoticeDismiss)
                        }
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = statusColor),
                shape = MaterialTheme.shapes.extraLargeIncreased,
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when (detection.verdict) {
                                Verdict.SAFE -> if (detection.mode == UsbMode.DISCONNECTED) Icons.Filled.Usb else Icons.Filled.CheckCircle
                                Verdict.SUSPICIOUS, Verdict.WARNING -> Icons.Filled.WarningAmber
                                Verdict.NEEDS_CONFIRM -> Icons.Filled.Security
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        Column {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.headlineSmallEmphasized,
                                color = Color.White,
                            )
                            Text(
                                text = if (detection.mode == UsbMode.DISCONNECTED) {
                                    Strings.statusNotConnectedBody
                                } else {
                                    Strings.modeName(detection.mode)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                            )
                        }
                    }
                    if (detection.mode != UsbMode.DISCONNECTED) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "${Strings.powerLabel}：$powerText",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                        )
                        if (!isCharging && detection.mode == UsbMode.CHARGING_ONLY) {
                            Text(
                                text = Strings.statusCharging,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                            )
                        }
                    }
                    if (pending != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onGoConfirm,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = statusColor,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(Strings.goConfirm)
                        }
                    }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = Strings.currentConnection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (detection.mode == UsbMode.DISCONNECTED) {
                        Text(text = Strings.noConnectionYet, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        DetailRow(Strings.deviceLabel, detection.deviceName.ifBlank { Strings.unknown }, MaterialTheme.colorScheme.onSurface)
                        DetailRow(Strings.modeLabel, Strings.modeName(detection.mode), MaterialTheme.colorScheme.onSurface)
                        if (detection.vendorName.isNotBlank()) {
                            DetailRow(Strings.vendorLabel, detection.vendorName, MaterialTheme.colorScheme.onSurface)
                        }
                        for ((k, v) in detection.detailLines) {
                            DetailRow(k, v, MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth(), onClick = onGoRecords) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(imageVector = Icons.Filled.History, contentDescription = null)
                    Spacer(modifier = Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = Strings.todayLog,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = Strings.pluggedTimes.format(todayPlugged) + " · " +
                                Strings.deniedTimes.format(todayDenied),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    TextButton(onClick = onGoRecords) { Text(Strings.viewAll) }
                }
            }
        }
        // 外置存储卡：接 U 盘点了允许后才出现，只扫那台外置存储。
        val scan = storageScan
        if (scan != null) {
            item {
                StorageCard(scan = scan)
            }
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

// ---------------------------------------------------------------- 外置存储卡
// 设计卡 v0.1.0：容量、文件系统、文件列表预览。只扫接上的外置存储。

@Composable
fun StorageCard(scan: SentryState.StorageScanState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = Strings.storageTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = Strings.storageOnlyExternal,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            when (scan) {
                SentryState.StorageScanState.Scanning -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(text = Strings.storageScanning, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is SentryState.StorageScanState.Unavailable -> {
                    Text(text = scan.reason, style = MaterialTheme.typography.bodyMedium)
                }
                is SentryState.StorageScanState.Done -> {
                    val r = scan.result
                    DetailRow(
                        Strings.storageCapacity,
                        "${com.tuxunsentry.android.logic.StorageScanner.formatSize(r.totalBytes - r.freeBytes)} / ${com.tuxunsentry.android.logic.StorageScanner.formatSize(r.totalBytes)}",
                        MaterialTheme.colorScheme.onSurface,
                    )
                    DetailRow(Strings.storageFileSystem, r.fileSystem, MaterialTheme.colorScheme.onSurface)
                    DetailRow(Strings.deviceLabel, r.rootPath, MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = Strings.storageFiles,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (r.entries.isEmpty()) {
                        Text(text = Strings.logEmpty, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        for (entry in r.entries) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (entry.isDir) Icons.Filled.Folder else Icons.Filled.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = entry.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!entry.isDir) {
                                    Text(
                                        text = com.tuxunsentry.android.logic.StorageScanner.formatSize(entry.sizeBytes),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                        if (r.truncated) {
                            Text(
                                text = Strings.storageTruncated.format(com.tuxunsentry.android.logic.StorageScanner.MAX_ENTRIES),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 记录页
// 设计卡第 3 节：按时间倒序，可疑整行标红，点开看全部信息，右上角清空。

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(
    records: List<UsbEventRecord>,
    onClear: () -> Unit,
) {
    var showClear by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<UsbEventRecord?>(null) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = Strings.records,
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
            TextButton(
                onClick = { showClear = true },
                enabled = records.isNotEmpty(),
            ) {
                Icon(imageVector = Icons.Filled.Delete, contentDescription = null)
                Spacer(modifier = Modifier.size(4.dp))
                Text(Strings.clearLog)
            }
        }
        if (records.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = Strings.logEmpty, style = MaterialTheme.typography.titleMedium)
                Text(text = Strings.logEmptyBody, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(records, key = { it.id }) { record ->
                    val suspicious = record.suspicious
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (suspicious) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                        ),
                        onClick = { selected = record },
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = record.deviceName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = resultText(record.result),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when (record.result) {
                                        RecordResult.DENIED, RecordResult.SUSPICIOUS ->
                                            MaterialTheme.colorScheme.error
                                        RecordResult.ALLOWED -> Color(0xFF1B7A3D)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                            Text(
                                text = "${record.modeLabel} · ${formatTime(record.timeMillis)}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }
    if (showClear) {
        AlertDialog(
            onDismissRequest = { showClear = false },
            title = { Text(Strings.clearLogTitle) },
            text = { Text(Strings.clearLogText) },
            confirmButton = {
                TextButton(onClick = { showClear = false; onClear() }) { Text(Strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showClear = false }) { Text(Strings.cancel) }
            },
        )
    }
    val sel = selected
    if (sel != null) {
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(sel.deviceName) },
            text = {
                Column {
                    Text("${Strings.timeLabel}：${formatFullTime(sel.timeMillis)}")
                    Text("${Strings.modeLabel}：${sel.modeLabel}")
                    Text("${Strings.resultAllowed} / ${Strings.resultDenied}：${resultText(sel.result)}")
                    if (sel.detailLines.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(Strings.detailTitle, fontWeight = FontWeight.Bold)
                        for ((k, v) in sel.detailLines) {
                            Text("$k：$v")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selected = null }) { Text(Strings.close) }
            },
        )
    }
}

private fun resultText(result: RecordResult): String = when (result) {
    RecordResult.ALLOWED -> Strings.resultAllowed
    RecordResult.DENIED -> Strings.resultDenied
    RecordResult.SUSPICIOUS -> Strings.resultSuspicious
    RecordResult.PLUGGED -> Strings.resultPlugged
    RecordResult.UNPLUGGED -> Strings.resultUnplugged
}

// ---------------------------------------------------------------- 设置页
// 设计卡第 4 节：检测开关、权限三项（未开点一下跳系统页）、关于（明写限制）。

@Composable
fun SettingsScreen(
    settings: com.tuxunsentry.android.logic.SentrySettings,
    onSettingsChange: (com.tuxunsentry.android.logic.SentrySettings) -> Unit,
    overlayOn: Boolean,
    a11yOn: Boolean,
    notifyOn: Boolean,
    usbOn: Boolean,
    storageOn: Boolean,
    switchLog: String,
    crashLog: String? = null,
    onCopyCrashLog: () -> Unit = {},
    batteryOn: Boolean = false,
    onOpenBatterySettings: () -> Unit = {},
    shizukuLabel: String = "",
    shizukuActionEnabled: Boolean = false,
    onShizukuAction: () -> Unit = {},
    onGoAbout: () -> Unit = {},
    onOpenOverlaySettings: () -> Unit,
    onOpenA11ySettings: () -> Unit,
    onOpenNotifySettings: () -> Unit,
    onOpenUsbSettings: () -> Unit,
    onOpenStorageSettings: () -> Unit,
) {
    var showCrash by remember { mutableStateOf(false) }
    var crashCopied by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }
        item {
            Text(
                text = Strings.detectSection,
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingSwitch(
                        title = Strings.setAutoAllowCharging,
                        desc = Strings.setAutoAllowChargingDesc,
                        checked = settings.autoAllowCharging,
                        onChange = { onSettingsChange(settings.copy(autoAllowCharging = it)) },
                    )
                    SettingSwitch(
                        title = Strings.setRememberAllowed,
                        desc = Strings.setRememberAllowedDesc,
                        checked = settings.rememberAllowedDevices,
                        onChange = { onSettingsChange(settings.copy(rememberAllowedDevices = it)) },
                    )
                    SettingSwitch(
                        title = Strings.setPublicReminder,
                        desc = Strings.setPublicReminderDesc,
                        checked = settings.publicChargingReminder,
                        onChange = { onSettingsChange(settings.copy(publicChargingReminder = it)) },
                    )
                    SettingSwitch(
                        title = Strings.setAutoSwitchLock,
                        desc = Strings.setAutoSwitchLockDesc,
                        checked = settings.autoSwitchOnLock,
                        onChange = { onSettingsChange(settings.copy(autoSwitchOnLock = it)) },
                    )
                }
            }
        }
        item {
            Text(
                text = Strings.permissionSection,
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    PermissionRow(
                        title = Strings.permOverlay,
                        desc = Strings.permOverlayDesc,
                        on = overlayOn,
                        onClick = onOpenOverlaySettings,
                    )
                    PermissionRow(
                        title = Strings.permA11y,
                        desc = Strings.permA11yDesc,
                        on = a11yOn,
                        onClick = onOpenA11ySettings,
                    )
                    PermissionRow(
                        title = Strings.permNotify,
                        desc = Strings.permNotifyDesc,
                        on = notifyOn,
                        onClick = onOpenNotifySettings,
                    )
                    PermissionRow(
                        title = Strings.permUsb,
                        desc = Strings.permUsbDesc,
                        on = usbOn,
                        onClick = onOpenUsbSettings,
                    )
                    PermissionRow(
                        title = Strings.permStorage,
                        desc = Strings.permStorageDesc,
                        on = storageOn,
                        onClick = onOpenStorageSettings,
                    )
                    PermissionRow(
                        title = Strings.permBattery,
                        desc = Strings.permBatteryDesc,
                        on = batteryOn,
                        onClick = onOpenBatterySettings,
                    )
                    // Shizuku（可选）：没装显示「未安装」且点不了，
                    // 没运行点一下打开 Shizuku，没授权点一下去授权，
                    // 已就绪显示状态不点。
                    ListItem(
                        headlineContent = { Text(Strings.shizukuTitle) },
                        supportingContent = { Text(Strings.shizukuDesc) },
                        trailingContent = {
                            TextButton(
                                onClick = onShizukuAction,
                                enabled = shizukuActionEnabled,
                            ) {
                                Text(shizukuLabel)
                            }
                        },
                    )
                }
            }
        }
        item {
            Text(
                text = Strings.aboutSection,
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                AboutRow(
                    icon = Icons.Filled.Info,
                    title = Strings.aboutGoTo,
                    subtitle = Strings.aboutGoToDesc,
                    onClick = onGoAbout,
                )
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Filled.Info, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "${Strings.versionLabel} ${com.tuxunsentry.android.BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = Strings.aboutHonest, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = Strings.openSource, style = MaterialTheme.typography.bodyMedium)
                    // 上次崩溃记录：能看全文、一键复制。
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = Strings.crashTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { showCrash = true; crashCopied = false },
                            enabled = crashLog != null,
                        ) {
                            Text(if (crashLog != null) Strings.crashView else Strings.crashNone)
                        }
                    }
                    if (switchLog.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = switchLog,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
    // 崩溃记录弹窗：全文可滚，一键复制。
    if (showCrash && crashLog != null) {
        AlertDialog(
            onDismissRequest = { showCrash = false },
            title = { Text(Strings.crashTitle) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(text = crashLog, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { onCopyCrashLog(); crashCopied = true }) {
                    Text(if (crashCopied) Strings.crashCopied else Strings.crashCopy)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCrash = false }) { Text(Strings.close) }
            },
        )
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    desc: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(desc) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange) },
    )
}

@Composable
private fun PermissionRow(
    title: String,
    desc: String,
    on: Boolean,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(desc) },
        trailingContent = {
            TextButton(onClick = onClick) {
                Text(if (on) Strings.permOn else Strings.tapToOpenSettings)
            }
        },
    )
}

// ---------------------------------------------------------------- 关于页
// 设计卡补充（v0.1.2，他 2026-12-05 亲定，照 InstallerX 关于页的样子、
// 稍作变化不照抄）：大标题「关于」＋一张大圆角卡（图标＋App 名＋版本号）
// ＋分组列表卡，每行左图标＋标题＋副标题＋右箭头。分组是「关于」
// （查看原始码／开放原始码许可／取得更新）和「侦错」（储存日志开关＋
// 汇出日志）。日志区和设置页「上次崩溃记录」共用同一份日志功能
// （crash-logs/last-crash.txt + switch_log.txt），不是两套。

@Composable
fun AboutScreen(
    storeLogs: Boolean,
    onStoreLogsChange: (Boolean) -> Unit,
    onExportLogs: () -> Unit,
    onOpenSource: () -> Unit,
    onOpenUpdates: () -> Unit,
) {
    var showLicense by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }
        item {
            Text(
                text = Strings.aboutTitle,
                style = MaterialTheme.typography.headlineMediumEmphasized,
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLargeIncreased,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer,
                                RoundedCornerShape(16.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    Spacer(modifier = Modifier.size(16.dp))
                    Column {
                        Text(
                            text = Strings.aboutAppName,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                        )
                        Text(
                            text = "${Strings.versionLabel} ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item {
            Text(
                text = Strings.aboutSection,
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    AboutRow(
                        icon = Icons.Filled.Code,
                        title = Strings.aboutSourceTitle,
                        subtitle = Strings.aboutSourceDesc,
                        onClick = onOpenSource,
                    )
                    AboutRow(
                        icon = Icons.Filled.Description,
                        title = Strings.aboutLicenseTitle,
                        subtitle = Strings.aboutLicenseDesc,
                        onClick = { showLicense = true },
                    )
                    AboutRow(
                        icon = Icons.Filled.Update,
                        title = Strings.aboutUpdatesTitle,
                        subtitle = Strings.aboutUpdatesDesc,
                        onClick = onOpenUpdates,
                    )
                }
            }
        }
        item {
            Text(
                text = Strings.debugSection,
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingSwitch(
                        title = Strings.storeLogsTitle,
                        desc = Strings.storeLogsDesc,
                        checked = storeLogs,
                        onChange = onStoreLogsChange,
                    )
                    ListItem(
                        headlineContent = { Text(Strings.exportLogsTitle) },
                        supportingContent = { Text(Strings.exportLogsDesc) },
                        trailingContent = {
                            TextButton(onClick = onExportLogs) {
                                Text(Strings.exportLogsButton)
                            }
                        },
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
    if (showLicense) {
        AlertDialog(
            onDismissRequest = { showLicense = false },
            title = { Text(Strings.aboutLicenseTitle) },
            text = { Text(Strings.aboutLicenseText) },
            confirmButton = {
                TextButton(onClick = { showLicense = false }) { Text(Strings.close) }
            },
        )
    }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = { Icon(imageVector = icon, contentDescription = null) },
        trailingContent = {
            Icon(imageVector = Icons.Filled.ChevronRight, contentDescription = null)
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
