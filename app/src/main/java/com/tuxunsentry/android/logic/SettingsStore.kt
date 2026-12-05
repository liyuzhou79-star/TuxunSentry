package com.tuxunsentry.android.logic

/** 设置的读写口：Android 侧用 SharedPreferences 实现，单测用内存实现。 */
interface Prefs {
    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getStringSet(key: String): Set<String>
    fun putStringSet(key: String, value: Set<String>)
    // v0.1.3 主题设置用：老实现（单测里的 MemoryPrefs）不重写也能编，
    // 默认返回缺省值；Android 侧 SharedPrefs 必须重写这两个。
    fun getString(key: String, default: String): String = default
    fun putString(key: String, value: String) {}
}

data class SentrySettings(
    val autoAllowCharging: Boolean = true,
    val rememberAllowedDevices: Boolean = true,
    val publicChargingReminder: Boolean = true,
    val autoSwitchOnLock: Boolean = true,
    /** 储存日志：关掉后不再保存崩溃记录和切换日志，也不再自动复制到剪贴板。 */
    val storeLogs: Boolean = true,
    /** 主题模式：system（追随系统）/ light（浅色）/ dark（深色）。 */
    val themeMode: String = "system",
    /** AMOLED：深色下底和卡片变纯黑；浅色下无视觉变化。 */
    val amoled: Boolean = false,
    /** 动态颜色：Android 12+ 用系统取色，12 以下忽略。 */
    val dynamicColor: Boolean = true,
    /** 悬浮底栏：开＝底部悬浮胶囊导航栏，关＝整宽贴底旧式底栏。 */
    val floatingNav: Boolean = true,
    /** 模糊效果：开＝胶囊栏半透明，关＝实色。 */
    val blur: Boolean = true,
    /** 调色盘：tonal_spot / vibrant / expressive。 */
    val palette: String = "tonal_spot",
)

class SettingsStore(private val prefs: Prefs) {

    fun load(): SentrySettings = SentrySettings(
        autoAllowCharging = prefs.getBoolean(KEY_AUTO_ALLOW_CHARGING, true),
        rememberAllowedDevices = prefs.getBoolean(KEY_REMEMBER_ALLOWED, true),
        publicChargingReminder = prefs.getBoolean(KEY_PUBLIC_REMINDER, true),
        autoSwitchOnLock = prefs.getBoolean(KEY_AUTO_SWITCH_LOCK, true),
        storeLogs = prefs.getBoolean(KEY_STORE_LOGS, true),
        themeMode = prefs.getString(KEY_THEME_MODE, "system"),
        amoled = prefs.getBoolean(KEY_AMOLED, false),
        dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, true),
        floatingNav = prefs.getBoolean(KEY_FLOATING_NAV, true),
        blur = prefs.getBoolean(KEY_BLUR, true),
        palette = prefs.getString(KEY_PALETTE, "tonal_spot"),
    )

    fun save(settings: SentrySettings) {
        prefs.putBoolean(KEY_AUTO_ALLOW_CHARGING, settings.autoAllowCharging)
        prefs.putBoolean(KEY_REMEMBER_ALLOWED, settings.rememberAllowedDevices)
        prefs.putBoolean(KEY_PUBLIC_REMINDER, settings.publicChargingReminder)
        prefs.putBoolean(KEY_AUTO_SWITCH_LOCK, settings.autoSwitchOnLock)
        prefs.putBoolean(KEY_STORE_LOGS, settings.storeLogs)
        prefs.putString(KEY_THEME_MODE, settings.themeMode)
        prefs.putBoolean(KEY_AMOLED, settings.amoled)
        prefs.putBoolean(KEY_DYNAMIC_COLOR, settings.dynamicColor)
        prefs.putBoolean(KEY_FLOATING_NAV, settings.floatingNav)
        prefs.putBoolean(KEY_BLUR, settings.blur)
        prefs.putString(KEY_PALETTE, settings.palette)
    }

    fun trustedDeviceKeys(): Set<String> = prefs.getStringSet(KEY_TRUSTED_DEVICES)

    fun trustDevice(key: String) {
        prefs.putStringSet(KEY_TRUSTED_DEVICES, trustedDeviceKeys() + key)
    }

    fun forgetDevice(key: String) {
        prefs.putStringSet(KEY_TRUSTED_DEVICES, trustedDeviceKeys() - key)
    }

    fun isOnboardingDone(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingDone() {
        prefs.putBoolean(KEY_ONBOARDING_DONE, true)
    }

    companion object {
        const val KEY_AUTO_ALLOW_CHARGING = "auto_allow_charging"
        const val KEY_REMEMBER_ALLOWED = "remember_allowed_devices"
        const val KEY_PUBLIC_REMINDER = "public_charging_reminder"
        const val KEY_AUTO_SWITCH_LOCK = "auto_switch_on_lock"
        const val KEY_STORE_LOGS = "store_logs"
        const val KEY_TRUSTED_DEVICES = "trusted_devices"
        const val KEY_ONBOARDING_DONE = "onboarding_done"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_AMOLED = "theme_amoled"
        const val KEY_DYNAMIC_COLOR = "theme_dynamic_color"
        const val KEY_FLOATING_NAV = "theme_floating_nav"
        const val KEY_BLUR = "theme_blur"
        const val KEY_PALETTE = "theme_palette"
    }
}
