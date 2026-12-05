package com.tuxunsentry.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tuxunsentry.android.logic.CrashHandler
import com.tuxunsentry.android.logic.Strings
import com.tuxunsentry.android.logic.UsbClassifier
import com.tuxunsentry.android.model.RecordResult
import com.tuxunsentry.android.service.OverlayManager
import com.tuxunsentry.android.service.SentryAccessibilityService
import com.tuxunsentry.android.service.SentryState
import com.tuxunsentry.android.service.UsbMonitorService
import com.tuxunsentry.android.ui.ConfirmCard
import com.tuxunsentry.android.ui.HomeScreen
import com.tuxunsentry.android.ui.RecordsScreen
import com.tuxunsentry.android.ui.SettingsScreen
import com.tuxunsentry.android.ui.TuxunSentryTheme
import java.util.Calendar

class MainActivity : ComponentActivity() {

    private val notifyPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* 用户拒绝也不影响主流程：可疑设备改走悬浮窗 */ }

    private var pendingCrashNotice = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 上次启动崩过：崩溃信息再复制一次，主页顶部给提示。
        pendingCrashNotice = CrashHandler.checkUnseenAndRecopy(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notifyPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        try {
            startForegroundService(Intent(this, UsbMonitorService::class.java))
        } catch (_: Exception) {
        }
        setContent {
            TuxunSentryTheme {
                var crashNotice by remember { mutableStateOf(pendingCrashNotice) }
                var showOnboarding by remember {
                    mutableStateOf(!SentryState.settingsStore.isOnboardingDone())
                }
                if (showOnboarding) {
                    OnboardingGate(
                        onEnter = {
                            SentryState.settingsStore.setOnboardingDone()
                            showOnboarding = false
                        },
                        onRequestNotifyPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifyPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )
                } else {
                    SentryApp(
                        crashNotice = crashNotice,
                        onCrashNoticeDismiss = {
                            crashNotice = false
                            CrashHandler.markCrashSeen(this)
                        },
                        onOpenOverlaySettings = {
                            startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName"),
                                ),
                            )
                        },
                        onOpenA11ySettings = {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                        onOpenNotifySettings = {
                            startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                                },
                            )
                        },
                        onOpenUsbSettings = {
                            com.tuxunsentry.android.service.SwitchBack.openUsbSettings(this)
                        },
                        onOpenStorageSettings = {
                            openAllFilesAccessSettings()
                        },
                        onOpenBatterySettings = {
                            openBatteryOptimizationSettings(this)
                        },
                    )
                }
            }
        }
    }

    private fun openAllFilesAccessSettings() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:$packageName"),
                    ),
                )
            } else {
                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

}

