package com.tuxunsentry.android.logic

import com.tuxunsentry.android.model.Detection
import com.tuxunsentry.android.model.OtgClassification
import com.tuxunsentry.android.model.OtgDeviceInfo
import com.tuxunsentry.android.model.OtgKind
import com.tuxunsentry.android.model.SuspicionReason
import com.tuxunsentry.android.model.UsbMode
import com.tuxunsentry.android.model.Verdict

/**
 * 纯逻辑：输入系统广播的原始值，输出检测结论。
 * 这里不碰任何 Android 类型，所以单测不用跑模拟器。
 *
 * ACTION_USB_STATE 的 extras（Boolean）：
 * connected / configured / mtp / ptp / adb / rndis /
 * accessory / audio_source / midi。
 */
object UsbClassifier {

    data class UsbStateExtras(
        val connected: Boolean,
        val configured: Boolean,
        val mtp: Boolean = false,
        val ptp: Boolean = false,
        val adb: Boolean = false,
        val rndis: Boolean = false,
        val accessory: Boolean = false,
        val audioSource: Boolean = false,
        val midi: Boolean = false,
    )

    fun classifyDeviceMode(
        extras: UsbStateExtras,
        screenLocked: Boolean,
        /** 本次插线后第一次看到数据功能（刚插线就要求传数据）。 */
        firstDataSighting: Boolean,
        vendorName: String = "",
    ): Detection {
        if (!extras.connected) {
            return Detection(UsbMode.DISCONNECTED, Verdict.SAFE)
        }
        val dataFunctions = listOf(
            UsbMode.FILE_TRANSFER to extras.mtp,
            UsbMode.PHOTO_TRANSFER to extras.ptp,
            UsbMode.ADB_DEBUG to extras.adb,
            UsbMode.NETWORK_SHARE to extras.rndis,
            UsbMode.ACCESSORY to extras.accessory,
            UsbMode.AUDIO to extras.audioSource,
            UsbMode.MIDI to extras.midi,
        ).filter { it.second }.map { it.first }

        if (dataFunctions.isEmpty()) {
            return Detection(
                mode = UsbMode.CHARGING_ONLY,
                verdict = Verdict.SAFE,
                deviceName = vendorName,
                vendorName = vendorName,
            )
        }
        val mode = if (dataFunctions.size == 1) dataFunctions.first() else UsbMode.MIXED
        val reasons = mutableListOf<SuspicionReason>()
        if (firstDataSighting) reasons += SuspicionReason.CHARGER_WANTS_DATA
        if (screenLocked) reasons += SuspicionReason.LOCKED_DATA_REQUEST
        if (mode == UsbMode.NETWORK_SHARE || mode == UsbMode.MIXED && extras.rndis) {
            reasons += SuspicionReason.FAKE_NETWORK
        }
        // 注意：设备模式下系统广播里根本没有对方厂商信息，
        // 读不到 ≠ 未知设备，所以这里不因为 vendorName 为空标红。
        // 「未知设备」只判 OTG 枚举那头（VID/PID 可读的地方）。
        val verdict = if (reasons.isEmpty()) Verdict.NEEDS_CONFIRM else Verdict.SUSPICIOUS
        return Detection(
            mode = mode,
            verdict = verdict,
            reasons = reasons,
            deviceName = vendorName.ifBlank { "USB 设备" },
            vendorName = vendorName,
        )
    }

    // USB 接口类（USB spec）：8 大容量存储，3 HID，9 Hub，
    // 2 通信，10 CDC 数据，1 音频，7 打印机，6 图像，
    // 14 视频，224 无线（含 RNDIS：224/1/3），255 厂商自定义。
    fun classifyOtg(device: OtgDeviceInfo, seenBefore: Boolean): OtgClassification {
        val classes = device.interfaces.map { it.first }.toSet()
        val hid = device.interfaces.filter { it.first == 3 }
        val isKeyboard = hid.any { it.second == 1 && it.third == 1 }
        val isMouse = hid.any { it.second == 1 && it.third == 2 }
        val isRndis = device.interfaces.any { it.first == 224 && it.second == 1 && it.third == 3 }
        val hasVendorOnly = device.interfaces.isNotEmpty() &&
            device.interfaces.all { it.first == 255 }

        val kind = when {
            isKeyboard -> OtgKind.KEYBOARD
            isMouse -> OtgKind.MOUSE
            8 in classes -> OtgKind.STORAGE
            isRndis || 2 in classes || 10 in classes -> OtgKind.NETWORK
            hid.isNotEmpty() -> OtgKind.HID_OTHER
            1 in classes -> OtgKind.AUDIO
            14 in classes -> OtgKind.VIDEO
            7 in classes -> OtgKind.PRINTER
            9 in classes -> OtgKind.HUB
            6 in classes -> OtgKind.STORAGE
            else -> OtgKind.UNKNOWN
        }
        val reasons = mutableListOf<SuspicionReason>()
        if (isKeyboard) reasons += SuspicionReason.HID_KEYBOARD
        if (isMouse) reasons += SuspicionReason.HID_MOUSE
        if (isRndis) reasons += SuspicionReason.FAKE_NETWORK
        if (hasVendorOnly || kind == OtgKind.UNKNOWN) reasons += SuspicionReason.UNKNOWN_DEVICE
        if (!seenBefore && (isKeyboard || isMouse || hid.isNotEmpty())) {
            reasons += SuspicionReason.FIRST_TIME_HID
        }
        val verdict = when {
            reasons.any { it == SuspicionReason.HID_KEYBOARD || it == SuspicionReason.FAKE_NETWORK || it == SuspicionReason.UNKNOWN_DEVICE } ->
                Verdict.SUSPICIOUS
            reasons.contains(SuspicionReason.FIRST_TIME_HID) -> Verdict.WARNING
            kind == OtgKind.STORAGE -> Verdict.NEEDS_CONFIRM
            else -> Verdict.NEEDS_CONFIRM
        }
        return OtgClassification(kind, verdict, reasons)
    }

    /**
     * 这个 USB 能干啥：按当前开着的功能逐条写清楚。
     * 仅充电就只写仅充电，不夸大——主机还能干啥要等它切模式才知道，
     * 切了本 App 会再弹确认。
     */
    fun capabilityText(extras: UsbStateExtras): String {
        if (!extras.connected) return ""
        val caps = mutableListOf<String>()
        if (extras.mtp) caps += "能传文件"
        if (extras.ptp) caps += "能传照片"
        if (extras.adb) caps += "能调试"
        if (extras.rndis) caps += "能当网卡"
        if (extras.accessory) caps += "配件模式"
        if (extras.audioSource) caps += "能传音频"
        if (extras.midi) caps += "能传 MIDI"
        return if (caps.isEmpty()) "仅充电，不传数据" else caps.joinToString("、")
    }

    /** U 盘那一行显示的设备名：有产品名用产品名，否则拼 VID/PID。 */
    fun otgDisplayName(device: OtgDeviceInfo): String {
        val name = device.productName?.takeIf { it.isNotBlank() }
            ?: device.vendorName?.takeIf { it.isNotBlank() }
        return name ?: "USB 设备 %04X:%04X".format(device.vendorId, device.productId)
    }

    fun formatPower(currentMicroAmps: Int, voltageMilliVolts: Int): String {
        val ma = kotlin.math.abs(currentMicroAmps) / 1000.0
        val v = voltageMilliVolts / 1000.0
        val w = ma * v / 1000.0
        return "%.1f W · %.1f V · %.0f mA".format(w, v, ma)
    }
}
