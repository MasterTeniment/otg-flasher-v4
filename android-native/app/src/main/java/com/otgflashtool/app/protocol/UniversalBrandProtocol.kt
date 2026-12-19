package com.otgflashtool.app.protocol

import android.content.ContentResolver
import android.net.Uri
import android.util.Xml
import com.otgflashtool.app.tools.MultiAppToolboxEngine
import com.otgflashtool.app.usb.DetectedProtocol
import com.otgflashtool.app.usb.UsbBinding
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.CancellationException
import java.util.zip.ZipInputStream

data class BrandOemCommand(
    val labelFa: String,
    val labelEn: String,
    val command: String,
    val requiresConfirm: Boolean = false
)

enum class BrandFlashProfile(
    val displayNameFa: String,
    val displayNameEn: String,
    val usbVidLabel: String,
    val keyComboFa: String,
    val keyComboEn: String,
    val guideFa: String,
    val guideEn: String,
    val oemCommands: List<BrandOemCommand>
) {
    ALL_FASTBOOT(
        displayNameFa = "همه برندها (Fastboot)",
        displayNameEn = "All Brands (Fastboot)",
        usbVidLabel = "0xFF/0x42/0x03 · Global",
        keyComboFa = "ولوم پایین + پاور (در خاموشی) یا adb reboot bootloader",
        keyComboEn = "Vol Down + Power (powered off) or adb reboot bootloader",
        guideFa = "فلش مستقیم تمام گوشی‌های دارای استاندارد Google Fastboot / FastbootD، بررسی پارتیشن‌ها و اجرای فایل‌های .zip یا .img.",
        guideEn = "Universal Android Fastboot / FastbootD flasher, partition variable reader & .zip/.img batch flashing.",
        oemCommands = listOf(
            BrandOemCommand("خواندن متغیرها (getvar:all)", "Read All Vars (getvar:all)", "getvar:all"),
            BrandOemCommand("ورود به FastbootD", "Reboot FastbootD", "reboot-fastboot"),
            BrandOemCommand("بررسی قابلیت آنلاک", "Check Unlock Ability", "flashing get_unlock_ability"),
            BrandOemCommand("وضعیت قفل (مدیاتک/قدیمی)", "Check Unlocked (LK)", "getvar:unlocked"),
            BrandOemCommand("آنلاک قدیمی / مدیاتک (oem unlock)", "oem unlock (MTK/Legacy)", "oem unlock", requiresConfirm = true),
            BrandOemCommand("اطلاعات بوت‌لودر OEM", "OEM Device Info", "oem device-info")
        )
    ),
    XIAOMI_REDMI_POCO(
        displayNameFa = "شیائومی / ردمی / پوکو (Xiaomi)",
        displayNameEn = "Xiaomi / Redmi / POCO",
        usbVidLabel = "0x2717 / 0x18D1 / 0x05C6",
        keyComboFa = "ولوم پایین + پاور هم‌زمان هنگام روشن شدن (FASTBOOT با خرگوش/متن نارنجی)",
        keyComboEn = "Hold Vol Down + Power during boot (FASTBOOT Mode)",
        guideFa = "پشتیبانی از Fastboot و FastbootD گوشی‌های Xiaomi, Redmi و POCO، بررسی قفل بوت‌لودر و Anti-Rollback، و خروج به EDL 9008 در مدل‌های کوالکام.",
        guideEn = "Fastboot & FastbootD flashing for Xiaomi, Redmi & POCO: device-info, product/anti check, FastbootD & EDL 9008.",
        oemCommands = listOf(
            BrandOemCommand("وضعیت قفل و بوت‌لودر", "oem device-info", "oem device-info"),
            BrandOemCommand("بررسی مدل (product)", "getvar:product", "getvar:product"),
            BrandOemCommand("بررسی Anti-Rollback", "getvar:anti", "getvar:anti"),
            BrandOemCommand("تمام متغیرها (getvar:all)", "getvar:all", "getvar:all"),
            BrandOemCommand("ورود به FastbootD", "reboot-fastboot", "reboot-fastboot"),
            BrandOemCommand("ورود به EDL 9008", "oem edl", "oem edl", requiresConfirm = true)
        )
    ),
    MOTOROLA(
        displayNameFa = "موتورولا / لنوو (Motorola)",
        displayNameEn = "Motorola / Lenovo",
        usbVidLabel = "0x22B8 / 0x17EF",
        keyComboFa = "ولوم پایین + پاور هم‌زمان هنگام روشن کردن (AP Fastboot Mode)",
        keyComboEn = "Hold Vol Down + Power during boot (AP Fastboot Mode)",
        guideFa = "پشتیبانی کامل از فایل‌های XML رسمی موتورولا (flashfile.xml / servicefile.xml)، خواندن کد آنلاک oem get_unlock_data و فرمان‌های fb_mode.",
        guideEn = "Supports Motorola flashfile.xml / servicefile.xml batch scripts, oem get_unlock_data & fb_mode_set/clear.",
        oemCommands = listOf(
            BrandOemCommand("دریافت کد آنلاک Moto", "oem get_unlock_data", "oem get_unlock_data"),
            BrandOemCommand("متغیرهای Fastboot", "getvar:all", "getvar:all"),
            BrandOemCommand("وضعیت قفل (مدیاتک/لنوو)", "getvar:unlocked", "getvar:unlocked"),
            BrandOemCommand("آنلاک لنوو/مدیاتک (oem unlock)", "oem unlock (Lenovo/MTK)", "oem unlock", requiresConfirm = true),
            BrandOemCommand("شروع fb_mode_set", "oem fb_mode_set", "oem fb_mode_set"),
            BrandOemCommand("پایان fb_mode_clear", "oem fb_mode_clear", "oem fb_mode_clear"),
            BrandOemCommand("تست آنلاک بوت‌لودر", "flashing unlock", "flashing unlock", requiresConfirm = true)
        )
    ),
    GOOGLE_PIXEL(
        displayNameFa = "گوگل پیکسل (Pixel)",
        displayNameEn = "Google Pixel",
        usbVidLabel = "0x18D1",
        keyComboFa = "ولوم پایین + پاور هنگام روشن شدن (Bootloader Fastboot)",
        keyComboEn = "Hold Vol Down + Power at startup (Bootloader)",
        guideFa = "فلش پکیج رسمی Factory Image گوگل (شامل bootloader، radio و ایمیج‌های داخل image-*.zip)، اسلات‌های A/B و آنلاک بحرانی.",
        guideEn = "Flash Google Factory ZIPs (bootloader, radio + nested image-*.zip), A/B slots & critical unlock.",
        oemCommands = listOf(
            BrandOemCommand("متغیرهای Pixel (getvar:all)", "getvar:all", "getvar:all"),
            BrandOemCommand("بررسی قفل", "get_unlock_ability", "flashing get_unlock_ability"),
            BrandOemCommand("ورود به FastbootD", "reboot-fastboot", "reboot-fastboot"),
            BrandOemCommand("آنلاک عادی", "flashing unlock", "flashing unlock", requiresConfirm = true),
            BrandOemCommand("آنلاک Critical", "unlock_critical", "flashing unlock_critical", requiresConfirm = true)
        )
    ),
    ONEPLUS(
        displayNameFa = "وان‌پلاس (OnePlus)",
        displayNameEn = "OnePlus",
        usbVidLabel = "0x2A70 / 0x22D9",
        keyComboFa = "ولوم بالا + ولوم پایین + پاور یا adb reboot bootloader",
        keyComboEn = "Vol Up + Vol Down + Power or adb reboot bootloader",
        guideFa = "فلش ایمیج‌های Fastboot/FastbootD، سوئیچ اسلات A/B، دریافت کد آنلاک مدل‌های T-Mobile و خروج به Qualcomm EDL 9008.",
        guideEn = "Fastboot / FastbootD partition flashing, A/B slot control, oem get_unlock_code & EDL 9008 entry.",
        oemCommands = listOf(
            BrandOemCommand("اطلاعات بوت‌لودر (oem device-info)", "oem device-info", "oem device-info"),
            BrandOemCommand("کد آنلاک OnePlus", "oem get_unlock_code", "oem get_unlock_code"),
            BrandOemCommand("ورود به FastbootD", "reboot-fastboot", "reboot-fastboot"),
            BrandOemCommand("ورود به Qualcomm EDL", "oem edl", "oem edl", requiresConfirm = true),
            BrandOemCommand("آنلاک OnePlus", "flashing unlock", "flashing unlock", requiresConfirm = true)
        )
    ),
    OPPO_REALME(
        displayNameFa = "اوپو و ریلمی (OPPO / Realme)",
        displayNameEn = "OPPO / Realme",
        usbVidLabel = "0x22D9",
        keyComboFa = "ولوم پایین + پاور (Fastboot در مدل‌های مجاز) یا ADB/MTK Preloader",
        keyComboEn = "Vol Down + Power (Fastboot on supported models) or ADB/MTK",
        guideFa = "مدیریت Fastboot/FastbootD برای مدل‌های Realme/OPPO با بوت‌لودر باز، اسکن MediaTek BROM/Preloader و Qualcomm EDL 9008 روی OTG.",
        guideEn = "Fastboot/FastbootD flashing for unlockable Realme/OPPO units plus live MediaTek BROM & Qualcomm EDL 9008 detection.",
        oemCommands = listOf(
            BrandOemCommand("متغیرهای دستگاه (getvar:all)", "getvar:all", "getvar:all"),
            BrandOemCommand("اطلاعات بوت‌لودر OEM", "oem device-info", "oem device-info"),
            BrandOemCommand("ورود به FastbootD", "reboot-fastboot", "reboot-fastboot"),
            BrandOemCommand("آنلاک بوت‌لودر", "flashing unlock", "flashing unlock", requiresConfirm = true)
        )
    ),
    VIVO_IQOO(
        displayNameFa = "ویوو و آیکو (Vivo / iQOO)",
        displayNameEn = "Vivo / iQOO",
        usbVidLabel = "0x2D95",
        keyComboFa = "ولوم بالا + پاور ← انتخاب FASTBOOT MODE با ولوم و پاور",
        keyComboEn = "Vol Up + Power -> select FASTBOOT MODE",
        guideFa = "پشتیبانی از Fastboot مدل‌های Vivo / iQOO (فناوری BBK) و خواندن متغیرهای قفل و اسلات فعال.",
        guideEn = "Vivo / iQOO Fastboot variables, unlock status & partition flashing.",
        oemCommands = listOf(
            BrandOemCommand("متغیرهای Vivo (getvar:all)", "getvar:all", "getvar:all"),
            BrandOemCommand("وضعیت قفل BBK", "oem device-info", "oem device-info"),
            BrandOemCommand("آنلاک قدیمی BBK", "bbk unlock_vivo", "bbk unlock_vivo", requiresConfirm = true),
            BrandOemCommand("آنلاک استاندارد", "flashing unlock", "flashing unlock", requiresConfirm = true)
        )
    ),
    NOTHING(
        displayNameFa = "ناتینگ و سی‌ام‌اف (Nothing / CMF)",
        displayNameEn = "Nothing / CMF",
        usbVidLabel = "0x2B0E / 0x2E17",
        keyComboFa = "ولوم پایین + پاور هنگام روشن شدن (Bootloader Mode)",
        keyComboEn = "Hold Vol Down + Power at boot (Bootloader)",
        guideFa = "کاملاً سازگار با Fastboot و FastbootD برای Nothing Phone (1/2/2a) و CMF؛ نصب بوت روت‌شده و رام‌های رسمی .zip.",
        guideEn = "Native Fastboot & FastbootD support for Nothing Phone & CMF: stock zips, init_boot/boot & critical unlock.",
        oemCommands = listOf(
            BrandOemCommand("متغیرهای Nothing", "getvar:all", "getvar:all"),
            BrandOemCommand("ورود به FastbootD", "reboot-fastboot", "reboot-fastboot"),
            BrandOemCommand("آنلاک بوت‌لودر", "flashing unlock", "flashing unlock", requiresConfirm = true),
            BrandOemCommand("آنلاک Critical", "unlock_critical", "flashing unlock_critical", requiresConfirm = true)
        )
    ),
    SONY_XPERIA(
        displayNameFa = "سونی اکسپریا (Sony Xperia)",
        displayNameEn = "Sony Xperia",
        usbVidLabel = "0x0FCE (Fastboot / S1 Flash)",
        keyComboFa = "حالت Fastboot (چراغ آبی): ولوم بالا را نگه دارید و کابل وصل کنید | Flashmode (چراغ سبز): ولوم پایین",
        keyComboEn = "Fastboot (Blue LED): hold Vol Up + plug USB | Flashmode (Green LED): hold Vol Down + plug USB",
        guideFa = "تشخیص خودکار هر دو حالت چراغ آبی (Fastboot) و چراغ سبز S1 Flashmode (0x0FCE:0xADDE) + پشتیبانی از دستور oem unlock 0x<KEY>.",
        guideEn = "Auto-detects both Blue LED Fastboot & Green LED S1 Flashmode (0x0FCE:0xADDE) + Sony oem unlock 0x<KEY>.",
        oemCommands = listOf(
            BrandOemCommand("وضعیت Rooting Allowed", "getvar:secure", "getvar:secure"),
            BrandOemCommand("تمام متغیرهای Xperia", "getvar:all", "getvar:all"),
            BrandOemCommand("ورود به FastbootD", "reboot-fastboot", "reboot-fastboot"),
            BrandOemCommand("بررسی قابلیت آنلاک", "flashing get_unlock_ability", "flashing get_unlock_ability")
        )
    ),
    LG(
        displayNameFa = "ال‌جی (LG Electronics)",
        displayNameEn = "LG Electronics",
        usbVidLabel = "0x1004 (LAF / Fastboot / EDL)",
        keyComboFa = "Download Mode (LAF): ولوم بالا را نگه دارید و کابل OTG وصل کنید",
        keyComboEn = "Download Mode (LAF): hold Vol Up while plugging OTG cable",
        guideFa = "شناسایی پورت Download Mode (LAF — 0x1004:0x633A) و Fastboot برای مدل‌های آنلاک‌شده LG؛ هدایت به EDL در مدل‌های کوالکام.",
        guideEn = "Detects LG Download Mode (LAF 0x1004:0x633A) and unlocked LG Fastboot / Qualcomm EDL over OTG.",
        oemCommands = listOf(
            BrandOemCommand("متغیرهای LG (getvar:all)", "getvar:all", "getvar:all"),
            BrandOemCommand("شناسه دستگاه LG", "oem device-id", "oem device-id"),
            BrandOemCommand("ورود به FastbootD", "reboot-fastboot", "reboot-fastboot"),
            BrandOemCommand("آنلاک LG (fastboot)", "flashing unlock", "flashing unlock", requiresConfirm = true)
        )
    ),
    ASUS_ROG(
        displayNameFa = "ایسوس / راگ فون (ASUS / ROG)",
        displayNameEn = "ASUS / ROG",
        usbVidLabel = "0x0B05",
        keyComboFa = "ولوم بالا + پاور هنگام روشن شدن (CSC / Fastboot Mode)",
        keyComboEn = "Hold Vol Up + Power at startup (CSC / Fastboot Mode)",
        guideFa = "فلش رام‌های Fastboot RAW ایسوس، خواندن متغیرهای Zenfone/ROG Phone و بررسی وضعیت بوت‌لودر.",
        guideEn = "ASUS Zenfone & ROG Phone Fastboot RAW zip flashing, bootloader status & slot switching.",
        oemCommands = listOf(
            BrandOemCommand("متغیرهای ASUS (getvar:all)", "getvar:all", "getvar:all"),
            BrandOemCommand("وضعیت قفل OEM", "oem device-info", "oem device-info"),
            BrandOemCommand("کلید آنلاک ASUS", "oem get_unlock_key", "oem get_unlock_key"),
            BrandOemCommand("ورود به FastbootD", "reboot-fastboot", "reboot-fastboot")
        )
    ),
    NOKIA_HMD(
        displayNameFa = "نوکیا / اچ‌ام‌دی (Nokia / HMD)",
        displayNameEn = "Nokia / HMD Global",
        usbVidLabel = "0x0489 / 0x2E04",
        keyComboFa = "ولوم پایین + پاور در حال اتصال کابل شارژ/OTG (Download / Fastboot Mode)",
        keyComboEn = "Hold Vol Down + Power with cable attached (Fastboot)",
        guideFa = "پشتیبانی کامل از پارتیشن‌های A/B گوشی‌های Nokia / HMD در Fastboot، تعویض اسلات فعال و بررسی قفل بوت‌لودر.",
        guideEn = "Full Nokia / HMD Global A/B Fastboot support, active slot switching & critical partition flashing.",
        oemCommands = listOf(
            BrandOemCommand("متغیرهای Nokia (getvar:all)", "getvar:all", "getvar:all"),
            BrandOemCommand("اطلاعات بوت‌لودر Nokia", "oem device-info", "oem device-info"),
            BrandOemCommand("آنلاک بوت‌لودر", "flashing unlock", "flashing unlock", requiresConfirm = true),
            BrandOemCommand("آنلاک Critical", "unlock_critical", "flashing unlock_critical", requiresConfirm = true)
        )
    ),
    HTC(
        displayNameFa = "اچ‌تی‌سی (HTC)",
        displayNameEn = "HTC",
        usbVidLabel = "0x0BB4",
        keyComboFa = "ولوم پایین + پاور ← انتخاب Download Mode / Bootloader",
        keyComboEn = "Hold Vol Down + Power -> Download Mode / Bootloader",
        guideFa = "استخراج Identifier Token مخصوص HTCdev، فلش پکیج‌های RUU/Fastboot و مدیریت Unlock Token.",
        guideEn = "Read HTCdev Identifier Token, flash RUU/Fastboot images & bootloader operations.",
        oemCommands = listOf(
            BrandOemCommand("دریافت توکن HTCdev", "oem get_identifier_token", "oem get_identifier_token"),
            BrandOemCommand("خواندن CID گوشی", "getvar:cid", "getvar:cid"),
            BrandOemCommand("خواندن MID گوشی", "getvar:mid", "getvar:mid"),
            BrandOemCommand("تمام متغیرهای HTC", "getvar:all", "getvar:all"),
            BrandOemCommand("قفل مجدد (oem lock)", "oem lock", "oem lock", requiresConfirm = true)
        )
    ),
    ZTE_NUBIA(
        displayNameFa = "زدتی‌ای / نوبیا / رد‌مجیک",
        displayNameEn = "ZTE / Nubia / RedMagic",
        usbVidLabel = "0x19D2",
        keyComboFa = "ولوم بالا + پاور یا ولوم پایین + پاور (FTM / Bootloader)",
        keyComboEn = "Vol Up + Power or Vol Down + Power (Fastboot / FTM)",
        guideFa = "پشتیبانی از Fastboot و EDL 9008 برای گوشی‌های گیمینگ RedMagic، Nubia و ZTE Axon/Blade.",
        guideEn = "Fastboot & Qualcomm EDL 9008 support for ZTE, Nubia & RedMagic gaming phones.",
        oemCommands = listOf(
            BrandOemCommand("متغیرهای Nubia (getvar:all)", "getvar:all", "getvar:all"),
            BrandOemCommand("اطلاعات OEM", "oem device-info", "oem device-info"),
            BrandOemCommand("ورود به FastbootD", "reboot-fastboot", "reboot-fastboot"),
            BrandOemCommand("ورود به EDL 9008", "oem edl", "oem edl", requiresConfirm = true)
        )
    ),
    TRANSSION(
        displayNameFa = "اینفینیکس / تکنو / آیتل / میزو",
        displayNameEn = "Infinix / Tecno / itel / Meizu / Fairphone",
        usbVidLabel = "0x3377 / 0x0E8D / 0x1782 / 0x2AE5",
        keyComboFa = "ولوم پایین + پاور (Fastboot) یا ولوم بالا+پایین هنگام اتصال کابل (MTK Preloader / Unisoc)",
        keyComboEn = "Vol Down + Power (Fastboot) or Vol Up+Down on plug (MTK BROM / Unisoc)",
        guideFa = "پشتیبانی از Fastboot گوشی‌های Infinix, Tecno, itel, Fairphone, Meizu و تشخیص چیپست MediaTek BROM و Unisoc روی OTG.",
        guideEn = "Fastboot flashing for Infinix, Tecno, itel, Fairphone & Meizu plus live MediaTek BROM / Unisoc OTG probing.",
        oemCommands = listOf(
            BrandOemCommand("متغیرهای دستگاه (getvar:all)", "getvar:all", "getvar:all"),
            BrandOemCommand("بررسی قابلیت آنلاک", "flashing get_unlock_ability", "flashing get_unlock_ability"),
            BrandOemCommand("ورود به FastbootD", "reboot-fastboot", "reboot-fastboot"),
            BrandOemCommand("آنلاک مدیاتک (oem unlock)", "oem unlock (MTK)", "oem unlock", requiresConfirm = true),
            BrandOemCommand("آنلاک بوت‌لودر", "flashing unlock", "flashing unlock", requiresConfirm = true)
        )
    )
}

