package com.otgflashtool.app.usb

import android.content.Context
import android.util.Base64
import com.otgflashtool.app.tools.DownloadableArtifact
import com.otgflashtool.app.tools.DownloadedLibraryItem
import com.otgflashtool.app.tools.FirmwareLibraryEngine
import com.otgflashtool.app.tools.LibraryArtifactCategory
import com.otgflashtool.app.util.UpdateChecker
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class DriverCorePcPackage(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val fileName: String,
    val url: String,
    val isDirectDownload: Boolean,
    val sha256: String = ""
)

data class DriverCoreState(
    val id: String,
    val categoryBadge: String,
    val nameEn: String,
    val nameFa: String,
    val installedVersion: String,
    val remoteVersion: String? = null,
    val hasUpdate: Boolean = false,
    val updatedAt: String = "2026-12-15",
    val changelogEn: String = "",
    val changelogFa: String = "",
    val vids: List<String> = emptyList(),
    val entries: List<DynamicUsbDriverRule> = emptyList(),
    val pcPackages: List<DriverCorePcPackage> = emptyList(),
    val isOtaUpdated: Boolean = false
)

data class DriverCoreSnapshot(
    val cores: List<DriverCoreState>,
    val installedManifestVersion: String,
    val lastCheckedMs: Long,
    val activeRuleCount: Int
)

data class DriverCoreUpdateCheckResult(
    val snapshot: DriverCoreSnapshot,
    val outdatedCount: Int,
    val remoteManifestVersion: String,
    val sourceLabel: String
)

object DriverCoreUpdaterEngine {
    private const val PREFS_NAME = "otg_driver_cores_v1"
    private const val KEY_INSTALLED_CORES_JSON = "installed_cores_map_v1"
    private const val KEY_LAST_CHECK_MS = "last_check_ms_v1"
    private const val KEY_LAST_MANIFEST_VER = "last_manifest_version_v1"

    private const val BUILTIN_MANIFEST_VERSION = "4.3.4"
    private const val SUPPORTED_SCHEMA_VERSION = 1
    private const val MAX_CORES = 32
    private const val MAX_TOTAL_RULES = 512
    private val SHA256_REGEX = Regex("^[0-9a-fA-F]{64}$")
    private val APPROVED_PACKAGE_HOSTS = setOf(
        "dl.google.com",
        "developer.samsung.com",
        "developer.android.com",
        "github.com",
        "raw.githubusercontent.com"
    )
    const val RAW_MANIFEST_URL =
        "https://raw.githubusercontent.com/MasterTeniment/otg-flasher-v4/main/android-native/driver-cores.json"
    private const val GITHUB_CONTENTS_API_URL =
        "https://api.github.com/repos/MasterTeniment/otg-flasher-v4/contents/android-native/driver-cores.json?ref=main"

    private data class ParsedManifest(
        val manifestVersion: String,
        val updatedAt: String,
        val cores: List<DriverCoreState>
    )

