package com.otgflashtool.app.usb

import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import java.util.concurrent.ConcurrentHashMap

enum class DetectedProtocol {
    DOWNLOAD_MODE,
    SAMSUNG_AT_MODEM,
    ADB,
    FASTBOOT,
    EDL_9008,
    MTK_BROM,
    SONY_FLASHMODE,
    LG_LAF,
    UNISOC_DOWNLOAD,
    UART_SERIAL,
    MTP_ONLY,
    USB_MASS_STORAGE,
    UNKNOWN
}

data class UsbDriverProfile(
    val vendorName: String,
    val driverLabel: String
)

data class DynamicUsbDriverRule(
    val vendorId: Int,
    val productId: Int,
    val vendorName: String,
    val driverLabel: String,
    val protocolHint: DetectedProtocol? = null
)

object UsbDriverRegistry {
    private val dynamicVendorNames = ConcurrentHashMap<Int, String>()
    private val dynamicPidRules = ConcurrentHashMap<Long, DynamicUsbDriverRule>()

    private fun ruleKey(vid: Int, pid: Int): Long =
        ((vid.toLong() and 0xFFFFL) shl 16) or (pid.toLong() and 0xFFFFL)

    @Synchronized
    fun applyDynamicRules(rules: List<DynamicUsbDriverRule>) {
        dynamicVendorNames.clear()
        dynamicPidRules.clear()
        for (rule in rules) {
            if (rule.vendorName.isNotBlank()) {
                dynamicVendorNames[rule.vendorId] = rule.vendorName
            }
            if (rule.productId > 0) {
                dynamicPidRules[ruleKey(rule.vendorId, rule.productId)] = rule
            }
        }
    }

    fun getDynamicRule(vendorId: Int, productId: Int): DynamicUsbDriverRule? =
        dynamicPidRules[ruleKey(vendorId, productId)]

    fun activeDynamicRuleCount(): Int = dynamicPidRules.size

    private val VENDOR_NAMES = mapOf(
        0x04E8 to "Samsung",
        0x18D1 to "Google / Pixel / AOSP",
        0x05C6 to "Qualcomm",
        0x0E8D to "MediaTek (MTK)",
        0x1782 to "Unisoc / Spreadtrum",
        0x2717 to "Xiaomi / Redmi / POCO",
        0x2A70 to "OnePlus",
        0x22D9 to "OPPO / Realme / OnePlus",
        0x2D95 to "Vivo / iQOO",
        0x12D1 to "Huawei / Honor",
        0x22B8 to "Motorola",
        0x0FCE to "Sony Xperia",
        0x1004 to "LG Electronics",
        0x0BB4 to "HTC",
        0x0B05 to "ASUS / ROG",
        0x17EF to "Lenovo",
        0x19D2 to "ZTE / Nubia / RedMagic",
        0x0489 to "Nokia / Foxconn",
        0x2E04 to "Nokia / HMD Global",
        0x2B0E to "Nothing / CMF",
        0x2AE5 to "Fairphone",
        0x2A45 to "Meizu",
        0x2E17 to "Nothing / Essential",
        0x1BBB to "TCL / Alcatel / BlackBerry",
        0x3377 to "Transsion (Infinix / Tecno / itel)",
        0x04DD to "Sharp",
        0x0502 to "Acer",
        0x0482 to "Kyocera",
        0x2207 to "Rockchip",
        0x1F3A to "Allwinner",
        0x0955 to "NVIDIA",
        0x8087 to "Intel Android",
        0x1D6B to "Linux USB Gadget",
        // Common USB Flash Drives & Card Readers
        0x054C to "Sony",
        0x0781 to "SanDisk",
        0x0951 to "Kingston",
        0x8564 to "Transcend",
        0x154B to "PNY",
        0x05DC to "Lexar",
        0x125F to "ADATA",
        0x058F to "Alcor / Generic Flash",
        0x090C to "Silicon Motion Flash",
        0x13FE to "Phison Flash",
        0x18A5 to "Verbatim",
        // USB-Serial UART Repair Adapters (Androfus / Hardware Serial Console)
        0x0403 to "FTDI USB-Serial UART",
        0x10C4 to "Silicon Labs CP210x UART",
        0x1A86 to "WCH CH340/CH341 USB-Serial",
        0x067B to "Prolific PL2303 USB-Serial"
    )

    fun getVendorDisplayName(vendorId: Int): String =
        dynamicVendorNames[vendorId] ?: VENDOR_NAMES[vendorId] ?: "Android USB"

