package com.tuxunsentry.android.service

import android.app.KeyguardManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import com.tuxunsentry.android.logic.UsbClassifier

/**
 * 前台服务：守着 USB 口。收四种广播：
 * - ACTION_USB_STATE：插线 / 模式变化（设备模式）
 * - ACTION_USB_DEVICE_ATTACHED / DETACHED：OTG 外设插拔（主机模式）
 * - ACTION_BATTERY_CHANGED：电流、电压、是否充电
 * - ACTION_SCREEN_OFF / ACTION_USER_PRESENT：锁屏状态（锁屏时传数据直接标红）
 */
class UsbMonitorService : Service() {

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                // 注意：ACTION_USB_STATE 和这些 extras 名在 AOSP 里是 @hide，
                // 公开 SDK 里没有常量，只能用字符串原值（系统广播用的就是这些串）。
                ACTION_USB_STATE -> {
                    val extras = UsbClassifier.UsbStateExtras(
                        connected = intent.getBooleanExtra("connected", false),
                        configured = intent.getBooleanExtra("configured", false),
                        mtp = intent.getBooleanExtra("mtp", false),
                        ptp = intent.getBooleanExtra("ptp", false),
                        adb = intent.getBooleanExtra("adb", false),
                        rndis = intent.getBooleanExtra("rndis", false),
                        accessory = intent.getBooleanExtra("accessory", false),
                        audioSource = intent.getBooleanExtra("audio_source", false),
                        midi = intent.getBooleanExtra("midi", false),
                    )
                    lastExtras = extras
                    SentryState.onUsbState(extras, isLocked())
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, android.hardware.usb.UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    if (device != null) SentryState.onOtgAttached(context, device)
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, android.hardware.usb.UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    if (device != null) SentryState.onOtgDetached(device)
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    // 电流不在电池广播里：走 BatteryManager.getIntProperty
                    //（BATTERY_PROPERTY_CURRENT_NOW，微安，充电为正）。
                    val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                    val current = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                    val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    SentryState.onBattery(current, voltage, charging)
                }
                Intent.ACTION_SCREEN_OFF -> {
                    // 锁屏瞬间：如果当前插着线且是数据模式，重新评估一次
                    // （会走锁屏自动切回仅充电）。没插线不评估，免得误记一条拔出。
                    if (lastExtras.connected) {
                        SentryState.onUsbState(lastExtras, true)
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    if (lastExtras.connected) {
                        SentryState.onUsbState(lastExtras, false)
                    }
                }
            }
        }
    }

    private var lastExtras: UsbClassifier.UsbStateExtras =
        UsbClassifier.UsbStateExtras(connected = false, configured = false)

    private fun isLocked(): Boolean {
        val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        return km.isKeyguardLocked
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        val filter = IntentFilter().apply {
            addAction(ACTION_USB_STATE)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(receiver, filter)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, NotificationHelper.watchNotification(this))
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(receiver) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        /** android.hardware.usb.action.USB_STATE（AOSP @hide，公开 SDK 无常量）。 */
        const val ACTION_USB_STATE = "android.hardware.usb.action.USB_STATE"
    }
}
