package com.tuxunsentry.android.logic

import android.content.Context
import java.io.File

/**
 * 切换日志：App 私有目录 switch_log.txt，只留最后 50 行。
 * 无障碍自动点和 Shizuku shell 通道共用这一份日志，不做两套。
 * 设置里「储存日志」关掉就不写（调用方先查开关）。
 */
object SwitchLog {
    private const val FILE = "switch_log.txt"
    private const val MAX_LINES = 50

    fun append(context: Context, line: String) {
        runCatching {
            val file = File(context.filesDir, FILE)
            val old = if (file.exists()) file.readText() else ""
            val lines = (old.lines() + "${System.currentTimeMillis()} $line")
                .takeLast(MAX_LINES)
            file.writeText(lines.joinToString("\n"))
        }
    }

    fun readAll(context: Context): String {
        return runCatching {
            val file = File(context.filesDir, FILE)
            if (file.exists()) file.readText() else ""
        }.getOrDefault("")
    }
}
