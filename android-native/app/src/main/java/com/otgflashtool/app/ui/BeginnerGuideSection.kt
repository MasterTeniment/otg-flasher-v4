package com.otgflashtool.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class BeginnerChapter(
    val stepIndex: Int,
    val rangeLabel: String,
    val progressRatio: Float,
    val tabLabelFa: String,
    val tabLabelEn: String,
    val titleFa: String,
    val titleEn: String,
    val summaryFa: String,
    val summaryEn: String,
    val accentColor: Color,
    val icon: ImageVector,
    val pointsFa: List<Pair<String, String>>,
    val pointsEn: List<Pair<String, String>>,
    val tipFa: String,
    val tipEn: String
)

private val BEGINNER_CHAPTERS: List<BeginnerChapter> = listOf(
    BeginnerChapter(
        stepIndex = 0,
        rangeLabel = "۰ تا ۱۵٪",
        progressRatio = 0.15f,
        tabLabelFa = "۱. تجهیزات و OTG",
        tabLabelEn = "1. Setup & OTG",
        titleFa = "مرحله ۱ (۰ تا ۱۵٪): شناخت دو گوشی، کابل OTG و اندروید ۴",
        titleEn = "Step 1 (0–15%): Host vs Target Phone, OTG Cables & Android 4",
        summaryFa = "در این سیستم به کامپیوتر نیازی نیست؛ گوشی سالم شما نقش کامپیوتر را بازی می‌کند.",
        summaryEn = "No PC is needed; your healthy host phone acts as the flashing computer.",
        accentColor = Color(0xFF06B6D4),
        icon = Icons.Default.Usb,
        pointsFa = listOf(
            "گوشی میزبان (مبدا) و گوشی مقصد (هدف)" to
                "گوشی «میزبان» گوشی سالمی است که این برنامه رویش نصب است. گوشی «مقصد» گوشی‌ای است که می‌خواهید آن را فلش، آپدیت یا روت کنید.",
            "چه کابلی لازم است؟ (نکته مهم!)" to
                "کابل باید «کابل دیتا» باشد نه کابل شارژ ارزان! اگر هر دو گوشی تایپ-C هستند یک کابل USB-C به USB-C کافی است؛ وگرنه یک مبدل OTG کوچک به گوشی میزبان بزنید و کابل شارژ اصلی را به آن وصل کنید.",
            "گوشی‌های قدیمی اندروید ۴ (بدون OTG)" to
                "اگر گوشیِ خراب یا مقصد اندروید ۴ دارد (مثل S3، S4 یا J1)، اصلاً نگران OTG نباشید؛ گوشی مقصد نیازی به OTG ندارد! و اگر گوشی میزبان OTG ندارد، از تب فلش ← «اتصال بی‌سیم (ADB Wi-Fi / NetOdin)» یا «حالت دوگانه دو برنامه» استفاده کنید.",
            "حالت تکی در برابر اتصال دو برنامه به هم" to
                "در حالت عادی (تکی)، برنامه بدون نیاز به نصب روی گوشی دوم کار می‌کند. اگر این برنامه را روی هر دو گوشی نصب کنید، از بخش Peer Link می‌توانید بی‌سیم رام بفرستید و کنترل کنید."
        ),
        pointsEn = listOf(
            "Host Phone vs Target Phone" to
                "The Host phone runs this app and acts like a PC. The Target phone is the device you want to flash, update, or root.",
            "Which cable do you need?" to
                "Always use a real data cable (not charge-only). Use a USB-C to USB-C cable or a small OTG adapter on the Host + a standard data USB cable.",
            "Android 4.x & No-OTG devices" to
                "An Android 4 target phone does NOT need OTG support! Only the host needs OTG, or you can use Wireless ADB (5555) / NetOdin (13579) / Peer Link over Wi-Fi.",
            "Standalone vs App-to-App Peer Link" to
                "Standalone mode works independently with 1 app. Installing the app on both phones unlocks wireless ROM transfer & remote reboot via Peer Link."
        ),
        tipFa = "نکته طلایی مبتدی‌ها: اگر با وصل کردن کابل هیچ اتفاقی نیفتاد، کابل را برعکس نزنید — اول در تنظیمات گوشی میزبان عبارت OTG را جستجو و روشن کنید.",
        tipEn = "Beginner Tip: On Xiaomi, OPPO, and Realme host phones, search Settings for 'OTG Connection' and enable it before plugging in the cable."
    ),
    BeginnerChapter(
        stepIndex = 1,
        rangeLabel = "۱۶ تا ۳۰٪",
        progressRatio = 0.30f,
        tabLabelFa = "۲. آماده‌سازی و ضد FRP",
        tabLabelEn = "2. Prep & Anti-FRP",
        titleFa = "مرحله ۲ (۱۶ تا ۳۰٪): کارهای واجب قبل از فلش و جلوگیری از قفل FRP",
        titleEn = "Step 2 (16–30%): Pre-Flash Safety & Anti-FRP Lock Prevention",
        summaryFa = "رعایت این ۳ کار ساده قبل از شروع، جلوی ۹۹٪ مشکلات و قفل شدن جیمیل را می‌گیرد.",
        summaryEn = "Following these 3 simple steps beforehand prevents 99% of FRP locks and data loss.",
        accentColor = Color(0xFFEF4444),
        icon = Icons.Default.Security,
        pointsFa = listOf(
            "قانون ضد قفل گوگل (Anti-FRP)" to
                "قبل از فلش کامل یا ریست فکتوری، وارد Settings ← Accounts (حساب‌ها) در گوشی مقصد شوید و تمام حساب‌های Google (جیمیل) و Samsung Account را Remove کنید تا گوشی بعد از بالا آمدن رمز جیمیل نخواهد.",
            "روشن کردن Developer Options و USB Debugging" to
                "وارد Settings ← About Phone ← Software Information شوید و ۷ بار پشت‌سرهم روی «Build Number» بزنید تا گزینه Developer Options باز شود. داخل آن «USB Debugging» و (در صورت وجود) «OEM Unlocking» را روشن کنید.",
            "بکاپ و شارژ باتری" to
                "حداقل ۴۵٪ شارژ در هر دو گوشی داشته باشید. اگر قرار است با فایل CSC فلش کنید یا Bootloader را باز کنید، حتماً از عکس‌ها و چت‌های واتساپ/تلگرام کپی بگیرید چون گوشی کاملاً پاک می‌شود."
        ),
        pointsEn = listOf(
            "Golden Anti-FRP Rule" to
                "Before any clean flash or factory reset, open Settings -> Accounts on the target phone and remove ALL Google & Samsung accounts so FRP does not lock the phone.",
            "Enable Developer Options & USB Debugging" to
                "Go to Settings -> About Phone -> Software Information and tap 'Build Number' 7 times. Inside Developer Options, enable 'USB Debugging' and 'OEM Unlocking'.",
            "Battery & Backup Check" to
                "Keep at least 45% battery on both phones. Back up photos and chats before unlocking the bootloader or flashing standard CSC (which wipes data)."
        ),
        tipFa = "هشدار خیلی مهم: هیچ‌وقت وقتی جیمیل روی گوشی فعال است از محیط ریکاوری (دکمه‌های ولوم + پاور) Wipe Data نزنید؛ همیشه اول جیمیل را از تنظیمات پاک کنید.",
        tipEn = "Important: Never factory-reset from Recovery keys while a Google account is signed in—always remove accounts from Android Settings first."
    ),
    BeginnerChapter(
        stepIndex = 2,
        rangeLabel = "۳۱ تا ۴۸٪",
        progressRatio = 0.48f,
        tabLabelFa = "۳. فایل‌ها و کتابخانه",
        tabLabelEn = "3. Firmware & Slots",
        titleFa = "مرحله ۳ (۳۱ تا ۴۸٪): پیدا کردن خودکار فایل گوشی و معنی BL / AP / CP / CSC",
        titleEn = "Step 3 (31–48%): Auto Firmware Library & BL / AP / CP / CSC Explained",
        summaryFa = "نیازی به سرچ‌های سخت و دانلود فایل‌های اشتباه نیست؛ معنی هر فایل را همین‌جا یاد بگیرید.",
        summaryEn = "Let the built-in Library find exact files for your model, and learn what each Odin slot does.",
        accentColor = Color(0xFF3B82F6),
        icon = Icons.Default.Search,
        pointsFa = listOf(
            "چطور فایل مخصوص گوشی خودمان را پیدا کنیم؟" to
                "به تب «فلش و رام» ← زیرتب «کتابخانه رام و ریکاوری» بروید، «جستجوی مدل» را بزنید و مدل گوشی (مثلاً SM-A546E یا Poco X3 Pro) را بنویسید. برنامه لینک مستقیم رام رسمی، TWRP، کاستوم رام و Magisk همان مدل را می‌آورد.",
            "معنی فایل AP (مهم‌ترین و بزرگ‌ترین فایل)" to
                "حروف AP مخفف Android Partition است؛ یعنی خودِ سیستم‌عامل اندروید، رابط کاربری و ریکاوری داخل این فایل است.",
            "معنی فایل BL و CP" to
                "فایل BL (بوت‌لودر / راه‌انداز اولیه گوشی) و فایل CP (مودم / آنتن، سیم‌کارت، 4G/5G و وای‌فای) هستند.",
            "تفاوت حیاتی CSC با HOME_CSC (حتماً بخوانید!)" to
                "هر دو تنظیمات منطقه را دارند، اما:\n• انتخاب فایل CSC معمولی = پاک شدن کامل کل اطلاعات گوشی (Clean Install — مناسب حل مشکل هنگ و ویروس).\n• انتخاب HOME_CSC = آپدیت اندروید بدون پاک شدن عکس‌ها و برنامه‌ها!",
            "اسلات UMS / USERDATA" to
                "برای فایل‌های اضافه اپراتوری یا پارتیشن دیتا است؛ در ۹۵٪ فلش‌های رسمی این خانه باید خالی بماند."
        ),
        pointsEn = listOf(
            "Auto-Find Files by Model" to
                "Go to Flash & ROM -> ROM & Recovery Lib, tap Search Model, and enter your model (e.g. SM-A546E or Poco X3 Pro). The Library fetches matching Stock ROMs, TWRP, Custom ROMs & Magisk.",
            "What is AP?" to
                "AP is the main Android OS system image (usually the largest file, several gigabytes).",
            "What are BL & CP?" to
                "BL is the Bootloader (initial boot stage) and CP is the Modem/Baseband (cellular signal, 4G/5G, SIM).",
            "CSC vs HOME_CSC (Critical Difference!)" to
                "• Standard CSC = Full factory wipe / Clean Install (fixes bootloops & errors).\n• HOME_CSC = Keeps your photos, apps, and user data intact during an update!",
            "UMS / USERDATA Slot" to
                "Used only for carrier bloat or custom userdata images; leave it empty for 95% of standard flashes."
        ),
        tipFa = "اگر فایل زیپ دانلودشده داخلش ۴ فایل (.tar یا .tar.md5) داشت، اول آن را از حالت ZIP خارج (Extract) کنید و هر فایل را در خانه هم‌نامش (BL در BL، AP در AP و...) بگذارید.",
        tipEn = "If your downloaded firmware is a .zip containing 4 or 5 .tar/.tar.md5 files, extract the .zip first and load BL, AP, CP, CSC into their matching slots."
    ),
    BeginnerChapter(
        stepIndex = 3,
        rangeLabel = "۴۹ تا ۶۸٪",
        progressRatio = 0.68f,
        tabLabelFa = "۴. حالت‌های اتصال",
        tabLabelEn = "4. Connection Modes",
        titleFa = "مرحله ۴ (۴۹ تا ۶۸٪): انتخاب حالت درست گوشی (Download / Fastboot / ADB / EDL)",
        titleEn = "Step 4 (49–68%): Choosing the Right Mode (Download / Fastboot / ADB / EDL)",
        summaryFa = "هر برند گوشی برای فلش شدن یک صفحه مخصوص دارد؛ با شناختن این ۴ حالت هیچ‌وقت سردرگم نمی‌شوید.",
        summaryEn = "Each brand uses a dedicated service mode. Learn all 4 modes at a glance.",
        accentColor = Color(0xFF10B981),
        icon = Icons.Default.PhoneAndroid,
        pointsFa = listOf(
            "۱) صفحه آبی Download Mode (مخصوص سامسونگ)" to
                "برای فلش رام ۴ فایل، آنبریک یا AP پچ‌شده:\n• مدل‌های جدید (بدون دکمه هوم): گوشی را کامل خاموش کنید، ولوم بالا + ولوم پایین را همزمان نگه دارید و کابل OTG را وصل کنید؛ سپس یک‌بار ولوم بالا بزنید.\n• مدل‌های قدیمی (دکمه‌دار): ولوم پایین + Home + پاور را بگیرید و بعد ولوم بالا بزنید.",
            "۲) حالت Fastboot / FastbootD (شیائومی، پیکسل، وان‌پلاس، موتورولا)" to
                "گوشی را خاموش کرده و ولوم پایین + پاور را نگه دارید تا لوگوی Fastboot بیاید. از تب «ADB / Fastboot» می‌توانید فایل `.img` (مثل boot یا recovery) را مستقیم فلش کنید یا Bootloader را آنلاک کنید.",
            "۳) حالت ADB و ADB Sideload (وقتی گوشی روشن است یا در ریکاوری)" to
                "وقتی گوشی روشن است و USB Debugging فعال است، در تب «ADB / Fastboot» می‌توانید با ۱ لمس گوشی را به Download Mode، Recovery، Fastboot، MTK Preloader یا EDL بفرستید؛ یا در ریکاوری با ADB Sideload فایل `.zip` کاستوم رام نصب کنید.",
            "۴) حالت‌های اضطراری MTK Preloader و Qualcomm EDL 9008" to
                "مخصوص گوشی‌های خاموش یا بریک‌شده با پردازنده مدیاتک (MTK) یا اسنپدراگون (Qualcomm)؛ ابزارهای تخصصی آن در تب «فلش و رام ← آنبریک EDL / MTK» قرار دارد."
        ),
        pointsEn = listOf(
            "1) Samsung Download Mode (Blue Screen)" to
                "Used for Odin 4-file firmware or Patched AP:\n• Modern phones: Power off, hold Volume Up + Volume Down together while plugging the OTG cable, then press Volume Up once.\n• Older Home-button models: Hold Vol Down + Home + Power, then Vol Up.",
            "2) Fastboot / FastbootD (Xiaomi, Pixel, OnePlus, Motorola)" to
                "Power off and hold Volume Down + Power until Fastboot appears. Use the ADB/Fastboot tab to flash .img partitions or unlock the bootloader.",
            "3) ADB & ADB Sideload (Phone On or Inside Recovery)" to
                "While booted with USB Debugging enabled, 1-tap buttons in ADB/Fastboot can reboot the phone into Download Mode, Recovery, MTK Preloader, or EDL—or flash .zip ROMs via ADB Sideload.",
            "4) Emergency Unbrick: MTK Preloader & Qualcomm EDL 9008" to
                "Used when a phone will not boot normally; dedicated detection and tools live under Flash & ROM -> EDL / MTK Unbrick."
        ),
        tipFa = "راحت‌ترین ترفند: اگر گوشی مقصد روشن می‌شود، اصلاً دکمه نگیرید! فقط USB Debugging را روشن کنید، وصل کنید و در تب ADB دکمه «رفتن به Download / Recovery / Preloader» را بزنید.",
        tipEn = "Easiest trick: If the phone still boots into Android, just enable USB Debugging and use the 1-tap Reboot buttons in the ADB tab instead of holding hardware keys!"
    ),
    BeginnerChapter(
        stepIndex = 4,
        rangeLabel = "۶۹ تا ۸۵٪",
        progressRatio = 0.85f,
        tabLabelFa = "۵. روت و رام استوک",
        tabLabelEn = "5. Root & Stock ROM",
        titleFa = "مرحله ۵ (۶۹ تا ۸۵٪): روت امن، AP پچ‌شده، نصب رام استوک و Unroot تمیز",
        titleEn = "Step 5 (69–85%): Safe Root, Patched AP, Stock Restore & Clean Unroot",
        summaryFa = "چه بخواهید گوشی را اصولی روت کنید و چه بخواهید از کاستوم رام تمیز به رام رسمی برگردید، مسیرش اینجاست.",
        summaryEn = "Whether rooting cleanly or returning from a custom ROM to Stock, follow this exact workflow.",
        accentColor = Color(0xFF8B5CF6),
        icon = Icons.Default.LockOpen,
        pointsFa = listOf(
            "آیا به برنامه Root Checker جداگانه نیاز داریم؟" to
                "خیر! داخل تب «روت و کیت» یک تستر کامل داخلی قرار دارد که Magisk، KernelSU، APatch و وضعیت بکاپ‌ها را دقیق بررسی و نمایش می‌دهد.",
            "بهترین روش روت سامسونگ (AP پچ‌شده + کلین اینستال)" to
                "۱) در تب «روت و کیت ← استوک و Unroot»، فایل `AP_*.tar` را انتخاب کنید تا برنامه `boot.img` / `init_boot.img` را خودکار استخراج کند.\n۲) فایل استخراج‌شده را با اپلیکیشن Magisk پچ کنید.\n۳) گزینه «هدایت به تب فلش» را بزنید تا کنار `BL + CP + CSC` قرار بگیرد و یک رام رسمی ولی روت‌شده تمیز فلش شود.",
            "هشدار اجباری Bootloader Unlock" to
                "برای نصب رام روت‌شده (AP پچ‌شده) یا کاستوم ریکاوری (TWRP)، حتماً باید قفل Bootloader گوشی از قبل باز (Unlocked) باشد؛ وگرنه گوشی ارور امنیتی می‌دهد و بوت نمی‌شود.",
            "بهترین روش Unroot تمیز و بازگشت به رام استوک" to
                "برای حذف کامل روت و بازگشت به حالت کارخانه (یا برگشت از کاستوم رام به رام رسمی)، در بخش «استوک و Unroot» از گزینه Clean Unroot یا فلش رام ۴ فایل رسمی (با CSC کامل) استفاده کنید."
        ),
        pointsEn = listOf(
            "Do you need a separate Root Checker app?" to
                "No! A full Root/Magisk/KernelSU/APatch & stock backup status checker is built directly into the Root & Toolkit tab.",
            "Best Samsung Root Method (Patched AP Clean Install)" to
                "1) In Root & Toolkit -> Stock & Unroot, load your AP_*.tar to auto-extract boot.img/init_boot.img.\n2) Patch that image inside Magisk.\n3) Tap 'Route to Flash' alongside BL + CP + CSC for a clean rooted Stock install.",
            "Mandatory Bootloader Unlock Warning" to
                "Flashing Patched AP or custom recovery (TWRP) strictly requires an UNLOCKED Bootloader beforehand—never re-lock the bootloader while rooted!",
            "Clean Unroot & Returning to Stock ROM" to
                "Use the Stock & Unroot section to restore a clean stock boot image and clear /data/adb, or flash full official BL+AP+CP+CSC firmware."
        ),
        tipFa = "یادآوری حیاتی: وقتی رام استوک روت‌شده (AP پچ‌شده) روی گوشی است، هیچ‌وقت گزینه Lock Bootloader را نزنید چون باعث قفل شدن سیستم می‌شود.",
        tipEn = "Critical Reminder: Never lock your bootloader while a Magisk-patched AP or custom recovery is installed."
    ),
    BeginnerChapter(
        stepIndex = 5,
        rangeLabel = "۸۶ تا ۱۰۰٪",
        progressRatio = 1.0f,
        tabLabelFa = "۶. خطایابی و واژه‌نامه",
        tabLabelEn = "6. Fixes & Glossary",
        titleFa = "مرحله ۶ (۸۶ تا ۱۰۰٪): پایان کار، حل خطاهای رایج و واژه‌نامه ساده مبتدی‌ها",
        titleEn = "Step 6 (86–100%): Completion, Common Fixes & Beginner Glossary",
        summaryFa = "بعد از فلش چقدر صبر کنیم؟ اگر خطایی دیدیم چطور حلش کنیم؟ و معنی اصطلاحات فنی چیست؟",
        summaryEn = "What to do right after PASS, how to solve common hiccups, and plain-English terms.",
        accentColor = Color(0xFFF59E0B),
        icon = Icons.Default.Build,
        pointsFa = listOf(
            "بعد از سبز شدن PASS چه کار کنیم؟" to
                "گوشی به‌طور خودکار ریستارت می‌شود. بوت اول بعد از فلش کامل معمولاً ۳ تا ۱۰ دقیقه روی لوگو می‌ماند تا سیستم ساخته شود — عجله نکنید و تا آمدن صفحه انتخاب زبان صبر کنید.",
            "خطای شایع ۱: گوشی در لیست USB پیدا نمی‌شود" to
                "کابل را عوض کنید (کابل دیتا بزنید)، OTG را در تنظیمات گوشی میزبان روشن کنید، یا مطمئن شوید گوشی مقصد داخل صفحه Download Mode / Fastboot قرار دارد.",
            "خطای شایع ۲: FAIL! یا Auth/SW REV Check Fail" to
                "این خطا یعنی فایل رامی که انتخاب کرده‌اید قدیمی‌تر از نسخه فعلی گوشی (Binary پایین‌تر) یا متعلق به مدل دیگری است. از بخش «کتابخانه» نسخه جدیدتر مخصوص همان مدل را بگیرید.",
            "خطای شایع ۳: گیر کردن روی لوگو (Bootloop) بعد از فلش" to
                "اگر هنگام فلش از HOME_CSC استفاده کرده‌اید و گوشی بالا نیامد، یک‌بار با فایل CSC معمولی (Clean Install) فلش کنید یا از ریکاوری Wipe Cache بزنید (یادآوری: اگر جیمیل روی گوشی بوده مراقب قفل FRP باشید).",
            "واژه‌نامه ۵ واژه مهم به زبان خیلی ساده" to
                "• Bootloader: قفل نگهبان اول گوشی که تصمیم می‌گیرد سیستم رسمی بالا بیاید یا کاستوم.\n• FRP: قفل ضدسرقت گوگل که بعد از فرمت، جیمیل قبلی را می‌خواهد.\n• Recovery / TWRP: محیط تعمیراتی قبل از روشن شدن اندروید.\n• A/B Partition: گوشی‌های جدیدی که دو اسلات سیستم (A و B) برای آپدیت بدون خاموشی دارند.\n• Shizuku: ابزاری برای اجرای دستورات سطح سیستم بدون نیاز به روت."
        ),
        pointsEn = listOf(
            "After Seeing PASS!" to
                "The target phone reboots automatically. First boot after a clean flash normally takes 3 to 10 minutes on the brand logo—wait patiently until the Welcome screen appears.",
            "Common Fix 1: Phone Not Detected Over USB" to
                "Swap to a true data cable, enable OTG in the host phone's Settings, and confirm the target phone is in Download Mode, Fastboot, or has USB Debugging enabled.",
            "Common Fix 2: FAIL! / SW REV Check Fail" to
                "This means the firmware binary version is older than what is already on the phone, or for a different model variant. Grab the latest matching build from Firmware Library.",
            "Common Fix 3: Stuck on Boot Logo (Bootloop)" to
                "If you flashed HOME_CSC and the phone loops, perform a Clean Install using standard CSC (remembering to remove Google accounts first if accessible).",
            "Plain-Language 5-Term Glossary" to
                "• Bootloader: Initial boot guard checking OS integrity.\n• FRP: Google Factory Reset Protection asking for the previous Gmail.\n• Recovery / TWRP: Pre-Android repair & ZIP install menu.\n• A/B Partitions: Dual system slots (Slot A & Slot B) on newer phones.\n• Shizuku: Grants elevated system shell access without full Root."
        ),
        tipFa = "تبریک! حالا تمام مراحل از ۰ تا ۱۰۰ را بلدید. هر زمان نیاز به بررسی فنی داشتید می‌توانید از تب «لاگ‌ها» گزارش دقیق مشکل را ببینید یا کپی کنید.",
        tipEn = "Congratulations—you now know the full 0-to-100 workflow! If anything ever stalls, check the Logs tab for exact diagnostic details."
    )
)

