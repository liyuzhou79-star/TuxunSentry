package com.tuxunsentry.android

// v0.1.3 全量重做：旧 TopAppBar + 直角贴底 NavigationBar 全部删掉，
// 换成底部悬浮胶囊导航栏（主页／记录／设定三项，选中项淡紫胶囊底）。
// 主题设置状态提到 setContent 顶层，改一个开关整 App 即时换肤。

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tuxunsentry.android.logic.CrashHandler
import com.tuxunsentry.android.logic.SentrySettings
import com.tuxunsentry.android.logic.Strings
import com.tuxunsentry.android.logic.SwitchLog
import com.tuxunsentry.android.logic.UsbClassifier
import com.tuxunsentry.android.logic.VibrationHelper
import com.tuxunsentry.android.model.RecordResult
import com.tuxunsentry.android.service.OverlayManager
import com.tuxunsentry.android.service.SentryAccessibilityService
import com.tuxunsentry.android.service.SentryState
import com.tuxunsentry.android.service.ShizukuHelper
import com.tuxunsentry.android.service.UsbMonitorService
import com.tuxunsentry.android.ui.AboutScreen
import com.tuxunsentry.android.ui.ConfirmCard
import com.tuxunsentry.android.ui.HomeScreen
import com.tuxunsentry.android.ui.RecordsScreen
import com.tuxunsentry.android.ui.SettingsScreen
import com.tuxunsentry.android.ui.ThemeSettingsScreen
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
        // （崩溃处理器本身由 SentryApplication.onCreate 最先装。）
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
            // 主题设置状态放最顶层：改一个开关，整 App 即时换肤。
            var settings by remember {
                mutableStateOf(SentryState.settingsStore.load())
            }
            val updateSettings: (SentrySettings) -> Unit = {
                settings = it
                SentryState.settingsStore.save(it)
            }
            TuxunSentryTheme(settings = settings) {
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
                        settings = settings,
                        onSettingsChange = updateSettings,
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
    ) + listOfNotNull(
        // Shizuku（可选）：没装就不出现这一项，绝不拿它卡人。
        // 装了才显示：没运行点一下打开 Shizuku，没授权点一下去授权。
        run {
            val status = ShizukuHelper.status(context)
            if (status == ShizukuHelper.Status.NOT_INSTALLED) {
                null
            } else {
                com.tuxunsentry.android.ui.OnboardingItem(
                    title = Strings.shizukuTitle,
                    desc = Strings.shizukuDesc,
                    isOn = status == ShizukuHelper.Status.READY,
                    onOpen = {
                        when (status) {
                            ShizukuHelper.Status.NOT_RUNNING ->
                                ShizukuHelper.openShizukuApp(context)
                            ShizukuHelper.Status.NO_PERMISSION ->
                                ShizukuHelper.requestPermission()
                            else -> {}
                        }
                    },
                )
            }
        },
    )
    com.tuxunsentry.android.ui.OnboardingScreen(
        items = items,
        onEnter = onEnter,
        // 全部去开启：打开第一个没开的权限，回来自动开下一个没开的。
        onOpenAll = { items.firstOrNull { !it.isOn }?.onOpen?.invoke() },
    )
}

