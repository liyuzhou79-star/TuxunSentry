package com.tuxunsentry.android.model

/** USB 模式：只看系统广播里能读到的真实状态，不猜。 */
enum class UsbMode {
    DISCONNECTED,
    CHARGING_ONLY,
    FILE_TRANSFER,   // MTP
    PHOTO_TRANSFER,  // PTP
    ADB_DEBUG,
    NETWORK_SHARE,   // RNDIS
    ACCESSORY,
    AUDIO,
    MIDI,
    MIXED;           // 两种以上数据功能同时开着

    val isDataMode: Boolean
        get() = this != DISCONNECTED && this != CHARGING_ONLY
}

enum class Verdict {
    SAFE,           // 仅充电
    NEEDS_CONFIRM,  // 要传数据，等用户点确认
    WARNING,        // 第一次见的陌生键盘等：标黄提醒
    SUSPICIOUS;     // 伪装 / 可疑：整卡标红
}

enum class SuspicionReason {
    CHARGER_WANTS_DATA, // 刚插线就要求传数据，没经过用户操作
    HID_KEYBOARD,       // 对方模拟成键盘（BadUSB 注入）
    HID_MOUSE,          // 对方模拟成鼠标
    FAKE_NETWORK,       // 对方模拟成网卡，想劫持流量
    UNKNOWN_DEVICE,     // 读不到正常的厂商 / 产品信息
    LOCKED_DATA_REQUEST, // 锁屏状态下要求传数据
    FIRST_TIME_HID;     // 第一次接的陌生 HID 设备（只标黄）
}

/** 检测结果：一次插线 / 一次模式变化的完整结论。 */
data class Detection(
    val mode: UsbMode,
    val verdict: Verdict,
    val reasons: List<SuspicionReason> = emptyList(),
    val deviceName: String = "",
    val vendorName: String = "",
    val detailLines: List<Pair<String, String>> = emptyList(),
)

/** OTG 外设：手机当主机时枚举到的设备（已剥掉 Android 类型）。 */
data class OtgDeviceInfo(
    val vendorId: Int,
    val productId: Int,
    val vendorName: String?,
    val productName: String?,
    val deviceClass: Int,
    /** 每个接口的 (class, subclass, protocol)。 */
    val interfaces: List<Triple<Int, Int, Int>>,
    val deviceName: String = "",
)

enum class OtgKind {
    STORAGE, KEYBOARD, MOUSE, HID_OTHER, NETWORK, SERIAL,
    AUDIO, VIDEO, PRINTER, HUB, MIDI, UNKNOWN;
}

data class OtgClassification(
    val kind: OtgKind,
    val verdict: Verdict,
    val reasons: List<SuspicionReason> = emptyList(),
)

enum class RecordResult {
    ALLOWED, DENIED, SUSPICIOUS, PLUGGED, UNPLUGGED;
}

/** 一条插拔记录：只记当时读到的信息，不读文件内容。 */
data class UsbEventRecord(
    val id: Long,
    val timeMillis: Long,
    val deviceName: String,
    val modeLabel: String,
    val result: RecordResult,
    val suspicious: Boolean,
    val detailLines: List<Pair<String, String>> = emptyList(),
)

/** 实时充电信息：电流微安、电压毫伏，都是系统电池广播的原值。 */
data class PowerInfo(
    val currentMicroAmps: Int = 0,
    val voltageMilliVolts: Int = 0,
    val isCharging: Boolean = false,
) {
    val currentMilliAmps: Double get() = currentMicroAmps / 1000.0
    val voltageVolts: Double get() = voltageMilliVolts / 1000.0
    /** 瓦特：|电流| × 电压。 */
    val watts: Double get() = kotlin.math.abs(currentMilliAmps) * voltageVolts / 1000.0
}
