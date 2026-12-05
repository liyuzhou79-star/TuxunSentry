package com.tuxunsentry.android.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 开机后把看守服务拉起来，免得重启后没人看接口。 */
class UsbBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val service = Intent(context, UsbMonitorService::class.java)
        try {
            context.startForegroundService(service)
        } catch (_: Exception) {
            // 开机时拉不起来就等用户打开 App，主界面也会拉服务。
        }
    }
}