@Composable
private fun SentryApp(
    settings: SentrySettings,
    onSettingsChange: (SentrySettings) -> Unit,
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
    var showAbout by remember { mutableStateOf(false) }
    var showTheme by remember { mutableStateOf(false) }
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
    // App 内确认窗弹出也短震一次（和悬浮窗同一条线）。
    LaunchedEffect(showInAppConfirm) {
        if (showInAppConfirm) VibrationHelper.vibrateOnce(context)
    }

    // Shizuku 状态：从系统设置页回来（ON_RESUME）要刷新。
    val shizukuStatus = remember(resumeTick) { ShizukuHelper.status(context) }
    val shizukuLabel = when (shizukuStatus) {
        ShizukuHelper.Status.NOT_INSTALLED -> Strings.shizukuNotInstalled
        ShizukuHelper.Status.NOT_RUNNING -> Strings.shizukuNotRunning
        ShizukuHelper.Status.NO_PERMISSION -> Strings.shizukuNoPermission
        ShizukuHelper.Status.READY -> {
            val mode = ShizukuHelper.modeLabel(context)
            if (mode.isNotBlank()) "${Strings.shizukuReady} · $mode" else Strings.shizukuReady
        }
    }
    val shizukuActionEnabled = shizukuStatus == ShizukuHelper.Status.NOT_RUNNING ||
        shizukuStatus == ShizukuHelper.Status.NO_PERMISSION

    // 装置资讯：用手机自己的真实数据。
    val deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}"
    val systemText = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    val authorizerText = if (shizukuStatus == ShizukuHelper.Status.NOT_INSTALLED) {
        Strings.noAuthorizer
    } else {
        shizukuLabel
    }

    val showNav = !showAbout && !showTheme
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            showAbout -> AboutScreen(
                storeLogs = settings.storeLogs,
                onStoreLogsChange = {
                    onSettingsChange(settings.copy(storeLogs = it))
                },
                onExportLogs = {
                    if (exportLogsToClipboard(context)) {
                        Toast.makeText(
                            context,
                            Strings.exportLogsDone,
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            Strings.exportLogsEmpty,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onOpenSource = {
                    openUrl(context, "https://github.com/liyuzhou79-star/TuxunSentry")
                },
                onOpenUpdates = {
                    openUrl(
                        context,
                        "https://github.com/liyuzhou79-star/TuxunSentry/releases",
                    )
                },
                onBack = { showAbout = false },
            )
            showTheme -> ThemeSettingsScreen(
                settings = settings,
                onSettingsChange = onSettingsChange,
                onBack = { showTheme = false },
            )
            tab == 0 -> HomeScreen(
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
                deviceModel = deviceModel,
                systemText = systemText,
                authorizerText = authorizerText,
                settings = settings,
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
            tab == 1 -> RecordsScreen(
                records = records,
                onClear = { SentryState.clearRecords() },
            )
            tab == 2 -> SettingsScreen(
                settings = settings,
                onSettingsChange = onSettingsChange,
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
                shizukuLabel = shizukuLabel,
                shizukuActionEnabled = shizukuActionEnabled,
                onShizukuAction = {
                    when (shizukuStatus) {
                        ShizukuHelper.Status.NOT_RUNNING ->
                            ShizukuHelper.openShizukuApp(context)
                        ShizukuHelper.Status.NO_PERMISSION ->
                            ShizukuHelper.requestPermission()
                        else -> {}
                    }
                },
                onGoAbout = { showAbout = true },
                onGoTheme = { showTheme = true },
                onOpenOverlaySettings = onOpenOverlaySettings,
                onOpenA11ySettings = onOpenA11ySettings,
                onOpenNotifySettings = onOpenNotifySettings,
                onOpenUsbSettings = onOpenUsbSettings,
                onOpenStorageSettings = onOpenStorageSettings,
            )
        }
        // 底部导航：悬浮胶囊栏（默认）或整宽贴底旧式栏（开关关掉时）。
        if (showNav) {
            if (settings.floatingNav) {
                FloatingNavBar(
                    tab = tab,
                    blur = settings.blur,
                    onTab = { tab = it },
                )
            } else {
                Box(
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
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
                }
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

/** 底部悬浮胶囊导航栏：白底圆角 36dp，离边 16dp，选中项淡紫胶囊底。 */
@Composable
private fun FloatingNavBar(
    tab: Int,
    blur: Boolean,
    onTab: (Int) -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                .height(72.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (blur) {
                    // 模糊开：半透明底，透出一点下面的内容；关：实色。
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            ),
            shape = RoundedCornerShape(36.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FloatingNavItem(
                    selected = tab == 0,
                    icon = Icons.Filled.Home,
                    label = Strings.home,
                    onClick = { onTab(0) },
                )
                FloatingNavItem(
                    selected = tab == 1,
                    icon = Icons.Filled.History,
                    label = Strings.records,
                    onClick = { onTab(1) },
                )
                FloatingNavItem(
                    selected = tab == 2,
                    icon = Icons.Filled.Settings,
                    label = Strings.settings,
                    onClick = { onTab(2) },
                )
            }
        }
    }
}

@Composable
private fun FloatingNavItem(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val pillColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
        else Color.Transparent,
        label = "navPill",
    )
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(pillColor, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
        )
    }
}

private fun readSwitchLog(context: android.content.Context): String {
    return try {
        SwitchLog.readAll(context).lines().takeLast(3).joinToString("\n")
    } catch (_: Exception) {
        ""
    }
}

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }
}

/** 汇出日志：崩溃记录 + 切换日志拼在一起复制到剪贴板。没有就返回 false。 */
private fun exportLogsToClipboard(context: android.content.Context): Boolean {
    val crash = CrashHandler.readLastCrash(context).orEmpty()
    val switch = SwitchLog.readAll(context)
    val combined = buildString {
        if (crash.isNotBlank()) {
            append("=== ").append(Strings.crashTitle).append(" ===\n")
            append(crash).append("\n\n")
        }
        if (switch.isNotBlank()) {
            append("=== ").append(Strings.tr("切换日志", "Switch log")).append(" ===\n")
            append(switch)
        }
    }.trim()
    if (combined.isBlank()) return false
    return CrashHandler.copyToClipboard(context, combined)
}