enum class BrandPackageStepType {
    FLASH,
    ERASE,
    OEM,
    GETVAR,
    SET_ACTIVE,
    INFO_ONLY
}

data class BrandFirmwareStep(
    val id: String,
    val stepType: BrandPackageStepType,
    val partition: String,
    val sourceEntryPath: String,
    val nestedZipPath: String = "",
    val sizeBytes: Long = 0L,
    val commandArg: String = "",
    val enabled: Boolean = true,
    val note: String = ""
)

data class BrandPackageInspectResult(
    val packageName: String,
    val formatLabelFa: String,
    val formatLabelEn: String,
    val metadataSummary: String,
    val hasPayloadBin: Boolean = false,
    val steps: List<BrandFirmwareStep> = emptyList()
)

data class LowLevelChipsetProbeResult(
    val protocol: DetectedProtocol,
    val headline: String,
    val chipName: String,
    val details: List<String>,
    val nextActionFa: String,
    val nextActionEn: String
)

object UniversalBrandProtocol {

    private val AUTO_PARTITION_MAP = mapOf(
        "boot" to "boot",
        "init_boot" to "init_boot",
        "vendor_boot" to "vendor_boot",
        "dtbo" to "dtbo",
        "vbmeta" to "vbmeta",
        "vbmeta_system" to "vbmeta_system",
        "vbmeta_vendor" to "vbmeta_vendor",
        "recovery" to "recovery",
        "super" to "super",
        "system" to "system",
        "system_ext" to "system_ext",
        "product" to "product",
        "vendor" to "vendor",
        "vendor_dlkm" to "vendor_dlkm",
        "odm" to "odm",
        "modem" to "modem",
        "radio" to "radio",
        "bootloader" to "bootloader",
        "abl" to "abl",
        "xbl" to "xbl",
        "tz" to "tz",
        "dsp" to "dsp",
        "bluetooth" to "bluetooth",
        "logo" to "logo",
        "persist" to "persist",
        "userdata" to "userdata",
        "metadata" to "metadata",
        "cache" to "cache",
        "cust" to "cust",
        "lk" to "lk",
        "preloader" to "preloader",
        "md1img" to "md1img",
        "spmfw" to "spmfw",
        "scp" to "scp",
        "sspm" to "sspm",
        "gz" to "gz",
        "tee" to "tee"
    )

