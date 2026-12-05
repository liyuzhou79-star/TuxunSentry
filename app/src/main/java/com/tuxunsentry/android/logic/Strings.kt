package com.tuxunsentry.android.logic

import java.util.Locale

/**
 * 界面文案：简体中文 + English，跟系统语言。
 * 系统语言是中文（zh*）用中文，其余用英文。
 */
object Strings {
    private val en: Boolean
        get() = !Locale.getDefault().language.startsWith("zh")

    fun tr(zh: String, enText: String): String = if (en) enText else zh

    // 主页
    val home get() = tr("首页", "Home")
    val homeTitle get() = tr("主页", "Home")
    val settingsTitle get() = tr("设定", "Settings")
    val deviceInfoSection get() = tr("装置资讯", "Device info")
    val statPlugged get() = tr("今天插线", "Plugged in today")
    val statDenied get() = tr("今天拒绝", "Refused today")
    val systemLabel get() = tr("系统", "System")
    val peerDeviceLabel get() = tr("对方设备", "Connected device")
    val authorizerLabel get() = tr("正在使用的授权者", "Active authorizer")
    val currentModeLabel get() = tr("当前 USB 模式", "Current USB mode")
    val noAuthorizer get() = tr("无", "None")
    val records get() = tr("记录", "Log")
    val settings get() = tr("设置", "Settings")
    val statusNotConnected get() = tr("未连接", "Not connected")
    val statusNotConnectedBody get() = tr("插线后自动检测", "Plug in a cable to start checking")
    val statusCharging get() = tr("仅充电 · 安全", "Charging only · Safe")
    val statusData get() = tr("正在传数据", "Transferring data")
    val statusSuspicious get() = tr("可疑设备", "Suspicious device")
    val statusWarning get() = tr("陌生设备", "Unknown device")
    val goConfirm get() = tr("去确认", "Review")
    val powerLabel get() = tr("充电功率", "Charging power")
    val currentConnection get() = tr("本次连接", "This connection")
    val noConnectionYet get() = tr("还没插线", "Nothing plugged in")
    val todayLog get() = tr("今日记录", "Today")
    val pluggedTimes get() = tr("插线 %1\$d 次", "Plugged in %1\$d times")
    val deniedTimes get() = tr("拒绝 %1\$d 次", "Refused %1\$d times")
    val viewAll get() = tr("查看全部", "View all")
    val deviceLabel get() = tr("设备", "Device")
    val modeLabel get() = tr("模式", "Mode")
    val vendorLabel get() = tr("厂商", "Vendor")
    val typeLabel get() = tr("类型", "Type")
    val timeLabel get() = tr("时间", "Time")
    val unknown get() = tr("未知", "Unknown")

    // 模式名
    fun modeName(mode: com.tuxunsentry.android.model.UsbMode): String = when (mode) {
        com.tuxunsentry.android.model.UsbMode.DISCONNECTED -> tr("未连接", "Not connected")
        com.tuxunsentry.android.model.UsbMode.CHARGING_ONLY -> tr("仅充电", "Charging only")
        com.tuxunsentry.android.model.UsbMode.FILE_TRANSFER -> tr("传文件", "File transfer")
        com.tuxunsentry.android.model.UsbMode.PHOTO_TRANSFER -> tr("传照片", "Photo transfer")
        com.tuxunsentry.android.model.UsbMode.ADB_DEBUG -> tr("ADB 调试", "ADB debugging")
        com.tuxunsentry.android.model.UsbMode.NETWORK_SHARE -> tr("网络共享", "Network sharing")
        com.tuxunsentry.android.model.UsbMode.ACCESSORY -> tr("配件模式", "Accessory mode")
        com.tuxunsentry.android.model.UsbMode.AUDIO -> tr("音频", "Audio")
        com.tuxunsentry.android.model.UsbMode.MIDI -> tr("MIDI", "MIDI")
        com.tuxunsentry.android.model.UsbMode.MIXED -> tr("多种数据功能", "Multiple data functions")
    }