    fun identify(device: UsbDevice, protocol: DetectedProtocol): UsbDriverProfile {
        val vid = device.vendorId
        val pid = device.productId
        val dynamicRule = dynamicPidRules[ruleKey(vid, pid)]
        val vendor = dynamicRule?.vendorName?.takeIf { it.isNotBlank() }
            ?: dynamicVendorNames[vid]
            ?: VENDOR_NAMES[vid]
            ?: "Android USB"

        if (dynamicRule != null &&
            dynamicRule.driverLabel.isNotBlank() &&
            (dynamicRule.protocolHint == null || dynamicRule.protocolHint == protocol)
        ) {
            return UsbDriverProfile(vendorName = vendor, driverLabel = dynamicRule.driverLabel)
        }

        val label = when {
            vid == 0x04E8 && protocol == DetectedProtocol.DOWNLOAD_MODE ->
                "Samsung Download Mode / Loke CDC-ACM"
            vid == 0x04E8 && protocol == DetectedProtocol.SAMSUNG_AT_MODEM ->
                "Samsung Composite USB Modem / CSC AT (CDC-ACM)"
            vid == 0x04E8 && protocol == DetectedProtocol.ADB ->
                "Samsung Composite ADB / Recovery + Modem"
            vid == 0x18D1 && pid == 0xD001 ->
                "Google / TWRP ADB Sideload Driver"
            vid == 0x18D1 && pid == 0xD00D ->
                "Google Pixel / Universal Fastbootd Bootloader"
            vid == 0x18D1 && protocol == DetectedProtocol.ADB ->
                "Google / Pixel / AOSP ADB & Recovery Driver"
            vid == 0x22B8 && protocol == DetectedProtocol.FASTBOOT ->
                "Motorola AP Fastboot Flash Mode (S)"
            vid == 0x0FCE && protocol == DetectedProtocol.SONY_FLASHMODE ->
                "Sony Xperia S1 Flashmode (Green LED · 0xADDE)"
            vid == 0x0FCE && protocol == DetectedProtocol.FASTBOOT ->
                "Sony Xperia Fastboot Mode (Blue LED)"
            vid == 0x1004 && protocol == DetectedProtocol.LG_LAF ->
                "LG Download Mode (LAF Firmware Update)"
            vid in setOf(0x2A70, 0x22D9) && protocol == DetectedProtocol.FASTBOOT ->
                "$vendor Fastboot / Bootloader Driver"
            vid == 0x2717 && protocol == DetectedProtocol.FASTBOOT ->
                "Xiaomi / Redmi / POCO Fastboot Driver"
            vid == 0x2D95 && protocol == DetectedProtocol.FASTBOOT ->
                "Vivo / iQOO Fastboot Bootloader Driver"
            vid in setOf(0x2B0E, 0x2E17) && protocol == DetectedProtocol.FASTBOOT ->
                "Nothing / CMF Fastboot Bootloader Driver"
            vid == 0x0B05 && protocol == DetectedProtocol.FASTBOOT ->
                "ASUS / ROG Fastboot Bootloader Driver"
            vid in setOf(0x0489, 0x2E04) && protocol == DetectedProtocol.FASTBOOT ->
                "Nokia / HMD Fastboot Bootloader Driver"
            vid == 0x0BB4 && protocol == DetectedProtocol.FASTBOOT ->
                "HTC Bootloader / RUU Fastboot Driver"
            vid == 0x19D2 && protocol == DetectedProtocol.FASTBOOT ->
                "ZTE / Nubia / RedMagic Fastboot Driver"
            vid == 0x12D1 && pid == 0x3609 ->
                "Huawei / Honor Kirin USB COM 1.0 (Testpoint / Unbrick)"
            vid == 0x12D1 && protocol == DetectedProtocol.FASTBOOT ->
                "Huawei / Honor Bootloader Fastboot Driver"
            vid == 0x12D1 && protocol == DetectedProtocol.ADB ->
                "Huawei / Honor HDB & ADB Driver"
            vid == 0x12D1 && pid in setOf(0x107E, 0x107F, 0x1051, 0x1052, 0x1038) ->
                "Huawei / Honor HiSuite / Upgrade Service Driver"
            vid == 0x05C6 && pid == 0x9008 ->
                "Qualcomm HS-USB QDLoader 9008 (EDL / Sahara)"
            vid == 0x05C6 && protocol == DetectedProtocol.ADB ->
                "Qualcomm Composite ADB Driver"
            vid == 0x0E8D && pid in setOf(0x0003, 0x2000, 0x2001) ->
                "MediaTek BROM / Preloader VCOM (Infinix/Tecno/Redmi/Oppo)"
            vid == 0x1782 && protocol == DetectedProtocol.UNISOC_DOWNLOAD ->
                "Unisoc / Spreadtrum U2S Download Mode"
            vid == 0x0E8D && protocol == DetectedProtocol.ADB ->
                "MediaTek Composite ADB Driver"
            protocol == DetectedProtocol.ADB ->
                "$vendor ADB Interface Driver"
            protocol == DetectedProtocol.FASTBOOT ->
                "$vendor Fastboot Bootloader Driver"
            protocol == DetectedProtocol.DOWNLOAD_MODE ->
                "$vendor Download Mode Driver"
            protocol == DetectedProtocol.UART_SERIAL ->
                "$vendor UART Serial Console Bridge"
            protocol == DetectedProtocol.USB_MASS_STORAGE ->
                "$vendor USB Mass Storage (Flash Drive / Card Reader)"
            protocol == DetectedProtocol.MTP_ONLY ->
                "$vendor MTP / PTP (USB Debugging Disabled)"
            else -> "$vendor USB Device"
        }
        return UsbDriverProfile(vendorName = vendor, driverLabel = label)
    }
}

