package com.tuxunsentry.android.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build

/** OTG 权限：只有用户点了「允许」，才向系统申请这个设备的权限。 */
object UsbPermission {
    const val ACTION_USB_PERMISSION = "com.tuxunsentry.android.USB_PERMISSION"

    fun request(context: Context, device: UsbDevice) {
        val manager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        if (manager.hasPermission(device)) return
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val intent = PendingIntent.getBroadcast(
            context,
            device.deviceId,
            Intent(ACTION_USB_PERMISSION),
            flags,
        )
        manager.requestPermission(device, intent)
    }
}