    fun reasonText(reason: com.tuxunsentry.android.model.SuspicionReason): String = when (reason) {
        com.tuxunsentry.android.model.SuspicionReason.CHARGER_WANTS_DATA ->
            tr("刚插线就要求传数据，没经过你的操作", "Asked for data transfer right after plug-in, without you doing anything")
        com.tuxunsentry.android.model.SuspicionReason.HID_KEYBOARD ->
            tr("对方模拟成键盘，可能往手机里输指令", "Pretending to be a keyboard — it could type commands into your phone")
        com.tuxunsentry.android.model.SuspicionReason.HID_MOUSE ->
            tr("对方模拟成鼠标", "Pretending to be a mouse")
        com.tuxunsentry.android.model.SuspicionReason.FAKE_NETWORK ->
            tr("对方模拟成网卡，可能劫持流量", "Pretending to be a network card — it could hijack traffic")
        com.tuxunsentry.android.model.SuspicionReason.UNKNOWN_DEVICE ->
            tr("读不到正常的厂商 / 产品信息", "No readable vendor or product info")
        com.tuxunsentry.android.model.SuspicionReason.LOCKED_DATA_REQUEST ->
            tr("锁屏状态下要求传数据", "Asked for data transfer while the screen was locked")
        com.tuxunsentry.android.model.SuspicionReason.FIRST_TIME_HID ->
            tr("第一次接这个键盘 / 鼠标，确认是你自己插的再允许", "First time this keyboard or mouse was plugged in — allow only if you plugged it in yourself")
    }

    fun otgKindName(kind: com.tuxunsentry.android.model.OtgKind): String = when (kind) {
        com.tuxunsentry.android.model.OtgKind.STORAGE -> tr("U 盘 / 存储设备", "Flash drive / storage")
        com.tuxunsentry.android.model.OtgKind.KEYBOARD -> tr("键盘", "Keyboard")
        com.tuxunsentry.android.model.OtgKind.MOUSE -> tr("鼠标", "Mouse")
        com.tuxunsentry.android.model.OtgKind.HID_OTHER -> tr("键鼠类设备", "HID device")
        com.tuxunsentry.android.model.OtgKind.NETWORK -> tr("网卡", "Network adapter")
        com.tuxunsentry.android.model.OtgKind.SERIAL -> tr("串口设备", "Serial device")
        com.tuxunsentry.android.model.OtgKind.AUDIO -> tr("音频设备", "Audio device")
        com.tuxunsentry.android.model.OtgKind.VIDEO -> tr("摄像头", "Camera")
        com.tuxunsentry.android.model.OtgKind.PRINTER -> tr("打印机", "Printer")
        com.tuxunsentry.android.model.OtgKind.HUB -> tr("USB 集线器", "USB hub")
        com.tuxunsentry.android.model.OtgKind.MIDI -> tr("MIDI 设备", "MIDI device")
        com.tuxunsentry.android.model.OtgKind.UNKNOWN -> tr("未知设备", "Unknown device")
    }

    // 确认窗
    val confirmTitle get() = tr("要传数据吗？", "Allow data transfer?")
    val confirmTitleSuspicious get() = tr("可疑设备", "Suspicious device")
    val denyButton get() = tr("拒绝，切回仅充电", "Refuse, back to charging only")
    val allowButton get() = tr("允许传文件", "Allow file transfer")
    val allowOtgButton get() = tr("允许连接", "Allow connection")
    val switchingBack get() = tr("正在切回仅充电…", "Switching back to charging only…")
    val switchedBack get() = tr("已切回仅充电", "Switched back to charging only")
    val allowedToast get() = tr("已允许本次传输", "Transfer allowed for this time")
    val switchFailed get() = tr("自动切换失败，已打开系统 USB 设置，请手动点「仅充电」", "Auto-switch failed. System USB settings opened — please tap \"Charging only\" yourself")
    val switchFailedShort get() = tr("自动切换失败", "Auto-switch failed")
    val publicReminder get() = tr("公共充电口：先确认是仅充电再离开", "Public charging port: make sure it is charging-only before you walk away")