@Composable
fun BeginnerZeroToHundredSection(isRtl: Boolean) {
    var selectedIndex by remember { mutableIntStateOf(0) }
    var showAllChapters by remember { mutableStateOf(false) }

    val activeChapter = BEGINNER_CHAPTERS[selectedIndex]
    val chaptersScroll = rememberScrollState()

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1220)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, Color(0xFF06B6D4).copy(alpha = 0.65f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + 0 -> 100 Progress Meter
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0xFF06B6D4).copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.HelpOutline,
                            contentDescription = null,
                            tint = Color(0xFF22D3EE),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isRtl) {
                                "آموزش جامع ۰ تا ۱۰۰ (ویژه کاربران مبتدی)"
                            } else {
                                "Complete 0-to-100 Beginner Academy"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isRtl) {
                                "همه‌چیز از صفر مطلق تا فلش، روت و نجات گوشی در یک بخش"
                            } else {
                                "Everything from zero knowledge to safe flashing, root & recovery in one place"
                            },
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showAllChapters = !showAllChapters },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (showAllChapters) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = Color(0xFF22D3EE)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (showAllChapters) {
                            if (isRtl) "حالت مرحله‌ای" else "Step View"
                        } else {
                            if (isRtl) "نمایش همه ۶ فصل" else "Show All 6"
                        },
                        fontSize = 11.sp,
                        color = Color(0xFF22D3EE),
                        maxLines = 1
                    )
                }
            }

            if (!showAllChapters) {
                // Progress Bar + Percentage label
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isRtl) {
                                "پیشرفت آموزش: فصل ${selectedIndex + 1} از ${BEGINNER_CHAPTERS.size}"
                            } else {
                                "Progress: Chapter ${selectedIndex + 1} of ${BEGINNER_CHAPTERS.size}"
                            },
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = activeChapter.rangeLabel,
                            fontSize = 11.sp,
                            color = activeChapter.accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { activeChapter.progressRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = activeChapter.accentColor,
                        trackColor = Color(0xFF1E293B)
                    )
                }

                // Interactive Chapter Selector Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(chaptersScroll),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BEGINNER_CHAPTERS.forEach { chapter ->
                        val isSelected = chapter.stepIndex == selectedIndex
                        Box(
                            modifier = Modifier
                                .background(
                                    if (isSelected) chapter.accentColor.copy(alpha = 0.22f) else Color(0xFF111827),
                                    RoundedCornerShape(10.dp)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) chapter.accentColor else Color(0xFF1E293B),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedIndex = chapter.stepIndex }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isRtl) chapter.tabLabelFa else chapter.tabLabelEn,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFF94A3B8)
                            )
                        }
                    }
                }

                // Active Chapter Content
                BeginnerChapterBody(chapter = activeChapter, isRtl = isRtl)

                // Prev / Next Chapter Navigation Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (selectedIndex > 0) selectedIndex -= 1 },
                        enabled = selectedIndex > 0,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(
                            text = if (isRtl) "مرحله قبلی" else "Previous Step",
                            fontSize = 12.sp
                        )
                    }
                    Button(
                        onClick = {
                            if (selectedIndex < BEGINNER_CHAPTERS.lastIndex) {
                                selectedIndex += 1
                            } else {
                                selectedIndex = 0
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = activeChapter.accentColor),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(
                            text = if (selectedIndex < BEGINNER_CHAPTERS.lastIndex) {
                                if (isRtl) "مرحله بعدی ←" else "Next Step ->"
                            } else {
                                if (isRtl) "شروع دوباره از ۰٪" else "Restart from 0%"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF020617)
                        )
                    }
                }
            } else {
                // Full Continuous 0-to-100 View
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    BEGINNER_CHAPTERS.forEachIndexed { idx, chapter ->
                        if (idx > 0) {
                            HorizontalDivider(color = Color(0xFF1E293B))
                        }
                        BeginnerChapterBody(chapter = chapter, isRtl = isRtl)
                    }
                }
            }
        }
    }
}

