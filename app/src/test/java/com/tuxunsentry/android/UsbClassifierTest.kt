package com.tuxunsentry.android

import com.tuxunsentry.android.logic.UsbClassifier
import com.tuxunsentry.android.model.OtgDeviceInfo
import com.tuxunsentry.android.model.SuspicionReason
import com.tuxunsentry.android.model.UsbMode
import com.tuxunsentry.android.model.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsbClassifierTest {

    private fun extras(
        connected: Boolean = true,
        mtp: Boolean = false,
        ptp: Boolean = false,
        adb: Boolean = false,
        rndis: Boolean = false,
    ) = UsbClassifier.UsbStateExtras(
        connected = connected,
        configured = connected,
        mtp = mtp,
        ptp = ptp,
        adb = adb,
        rndis = rndis,
    )

    @Test
    fun disconnectedIsSafe() {
        val det = UsbClassifier.classifyDeviceMode(
            extras(connected = false), screenLocked = false, firstDataSighting = false,
        )
        assertEquals(UsbMode.DISCONNECTED, det.mode)
        assertEquals(Verdict.SAFE, det.verdict)
    }

    @Test
    fun chargingOnlyPassesSilently() {
        val det = UsbClassifier.classifyDeviceMode(
            extras(), screenLocked = false, firstDataSighting = false,
        )
        assertEquals(UsbMode.CHARGING_ONLY, det.mode)
        assertEquals(Verdict.SAFE, det.verdict)
        assertTrue(det.reasons.isEmpty())
    }

    @Test
    fun mtpOnFirstSightingIsSuspicious() {
        val det = UsbClassifier.classifyDeviceMode(
            extras(mtp = true), screenLocked = false, firstDataSighting = true,
        )
        assertEquals(UsbMode.FILE_TRANSFER, det.mode)
        assertEquals(Verdict.SUSPICIOUS, det.verdict)
        assertTrue(det.reasons.contains(SuspicionReason.CHARGER_WANTS_DATA))
    }

    @Test
    fun mtpAfterUserActionOnlyNeedsConfirm() {
        val det = UsbClassifier.classifyDeviceMode(
            extras(mtp = true), screenLocked = false, firstDataSighting = false,
        )
        assertEquals(UsbMode.FILE_TRANSFER, det.mode)
        assertEquals(Verdict.NEEDS_CONFIRM, det.verdict)
    }

    @Test
    fun dataWhileLockedIsSuspicious() {
        val det = UsbClassifier.classifyDeviceMode(
            extras(ptp = true), screenLocked = true, firstDataSighting = false,
        )
        assertEquals(UsbMode.PHOTO_TRANSFER, det.mode)
        assertEquals(Verdict.SUSPICIOUS, det.verdict)
        assertTrue(det.reasons.contains(SuspicionReason.LOCKED_DATA_REQUEST))
    }

    @Test
    fun rndisIsFakeNetwork() {
        val det = UsbClassifier.classifyDeviceMode(
            extras(rndis = true), screenLocked = false, firstDataSighting = false,
        )
        assertEquals(UsbMode.NETWORK_SHARE, det.mode)
        assertEquals(Verdict.SUSPICIOUS, det.verdict)
        assertTrue(det.reasons.contains(SuspicionReason.FAKE_NETWORK))
    }

    @Test
    fun adbModeDetected() {
        val det = UsbClassifier.classifyDeviceMode(
            extras(adb = true), screenLocked = false, firstDataSighting = false,
        )
        assertEquals(UsbMode.ADB_DEBUG, det.mode)
        assertEquals(Verdict.NEEDS_CONFIRM, det.verdict)
    }

    @Test
    fun mtpPlusAdbIsMixed() {
        val det = UsbClassifier.classifyDeviceMode(
            extras(mtp = true, adb = true), screenLocked = false, firstDataSighting = false,
        )
        assertEquals(UsbMode.MIXED, det.mode)
        assertEquals(Verdict.NEEDS_CONFIRM, det.verdict)
    }

    private fun otg(
        vendorId: Int = 0x1234,
        productId: Int = 0x5678,
        interfaces: List<Triple<Int, Int, Int>>,
        vendorName: String? = "Vendor",
        productName: String? = "Product",
    ) = OtgDeviceInfo(
        vendorId = vendorId,
        productId = productId,
        vendorName = vendorName,
        productName = productName,
        deviceClass = 0,
        interfaces = interfaces,
    )

    @Test
    fun otgStorageNeedsConfirm() {
        val cls = UsbClassifier.classifyOtg(
            otg(interfaces = listOf(Triple(8, 6, 80))), seenBefore = false,
        )
        assertEquals(com.tuxunsentry.android.model.OtgKind.STORAGE, cls.kind)
        assertEquals(Verdict.NEEDS_CONFIRM, cls.verdict)
    }

    @Test
    fun otgKeyboardIsSuspicious() {
        val cls = UsbClassifier.classifyOtg(
            otg(interfaces = listOf(Triple(3, 1, 1))), seenBefore = false,
        )
        assertEquals(com.tuxunsentry.android.model.OtgKind.KEYBOARD, cls.kind)
        assertEquals(Verdict.SUSPICIOUS, cls.verdict)
        assertTrue(cls.reasons.contains(SuspicionReason.HID_KEYBOARD))
    }

    @Test
    fun otgMouseFirstTimeIsWarning() {
        val cls = UsbClassifier.classifyOtg(
            otg(interfaces = listOf(Triple(3, 1, 2))), seenBefore = false,
        )
        assertEquals(com.tuxunsentry.android.model.OtgKind.MOUSE, cls.kind)
        assertEquals(Verdict.WARNING, cls.verdict)
        assertTrue(cls.reasons.contains(SuspicionReason.FIRST_TIME_HID))
    }

    @Test
    fun otgRndisIsFakeNetwork() {
        val cls = UsbClassifier.classifyOtg(
            otg(interfaces = listOf(Triple(224, 1, 3))), seenBefore = false,
        )
        assertEquals(com.tuxunsentry.android.model.OtgKind.NETWORK, cls.kind)
        assertEquals(Verdict.SUSPICIOUS, cls.verdict)
        assertTrue(cls.reasons.contains(SuspicionReason.FAKE_NETWORK))
    }

    @Test
    fun otgVendorOnlyIsUnknown() {
        val cls = UsbClassifier.classifyOtg(
            otg(interfaces = listOf(Triple(255, 0, 0))), seenBefore = false,
        )
        assertEquals(com.tuxunsentry.android.model.OtgKind.UNKNOWN, cls.kind)
        assertEquals(Verdict.SUSPICIOUS, cls.verdict)
        assertTrue(cls.reasons.contains(SuspicionReason.UNKNOWN_DEVICE))
    }

    @Test
    fun otgDisplayNameFallsBackToVidPid() {
        val name = UsbClassifier.otgDisplayName(
            otg(interfaces = listOf(Triple(8, 6, 80)), vendorName = null, productName = null),
        )
        assertEquals("USB 设备 1234:5678", name)
    }

    @Test
    fun formatPower() {
        assertEquals("12.0 W · 5.0 V · 2400 mA", UsbClassifier.formatPower(2_400_000, 5000))
        assertEquals("0.0 W · 0.0 V · 0 mA", UsbClassifier.formatPower(0, 0))
    }
}
