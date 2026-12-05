package com.tuxunsentry.android.service

import android.content.Context
import android.content.SharedPreferences
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import com.tuxunsentry.android.logic.RecordStore
import com.tuxunsentry.android.logic.SettingsStore
import com.tuxunsentry.android.logic.Strings
import com.tuxunsentry.android.logic.UsbClassifier
import com.tuxunsentry.android.logic.VibrationHelper
import com.tuxunsentry.android.model.Detection
import com.tuxunsentry.android.model.OtgDeviceInfo
import com.tuxunsentry.android.model.PowerInfo
import com.tuxunsentry.android.model.RecordResult
import com.tuxunsentry.android.model.UsbEventRecord
import com.tuxunsentry.android.model.UsbMode
import com.tuxunsentry.android.model.Verdict
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 全局状态：检测结论、充电信息、待确认弹窗、记录。
 * Android 侧（广播、UsbManager）只负责把原始值喂进来，
 * 判断全部走纯逻辑 UsbClassifier。
 */
object SentryState {

    data class PendingConfirm(
        val detection: Detection,
        /** OTG 设备才有：确认后要向系统申请的那个设备。 */
        val otgDevice: UsbDevice? = null,
        val otgKindLabel: String = "",
        val otgKind: com.tuxunsentry.android.model.OtgKind? = null,
        val isOtg: Boolean = false,
    )

    /** 外置存储扫描结果：null = 没接存储设备。 */
    sealed interface StorageScanState {
        data object Scanning : StorageScanState
        data class Done(val result: com.tuxunsentry.android.logic.StorageScanner.ScanResult) : StorageScanState
        data class Unavailable(val reason: String) : StorageScanState
    }

    private val _storageScan = MutableStateFlow<StorageScanState?>(null)
    val storageScan: StateFlow<StorageScanState?> = _storageScan.asStateFlow()

    private val _detection = MutableStateFlow(
        Detection(UsbMode.DISCONNECTED, Verdict.SAFE),
    )
    val detection: StateFlow<Detection> = _detection.asStateFlow()

    private val _power = MutableStateFlow(PowerInfo())
    val power: StateFlow<PowerInfo> = _power.asStateFlow()

    private val _pending = MutableStateFlow<PendingConfirm?>(null)
    val pending: StateFlow<PendingConfirm?> = _pending.asStateFlow()

    private val _recordsVersion = MutableStateFlow(0)
    val recordsVersion: StateFlow<Int> = _recordsVersion.asStateFlow()

    private val _switchingBack = MutableStateFlow(false)
    val switchingBack: StateFlow<Boolean> = _switchingBack.asStateFlow()

    /** 最近一次切回仅充电的结果：null = 还没切过（App 内 Toast 只看它）。 */
    private val _switchBackResult = MutableStateFlow<Boolean?>(null)
    val switchBackResult: StateFlow<Boolean?> = _switchBackResult.asStateFlow()