@Composable
private fun BeginnerChapterBody(
    chapter: BeginnerChapter,
    isRtl: Boolean
) {
    val points = if (isRtl) chapter.pointsFa else chapter.pointsEn
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF111827), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = chapter.icon,
                contentDescription = null,
                tint = chapter.accentColor,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isRtl) chapter.titleFa else chapter.titleEn,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = chapter.accentColor,
                    lineHeight = 19.sp
                )
                Text(
                    text = if (isRtl) chapter.summaryFa else chapter.summaryEn,
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    lineHeight = 16.sp
                )
            }
        }

        HorizontalDivider(color = Color(0xFF1E293B))

        points.forEachIndexed { idx, pair ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = chapter.accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = pair.first,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White,
                        lineHeight = 18.sp
                    )
                }
                Text(
                    text = pair.second,
                    fontSize = 12.sp,
                    color = Color(0xFFCBD5E1),
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(start = 20.dp)
                )
            }
            if (idx < points.lastIndex) {
                Spacer(modifier = Modifier.height(2.dp))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(chapter.accentColor.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                .border(1.dp, chapter.accentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                .padding(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = chapter.accentColor,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(top = 2.dp)
                )
                Text(
                    text = if (isRtl) chapter.tipFa else chapter.tipEn,
                    fontSize = 11.sp,
                    color = Color(0xFFE2E8F0),
                    lineHeight = 17.sp
                )
            }
        }
    }
}