    fun resolvePartitionNameFromImage(fileName: String): String? {
        val base = fileName.substringAfterLast('/')
            .substringAfterLast('\\')
            .lowercase(Locale.US)
        if (!base.endsWith(".img") && !base.endsWith(".bin") && !base.endsWith(".mbn") && !base.endsWith(".elf")) {
            return null
        }
        val stem = base.substringBeforeLast('.')
        AUTO_PARTITION_MAP[stem]?.let { return it }
        if (stem.startsWith("bootloader")) return "bootloader"
        if (stem.startsWith("radio")) return "radio"
        if (stem.startsWith("non-hlos")) return "modem"
        if (stem.startsWith("vbmeta_system")) return "vbmeta_system"
        if (stem.startsWith("vbmeta_vendor")) return "vbmeta_vendor"
        if (stem.startsWith("vbmeta")) return "vbmeta"
        if (stem.startsWith("init_boot")) return "init_boot"
        if (stem.startsWith("vendor_boot")) return "vendor_boot"
        if (stem.startsWith("vendor_dlkm")) return "vendor_dlkm"
        if (stem.startsWith("recovery")) return "recovery"
        if (stem.startsWith("twrp") || stem.startsWith("orangefox")) return "recovery"
        if (stem.startsWith("boot")) return "boot"
        if (stem.startsWith("dtbo")) return "dtbo"
        if (stem.startsWith("super")) return "super"
        if (stem.startsWith("system")) return "system"
        if (stem.startsWith("vendor")) return "vendor"
        if (stem.startsWith("product")) return "product"
        if (stem.startsWith("modem")) return "modem"
        if (stem.endsWith(".img")) return stem
        return null
    }

