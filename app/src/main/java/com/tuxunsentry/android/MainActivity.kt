package com.tuxunsentry.android

// 底部导航是悬浮胶囊导航栏（主页／记录／设定三项，M3E ButtonGroup 单选）。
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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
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
import com.tuxunsentry.android.ui.HapticKind
import com.tuxunsentry.android.ui.HomeScreen
import com.tuxunsentry.android.ui.RecordsScreen
import com.tuxunsentry.android.ui.SettingsScreen
import com.tuxunsentry.android.ui.ThemeSettingsScreen
import com.tuxunsentry.android.ui.TuxunSentryTheme
import com.tuxunsentry.android.ui.rememberHaptics
import com.tuxunsentry.android.ui.resolveDark
import java.util.Calendar

class MainActivity : ComponentActivity() {

    private val notifyPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* 用户拒绝也不影响主流程：可疑设备改走悬浮窗 */ }

    private var pendingCrashNotice = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 全面屏：内容画到状态栏/导航栏后面，底色由下面的 Surface 画，
        // 各页自己吃 statusBarsPadding，胶囊栏吃 navigationBarsPadding。
        enableEdgeToEdge()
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
                // 底色必须画出来：窗口背景是透明的，不画 Surface 的话
                // 页面底就是透出来的黑，浅色档下标题会直接看不见（v0.1.4 截图）。
                val dark = resolveDark(settings, isSystemInDarkTheme())
                val view = LocalView.current
                SideEffect {
                    // 状态栏/导航栏图标随主题反色：浅色档用深图标，深色档用浅图标。
                    (view.context as? android.app.Activity)?.window?.let { window ->
                        WindowCompat.getInsetsController(window, view).apply {
                            isAppearanceLightStatusBars = !dark
                            isAppearanceLightNavigationBars = !dark
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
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
    val notifyOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    // 从系统设置页回来（ON_RESUME）要刷新权限状态：items 按 resumeTick
    // 重算，否则开了权限回来卡片还显示「未开启」。
    val items = remember(resumeTick) {
    listOf(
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
    }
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

    // 关于／主题页是页内子页：系统返回先回上一页，不许直接退出 App。
    // （targetSdk 37，预测性返回手势系统默认开，Manifest 也显式开了。）
    val haptics = rememberHaptics()
    BackHandler(enabled = showAbout) {
        haptics(HapticKind.Tap)
        showAbout = false
    }
    BackHandler(enabled = showTheme) {
        haptics(HapticKind.Tap)
        showTheme = false
    }

    // 切回仅充电有了结果：App 内弹一句 Toast（震动＋通知本来就有，
    // 这句是给眼睛看的，只弹一次）。
    val switchBackResult by SentryState.switchBackResult.collectAsState()
    var lastSwitchToast by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(switchBackResult) {
        val r = switchBackResult
        if (r != null && r != lastSwitchToast) {
            lastSwitchToast = r
            Toast.makeText(
                context,
                if (r) Strings.switchBackDone else Strings.switchFailedShort,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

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
    val page = when {
        showAbout -> 3
        showTheme -> 4
        else -> tab
    }
    val motionScheme = MaterialTheme.motionScheme
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                (fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                    slideInVertically(
                        animationSpec = motionScheme.defaultSpatialSpec(),
                    ) { it / 8 }) togetherWith
                    (fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                        slideOutVertically(
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ) { -it / 8 })
            },
            label = "pageSwitch",
        ) {
            when {
            showAbout -> AboutScreen(
                storeLogs = settings.storeLogs,
                onStoreLogsChange = {
                    onSettingsChange(settings.copy(storeLogs = it))
                },
                onExportLogs = {
                    if (exportLogsToClipboard(context)) {
                        VibrationHelper.success(context)
                        Toast.makeText(
                            context,
                            Strings.exportLogsDone,
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        VibrationHelper.error(context)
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
        }
        // 底部导航：唯一底栏就是悬浮胶囊栏。
        if (showNav) {
            FloatingNavBar(
                tab = tab,
                blur = settings.blur,
                onTab = { tab = it },
            )
        }
    }

    // App 内确认窗：直接用 Dialog 放确认卡，不用 AlertDialog 包一层
    //（AlertDialog 的空按钮行会多一段间距）。点外面、返回键都不关，
    // 必须点允许或拒绝；弹出震动还是上面那条 50ms 的线。
    if (showInAppConfirm) {
        val p = pending!!
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
            ),
        ) {
            // App 内确认窗进场：从下往上滑入＋放大＋淡入，跟悬浮窗同一套。
            AnimatedVisibility(
                visible = true,
                enter = slideInVertically(
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    initialOffsetY = { it / 4 },
                ) + scaleIn(
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    initialScale = 0.88f,
                ) + fadeIn(animationSpec = motionScheme.defaultEffectsSpec()),
                exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                    scaleOut(
                        animationSpec = motionScheme.fastSpatialSpec(),
                        targetScale = 0.94f,
                    ),
            ) {
            ConfirmCard(
                detection = p.detection,
                isOtg = p.isOtg,
                otgKindLabel = p.otgKindLabel,
                busy = switchingBack,
                onAllow = { SentryState.allowPending(context) },
                onDeny = { SentryState.denyPending(context) },
            )
            }
        }
    }
}

/** 底部悬浮胶囊导航栏：M3E ButtonGroup 三项单选，装进悬浮胶囊容器。 */
@Composable
private fun FloatingNavBar(
    tab: Int,
    blur: Boolean,
    onTab: (Int) -> Unit,
) {
    val haptics = rememberHaptics()
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                .navigationBarsPadding()
                .height(72.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (blur) {
                    // 模糊开：半透明底，透出一点下面的内容；关：实色。
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            ),
            shape = MaterialTheme.shapes.extraExtraLarge,
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        ) {
            ButtonGroup(
                overflowIndicator = {},
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                toggleableItem(
                    checked = tab == 0,
                    label = Strings.home,
                    onCheckedChange = {
                        if (it) {
                            haptics(HapticKind.Toggle)
                            onTab(0)
                        }
                    },
                    icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                    weight = 1f,
                )
                toggleableItem(
                    checked = tab == 1,
                    label = Strings.records,
                    onCheckedChange = {
                        if (it) {
                            haptics(HapticKind.Toggle)
                            onTab(1)
                        }
                    },
                    icon = { Icon(Icons.Outlined.History, contentDescription = null) },
                    weight = 1f,
                )
                toggleableItem(
                    checked = tab == 2,
                    label = Strings.settings,
                    onCheckedChange = {
                        if (it) {
                            haptics(HapticKind.Toggle)
                            onTab(2)
                        }
                    },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    weight = 1f,
                )
            }
        }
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
