package com.tuxunsentry.android.logic

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator

/**
 * 确认窗弹出时系统短震一次（约 50ms），只用系统默认强度，
 * 不自定义长震。VIBRATE 权限已在 Manifest 里声明。
 * v0.1.1 时设计卡写了要震，但一直没接上线，v0.1.2 补上。
 */
object VibrationHelper {
    fun vibrateOnce(context: Context) {
        runCatching {
            val vibrator =
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(50)
            }
        }
    }
}