    /**
     * Inspects multi-brand firmware archives (.zip or Motorola flashfile.xml / servicefile.xml)
     * without loading huge images into RAM.
     */
    fun inspectFirmwarePackage(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        onLog: (String) -> Unit
    ): BrandPackageInspectResult {
        val lower = fileName.lowercase(Locale.US)
        if (lower.endsWith(".xml")) {
            val steps = resolver.openInputStream(uri)?.use { input ->
                parseMotorolaFlashXml(input, fileName, nestedZipPath = "")
            } ?: throw IllegalStateException("امکان باز کردن فایل XML وجود ندارد.")
            onLog("اسکن Motorola XML کامل شد: ${steps.size} مرحله استخراج شد ✅")
            return BrandPackageInspectResult(
                packageName = fileName,
                formatLabelFa = "اسکریپت Motorola Fastboot XML",
                formatLabelEn = "Motorola Fastboot XML Script",
                metadataSummary = "${steps.size} steps (${fileName})",
                steps = steps
            )
        }

        val steps = mutableListOf<BrandFirmwareStep>()
        var xmlSteps: List<BrandFirmwareStep>? = null
        var scriptSteps: List<BrandFirmwareStep>? = null
        var scriptFileFound = ""
        var androidInfoText = ""
        var hasPayloadBin = false
        var payloadSize = 0L
        val imageSizes = mutableMapOf<String, Long>()
        val nestedZipCandidates = mutableListOf<String>()

        resolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(BufferedInputStream(raw, 64 * 1024)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (entry.isDirectory) {
                        zis.closeEntry()
                        continue
                    }
                    val entryName = entry.name
                    val entryBase = entryName.substringAfterLast('/').lowercase(Locale.US)
                    val entrySize = maxOf(0L, entry.size)

                    when {
                        entryBase == "flashfile.xml" || (entryBase == "servicefile.xml" && xmlSteps == null) -> {
                            val bytes = readCappedBytes(zis, 1024 * 1024)
                            xmlSteps = parseMotorolaFlashXml(bytes.inputStream(), entryName, nestedZipPath = "")
                        }
                        entryBase in setOf(
                            "flash_all_except_storage.sh",
                            "flash_all_except_data_storage.sh",
                            "flash_all.sh",
                            "flash_all.bat"
                        ) -> {
                            val preferSafe = entryBase.contains("except")
                            if (scriptSteps == null || preferSafe) {
                                val text = readCappedBytes(zis, 512 * 1024).toString(Charsets.UTF_8)
                                val parsed = MultiAppToolboxEngine.parseFastbootShellScript(text, entryName)
                                if (parsed.isNotEmpty()) {
                                    scriptSteps = parsed
                                    scriptFileFound = entryBase
                                }
                            }
                        }
                        entryBase == "android-info.txt" -> {
                            androidInfoText = readCappedBytes(zis, 64 * 1024).toString(Charsets.UTF_8).trim()
                        }
                        entryBase == "payload.bin" -> {
                            hasPayloadBin = true
                            payloadSize = entrySize
                        }
                        entryBase.startsWith("image-") && entryBase.endsWith(".zip") -> {
                            nestedZipCandidates.add(entryName)
                        }
                        else -> {
                            val part = resolvePartitionNameFromImage(entryName)
                            if (part != null) {
                                imageSizes[entryName] = entrySize
                                steps.add(
                                    BrandFirmwareStep(
                                        id = "zip_${steps.size}_$entryName",
                                        stepType = BrandPackageStepType.FLASH,
                                        partition = part,
                                        sourceEntryPath = entryName,
                                        sizeBytes = entrySize,
                                        enabled = part !in setOf("userdata", "metadata")
                                    )
                                )
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }
        } ?: throw IllegalStateException("امکان خواندن فایل آرشیو انتخاب‌شده وجود ندارد.")

        // Parse nested Pixel/HTC/ASUS image-*.zip if present
        if (nestedZipCandidates.isNotEmpty()) {
            resolver.openInputStream(uri)?.use { raw ->
                ZipInputStream(BufferedInputStream(raw, 64 * 1024)).use { outer ->
                    while (true) {
                        val outerEntry = outer.nextEntry ?: break
                        if (outerEntry.name in nestedZipCandidates) {
                            val innerZis = ZipInputStream(outer)
                            while (true) {
                                val inner = innerZis.nextEntry ?: break
                                if (!inner.isDirectory) {
                                    val part = resolvePartitionNameFromImage(inner.name)
                                    if (part != null) {
                                        steps.add(
                                            BrandFirmwareStep(
                                                id = "nested_${steps.size}_${inner.name}",
                                                stepType = BrandPackageStepType.FLASH,
                                                partition = part,
                                                sourceEntryPath = inner.name,
                                                nestedZipPath = outerEntry.name,
                                                sizeBytes = maxOf(0L, inner.size),
                                                enabled = part !in setOf("userdata", "metadata"),
                                                note = "inside ${outerEntry.name.substringAfterLast('/')}"
                                            )
                                        )
                                    }
                                }
                                innerZis.closeEntry()
                            }
                        }
                        outer.closeEntry()
                    }
                }
            }
        }

        val rawStructuredSteps = when {
            !xmlSteps.isNullOrEmpty() -> xmlSteps!!
            !scriptSteps.isNullOrEmpty() -> scriptSteps!!
            else -> null
        }

        val finalSteps = if (rawStructuredSteps != null) {
            rawStructuredSteps.map { st ->
                if (st.stepType == BrandPackageStepType.FLASH && st.sourceEntryPath.isNotBlank()) {
                    val leaf = st.sourceEntryPath.substringAfterLast('/')
                    val matchedEntry = imageSizes.keys.firstOrNull {
                        it.equals(st.sourceEntryPath, ignoreCase = true) ||
                            it.endsWith("/${st.sourceEntryPath}", ignoreCase = true) ||
                            it.substringAfterLast('/').equals(leaf, ignoreCase = true)
                    }
                    st.copy(
                        sourceEntryPath = matchedEntry ?: st.sourceEntryPath,
                        sizeBytes = matchedEntry?.let { imageSizes[it] ?: 0L } ?: 0L
                    )
                } else {
                    st
                }
            }
        } else {
            // Order critical partitions logically (bootloader -> radio/modem -> boot/dtbo/vbmeta -> super/system)
            val priority = mapOf(
                "bootloader" to 1,
                "radio" to 2,
                "modem" to 3,
                "boot" to 4,
                "init_boot" to 5,
                "vendor_boot" to 6,
                "dtbo" to 7,
                "vbmeta" to 8,
                "vbmeta_system" to 9,
                "recovery" to 10,
                "super" to 20,
                "system" to 21,
                "vendor" to 22,
                "product" to 23
            )
            steps.sortedBy { priority[it.partition] ?: 15 }
        }

        val formatFa = when {
            !xmlSteps.isNullOrEmpty() -> "پکیج رسمی Motorola (XML + Images)"
            !scriptSteps.isNullOrEmpty() -> "پکیج Fastboot با اسکریپت ($scriptFileFound — شیائومی/AOSP)"
            nestedZipCandidates.isNotEmpty() -> "پکیج رسمی Factory Image (Google Pixel / AOSP)"
            hasPayloadBin && finalSteps.isEmpty() -> "پکیج OTA جدید اندروید (payload.bin — CrAU)"
            finalSteps.isNotEmpty() -> "پکیج ایمیج‌های Fastboot (.zip)"
            else -> "آرشیو ZIP (بدون ایمیج Fastboot مستقیم)"
        }
        val formatEn = when {
            !xmlSteps.isNullOrEmpty() -> "Official Motorola XML + Fastboot Package"
            !scriptSteps.isNullOrEmpty() -> "Scripted Fastboot ROM ($scriptFileFound — Xiaomi/AOSP)"
            nestedZipCandidates.isNotEmpty() -> "Official Factory Image (Pixel / AOSP)"
            hasPayloadBin && finalSteps.isEmpty() -> "Modern Android OTA (payload.bin / CrAU)"
            finalSteps.isNotEmpty() -> "Fastboot Multi-Image ZIP"
            else -> "ZIP Archive (No direct Fastboot .img found)"
        }

        val summaryParts = buildList {
            if (androidInfoText.isNotBlank()) {
                add(androidInfoText.lineSequence().take(3).joinToString(" · "))
            }
            if (hasPayloadBin) {
                add("payload.bin (${payloadSize / (1024 * 1024)} MB — flash via ADB Sideload / TWRP)")
            }
            add("${finalSteps.size} steps")
        }

        onLog("تحلیل پکیج $fileName: $formatEn (${finalSteps.size} مرحله) ✅")
        return BrandPackageInspectResult(
            packageName = fileName,
            formatLabelFa = formatFa,
            formatLabelEn = formatEn,
            metadataSummary = summaryParts.joinToString(" · "),
            hasPayloadBin = hasPayloadBin,
            steps = finalSteps
        )
    }

    private fun parseMotorolaFlashXml(
        input: InputStream,
        sourceName: String,
        nestedZipPath: String
    ): List<BrandFirmwareStep> {
        val steps = mutableListOf<BrandFirmwareStep>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(input, "UTF-8")

        var eventType = parser.eventType
        var idx = 0
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name.equals("step", ignoreCase = true)) {
                val op = parser.getAttributeValue(null, "operation").orEmpty().trim().lowercase(Locale.US)
                val part = parser.getAttributeValue(null, "partition").orEmpty().trim()
                val fname = parser.getAttributeValue(null, "filename").orEmpty().trim()
                val varName = parser.getAttributeValue(null, "var").orEmpty().trim()

                when (op) {
                    "flash" -> if (part.isNotBlank() && fname.isNotBlank()) {
                        steps.add(
                            BrandFirmwareStep(
                                id = "xml_${idx++}_${part}_$fname",
                                stepType = BrandPackageStepType.FLASH,
                                partition = part,
                                sourceEntryPath = fname,
                                nestedZipPath = nestedZipPath,
                                enabled = true,
                                note = sourceName.substringAfterLast('/')
                            )
                        )
                    }
                    "erase" -> if (part.isNotBlank()) {
                        val wipeUser = part.equals("userdata", ignoreCase = true) ||
                            part.equals("metadata", ignoreCase = true)
                        steps.add(
                            BrandFirmwareStep(
                                id = "xml_${idx++}_erase_$part",
                                stepType = BrandPackageStepType.ERASE,
                                partition = part,
                                sourceEntryPath = "",
                                enabled = !wipeUser,
                                note = if (wipeUser) "پاکسازی اطلاعات کاربر (به طور پیش‌فرض تیک ندارد)" else "erase:$part"
                            )
                        )
                    }
                    "oem" -> if (varName.isNotBlank()) {
                        steps.add(
                            BrandFirmwareStep(
                                id = "xml_${idx++}_oem_$varName",
                                stepType = BrandPackageStepType.OEM,
                                partition = "",
                                sourceEntryPath = "",
                                commandArg = "oem $varName",
                                enabled = true,
                                note = "oem $varName"
                            )
                        )
                    }
                    "getvar" -> if (varName.isNotBlank()) {
                        steps.add(
                            BrandFirmwareStep(
                                id = "xml_${idx++}_getvar_$varName",
                                stepType = BrandPackageStepType.GETVAR,
                                partition = "",
                                sourceEntryPath = "",
                                commandArg = "getvar:$varName",
                                enabled = true,
                                note = "getvar:$varName"
                            )
                        )
                    }
                }
            }
            eventType = parser.next()
        }
        return steps
    }

