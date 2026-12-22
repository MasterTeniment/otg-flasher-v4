package com.otgflashtool.app.tools

import java.util.Locale

enum class RepairToolCategory(val labelFa: String, val labelEn: String) {
    ALL("همه قابلیت‌ها", "All Capabilities"),
    GSM_BOXES("سرویس و پارتیشن (معادل باکس)", "Service & Partitioning"),
    FREE_PLATFORM("ابزارهای بومی OTG و پلتفرم", "Native OTG & Platform"),
    BRAND_SUITES("ماژول‌های اختصاصی برندها", "Brand-Specific Modules"),
    CHIPSET_UNBRICK("چیپست و آنبریک (MTK / QCom / SPD)", "Chipset & Unbrick"),
    HUAWEI_HONOR("تخصصی هواوی و آنر", "Huawei & Honor"),
    MEMORY_BOARD("سلامت حافظه، بکاپ و برد", "Storage Health & Backup"),
    FIRMWARE_DIAG("هش، عیب‌یابی و پذیرش", "Hash, Diagnostics & Intake")
}

enum class InAppBridgeAction {
    OPEN_DOWNLOAD_MODE,
    OPEN_MULTI_BRAND_FLASH,
    OPEN_HUAWEI_MODULE,
    OPEN_CHIPSET_UNBRICK,
    OPEN_RECOVERY_ROM_FINDER,
    OPEN_PAYLOAD_PARSERS,
    OPEN_ADB_FASTBOOT,
    OPEN_SAM_CSC,
    OPEN_OTG_MONITOR,
    OPEN_SPLIT_DEBLOAT_DIAG,
    OPEN_PEER_LINK,
    OPEN_ROOT_QUEUE
}

data class RepairToolEntry(
    val name: String,
    val category: RepairToolCategory,
    val isFree: Boolean,
    val licenseNoteFa: String,
    val licenseNoteEn: String,
    val supportedScope: String,
    val descFa: String,
    val descEn: String,
    val bridgeAction: InAppBridgeAction?,
    val bridgeLabelFa: String,
    val bridgeLabelEn: String,
    val officialUrl: String
)

/**
 * Pure in-app capability directory mirroring the legitimate servicing features
 * typically used inside repair suites — with ZERO external Windows repair-box download links
 * and ZERO IMEI/FRP/lock-bypass exploits.
 */
object RepairToolkitCatalog {