data class UsbBinding(
    val device: UsbDevice,
    val connection: UsbDeviceConnection,
    val protocol: DetectedProtocol,
    val driverProfile: UsbDriverProfile,
    val dataInterface: UsbInterface,
    var controlInterface: UsbInterface?,
    val epIn: UsbEndpoint,
    val epOut: UsbEndpoint,
    val companionCdcCtrl: UsbInterface? = null,
    val companionCdcData: UsbInterface? = null,
    val companionCdcEpIn: UsbEndpoint? = null,
    val companionCdcEpOut: UsbEndpoint? = null
) {
    val supportsSamsungAtModem: Boolean
        get() = protocol == DetectedProtocol.SAMSUNG_AT_MODEM ||
            (device.vendorId == NativeUsbCore.TARGET_VENDOR_ID &&
                companionCdcData != null && companionCdcEpIn != null && companionCdcEpOut != null)

    fun resetDataInterface(onLog: ((String) -> Unit)? = null): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                var ok = connection.setInterface(dataInterface)
                if (!ok) {
                    clearEndpointHalts()
                    connection.claimInterface(dataInterface, true)
                    ok = connection.setInterface(dataInterface)
                }
                onLog?.invoke("تنظیم alt-setting اینترفیس داده #${dataInterface.id} (SET_INTERFACE=$ok).")
                ok
            } else {
                true
            }
        } catch (e: Exception) {
            onLog?.invoke("هشدار SET_INTERFACE: ${e.message}")
            false
        }
    }

    fun enableCdcControlFallback(onLog: ((String) -> Unit)? = null): Boolean {
        val ctrl = controlInterface ?: return false
        return try {
            val claimed = connection.claimInterface(ctrl, true)
            if (!claimed) {
                // Never send CDC DTR/RTS to wIndex=0 on an unclaimed interface (avoids -1 / control pipe stall)
                onLog?.invoke("تلاش جایگزین CDC-ACM صرف‌نظر شد (اینترفیس کنترلی #${ctrl.id} تصاحب نشد).")
                return false
            }
            val dtrRes = connection.controlTransfer(0x21, 0x22, 0x0003, ctrl.id, null, 0, 350)
            onLog?.invoke("تلاش جایگزین CDC-ACM (Ctrl #${ctrl.id} · claimed=true · DTR/RTS=$dtrRes).")
            dtrRes >= 0
        } catch (e: Exception) {
            onLog?.invoke("هشدار CDC-ACM جایگزین: ${e.message}")
            false
        }
    }

    fun clearEndpointHalts() {
        try {
            // USB Standard Request: CLEAR_FEATURE (0x01), Feature ENDPOINT_HALT (0x00), Recipient Endpoint (0x02)
            connection.controlTransfer(0x02, 0x01, 0, epIn.address, null, 0, 500)
            connection.controlTransfer(0x02, 0x01, 0, epOut.address, null, 0, 500)
        } catch (_: Exception) {
        }
    }

    fun drainStaleRx(maxPackets: Int = 4) {
        val buf = ByteArray(maxOf(64, epIn.maxPacketSize))
        for (i in 0 until maxPackets) {
            val r = try {
                connection.bulkTransfer(epIn, buf, buf.size, 40)
            } catch (_: Exception) {
                -1
            }
            if (r <= 0) break
        }
    }

    fun close() {
        runCatching { companionCdcCtrl?.let { connection.releaseInterface(it) } }
        runCatching { companionCdcData?.let { connection.releaseInterface(it) } }
        runCatching { controlInterface?.let { connection.releaseInterface(it) } }
        runCatching { connection.releaseInterface(dataInterface) }
        runCatching { connection.close() }
    }
}

object NativeUsbCore {
    const val TARGET_VENDOR_ID = 0x04E8
    private val DOWNLOAD_MODE_PIDS = setOf(0x685D, 0x6601, 0x68C3, 0x68A9, 0x685E)
    private val SAMSUNG_AT_COMPOSITE_PIDS = setOf(0x6860, 0x6861, 0x6863, 0x6864, 0x6865, 0x6866, 0x6868, 0x6877)
    private val MTK_PRELOADER_PIDS = setOf(0x0003, 0x2000, 0x2001, 0x20FF)
    private val SONY_FLASHMODE_PIDS = setOf(0xADDE, 0x0DDE, 0xB00B, 0x51DA)
    private val LG_LAF_PIDS = setOf(0x633A, 0x631F)
    private val UART_SERIAL_VIDS = setOf(0x0403, 0x10C4, 0x1A86, 0x067B)