    private val BUILTIN_CORES: List<DriverCoreState> = listOf(
        DriverCoreState(
            id = "samsung_usb_core",
            categoryBadge = "SAMSUNG",
            nameEn = "Samsung USB Core (Loke v2/v3 · CDC-ACM · AT Modem)",
            nameFa = "هسته درایور سامسونگ (Loke v2/v3 · CDC-ACM · مودم AT)",
            installedVersion = BUILTIN_MANIFEST_VERSION,
            updatedAt = "2026-12-15",
            changelogEn = "Full Loke v2/v3 Download Mode PIDs, Exynos 0x68A9, and composite MTP+ADB/AT Modem fallback definitions.",
            changelogFa = "پشتیبانی کامل از شناسه‌های Download Mode نسخه Loke v2/v3، اگزینوس 0x68A9 و سوییچ مودم AT.",
            vids = listOf("0x04E8", "0x051B"),
            entries = listOf(
                DynamicUsbDriverRule(0x04E8, 0x685D, "Samsung", "Samsung Download Mode / Loke CDC-ACM", DetectedProtocol.DOWNLOAD_MODE),
                DynamicUsbDriverRule(0x04E8, 0x68C3, "Samsung", "Samsung Composite Download Mode (0x68C3)", DetectedProtocol.DOWNLOAD_MODE),
                DynamicUsbDriverRule(0x04E8, 0x6601, "Samsung", "Samsung Legacy Download Mode (0x6601)", DetectedProtocol.DOWNLOAD_MODE),
                DynamicUsbDriverRule(0x04E8, 0x685E, "Samsung", "Samsung CDC Modem / Download (0x685E)", DetectedProtocol.DOWNLOAD_MODE),
                DynamicUsbDriverRule(0x04E8, 0x68A9, "Samsung", "Samsung Exynos Download Mode (0x68A9)", DetectedProtocol.DOWNLOAD_MODE),
                DynamicUsbDriverRule(0x04E8, 0x6860, "Samsung", "Samsung Composite USB Modem / MTP+ADB (0x6860)", DetectedProtocol.SAMSUNG_AT_MODEM),
                DynamicUsbDriverRule(0x04E8, 0x6861, "Samsung", "Samsung Composite Diag + ACM (0x6861)", DetectedProtocol.SAMSUNG_AT_MODEM),
                DynamicUsbDriverRule(0x04E8, 0x6863, "Samsung", "Samsung USB Modem + Diag (0x6863)", DetectedProtocol.SAMSUNG_AT_MODEM),
                DynamicUsbDriverRule(0x04E8, 0x6864, "Samsung", "Samsung RNDIS + ADB Composite (0x6864)", DetectedProtocol.ADB),
                DynamicUsbDriverRule(0x04E8, 0x6865, "Samsung", "Samsung MTP + ACM Modem (0x6865)", DetectedProtocol.SAMSUNG_AT_MODEM),
                DynamicUsbDriverRule(0x04E8, 0x6866, "Samsung", "Samsung ADB Interface (0x6866)", DetectedProtocol.ADB),
                DynamicUsbDriverRule(0x04E8, 0x6868, "Samsung", "Samsung Composite ACM + NCM (0x6868)", DetectedProtocol.SAMSUNG_AT_MODEM),
                DynamicUsbDriverRule(0x04E8, 0x6877, "Samsung", "Samsung USB Composite Diagnostics (0x6877)", DetectedProtocol.SAMSUNG_AT_MODEM)
            ),
            pcPackages = listOf(
                DriverCorePcPackage(
                    id = "samsung_official_driver_portal",
                    titleEn = "Samsung Official Android USB Driver (Portal)",
                    titleFa = "صفحه رسمی درایور USB سامسونگ برای ویندوز",
                    fileName = "Samsung_USB_Driver_Official",
                    url = "https://developer.samsung.com/android-usb-driver",
                    isDirectDownload = false
                )
            )
        ),
        DriverCoreState(
            id = "google_adb_fastboot_core",
            categoryBadge = "GOOGLE / ADB",
            nameEn = "Google / Pixel / AOSP ADB & Fastboot Core",
            nameFa = "هسته درایور گوگل، پیکسل و AOSP (ADB / Fastboot / Sideload)",
            installedVersion = BUILTIN_MANIFEST_VERSION,
            updatedAt = "2026-12-15",
            changelogEn = "Includes Pixel / AOSP FastbootD (0xD00D), ADB Sideload (0xD001), TWRP Recovery (0x4EE2) & Google PC driver ZIPs.",
            changelogFa = "پشتیبانی از FastbootD (0xD00D)، حالت Sideload (0xD001)، ریکاوری TWRP و بسته‌های رسمی گوگل.",
            vids = listOf("0x18D1"),
            entries = listOf(
                DynamicUsbDriverRule(0x18D1, 0x4EE2, "Google / Pixel / AOSP", "Google / TWRP ADB & Recovery Driver", DetectedProtocol.ADB),
                DynamicUsbDriverRule(0x18D1, 0x4EE0, "Google / Pixel / AOSP", "Google / Pixel Bootloader Fastboot Driver", DetectedProtocol.FASTBOOT),
                DynamicUsbDriverRule(0x18D1, 0x4EE7, "Google / Pixel / AOSP", "Google / Pixel MTP + ADB Composite", DetectedProtocol.ADB),
                DynamicUsbDriverRule(0x18D1, 0xD001, "Google / Pixel / AOSP", "Google / TWRP ADB Sideload Driver", DetectedProtocol.ADB),
                DynamicUsbDriverRule(0x18D1, 0xD00D, "Google / Pixel / AOSP", "Google Pixel / Universal Fastbootd Bootloader", DetectedProtocol.FASTBOOT)
            ),
            pcPackages = listOf(
                DriverCorePcPackage(
                    id = "google_usb_driver_r13",
                    titleEn = "Google USB Driver r13 (Direct ZIP · Windows)",
                    titleFa = "دانلود مستقیم Google USB Driver r13 (.zip)",
                    fileName = "usb_driver_r13-windows.zip",
                    url = "https://dl.google.com/android/repository/usb_driver_r13-windows.zip",
                    isDirectDownload = true
                ),
                DriverCorePcPackage(
                    id = "google_platform_tools_win",
                    titleEn = "Google Android Platform-Tools (ADB/Fastboot ZIP)",
                    titleFa = "دانلود مستقیم Platform-Tools رسمی گوگل (ADB + Fastboot)",
                    fileName = "platform-tools-latest-windows.zip",
                    url = "https://dl.google.com/android/repository/platform-tools-latest-windows.zip",
                    isDirectDownload = true
                )
            )
        ),
        DriverCoreState(
            id = "xiaomi_mi_core",
            categoryBadge = "XIAOMI",
            nameEn = "Xiaomi / Redmi / POCO USB, Fastboot & MiFlash Core",
            nameFa = "هسته درایور شیائومی، ردمی و پوکو (ADB / Fastboot / HyperOS)",
            installedVersion = BUILTIN_MANIFEST_VERSION,
            updatedAt = "2026-12-15",
            changelogEn = "Covers Xiaomi/Redmi/POCO Fastboot, Composite ADB, Diag 0x9039, and HyperOS/MIUI bootloader interfaces.",
            changelogFa = "پوشش کامل شناسه‌های Fastboot، ADB ترکیبی و پورت‌های Diag گوشی‌های Xiaomi، Redmi و POCO.",
            vids = listOf("0x2717"),
            entries = listOf(
                DynamicUsbDriverRule(0x2717, 0xFF48, "Xiaomi / Redmi / POCO", "Xiaomi / Redmi / POCO MTP + ADB Driver", DetectedProtocol.ADB),
                DynamicUsbDriverRule(0x2717, 0xFF08, "Xiaomi / Redmi / POCO", "Xiaomi / Redmi / POCO ADB Interface", DetectedProtocol.ADB),
                DynamicUsbDriverRule(0x2717, 0x0368, "Xiaomi / Redmi / POCO", "Xiaomi / Redmi / POCO Fastboot Driver", DetectedProtocol.FASTBOOT),
                DynamicUsbDriverRule(0x2717, 0xFF40, "Xiaomi / Redmi / POCO", "Xiaomi USB Composite MTP/ADB", DetectedProtocol.ADB),
                DynamicUsbDriverRule(0x2717, 0x9039, "Xiaomi / Redmi / POCO", "Xiaomi / Qualcomm Diag + ADB Mode", DetectedProtocol.ADB)
            ),
            pcPackages = listOf(
                DriverCorePcPackage(
                    id = "android_oem_usb_index",
                    titleEn = "Official Google / Xiaomi OEM USB Guide",
                    titleFa = "مرجع رسمی درایورهای OEM اندروید و شیائومی",
                    fileName = "OEM_USB_Drivers_Guide",
                    url = "https://developer.android.com/studio/run/oem-usb",
                    isDirectDownload = false
                )
            )
        ),
        DriverCoreState(
            id = "qualcomm_edl_core",
            categoryBadge = "QUALCOMM",
            nameEn = "Qualcomm HS-USB QDLoader 9008 / Sahara EDL Core",
            nameFa = "هسته درایور کوالکام QDLoader 9008 / Sahara Firehose",
            installedVersion = BUILTIN_MANIFEST_VERSION,
            updatedAt = "2026-12-15",
            changelogEn = "Supports 0x05C6:0x9008 EDL Firehose, 0x900E RAMDump, and 0x9091 Diag/ADB ports.",
            changelogFa = "پشتیبانی از پورت‌های 0x9008 EDL، حالت RAMDump 0x900E و مودم/دیاگ 0x9091 کوالکام.",
            vids = listOf("0x05C6"),
            entries = listOf(
                DynamicUsbDriverRule(0x05C6, 0x9008, "Qualcomm", "Qualcomm HS-USB QDLoader 9008 (EDL / Sahara)", DetectedProtocol.EDL_9008),
                DynamicUsbDriverRule(0x05C6, 0x900E, "Qualcomm", "Qualcomm HS-USB Diagnostics 900E (RAMDump)", DetectedProtocol.EDL_9008),
                DynamicUsbDriverRule(0x05C6, 0x9091, "Qualcomm", "Qualcomm HS-USB Diag + NMEA + ADB (9091)", DetectedProtocol.ADB),
                DynamicUsbDriverRule(0x05C6, 0x9025, "Qualcomm", "Qualcomm Composite Android ADB (9025)", DetectedProtocol.ADB)
            )
        ),
        DriverCoreState(
            id = "mediatek_brom_core",
            categoryBadge = "MEDIATEK",
            nameEn = "MediaTek (MTK) BROM / Preloader VCOM Core",
            nameFa = "هسته درایور مدیاتک (MTK BROM / Preloader VCOM / DA)",
            installedVersion = BUILTIN_MANIFEST_VERSION,
            updatedAt = "2026-12-15",
            changelogEn = "Supports MTK BootROM 0x0003, Preloader VCOM 0x2000, DA Port 0x2001, and MTK Fastboot 0x20FF.",
            changelogFa = "پشتیبانی از پورت BootROM 0x0003، پریلودر VCOM 0x2000 و پورت DA 0x2001/0x20FF مدیاتک.",
            vids = listOf("0x0E8D"),
            entries = listOf(
                DynamicUsbDriverRule(0x0E8D, 0x0003, "MediaTek (MTK)", "MediaTek USB Port (BROM BootROM · 0x0003)", DetectedProtocol.MTK_BROM),
                DynamicUsbDriverRule(0x0E8D, 0x2000, "MediaTek (MTK)", "MediaTek Preloader USB VCOM (0x2000)", DetectedProtocol.MTK_BROM),
                DynamicUsbDriverRule(0x0E8D, 0x2001, "MediaTek (MTK)", "MediaTek DA USB VCOM Port (0x2001)", DetectedProtocol.MTK_BROM),
                DynamicUsbDriverRule(0x0E8D, 0x20FF, "MediaTek (MTK)", "MediaTek Fastboot / DA Mode (0x20FF)", DetectedProtocol.MTK_BROM)
            )
        ),
        DriverCoreState(
            id = "huawei_honor_core",
            categoryBadge = "HUAWEI",
            nameEn = "Huawei / Honor HDB, Fastboot & Kirin USB COM 1.0 Core",
            nameFa = "هسته درایور هواوی و آنر (HDB · Fastboot · Kirin COM 1.0)",
            installedVersion = BUILTIN_MANIFEST_VERSION,
            updatedAt = "2026-12-15",
            changelogEn = "Includes Huawei/Honor Kirin Testpoint USB COM 1.0 (0x3609), HiSuite Upgrade ports, and EMUI Fastboot.",
            changelogFa = "پشتیبانی از تست‌پوینت Kirin USB COM 1.0 (0x3609)، پورت‌های HiSuite و فست‌بوت هواوی/آنر.",
            vids = listOf("0x12D1"),
            entries = listOf(
                DynamicUsbDriverRule(0x12D1, 0x3609, "Huawei / Honor", "Huawei / Honor Kirin USB COM 1.0 (Testpoint / Unbrick)", DetectedProtocol.UNKNOWN),
                DynamicUsbDriverRule(0x12D1, 0x107E, "Huawei / Honor", "Huawei / Honor HiSuite HDB/ADB Service (0x107E)", DetectedProtocol.ADB),
                DynamicUsbDriverRule(0x12D1, 0x107F, "Huawei / Honor", "Huawei / Honor HiSuite Composite (0x107F)", DetectedProtocol.ADB),
                DynamicUsbDriverRule(0x12D1, 0x1051, "Huawei / Honor", "Huawei / Honor Upgrade Mode (0x1051)", DetectedProtocol.ADB)
            )
        ),
        DriverCoreState(
            id = "universal_oem_core",
            categoryBadge = "ALL OEM",
            nameEn = "Universal OEM Flashmode & Fastboot Core (Motorola, Sony, LG, OnePlus, OPPO, Vivo, Nothing, Unisoc)",
            nameFa = "هسته درایور جهانی برندها (موتورولا، سونی، ال‌جی، وان‌پلاس، اوپو، ویوو، ناتینگ، یونی‌سوک)",
            installedVersion = BUILTIN_MANIFEST_VERSION,
            updatedAt = "2026-12-15",
            changelogEn = "Covers Sony S1 Flashmode, LG LAF, Motorola AP Fastboot, OnePlus/OPPO/Vivo/Nothing/ASUS/Nokia/HTC/ZTE/Unisoc/Transsion.",
            changelogFa = "پوشش برندهای Motorola، Sony S1، LG LAF، OnePlus، OPPO/Realme، Vivo، Nothing، ASUS، Nokia، ZTE، Transsion و Unisoc.",
            vids = listOf("0x22B8", "0x0FCE", "0x1004", "0x2A70", "0x22D9", "0x2D95", "0x2B0E", "0x2E17", "0x0B05", "0x0489", "0x2E04", "0x0BB4", "0x19D2", "0x3377", "0x1782"),
            entries = listOf(
                DynamicUsbDriverRule(0x0FCE, 0xADDE, "Sony Xperia", "Sony Xperia S1 Flashmode (Green LED · 0xADDE)", DetectedProtocol.SONY_FLASHMODE),
                DynamicUsbDriverRule(0x0FCE, 0xB00B, "Sony Xperia", "Sony Xperia GordonGate S1 Flashmode (0xB00B)", DetectedProtocol.SONY_FLASHMODE),
                DynamicUsbDriverRule(0x0FCE, 0x0DDE, "Sony Xperia", "Sony Xperia Legacy Flashmode (0x0DDE)", DetectedProtocol.SONY_FLASHMODE),
                DynamicUsbDriverRule(0x0FCE, 0x51DA, "Sony Xperia", "Sony Xperia Service Interface (0x51DA)", DetectedProtocol.SONY_FLASHMODE),
                DynamicUsbDriverRule(0x1004, 0x633A, "LG Electronics", "LG Download Mode / LAF Protocol (0x633A)", DetectedProtocol.LG_LAF),
                DynamicUsbDriverRule(0x1004, 0x631F, "LG Electronics", "LG Composite LAF / Modem (0x631F)", DetectedProtocol.LG_LAF),
                DynamicUsbDriverRule(0x1782, 0x4D00, "Unisoc / Spreadtrum", "Unisoc / Spreadtrum U2S Download Mode (0x4D00)", DetectedProtocol.UNISOC_DOWNLOAD),
                DynamicUsbDriverRule(0x1782, 0x3D00, "Unisoc / Spreadtrum", "Unisoc BootROM Download Port (0x3D00)", DetectedProtocol.UNISOC_DOWNLOAD)
            )
        ),
        DriverCoreState(
            id = "uart_serial_core",
            categoryBadge = "UART",
            nameEn = "USB-Serial UART Hardware Console Core (FTDI · CP210x · CH340 · PL2303)",
            nameFa = "هسته مبدل‌های سریال سخت‌افزاری UART (FTDI · CP210x · CH340 · PL2303)",
            installedVersion = BUILTIN_MANIFEST_VERSION,
            updatedAt = "2026-12-15",
            changelogEn = "Supports FTDI FT232, Silicon Labs CP210x, WCH CH340/CH341, and Prolific PL2303 USB-UART repair cables.",
            changelogFa = "پشتیبانی از آی‌سی‌های مبدل سریال تعمیراتی FTDI، Silicon Labs CP210x، CH340 و Prolific PL2303.",
            vids = listOf("0x0403", "0x10C4", "0x1A86", "0x067B"),
            entries = listOf(
                DynamicUsbDriverRule(0x0403, 0x6001, "FTDI USB-Serial UART", "FTDI FT232R USB-Serial UART Bridge", DetectedProtocol.UART_SERIAL),
                DynamicUsbDriverRule(0x10C4, 0xEA60, "Silicon Labs CP210x UART", "Silicon Labs CP210x USB-to-UART Bridge", DetectedProtocol.UART_SERIAL),
                DynamicUsbDriverRule(0x1A86, 0x7523, "WCH CH340/CH341 USB-Serial", "WCH CH340/CH341 USB-Serial Adapter", DetectedProtocol.UART_SERIAL),
                DynamicUsbDriverRule(0x067B, 0x2303, "Prolific PL2303 USB-Serial", "Prolific PL2303 USB-Serial Bridge", DetectedProtocol.UART_SERIAL)
            )
        )
    )

