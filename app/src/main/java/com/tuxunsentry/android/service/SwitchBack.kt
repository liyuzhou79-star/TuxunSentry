package com.tuxunsentry.android.service

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import com.tuxunsentry.android.logic.Strings
import com.tuxunsentry.android.logic.SwitchLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 「拒绝」后切回仅充电。
 *
 * 首选 Shizuku shell 通道（装了、跑着、已授权才走）：跑
 * `svc usb setFunctions`（不带参数 = 仅充电），5 秒没成就落回
 * 无障碍路线。Shizuku 没有或失败时走无障碍服务自动点：打开
 * 系统 USB 设置，等无障碍服务在设置页里找到「仅充电」点一下，
 * 全程记日志（成功 / 失败、失败原因）。无障碍没开、或 6 秒内
 * 没回音，就退回手动：直接打开系统 USB 设置页，并写清让用户
 * 自己点「仅充电」。
 */
object SwitchBack {
    const val ACTION_SWITCH_BACK = "com.tuxunsentry.android.ACTION_SWITCH_BACK"
    const val ACTION_SWITCH_RESULT = "com.tuxunsentry.android.ACTION_SWITCH_RESULT"
    const val EXTRA_SUCCESS = "success"
    const val EXTRA_REASON = "reason"

    private var waitingSince: Long = 0L
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun request(context: Context, fromLock: Boolean) {
        val appContext = context.applicationContext
        waitingSince = System.currentTimeMillis()
        // 首选 Shizuku shell 通道：没装、没运行、没授权都直接落回
        // 无障碍路线；shell 命令 5 秒没成就同样落回。
        if (ShizukuHelper.status(appContext) == ShizukuHelper.Status.READY) {
            scope.launch {
                val ok = ShizukuHelper.switchToChargingOnly()
                withContext(Dispatchers.Main) {
                    if (ok) {
                        logSwitch(appContext, "Shizuku：已切回仅充电")
                        SentryState.switchBackFinished(true)
                    } else {
                        requestViaA11y(appContext)
                    }
                }
            }
            return
        }
        requestViaA11y(appContext)
    }

    private fun requestViaA11y(context: Context) {
        val appContext = context.applicationContext
        if (SentryAccessibilityService.isEnabled(appContext)) {
            appContext.sendBroadcast(Intent(ACTION_SWITCH_BACK))
            // 超时兜底：6 秒没回音就当自动点失败，走手动。
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (SentryState.switchingBack.value) {
                    openUsbSettings(appContext)
                    SentryState.switchBackFinished(false)
                }
            }, 6000)
        } else {
            openUsbSettings(appContext)
            SentryState.switchBackFinished(false)
        }
    }

    private fun logSwitch(context: Context, line: String) {
        if (runCatching { SentryState.settingsStore.load().storeLogs }.getOrDefault(true)) {
            SwitchLog.append(context, line)
        }
    }

    fun openUsbSettings(context: Context) {
        val intent = usbSettingsIntent()
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (_: Exception) {
                Toast.makeText(context, Strings.switchFailed, Toast.LENGTH_LONG).show()
            }
        }
    }

    /** 系统 USB 设置页：不同厂商的入口不一样，按顺序试。 */
    fun usbSettingsIntent(): Intent {
        // 大多数 AOSP / 接近原生的机型有这个 Activity。
        return Intent(Intent.ACTION_MAIN).apply {
            setClassName(
                "com.android.settings",
                "com.android.settings.Settings\$UsbSettingsActivity",
            )
        }
    }
}