    private const val ADB_CLASS = 0xFF
    private const val ADB_SUBCLASS = 0x42
    private const val ADB_PROTOCOL = 0x01
    private const val FASTBOOT_PROTOCOL = 0x03

    private const val CDC_CTRL_CLASS = 0x02
    private const val CDC_DATA_CLASS = 0x0A

    fun listAttachedDevices(usbManager: UsbManager?): List<UsbDevice> {
        if (usbManager == null) return emptyList()
        return runCatching { usbManager.deviceList?.values?.toList() ?: emptyList() }.getOrDefault(emptyList())
    }

    fun detectProtocol(device: UsbDevice): DetectedProtocol {
        var hasAdb = false
        var hasFastboot = false
        var hasCdcData = false
        var hasMtp = false
        var hasMassStorage = false

        val dynamicHint = UsbDriverRegistry.getDynamicRule(device.vendorId, device.productId)?.protocolHint
        val isSamsung = device.vendorId == TARGET_VENDOR_ID
        val isDownloadPid = isSamsung && (
            device.productId in DOWNLOAD_MODE_PIDS ||
                dynamicHint == DetectedProtocol.DOWNLOAD_MODE
            )

        fun scanInterface(iface: UsbInterface) {
            if (iface.interfaceClass == ADB_CLASS && iface.interfaceSubclass == ADB_SUBCLASS) {
                if (iface.interfaceProtocol == FASTBOOT_PROTOCOL) hasFastboot = true
                if (iface.interfaceProtocol == ADB_PROTOCOL) hasAdb = true
            }
            if (iface.interfaceClass == CDC_DATA_CLASS) {
                val (inEp, outEp) = findBulkEndpoints(iface)
                if (inEp != null && outEp != null) hasCdcData = true
            }
            if (iface.interfaceClass == 0x06) {
                hasMtp = true
            }
            if (iface.interfaceClass == UsbConstants.USB_CLASS_MASS_STORAGE) {
                hasMassStorage = true
            }
            // Dedicated Samsung Download Mode PIDs (e.g., 0x68C3) may expose a vendor 0xFF/0xFF/0x00 diag interface; never misclassify as MTP
            if (isSamsung &&
                !isDownloadPid &&
                iface.interfaceClass == 0xFF &&
                iface.interfaceSubclass == 0xFF &&
                iface.interfaceProtocol == 0x00 &&
                iface.endpointCount >= 3
            ) {
                hasMtp = true
            }
        }

        for (i in 0 until device.interfaceCount) {
            scanInterface(device.getInterface(i))
        }

        // Composite devices (e.g., cfg#1=MTP, cfg#2=MTP+CDC+ADB) hide ADB/CDC from device.interfaceCount until all configurations are scanned
        if (!hasFastboot && !hasAdb && !hasCdcData && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            for (c in 0 until device.configurationCount) {
                val cfg = device.getConfiguration(c)
                for (k in 0 until cfg.interfaceCount) {
                    scanInterface(cfg.getInterface(k))
                }
            }
        }

        return when {
            hasFastboot -> DetectedProtocol.FASTBOOT
            isDownloadPid && !hasAdb -> DetectedProtocol.DOWNLOAD_MODE
            hasAdb -> DetectedProtocol.ADB
            isSamsung && hasCdcData && (hasMtp || device.productId in SAMSUNG_AT_COMPOSITE_PIDS) ->
                DetectedProtocol.SAMSUNG_AT_MODEM
            isSamsung && hasCdcData && !hasMtp -> DetectedProtocol.DOWNLOAD_MODE
            device.vendorId == 0x0FCE && device.productId in SONY_FLASHMODE_PIDS -> DetectedProtocol.SONY_FLASHMODE
            device.vendorId == 0x1004 && (device.productId in LG_LAF_PIDS || (hasCdcData && !hasMtp)) -> DetectedProtocol.LG_LAF
            device.vendorId == 0x05C6 && device.productId == 0x9008 -> DetectedProtocol.EDL_9008
            device.vendorId == 0x0E8D && device.productId in MTK_PRELOADER_PIDS -> DetectedProtocol.MTK_BROM
            device.vendorId == 0x1782 && !hasMtp && !hasMassStorage -> DetectedProtocol.UNISOC_DOWNLOAD
            device.vendorId in UART_SERIAL_VIDS -> DetectedProtocol.UART_SERIAL
            dynamicHint != null && dynamicHint != DetectedProtocol.UNKNOWN -> dynamicHint
            hasMassStorage -> DetectedProtocol.USB_MASS_STORAGE
            hasMtp -> DetectedProtocol.MTP_ONLY
            else -> DetectedProtocol.UNKNOWN
        }
    }