    // 记录页
    val logEmpty get() = tr("还没有插拔记录", "No plug-in records yet")
    val logEmptyBody get() = tr("插一次线，这里就会记一条。", "Plug in a cable and it will be logged here.")
    val clearLog get() = tr("清空记录", "Clear log")
    val clearLogTitle get() = tr("清空全部记录？", "Clear the whole log?")
    val clearLogText get() = tr("会删掉全部插拔记录，删了找不回来。", "All plug-in records will be deleted.")
    val logCleared get() = tr("记录已清空", "Log cleared")
    val resultAllowed get() = tr("已放行", "Allowed")
    val resultDenied get() = tr("已拒绝", "Refused")
    val resultSuspicious get() = tr("可疑", "Suspicious")
    val resultPlugged get() = tr("已插入", "Plugged in")
    val resultUnplugged get() = tr("已拔出", "Unplugged")
    val detailTitle get() = tr("当时读到的信息", "Info read at that moment")
    val close get() = tr("关闭", "Close")
    val cancel get() = tr("取消", "Cancel")
    val confirm get() = tr("确定", "OK")

    // 设置页
    val personalSection get() = tr("个人化", "Personalization")
    val generalSection get() = tr("一般", "General")
    val themeGoTo get() = tr("主题设定", "Theme settings")
    val themeGoToDesc get() = tr("更改应用程式主题", "Change the app theme")
    val detectSection get() = tr("检测", "Detection")
    val setAutoAllowCharging get() = tr("充电自动放行", "Auto-allow charging only")
    val setAutoAllowChargingDesc get() = tr("只充电时不打扰你，直接放行", "Charging-only connections pass without bothering you")
    val setRememberAllowed get() = tr("记住已允许的设备", "Remember allowed devices")
    val setRememberAllowedDesc get() = tr("同一台 OTG 设备下次直接放行（插电脑传数据每次都要你确认）", "The same OTG device is allowed right away next time (a PC data request still asks you every time)")
    val setPublicReminder get() = tr("公共充电提醒", "Public charging reminder")
    val setPublicReminderDesc get() = tr("在陌生地方插线时先提醒一句", "Warns you when you plug in somewhere unfamiliar")
    val setAutoSwitchLock get() = tr("锁屏自动切仅充电", "Auto-switch to charging only on lock")
    val setAutoSwitchLockDesc get() = tr("锁屏时只要不是仅充电，就自动切回去", "Switches back to charging-only whenever the screen locks")
    val permissionSection get() = tr("权限", "Permissions")
    val permOverlay get() = tr("悬浮窗", "Display over other apps")
    val permOverlayDesc get() = tr("用来弹传数据确认窗", "Needed to show the data-transfer confirm window")
    val permA11y get() = tr("无障碍服务", "Accessibility service")
    val permA11yDesc get() = tr("用来在你点拒绝后自动切回仅充电", "Lets the app switch back to charging-only after you refuse")
    val permNotify get() = tr("通知", "Notifications")
    val permNotifyDesc get() = tr("可疑设备在后台提醒你", "Warns you about suspicious devices in the background")
    val permOn get() = tr("已开启", "On")
    val permOff get() = tr("未开启", "Off")
    val aboutSection get() = tr("关于", "About")
    val aboutHonest get() = tr(
        "实话：App 挡不住硬件层面的 USB，系统 USB 模式归系统管。守得住的原因是新版安卓插线默认就是仅充电，本 App 负责秒级发现模式变了、弹窗让你确认、拒绝就帮你一键切回仅充电。",
        "Honest note: this app cannot block USB at the hardware level — the USB mode belongs to the system. It works because newer Android defaults to charging-only on plug-in: the app detects a mode change within a second, asks you, and switches back to charging-only for you when you refuse.",
    )
    val versionLabel get() = tr("版本", "Version")
    val openSource get() = tr("免费开源（GPLv3），不联网、不读位置、不读文件内容。", "Free and open source (GPLv3). No internet, no location, no file contents read.")
    val tapToOpenSettings get() = tr("点一下去开启", "Tap to enable")

