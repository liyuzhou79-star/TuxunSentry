package com.tuxunsentry.android

import com.tuxunsentry.android.logic.StorageScanner
import com.tuxunsentry.android.logic.UsbClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class StorageScannerTest {

    @Test
    fun parseFileSystemFindsMountPoint() {
        val mounts = "/dev/block/sda1 /storage/1234-ABCD exfat rw,dirsync 0 0\n" +
            "/dev/block/sdb /storage/emulated vfat rw 0 0\n"
        assertEquals("exfat", StorageScanner.parseFileSystem(mounts, "/storage/1234-ABCD"))
        assertEquals("vfat", StorageScanner.parseFileSystem(mounts, "/storage/emulated"))
        assertEquals("", StorageScanner.parseFileSystem(mounts, "/storage/NOPE"))
    }

    @Test
    fun listPreviewDirsFirstAndCaps() {
        val root = Files.createTempDirectory("sentry-otg").toFile()
        File(root, "zebra.txt").writeText("z")
        File(root, "apple.txt").writeText("a")
        File(root, "Docs").mkdir()
        File(root, "Docs/inner.txt").writeText("i")
        val (entries, truncated) = StorageScanner.listPreview(root)
        assertFalse(truncated)
        // 深度优先：文件夹在前，文件按名字排，进文件夹立刻扫第二层。
        assertEquals("Docs", entries[0].name)
        assertTrue(entries[0].isDir)
        assertEquals("Docs/inner.txt", entries[1].name)
        assertEquals("apple.txt", entries[2].name)
        assertEquals("zebra.txt", entries[3].name)
    }

    @Test
    fun listPreviewCapsAtMaxEntries() {
        val root = Files.createTempDirectory("sentry-otg").toFile()
        for (i in 1..5) File(root, "f$i.txt").writeText("x")
        val (entries, truncated) = StorageScanner.listPreview(root, maxEntries = 3)
        assertEquals(3, entries.size)
        assertTrue(truncated)
    }

    @Test
    fun formatSizeUnits() {
        assertEquals("512 B", StorageScanner.formatSize(512))
        assertEquals("2.0 KB", StorageScanner.formatSize(2048))
        assertEquals("3.5 MB", StorageScanner.formatSize(3_670_016))
        assertEquals("1.5 GB", StorageScanner.formatSize(1_610_612_736))
    }

    @Test
    fun volumeRootFromAppDir() {
        // 用真实临时目录搭一条 /storage/<卷名>/Android/data/... 路径。
        val base = Files.createTempDirectory("sentry-vol").toFile()
        val appDir = File(base, "1234-ABCD/Android/data/com.tuxunsentry.android/files")
        appDir.mkdirs()
        val root = StorageScanner.volumeRootFromAppDir(appDir)
        assertEquals(File(base, "1234-ABCD").absolutePath, root?.absolutePath)
        // 没有 Android 一段的路径截不出卷根。
        assertNull(StorageScanner.volumeRootFromAppDir(File("/storage/1234-ABCD")))
    }

    @Test
    fun capabilityTextChargingOnly() {
        val extras = UsbClassifier.UsbStateExtras(connected = true, configured = true)
        assertEquals("仅充电，不传数据", UsbClassifier.capabilityText(extras))
    }

    @Test
    fun capabilityTextListsEveryFunction() {
        val extras = UsbClassifier.UsbStateExtras(
            connected = true,
            configured = true,
            mtp = true,
            ptp = true,
            adb = true,
            rndis = true,
        )
        assertEquals("能传文件、能传照片、能调试、能当网卡", UsbClassifier.capabilityText(extras))
    }

    @Test
    fun capabilityTextDisconnectedIsEmpty() {
        val extras = UsbClassifier.UsbStateExtras(connected = false, configured = false)
        assertEquals("", UsbClassifier.capabilityText(extras))
    }

    @Test
    fun onboardingDefaultsToNotDone() {
        val store = com.tuxunsentry.android.logic.SettingsStore(MemoryPrefs())
        assertFalse(store.isOnboardingDone())
        store.setOnboardingDone()
        assertTrue(store.isOnboardingDone())
    }
}
