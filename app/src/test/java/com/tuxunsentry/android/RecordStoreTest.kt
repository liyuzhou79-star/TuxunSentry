package com.tuxunsentry.android

import com.tuxunsentry.android.logic.RecordStore
import com.tuxunsentry.android.logic.SettingsStore
import com.tuxunsentry.android.logic.Prefs
import com.tuxunsentry.android.model.RecordResult
import com.tuxunsentry.android.model.UsbEventRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class RecordStoreTest {

    private fun tempStore(): Pair<RecordStore, File> {
        val dir = Files.createTempDirectory("sentry-test").toFile()
        return RecordStore(File(dir, "records.json")) to dir
    }

    private fun record(id: Long, time: Long) = UsbEventRecord(
        id = id,
        timeMillis = time,
        deviceName = "USB 设备",
        modeLabel = "传文件",
        result = RecordResult.ALLOWED,
        suspicious = false,
        detailLines = listOf("厂商" to "Acme"),
    )

    @Test
    fun roundTripKeepsDetailLines() {
        val (store, _) = tempStore()
        store.add(record(1, 1000))
        val loaded = store.load()
        assertEquals(1, loaded.size)
        assertEquals("USB 设备", loaded[0].deviceName)
        assertEquals(listOf("厂商" to "Acme"), loaded[0].detailLines)
    }

    @Test
    fun newestFirst() {
        val (store, _) = tempStore()
        store.add(record(1, 1000))
        store.add(record(2, 3000))
        store.add(record(3, 2000))
        assertEquals(listOf(3000L, 2000L, 1000L), store.load().map { it.timeMillis })
    }

    @Test
    fun clearEmpties() {
        val (store, _) = tempStore()
        store.add(record(1, 1000))
        store.clear()
        assertTrue(store.load().isEmpty())
    }

    @Test
    fun capsAt500() {
        val (store, _) = tempStore()
        for (i in 1..501) store.add(record(i.toLong(), i.toLong()))
        val loaded = store.load()
        assertEquals(500, loaded.size)
        assertEquals(501L, loaded.first().timeMillis)
        assertFalse(loaded.any { it.timeMillis == 1L })
    }

    @Test
    fun corruptFileLoadsEmpty() {
        val dir = Files.createTempDirectory("sentry-test").toFile()
        val file = File(dir, "records.json")
        file.writeText("{not json")
        assertTrue(RecordStore(file).load().isEmpty())
    }
}

class MemoryPrefs : Prefs {
    val booleans = mutableMapOf<String, Boolean>()
    val sets = mutableMapOf<String, Set<String>>()
    override fun getBoolean(key: String, default: Boolean): Boolean = booleans[key] ?: default
    override fun putBoolean(key: String, value: Boolean) { booleans[key] = value }
    override fun getStringSet(key: String): Set<String> = sets[key] ?: emptySet()
    override fun putStringSet(key: String, value: Set<String>) { sets[key] = value }
}

class SettingsStoreTest {
    @Test
    fun defaultsAreAllOn() {
        val settings = SettingsStore(MemoryPrefs()).load()
        assertTrue(settings.autoAllowCharging)
        assertTrue(settings.rememberAllowedDevices)
        assertTrue(settings.publicChargingReminder)
        assertTrue(settings.autoSwitchOnLock)
    }

    @Test
    fun saveAndLoadRoundTrip() {
        val store = SettingsStore(MemoryPrefs())
        val saved = store.load().copy(autoAllowCharging = false, autoSwitchOnLock = false)
        store.save(saved)
        assertEquals(saved, store.load())
    }

    @Test
    fun trustAndForgetDevice() {
        val store = SettingsStore(MemoryPrefs())
        store.trustDevice("1234:5678")
        assertTrue(store.trustedDeviceKeys().contains("1234:5678"))
        store.forgetDevice("1234:5678")
        assertFalse(store.trustedDeviceKeys().contains("1234:5678"))
    }
}
