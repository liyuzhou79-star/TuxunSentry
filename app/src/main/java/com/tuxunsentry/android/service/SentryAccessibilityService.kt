package com.tuxunsentry.android.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.io.File

/**
 * 只干一件事：用户点了「拒绝」后，在系统 USB 设置页里找到
 * 「仅充电」点一下。找不到、点不上、超时，全部记进日志，
 * 并回一个失败结果，让主流程打开系统 USB 页请用户手动点。
 *
 * 日志写在 App 私有目录 switch_log.txt，设置页「关于」里能看到
 * 最近一次的结果；绝不读其他页面的内容。
 */
class SentryAccessibilityService : AccessibilityService() {

    private var waitingForSettings = false
    private var attempts = 0

    private val switchReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != SwitchBack.ACTION_SWITCH_BACK) return
            waitingForSettings = true
            attempts = 0
            log("switch requested")
            // 打开系统 USB 设置页，等 onAccessibilityEvent 收到窗口变化再点。
            SwitchBack.usbSettingsIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).let {
                try {
                    startActivity(it)
                } catch (_: Exception) {
                    log("open usb settings failed")
                    finish(false, "open settings failed")
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        // v0.1.1 真机崩溃（魅族 20、安卓 16）：安卓 14+ 强制要求
        // registerReceiver 带 RECEIVER_EXPORTED / RECEIVER_NOT_EXPORTED，
        // 不带直接抛 SecurityException、无障碍服务一连上就崩。
        // 这是内部广播，只收本 App 和系统发来的，用 NOT_EXPORTED。
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            registerReceiver(
                switchReceiver,
                IntentFilter(SwitchBack.ACTION_SWITCH_BACK),
                Context.RECEIVER_NOT_EXPORTED,
            )
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(switchReceiver, IntentFilter(SwitchBack.ACTION_SWITCH_BACK))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(switchReceiver) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!waitingForSettings) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) return
        if (event.packageName?.toString() != "com.android.settings") return
        attempts++
        val root = rootInActiveWindow ?: return
        if (clickChargingOnly(root)) {
            log("clicked charging-only")
            finish(true, null)
        } else if (attempts >= 8) {
            log("charging-only option not found after $attempts tries")
            finish(false, "option not found")
        }
    }

    override fun onInterrupt() {
        waitingForSettings = false
    }

    /** 在设置页里找「仅充电 / 不传输数据 / Charging only / No data transfer」。 */
    private fun clickChargingOnly(root: AccessibilityNodeInfo): Boolean {
        val texts = listOf("仅充电", "不传输数据", "Charging only", "No data transfer")
        for (text in texts) {
            val nodes = root.findAccessibilityNodeInfosByText(text)
            for (node in nodes) {
                var target: AccessibilityNodeInfo? = node
                // 选项行本身常常不可点，往上找可点的父节点。
                while (target != null && !target.isClickable) {
                    target = target.parent
                }
                if (target != null && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true
                }
            }
        }
        return false
    }

    private fun finish(success: Boolean, reason: String?) {
        waitingForSettings = false
        sendBroadcast(
            Intent(SwitchBack.ACTION_SWITCH_RESULT)
                .putExtra(SwitchBack.EXTRA_SUCCESS, success)
                .putExtra(SwitchBack.EXTRA_REASON, reason),
        )
        SentryState.switchBackFinished(success)
    }

    private fun log(line: String) {
        try {
            val file = File(filesDir, "switch_log.txt")
            val old = if (file.exists()) file.readText() else ""
            val lines = (old.lines() + "${System.currentTimeMillis()} $line")
                .takeLast(50)
            file.writeText(lines.joinToString("\n"))
        } catch (_: Exception) {
        }
    }

    companion object {
        /** 无障碍服务开没开：查系统无障碍服务列表里有没有本服务。 */
        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            return enabled.contains("${context.packageName}/.service.SentryAccessibilityService")
        }
    }
}