    /**
     * Executes checked steps from a multi-brand Fastboot firmware ZIP over OTG USB,
     * streaming one image entry at a time via a single reusable temp file in cacheDir.
     */
    fun flashPackageStepsOverOtg(
        resolver: ContentResolver,
        archiveUri: Uri,
        steps: List<BrandFirmwareStep>,
        fastboot: FastbootProtocol,
        cacheDir: File,
        onLog: (String) -> Unit,
        onProgress: (stepIndex: Int, stepCount: Int, sent: Long, total: Long, label: String) -> Unit,
        isCancelled: () -> Boolean
    ): Int {
        val enabled = steps.filter { it.enabled && it.stepType != BrandPackageStepType.INFO_ONLY }
        require(enabled.isNotEmpty()) { "هیچ مرحله‌ای برای فلش انتخاب نشده است." }

        val tempFile = File(cacheDir, "otg_brand_step.img.tmp")
        var executed = 0

        try {
            for ((idx, step) in enabled.withIndex()) {
                if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
                when (step.stepType) {
                    BrandPackageStepType.GETVAR, BrandPackageStepType.OEM, BrandPackageStepType.SET_ACTIVE -> {
                        val cmd = step.commandArg
                        onProgress(idx, enabled.size, 0L, 1L, cmd)
                        onLog("fastboot > $cmd")
                        val res = fastboot.sendCommand(cmd, timeoutMs = 20000)
                        res.infoLines.forEach { onLog("INFO: $it") }
                        if (res.status != "OKAY") {
                            onLog("⚠️ دستور $cmd پاسخ ${res.status} داد: ${res.message}")
                        } else {
                            onLog("OKAY ($cmd)")
                        }
                        executed++
                    }

                    BrandPackageStepType.ERASE -> {
                        val cmd = "erase:${step.partition}"
                        onProgress(idx, enabled.size, 0L, 1L, cmd)
                        onLog("fastboot > $cmd")
                        val res = fastboot.sendCommand(cmd, timeoutMs = 30000)
                        if (res.status != "OKAY") {
                            throw IllegalStateException("خطا در پاکسازی پارتیشن ${step.partition}: ${res.message}")
                        }
                        onLog("OKAY ($cmd)")
                        executed++
                    }

                    BrandPackageStepType.FLASH -> {
                        val entryName = step.sourceEntryPath
                        onProgress(idx, enabled.size, 0L, maxOf(1L, step.sizeBytes), "آماده‌سازی ${step.partition} ($entryName)...")
                        onLog("[${idx + 1}/${enabled.size}] استخراج جریانی $entryName → flash:${step.partition}...")
                        val copiedBytes = extractZipEntryToFile(
                            resolver = resolver,
                            archiveUri = archiveUri,
                            nestedZipPath = step.nestedZipPath,
                            targetEntryPath = entryName,
                            outFile = tempFile,
                            isCancelled = isCancelled
                        )
                        if (copiedBytes <= 0L) {
                            throw IllegalStateException("فایل «$entryName» داخل آرشیو یافت نشد (اگر فقط flashfile.xml را جدا انتخاب کرده‌اید، خود فایل .zip کامل را انتخاب کنید).")
                        }
                        fastboot.flashFile(
                            partition = step.partition,
                            file = tempFile,
                            onLog = onLog,
                            onProgress = { sent, total ->
                                onProgress(idx, enabled.size, sent, total, "flash:${step.partition}")
                            },
                            isCancelled = isCancelled
                        )
                        runCatching { tempFile.delete() }
                        executed++
                    }

                    BrandPackageStepType.INFO_ONLY -> Unit
                }
            }
        } finally {
            runCatching { tempFile.delete() }
        }
        return executed
    }

