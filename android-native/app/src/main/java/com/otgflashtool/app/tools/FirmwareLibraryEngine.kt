package com.otgflashtool.app.tools

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.otgflashtool.app.root.QueueItemType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.CancellationException

enum class LibraryArtifactCategory(
    val labelFa: String,
    val labelEn: String,
    val suggestedQueueType: QueueItemType
) {
    RECOVERY("کاستوم ریکاوری / بوت", "Recovery / Boot", QueueItemType.IMG_RECOVERY),
    CUSTOM_ROM("کاستوم رام (ZIP)", "Custom ROM (ZIP)", QueueItemType.ZIP_INSTALL),
    ROOT_MAGISK("روت (Magisk / KernelSU)", "Root Package", QueueItemType.ZIP_INSTALL),
    GAPPS("پکیج گوگل (GApps)", "Google Apps (GApps)", QueueItemType.ZIP_INSTALL),
    STOCK_PORTAL("رام رسمی / ابزار کارخانه", "Stock Firmware Portal", QueueItemType.ZIP_INSTALL)
}

data class DownloadableArtifact(
    val id: String,
    val title: String,
    val category: LibraryArtifactCategory,
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256: String,
    val sourceLabel: String,
    val isDirectDownload: Boolean,
    val notesFa: String,
    val notesEn: String
)

data class ModelPlaybook(
    val deviceTitle: String,
    val unlockMethodFa: String,
    val unlockMethodEn: String,
    val buttonComboFa: String,
    val buttonComboEn: String,
    val requiredFilesChecklistFa: List<String>,
    val requiredFilesChecklistEn: List<String>,
    val stepByStepFa: List<String>,
    val stepByStepEn: List<String>,
    val android4NoOtgNotesFa: String,
    val android4NoOtgNotesEn: String
)

data class DownloadedLibraryItem(
    val id: String,
    val fileName: String,
    val uriString: String,
    val savedPathLabel: String,
    val sizeBytes: Long,
    val sha256: String,
    val category: LibraryArtifactCategory,
    val codename: String,
    val downloadedAtMs: Long
)

object FirmwareLibraryEngine {

    private const val PREFS_NAME = "otg_flashtool_prefs"
    private const val KEY_LIBRARY_DOWNLOADS = "downloaded_firmware_library_v1"

