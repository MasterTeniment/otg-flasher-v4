package com.otgflashtool.app.tools

import java.util.Locale

enum class RepairToolCategory(val labelFa: String, val labelEn: String) {
    ALL("همه ابزارها", "All Tools"),
    GSM_BOXES("باکس‌ها و دانگل‌های GSM (پولی/حرفه‌ای)", "Pro GSM Boxes & Dongles"),
    FREE_PLATFORM("ابزارهای رایگان عمومی و پلتفرم", "Free Android & Platform"),
    BRAND_SUITES("ابزارهای اختصاصی برندها", "Brand-Specific Suites"),
    CHIPSET_UNBRICK("چیپست و Unbrick (MTK / QCom / SPD)", "Chipset & Unbrick"),
    HUAWEI_HONOR("تخصصی هواوی و آنر", "Huawei & Honor"),
    MEMORY_BOARD("حافظه، JTAG و نقشه برد", "eMMC/UFS JTAG & Schematics"),
    FIRMWARE_DIAG("دریافت رام و عیب‌یابی", "Firmware & Diagnostics")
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

object RepairToolkitCatalog {

    val TOOLS: List<RepairToolEntry> = listOf(
        // === PRO GSM BOXES & DONGLES (Chimera, UnlockTool, Hydra, Octoplus, Z3X, UMT, EFT, Pandora, CM2, NCK, Sigma, HCU, DC-Unlocker, Miracle, DFT, DT, TSM, TFM, AMT, SamKEY, Avengers, GSD) ===
        RepairToolEntry(
            name = "Chimera Tool",
            category = RepairToolCategory.GSM_BOXES,
            isFree = false,
            licenseNoteFa = "اشتراک / لایسنس پولی",
            licenseNoteEn = "Paid Subscription",
            supportedScope = "Samsung · Xiaomi · Huawei · MediaTek · Qualcomm",
            descFa = "یکی از قدرتمندترین ابزارهای چندبرندی دنیا برای فلش، تغییر CSC، خواندن اطلاعات سرویس، تعمیر نرم‌افزاری و عیب‌یابی. در OTG FlashTool معادل موبایلی فلش ۵ فایله سامسونگ، تغییر CSC بدون روت و ADB/Fastboot آن تعبیه شده است.",
            descEn = "Multi-brand service suite (Samsung, Xiaomi, Huawei, MTK, QCom). In-app OTG equivalents: 5-file Odin, Samsung AT CSC & ADB/Fastboot.",
            bridgeAction = InAppBridgeAction.OPEN_SAM_CSC,
            bridgeLabelFa = "اجرای ابزار سامسونگ/CSC داخل برنامه",
            bridgeLabelEn = "Open In-App Samsung CSC Tool",
            officialUrl = "https://www.chimeratool.com/"
        ),
        RepairToolEntry(
            name = "UnlockTool",
            category = RepairToolCategory.GSM_BOXES,
            isFree = false,
            licenseNoteFa = "لایسنس / اجاره ساعتی",
            licenseNoteEn = "Paid License / Rent",
            supportedScope = "Samsung · Xiaomi · Huawei · Oppo · Vivo · MTK · QCom",
            descFa = "ابزار همه‌کاره سرویس گوشی‌های اندرویدی روی چیپست‌های مدیاتک، کوالکام و اگزینوس؛ مناسب فلش Fastboot/Download Mode و عملیات سرویس مجاز.",
            descEn = "All-in-one Android servicing for MTK, Qualcomm, Samsung & Xiaomi.",
            bridgeAction = InAppBridgeAction.OPEN_ADB_FASTBOOT,
            bridgeLabelFa = "ورود به بخش Fastboot / ADB / EDL",
            bridgeLabelEn = "Open Fastboot / ADB / EDL",
            officialUrl = "https://unlocktool.net/"
        ),
        RepairToolEntry(
            name = "Hydra Tool",
            category = RepairToolCategory.GSM_BOXES,
            isFree = false,
            licenseNoteFa = "دانگل / دیجیتال لایسنس",
            licenseNoteEn = "Dongle / Digital License",
            supportedScope = "Qualcomm · MediaTek · Unisoc · Samsung",
            descFa = "مجموعه ماژول‌های تخصصی چیپست‌محور برای فلش پارتیشن‌ها، ریبوت EDL، بررسی جدول پارتیشن و سرویس بوت‌لودر.",
            descEn = "Chipset-focused flashing, partition management & EDL servicing modules.",
            bridgeAction = InAppBridgeAction.OPEN_ADB_FASTBOOT,
            bridgeLabelFa = "ورود به ابزار پارتیشن Fastboot",
            bridgeLabelEn = "Open Fastboot Partition Tool",
            officialUrl = "https://www.hydratool.com/"
        ),
        RepairToolEntry(
            name = "Z3X Samsung Tool Pro",
            category = RepairToolCategory.GSM_BOXES,
            isFree = false,
            licenseNoteFa = "باکس / اکتیویشن پولی",
            licenseNoteEn = "Box / Paid Activation",
            supportedScope = "Samsung",
            descFa = "ابزار کلاسیک و باسابقه سامسونگ برای فلش پارتیشن‌های گزینشی، خواندن PIT، تغییر کد منطقه CSC و تعمیر نرم‌افزاری. بخش فلش ۵ فایله، خواندن PIT و فیلتر پارتیشن این برنامه دقیقاً همین منطق را روی OTG پیاده کرده است.",
            descEn = "Classic Samsung service box for selective TAR flashing, PIT read & AT CSC switching — directly mirrored on OTG in our Flash tab.",
            bridgeAction = InAppBridgeAction.OPEN_DOWNLOAD_MODE,
            bridgeLabelFa = "ورود به فلش سامسونگ (PIT/5-File)",
            bridgeLabelEn = "Open Samsung PIT / 5-File Flasher",
            officialUrl = "https://z3x-team.com/"
        ),
        RepairToolEntry(
            name = "Octoplus Box / Tool",
            category = RepairToolCategory.GSM_BOXES,
            isFree = false,
            licenseNoteFa = "باکس / دانگل پولی",
            licenseNoteEn = "Box / Dongle",
            supportedScope = "Samsung · LG · Huawei · FRP / Service",
            descFa = "ابزار تخصصی سامسونگ، ال‌جی و هواوی برای فلش، پارتیشن‌خوانی و سرویس رام‌های رسمی.",
            descEn = "Pro multi-brand suite for Samsung, LG & Huawei flashing.",
            bridgeAction = InAppBridgeAction.OPEN_DOWNLOAD_MODE,
            bridgeLabelFa = "اجرای فلشر OTG Download Mode",
            bridgeLabelEn = "Launch OTG Download Mode",
            officialUrl = "https://octoplusbox.com/"
        ),
        RepairToolEntry(
            name = "UMT (Ultimate Multi Tool)",
            category = RepairToolCategory.GSM_BOXES,
            isFree = false,
            licenseNoteFa = "دانگل / لایسنس",
            licenseNoteEn = "Dongle / Paid",
            supportedScope = "Qualcomm QcFire · MTK · Samsung · Xiaomi · Unisoc",
            descFa = "شامل ماژول‌های معروف QcFire (کوالکام)، MTK، Samsung و Huawei؛ با تشخیص خودکار درگاه 9008 و Preloader.",
            descEn = "QcFire, MTK, Samsung & Huawei multi-module service dongle.",
            bridgeAction = InAppBridgeAction.OPEN_CHIPSET_UNBRICK,
            bridgeLabelFa = "ورود به بخش آنبریک EDL 9008 / MTK",
            bridgeLabelEn = "Open EDL / MTK Unbrick",
            officialUrl = "https://www.ultimatemultitool.com/"
        ),
        RepairToolEntry(
            name = "EFT Pro (Dongle & Digital)",
            category = RepairToolCategory.GSM_BOXES,
            isFree = false,
            licenseNoteFa = "دانگل / اشتراک",
            licenseNoteEn = "Dongle / Subscription",
            supportedScope = "Samsung · Huawei · Xiaomi · Qualcomm · MTK · Root/Recovery",
            descFa = "سرویس چندبرندی شامل ساخت رام روت (boot.img)، مدیریت پارتیشن‌های هواوی، سامسونگ و فلش با Fastboot/ADB.",
            descEn = "Multi-brand suite featuring boot root prep, Huawei, Samsung & Fastboot servicing.",
            bridgeAction = InAppBridgeAction.OPEN_ROOT_QUEUE,
            bridgeLabelFa = "ورود به ابزار روت و صف Flashify",
            bridgeLabelEn = "Open Root & Flashify Queue",
            officialUrl = "https://eftpro.com/"
        ),
        RepairToolEntry(
            name = "Pandora Box / Digital",
            category = RepairToolCategory.GSM_BOXES,
            isFree = false,
            licenseNoteFa = "باکس سخت‌افزاری / دیجیتال",
            licenseNoteEn = "Box / Digital License",
            supportedScope = "MediaTek · Xiaomi · Motorola · Unisoc",
            descFa = "بسیار قوی روی چیپست‌های MediaTek جدید و سرویس بوت‌لودر؛ سازگار با دستگاه‌های MTK.",
            descEn = "Powerful modern MediaTek & Unisoc servicing suite.",
            bridgeAction = InAppBridgeAction.OPEN_CHIPSET_UNBRICK,
            bridgeLabelFa = "ورود به موتور MTK BROM / Scatter",
            bridgeLabelEn = "Open MTK BROM / Scatter",
            officialUrl = "https://pandorabox.org/"
        ),
        RepairToolEntry(
            name = "Infinity-Box CM2 (Chinese Miracle-2)",
            category = RepairToolCategory.GSM_BOXES,
            isFree = false,
            licenseNoteFa = "دانگل سخت‌افزاری",
            licenseNoteEn = "Hardware Dongle",
            supportedScope = "MediaTek · Qualcomm · Spreadtrum/Unisoc",
            descFa = "استاندارد صنعتی تعمیرکاران برای گوشی‌های چیپست مدیاتک، کوالکام و اسپردتروم (MTK / QLM / SPD).",
            descEn = "Industry standard dongle for MTK, Qualcomm & Unisoc firmware/NVRAM.",
            bridgeAction = InAppBridgeAction.OPEN_CHIPSET_UNBRICK,
            bridgeLabelFa = "باز کردن ابزار EDL / MTK و پارسِر",
            bridgeLabelEn = "Open EDL / MTK Unbrick",
            officialUrl = "https://www.infinity-box.com/"
        ),
        RepairToolEntry(
            name = "HCU Client & DC-Unlocker",
            category = RepairToolCategory.HUAWEI_HONOR,
            isFree = false,
            licenseNoteFa = "لایسنس / کردیت",
            licenseNoteEn = "Paid License / Credits",
            supportedScope = "Huawei · Honor · HiSilicon Kirin",
            descFa = "مرجع تخصصی خواندن اطلاعات بوت‌لودر، کد آنلاک، وضعیت Vendor/Country و سرویس دستگاه‌های Huawei و Honor. دستورات رایگان Fastboot OEM هواوی در تب «فلش ← سایر برندها و هواوی» قرار دارد.",
            descEn = "Dedicated Huawei/Honor bootloader, vendorcountry & service suite — free OTG Huawei Fastboot & UPDATE.APP tools live under Flash -> Brands & Huawei.",
            bridgeAction = InAppBridgeAction.OPEN_HUAWEI_MODULE,
            bridgeLabelFa = "باز کردن ماژول Huawei / Honor",
            bridgeLabelEn = "Open Huawei / Honor Module",
            officialUrl = "https://www.hcu-client.com/"
        ),
        RepairToolEntry(
            name = "Sigma Plus / NCK Box / Miracle / DFT Pro / DT Pro / TSM / TFM / AMT / SamKEY / Furious Gold / Avengers / GSD",
            category = RepairToolCategory.GSM_BOXES,
            isFree = false,
            licenseNoteFa = "باکس / دانگل / کردیت تخصصی",
            licenseNoteEn = "Pro Dongles & Server Tools",
            supportedScope = "Multi-Brand (Huawei · Xiaomi · Samsung · Moto · MTK · QCom)",
            descFa = "سایر دانگل‌ها و باکس‌های مطرح تعمیرکاران GSM شامل Sigma Plus (هواوی)، NCK Pro، DFT Pro (شیائومی/MTK)، DT Pro، TFM Tool Pro، TSM، Android Multi Tool (AMT)، Miracle Box، SamKEY، Furious Gold، Avengers و GSD Tool.",
            descEn = "Complete ecosystem of GSM servicing suites: Sigma Plus, NCK Pro, DFT Pro, DT Pro, TFM, TSM, AMT, Miracle, SamKEY, Furious Gold, Avengers & GSD.",
            bridgeAction = InAppBridgeAction.OPEN_ADB_FASTBOOT,
            bridgeLabelFa = "ابزارهای ADB / Fastboot / AT",
            bridgeLabelEn = "Open ADB / Fastboot / AT",
            officialUrl = "https://unlockresellers.com/pages/gsmtools"
        ),

        // === HUAWEI & HONOR ===
        RepairToolEntry(
            name = "Huawei HiSuite & HONOR Suite",
            category = RepairToolCategory.HUAWEI_HONOR,
            isFree = true,
            licenseNoteFa = "رایگان (رسمی سازنده)",
            licenseNoteEn = "Free Official OEM Suite",
            supportedScope = "Huawei · Honor (EMUI / MagicOS)",
            descFa = "ابزار رسمی بکاپ، ریکاوری سیستم و انتقال اطلاعات هواوی و آنر؛ همراه با پشتیبانی از بسته‌های UPDATE.APP و ریکاوری eRecovery.",
            descEn = "Official Huawei/Honor backup, system recovery & firmware restore utilities.",
            bridgeAction = InAppBridgeAction.OPEN_HUAWEI_MODULE,
            bridgeLabelFa = "باز کردن اسکنر UPDATE.APP و Fastboot هواوی",
            bridgeLabelEn = "Open UPDATE.APP & Huawei Fastboot",
            officialUrl = "https://consumer.huawei.com/en/support/hisuite/"
        ),
        RepairToolEntry(
            name = "Huawei eRecovery & dload (UPDATE.APP)",
            category = RepairToolCategory.HUAWEI_HONOR,
            isFree = true,
            licenseNoteFa = "رایگان (رسمی روی دستگاه)",
            licenseNoteEn = "Free On-Device Recovery",
            supportedScope = "Huawei · Honor",
            descFa = "روش بازیابی رسمی هواوی/آنر از طریق وای‌فای (eRecovery) یا پکیج UPDATE.APP. در ماژول هواوی همین اپلیکیشن می‌توانید فایل UPDATE.APP را تحلیل کرده و تک‌تک پارتیشن‌های داخلش (recovery_ramdisk / kernel / boot / super) را استخراج یا فلش کنید!",
            descEn = "Huawei/Honor Wi-Fi eRecovery & dload UPDATE.APP package format — inspect & extract UPDATE.APP partitions directly in OTG FlashTool!",
            bridgeAction = InAppBridgeAction.OPEN_HUAWEI_MODULE,
            bridgeLabelFa = "تحلیل UPDATE.APP در برنامه",
            bridgeLabelEn = "Inspect UPDATE.APP Now",
            officialUrl = "https://consumer.huawei.com/"
        ),

        // === FREE PLATFORM TOOLS ===
        RepairToolEntry(
            name = "Android SDK Platform-Tools (ADB & Fastboot)",
            category = RepairToolCategory.FREE_PLATFORM,
            isFree = true,
            licenseNoteFa = "رایگان و متن‌باز (Google)",
            licenseNoteEn = "Free Open-Source (Google)",
            supportedScope = "All Android Devices",
            descFa = "موتور پایه ADB، Sideload، Shell و Fastboot — نسخه خالص و بومی بدون نیاز به کامپیوتر هم‌اکنون در تب ADB همین برنامه روی پورت OTG اجرا می‌شود!",
            descEn = "Official Google ADB, Sideload & Fastboot transport — natively re-implemented over Android USB OTG inside this app!",
            bridgeAction = InAppBridgeAction.OPEN_ADB_FASTBOOT,
            bridgeLabelFa = "اجرای مستقیم ADB / Fastboot",
            bridgeLabelEn = "Open Native OTG ADB/Fastboot",
            officialUrl = "https://developer.android.com/tools/releases/platform-tools"
        ),
        RepairToolEntry(
            name = "Heimdall (Samsung Open-Source Flasher)",
            category = RepairToolCategory.FREE_PLATFORM,
            isFree = true,
            licenseNoteFa = "رایگان و متن‌باز (GPL)",
            licenseNoteEn = "Free FOSS",
            supportedScope = "Samsung Download Mode (Loke)",
            descFa = "پروتکل متن‌باز فلش سامسونگ که الهام‌بخش موتور Loke v2/v3 داخلی تب فلش OTG FlashTool برای موبایل به موبایل بوده است.",
            descEn = "Open-source Samsung Loke flasher inspiring OTG FlashTool's native USB CDC-ACM Download Mode engine.",
            bridgeAction = InAppBridgeAction.OPEN_DOWNLOAD_MODE,
            bridgeLabelFa = "باز کردن موتور Download Mode",
            bridgeLabelEn = "Open Download Mode Engine",
            officialUrl = "https://github.com/Benjamin-Dobell/Heimdall"
        ),
        RepairToolEntry(
            name = "MTK Client (bkerler) / PixelFlasher / scrcpy / Fastboot Enhanced",
            category = RepairToolCategory.FREE_PLATFORM,
            isFree = true,
            licenseNoteFa = "رایگان و متن‌باز (GitHub)",
            licenseNoteEn = "Free FOSS (GitHub)",
            supportedScope = "MediaTek · Google Pixel · All Android",
            descFa = "ابزارهای متن‌باز مدرن برای آنبریک مدیاتک، مدیریت فلش پیکسل و Fastboot پیشرفته؛ تکمیل‌کننده OTG FlashTool روی کامپیوتر در کنار فلش موبایل به موبایل.",
            descEn = "Top FOSS desktop companions (MTKClient, PixelFlasher, scrcpy, Fastboot Enhanced).",
            bridgeAction = InAppBridgeAction.OPEN_RECOVERY_ROM_FINDER,
            bridgeLabelFa = "پیدا کردن کاستوم رام و ریکاوری",
            bridgeLabelEn = "Open ROM & Recovery Finder",
            officialUrl = "https://github.com/bkerler/mtkclient"
        ),

        // === BRAND & CHIPSET TOOLS ===
        RepairToolEntry(
            name = "Odin / Frija / SamFW / Samsung Smart Switch",
            category = RepairToolCategory.BRAND_SUITES,
            isFree = true,
            licenseNoteFa = "رایگان (ویندوز / رام سامسونگ)",
            licenseNoteEn = "Free Samsung Tools",
            supportedScope = "Samsung Galaxy & Watch",
            descFa = "برای دانلود فایل‌های ۵ فایله BL/AP/CP/CSC رسمی سامسونگ از SamFW یا Frija استفاده کنید و سپس مستقیم بدون کامپیوتر با همین OTG FlashTool فلش بزنید.",
            descEn = "Download official 5-file BL/AP/CP/CSC via SamFW/Frija and flash directly mobile-to-mobile in OTG FlashTool.",
            bridgeAction = InAppBridgeAction.OPEN_DOWNLOAD_MODE,
            bridgeLabelFa = "بارگذاری فایل در اسلات ۵ فایله",
            bridgeLabelEn = "Load in 5-File Slots",
            officialUrl = "https://samfw.com/"
        ),
        RepairToolEntry(
            name = "Mi Flash Tool / Xiaomi Mi Assistant / Xiaomi Firmware Updater",
            category = RepairToolCategory.BRAND_SUITES,
            isFree = true,
            licenseNoteFa = "رایگان (Xiaomi / Redmi / POCO)",
            licenseNoteEn = "Free Xiaomi Tools",
            supportedScope = "Xiaomi · Redmi · POCO",
            descFa = "فلش رام‌های Fastboot و Sideload شیائومی/پوکو و دریافت جدیدترین فایل‌های رام و ریکاوری OrangeFox.",
            descEn = "Official Xiaomi Fastboot/Assistant flashing & firmware feeds.",
            bridgeAction = InAppBridgeAction.OPEN_RECOVERY_ROM_FINDER,
            bridgeLabelFa = "یافتن OrangeFox و رام شیائومی",
            bridgeLabelEn = "Find OrangeFox & Xiaomi ROM",
            officialUrl = "https://xmfirmwareupdater.com/"
        ),
        RepairToolEntry(
            name = "Universal Multi-Brand Fastboot XML / Factory ZIP (OTG)",
            category = RepairToolCategory.BRAND_SUITES,
            isFree = true,
            licenseNoteFa = "رایگان — تعبیه‌شده داخل همین برنامه",
            licenseNoteEn = "Free — Built Directly Into OTG FlashTool",
            supportedScope = "Pixel · Motorola · OnePlus · Realme · Vivo · Nothing · Sony · Nokia · ASUS · HTC · ZTE · Infinix/Tecno",
            descFa = "موتور یکپارچه فلش چندبرندی همین اپلیکیشن در تب «فلش ← سایر برندها و هواوی»: تحلیل و فلش جریانی Motorola flashfile.xml، Google Pixel Factory ZIP، فرمان‌های OEM unlock و خواندن تمام متغیرهای Fastboot.",
            descEn = "Built-in multi-brand engine under Flash -> Brands & Huawei: parses & flashes Motorola flashfile.xml, Pixel Factory ZIP, OEM unlock commands & full getvar:all.",
            bridgeAction = InAppBridgeAction.OPEN_MULTI_BRAND_FLASH,
            bridgeLabelFa = "باز کردن فلش سایر برندها",
            bridgeLabelEn = "Open Multi-Brand Flasher",
            officialUrl = "https://developer.android.com/tools/releases/platform-tools"
        ),
        RepairToolEntry(
            name = "Motorola Software Fix (LMSA / RSA) & MSM Download Tool (OnePlus / OPPO / Realme)",
            category = RepairToolCategory.BRAND_SUITES,
            isFree = true,
            licenseNoteFa = "رایگان / سرویس آنبریک برندها",
            licenseNoteEn = "Free Brand Rescue & Unbrick",
            supportedScope = "Motorola · Lenovo · OnePlus · OPPO · Realme",
            descFa = "ابزار رسمی دانلود و فلش موتورولا/لنوو (پشتیبانی کامل از flashfile.xml در تب فلش) + ابزار آنبریک EDL شرکت‌های BBK (OPPO/Realme/OnePlus).",
            descEn = "Official Motorola/Lenovo rescue suite (flashfile.xml natively flashable under Flash -> Brands & Huawei) + BBK EDL rescue.",
            bridgeAction = InAppBridgeAction.OPEN_MULTI_BRAND_FLASH,
            bridgeLabelFa = "فلش Motorola XML / OnePlus / OPPO",
            bridgeLabelEn = "Flash Moto XML / OnePlus / OPPO",
            officialUrl = "https://en-us.support.motorola.com/app/softwarefix"
        ),
        RepairToolEntry(
            name = "Xperia Companion / Emma · LGUP · Nokia OST · Transsion AfterSales (Infinix/Tecno) · ASUS Flash Tool",
            category = RepairToolCategory.BRAND_SUITES,
            isFree = true,
            licenseNoteFa = "رایگان (سرویس همه برندها)",
            licenseNoteEn = "Free OEM Brand Suites",
            supportedScope = "Sony · LG · Nokia HMD · Infinix · Tecno · itel · ASUS ROG · HTC · ZTE RedMagic",
            descFa = "مجموعه ابزارهای بازیابی سازندگان سونی (S1/Fastboot)، ال‌جی (LAF 0x1004)، نوکیا/HMD، اینفینیکس/تکنو/آیتل، ایسوس راگ، HTC و نوبیا رد‌مجیک. تمام پورت‌های OTG این برندها در تب فلش شناسایی می‌شوند.",
            descEn = "OEM suites for Sony Xperia (S1/Fastboot), LG (LAF), Nokia HMD, Infinix/Tecno/itel, ASUS ROG, HTC & ZTE RedMagic — OTG port detection built into Flash -> Brands & Huawei.",
            bridgeAction = InAppBridgeAction.OPEN_MULTI_BRAND_FLASH,
            bridgeLabelFa = "ورود به بخش فلش چندبرندی",
            bridgeLabelEn = "Open Multi-Brand Flasher",
            officialUrl = "https://developer.sony.com/open-source/aosp-on-xperia-open-devices/get-started/flash-tool"
        ),
        RepairToolEntry(
            name = "SP Flash Tool (MediaTek) & QFIL / QPST (Qualcomm EDL 9008)",
            category = RepairToolCategory.CHIPSET_UNBRICK,
            isFree = true,
            licenseNoteFa = "رایگان (نیاز به درایور چیپست)",
            licenseNoteEn = "Free Chipset Tools",
            supportedScope = "MediaTek Preloader/BROM · Qualcomm EDL 9008",
            descFa = "ابزارهای سطح پایین فلش بردهای MediaTek و Qualcomm؛ OTG FlashTool درگاه 0x05C6:0x9008 (EDL) و 0x0E8D (MTK BROM) را خودکار شناسایی کرده و پروگرامر Firehose یا Scatter را در تب «فلش ← آنبریک EDL / MTK» اجرا می‌کند.",
            descEn = "Low-level chipset flashers; OTG FlashTool auto-detects Qualcomm 9008 & MTK Preloader over OTG inside Flash -> EDL / MTK Unbrick.",
            bridgeAction = InAppBridgeAction.OPEN_CHIPSET_UNBRICK,
            bridgeLabelFa = "ورود به بخش آنبریک EDL / MTK",
            bridgeLabelEn = "Open EDL / MTK Unbrick",
            officialUrl = "https://spflashtool.com/"
        ),
        RepairToolEntry(
            name = "ResearchDownload / UpgradeDownload (UNISOC) · PhoenixSuit · Rockchip · Amlogic",
            category = RepairToolCategory.CHIPSET_UNBRICK,
            isFree = true,
            licenseNoteFa = "رایگان (چیپست‌های متفرقه)",
            licenseNoteEn = "Free Embedded / SoC Flashers",
            supportedScope = "UNISOC/Spreadtrum · Allwinner · Rockchip · Amlogic",
            descFa = "ابزارهای تخصصی فلش تبلت‌ها و گوشی‌های مبتنی بر UNISOC/SPD (.pac قابل تحلیل و استخراج داخل تب فلش ← Payload و پارسِرها)، Allwinner و Rockchip.",
            descEn = "Specialized firmware flashers for UNISOC/SPD (.pac files inspectable & extractable in Flash -> Payload & Parsers), Allwinner & Rockchip.",
            bridgeAction = InAppBridgeAction.OPEN_PAYLOAD_PARSERS,
            bridgeLabelFa = "باز کردن تحلیل‌گر .pac / .ftf",
            bridgeLabelEn = "Open .pac / .ftf Parser",
            officialUrl = "https://spdflashtool.com/"
        ),

        // === HARDWARE MEMORY / JTAG / SCHEMATICS ===
        RepairToolEntry(
            name = "EasyJTAG Plus · UFI Box · Medusa Pro II · RIFF Box",
            category = RepairToolCategory.MEMORY_BOARD,
            isFree = false,
            licenseNoteFa = "باکس سخت‌افزاری + سوکت eMMC/UFS",
            licenseNoteEn = "Hardware Programmer Box",
            supportedScope = "ISP Pinout · Direct eMMC / UFS · Dead Boot Repair",
            descFa = "ابزارهای سخت‌افزاری پروگرامر مستقیم حافظه eMMC/UFS برای گوشی‌های کاملاً بریک‌شده (Dead Boot) که حتی به USB پاسخ نمی‌دهند.",
            descEn = "Hardware eMMC/UFS programmers for direct ISP dead-boot chip recovery.",
            bridgeAction = null,
            bridgeLabelFa = "",
            bridgeLabelEn = "",
            officialUrl = "https://easy-jtag.com/"
        ),
        RepairToolEntry(
            name = "Borneo Schematics · ZXW Tools · Wuxinji · JCID · QianLi · OpenBoardView",
            category = RepairToolCategory.MEMORY_BOARD,
            isFree = false,
            licenseNoteFa = "دیتابیس نقشه سخت‌افزار / رایگان و پولی",
            licenseNoteEn = "Hardware Schematics & Bitmap",
            supportedScope = "PCB Boardview · Diode Value · Testpoint Diagrams",
            descFa = "مراجع نقشه سخت‌افزاری برد، پیدا کردن نقاط Testpoint برای ورود به EDL 9008 یا Kirin USB COM 1.0 و عیب‌یابی مسیرهای شارژ و OTG.",
            descEn = "Hardware schematics & testpoint bitmap locators for EDL 9008 / Kirin COM1.0.",
            bridgeAction = null,
            bridgeLabelFa = "",
            bridgeLabelEn = "",
            officialUrl = "https://updateborneo.com/"
        ),

        // === FIRMWARE & DIAGNOSTICS ===
        RepairToolEntry(
            name = "Device Info HW · AIDA64 · DevCheck · XDA Developers",
            category = RepairToolCategory.FIRMWARE_DIAG,
            isFree = true,
            licenseNoteFa = "رایگان",
            licenseNoteEn = "Free",
            supportedScope = "Hardware Identification · Firmware Archive",
            descFa = "برای پیدا کردن کدنام واقعی، چیپست، حافظه، معماری 32/64 بیت و پیدا کردن کاستوم رام متناسب — همه این مشخصات به‌صورت خودکار در بخش «یافتن رام و ریکاوری» همین برنامه استخراج می‌شوند!",
            descEn = "Auto-spec inspection & firmware search — integrated directly into OTG FlashTool's Spec-Based ROM & Recovery Finder.",
            bridgeAction = InAppBridgeAction.OPEN_RECOVERY_ROM_FINDER,
            bridgeLabelFa = "استخراج خودکار مشخصات + جستجوی رام",
            bridgeLabelEn = "Auto-Detect Specs & Find ROM",
            officialUrl = "https://xdaforums.com/"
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