    lateinit var recordStore: RecordStore
    lateinit var settingsStore: SettingsStore
    lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
        recordStore = RecordStore(
            java.io.File(context.filesDir, "records.json"),
        )
        settingsStore = SettingsStore(SharedPrefs(appContext))
    }

    class SharedPrefs(context: Context) : com.tuxunsentry.android.logic.Prefs {
        private val sp: SharedPreferences =
            context.getSharedPreferences("sentry", Context.MODE_PRIVATE)

        override fun getBoolean(key: String, default: Boolean): Boolean =
            sp.getBoolean(key, default)

        override fun putBoolean(key: String, value: Boolean) {
            sp.edit().putBoolean(key, value).apply()
        }

        override fun getStringSet(key: String): Set<String> =
            sp.getStringSet(key, emptySet()) ?: emptySet()

        override fun putStringSet(key: String, value: Set<String>) {
            sp.edit().putStringSet(key, value).apply()
        }

        override fun getString(key: String, default: String): String =
            sp.getString(key, default) ?: default

        override fun putString(key: String, value: String) {
            sp.edit().putString(key, value).apply()
        }
    }

    private var lastMode: UsbMode = UsbMode.DISCONNECTED
    private var dataSeenThisPlug: Boolean = false
    private var lastPlugTime: Long = 0L

    /** ACTION_USB_STATE 广播进来。 */
    fun onUsbState(extras: UsbClassifier.UsbStateExtras, screenLocked: Boolean) {
        val settings = settingsStore.load()
        val now = System.currentTimeMillis()
        val justPlugged = extras.connected && lastMode == UsbMode.DISCONNECTED
        if (justPlugged) {
            dataSeenThisPlug = false
            lastPlugTime = now
        }
        val firstDataSighting = extras.connected &&
            (extras.mtp || extras.ptp || extras.adb || extras.rndis) &&
            !dataSeenThisPlug
        if (firstDataSighting) dataSeenThisPlug = true

        val det = UsbClassifier.classifyDeviceMode(
            extras = extras,
            screenLocked = screenLocked,
            firstDataSighting = firstDataSighting,
        )
        _detection.value = det

        if (det.mode != lastMode) {
            when {
                justPlugged -> {
                    addRecord(det, RecordResult.PLUGGED, det.verdict == Verdict.SUSPICIOUS)
                    notifyPlugged(extras, det)
                }
                !extras.connected -> {
                    addRecord(det, RecordResult.UNPLUGGED, false)
                    _pending.value = null
                    NotificationHelper.cancelPlugged(appContext)
                }
                det.mode.isDataMode -> {
                    addRecord(det, RecordResult.SUSPICIOUS, det.verdict == Verdict.SUSPICIOUS)
                    // 插着线切模式（仅充电 → 传文件）也要刷新那条通知。
                    notifyPlugged(extras, det)
                }
            }
            lastMode = det.mode
        }

        // 锁屏自动切仅充电：锁屏时出现数据模式就直接走拒绝流程。
        if (screenLocked && det.mode.isDataMode && settings.autoSwitchOnLock) {
            SwitchBack.request(appContext, fromLock = true)
            return
        }
        // 需要用户确认：弹悬浮窗（或 App 内弹窗）。
        if (det.mode.isDataMode && _pending.value?.isOtg != true) {
            _pending.value = PendingConfirm(detection = det)
            OverlayManager.show(appContext, det)
        }
        if (!det.mode.isDataMode) {
            if (_pending.value?.isOtg == false) _pending.value = null
        }
    }

    /** 电池广播进来：电流、电压、是否充电。 */
    fun onBattery(currentMicroAmps: Int, voltageMilliVolts: Int, isCharging: Boolean) {
        _power.value = PowerInfo(currentMicroAmps, voltageMilliVolts, isCharging)
    }

    /** OTG 设备插上：手机当主机，枚举对方。 */
    fun onOtgAttached(context: Context, device: UsbDevice) {
        val info = device.toInfo()
        val key = "%04X:%04X".format(info.vendorId, info.productId)
        val seenBefore = settingsStore.trustedDeviceKeys().contains(key)
        val cls = UsbClassifier.classifyOtg(info, seenBefore)
        val det = Detection(
            mode = UsbMode.ACCESSORY,
            verdict = cls.verdict,
            reasons = cls.reasons,
            deviceName = UsbClassifier.otgDisplayName(info),
            vendorName = info.vendorName ?: "",
            detailLines = otgDetailLines(info, cls.kind.name),
        )
        _detection.value = det
        val result = if (cls.verdict == Verdict.SUSPICIOUS) RecordResult.SUSPICIOUS else RecordResult.PLUGGED
        addRecord(det, result, cls.verdict == Verdict.SUSPICIOUS)
        NotificationHelper.notifyPlugged(
            appContext,
            title = Strings.otgKindName(cls.kind),
            lines = otgPlugLines(info, cls.kind),
            suspicious = cls.verdict == Verdict.SUSPICIOUS,
        )
        if (seenBefore && settingsStore.load().rememberAllowedDevices) {
            // 信任过的 OTG 设备：直接给权限，不打扰。
            UsbPermission.request(context, device)
            addRecord(det, RecordResult.ALLOWED, false)
            if (cls.kind == com.tuxunsentry.android.model.OtgKind.STORAGE) {
                scanStorage(context)
            }
            return
        }
        _pending.value = PendingConfirm(
            detection = det,
            otgDevice = device,
            otgKindLabel = Strings.otgKindName(cls.kind),
            otgKind = cls.kind,
            isOtg = true,
        )
        OverlayManager.show(appContext, det)
    }

    fun onOtgDetached(device: UsbDevice) {
        val info = device.toInfo()
        val det = Detection(
            mode = UsbMode.DISCONNECTED,
            verdict = Verdict.SAFE,
            deviceName = UsbClassifier.otgDisplayName(info),
        )
        addRecord(det, RecordResult.UNPLUGGED, false)
        if (_pending.value?.isOtg == true) _pending.value = null
        _detection.value = Detection(UsbMode.DISCONNECTED, Verdict.SAFE)
        _storageScan.value = null
        NotificationHelper.cancelPlugged(appContext)
    }

    /** 用户在确认窗点了「允许」。 */
    fun allowPending(context: Context) {
        val pending = _pending.value ?: return
        if (pending.isOtg && pending.otgDevice != null) {
            UsbPermission.request(context, pending.otgDevice)
            if (settingsStore.load().rememberAllowedDevices) {
                val info = pending.otgDevice.toInfo()
                settingsStore.trustDevice(
                    "%04X:%04X".format(info.vendorId, info.productId),
                )
            }
            // 接 U 盘点了允许：开始扫这台外置存储（只扫它，不动手机内部文件）。
            if (pending.otgKind == com.tuxunsentry.android.model.OtgKind.STORAGE) {
                scanStorage(context)
            }
        }
        addRecord(pending.detection, RecordResult.ALLOWED, false)
        _pending.value = null
        OverlayManager.hide(context)
    }

    /** 用户在确认窗点了「拒绝」。 */
    fun denyPending(context: Context) {
        val pending = _pending.value ?: return
        addRecord(pending.detection, RecordResult.DENIED, pending.detection.verdict == Verdict.SUSPICIOUS)
        _pending.value = null
        OverlayManager.hide(context)
        if (!pending.isOtg) {
            _switchingBack.value = true
            SwitchBack.request(context, fromLock = false)
        }
        // OTG 拒绝：不给权限就是拒绝，不用再做什么。
    }

    fun switchBackFinished(success: Boolean) {
        _switchingBack.value = false
        _switchBackResult.value = success
        if (success) {
            // 切回成功：轻＋重双跳，告诉用户已经切回仅充电。
            VibrationHelper.success(appContext)
        } else {
            // 自动点失败：两下重震＋通知，已经打开了系统 USB 页，用户手动点一下。
            VibrationHelper.error(appContext)
            NotificationHelper.notifySwitchFailed(appContext)
        }
    }

    /**
     * 插线通知：每次插线 / 切模式都弹一条。写清这个 USB 能干啥 +
     * 电流电压功率 + 插线时间 + 厂商；公共充电提醒开关开着时，
     * 仅充电那条再多一句提醒。可疑的整条变红。
     */
    private fun notifyPlugged(extras: UsbClassifier.UsbStateExtras, det: Detection) {
        val power = _power.value
        val lines = mutableListOf(UsbClassifier.capabilityText(extras))
        if (power.voltageMilliVolts > 0) {
            lines += UsbClassifier.formatPower(power.currentMicroAmps, power.voltageMilliVolts)
        }
        lines += "插线时间 " + plugTime(System.currentTimeMillis())
        if (det.vendorName.isNotBlank()) lines += "厂商 " + det.vendorName
        if (settingsStore.load().publicChargingReminder && det.mode == UsbMode.CHARGING_ONLY) {
            lines += Strings.publicReminder
        }
        lines += Strings.pluggedHint
        NotificationHelper.notifyPlugged(
            appContext,
            title = Strings.pluggedTitle,
            lines = lines,
            suspicious = det.verdict == Verdict.SUSPICIOUS,
        )
    }

    private fun otgPlugLines(info: OtgDeviceInfo, kind: com.tuxunsentry.android.model.OtgKind): List<String> {
        val lines = mutableListOf(
            Strings.typeLabel + "：" + Strings.otgKindName(kind),
            "插线时间 " + plugTime(System.currentTimeMillis()),
        )
        if (!info.vendorName.isNullOrBlank()) lines += "厂商 " + info.vendorName
        lines += "VID:PID " + "%04X:%04X".format(info.vendorId, info.productId)
        if (kind == com.tuxunsentry.android.model.OtgKind.STORAGE) {
            lines += "外置存储：允许后扫容量和文件列表"
        }
        lines += Strings.pluggedHint
        return lines
    }

    private fun plugTime(millis: Long): String =
        java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(millis))

    /**
     * 外置存储扫描：只扫接上的那台 U 盘。卷根目录从
     * getExternalFilesDirs() 里找（非主存储的那条），再截出卷根。
     * 没开「全部文件访问」就直接报 Unavailable，不偷偷用别的办法读。
     */
    // 存储扫描跑在 IO 协程作用域里。
    private val scanScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun scanStorage(context: Context) {
        _storageScan.value = StorageScanState.Scanning
        scanScope.launch {
            val result = runCatching { doScanStorage(context) }.getOrElse {
                StorageScanState.Unavailable(Strings.storageNoAccess)
            }
            _storageScan.value = result
        }
    }

    private fun doScanStorage(context: Context): StorageScanState {
        if (!android.os.Environment.isExternalStorageManager()) {
            return StorageScanState.Unavailable(Strings.storageNoAccess)
        }
        val dirs = context.getExternalFilesDirs(null)
        val otgDir = dirs.firstOrNull { dir ->
            dir != null && !dir.absolutePath.startsWith("/storage/emulated")
        } ?: return StorageScanState.Unavailable(Strings.storageNoAccess)
        val root = com.tuxunsentry.android.logic.StorageScanner.volumeRootFromAppDir(otgDir)
            ?: return StorageScanState.Unavailable(Strings.storageNoAccess)
        val stat = android.os.StatFs(root.absolutePath)
        val total = stat.blockCountLong * stat.blockSizeLong
        val free = stat.availableBlocksLong * stat.blockSizeLong
        val mounts = runCatching { java.io.File("/proc/mounts").readText() }.getOrDefault("")
        val fs = com.tuxunsentry.android.logic.StorageScanner
            .parseFileSystem(mounts, root.absolutePath)
            .ifBlank { Strings.unknown }
        val (entries, truncated) =
            com.tuxunsentry.android.logic.StorageScanner.listPreview(root)
        return StorageScanState.Done(
            com.tuxunsentry.android.logic.StorageScanner.ScanResult(
                rootPath = root.absolutePath,
                fileSystem = fs,
                totalBytes = total,
                freeBytes = free,
                entries = entries,
                truncated = truncated,
            ),
        )
    }

    fun records(): List<UsbEventRecord> = recordStore.load()

    fun clearRecords() {
        recordStore.clear()
        _recordsVersion.value += 1
    }

    private fun addRecord(det: Detection, result: RecordResult, suspicious: Boolean) {
        val now = System.currentTimeMillis()
        recordStore.add(
            UsbEventRecord(
                id = now,
                timeMillis = now,
                deviceName = det.deviceName.ifBlank { "USB 设备" },
                modeLabel = Strings.modeName(det.mode),
                result = result,
                suspicious = suspicious,
                detailLines = det.detailLines,
            ),
        )
        _recordsVersion.value += 1
    }

    private fun otgDetailLines(info: OtgDeviceInfo, kindLabel: String): List<Pair<String, String>> {
        return listOf(
            Strings.typeLabel to kindLabel,
            Strings.vendorLabel to (info.vendorName ?: Strings.unknown),
            "VID" to "%04X".format(info.vendorId),
            "PID" to "%04X".format(info.productId),
            Strings.deviceLabel to UsbClassifier.otgDisplayName(info),
        )
    }
}

fun UsbDevice.toInfo(): OtgDeviceInfo {
    val ifaces = (0 until interfaceCount).map { i ->
        val itf = getInterface(i)
        Triple(itf.interfaceClass, itf.interfaceSubclass, itf.interfaceProtocol)
    }
    return OtgDeviceInfo(
        vendorId = vendorId,
        productId = productId,
        vendorName = manufacturerName,
        productName = productName,
        deviceClass = deviceClass,
        interfaces = ifaces,
        deviceName = deviceName,
    )
}