    fun buildModelPlaybook(profile: DeviceSpecProfile): ModelPlaybook {
        val b = profile.brand.lowercase(Locale.US)
        val m = profile.model.lowercase(Locale.US)
        val isLegacy32 = !profile.is64Bit || profile.androidSdk in 1..22
        val isSamsung = b.contains("samsung") || m.startsWith("sm-") || m.startsWith("gt-")
        val isXiaomi = b.contains("xiaomi") || b.contains("redmi") || b.contains("poco")
        val isHuawei = b.contains("huawei") || b.contains("honor")
        val isPixelOrOnePlus = b.contains("google") || b.contains("pixel") || b.contains("oneplus") || b.contains("nothing") || b.contains("motorola")

        val unlockFa: String
        val unlockEn: String
        val comboFa: String
        val comboEn: String
        val checklistFa: List<String>
        val checklistEn: List<String>
        val stepsFa: List<String>
        val stepsEn: List<String>

        when {
            isSamsung -> {
                unlockFa = if (isLegacy32) {
                    "مدل‌های قدیمی سامسونگ (مثل Note 2 / S3 / S4) قفل OEM ندارند — فقط گزینه USB Debugging را روشن کنید."
                } else {
                    "تنظیمات ← Developer Options ← فعال‌سازی OEM Unlock ← خاموش کردن گوشی ← نگه داشتن هر دو ولوم و اتصال کابل OTG ← تایید Long-Press Unlock Bootloader (اطلاعات پاک می‌شود)."
                }
                unlockEn = if (isLegacy32) {
                    "Legacy Samsung models (Note 2 / S3 / S4) do not lock bootloader flashing via Odin/Download Mode."
                } else {
                    "Enable OEM Unlock in Developer Options -> Power off -> Hold Vol+ & Vol- while plugging OTG -> Long-press Vol+ to unlock bootloader (wipes data)."
                }
                comboFa = "Download Mode: ولوم بالا + ولوم پایین + اتصال کابل (یا Home + Vol Down + Power در مدل‌های قدیمی دکمه‌دار) | Recovery: ولوم بالا + Power (+ کابل OTG در مدل‌های جدید)."
                comboEn = "Download Mode: Vol+ & Vol- + USB cable (or Home + Vol- + Power on physical-Home devices) | Recovery: Vol+ + Power (+ USB cable)."
                checklistFa = if (isLegacy32) {
                    listOf(
                        "رام رسمی تک‌فایله یا ۴‌فایله (.tar.md5) یا فایل ریکاوری TWRP.tar مخصوص ${profile.codename}",
                        "فایل ZIP کاستوم رام سازگار با معماری 32-bit (مثلاً LineageOS / e/OS Legacy)",
                        "در صورت نیاز: پکیج سبک GApps (ARM 32-bit) + فایل Magisk.apk/.zip برای روت"
                    )
                } else {
                    listOf(
                        "یا پکیج رسمی ۴ فایله سامسونگ (BL + AP + CP + CSC) از سرور SamFW/Bifrost",
                        "یا برای کاستوم رام: فایل TWRP (.tar) + پچ vbmeta_disabled.tar + ZIP کاستوم رام/GSI + Magisk",
                        "حتماً قبل از تغییر رام، از بخش «کیت پرو ← بکاپ ضدپرش IMEI» فایل EFS/sec_efs را بکاپ بگیرید"
                    )
                }
                checklistEn = listOf(
                    "Stock Odin 4-file firmware (BL/AP/CP/CSC) OR TWRP.tar + vbmeta_disabled for ${profile.codename}",
                    "Custom ROM ZIP (${if (profile.is64Bit) "arm64" else "arm"}) + optional GApps + Magisk",
                    "Always run 1-Tap EFS/sec_efs Anti-IMEI Backup in Pro Suite before flashing"
                )
                stepsFa = listOf(
                    "گوشی مقصد را به Download Mode ببرید و در تب «فلش» فایل BL/AP/CP/CSC یا TWRP را فلش کنید.",
                    "در صورت نصب کاستوم رام/TWRP: قبل از بالا آمدن سیستم، با کلیدهای ریکاوری وارد TWRP شوید و Format Data را بزنید.",
                    "فایل‌های دانلودشده از کتابخانه پایین را با دکمه «افزودن به صف» انتخاب کنید (ROM + GApps + Magisk) و با «فلش چندگانه» یا Sideload نصب کنید."
                )
                stepsEn = listOf(
                    "Boot into Download Mode and flash stock Odin tarballs or TWRP recovery in the Flash tab.",
                    "Boot straight into Recovery after flashing TWRP (Format Data if coming from encrypted stock).",
                    "Download ROM + GApps + Magisk below, tap Add to Queue, and flash together via Recovery/Sideload."
                )
            }

            isXiaomi -> {
                unlockFa = "فعال‌سازی Mi Unlock Status در Developer Options + حساب شیائومی ← ورود به Fastboot ← تایید آنلاک (معمولاً ۷ روز انتظار دارد؛ در برخی مدل‌های MTK بدون انتظار انجام می‌شود)."
                unlockEn = "Bind Mi Account in Developer Options -> Mi Unlock Status -> Boot Fastboot -> Unlock via Mi Unlock (or MTK instant exploit)."
                comboFa = "Fastboot: ولوم پایین + پاور | Recovery (TWRP/OrangeFox): ولوم بالا + پاور."
                comboEn = "Fastboot: Vol Down + Power | Recovery: Vol Up + Power."
                checklistFa = listOf(
                    "فایل ریکاوری OrangeFox یا TWRP (توصیه‌شده: OrangeFox برای مدیریت رمزگشایی شیائومی)",
                    "فایل ZIP کاستوم رام (HyperOS / Xiaomi.eu / crDroid / LineageOS / Evolution X) با کدنام دقیق ${profile.codename}",
                    "فایل Magisk.apk یا KernelSU برای روت + در رام‌های بدون گوگل: MindTheGapps/NikGApps"
                )
                checklistEn = listOf(
                    "OrangeFox or TWRP recovery build specifically for ${profile.codename}",
                    "ROM ZIP (${profile.codename}: LineageOS / crDroid / Xiaomi.eu)",
                    "Optional GApps (if vanilla build) + Magisk APK/ZIP"
                )
                stepsFa = listOf(
                    "فایل ریکاوری (OrangeFox یا TWRP) و کاستوم رام را مستقیماً از باکس دانلود پایین بگیرید.",
                    if (profile.isAb) "چون گوشی A/B است، فایل recovery.img یا boot.img را در تب ADB/Fastboot فلش کنید یا fastboot boot بزنید." else "در حالت Fastboot ایمیج ریکاوری را در پارتیشن recovery فلش کرده و مستقیماً وارد ریکاوری شوید.",
                    "در ریکاوری Format Data را انجام دهید، سپس ROM + GApps + Magisk را از «صف چندگانه» یا Sideload نصب کنید."
                )
                stepsEn = listOf(
                    "Download the Recovery & ROM directly inside the Library below.",
                    if (profile.isAb) "Device uses A/B slots: flash boot/vendor_boot/recovery via Fastboot, then reboot recovery." else "Flash recovery.img in Fastboot Mode, then immediately boot into Recovery.",
                    "Wipe/Format Data, then queue ROM + GApps + Magisk together."
                )
            }

            isHuawei -> {
                unlockFa = "مدل‌های هواوی/آنر پس از EMUI 9 قفل بوت‌لودر دارند؛ برای مدل‌های Kirin/Qualcomm قدیمی با کد ۱۶ رقمی یا تست‌بوینت (EDL/USB COM 1.0) در ماژول هواوی/آنر قابل فلش هستند."
                unlockEn = "Huawei/Honor devices require bootloader unlock code or Kirin USB COM 1.0 / EDL testpoint for unsigned images; Stock UPDATE.APP dload works on locked bootloaders."
                comboFa = "Fastboot: ولوم پایین + اتصال کابل USB | حالت اضطراری dload: ولوم بالا + ولوم پایین + پاور."
                comboEn = "Fastboot: Hold Vol Down while plugging USB | dload Stock Upgrade: Vol+ & Vol- + Power."
                checklistFa = listOf(
                    "برای رام رسمی: فایل UPDATE.APP رسمی هواوی (در ماژول هواوی/آنر مستقیماً پارتیشن‌های BOOT/SYSTEM/CUST را استخراج کنید)",
                    "برای کاستوم رام (در صورت آنلاک): TWRP مخصوص EMUI + ایمیج Treble GSI (arm64-ab)"
                )
                checklistEn = listOf(
                    "Official UPDATE.APP (parse & flash partitions directly via Huawei/Honor module)",
                    "If bootloader unlocked: Treble GSI image (arm64-ab) + vbmeta"
                )
                stepsFa = listOf(
                    "برای گوشی‌های قفل‌شده یا رام کارخانه، از تب «همه برندها + باکس‌ها ← هواوی و آنر» فایل UPDATE.APP را انتخاب کنید.",
                    "برای گوشی‌های آنلاک‌شده، با Fastboot پارتیشن vbmeta (با غیرفعال‌سازی verity) و system (GSI) را فلش کنید."
                )
                stepsEn = listOf(
                    "Use the Huawei/Honor UPDATE.APP extractor in All Brands & Tools for stock partitions.",
                    "For unlocked devices, flash vbmeta (disable-verity) and Treble GSI system.img via FastbootD."
                )
            }

            isPixelOrOnePlus -> {
                unlockFa = "فعال‌سازی OEM Unlock در Developer Options ← ورود به Fastboot ← ارسال دستور `fastboot flashing unlock` در تب ADB/Fastboot (تایید روی صفحه گوشی با کلیدهای ولوم)."
                unlockEn = "Enable OEM Unlock in Developer Options -> Bootloader -> run `fastboot flashing unlock` in ADB/Fastboot tab."
                comboFa = "Fastboot/Bootloader: ولوم پایین + پاور | FastbootD: از داخل تب ADB/Fastboot بزنید."
                comboEn = "Bootloader: Vol Down + Power | FastbootD: trigger directly from ADB/Fastboot tab."
                checklistFa = listOf(
                    "فایل بوت/ریکاوری رسمی همراه رام (LineageOS خودش boot.img / vendor_boot.img را داخل سرور دارد!)",
                    "فایل ZIP کاستوم رام (${profile.codename}) + در صورت نیاز MindTheGapps + Magisk"
                )
                checklistEn = listOf(
                    "ROM's companion boot.img / init_boot.img / vendor_boot.img (available directly in LineageOS API below!)",
                    "ROM ZIP (${profile.codename}) + MindTheGapps + optional Magisk"
                )
                stepsFa = listOf(
                    "ابتدا در تب ADB/Fastboot دستور `flashing unlock` را بزنید (پاک‌شدن اطلاعات).",
                    "بوت/ریکاوری را از باکس دانلود پایین گرفته و در Fastboot فلش کنید (`fastboot flash boot`/`init_boot`).",
                    "وارد Recovery شوید، Apply Update → Apply from ADB را بزنید و فایل رام و GApps را با Sideload ارسال کنید."
                )
                stepsEn = listOf(
                    "Unlock bootloader via `fastboot flashing unlock` in ADB/Fastboot tab.",
                    "Download boot/recovery from Library below and flash via Fastboot.",
                    "Reboot to Recovery -> ADB Sideload -> flash ROM ZIP then GApps ZIP."
                )
            }

            else -> {
                unlockFa = "Developer Options ← فعال‌سازی OEM Unlocking و USB Debugging ← ورود به Fastboot و بررسی `flashing unlock` (یا در چیپست مدیاتک: آنلاک آنی BROM)."
                unlockEn = "Enable OEM Unlocking + USB Debugging -> Fastboot -> `fastboot flashing unlock` (or MTK BROM)."
                comboFa = "Fastboot: ولوم پایین + پاور | Recovery: ولوم بالا + پاور | EDL/BROM: ولوم بالا+پایین هنگام خاموشی."
                comboEn = "Fastboot: Vol Down + Power | Recovery: Vol Up + Power | EDL/BROM: Vol+ & Vol- while powered off."
                checklistFa = listOf(
                    "فایل ریکاوری (TWRP / Lineage Recovery) یا فایل `boot.img` / `vbmeta.img`",
                    "فایل رام اختصاصی مدل ${profile.codename} یا ایمیج عمومی Treble GSI (${if (profile.is64Bit) "arm64" else "arm32"})",
                    "فایل Magisk یا KernelSU برای دسترسی روت"
                )
                checklistEn = listOf(
                    "Recovery image (TWRP / Lineage) or stock boot.img / vbmeta.img",
                    "Device-specific ROM ZIP or Project Treble GSI image",
                    "Magisk / KernelSU package"
                )
                stepsFa = listOf(
                    "ابتدا با «کیت پرو ← بکاپ ضدپرش IMEI» فایل‌های NVRAM/EFS را ذخیره کنید.",
                    "فایل‌های موردنیاز را از کتابخانه پایین دانلود و به صف چندگانه اضافه کنید.",
                    "در صورت عدم وجود ریکاوری اختصاصی، از بخش «ریکاوری تلفیقی» برای پچ VBMeta و فلش مستقیم استفاده کنید."
                )
                stepsEn = listOf(
                    "Back up EFS/NVRAM first via Pro Suite Anti-IMEI Backup.",
                    "Download required images/ZIPs from the Library below and add to Multi-Queue.",
                    "Use Hybrid Recovery if no custom recovery exists for this model."
                )
            }
        }

        val a4Fa = "نکته مهم درباره گوشی‌های قدیمی (اندروید ۴) و بدون OTG:\n" +
            "• اگر گوشی خراب/مقصد اندروید ۴ دارد (مثل Galaxy Note 2 / S3 / S4): اصلاً نیازی به پشتیبانی OTG در آن گوشی نیست! گوشی اندروید ۴ در حالت Download/Fastboot/ADB به‌عنوان «گیرنده» وصل می‌شود و از گوشی اندروید ۵+ با همین برنامه ۱۰۰٪ فلش می‌شود.\n" +
            "• اگر گوشیِ خودتان (مبدا) اندروید ۴ است یا سخت‌افزارش OTG ندارد: کابل OTG روی سخت‌افزار بدون USB Host کار نمی‌کند؛ اما می‌توانید با روشن کردن هات‌اسپات از «اتصال بی‌سیم ADB (TCP 5555)» یا «NetOdin بی‌سیم» یا نصب فایل‌های دانلودشده همین کتابخانه داخل حافظه/کارت SD استفاده کنید.\n" +
            "• بررسی روت (Root Checker): نیاز به نصب برنامه Root Checker جداگانه نیست — بررسی کامل Magisk / KernelSU / APatch / uid=0 داخل بخش بالای همین تب «روت و کیت پیشرفته» آماده است."

        val a4En = "Important note for Android 4.x & No-OTG devices:\n" +
            "• If the TARGET phone runs Android 4.x (e.g. GT-N7100, S3, S4): it does NOT need OTG support! Connect it via OTG from any Android 5.0+ host running this app — Download Mode, Odin, ADB & Recovery all work 100%.\n" +
            "• If the HOST phone itself lacks USB OTG Host hardware or is Android 4.x: physical USB host cable flashing isn't possible on hardware without USB Host; instead, use built-in Wi-Fi ADB TCP (5555), Wireless NetOdin, or self-flash downloaded files via SDCard/Recovery.\n" +
            "• Built-in Root Checker: No external Root Checker APK is required — use the Root Check panel at the top of the Root & Toolkit tab."

        return ModelPlaybook(
            deviceTitle = "${profile.brand} ${profile.model} (${profile.codename})",
            unlockMethodFa = unlockFa,
            unlockMethodEn = unlockEn,
            buttonComboFa = comboFa,
            buttonComboEn = comboEn,
            requiredFilesChecklistFa = checklistFa,
            requiredFilesChecklistEn = checklistEn,
            stepByStepFa = stepsFa,
            stepByStepEn = stepsEn,
            android4NoOtgNotesFa = a4Fa,
            android4NoOtgNotesEn = a4En
        )
    }

