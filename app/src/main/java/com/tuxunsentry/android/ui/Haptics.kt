package com.tuxunsentry.android.ui

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.tuxunsentry.android.logic.VibrationHelper

/** 震动语义档位，与 VibrationHelper 的表一一对应。 */
enum class HapticKind {
    Tap,
    Toggle,
    Confirm,
    Reject,
    Success,
    Error,
    LongPress,
}

/**
 * Compose 侧统一震动入口：轻点／切换／确认／拒绝／长按走
 * LocalHapticFeedback（系统震动关了自动不震），成功／失败波形
 * 只有 Vibrator 能做，走 VibrationHelper（内部查系统设置门）。
 */
@Composable
fun rememberHaptics(): (HapticKind) -> Unit {
    val feedback = LocalHapticFeedback.current
    val context = LocalContext.current
    return remember(feedback, context) {
        { kind ->
            when (kind) {
                HapticKind.Tap ->
                    feedback.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                HapticKind.Toggle ->
                    feedback.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                HapticKind.Confirm ->
                    feedback.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                HapticKind.Reject ->
                    feedback.performHapticFeedback(HapticFeedbackConstants.REJECT)
                HapticKind.LongPress ->
                    feedback.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                HapticKind.Success -> VibrationHelper.success(context)
                HapticKind.Error -> VibrationHelper.error(context)
            }
        }
    }
}