    private fun extractZipEntryToFile(
        resolver: ContentResolver,
        archiveUri: Uri,
        nestedZipPath: String,
        targetEntryPath: String,
        outFile: File,
        isCancelled: () -> Boolean
    ): Long {
        if (outFile.exists()) outFile.delete()
        resolver.openInputStream(archiveUri)?.use { raw ->
            ZipInputStream(BufferedInputStream(raw, 64 * 1024)).use { outer ->
                while (true) {
                    if (isCancelled()) throw CancellationException("عملیات لغو شد.")
                    val e = outer.nextEntry ?: break
                    if (nestedZipPath.isNotBlank()) {
                        if (e.name == nestedZipPath) {
                            val inner = ZipInputStream(outer)
                            while (true) {
                                if (isCancelled()) throw CancellationException("عملیات لغو شد.")
                                val ie = inner.nextEntry ?: break
                                if (ie.name.equals(targetEntryPath, ignoreCase = true) ||
                                    ie.name.endsWith("/$targetEntryPath", ignoreCase = true)
                                ) {
                                    return copyStreamToFile(inner, outFile, isCancelled)
                                }
                                inner.closeEntry()
                            }
                        }
                    } else {
                        if (e.name.equals(targetEntryPath, ignoreCase = true) ||
                            e.name.endsWith("/$targetEntryPath", ignoreCase = true)
                        ) {
                            return copyStreamToFile(outer, outFile, isCancelled)
                        }
                    }
                    outer.closeEntry()
                }
            }
        }
        return -1L
    }