    /**
     * Queries real public firmware, recovery, root & GApps APIs and builds a unified list of
     * downloadable files tailored to [profile]. No fake links or mock placeholders.
     */
    fun fetchLibraryDownloads(
        profile: DeviceSpecProfile,
        onLog: (String) -> Unit
    ): List<DownloadableArtifact> {
        val code = profile.codename.trim().lowercase(Locale.US)
        val out = mutableListOf<DownloadableArtifact>()
        val encCode = URLEncoder.encode(code, "UTF-8")

        // 1) OrangeFox Official API (Direct ZIP download)
        if (code.isNotBlank()) {
            runCatching {
                val body = httpGetText("https://api.orangefox.download/v3/releases/?codename=$encCode&limit=2")
                if (body != null) {
                    val data = JSONObject(body).optJSONArray("data")
                    if (data != null && data.length() > 0) {
                        val rel = data.getJSONObject(0)
                        val filename = rel.optString("filename", "OrangeFox-$code.zip")
                        val size = rel.optLong("size", 0L)
                        val ver = rel.optString("version", "")
                        val type = rel.optString("type", "")
                        val md5 = rel.optString("md5", "")
                        val urlDirect = rel.optString("url", "").ifBlank {
                            val mirrors = rel.optJSONObject("mirrors")
                            val firstKey = mirrors?.keys()?.let { if (it.hasNext()) it.next() else null }
                            if (firstKey != null) mirrors?.optString(firstKey, "").orEmpty() else ""
                        }
                        if (urlDirect.startsWith("http")) {
                            out.add(
                                DownloadableArtifact(
                                    id = "ofox_$code",
                                    title = "OrangeFox Recovery $ver ($type)",
                                    category = LibraryArtifactCategory.RECOVERY,
                                    fileName = filename,
                                    downloadUrl = urlDirect,
                                    sizeBytes = size,
                                    sha256 = if (md5.isNotBlank()) "MD5:$md5" else "",
                                    sourceLabel = "OrangeFox Official API",
                                    isDirectDownload = true,
                                    notesFa = "ریکاوری لمسی رسمی آماده نصب در صف یا Fastboot/TWRP برای $code",
                                    notesEn = "Official OrangeFox ZIP build ready for Recovery/Fastboot"
                                )
                            )
                            onLog("OrangeFox API: پیدا شد ($filename)")
                        }
                    }
                }
            }
        }

        // 2) TWRP Official dl.twrp.me check + link
        if (code.isNotBlank()) {
            runCatching {
                val pageUrl = "https://dl.twrp.me/$encCode/"
                val html = httpGetText(pageUrl)
                if (html != null) {
                    val m = Regex("""href=["']([^"']*twrp-[0-9._-]+-[^"']+\.(?:img|tar))(?:\.html)?["']""").find(html)
                    val matchedPath = m?.groupValues?.getOrNull(1).orEmpty()
                    val fname = matchedPath.substringAfterLast('/').ifBlank { "twrp-$code.img" }
                    val deviceLink = "https://dl.twrp.me/$encCode/$fname"
                    out.add(
                        DownloadableArtifact(
                            id = "twrp_$code",
                            title = "TWRP Official Recovery ($fname)",
                            category = LibraryArtifactCategory.RECOVERY,
                            fileName = fname,
                            downloadUrl = pageUrl,
                            sizeBytes = 0L,
                            sha256 = "",
                            sourceLabel = "TWRP Official",
                            isDirectDownload = false,
                            notesFa = "بیلد رسمی روی dl.twrp.me موجود است (به دلیل نیاز سرور TWRP به Referer از صفحه رسمی باز و دانلود می‌شود)",
                            notesEn = "Official build found on dl.twrp.me (opens official mirror download page)"
                        )
                    )
                    onLog("TWRP Official: موجود برای $code ($deviceLink)")
                }
            }
        }

        // 3) LineageOS Official v2 API (Direct ROM ZIP + Companion boot/recovery IMG!)
        if (code.isNotBlank()) {
            runCatching {
                val body = httpGetText("https://download.lineageos.org/api/v2/devices/$encCode/builds")
                if (body != null) {
                    val arr = JSONArray(body)
                    if (arr.length() > 0) {
                        val b = arr.getJSONObject(0)
                        val ver = b.optString("version", "")
                        val files = b.optJSONArray("files")
                        if (files != null) {
                            for (i in 0 until files.length()) {
                                val f = files.getJSONObject(i)
                                val fname = f.optString("filename", "")
                                val url = f.optString("url", "")
                                val size = f.optLong("size", 0L)
                                val sha = f.optString("sha256", "")
                                if (url.startsWith("http") && fname.isNotBlank()) {
                                    val isImg = fname.endsWith(".img", ignoreCase = true)
                                    out.add(
                                        DownloadableArtifact(
                                            id = "los_${code}_$i",
                                            title = if (isImg) "LineageOS $ver Companion ($fname)" else "LineageOS $ver Official ROM",
                                            category = if (isImg) LibraryArtifactCategory.RECOVERY else LibraryArtifactCategory.CUSTOM_ROM,
                                            fileName = fname,
                                            downloadUrl = url,
                                            sizeBytes = size,
                                            sha256 = sha,
                                            sourceLabel = "LineageOS v2 API",
                                            isDirectDownload = true,
                                            notesFa = if (isImg) "ایمیج همراه رسمی LineageOS (برای فلش قبل از Sideload رام)" else "رام رسمی LineageOS با تایید SHA-256",
                                            notesEn = if (isImg) "Official LineageOS companion boot/recovery image" else "Official LineageOS ROM ZIP with SHA-256 verification"
                                        )
                                    )
                                }
                            }
                            onLog("LineageOS API: ${files.length()} فایل برای $code پیدا شد")
                        }
                    }
                }
            }
        }

        // 4) crDroid Official OTA JSON (15.0 / 14.0)
        if (code.isNotBlank()) {
            runCatching {
                val j15 = httpGetText("https://raw.githubusercontent.com/crdroidandroid/android_vendor_crDroidOTA/15.0/$encCode.json")
                val j = j15 ?: httpGetText("https://raw.githubusercontent.com/crdroidandroid/android_vendor_crDroidOTA/14.0/$encCode.json")
                if (j != null) {
                    val obj = JSONObject(j).optJSONArray("response")?.optJSONObject(0)
                    val url = obj?.optString("download", "").orEmpty()
                    val fname = obj?.optString("filename", "crDroid-$code.zip").orEmpty()
                    val ver = obj?.optString("version", "").orEmpty()
                    val size = obj?.optLong("size", 0L) ?: 0L
                    val sha = obj?.optString("sha256", "").orEmpty()
                    if (url.startsWith("http")) {
                        out.add(
                            DownloadableArtifact(
                                id = "crdroid_$code",
                                title = "crDroid $ver Official ROM",
                                category = LibraryArtifactCategory.CUSTOM_ROM,
                                fileName = fname,
                                downloadUrl = url,
                                sizeBytes = size,
                                sha256 = sha,
                                sourceLabel = "crDroid Official OTA",
                                isDirectDownload = true,
                                notesFa = "کاستوم رام فوق‌سریع با قابلیت شخصی‌سازی کامل و آپدیت رسمی",
                                notesEn = "Official crDroid OTA package"
                            )
                        )
                        onLog("crDroid OTA: پیدا شد ($fname)")
                    }
                }
            }
        }

        // 5) Official MindTheGapps matching device ABI/architecture (via GitHub API)
        runCatching {
            val archRepo = if (profile.is64Bit) "MindTheGapps/14.0.0-arm64" else "MindTheGapps/13.0.0-arm"
            val gh = httpGetText("https://api.github.com/repos/$archRepo/releases/latest")
            if (gh != null) {
                val rel = JSONObject(gh)
                val assets = rel.optJSONArray("assets")
                val tag = rel.optString("tag_name", "")
                if (assets != null && assets.length() > 0) {
                    val a = (0 until assets.length())
                        .map { assets.getJSONObject(it) }
                        .firstOrNull { it.optString("name").endsWith(".zip", ignoreCase = true) }
                    if (a != null) {
                        val url = a.optString("browser_download_url", "")
                        val fname = a.optString("name", "")
                        val size = a.optLong("size", 0L)
                        if (url.startsWith("http")) {
                            out.add(
                                DownloadableArtifact(
                                    id = "gapps_${archRepo.hashCode()}",
                                    title = "MindTheGapps $tag (${if (profile.is64Bit) "ARM64" else "ARM 32-bit"})",
                                    category = LibraryArtifactCategory.GAPPS,
                                    fileName = fname,
                                    downloadUrl = url,
                                    sizeBytes = size,
                                    sha256 = "",
                                    sourceLabel = "GitHub Releases",
                                    isDirectDownload = true,
                                    notesFa = "پکیج استاندارد Google Play مطابق معماری ${if (profile.is64Bit) "64-bit" else "32-bit"} این گوشی",
                                    notesEn = "Matched Google Play Apps ZIP for this device architecture"
                                )
                            )
                        }
                    }
                }
            }
        }

        // 6) Magisk Official Latest Release (GitHub API)
        runCatching {
            val gh = httpGetText("https://api.github.com/repos/topjohnwu/Magisk/releases/latest")
            if (gh != null) {
                val rel = JSONObject(gh)
                val tag = rel.optString("tag_name", "")
                val assets = rel.optJSONArray("assets")
                val apkAsset = if (assets != null) {
                    (0 until assets.length()).map { assets.getJSONObject(it) }
                        .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                } else null
                if (apkAsset != null) {
                    val url = apkAsset.optString("browser_download_url", "")
                    val fname = apkAsset.optString("name", "Magisk-$tag.apk")
                    val size = apkAsset.optLong("size", 0L)
                    if (url.startsWith("http")) {
                        out.add(
                            DownloadableArtifact(
                                id = "magisk_$tag",
                                title = "Magisk $tag (APK & Flashable ZIP)",
                                category = LibraryArtifactCategory.ROOT_MAGISK,
                                fileName = fname,
                                downloadUrl = url,
                                sizeBytes = size,
                                sha256 = "",
                                sourceLabel = "GitHub Official",
                                isDirectDownload = true,
                                notesFa = "هم به‌عنوان برنامه مدیریت روت نصب می‌شود و هم مستقیماً در TWRP/Sideload قابل فلش است",
                                notesEn = "Official Magisk APK (also directly flashable in TWRP/Sideload)"
                            )
                        )
                    }
                }
            }
        }

        // 7) KernelSU Official Latest Release (GitHub API)
        runCatching {
            val gh = httpGetText("https://api.github.com/repos/tiann/KernelSU/releases/latest")
            if (gh != null) {
                val rel = JSONObject(gh)
                val tag = rel.optString("tag_name", "")
                val assets = rel.optJSONArray("assets")
                val apkAsset = if (assets != null) {
                    (0 until assets.length()).map { assets.getJSONObject(it) }
                        .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                } else null
                if (apkAsset != null) {
                    val url = apkAsset.optString("browser_download_url", "")
                    val fname = apkAsset.optString("name", "KernelSU-$tag.apk")
                    val size = apkAsset.optLong("size", 0L)
                    if (url.startsWith("http")) {
                        out.add(
                            DownloadableArtifact(
                                id = "ksu_$tag",
                                title = "KernelSU Manager $tag",
                                category = LibraryArtifactCategory.ROOT_MAGISK,
                                fileName = fname,
                                downloadUrl = url,
                                sizeBytes = size,
                                sha256 = "",
                                sourceLabel = "GitHub Official",
                                isDirectDownload = true,
                                notesFa = "مدیریت روت سطح کرنل (مخفی‌سازی قوی‌تر روت برای اپ‌های بانکی)",
                                notesEn = "Kernel-level root manager APK"
                            )
                        )
                    }
                }
            }
        }

        // 8) Brand-specific Official Stock Firmware Portals (Samsung, Xiaomi/Redmi/POCO, Pixel, OnePlus, Motorola, Huawei)
        val bLow = profile.brand.lowercase(Locale.US)
        val mRaw = profile.model.trim()
        val fullHint = "$bLow $mRaw $code".lowercase(Locale.US)

        when {
            bLow.contains("samsung") || mRaw.startsWith("SM-", ignoreCase = true) || mRaw.startsWith("GT-", ignoreCase = true) -> {
                val smMatch = Regex("""(?:SM|GT)-[A-Za-z0-9]+""", RegexOption.IGNORE_CASE)
                    .find(profile.socOrBoard + " " + profile.model)?.value
                    ?: mRaw.ifBlank { code }
                val encModel = URLEncoder.encode(smMatch, "UTF-8")
                out.add(
                    DownloadableArtifact(
                        id = "samfw_$smMatch",
                        title = "Stock 4-File Odin Firmware ($smMatch)",
                        category = LibraryArtifactCategory.STOCK_PORTAL,
                        fileName = "${smMatch}_SamFW",
                        downloadUrl = "https://samfw.com/firmware/$encModel",
                        sizeBytes = 0L,
                        sha256 = "",
                        sourceLabel = "SamFW Direct Portal",
                        isDirectDownload = false,
                        notesFa = "دانلود مستقیم رام رسمی ۴ فایله (BL+AP+CP+CSC) — قابل استفاده در تب فلش یا استخراج boot برای AP پچ‌شده",
                        notesEn = "Official Samsung 4-file firmware repository (BL+AP+CP+CSC) for Odin Flash or Patched AP"
                    )
                )
            }

            fullHint.contains("xiaomi") || fullHint.contains("redmi") || fullHint.contains("poco") -> {
                out.add(
                    DownloadableArtifact(
                        id = "xmfu_$code",
                        title = "Xiaomi / HyperOS / MIUI Stock Firmware ($code)",
                        category = LibraryArtifactCategory.STOCK_PORTAL,
                        fileName = "${code}_XM_Firmware",
                        downloadUrl = "https://xmfirmwareupdater.com/miui/$encCode/",
                        sizeBytes = 0L,
                        sha256 = "",
                        sourceLabel = "XM Firmware Updater",
                        isDirectDownload = false,
                        notesFa = "آرشیو رسمی Fastboot و Recovery رام‌های استوک شیائومی/ردمی/پوکو دقیقاً برای کدنام $code",
                        notesEn = "Official Fastboot & Recovery Stock ROM archive matched to Xiaomi codename $code"
                    )
                )
            }

            fullHint.contains("google") || fullHint.contains("pixel") -> {
                out.add(
                    DownloadableArtifact(
                        id = "pixel_factory_$code",
                        title = "Google Pixel Official Factory Images ($code)",
                        category = LibraryArtifactCategory.STOCK_PORTAL,
                        fileName = "${code}_Factory_Images",
                        downloadUrl = "https://developers.google.com/android/images#$encCode",
                        sizeBytes = 0L,
                        sha256 = "",
                        sourceLabel = "Google Factory Images",
                        isDirectDownload = false,
                        notesFa = "ایمیج‌های رسمی کارخانه گوگل (Fastboot + boot/init_boot استوک برای Unroot و فلش تمیز)",
                        notesEn = "Official Google Factory Images & stock boot/init_boot for Pixel devices"
                    )
                )
            }

            fullHint.contains("oneplus") -> {
                out.add(
                    DownloadableArtifact(
                        id = "oneplus_stock_$code",
                        title = "OnePlus OxygenOS Official Stock Portal ($code)",
                        category = LibraryArtifactCategory.STOCK_PORTAL,
                        fileName = "${code}_OxygenOS",
                        downloadUrl = "https://oxygenupdater.com/",
                        sizeBytes = 0L,
                        sha256 = "",
                        sourceLabel = "Oxygen Updater",
                        isDirectDownload = false,
                        notesFa = "دریافت فایل کامل Full OTA رسمی وان‌پلاس (قابل استخراج boot/init_boot در ابزار Payload.bin)",
                        notesEn = "Official OnePlus Full OTA packages (extract boot/init_boot via built-in Payload Dumper)"
                    )
                )
            }

            fullHint.contains("motorola") || fullHint.contains("moto") || fullHint.contains("lenovo") -> {
                out.add(
                    DownloadableArtifact(
                        id = "moto_stock_$code",
                        title = "Motorola Official Stock Firmware ($code)",
                        category = LibraryArtifactCategory.STOCK_PORTAL,
                        fileName = "${code}_Lolinet",
                        downloadUrl = "https://mirrors.lolinet.com/firmware/lenomola/",
                        sizeBytes = 0L,
                        sha256 = "",
                        sourceLabel = "Lolinet Official Mirror",
                        isDirectDownload = false,
                        notesFa = "رام‌های رسمی کارخانه موتورولا (فایل‌های Fastboot / flashfile.xml قابل فلش در تب همه برندها)",
                        notesEn = "Official Motorola Fastboot factory firmware mirror"
                    )
                )
            }

            fullHint.contains("sony") || fullHint.contains("xperia") -> {
                out.add(
                    DownloadableArtifact(
                        id = "sony_stock_$code",
                        title = "Sony Xperia Stock Firmware Check ($code)",
                        category = LibraryArtifactCategory.STOCK_PORTAL,
                        fileName = "${code}_XperiCheck",
                        downloadUrl = "https://xpericheck.com/",
                        sizeBytes = 0L,
                        sha256 = "",
                        sourceLabel = "XperiCheck",
                        isDirectDownload = false,
                        notesFa = "بررسی و دریافت رام‌های رسمی سونی اکسپریا (.ftf و فایل‌های FlashMode)",
                        notesEn = "Official Sony Xperia firmware tracker"
                    )
                )
            }
        }

        return out
    }