    fun describeDriver(device: UsbDevice): UsbDriverProfile {
        return UsbDriverRegistry.identify(device, detectProtocol(device))
    }

    fun describeDevice(device: UsbDevice): String {
        val vidHex = "0x%04X".format(device.vendorId)
        val pidHex = "0x%04X".format(device.productId)
        val name = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            device.productName ?: device.manufacturerName ?: "USB Device"
        } else {
            device.deviceName
        }
        return "$name ($vidHex:$pidHex)"
    }

    fun describeUsbDescriptors(device: UsbDevice): String = buildString {
        val proto = detectProtocol(device)
        val profile = UsbDriverRegistry.identify(device, proto)
        appendLine("Device: ${describeDevice(device)}")
        appendLine("Protocol: $proto · Driver: ${profile.driverLabel}")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            appendLine("Vendor: ${device.manufacturerName ?: profile.vendorName} · Serial: ${runCatching { device.serialNumber }.getOrNull() ?: "?"}")
            appendLine("USB Class=${device.deviceClass} Sub=${device.deviceSubclass} Proto=${device.deviceProtocol} · Configs=${device.configurationCount}")
        }
        for (i in 0 until device.interfaceCount) {
            val iface = device.getInterface(i)
            appendLine(
                "  Interface #${iface.id}: class=0x%02X sub=0x%02X proto=0x%02X eps=${iface.endpointCount}".format(
                    java.util.Locale.US,
                    iface.interfaceClass,
                    iface.interfaceSubclass,
                    iface.interfaceProtocol
                )
            )
            for (e in 0 until iface.endpointCount) {
                val ep = iface.getEndpoint(e)
                val dir = if (ep.direction == UsbConstants.USB_DIR_IN) "IN" else "OUT"
                val typeStr = when (ep.type) {
                    UsbConstants.USB_ENDPOINT_XFER_BULK -> "BULK"
                    UsbConstants.USB_ENDPOINT_XFER_INT -> "INT"
                    UsbConstants.USB_ENDPOINT_XFER_ISOC -> "ISOC"
                    else -> "CTRL"
                }
                appendLine("    EP 0x%02X [%s/%s] maxPkt=%d".format(java.util.Locale.US, ep.address, typeStr, dir, ep.maxPacketSize))
            }
        }
    }.trim()

    /**
     * Opens the external USB device via official Android UsbManager (No Root required),
     * sets matching configuration cleanly for legacy hosts and targets, force-claims interfaces,
     * falls back to Samsung AT Modem if ADB interface is host-locked on composite Samsung devices,
     * clears endpoint halts, and drains stale RX bytes.
     */
    fun bindDevice(
        usbManager: UsbManager,
        device: UsbDevice,
        protocolOverride: DetectedProtocol? = null,
        onLog: (String) -> Unit
    ): UsbBinding {
        var finalProtocol = protocolOverride ?: detectProtocol(device)
        var finalProfile = UsbDriverRegistry.identify(device, finalProtocol)
        onLog("تشخیص خودکار هسته USB: $finalProtocol [${finalProfile.driverLabel}] — ${describeDevice(device)} (Interfaces=${device.interfaceCount})")

        if (finalProtocol == DetectedProtocol.USB_MASS_STORAGE) {
            throw IllegalStateException(
                "فلش مموری USB (${finalProfile.vendorName}) شناسایی شد و کابل OTG سالم است؛ برای جلوگیری از قطع شدن فایل‌ها در اندروید، درایور usb-storage آزاد نگه داشته می‌شود. از دکمه «مرور فلش USB (SAF)» برای خواندن رام/ZIP استفاده کنید."
            )
        }
        if (finalProtocol == DetectedProtocol.MTP_ONLY) {
            throw IllegalStateException(
                "کابل OTG سالم است و گوشی (${finalProfile.vendorName}) شناسایی شد، اما فقط در حالت MTP است. گوشی مقصد را وارد Download Mode / Fastboot کنید یا USB Debugging را روشن نمایید."
            )
        }
        if (finalProtocol == DetectedProtocol.UART_SERIAL) {
            throw IllegalStateException(
                "مبدل USB-Serial UART (${finalProfile.vendorName}) شناسایی شد ✅ — از بخش «مانیتور OTG ← مشخصات USB» می‌توانید پین‌ها و جزئیات سخت‌افزاری آن را بررسی کنید."
            )
        }

        val conn = usbManager.openDevice(device)
            ?: throw IllegalStateException("دسترسی به پورت USB صادر نشد. مجوز USB را تایید کنید.")

        var ctrlIface: UsbInterface? = null
        var dataIface: UsbInterface? = null
        var epIn: UsbEndpoint? = null
        var epOut: UsbEndpoint? = null

        var compCdcCtrl: UsbInterface? = null
        var compCdcData: UsbInterface? = null
        var compCdcEpIn: UsbEndpoint? = null
        var compCdcEpOut: UsbEndpoint? = null

        fun scanBindInterface(iface: UsbInterface) {
            if (iface.interfaceClass == CDC_CTRL_CLASS && compCdcCtrl == null) {
                compCdcCtrl = iface
            }
            if (iface.interfaceClass == CDC_DATA_CLASS && compCdcData == null) {
                val (inEp, outEp) = findBulkEndpoints(iface)
                if (inEp != null && outEp != null) {
                    compCdcData = iface
                    compCdcEpIn = inEp
                    compCdcEpOut = outEp
                }
            }

            if (iface.interfaceClass == CDC_CTRL_CLASS && ctrlIface == null) {
                ctrlIface = iface
            }

            val matchesTarget = when (finalProtocol) {
                DetectedProtocol.FASTBOOT ->
                    iface.interfaceClass == ADB_CLASS &&
                        iface.interfaceSubclass == ADB_SUBCLASS &&
                        iface.interfaceProtocol == FASTBOOT_PROTOCOL

                DetectedProtocol.ADB ->
                    iface.interfaceClass == ADB_CLASS &&
                        iface.interfaceSubclass == ADB_SUBCLASS &&
                        iface.interfaceProtocol == ADB_PROTOCOL

                DetectedProtocol.DOWNLOAD_MODE, DetectedProtocol.SAMSUNG_AT_MODEM ->
                    iface.interfaceClass == CDC_DATA_CLASS

                else -> iface.interfaceClass != 0x06
            }

            if (matchesTarget && dataIface == null) {
                val (inEp, outEp) = findBulkEndpoints(iface)
                if (inEp != null && outEp != null) {
                    dataIface = iface
                    epIn = inEp
                    epOut = outEp
                }
            }
        }

        for (i in 0 until device.interfaceCount) {
            scanBindInterface(device.getInterface(i))
        }

        // If active configuration (e.g. cfg#1 MTP) hides ADB/CDC in another configuration (cfg#2), scan all configurations
        if (dataIface == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            for (c in 0 until device.configurationCount) {
                val cfg = device.getConfiguration(c)
                for (k in 0 until cfg.interfaceCount) {
                    scanBindInterface(cfg.getInterface(k))
                }
                if (dataIface != null) break
            }
        }

        // Fallback: any interface with Bulk IN + Bulk OUT (only if not MTP image class 0x06)
        if (dataIface == null) {
            for (i in 0 until device.interfaceCount) {
                val iface = device.getInterface(i)
                if (iface.interfaceClass == 0x06) continue
                val (inEp, outEp) = findBulkEndpoints(iface)
                if (inEp != null && outEp != null) {
                    dataIface = iface
                    epIn = inEp
                    epOut = outEp
                    break
                }
            }
        }

        if (dataIface == null || epIn == null || epOut == null) {
            conn.close()
            throw IllegalStateException("کانال Bulk IN/OUT روی دستگاه یافت نشد.")
        }

        val connAndClaimed = claimInterfaceWithRetry(
            usbManager = usbManager,
            device = device,
            initialConn = conn,
            iface = dataIface,
            allowSetConfig = finalProtocol != DetectedProtocol.DOWNLOAD_MODE,
            onLog = onLog
        )
        var activeConn = connAndClaimed.first
        var claimedPrimary = connAndClaimed.second

        if (!claimedPrimary &&
            finalProtocol == DetectedProtocol.ADB &&
            device.vendorId == TARGET_VENDOR_ID &&
            compCdcData != null &&
            compCdcEpIn != null &&
            compCdcEpOut != null &&
            compCdcData.id != dataIface.id
        ) {
            onLog("اینترفیس ADB #${dataIface.id} آزاد نشد؛ بررسی امکان اتصال جایگزین به مودم Samsung AT (#${compCdcData.id})...")
            val cdcTry = claimInterfaceWithRetry(
                usbManager = usbManager,
                device = device,
                initialConn = activeConn,
                iface = compCdcData,
                allowSetConfig = false,
                onLog = onLog
            )
            activeConn = cdcTry.first
            if (cdcTry.second) {
                claimedPrimary = true
                finalProtocol = DetectedProtocol.SAMSUNG_AT_MODEM
                finalProfile = UsbDriverRegistry.identify(device, finalProtocol)
                dataIface = compCdcData
                ctrlIface = compCdcCtrl
                epIn = compCdcEpIn
                epOut = compCdcEpOut
                compCdcCtrl = null
                compCdcData = null
                compCdcEpIn = null
                compCdcEpOut = null
                onLog(
                    "هشدار: اینترفیس ADB #3 روی پورت 0x04E8:0x6860 توسط میزبان/سیستم مسدود است؛ اتصال خودکار به مودم Samsung AT (#${dataIface.id}) برقرار شد. برای استفاده از ADB، حالت USB گوشی مقصد را از File Transfer به PTP یا MIDI تغییر دهید و برنامه‌های OTG رقیب / Smart Switch را ببندید."
                )
            }
        }

        if (!claimedPrimary) {
            val ifSummary = summarizeInterfaces(device)
            val cfgSummary = summarizeConfigurations(device)
            val probeSummary = probeInterfaceClaims(activeConn, device)
            val hasPerm = runCatching { usbManager.hasPermission(device) }.getOrDefault(false)
            val cfgCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) device.configurationCount else 1
            activeConn.close()
            throw IllegalStateException(
                "تصاحب اینترفیس داده #${dataIface.id} ناموفق بود ($finalProtocol). " +
                    "این دستگاه در cfg#1 (MTP) قفل شده و سرویس MTP/Smart Switch گوشی میزبان اجازه سوییچ به cfg#2 (ADB) را نمی‌دهد. " +
                    "راه‌حل فوری: اگر گوشی مقصد داخل TWRP است وارد منوی Mount شوید و «Disable MTP» را بزنید. در اندروید عادی حالت USB مقصد را از File Transfer به PTP یا MIDI تغییر دهید (یا کد *#0808# → MTP+ADB/PTP+ADB) و Smart Switch گوشی میزبان را ببندید. " +
                    "[perm=$hasPerm · cfg=$cfgCount · probe: $probeSummary · $cfgSummary · $ifSummary]"
            )
        }

        // Keep companion CDC-ACM untouched during ADB sessions so composite Samsung Recovery/System ADB endpoints remain stable
        compCdcCtrl = null
        compCdcData = null
        compCdcEpIn = null
        compCdcEpOut = null

        val binding = UsbBinding(
            device = device,
            connection = activeConn,
            protocol = finalProtocol,
            driverProfile = finalProfile,
            dataInterface = dataIface,
            controlInterface = ctrlIface,
            epIn = epIn,
            epOut = epOut,
            companionCdcCtrl = null,
            companionCdcData = null,
            companionCdcEpIn = null,
            companionCdcEpOut = null
        )

        if (finalProtocol == DetectedProtocol.DOWNLOAD_MODE) {
            // Exact Heimdall BridgeManager::SetupDeviceInterface() for Download Mode without premature DTR/RTS
            binding.resetDataInterface(onLog)
            try {
                Thread.sleep(80)
            } catch (_: InterruptedException) {
            }
        } else if (finalProtocol == DetectedProtocol.SAMSUNG_AT_MODEM) {
            binding.drainStaleRx(maxPackets = 4)
        } else if (finalProtocol == DetectedProtocol.ADB || finalProtocol == DetectedProtocol.FASTBOOT) {
            // Never send unsolicited EP0 CLEAR_FEATURE(ENDPOINT_HALT) on active ADB/Fastboot endpoints,
            // because raw controlTransfer desynchronizes DATA0/DATA1 toggle on xHCI hosts & s3c-hsotg gadgets.
            try {
                Thread.sleep(30)
            } catch (_: InterruptedException) {
            }
        }

        onLog(
            "اتصال سخت‌افزاری برقرار شد: ${finalProfile.driverLabel} · Interface #${dataIface.id} · OUT=0x%02X · IN=0x%02X (%dB)"
                .format(epOut.address, epIn.address, epIn.maxPacketSize)
        )

        return binding
    }

    private fun findMatchingConfiguration(device: UsbDevice, iface: UsbInterface): android.hardware.usb.UsbConfiguration? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP || device.configurationCount <= 0) return null
        for (c in 0 until device.configurationCount) {
            val cfg = device.getConfiguration(c)
            for (k in 0 until cfg.interfaceCount) {
                val cand = cfg.getInterface(k)
                if (cand.id == iface.id &&
                    cand.interfaceClass == iface.interfaceClass &&
                    cand.interfaceSubclass == iface.interfaceSubclass &&
                    cand.interfaceProtocol == iface.interfaceProtocol
                ) {
                    return cfg
                }
            }
        }
        return device.getConfiguration(0)
    }

    private fun detachDefaultConfigInterfaces(conn: UsbDeviceConnection, device: UsbDevice) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP || device.configurationCount <= 0) return
        val cfg0 = device.getConfiguration(0)
        for (k in 0 until cfg0.interfaceCount) {
            val iface = cfg0.getInterface(k)
            val claimed = runCatching { conn.claimInterface(iface, true) }.getOrDefault(false)
            if (claimed) {
                runCatching { conn.releaseInterface(iface) }
            }
        }
    }

    private fun claimInterfaceWithRetry(
        usbManager: UsbManager,
        device: UsbDevice,
        initialConn: UsbDeviceConnection,
        iface: UsbInterface,
        allowSetConfig: Boolean,
        onLog: (String) -> Unit
    ): Pair<UsbDeviceConnection, Boolean> {
        var currentConn = initialConn
        if (runCatching { currentConn.claimInterface(iface, true) }.getOrDefault(false)) {
            return currentConn to true
        }

        // Wait briefly for host MTP / MediaProvider attach race to settle BEFORE touching USB configurations
        for (waitMs in listOf(120L, 220L)) {
            runCatching { Thread.sleep(waitMs) }
            if (runCatching { currentConn.claimInterface(iface, true) }.getOrDefault(false)) {
                return currentConn to true
            }
        }

        val targetCfg = if (allowSetConfig) findMatchingConfiguration(device, iface) else null
        val defaultCfgId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && device.configurationCount > 0) {
            device.getConfiguration(0).id
        } else {
            -1
        }
        val needsConfigSwitch = targetCfg != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP &&
            targetCfg.id != defaultCfgId

        if (needsConfigSwitch && targetCfg != null) {
            onLog("اینترفیس #${iface.id} در پیکربندی cfg#${targetCfg.id} قرار دارد (فعال فعلی cfg#$defaultCfgId)؛ تلاش برای سوییچ به cfg#${targetCfg.id}...")
            detachDefaultConfigInterfaces(currentConn, device)
            val setCfgImmediate = runCatching { currentConn.setConfiguration(targetCfg) }.getOrDefault(false)
            onLog("تنظیم پیکربندی USB (cfg#${targetCfg.id}/${device.configurationCount} · setConfiguration=$setCfgImmediate)...")
            if (setCfgImmediate) {
                runCatching { Thread.sleep(280) }
                if (runCatching { currentConn.claimInterface(iface, true) }.getOrDefault(false)) {
                    return currentConn to true
                }
            }
        }

        onLog("تلاش مجدد برای تصاحب اینترفیس #${iface.id} (انتظار رهاسازی سرویس‌های سیستمی USB)...")
        runCatching { currentConn.close() }
        runCatching { Thread.sleep(300) }
        val reopened = usbManager.openDevice(device) ?: return currentConn to false
        currentConn = reopened
        if (needsConfigSwitch && targetCfg != null) {
            detachDefaultConfigInterfaces(currentConn, device)
            val setCfgRetry = runCatching { currentConn.setConfiguration(targetCfg) }.getOrDefault(false)
            if (setCfgRetry) {
                runCatching { Thread.sleep(260) }
            }
        }
        val okForce = runCatching { currentConn.claimInterface(iface, true) }.getOrDefault(false)
        if (okForce) return currentConn to true
        val okSoft = runCatching { currentConn.claimInterface(iface, false) }.getOrDefault(false)
        return currentConn to okSoft
    }

    private fun summarizeConfigurations(device: UsbDevice): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return ""
        val cfgs = mutableListOf<String>()
        for (c in 0 until device.configurationCount) {
            val cfg = device.getConfiguration(c)
            val ifs = mutableListOf<String>()
            for (k in 0 until cfg.interfaceCount) {
                val f = cfg.getInterface(k)
                ifs.add("#${f.id}:%02X/%02X/%02X".format(f.interfaceClass, f.interfaceSubclass, f.interfaceProtocol))
            }
            cfgs.add("cfg#${cfg.id}[${ifs.joinToString(",")}]")
        }
        return cfgs.joinToString(" ")
    }

    private fun probeInterfaceClaims(conn: UsbDeviceConnection, device: UsbDevice): String {
        val seen = linkedSetOf<Int>()
        val results = mutableListOf<String>()
        for (i in 0 until device.interfaceCount) {
            val f = device.getInterface(i)
            if (!seen.add(f.id)) continue
            val ok = runCatching { conn.claimInterface(f, true) }.getOrDefault(false)
            if (ok) {
                runCatching { conn.releaseInterface(f) }
            }
            results.add("#${f.id}=$ok")
        }
        return results.joinToString(",")
    }

    private fun summarizeInterfaces(device: UsbDevice): String {
        val parts = mutableListOf<String>()
        for (i in 0 until device.interfaceCount) {
            val f = device.getInterface(i)
            parts.add(
                "#${f.id}:0x%02X/0x%02X/0x%02X(%dep)".format(
                    f.interfaceClass,
                    f.interfaceSubclass,
                    f.interfaceProtocol,
                    f.endpointCount
                )
            )
        }
        return parts.joinToString(", ")
    }

    private fun findBulkEndpoints(iface: UsbInterface): Pair<UsbEndpoint?, UsbEndpoint?> {
        var inEp: UsbEndpoint? = null
        var outEp: UsbEndpoint? = null
        for (j in 0 until iface.endpointCount) {
            val ep = iface.getEndpoint(j)
            if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                if (ep.direction == UsbConstants.USB_DIR_IN) inEp = ep
                if (ep.direction == UsbConstants.USB_DIR_OUT) outEp = ep
            }
        }
        return inEp to outEp
    }
}