    private fun copyStreamToFile(input: InputStream, outFile: File, isCancelled: () -> Boolean): Long {
        var total = 0L
        FileOutputStream(outFile).use { out ->
            val buf = ByteArray(128 * 1024)
            while (true) {
                if (isCancelled()) throw CancellationException("عملیات لغو شد.")
                val n = input.read(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
                total += n.toLong()
            }
            out.flush()
        }
        return total
    }

    private fun readCappedBytes(input: InputStream, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var remain = maxBytes
        while (remain > 0) {
            val r = input.read(buf, 0, minOf(buf.size, remain))
            if (r <= 0) break
            out.write(buf, 0, r)
            remain -= r
        }
        return out.toByteArray()
    }

    /**
     * Executes real non-destructive OTG chipset & OEM bootloader handshake probes for:
     * - Qualcomm EDL 9008 (Sahara HELLO + Serial / MSM HW_ID)
     * - MediaTek BROM / Preloader (0xA0..0x05 sync + GET_HW_CODE / TARGET_CONFIG)
     * - Sony Xperia S1 Flashmode (0x0FCE:0xADDE)
     * - LG LAF Download Mode (0x1004:0x633A)
     * - Unisoc / Spreadtrum U2S Download Mode (0x1782)
     */
    fun probeLowLevelUsbChipset(binding: UsbBinding, onLog: (String) -> Unit): LowLevelChipsetProbeResult {
        return when (binding.protocol) {
            DetectedProtocol.EDL_9008 -> probeQualcommSahara(binding, onLog)
            DetectedProtocol.MTK_BROM -> probeMediaTekBrom(binding, onLog)
            DetectedProtocol.SONY_FLASHMODE -> probeSonyFlashmode(binding, onLog)
            DetectedProtocol.LG_LAF -> probeLgLaf(binding, onLog)
            DetectedProtocol.UNISOC_DOWNLOAD -> probeUnisocDownload(binding, onLog)
            else -> LowLevelChipsetProbeResult(
                protocol = binding.protocol,
                headline = binding.driverProfile.driverLabel,
                chipName = binding.driverProfile.vendorName,
                details = listOf("VID=0x%04X PID=0x%04X".format(Locale.US, binding.device.vendorId, binding.device.productId)),
                nextActionFa = "این دستگاه آماده استفاده در حالت استاندارد خود است.",
                nextActionEn = "Device is ready in standard mode."
            )
        }
    }

    private fun probeQualcommSahara(binding: UsbBinding, onLog: (String) -> Unit): LowLevelChipsetProbeResult {
        val details = mutableListOf<String>()
        var msmHwId = ""
        var serialHex = ""

        val rxBuf = ByteArray(1024)
        val helloLen = runCatching {
            binding.connection.bulkTransfer(binding.epIn, rxBuf, rxBuf.size, 1500)
        }.getOrDefault(-1)

        if (helloLen >= 48) {
            val bb = ByteBuffer.wrap(rxBuf, 0, helloLen).order(ByteOrder.LITTLE_ENDIAN)
            val cmd = bb.getInt(0)
            if (cmd == 0x01) {
                val ver = bb.getInt(8)
                val maxCmdLen = bb.getInt(16)
                val mode = bb.getInt(20)
                details.add("Sahara HELLO received: ver=$ver, mode=$mode, maxPkt=$maxCmdLen")
                onLog("Qualcomm Sahara HELLO دریافت شد (v$ver · mode=$mode) ✅")

                // Respond with HELLO_RESP in Command Mode (0x03)
                val helloResp = ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN)
                helloResp.putInt(0x02) // SAHARA_HELLO_RESP_ID
                helloResp.putInt(48)
                helloResp.putInt(ver)
                helloResp.putInt(1)
                helloResp.putInt(0) // status OK
                helloResp.putInt(3) // SAHARA_MODE_COMMAND
                val respBytes = helloResp.array()
                binding.connection.bulkTransfer(binding.epOut, respBytes, respBytes.size, 1500)

                val readyLen = runCatching {
                    binding.connection.bulkTransfer(binding.epIn, rxBuf, rxBuf.size, 1500)
                }.getOrDefault(-1)
                if (readyLen >= 8 && ByteBuffer.wrap(rxBuf, 0, readyLen).order(ByteOrder.LITTLE_ENDIAN).getInt(0) == 0x0B) {
                    serialHex = querySaharaExec(binding, rxBuf, 0x01)
                    msmHwId = querySaharaExec(binding, rxBuf, 0x02)
                    if (serialHex.isNotBlank()) details.add("Chip Serial: 0x$serialHex")
                    if (msmHwId.isNotBlank()) details.add("MSM HW_ID: 0x$msmHwId")
                    // Switch back to Image Transfer mode so Firehose upload can follow without re-plugging
                    val swBack = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN).apply {
                        putInt(0x0C) // SAHARA_CMD_SWITCH_MODE
                        putInt(12)
                        putInt(0x00) // SAHARA_MODE_IMAGE_TX_PENDING
                    }
                    runCatching { binding.connection.bulkTransfer(binding.epOut, swBack.array(), 12, 1200) }
                }
            }
        } else {
            details.add("Port 0x05C6:0x9008 claimed over USB OTG (EP OUT=0x%02X IN=0x%02X).".format(Locale.US, binding.epOut.address, binding.epIn.address))
            details.add("Sahara HELLO window already closed by target BootROM — reconnect EDL cable to read live MSM HW_ID.")
        }