    /**
     * Streams a downloadable artifact directly from CDN/GitHub into the user's Downloads/OTGFlashTool folder
     * while reporting live progress and computing SHA-256 digest.
     */
    fun downloadArtifactToDevice(
        context: Context,
        artifact: DownloadableArtifact,
        codename: String,
        onLog: (String) -> Unit,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): DownloadedLibraryItem {
        val safeCode = codename.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "universal" }
        val safeFile = artifact.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "download.bin" }

        var currentUrl = artifact.downloadUrl
        var conn: HttpURLConnection? = null
        for (hop in 0 until 6) {
            if (isCancelled()) throw CancellationException("دانلود لغو شد.")
            val c = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12000
                readTimeout = 25000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "OTGFlashTool/3.8")
            }
            val code = c.responseCode
            if (code in 300..399) {
                val loc = c.getHeaderField("Location").orEmpty()
                c.disconnect()
                if (loc.isBlank()) throw IllegalStateException("تغییر مسیر نامعتبر HTTP $code")
                currentUrl = URL(URL(currentUrl), loc).toString()
                continue
            }
            if (code !in 200..299) {
                c.disconnect()
                throw IllegalStateException("خطای سرور هنگام دانلود (HTTP $code)")
            }
            conn = c
            break
        }
        val activeConn = conn ?: throw IllegalStateException("تعداد ریدایرکت‌های دانلود بیش از حد بود.")

        val contentLenHeader = activeConn.getHeaderField("Content-Length")?.toLongOrNull() ?: -1L
        val expectedTotal = if (contentLenHeader > 0L) contentLenHeader else maxOf(artifact.sizeBytes, 1L)
        onLog("شروع دانلود مستقیم: $safeFile ($expectedTotal بایت)...")

        var outUri: Uri? = null
        var pathLabel = ""
        val digest = MessageDigest.getInstance("SHA-256")
        var totalRead = 0L

        try {
            val outStream = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relPath = "${Environment.DIRECTORY_DOWNLOADS}/OTGFlashTool/$safeCode"
                val cv = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeFile)
                    put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                    put(MediaStore.Downloads.RELATIVE_PATH, relPath)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)
                    ?: throw IllegalStateException("امکان ایجاد فایل در پوشه Downloads وجود ندارد.")
                outUri = uri
                pathLabel = "Downloads/OTGFlashTool/$safeCode/$safeFile"
                context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("خطا در باز کردن خروجی فایل")
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
                val dir = File(baseDir, "OTGFlashTool/$safeCode")
                dir.mkdirs()
                val outFile = File(dir, safeFile)
                outUri = Uri.fromFile(outFile)
                pathLabel = outFile.absolutePath
                FileOutputStream(outFile)
            }

            outStream.use { os ->
                activeConn.inputStream.use { ins ->
                    val buf = ByteArray(64 * 1024)
                    var lastEmit = 0L
                    while (true) {
                        if (isCancelled()) throw CancellationException("دانلود توسط کاربر متوقف شد.")
                        val r = ins.read(buf)
                        if (r <= 0) break
                        os.write(buf, 0, r)
                        digest.update(buf, 0, r)
                        totalRead += r.toLong()
                        if (totalRead - lastEmit >= 256 * 1024L || totalRead == expectedTotal) {
                            lastEmit = totalRead
                            onProgress(totalRead, expectedTotal)
                        }
                    }
                    os.flush()
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && outUri != null) {
                val doneCv = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                runCatching { context.contentResolver.update(outUri!!, doneCv, null, null) }
            }

            val shaHex = digest.digest().joinToString("") { "%02x".format(it) }
            if (artifact.sha256.length == 64 && !artifact.sha256.equals(shaHex, ignoreCase = true)) {
                throw IllegalStateException("عدم تطابق SHA-256 فایل دانلودشده! (ممکن است فایل ناقص باشد)")
            }

            onProgress(totalRead, totalRead)
            onLog("دانلود کامل شد ✅ ($pathLabel · SHA256=${shaHex.take(12)}...)")
            return DownloadedLibraryItem(
                id = "dl_${System.currentTimeMillis()}",
                fileName = safeFile,
                uriString = outUri.toString(),
                savedPathLabel = pathLabel,
                sizeBytes = totalRead,
                sha256 = shaHex,
                category = artifact.category,
                codename = safeCode,
                downloadedAtMs = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            if (outUri != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching { context.contentResolver.delete(outUri!!, null, null) }
                } else {
                    runCatching { outUri?.path?.let { File(it).delete() } }
                }
            }
            throw e
        } finally {
            activeConn.disconnect()
        }
    }

    fun loadDownloadedItems(context: Context): List<DownloadedLibraryItem> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LIBRARY_DOWNLOADS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<DownloadedLibraryItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val catName = o.optString("category", LibraryArtifactCategory.CUSTOM_ROM.name)
                val cat = LibraryArtifactCategory.values().firstOrNull { it.name == catName }
                    ?: LibraryArtifactCategory.CUSTOM_ROM
                list.add(
                    DownloadedLibraryItem(
                        id = o.getString("id"),
                        fileName = o.getString("fileName"),
                        uriString = o.getString("uriString"),
                        savedPathLabel = o.optString("savedPathLabel", ""),
                        sizeBytes = o.optLong("sizeBytes", 0L),
                        sha256 = o.optString("sha256", ""),
                        category = cat,
                        codename = o.optString("codename", ""),
                        downloadedAtMs = o.optLong("downloadedAtMs", 0L)
                    )
                )
            }
            list.sortedByDescending { it.downloadedAtMs }
        }.getOrDefault(emptyList())
    }

    fun saveDownloadedItems(context: Context, items: List<DownloadedLibraryItem>) {
        val arr = JSONArray()
        items.take(40).forEach { item ->
            val o = JSONObject()
            o.put("id", item.id)
            o.put("fileName", item.fileName)
            o.put("uriString", item.uriString)
            o.put("savedPathLabel", item.savedPathLabel)
            o.put("sizeBytes", item.sizeBytes)
            o.put("sha256", item.sha256)
            o.put("category", item.category.name)
            o.put("codename", item.codename)
            o.put("downloadedAtMs", item.downloadedAtMs)
            arr.put(o)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIBRARY_DOWNLOADS, arr.toString())
            .apply()
    }

    private fun httpGetText(urlStr: String): String? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "OTGFlashTool/3.8")
            setRequestProperty("Accept", "application/json, text/html")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }
}
