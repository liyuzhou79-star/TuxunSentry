package com.tuxunsentry.android.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import com.tuxunsentry.android.logic.VibrationHelper
import com.tuxunsentry.android.model.Detection
import com.tuxunsentry.android.ui.ConfirmCard
import com.tuxunsentry.android.ui.TuxunSentryTheme

/** 悬浮窗没有 Activity，给它一个最小的 LifecycleOwner。 */
private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    init {
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun destroy() {
        registry.currentState = Lifecycle.State.DESTROYED
    }
}

/**
 * 悬浮确认窗：系统级悬浮窗里的确认卡。
 * 动效走 M3 Expressive MotionScheme：卡片用默认空间弹簧从下往上
 * 进入、带一点缩放，收起用快速弹簧缩小淡出。没有悬浮窗权限时
 * 不弹，改为只发通知。
 */
object OverlayManager {
    private var view: ComposeView? = null
    private var owner: OverlayLifecycleOwner? = null
    private var visible by mutableStateOf(false)
    private var current: Detection? by mutableStateOf(null)

    fun canDrawOverlays(context: Context): Boolean =
        Settings.canDrawOverlays(context)

    fun show(context: Context, detection: Detection) {
        if (!canDrawOverlays(context)) return
        current = detection
        // 确认窗弹出：系统短震一次。
        VibrationHelper.vibrateOnce(context.applicationContext)
        val appContext = context.applicationContext
        if (view == null) {
            val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val overlayOwner = OverlayLifecycleOwner()
            owner = overlayOwner
            val composeView = ComposeView(appContext).apply {
                setViewTreeLifecycleOwner(overlayOwner)
                setViewTreeSavedStateRegistryOwner(overlayOwner)
                setContent {
                    TuxunSentryTheme(settings = SentryState.settingsStore.load()) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // 遮罩：确认卡不能直接浮在别的 App 上，要有一层分隔。
                            // 只遮光不挡触摸（窗口本身 FLAG_NOT_TOUCH_MODAL）。
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.45f)),
                            )
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = androidx.compose.ui.Alignment.Center,
                            ) {
                            val motionScheme = MaterialTheme.motionScheme
                            AnimatedVisibility(
                                visible = visible,
                                enter = slideInVertically(
                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                    initialOffsetY = { it / 2 },
                                ) + scaleIn(
                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                    initialScale = 0.88f,
                                ) + fadeIn(animationSpec = motionScheme.defaultEffectsSpec()),
                                exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                                    scaleOut(
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                        targetScale = 0.94f,
                                    ) + slideOutVertically(
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                        targetOffsetY = { it / 4 },
                                    ),
                            ) {
                                val det = current
                                if (det != null) {
                                    ConfirmCard(
                                        detection = det,
                                        isOtg = SentryState.pending.value?.isOtg == true,
                                        otgKindLabel = SentryState.pending.value?.otgKindLabel ?: "",
                                        busy = SentryState.switchingBack.value,
                                        onAllow = { SentryState.allowPending(appContext) },
                                        onDeny = { SentryState.denyPending(appContext) },
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT,
            ).apply { gravity = Gravity.CENTER }
            try {
                wm.addView(composeView, params)
                view = composeView
            } catch (_: Exception) {
                return
            }
        }
        visible = true
    }

    fun hide(context: Context) {
        visible = false
        val v = view ?: return
        view = null
        owner?.destroy()
        owner = null
        try {
            val wm = context.applicationContext
                .getSystemService(Context.WINDOW_SERVICE) as WindowManager
            wm.removeViewImmediate(v)
        } catch (_: Exception) {
            // 窗已经没了就不用管。
        }
    }
}