    val TOOLS: List<RepairToolEntry> = listOf(
        // === BUILT-IN SERVICE & PARTITION CAPABILITIES (No external Windows box links!) ===
        RepairToolEntry(
            name = "فلش ۵ فایله سامسونگ، خواندن PIT و تغییر CSC",
            category = RepairToolCategory.GSM_BOXES,
            isFree = true,
            licenseNoteFa = "تعبیه‌شده داخل OTG FlashTool",
            licenseNoteEn = "Built into OTG FlashTool",
            supportedScope = "Samsung (BL · AP · CP · CSC · HOME_CSC · PIT)",
            descFa = "معادل موبایلی قابلیت‌های مجاز سرویس سامسونگ بدون نیاز به باکس ویندوزی یا کابل کامپیوتر: فلش جریانی فایل‌های TAR/MD5، خواندن جدول PIT، انتخاب گزینشی پارتیشن‌ها و تغییر کد منطقه CSC.",
            descEn = "Native OTG Samsung servicing without paid desktop boxes: streaming BL/AP/CP/CSC TAR flashing, PIT table read, selective partitions, and CSC region switching.",
            bridgeAction = InAppBridgeAction.OPEN_SAM_CSC,
            bridgeLabelFa = "اجرای ابزار سامسونگ و CSC",
            bridgeLabelEn = "Open Samsung & CSC Tool",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "پارتیشن‌منیجر و Fastboot / ADB / Sideload بومی",
            category = RepairToolCategory.GSM_BOXES,
            isFree = true,
            licenseNoteFa = "تعبیه‌شده داخل OTG FlashTool",
            licenseNoteEn = "Built into OTG FlashTool",
            supportedScope = "All Android · Fastboot · FastbootD · ADB · Sideload",
            descFa = "اجرای مستقیم دستورات فلش پارتیشن، خواندن getvar:all، بررسی اسلات A/B، ریبوت به حالت‌های Recovery/Bootloader/EDL و انتقال Sideload فقط با کابل OTG.",
            descEn = "Direct OTG partition flashing, getvar:all readout, A/B slot inspection, reboot to Recovery/Bootloader/EDL, and ADB Sideload.",
            bridgeAction = InAppBridgeAction.OPEN_ADB_FASTBOOT,
            bridgeLabelFa = "ورود به بخش ADB / Fastboot",
            bridgeLabelEn = "Open ADB / Fastboot",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "نقشه پارتیشن lsblk، سلامت eMMC/UFS و بکاپ تک‌فایله",
            category = RepairToolCategory.MEMORY_BOARD,
            isFree = true,
            licenseNoteFa = "جدید در v4.3.9 — داخلی",
            licenseNoteEn = "New in v4.3.9 — Built-in",
            supportedScope = "eMMC · UFS · EFS · NVRAM · Persist · Boot · Modem",
            descFa = "قابلیت کلیدی سرویسکاران که مستقیم به برنامه اضافه شد: مشاهده جدول /dev/block/by-name همراه با حجم و فایل‌سیستم، خواندن شاخص فرسایش eMMC/UFS و خطاهای I/O از dmesg، و بکاپ dd تک‌فایله با تولید خودکار SHA256SUMS.txt (روت ← زیرتب ۵ ← ابزارهای تعمیراتی و لینوکس).",
            descEn = "Built-in technician capability: Linux lsblk-style /dev/block/by-name table, eMMC/UFS wear & dmesg I/O error check, and single-partition dd backup with SHA256SUMS.txt (Root -> Sub-tab 5 -> Built-In Service-Box & Linux Suite).",
            bridgeAction = InAppBridgeAction.OPEN_ROOT_QUEUE,
            bridgeLabelFa = "باز کردن مرکز روت و ابزارهای لینوکس",
            bridgeLabelEn = "Open Root & Linux Service Suite",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "عیب‌یابی مودم/بیس‌بند و شبکه لینوکس (فقط‌خواندنی)",
            category = RepairToolCategory.FIRMWARE_DIAG,
            isFree = true,
            licenseNoteFa = "جدید در v4.3.9 — داخلی و مجاز",
            licenseNoteEn = "New in v4.3.9 — Read-Only & Legal",
            supportedScope = "Baseband · SIM · Carrier/CSC · ip · ss · ping",
            descFa = "بررسی وضعیت نسخه بیس‌بند، سیم‌کارت، اپراتور و CSC همراه با دستورات شبکه لینوکس (ip -br addr، ss/netstat، ping). کاملاً فقط‌خواندنی و بدون هیچ دست‌کاری غیرمجاز IMEI یا قفل شبکه (روت ← زیرتب ۵).",
            descEn = "Read-only baseband, SIM, operator & CSC status paired with Linux ip, ss/netstat, and ping diagnostics. Zero IMEI or lock modifications (Root -> Sub-tab 5).",
            bridgeAction = InAppBridgeAction.OPEN_ROOT_QUEUE,
            bridgeLabelFa = "اجرای عیب‌یابی مودم و شبکه",
            bridgeLabelEn = "Open Modem & Network Check",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "تنظیم زنده و برگشت‌پذیر کرنل لینوکس (Governor / ZRAM / sysctl)",
            category = RepairToolCategory.FREE_PLATFORM,
            isFree = true,
            licenseNoteFa = "جدید در v4.3.9 — داخلی",
            licenseNoteEn = "New in v4.3.9 — Built-in",
            supportedScope = "CPU Governor · I/O Scheduler · ZRAM · vm.swappiness",
            descFa = "خواندن و تغییر موقت (برگشت‌پذیر با ریبوت) پارامترهای کرنل لینوکس به همراه نمایش sysctl بدون نیاز به ابزار خارجی (روت ← زیرتب ۵).",
            descEn = "Inspect and apply temporary, reboot-reversible Linux kernel parameters (CPU governor, I/O scheduler, ZRAM, vm.swappiness & sysctl preview) inside Root -> Sub-tab 5.",
            bridgeAction = InAppBridgeAction.OPEN_ROOT_QUEUE,
            bridgeLabelFa = "باز کردن تنظیمات کرنل لینوکس",
            bridgeLabelEn = "Open Linux Kernel Tuner",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "مدیریت محیط لینوکس (Chroot / Kali NetHunter / Alpine / Debian)",
            category = RepairToolCategory.FREE_PLATFORM,
            isFree = true,
            licenseNoteFa = "جدید در v4.3.9 — داخلی",
            licenseNoteEn = "New in v4.3.9 — Built-in",
            supportedScope = "Kali NetHunter · Alpine · Debian · Ubuntu RootFS",
            descFa = "اسکن خودکار پوشه‌های rootfs لینوکس در /data/local و /data/adb/linux، شمارش bind-mountهای فعال، کپی اسکریپت استاندارد chroot و unmount ایمن (روت ← زیرتب ۵).",
            descEn = "Auto-detects Kali NetHunter, Alpine, Debian & Ubuntu rootfs folders, displays active bind mounts, copies enter script, and safely lazy-unmounts chroot (Root -> Sub-tab 5).",
            bridgeAction = InAppBridgeAction.OPEN_ROOT_QUEUE,
            bridgeLabelFa = "باز کردن مدیریت Chroot لینوکس",
            bridgeLabelEn = "Open Linux Chroot Helper",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "بررسی جریانی سلامت فایل رام و ماژول (MD5 / SHA-256)",
            category = RepairToolCategory.FIRMWARE_DIAG,
            isFree = true,
            licenseNoteFa = "جدید در v4.3.9 — آفلاین",
            licenseNoteEn = "New in v4.3.9 — Offline",
            supportedScope = "All Firmware · Kernel · Boot/Init Boot · ZIP · IMG",
            descFa = "محاسبه جریانی و کم‌مصرف هش MD5 و SHA-256 فایل قبل از فلش و مقایسه دقیق با هش مرجع برای جلوگیری از بریک ناشی از فایل خراب یا ناقص (روت ← زیرتب ۵).",
            descEn = "Low-RAM streaming MD5 & SHA-256 integrity verifier with expected-hash match detection before flashing any image or ROM (Root -> Sub-tab 5).",
            bridgeAction = InAppBridgeAction.OPEN_ROOT_QUEUE,
            bridgeLabelFa = "باز کردن بررسی هش فایل",
            bridgeLabelEn = "Open Hash Verifier",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "برگه گزارش پذیرش تعمیرگاه (باتری، CPU، بوت‌لودر، اسلات)",
            category = RepairToolCategory.FIRMWARE_DIAG,
            isFree = true,
            licenseNoteFa = "جدید در v4.3.9 — داخلی",
            licenseNoteEn = "New in v4.3.9 — Built-in",
            supportedScope = "Battery Health · Cycles · CPU Freqs · Bootloader · Slot",
            descFa = "تولید آنی و قابل کپی گزارش پذیرش دستگاه شامل وضعیت و چرخه شارژ باتری، فرکانس زنده هسته‌های CPU، نسخه بوت‌لودر، اسلات A/B، بیس‌بند و کرنل (روت ← زیرتب ۵).",
            descEn = "Instant copyable service intake report covering battery health & cycle count, live CPU frequencies, bootloader, A/B slot, baseband & kernel (Root -> Sub-tab 5).",
            bridgeAction = InAppBridgeAction.OPEN_ROOT_QUEUE,
            bridgeLabelFa = "تولید گزارش پذیرش تعمیرگاه",
            bridgeLabelEn = "Open Service Intake Report",
            officialUrl = ""
        ),

        // === CHIPSET & UNBRICK (Built-in OTG engines) ===
        RepairToolEntry(
            name = "آنبریک کوالکام EDL 9008 (Firehose) و مدیاتک BROM / Scatter",
            category = RepairToolCategory.CHIPSET_UNBRICK,
            isFree = true,
            licenseNoteFa = "تعبیه‌شده داخل OTG FlashTool",
            licenseNoteEn = "Built into OTG FlashTool",
            supportedScope = "Qualcomm 05C6:9008 · MediaTek 0E8D BROM / Preloader",
            descFa = "تشخیص خودکار درگاه‌های اضطراری کوالکام EDL 9008 و مدیاتک Preloader/BROM روی OTG، خواندن جدول پارتیشن و اجرای پروگرامر Firehose یا Scatter بدون باکس سخت‌افزاری.",
            descEn = "Auto-detects Qualcomm 9008 & MediaTek Preloader/BROM over OTG with Firehose programmer & Scatter inspection built right in.",
            bridgeAction = InAppBridgeAction.OPEN_CHIPSET_UNBRICK,
            bridgeLabelFa = "ورود به بخش آنبریک EDL / MTK",
            bridgeLabelEn = "Open EDL / MTK Unbrick",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "تحلیل‌گر و استخراج‌کننده Payload.bin · UNISOC (.pac) · Sony (.ftf)",
            category = RepairToolCategory.CHIPSET_UNBRICK,
            isFree = true,
            licenseNoteFa = "تعبیه‌شده داخل OTG FlashTool",
            licenseNoteEn = "Built into OTG FlashTool",
            supportedScope = "payload.bin · UNISOC/SPD .pac · Sony .ftf · sparse",
            descFa = "بررسی ساختار داخلی و استخراج پارتیشن‌های کلیدی (boot / init_boot / vendor_boot / dtbo / recovery) مستقیماً روی گوشی بدون نیاز به ابزار کامپیوتر.",
            descEn = "Inspect and extract boot/init_boot/vendor_boot/dtbo/recovery images from payload.bin, UNISOC .pac & Sony .ftf archives right on your phone.",
            bridgeAction = InAppBridgeAction.OPEN_PAYLOAD_PARSERS,
            bridgeLabelFa = "باز کردن تحلیل‌گر Payload / .pac / .ftf",
            bridgeLabelEn = "Open Payload / .pac / .ftf Parser",
            officialUrl = ""
        ),

        // === HUAWEI & HONOR ===
        RepairToolEntry(
            name = "تحلیل‌گر UPDATE.APP و دستورات Fastboot هواوی / آنر",
            category = RepairToolCategory.HUAWEI_HONOR,
            isFree = true,
            licenseNoteFa = "تعبیه‌شده داخل OTG FlashTool",
            licenseNoteEn = "Built into OTG FlashTool",
            supportedScope = "Huawei · Honor (EMUI / MagicOS · Kirin · UPDATE.APP)",
            descFa = "اسکن فایل‌های dload / UPDATE.APP، نمایش و استخراج تک‌تک پارتیشن‌های داخلی (kernel / recovery_ramdisk / boot / super) و اجرای دستورات مجاز Fastboot OEM هواوی.",
            descEn = "Inspect & extract Huawei/Honor UPDATE.APP packages and run official Huawei Fastboot OEM status commands directly over OTG.",
            bridgeAction = InAppBridgeAction.OPEN_HUAWEI_MODULE,
            bridgeLabelFa = "باز کردن ماژول Huawei / Honor",
            bridgeLabelEn = "Open Huawei / Honor Module",
            officialUrl = ""
        ),

        // === MULTI-BRAND BUILT-IN FLASH ===
        RepairToolEntry(
            name = "فلش چندبرندی Fastboot XML · Pixel Factory ZIP · Moto · BBK · Sony",
            category = RepairToolCategory.BRAND_SUITES,
            isFree = true,
            licenseNoteFa = "تعبیه‌شده داخل OTG FlashTool",
            licenseNoteEn = "Built into OTG FlashTool",
            supportedScope = "Pixel · Motorola · Xiaomi · OnePlus · OPPO · Realme · Sony · LG · Nokia · Nothing · Transsion · ASUS",
            descFa = "موتور یکپارچه فلش چندبرندی: تحلیل و فلش جریانی Motorola flashfile.xml، Google Pixel Factory ZIP، تشخیص درگاه LAF ال‌جی، S1 سونی و متغیرهای Fastboot.",
            descEn = "Unified multi-brand engine parsing & flashing Motorola flashfile.xml, Pixel Factory ZIP, LG LAF & Sony S1 port detection directly over OTG.",
            bridgeAction = InAppBridgeAction.OPEN_MULTI_BRAND_FLASH,
            bridgeLabelFa = "باز کردن فلش چندبرندی",
            bridgeLabelEn = "Open Multi-Brand Flasher",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "فلش مستقیم پارتیشن سامسونگ (Download Mode / Loke v2 & v3)",
            category = RepairToolCategory.BRAND_SUITES,
            isFree = true,
            licenseNoteFa = "موتور بومی متن‌باز OTG",
            licenseNoteEn = "Native FOSS OTG Engine",
            supportedScope = "Samsung Galaxy Download Mode (USB CDC-ACM)",
            descFa = "پیاده‌سازی بومی پروتکل Loke v2/v3 سامسونگ روی USB Host API اندروید برای فلش موبایل به موبایل بدون نیاز به ابزار ویندوزی.",
            descEn = "Native Samsung Loke v2/v3 protocol implementation over Android USB Host API for direct phone-to-phone flashing.",
            bridgeAction = InAppBridgeAction.OPEN_DOWNLOAD_MODE,
            bridgeLabelFa = "باز کردن موتور Download Mode",
            bridgeLabelEn = "Open Download Mode Engine",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "مدیریت برنامه‌ها، دیبلوت امن و تشخیص سخت‌افزار",
            category = RepairToolCategory.FIRMWARE_DIAG,
            isFree = true,
            licenseNoteFa = "تعبیه‌شده داخل OTG FlashTool",
            licenseNoteEn = "Built into OTG FlashTool",
            supportedScope = "Split APK · Debloat · Hardware Info · Logs",
            descFa = "نصب بسته‌های Split APK، غیرفعال‌سازی برگشت‌پذیر برنامه‌های اضافی سیستم با ADB/Shizuku/Root و بررسی لاگ‌های سیستمی.",
            descEn = "Install Split APKs, safely disable bloatware over ADB/Shizuku/Root, and run onboard hardware & log diagnostics.",
            bridgeAction = InAppBridgeAction.OPEN_SPLIT_DEBLOAT_DIAG,
            bridgeLabelFa = "باز کردن دیبلوت و عیب‌یابی",
            bridgeLabelEn = "Open Debloat & Diagnostics",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "استخراج خودکار مشخصات + جستجوگر کاستوم رام، کرنل و ریکاوری",
            category = RepairToolCategory.FIRMWARE_DIAG,
            isFree = true,
            licenseNoteFa = "تعبیه‌شده داخل OTG FlashTool",
            licenseNoteEn = "Built into OTG FlashTool",
            supportedScope = "Codename · SoC · ABI · Custom ROMs · Kernels · TWRP/OrangeFox · Alt OS",
            descFa = "خواندن خودکار کدنام واقعی، چیپست، حافظه و معماری دستگاه و جستجوی سریع کاستوم رام‌ها، کرنل‌ها، ریکاوری‌ها و سیستم‌عامل‌های جایگزین (مثل Kali NetHunter، Ubuntu Touch، postmarketOS و...).",
            descEn = "Auto-reads exact codename, SoC, memory & ABI and connects to custom ROMs, kernels, TWRP/OrangeFox & alternative mobile OS catalogs.",
            bridgeAction = InAppBridgeAction.OPEN_RECOVERY_ROM_FINDER,
            bridgeLabelFa = "استخراج مشخصات + جستجوی رام",
            bridgeLabelEn = "Auto-Detect Specs & Find ROM",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "صف فلش Flashify، آماده‌سازی روت و ضد-بریک هوشمند",
            category = RepairToolCategory.GSM_BOXES,
            isFree = true,
            licenseNoteFa = "تعبیه‌شده داخل OTG FlashTool",
            licenseNoteEn = "Built into OTG FlashTool",
            supportedScope = "boot / init_boot · Magisk · KernelSU · APatch · Restore Points · Safe Mode",
            descFa = "تشخیص خودکار پارتیشن هدف (boot در برابر init_boot)، بررسی Anti-Rollback/Binary Bit قبل از فلش، ساخت ماژول سیستم‌لس همراه با UNDO، نقاط بازیابی و نجات از بوت‌لوپ.",
            descEn = "Smart boot vs init_boot check, ARB/Samsung Binary Bit pre-flash guard, systemless mod builder with UNDO, System Restore points, and bootloop rescue.",
            bridgeAction = InAppBridgeAction.OPEN_ROOT_QUEUE,
            bridgeLabelFa = "ورود به بخش روت و ضد-بریک",
            bridgeLabelEn = "Open Root & Anti-Brick Suite",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "پایشگر زنده USB/OTG و اشتراک بی‌سیم فایل (PeerLink)",
            category = RepairToolCategory.FREE_PLATFORM,
            isFree = true,
            licenseNoteFa = "تعبیه‌شده داخل OTG FlashTool",
            licenseNoteEn = "Built into OTG FlashTool",
            supportedScope = "USB VID/PID · Interface Classes · Local Wi-Fi Transfer",
            descFa = "مشاهده لحظه‌ای شناسه VID/PID و سرعت اتصال کابل OTG برای تشخیص حالت بوت دستگاه و انتقال محلی فایل بین دو گوشی.",
            descEn = "Live USB VID/PID & mode monitor plus local peer-to-peer Wi-Fi transfer for sharing firmware or APK between phones.",
            bridgeAction = InAppBridgeAction.OPEN_OTG_MONITOR,
            bridgeLabelFa = "باز کردن پایشگر زنده OTG",
            bridgeLabelEn = "Open Live OTG Monitor",
            officialUrl = ""
        ),
        RepairToolEntry(
            name = "مرجع آموزش سخت‌افزار Dead Boot و نقاط Testpoint (اطلاع‌رسانی)",
            category = RepairToolCategory.MEMORY_BOARD,
            isFree = true,
            licenseNoteFa = "فقط راهنمای فنی — بدون لینک فروش",
            licenseNoteEn = "Reference Note — No External Box Links",
            supportedScope = "eMMC / UFS Hardware Dead Boot · EDL Testpoint · Kirin COM1.0",
            descFa = "در صورت بریک کامل سخت‌افزاری که گوشی حتی روی USB/OTG هیچ واکنشی نشان نمی‌دهد، مشکل خارج از سطح نرم‌افزار است و نیاز به پروگرامر فیزیکی eMMC/UFS یا اتصال Testpoint روی برد دارد. این برنامه هیچ لینک دانلود یا تبلیغ باکس پولی ویندوزی ندارد.",
            descEn = "When a device shows zero USB/OTG response (hardware dead boot), physical ISP/eMMC/UFS access or board testpoints are required. This app contains zero paid Windows box download links.",
            bridgeAction = InAppBridgeAction.OPEN_CHIPSET_UNBRICK,
            bridgeLabelFa = "بررسی حالت‌های EDL / BROM",
            bridgeLabelEn = "Check EDL / BROM Modes",
            officialUrl = ""
        )
    )

    fun filterTools(category: RepairToolCategory, query: String): List<RepairToolEntry> {
        val q = query.trim().lowercase(Locale.US)
        return TOOLS.filter { tool ->
            val catOk = category == RepairToolCategory.ALL || tool.category == category
            val qOk = q.isBlank() ||
                "${tool.name} ${tool.supportedScope} ${tool.descFa} ${tool.descEn} ${tool.licenseNoteFa}"
                    .lowercase(Locale.US)
                    .contains(q)
            catOk && qOk
        }
    }
}
