package com.tuxunsentry.android

import com.tuxunsentry.android.logic.CrashHandler
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashHandlerTest {

    @Test
    fun buildReport_containsVersionDeviceAndStack() {
        val cause = RuntimeException("boom")
        val report = CrashHandler.buildReport(
            versionName = "0.1.1",
            versionCode = 2,
            model = "MEIZU 20",
            manufacturer = "Meizu",
            androidVersion = "14",
            sdkInt = 34,
            timeMillis = 1764940000000L,
            throwable = cause,
        )
        assertTrue(report.contains("USB哨兵 0.1.1 (2)"))
        assertTrue(report.contains("Meizu MEIZU 20"))
        assertTrue(report.contains("14 (API 34)"))
        assertTrue(report.contains("java.lang.RuntimeException: boom"))
        assertTrue(report.contains("CrashHandlerTest"))
    }
}