    private fun parseHexOrDecInt(raw: String): Int {
        val clean = raw.trim()
        if (clean.isEmpty()) return -1
        return if (clean.startsWith("0x", ignoreCase = true)) {
            clean.substring(2).toIntOrNull(16) ?: -1
        } else {
            clean.toIntOrNull(10) ?: -1
        }
    }

    private fun isValidUsbId(id: Int): Boolean = id in 1..0xFFFF

    private fun isApprovedHttpsUrl(rawUrl: String): Boolean {
        val uri = runCatching { java.net.URI(rawUrl.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        if (scheme != "https") return false
        return APPROVED_PACKAGE_HOSTS.any { host == it || host.endsWith(".$it") }
    }

    private fun normalizeSha256(raw: String): String {
        val clean = raw.trim().lowercase(Locale.US)
        return if (SHA256_REGEX.matches(clean)) clean else ""
    }

    private fun parseProtocolHintStrict(raw: String): Pair<Boolean, DetectedProtocol?> {
        val clean = raw.trim()
        if (clean.isEmpty()) return true to null
        val matched = DetectedProtocol.values().firstOrNull { it.name.equals(clean, ignoreCase = true) }
        return if (matched != null) (true to matched) else (false to null)
    }

    private fun serializeCoreToJson(core: DriverCoreState): JSONObject {
        val obj = JSONObject()
        obj.put("id", core.id)
        obj.put("categoryBadge", core.categoryBadge)
        obj.put("nameEn", core.nameEn)
        obj.put("nameFa", core.nameFa)
        obj.put("version", core.installedVersion)
        obj.put("updatedAt", core.updatedAt)
        obj.put("changelogEn", core.changelogEn)
        obj.put("changelogFa", core.changelogFa)
        val vidsArr = JSONArray()
        core.vids.forEach { vidsArr.put(it) }
        obj.put("vids", vidsArr)
        val entriesArr = JSONArray()
        core.entries.forEach { rule ->
            val ro = JSONObject()
            ro.put("vid", "0x%04X".format(Locale.US, rule.vendorId))
            ro.put("pid", "0x%04X".format(Locale.US, rule.productId))
            ro.put("vendorName", rule.vendorName)
            ro.put("driverLabel", rule.driverLabel)
            ro.put("protocol", rule.protocolHint?.name ?: "")
            entriesArr.put(ro)
        }
        obj.put("entries", entriesArr)
        val pkgArr = JSONArray()
        core.pcPackages.forEach { pkg ->
            val po = JSONObject()
            po.put("id", pkg.id)
            po.put("titleEn", pkg.titleEn)
            po.put("titleFa", pkg.titleFa)
            po.put("fileName", pkg.fileName)
            po.put("url", pkg.url)
            po.put("isDirectDownload", pkg.isDirectDownload)
            if (pkg.sha256.isNotBlank()) po.put("sha256", pkg.sha256)
            pkgArr.put(po)
        }
        obj.put("pcPackages", pkgArr)
        return obj
    }

    private fun parseCoreFromJson(
        obj: JSONObject,
        markOtaUpdated: Boolean,
        seenVidPid: MutableMap<Int, DetectedProtocol?> = mutableMapOf(),
        remainingRuleBudget: Int = MAX_TOTAL_RULES
    ): DriverCoreState? {
        val id = obj.optString("id", "").trim()
        if (id.isEmpty()) return null
        val vidsArr = obj.optJSONArray("vids")
        val vids = mutableListOf<String>()
        if (vidsArr != null) {
            for (i in 0 until vidsArr.length()) {
                val rawVid = vidsArr.optString(i, "").trim()
                val vidInt = parseHexOrDecInt(rawVid)
                if (isValidUsbId(vidInt)) {
                    vids.add("0x%04X".format(Locale.US, vidInt))
                }
            }
        }
        val entriesArr = obj.optJSONArray("entries")
        val entries = mutableListOf<DynamicUsbDriverRule>()
        if (entriesArr != null) {
            for (i in 0 until entriesArr.length()) {
                if (entries.size >= remainingRuleBudget) break
                val eo = entriesArr.optJSONObject(i) ?: continue
                val vid = parseHexOrDecInt(eo.optString("vid", ""))
                val pid = parseHexOrDecInt(eo.optString("pid", ""))
                if (!isValidUsbId(vid) || !isValidUsbId(pid)) continue

                val (validProto, protoHint) = parseProtocolHintStrict(eo.optString("protocol", ""))
                if (!validProto) continue

                val key = (vid shl 16) or pid
                if (seenVidPid.containsKey(key)) {
                    // Reject duplicate/conflicting VID:PID entries silently to prevent protocol misdetection
                    continue
                }
                seenVidPid[key] = protoHint

                entries.add(
                    DynamicUsbDriverRule(
                        vendorId = vid,
                        productId = pid,
                        vendorName = eo.optString("vendorName", "").trim().take(80),
                        driverLabel = eo.optString("driverLabel", "").trim().take(120),
                        protocolHint = protoHint
                    )
                )
            }
        }
        val pkgArr = obj.optJSONArray("pcPackages")
        val pkgs = mutableListOf<DriverCorePcPackage>()
        if (pkgArr != null) {
            for (i in 0 until pkgArr.length()) {
                val po = pkgArr.optJSONObject(i) ?: continue
                val url = po.optString("url", "").trim()
                if (url.isEmpty() || !isApprovedHttpsUrl(url)) continue
                pkgs.add(
                    DriverCorePcPackage(
                        id = po.optString("id", "pkg_$i").trim(),
                        titleEn = po.optString("titleEn", "Driver Package").trim(),
                        titleFa = po.optString("titleFa", "بسته درایور").trim(),
                        fileName = po.optString("fileName", "driver.zip").trim(),
                        url = url,
                        isDirectDownload = po.optBoolean("isDirectDownload", false),
                        sha256 = normalizeSha256(po.optString("sha256", ""))
                    )
                )
            }
        }
        val version = obj.optString("version", BUILTIN_MANIFEST_VERSION).ifBlank { BUILTIN_MANIFEST_VERSION }
        return DriverCoreState(
            id = id,
            categoryBadge = obj.optString("categoryBadge", "CORE"),
            nameEn = obj.optString("nameEn", id),
            nameFa = obj.optString("nameFa", id),
            installedVersion = version,
            remoteVersion = null,
            hasUpdate = false,
            updatedAt = obj.optString("updatedAt", "2026-12-15"),
            changelogEn = obj.optString("changelogEn", ""),
            changelogFa = obj.optString("changelogFa", ""),
            vids = vids,
            entries = entries,
            pcPackages = pkgs,
            isOtaUpdated = markOtaUpdated
        )
    }

    private fun parseManifestJson(rawJson: String): ParsedManifest {
        val root = JSONObject(rawJson)
        val schemaVersion = root.optInt("schemaVersion", SUPPORTED_SCHEMA_VERSION)
        require(schemaVersion == SUPPORTED_SCHEMA_VERSION) {
            "Unsupported driver manifest schemaVersion: $schemaVersion (expected $SUPPORTED_SCHEMA_VERSION)"
        }
        val manifestVer = root.optString("manifestVersion", BUILTIN_MANIFEST_VERSION)
            .ifBlank { BUILTIN_MANIFEST_VERSION }
        val updatedAt = root.optString("updatedAt", "2026-12-15")
        val coresArr = root.optJSONArray("cores") ?: JSONArray()
        require(coresArr.length() <= MAX_CORES) {
            "Driver manifest exceeds max core limit ($MAX_CORES)"
        }
        val parsedCores = mutableListOf<DriverCoreState>()
        val seenVidPid = mutableMapOf<Int, DetectedProtocol?>()
        var totalRules = 0
        for (i in 0 until coresArr.length()) {
            val co = coresArr.optJSONObject(i) ?: continue
            val budget = (MAX_TOTAL_RULES - totalRules).coerceAtLeast(0)
            if (budget == 0) break
            parseCoreFromJson(
                obj = co,
                markOtaUpdated = false,
                seenVidPid = seenVidPid,
                remainingRuleBudget = budget
            )?.let { core ->
                totalRules += core.entries.size
                parsedCores.add(core)
            }
        }
        return ParsedManifest(
            manifestVersion = manifestVer,
            updatedAt = updatedAt,
            cores = parsedCores
        )
    }

    private fun loadPersistedOverrides(context: Context): MutableMap<String, DriverCoreState> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_INSTALLED_CORES_JSON, null)?.takeIf { it.isNotBlank() }
            ?: return linkedMapOf()
        val result = linkedMapOf<String, DriverCoreState>()
        runCatching {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val co = root.optJSONObject(key) ?: continue
                parseCoreFromJson(co, markOtaUpdated = true)?.let { parsed ->
                    result[parsed.id] = parsed
                }
            }
        }
        return result
    }

    private fun savePersistedOverrides(
        context: Context,
        overrides: Map<String, DriverCoreState>,
        manifestVersion: String? = null
    ) {
        val root = JSONObject()
        overrides.values.forEach { core ->
            root.put(core.id, serializeCoreToJson(core))
        }
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_INSTALLED_CORES_JSON, root.toString())
        if (!manifestVersion.isNullOrBlank()) {
            editor.putString(KEY_LAST_MANIFEST_VER, manifestVersion)
        }
        editor.apply()
    }

    fun builtInInitialSnapshot(): DriverCoreSnapshot {
        val ruleCount = BUILTIN_CORES.sumOf { it.entries.size }
        return DriverCoreSnapshot(
            cores = BUILTIN_CORES,
            installedManifestVersion = BUILTIN_MANIFEST_VERSION,
            lastCheckedMs = 0L,
            activeRuleCount = ruleCount
        )
    }

    private fun applySnapshotRules(cores: List<DriverCoreState>): Int {
        val allRules = cores.flatMap { it.entries }
        UsbDriverRegistry.applyDynamicRules(allRules)
        return allRules.size
    }

    fun loadInstalledSnapshotAndApply(context: Context): DriverCoreSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val overrides = loadPersistedOverrides(context)
        val merged = linkedMapOf<String, DriverCoreState>()
        for (builtin in BUILTIN_CORES) {
            val saved = overrides[builtin.id]
            if (saved != null && UpdateChecker.compareSemver(saved.installedVersion, builtin.installedVersion) >= 0) {
                merged[builtin.id] = saved.copy(
                    isOtaUpdated = UpdateChecker.compareSemver(saved.installedVersion, builtin.installedVersion) > 0 ||
                        saved.entries.size != builtin.entries.size
                )
            } else {
                merged[builtin.id] = builtin
            }
        }
        overrides.forEach { (id, saved) ->
            if (!merged.containsKey(id)) {
                merged[id] = saved.copy(isOtaUpdated = true)
            }
        }
        val finalList = merged.values.toList()
        val activeRules = applySnapshotRules(finalList)
        val savedManifest = prefs.getString(KEY_LAST_MANIFEST_VER, BUILTIN_MANIFEST_VERSION)
            ?.takeIf { UpdateChecker.compareSemver(it, BUILTIN_MANIFEST_VERSION) >= 0 }
            ?: BUILTIN_MANIFEST_VERSION
        return DriverCoreSnapshot(
            cores = finalList,
            installedManifestVersion = savedManifest,
            lastCheckedMs = prefs.getLong(KEY_LAST_CHECK_MS, 0L),
            activeRuleCount = activeRules
        )
    }

    private fun httpGetText(url: String, acceptHeader: String = "application/json"): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 9000
            setRequestProperty("Accept", acceptHeader)
            setRequestProperty("User-Agent", "OTGFlashTool-DriverCoreUpdater/4.3.4")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchRemoteManifestText(): Pair<String, String> {
        val rawResult = runCatching {
            val text = httpGetText(RAW_MANIFEST_URL, "application/json")
            JSONObject(text) // Validate JSON
            text to "GitHub Raw"
        }
        if (rawResult.isSuccess) return rawResult.getOrThrow()

        val apiText = httpGetText(GITHUB_CONTENTS_API_URL, "application/vnd.github+json")
        val apiJson = JSONObject(apiText)
        val b64 = apiJson.optString("content", "").replace("\n", "").replace("\r", "")
        if (b64.isBlank()) {
            throw rawResult.exceptionOrNull() ?: IllegalStateException("Manifest empty")
        }
        val decoded = String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8)
        JSONObject(decoded) // Validate decoded JSON
        return decoded to "GitHub Contents API"
    }

    fun checkForDriverCoreUpdates(
        context: Context,
        currentSnapshot: DriverCoreSnapshot
    ): DriverCoreUpdateCheckResult {
        val (manifestJson, sourceLabel) = fetchRemoteManifestText()
        val parsed = parseManifestJson(manifestJson)
        val remoteById = parsed.cores.associateBy { it.id }

        val updatedList = currentSnapshot.cores.map { local ->
            val remote = remoteById[local.id]
            if (remote != null) {
                val newer = UpdateChecker.isNewerVersion(remote.installedVersion, local.installedVersion) ||
                    (remote.installedVersion == local.installedVersion &&
                        remote.entries.size > local.entries.size)
                local.copy(
                    remoteVersion = remote.installedVersion,
                    hasUpdate = newer,
                    changelogEn = if (newer && remote.changelogEn.isNotBlank()) remote.changelogEn else local.changelogEn,
                    changelogFa = if (newer && remote.changelogFa.isNotBlank()) remote.changelogFa else local.changelogFa,
                    updatedAt = if (newer) remote.updatedAt else local.updatedAt,
                    pcPackages = if (remote.pcPackages.isNotEmpty()) remote.pcPackages else local.pcPackages,
                    // Stage remote entries on remoteCore cache via install callback using latest manifest if needed
                )
            } else {
                local.copy(remoteVersion = local.installedVersion, hasUpdate = false)
            }
        }.toMutableList()

        // Include any brand-new driver cores introduced remotely in future manifest releases
        parsed.cores.forEach { remote ->
            if (updatedList.none { it.id == remote.id }) {
                updatedList.add(
                    remote.copy(
                        installedVersion = "0.0.0",
                        remoteVersion = remote.installedVersion,
                        hasUpdate = true
                    )
                )
            }
        }

        val nowMs = System.currentTimeMillis()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_LAST_CHECK_MS, nowMs)
            .apply()

        val outdated = updatedList.count { it.hasUpdate }
        val newSnapshot = currentSnapshot.copy(
            cores = updatedList,
            lastCheckedMs = nowMs
        )
        return DriverCoreUpdateCheckResult(
            snapshot = newSnapshot,
            outdatedCount = outdated,
            remoteManifestVersion = parsed.manifestVersion,
            sourceLabel = sourceLabel
        )
    }

    fun downloadAndApplyCoreUpdate(
        context: Context,
        coreIdsToUpdate: Set<String>
    ): DriverCoreSnapshot {
        val (manifestJson, _) = fetchRemoteManifestText()
        val parsed = parseManifestJson(manifestJson)
        val remoteById = parsed.cores.associateBy { it.id }

        val overrides = loadPersistedOverrides(context)
        for (id in coreIdsToUpdate) {
            val remoteCore = remoteById[id] ?: continue
            overrides[id] = remoteCore.copy(
                remoteVersion = remoteCore.installedVersion,
                hasUpdate = false,
                isOtaUpdated = true
            )
        }
        savePersistedOverrides(context, overrides, parsed.manifestVersion)
        return loadInstalledSnapshotAndApply(context)
    }

    fun resetToBuiltInCores(context: Context): DriverCoreSnapshot {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_INSTALLED_CORES_JSON)
            .putString(KEY_LAST_MANIFEST_VER, BUILTIN_MANIFEST_VERSION)
            .apply()
        return loadInstalledSnapshotAndApply(context)
    }

    fun downloadPcDriverPackage(
        context: Context,
        pkg: DriverCorePcPackage,
        onLog: (String) -> Unit,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        isCancelled: () -> Boolean
    ): DownloadedLibraryItem {
        if (!isApprovedHttpsUrl(pkg.url)) {
            throw SecurityException("Blocked unapproved driver package URL: ${pkg.url}")
        }
        val validatedSha256 = normalizeSha256(pkg.sha256)
        val artifact = DownloadableArtifact(
            id = pkg.id,
            title = pkg.titleEn,
            category = LibraryArtifactCategory.STOCK_PORTAL,
            fileName = pkg.fileName,
            downloadUrl = pkg.url,
            sizeBytes = 0L,
            sha256 = validatedSha256,
            sourceLabel = "Official Driver Package",
            isDirectDownload = pkg.isDirectDownload,
            notesFa = pkg.titleFa,
            notesEn = pkg.titleEn
        )
        return FirmwareLibraryEngine.downloadArtifactToDevice(
            context = context,
            artifact = artifact,
            codename = "drivers",
            onLog = onLog,
            onProgress = onProgress,
            isCancelled = isCancelled
        )
    }
}