        val chipLabel = if (msmHwId.isNotBlank()) "Qualcomm SoC (HW_ID=0x$msmHwId)" else "Qualcomm QDLoader 9008 (Sahara)"
        onLog("تشخیص Qualcomm EDL 9008: $chipLabel")
        return LowLevelChipsetProbeResult(
            protocol = DetectedProtocol.EDL_9008,
            headline = "Qualcomm HS-USB QDLoader 9008 (EDL)",
            chipName = chipLabel,
            details = details,
            nextActionFa = "برای فلش با پکیج رام بدون نیاز به فایرهوز لاک‌شده، در برندهایی مثل شیائومی/وان‌پلاس/موتورولا/نوکیا گوشی را وارد Fastboot یا TWRP کنید، یا از HW_ID بالا برای انتخاب Firehose دقیق (.elf/.mbn) استفاده کنید.",
            nextActionEn = "Use MSM HW_ID to identify the exact Snapdragon Firehose programmer, or boot into Fastboot / Recovery for direct OTG flashing."
        )
    }

    private fun querySaharaExec(binding: UsbBinding, rxBuf: ByteArray, clientCmd: Int): String {
        val req = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
        req.putInt(0x0D) // SAHARA_CMD_EXEC_ID
        req.putInt(12)
        req.putInt(clientCmd)
        val reqArr = req.array()
        if (binding.connection.bulkTransfer(binding.epOut, reqArr, reqArr.size, 1000) != 12) return ""
        val n1 = binding.connection.bulkTransfer(binding.epIn, rxBuf, rxBuf.size, 1000)
        if (n1 < 16) return ""
        val bb1 = ByteBuffer.wrap(rxBuf, 0, n1).order(ByteOrder.LITTLE_ENDIAN)
        if (bb1.getInt(0) != 0x0E) return "" // SAHARA_CMD_EXEC_RESP_ID
        val dataLen = bb1.getInt(12)
        if (dataLen <= 0 || dataLen > 256) return ""

        val ack = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
        ack.putInt(0x0F) // SAHARA_CMD_EXEC_DATA_ID
        ack.putInt(12)
        ack.putInt(clientCmd)
        val ackArr = ack.array()
        if (binding.connection.bulkTransfer(binding.epOut, ackArr, ackArr.size, 1000) != 12) return ""
        val n2 = binding.connection.bulkTransfer(binding.epIn, rxBuf, rxBuf.size, 1000)
        if (n2 <= 0) return ""
        return (0 until minOf(n2, dataLen)).joinToString("") { "%02X".format(Locale.US, rxBuf[it].toInt() and 0xFF) }
    }

    private fun probeMediaTekBrom(binding: UsbBinding, onLog: (String) -> Unit): LowLevelChipsetProbeResult {
        binding.enableCdcControlFallback(onLog)
        binding.drainStaleRx(4)

        val handshakeBytes = byteArrayOf(0xA0.toByte(), 0x0A, 0x50, 0x05)
        val expectedBytes = byteArrayOf(0x5F.toByte(), 0xF5.toByte(), 0xAF.toByte(), 0xFA.toByte())
        var syncOk = true
        val rx = ByteArray(64)

        for (i in handshakeBytes.indices) {
            val tx = byteArrayOf(handshakeBytes[i])
            val wr = binding.connection.bulkTransfer(binding.epOut, tx, 1, 700)
            val rd = if (wr == 1) binding.connection.bulkTransfer(binding.epIn, rx, rx.size, 700) else -1
            if (rd < 1 || rx[0] != expectedBytes[i]) {
                syncOk = false
                break
            }
        }

        val details = mutableListOf<String>()
        var socTitle = "MediaTek Preloader / BROM (0x0E8D:0x%04X)".format(Locale.US, binding.device.productId)

        if (syncOk) {
            onLog("MediaTek BROM Handshake تایید شد (A0/0A/50/05 → 5F/F5/AF/FA) ✅")
            val hwCode = mtkReadWord(binding, 0xFD)
            val targetCfg = mtkReadWord(binding, 0xD8)
            if (hwCode >= 0) {
                val socModel = mapMtkHwCode(hwCode)
                socTitle = socModel
                details.add("MTK HW_CODE: 0x%04X → %s".format(Locale.US, hwCode, socModel))
            }
            if (targetCfg >= 0) {
                val sbc = (targetCfg and 0x01) != 0
                val sla = (targetCfg and 0x02) != 0
                val daa = (targetCfg and 0x04) != 0
                details.add("Target Config: 0x%04X (SBC=$sbc · SLA=$sla · DAA=$daa)".format(Locale.US, targetCfg))
            }
        } else {
            details.add("MediaTek VCOM Port connected (PID=0x%04X) — Preloader timeout elapsed (~2s window after cable plug).".format(Locale.US, binding.device.productId))
            details.add("Used by: Xiaomi/Redmi/POCO, Infinix, Tecno, itel, OPPO, Realme, Motorola & Vivo MediaTek devices.")
        }

        return LowLevelChipsetProbeResult(
            protocol = DetectedProtocol.MTK_BROM,
            headline = "MediaTek BROM / Preloader VCOM",
            chipName = socTitle,
            details = details,
            nextActionFa = "پورت MediaTek روی OTG با موفقیت خوانده شد. برای فلش کامل رام یا بوت، گوشی را با ولوم بالا/پایین وارد Fastboot یا Recovery/ADB کنید (یا از مشخصات MTK HW_CODE بالا برای SP Flash Tool / MTKClient بهره ببرید).",
            nextActionEn = "MediaTek VCOM detected cleanly over OTG. Boot into Fastboot or Recovery/ADB for direct OTG image/ZIP flashing."
        )
    }

    private fun mtkReadWord(binding: UsbBinding, cmdByte: Int): Int {
        val tx = byteArrayOf(cmdByte.toByte())
        if (binding.connection.bulkTransfer(binding.epOut, tx, 1, 700) != 1) return -1
        val rx = ByteArray(16)
        val n = binding.connection.bulkTransfer(binding.epIn, rx, rx.size, 700)
        if (n < 3 || (rx[0].toInt() and 0xFF) != cmdByte) return -1
        return ((rx[1].toInt() and 0xFF) shl 8) or (rx[2].toInt() and 0xFF)
    }

    private fun mapMtkHwCode(hwCode: Int): String = when (hwCode) {
        0x0766 -> "MediaTek MT6765 (Helio P35 / G35)"
        0x0707 -> "MediaTek MT6768 (Helio G85 / G80 / G70)"
        0x0813 -> "MediaTek MT6785 (Helio G90T / G95)"
        0x0989 -> "MediaTek MT6833 (Dimensity 700 / 6020)"
        0x0950 -> "MediaTek MT6877 (Dimensity 900 / 1080)"
        0x1209 -> "MediaTek MT6789 (Helio G99 / G100)"
        0x1129 -> "MediaTek MT6893 (Dimensity 1200)"
        0x1278 -> "MediaTek MT6895 (Dimensity 8100)"
        else -> "MediaTek SoC (HW_CODE=0x%04X)".format(Locale.US, hwCode)
    }

    private fun probeSonyFlashmode(binding: UsbBinding, onLog: (String) -> Unit): LowLevelChipsetProbeResult {
        binding.drainStaleRx(2)
        val details = MultiAppToolboxEngine.querySonyS1Vars(binding, onLog)
        onLog("حالت Sony Xperia S1 Flashmode (چراغ سبز · 0x0FCE:0x%04X) بررسی شد ✅".format(Locale.US, binding.device.productId))
        return LowLevelChipsetProbeResult(
            protocol = DetectedProtocol.SONY_FLASHMODE,
            headline = "Sony Xperia S1 Flashmode (Green LED)",
            chipName = "Sony Xperia S1 Bootloader (PID=0x%04X)".format(Locale.US, binding.device.productId),
            details = details,
            nextActionFa = "گوشی سونی در حالت S1 Flashmode (چراغ سبز) وصل شد! برای مشاهده محتوای بسته‌های .ftf / .sin به بخش «مانیتور OTG و تحلیل‌گرها» بروید و برای فلش .img با Fastboot کابل را با «ولوم بالا» وصل کنید.",
            nextActionEn = "Sony S1 Flashmode (Green LED) probed. Inspect .ftf/.sin files in the OTG Monitor & Parsers tab, or reconnect holding Vol UP (Blue LED) for Fastboot."
        )
    }

    private fun probeLgLaf(binding: UsbBinding, onLog: (String) -> Unit): LowLevelChipsetProbeResult {
        binding.enableCdcControlFallback(onLog)
        binding.drainStaleRx(4)
        onLog("حالت LG Download Mode (LAF · 0x1004:0x%04X) شناسایی شد ✅".format(Locale.US, binding.device.productId))
        return LowLevelChipsetProbeResult(
            protocol = DetectedProtocol.LG_LAF,
            headline = "LG Download Mode (LAF / Firmware Update)",
            chipName = "LG Electronics LAF (PID=0x%04X)".format(Locale.US, binding.device.productId),
            details = listOf(
                "CDC/Bulk Endpoints bound cleanly: OUT=0x%02X · IN=0x%02X".format(Locale.US, binding.epOut.address, binding.epIn.address),
                "Stock .kdz packages unpack via LGUP/Salt; unlocked LG devices also flash .img via Fastboot."
            ),
            nextActionFa = "حالت Download Mode ال‌جی (LAF) روی OTG شناسایی شد. اگر بوت‌لودر گوشی آنلاک است از حالت Fastboot یا کاستوم ریکاوری TWRP برای فلش مستقیم داخل برنامه استفاده کنید.",
            nextActionEn = "LG Download Mode (LAF) detected over OTG. Unlocked LG devices can flash .img/.zip directly via Fastboot or TWRP Recovery."
        )
    }

    private fun probeUnisocDownload(binding: UsbBinding, onLog: (String) -> Unit): LowLevelChipsetProbeResult {
        binding.enableCdcControlFallback(onLog)
        binding.drainStaleRx(2)
        val details = MultiAppToolboxEngine.probeUnisocHdlcConnect(binding, onLog)
        onLog("حالت Unisoc / Spreadtrum U2S Download (0x1782 · HDLC 0x7E) بررسی شد ✅")
        return LowLevelChipsetProbeResult(
            protocol = DetectedProtocol.UNISOC_DOWNLOAD,
            headline = "Unisoc / Spreadtrum U2S Download Mode (HDLC 0x7E)",
            chipName = "Unisoc SoC (PID=0x%04X)".format(Locale.US, binding.device.productId),
            details = details,
            nextActionFa = "چیپست Unisoc/Spreadtrum با فریم HDLC 0x7E روی OTG بررسی شد. می‌توانید فایل‌های .pac را در بخش «مانیتور OTG و تحلیل‌گرها» باز و استخراج کنید یا گوشی را وارد FastbootD / ADB نمایید.",
            nextActionEn = "Unisoc BootROM probed via HDLC 0x7E over OTG. You can inspect/extract .pac packages in OTG Monitor & Parsers or boot into FastbootD / ADB."
        )
    }
}