    // 主题设定页（v0.1.3：只做 Google Material 3，Miuix 不做）
    val themeTitle get() = tr("主题设定", "Theme settings")
    val themeStyleSection get() = tr("主题风格", "Theme style")
    val themeStyleM3 get() = tr("Google Material 3", "Google Material 3")
    val themeStyleM3Desc get() = tr("标准 Material Design 界面", "Standard Material Design interface")
    val themeFloatingNav get() = tr("启用悬浮底栏", "Floating bottom bar")
    val themeFloatingNavDesc get() = tr("在屏幕底部显示悬浮样式的导航栏", "Show a floating navigation bar at the bottom of the screen")
    val themeM3Section get() = tr("Google Material 3", "Google Material 3")
    val themeBlur get() = tr("启用模糊效果", "Blur effect")
    val themeBlurDesc get() = tr("为应用程式启用模糊效果", "Enable the blur effect for the app")
    val themeModeTitle get() = tr("主题模式", "Theme mode")
    val themeModeSystem get() = tr("追随系统主题", "Follow system theme")
    val themeModeLight get() = tr("浅色", "Light")
    val themeModeDark get() = tr("深色", "Dark")
    val themeAmoled get() = tr("AMOLED Background", "AMOLED Background")
    val themeAmoledDesc get() = tr("深色下用纯黑背景；浅色下没有变化", "Use a pure black background in dark mode; no change in light mode")
    val themePalette get() = tr("调色盘样式", "Palette style")
    val themePaletteTonalSpot get() = tr("Tonal Spot", "Tonal Spot")
    val themePaletteVibrant get() = tr("Vibrant", "Vibrant")
    val themePaletteExpressive get() = tr("Expressive", "Expressive")
    val themeSpec get() = tr("颜色规格", "Color spec")
    val themeSpecValue get() = tr("Expressive", "Expressive")
    val themeDynamic get() = tr("动态颜色", "Dynamic color")
    val themeDynamicDesc get() = tr("跟随系统壁纸取色（Android 12 以上才有效）", "Take colors from the system wallpaper (Android 12 or later)")

    fun themeModeName(mode: String): String = when (mode) {
        "light" -> themeModeLight
        "dark" -> themeModeDark
        else -> themeModeSystem
    }

    fun themePaletteName(palette: String): String = when (palette) {
        "vibrant" -> themePaletteVibrant
        "expressive" -> themePaletteExpressive
        else -> themePaletteTonalSpot
    }

    // 崩溃记录（v0.1.1：崩溃自动复制到剪贴板）
    val crashNotice get() = tr("上次启动崩溃了，崩溃信息已自动复制到剪贴板，发给开发者就能定位。", "The app crashed on last launch. The crash report was copied to the clipboard automatically — send it to the developer to find the cause.")
    val crashNoticeDismiss get() = tr("知道了", "Got it")
    val crashTitle get() = tr("上次崩溃记录", "Last crash report")
    val crashView get() = tr("查看", "View")
    val crashCopy get() = tr("复制到剪贴板", "Copy to clipboard")
    val crashCopied get() = tr("已复制到剪贴板", "Copied to clipboard")
    val crashNone get() = tr("没有崩溃记录", "No crash report")

    // 服务 / 通知
    val watchingNotification get() = tr("USB哨兵正在看守接口", "USB Sentry is watching the port")
    val suspiciousNotification get() = tr("发现可疑 USB 设备", "Suspicious USB device found")
    val suspiciousNotificationBody get() = tr("点开确认要不要传数据", "Tap to decide whether to allow data transfer")
    val pluggedTitle get() = tr("USB 已插入", "USB plugged in")
    val pluggedSuspiciousTitle get() = tr("可疑设备", "Suspicious device")
    val pluggedHint get() = tr("点开查看完整信息", "Tap for full details")
    val storageTitle get() = tr("外置存储", "External storage")
    val storageOnlyExternal get() = tr("只扫这台外置存储，不动手机内部文件", "Only this external drive is scanned — nothing inside your phone is touched")
    val storageCapacity get() = tr("容量", "Capacity")
    val storageFileSystem get() = tr("文件系统", "File system")
    val storageFiles get() = tr("文件预览", "File preview")
    val storageTruncated get() = tr("只预览前 %1\$d 条", "Showing the first %1\$d entries")
    val storageNoAccess get() = tr("读不到这台存储：先在权限页打开「全部文件访问」", "Cannot read this drive: enable \"All files access\" on the permissions page first")
    val storageScanning get() = tr("正在扫这台存储…", "Scanning this drive…")

