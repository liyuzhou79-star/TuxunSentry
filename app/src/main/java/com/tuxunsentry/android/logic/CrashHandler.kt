package com.tuxunsentry.android.logic

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import com.tuxunsentry.android.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 崩溃自动复制到剪贴板（v0.1.1）：
 * 抓到未捕获异常就把版本、机型、安卓版本、时间、堆栈写进
 * filesDir/crash-logs/last-crash.txt，同时自动复制全文到剪贴板，
 * 再交回默认 handler 让系统正常报崩溃。
 * 下次启动若有未看过的崩溃记录，自动再复制一次，主页顶部给提示。
 */
object CrashHandler {
    private const val DIR = "crash-logs"
    private const val FILE = "last-crash.txt"
    private const val UNSEEN = "unseen"

    /** 关于页「储存日志」开关：关掉就不落盘、不自动复制、不留未看标记。 */
    fun isStoreLogsEnabled(context: Context): Boolean {
        return runCatching {
            context.getSharedPreferences("sentry", Context.MODE_PRIVATE)
                .getBoolean(SettingsStore.KEY_STORE_LOGS, true)
        }.getOrDefault(true)
    }

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            runCatching {
                if (!isStoreLogsEnabled(appContext)) return@runCatching
                val report = buildReport(
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                    model = Build.MODEL,
                    manufacturer = Build.MANUFACTURER,
                    androidVersion = Build.VERSION.RELEASE,
                    sdkInt = Build.VERSION.SDK_INT,
                    timeMillis = System.currentTimeMillis(),
                    throwable = e,
                )
                writeReport(appContext, report)
                copyToClipboard(appContext, report)
                markUnseen(appContext)
            }
            if (previous != null) {
                previous.uncaughtException(thread, e)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
            }
        }
    }

    /** 纯函数：拼崩溃报告文本，可单测。 */
    fun buildReport(
        versionName: String,
        versionCode: Int,
        model: String,
        manufacturer: String,
        androidVersion: String,
        sdkInt: Int,
        timeMillis: Long,
        throwable: Throwable,
    ): String {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            .format(Date(timeMillis))
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        return "USB哨兵 $versionName ($versionCode)\n" +
            "机型：$manufacturer $model\n" +
            "安卓：$androidVersion (API $sdkInt)\n" +
            "时间：$time\n" +
            "---\n" +
            sw.toString()
    }

    private fun crashDir(context: Context): File =
        File(context.filesDir, DIR).apply { if (!exists()) mkdirs() }

    private fun writeReport(context: Context, report: String) {
        runCatching { File(crashDir(context), FILE).writeText(report) }
    }

    fun readLastCrash(context: Context): String? {
        return runCatching {
            val file = File(File(context.filesDir, DIR), FILE)
            if (file.exists()) file.readText() else null
        }.getOrNull()
    }

    fun hasUnseenCrash(context: Context): Boolean {
        val dir = File(context.filesDir, DIR)
        return File(dir, FILE).exists() && File(dir, UNSEEN).exists()
    }

    fun markUnseen(context: Context) {
        runCatching { File(crashDir(context), UNSEEN).writeText("1") }
    }

    fun markCrashSeen(context: Context) {
        runCatching { File(File(context.filesDir, DIR), UNSEEN).delete() }
    }

    fun copyToClipboard(context: Context, text: String): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("USB哨兵崩溃记录", text))
            true
        }.getOrDefault(false)
    }

    /** 下次启动：有未看过的崩溃记录就再复制一次，返回是否要给提示。 */
    fun checkUnseenAndRecopy(context: Context): Boolean {
        if (!hasUnseenCrash(context)) return false
        val report = readLastCrash(context) ?: return false
        copyToClipboard(context, report)
        return true
    }

    fun copyLastCrashToClipboard(context: Context): Boolean {
        val report = readLastCrash(context) ?: return false
        return copyToClipboard(context, report)
    }
}
