package com.tuxunsentry.android.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tuxunsentry.android.MainActivity
import com.tuxunsentry.android.R
import com.tuxunsentry.android.logic.Strings

/**
 * 通知口径（2026-12-05 14:00 定稿，「仅充电不打扰」作废）：
 * 哪怕只是普通充电口，插线就弹一条通知，写清这个 USB 能干啥
 * （仅充电 / 能传文件 / 能传照片 / 能调试 / 能当网卡）+ 电流、
 * 电压、功率、插线时间、厂商；点通知进主页；可疑的通知变红。
 * 拔线就撤掉这条通知。
 */
object NotificationHelper {
    private const val CHANNEL_ID = "sentry_watch"
    private const val ID_WATCH = 1
    private const val ID_SWITCH_FAILED = 3
    private const val ID_PLUGGED = 5

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "USB哨兵",
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    fun watchNotification(context: Context): android.app.Notification {
        createChannel(context)
        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sentry)
            .setContentTitle(Strings.watchingNotification)
            .setContentText(Strings.statusNotConnectedBody)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    private fun canNotify(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /**
     * 插线通知：每次插线都弹一条。
     * @param title 标题（可疑时直接写「可疑设备」）
     * @param lines 内容行：用途、电流电压功率、插线时间、厂商、公共充电提醒
     * @param suspicious 可疑时整条通知变红（小图标染红 + 高优先级）
     */
    fun notifyPlugged(
        context: Context,
        title: String,
        lines: List<String>,
        suspicious: Boolean,
    ) {
        if (!canNotify(context)) return
        createChannel(context)
        val text = lines.joinToString("\n")
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sentry)
            .setContentTitle(if (suspicious) Strings.pluggedSuspiciousTitle else title)
            .setContentText(lines.firstOrNull() ?: Strings.pluggedHint)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(false)
            .setOngoing(true)
        if (suspicious) {
            builder.setColor(Color.RED)
            builder.setPriority(NotificationCompat.PRIORITY_HIGH)
        }
        NotificationManagerCompat.from(context).notify(ID_PLUGGED, builder.build())
    }

    fun cancelPlugged(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_PLUGGED)
    }

    fun notifySwitchFailed(context: Context) {
        if (!canNotify(context)) return
        createChannel(context)
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sentry)
            .setContentTitle(Strings.switchFailedShort)
            .setContentText(Strings.switchFailed)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_SWITCH_FAILED, n)
    }
}