    // 首启权限页
    val onboardingTitle get() = tr("先把权限一次开齐", "Enable all permissions first")
    val onboardingBody get() = tr("USB哨兵要靠下面这几项才能看守接口，每项都写了用来干啥，没开的点一下带你去开。不联网，不读位置，不读手机内部文件。", "USB Sentry needs these to watch the port. Each one says what it is for — tap any missing one and you will be taken to enable it. No internet, no location, no reading files inside your phone.")
    val onboardingEnter get() = tr("进入哨兵", "Enter Sentry")
    val onboardingRemaining get() = tr("还有 %1\$d 项没开，部分功能会受影响", "%1\$d still off — some features will not work")
    val permUsb get() = tr("USB", "USB")
    val permUsbDesc get() = tr("读 USB 设备和 OTG 外设；权限按设备给，插上时点允许", "Reads USB devices and OTG peripherals; permission is granted per device when you plug it in")
    val permStorage get() = tr("存储 / 全部文件访问", "Storage / All files access")
    val permStorageDesc get() = tr("接 U 盘后扫存储、读容量和文件列表；只扫接上的外置存储", "Scans a plugged-in flash drive for capacity and file list; only the attached external drive")
    val permBattery get() = tr("忽略电池优化", "Ignore battery optimization")
    val permBatteryDesc get() = tr("看守服务不被系统杀掉，插线才能一直有人盯着", "Keeps the watcher service alive so the port is always guarded")
    val onboardingOpenAll get() = tr("全部去开启", "Enable them all")
    val permReady get() = tr("就绪", "Ready")

    // Shizuku 辅通道（v0.1.2：可选，不强制）
    val shizukuTitle get() = tr("Shizuku（可选）", "Shizuku (optional)")
    val shizukuDesc get() = tr("装了 Shizuku，切回仅充电会走 shell 通道，更快更稳；没有它也能用", "With Shizuku installed, switching back to charging-only uses the shell channel — faster and steadier. The app works fine without it.")
    val shizukuNotInstalled get() = tr("未安装", "Not installed")
    val shizukuNotRunning get() = tr("没运行", "Not running")
    val shizukuNoPermission get() = tr("去授权", "Authorize")
    val shizukuReady get() = tr("已就绪", "Ready")

    // 关于页（v0.1.2：照 InstallerX 关于页的样子，稍作变化不照抄）
    val aboutTitle get() = tr("关于", "About")
    val aboutAppName get() = tr("USB哨兵", "USB Sentry")
    val aboutSourceTitle get() = tr("查看原始码", "View source code")
    val aboutSourceDesc get() = tr("github.com/liyuzhou79-star/TuxunSentry", "github.com/liyuzhou79-star/TuxunSentry")
    val aboutLicenseTitle get() = tr("开放原始码许可", "Open source license")
    val aboutLicenseDesc get() = tr("GNU GPLv3", "GNU GPLv3")
    val aboutLicenseText get() = tr(
        "USB哨兵是自由软件，遵循 GNU 通用公共许可证第 3 版（GPLv3）。你可以自由使用、复制、修改和分发，改过的版本也必须同样开源。完整许可文本见仓库里的 LICENSE 文件。",
        "USB Sentry is free software under the GNU General Public License v3 (GPLv3). You may freely use, copy, modify and distribute it, and modified versions must stay open source under the same license. The full license text is in the LICENSE file in the repository.",
    )
    val aboutUpdatesTitle get() = tr("取得更新", "Get updates")
    val aboutUpdatesDesc get() = tr("在 GitHub 发布页查看最新版", "See the latest release on GitHub")
    val aboutGoTo get() = tr("关于 USB哨兵", "About USB Sentry")
    val aboutGoToDesc get() = tr("原始码、许可、更新与日志", "Source code, license, updates and logs")
    val debugSection get() = tr("侦错", "Debug")
    val storeLogsTitle get() = tr("储存日志", "Store logs")
    val storeLogsDesc get() = tr("保存崩溃记录和切换日志；关掉后不再保存，也不再自动复制到剪贴板", "Saves crash reports and switch logs. When off, nothing is saved and nothing is auto-copied to the clipboard.")
    val exportLogsTitle get() = tr("汇出日志", "Export logs")
    val exportLogsDesc get() = tr("把崩溃记录和切换日志复制到剪贴板", "Copies the crash report and switch logs to the clipboard")
    val exportLogsButton get() = tr("汇出", "Export")
    val exportLogsDone get() = tr("日志已复制到剪贴板", "Logs copied to the clipboard")
    val exportLogsEmpty get() = tr("没有可汇出的日志", "No logs to export")
}
