package com.tuxunsentry.android.service

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

/**
 * Shizuku 辅通道（dev.rikka.shizuku:api/provider 13.1.5，
 * 2026-12-05 当天 Maven Central 最新稳定版）。
 *
 * 只做两件事：①看 Shizuku 在不在、能不能用；②切回仅充电时
 * 优先走 shell 命令 `svc usb setFunctions`（不带参数 = 仅充电，
 * AOSP 原文："If function is blank, sets to charging."）。
 * 没有 Shizuku、没运行、没授权，任何一步不行都落回原来的
 * 无障碍路线，绝不强制、不卡人。
 */
object ShizukuHelper {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    enum class Status { NOT_INSTALLED, NOT_RUNNING, NO_PERMISSION, READY }

    fun status(context: Context): Status {
        return runCatching {
            if (!Shizuku.pingBinder()) {
                return if (isShizukuAppInstalled(context)) Status.NOT_RUNNING
                else Status.NOT_INSTALLED
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                Status.READY
            } else {
                Status.NO_PERMISSION
            }
        }.getOrDefault(Status.NOT_INSTALLED)
    }

    private fun isShizukuAppInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        }.getOrDefault(false)
    }

    /** Shell（uid 2000）还是 Root（uid 0）：只在 READY 时读得到。 */
    fun modeLabel(context: Context): String {
        return runCatching {
            if (status(context) != Status.READY) return ""
            when (Shizuku.getUid()) {
                0 -> "Root"
                else -> "Shell"
            }
        }.getOrDefault("")
    }

    /** 向 Shizuku 申请授权：弹 Shizuku 自家的授权框，用户回来后
     * MainActivity 的 ON_RESUME 会刷新状态，不用额外监听。 */
    fun requestPermission() {
        runCatching { Shizuku.requestPermission(0) }
    }

    /** 打开 Shizuku 管理 App（让用户去启动服务）。 */
    fun openShizukuApp(context: Context): Boolean {
        return runCatching {
            val intent = context.packageManager
                .getLaunchIntentForPackage(SHIZUKU_PACKAGE) ?: return false
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /**
     * 走 Shizuku shell 跑 `svc usb setFunctions`（不带参数 = 仅充电）。
     * 5 秒没跑完就当失败，调用方落回无障碍路线。
     *
     * 注意：`Shizuku.newProcess()` 在 api 13.1.5 里是 private
     *（上游注明"planned to be removed from Shizuku API 14"），
     * 所以直接走公开的 AIDL 接口：`Shizuku.getBinder()` 是 public，
     * `moe.shizuku.server.IShizukuService.newProcess()` 返回
     * `IRemoteProcess`，上面有 waitForTimeout/exitValue。
     * `ShizukuRemoteProcess` 的构造器是包私有的，用不上也
     * 不需要——直接调 IRemoteProcess 的方法即可。
     */
    fun switchToChargingOnly(): Boolean {
        return runCatching {
            val binder = Shizuku.getBinder() ?: return false
            val service = moe.shizuku.server.IShizukuService.Stub
                .asInterface(binder)
            val remote = service.newProcess(
                arrayOf("svc", "usb", "setFunctions"),
                null,
                null,
            ) ?: return false
            val finished = remote.waitForTimeout(
                5,
                TimeUnit.SECONDS.toString(),
            )
            if (!finished) {
                remote.destroy()
                return false
            }
            remote.exitValue() == 0
        }.getOrDefault(false)
    }
}
