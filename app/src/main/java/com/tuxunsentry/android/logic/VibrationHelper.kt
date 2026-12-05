package com.tuxunsentry.android.logic

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings

/**
 * 全仓震动表（v0.1.6）：轻点／切换／确认／拒绝／成功／失败／长按各一档，
 * 不许一处一个样。确认窗弹出那次 50ms 保持原样（被夸过，不动）。
 *
 * 系统震动设置：每次先查 Settings.System.HAPTIC_FEEDBACK_ENABLED，
 * 关了直接不震；无振动器也不震。Compose 侧走 LocalHapticFeedback
 *（View.performHapticFeedback，系统关了自动不震），成功／失败波形
 * 只有 Vibrator 能做，才走这里。
 */
object VibrationHelper {
    /** 确认窗弹出时系统短震一次（约 50ms），只用系统默认强度。 */
    fun vibrateOnce(context: Context) {
        vibrateOneShot(context, 50, VibrationEffect.DEFAULT_AMPLITUDE)
    }

    /** 轻点：按钮、行卡、返回钮。约 15ms。 */
    fun tap(context: Context) {
        vibratePredefined(context, VibrationEffect.EFFECT_TICK)
    }

    /** 切换：开关、ButtonGroup 单选、导航切换。约 25ms。 */
    fun toggle(context: Context) {
        vibratePredefined(context, VibrationEffect.EFFECT_CLICK)
    }

    /** 确认：对话框确认、允许、复制。约 25ms。 */
    fun confirm(context: Context) {
        vibratePredefined(context, VibrationEffect.EFFECT_CLICK)
    }

    /** 拒绝／取消：对话框取消、拒绝、关闭。约 40ms。 */
    fun reject(context: Context) {
        vibratePredefined(context, VibrationEffect.EFFECT_HEAVY_CLICK)
    }

    /** 长按：记录卡长按。约 40ms。 */
    fun longPress(context: Context) {
        vibratePredefined(context, VibrationEffect.EFFECT_HEAVY_CLICK)
    }

    /** 成功：汇出日志成功、切回成功。轻＋重，双跳。 */
    fun success(context: Context) {
        vibrateWaveform(
            context,
            longArrayOf(0, 25, 80, 45),
            intArrayOf(0, 128, 0, 255),
        )
    }

    /** 失败：汇出无日志、切回失败。两下重。 */
    fun error(context: Context) {
        vibrateWaveform(
            context,
            longArrayOf(0, 60, 80, 60),
            intArrayOf(0, 255, 0, 255),
        )
    }

    private fun vibrator(context: Context): Vibrator? {
        if (!hapticsEnabled(context)) return null
        val vibrator =
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return null
        if (!vibrator.hasVibrator()) return null
        return vibrator
    }

    private fun hapticsEnabled(context: Context): Boolean = runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.HAPTIC_FEEDBACK_ENABLED,
            1,
        ) == 1
    }.getOrDefault(true)

    private fun vibrateOneShot(context: Context, millis: Long, amplitude: Int) {
        runCatching {
            val vibrator = vibrator(context) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(millis, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(millis)
            }
        }
    }

    private fun vibratePredefined(context: Context, effectId: Int) {
        runCatching {
            val vibrator = vibrator(context) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(effectId))
            } else {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            }
        }
    }

    private fun vibrateWaveform(context: Context, timings: LongArray, amplitudes: IntArray) {
        runCatching {
            val vibrator = vibrator(context) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings.sum())
            }
        }
    }
}