private fun isIgnoringBatteryOptimizations(context: android.content.Context): Boolean {
    val pm = context.getSystemService(android.content.Context.POWER_SERVICE)
        as android.os.PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun openBatteryOptimizationSettings(context: android.content.Context) {
    try {
        context.startActivity(
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"),
            ),
        )
    } catch (_: Exception) {
        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}

/** 首启权限页：一次要齐六项，逐项写清用途，没开的逐项带去开。 */
@Composable
private fun OnboardingGate(
    onEnter: () -> Unit,
    onRequestNotifyPermission: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as ComponentActivity
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    @Suppress("UNUSED_VARIABLE")
    val tick = resumeTick
    val notifyOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    val items = listOf(
        com.tuxunsentry.android.ui.OnboardingItem(
            title = Strings.permOverlay,
            desc = Strings.permOverlayDesc,
            isOn = OverlayManager.canDrawOverlays(context),
            onOpen = {
                activity.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    ),
                )
            },
        ),
        com.tuxunsentry.android.ui.OnboardingItem(
            title = Strings.permA11y,
            desc = Strings.permA11yDesc,
            isOn = SentryAccessibilityService.isEnabled(context),
            onOpen = {
                activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            },
        ),
        com.tuxunsentry.android.ui.OnboardingItem(
            title = Strings.permNotify,
            desc = Strings.permNotifyDesc,
            isOn = notifyOn,
            onOpen = onRequestNotifyPermission,
        ),
        com.tuxunsentry.android.ui.OnboardingItem(
            title = Strings.permUsb,
            desc = Strings.permUsbDesc,
            // USB 没有一次性的系统开关：看守服务在跑就算就绪，
            // 真正的按设备授权发生在插上 OTG 设备时。
            isOn = true,
            onOpen = {
                com.tuxunsentry.android.service.SwitchBack.openUsbSettings(context)
            },
        ),
        com.tuxunsentry.android.ui.OnboardingItem(
            title = Strings.permStorage,
            desc = Strings.permStorageDesc,
            isOn = android.os.Environment.isExternalStorageManager(),
            onOpen = {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        activity.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    } else {
                        activity.startActivity(
                            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
                        )
                    }
                } catch (_: Exception) {
                    activity.startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            },
        ),
        com.tuxunsentry.android.ui.OnboardingItem(
            title = Strings.permBattery,
            desc = Strings.permBatteryDesc,
            isOn = isIgnoringBatteryOptimizations(context),
            onOpen = { openBatteryOptimizationSettings(context) },
        ),
    )
    com.tuxunsentry.android.ui.OnboardingScreen(
        items = items,
        onEnter = onEnter,
        // 全部去开启：打开第一个没开的权限，回来自动开下一个没开的。
        onOpenAll = { items.firstOrNull { !it.isOn }?.onOpen?.invoke() },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SentryApp(
    crashNotice: Boolean,
    onCrashNoticeDismiss: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenA11ySettings: () -> Unit,
    onOpenNotifySettings: () -> Unit,
    onOpenUsbSettings: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val detection by SentryState.detection.collectAsState()
    val power by SentryState.power.collectAsState()
    val pending by SentryState.pending.collectAsState()
    val switchingBack by SentryState.switchingBack.collectAsState()
    val storageScan by SentryState.storageScan.collectAsState()
    val recordsVersion by SentryState.recordsVersion.collectAsState()
    // 从系统设置页回来（开完权限）要刷新权限状态：监听 ON_RESUME  bump 一下。
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val records = remember(recordsVersion, resumeTick) { SentryState.records() }
    var settings by remember {
        mutableStateOf(SentryState.settingsStore.load())
    }
    val context = androidx.compose.ui.platform.LocalContext.current

    // 今日统计：今天插了几次、拒绝几次。
    val todayStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todayRecords = records.filter { it.timeMillis >= todayStart }
    val todayPlugged = todayRecords.count { it.result == RecordResult.PLUGGED }
    val todayDenied = todayRecords.count { it.result == RecordResult.DENIED }

    // App 在前台、又没有悬浮窗权限时，用 App 内弹窗代替悬浮窗。
    val showInAppConfirm = pending != null && !OverlayManager.canDrawOverlays(context)

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(Strings.tr("USB哨兵", "USB Sentry")) })
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text(Strings.home) },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.History, contentDescription = null) },
                    label = { Text(Strings.records) },
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text(Strings.settings) },
                )
            }
        },
    ) { padding ->
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.padding(padding),
        ) {
            when (tab) {
                0 -> HomeScreen(
                    detection = detection,
                    powerText = UsbClassifier.formatPower(
                        power.currentMicroAmps,
                        power.voltageMilliVolts,
                    ),
                    isCharging = power.isCharging,
                    todayPlugged = todayPlugged,
                    todayDenied = todayDenied,
                    pending = pending,
                    storageScan = storageScan,
                    crashNotice = crashNotice,
                    onCrashNoticeDismiss = onCrashNoticeDismiss,
                    onGoRecords = { tab = 1 },
                    onGoConfirm = {
                        // 点「去确认」：没悬浮窗权限就弹 App 内弹窗
                        // （showInAppConfirm 已由 pending 驱动），
                        // 有权限就确保悬浮窗在最前。
                        pending?.let {
                            if (OverlayManager.canDrawOverlays(context)) {
                                OverlayManager.show(context, it.detection)
                            }
                        }
                    },
                )
                1 -> RecordsScreen(
                    records = records,
                    onClear = { SentryState.clearRecords() },
                )
                2 -> SettingsScreen(
                    settings = settings,
                    onSettingsChange = {
                        settings = it
                        SentryState.settingsStore.save(it)
                    },
                    overlayOn = OverlayManager.canDrawOverlays(context),
                    a11yOn = SentryAccessibilityService.isEnabled(context),
                    notifyOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                    } else {
                        true
                    },
                    usbOn = true,
                    storageOn = android.os.Environment.isExternalStorageManager(),
                    switchLog = readSwitchLog(context),
                    crashLog = remember { CrashHandler.readLastCrash(context) },
                    onCopyCrashLog = { CrashHandler.copyLastCrashToClipboard(context) },
                    batteryOn = isIgnoringBatteryOptimizations(context),
                    onOpenBatterySettings = { openBatteryOptimizationSettings(context) },
                    onOpenOverlaySettings = onOpenOverlaySettings,
                    onOpenA11ySettings = onOpenA11ySettings,
                    onOpenNotifySettings = onOpenNotifySettings,
                    onOpenUsbSettings = onOpenUsbSettings,
                    onOpenStorageSettings = onOpenStorageSettings,
                )
            }
        }
    }

    if (showInAppConfirm) {
        val p = pending!!
        AlertDialog(
            onDismissRequest = { /* 必须点允许或拒绝，不能划掉 */ },
            confirmButton = {},
            text = {
                ConfirmCard(
                    detection = p.detection,
                    isOtg = p.isOtg,
                    otgKindLabel = p.otgKindLabel,
                    busy = switchingBack,
                    onAllow = { SentryState.allowPending(context) },
                    onDeny = { SentryState.denyPending(context) },
                )
            },
        )
    }
}

private fun readSwitchLog(context: android.content.Context): String {
    return try {
        val file = java.io.File(context.filesDir, "switch_log.txt")
        if (!file.exists()) return ""
        file.readLines().takeLast(3).joinToString("\n")
    } catch (_: Exception) {
        ""
    }
}
