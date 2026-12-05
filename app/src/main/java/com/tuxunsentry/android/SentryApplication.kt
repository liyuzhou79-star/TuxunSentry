package com.tuxunsentry.android

import android.app.Application
import android.content.Intent
import com.tuxunsentry.android.service.SentryState
import com.tuxunsentry.android.service.UsbMonitorService

class SentryApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // 最先装崩溃处理器：后面任何一步崩了都能落盘 + 自动复制到剪贴板。
        com.tuxunsentry.android.logic.CrashHandler.install(this)
        SentryState.init(this)
        // App 一启动就把看守服务拉起来；开机后由 UsbBootReceiver 拉。
        try {
            startForegroundService(Intent(this, UsbMonitorService::class.java))
        } catch (_: Exception) {
            // 前台服务拉不起来时，主界面打开后会再试一次。
        }
    }
}
