package com.otgflashtool.app.i18n

class FaStrings : UiStrings {
    override val appTitle = "فلش‌تول \u2066OTG\u2069"
    override val appSubtitle = "Mobile USB Firmware Flasher · ADB · Fastboot"
    override val navFlash = "فلش"
    override val navAdb = "ADB"
    override val navRoot = "روت"
    override val navGuide = "راهنما"
    override val navLogs = "گزارش"
    override val navAbout = "تنظیمات"
    override val langDialogTitle = "انتخاب زبان / Choose Language"
    override val langDialogSubtitle = "لطفاً زبان برنامه را انتخاب کنید (بعداً در تنظیمات قابل تغییر است):\nPlease select your preferred app language:"
    override val langPersianLabel = "فارسی (Persian)"
    override val langEnglishLabel = "English (انگلیسی)"
    override val disclaimerTitle = "هشدار ایمنی و سلب مسئولیت حرفه‌ای"
    override val disclaimerLead = "این اپلیکیشن یک ابزار تخصصی USB OTG برای توسعه‌دهندگان و تعمیرکاران حرفه‌ای است."
    override val disclaimerBullet1 = "• تمام مسئولیت بریک شدن (Brick) دستگاه مقصد، از دست رفتن اطلاعات، نصب فایل رام اشتباه یا ابطال گارانتی، کاملاً بر عهده کاربر است."
    override val disclaimerBullet2 = "• این برنامه هیچ تغییری در سیستم‌عامل گوشی میزبان (Host) ایجاد نمی‌کند، نیاز به Root ندارد و هیچ فایل رامی را میزبانی یا دانلود نمی‌کند."
    override val disclaimerBullet3 = "• تمام عملیات فقط از طریق رابط رسمی Android USB Host API (UsbManager) روی دستگاه خارجی متصل به کابل OTG انجام می‌شود."
    override val disclaimerCheckbox = "شرایط بالا را خواندم و مسئولیت استفاده روی دستگاه خارجی را می‌پذیرم."
    override val disclaimerConfirm = "تایید و ادامه"
    override val closeBtn = "بستن"
    override val usbConnectedTitle = "اتصال سخت‌افزاری USB برقرار است"
    override val usbStatusTitle = "وضعیت پورت USB OTG"
    override val usbReadyDefault = "آماده اتصال — سر OTG به گوشی مبدا و سر کابل شارژر به گوشی مقصد وصل شود"
    override val usbNoDevice = "دستگاهی روی پورت OTG یافت نشد — جهت کابل OTG را بررسی کنید"
    override val usbNoHostWarning = "هشدار: این گوشی میزبان ویژگی سخت‌افزاری USB OTG Host را گزارش نکرده است"
    override val usbDevicesFound: (Int) -> String = { n -> "$n دستگاه خارجی USB شناسایی شد — برای اتصال لمس کنید" }
    override val usbDisconnect = "قطع"
    override val usbScanConnect = "اسکن و اتصال"
    override val usbConnect = "اتصال"
    override val usbDetectedProto: (String) -> String = { p -> "پروتکل تشخیص‌داده‌شده: \u2066$p\u2069" }
    override val usbDriverLabel: (String) -> String = { d -> "درایور داخلی: \u2066$d\u2069" }
    override val usbConnecting = "در حال اتصال و تشخیص خودکار پروتکل..."
    override val usbDisconnectedMsg = "اتصال قطع شد"
    override val usbPermDenied = "مجوز دسترسی به پورت USB رد شد"
    override val usbMassStorageStatus: (String) -> String = { d -> "فلش مموری USB ($d) شناسایی شد — کابل OTG سالم است ✅. درایور usb-storage برای دسترسی SAF فعال است؛ از دکمه «مرور فلش USB» فایل رام یا ZIP را انتخاب کنید." }
    override val usbBrowseFlashBtn = "مرور فلش USB / پوشه (SAF)"
    override val safBrowserTitle = "مرورگر فایل‌های فلش USB و پوشه رام (SAF)"
    override val safBrowserDesc = "فایل‌های رام، بوت، ریکاوری و ZIP داخل فلش مموری USB یا پوشه انتخاب‌شده را مستقیماً برای فلش بارگذاری کنید:"
    override val safBrowserEmpty = "هیچ فایل قابل فلشی (.tar، .tar.md5، .zip، .apk، .img، .pit) در این مسیر پیدا نشد."
    override val safBrowserAutoFillSamBtn: (Int) -> String = { n -> "بارگذاری خودکار $n فایل رام سامسونگ (BL/AP/CP/CSC)" }
    override val safBrowserAutoFillDone: (Int) -> String = { n -> "$n اسلات رام سامسونگ به‌صورت خودکار بارگذاری شد ✅" }
    override val safBrowserLoadSlotDone: (String, String) -> String = { name, slot -> "فایل $name در بخش $slot بارگذاری شد ✅" }
    override val safBrowserPickAnotherBtn = "انتخاب پوشه / فلش دیگر"
    override val processing = "در حال پردازش..."
    override val cancelBtn = "لغو"
    override val cancellingLabel = "در حال لغو ایمن عملیات..."
    override val operationCancelledMsg = "عملیات توسط کاربر لغو شد"
    override val clearAllFilesBtn = "پاک کردن همه"
    override val usbWirelessToggleTitle = "حالت بی‌سیم (Galaxy Watch / Wi-Fi TCP 13579)"
    override val wirelessIpLabel = "آدرس IP"
    override val wirelessPortLabel = "پورت TCP"
    override val wirelessConnectBtn = "اتصال بی‌سیم"
    override val wirelessConnectedMsg: (String) -> String = { ep -> "Download Mode بی‌سیم متصل شد ($ep)" }
    override val wirelessConnectingMsg = "در حال اتصال بی‌سیم به Download Mode..."
    override val slotsTitle = "اسلات‌های رام ۵ فایله (Download Mode)"
    override val slotsDesc = "فایل‌های محلی خود (.tar، .tar.md5 یا .lz4) را از حافظه انتخاب کنید. پشتیبانی از پروتکل‌های v2، v3، بسته پرسرعت 1MB، ساعت هوشمند بی‌سیم و هاب USB چنددستگاهی."
    override val slotBlTitle = "بوت‌لودر"
    override val slotBlHint = "فایل BL_...tar.md5"
    override val slotApTitle = "سیستم و کرنل"
    override val slotApHint = "فایل AP_...tar.md5"
    override val slotCpTitle = "مودم و آنتن"
    override val slotCpHint = "فایل CP_...tar.md5"
    override val slotCscTitle = "منطقه و تنظیمات"
    override val slotCscHint = "فایل CSC یا HOME_CSC"
    override val slotUmsTitle = "داده کاربر (USERDATA)"
    override val slotUmsHint = "فایل UMS / USERDATA_...tar.md5"
    override val postFlashActionTitle = "عملیات پس از پایان فلش:"
    override val rebootActionNormal = "ریبوت"
    override val rebootActionRedownload = "دانلود مجدد"
    override val rebootActionShutdown = "خاموش"
    override val rebootActionStay = "ماندن"
    override val verifyMd5Label = "بررسی خودکار امضای .tar.md5 پیش از فلش"
    override val enhancedSpeedLabel = "حالت سرعت بالا (بسته 1MB در Loke v3+)"
    override val enhancedSpeedHint = "کاهش چشمگیر رفت‌وبرگشت USB؛ در صورت عدم پشتیبانی بوت‌لودر به‌صورت خودکار به 128KB برمی‌گردد."
    override val advancedOptionsTitle = "گزینه‌های پیشرفته (A/B، PIT، TFlash، Userdata، سرعت)"
    override val autoRepartitionCscLabel = "Re-Partition هوشمند از فایل CSC عادی"
    override val autoRepartitionCscHint = "در صورت انتخاب CSC عادی (غیر HOME_CSC) جدول PIT استخراج و اعمال می‌شود."
    override val eraseUserdataLabel = "پاک‌سازی کامل Userdata (Erase Userdata)"
    override val eraseUserdataHint = "تمام اطلاعات کاربر (Userdata) پاک و از نو ساخته می‌شود (معادل ریست فکتوری)."
    override val tflashLabel = "حالت TFlash (فلش روی کارت حافظه SD)"
    override val tflashHint = "ارسال فرمان فلش روی کارت حافظه خارجی (فقط در بوت‌لودرهای سازگار)."
    override val repartitionLabel = "بازچینی دستی پارتیشن‌ها (Re-Partition با PIT)"
    override val repartitionHint = "ارسال فایل .pit انتخابی یا استخراج از CSC پیش از فلش پارتیشن‌ها."
    override val pickPitBtn = "انتخاب فایل .pit"
    override val clearPitText = "حذف PIT"
    override val abSlotTitle = "انتخاب اسلات در گوشی‌های A/B واقعی (مثل A55 / S25)"
    override val abAutoLabel = "خودکار"
    override val abSlotALabel = "اسلات A"
    override val abSlotBLabel = "اسلات B"
    override val abBothLabel = "هر دو (A+B)"
    override val inspectPartitionsBtn = "اسکن و انتخاب پارتیشن‌ها"
    override val partitionsSelectedTitle: (Int, Int) -> String = { sel, total -> "پارتیشن‌های انتخاب‌شده برای فلش ($sel از $total)" }
    override val rebootDeviceBtn = "ریبوت سیستم"
    override val redownloadBtn = "دانلود مجدد"
    override val shutdownBtn = "خاموش کردن"
    override val rebootDeviceSentMsg = "فرمان خروج از Download Mode ارسال شد"
    override val flashDangerConfirmTitle = "تایید گزینه‌های حساس فلش"
    override val flashDangerConfirmBtn = "تایید و شروع فلش"
    override val readPitBtn = "خواندن PIT"
    override val startFlashBtn = "شروع فلش"
    override val startFlashMultiBtn: (Int) -> String = { n -> "شروع فلش ($n)" }
    override val flashAllUsbBtn: (Int) -> String = { n -> "فلش هم‌زمان همه $n دستگاه USB (هاب)" }
    override val multiTargetStatusTitle = "وضعیت فلش هم‌زمان چند دستگاه (USB Hub)"
    override val pitTableTitle: (Int) -> String = { n -> "جدول پارتیشن PIT گوشی مقصد ($n پارتیشن)" }
    override val flashPassMsg = "PASS! همه فایل‌ها با موفقیت فلش شدند"
    override val notifFlashTitle = "فلش USB OTG"
    override val notifFlashKeepConnected = "کابل OTG را تا پایان عملیات جدا نکنید"
    override val notifFastbootTitle: (String) -> String = { p -> "فلش Fastboot ($p)" }
    override val adbCardTitle = "کنترل ADB (انتقال به دانلود مود و Shell)"
    override val adbModeBadge: (String) -> String = { m -> "حالت فعال ADB: $m" }
    override val adbSideloadModeHint = "گوشی اکنون در حالت «ADB Sideload» است؛ در این حالت Shell و Reboot غیرفعال هستند و فقط ارسال فایل ZIP Sideload پذیرفته می‌شود."
    override val adbCmdLabel = "دستور ADB Shell"
    override val adbRunShellBtn = "اجرای دستور Shell"
    override val adbEmptyOutput = "(خروجی خالی)"
    override val adbRebootSent: (String) -> String = { t -> "دستور انتقال به $t ارسال شد" }
    override val adbRestartBtn = "ریبوت سیستم"
    override val adbEdlBtn = "EDL (9008)"
    override val adbSafeModeBtn = "حالت امن"
    override val adbSafeModeSentMsg = "دستور ورود به حالت امن (Safe Mode) ارسال شد ✅"
    override val adbSafeModeNonRootMsg = "منوی پاور روی گوشی مقصد باز شد؛ «خاموش کردن» را نگه دارید تا Safe Mode بیاید (گوشی غیرروت است)."
    override val twrpCardTitle = "فلش و انتقال مستقیم در ریکاوری کاستوم (TWRP / OrangeFox / CWM / AOSP)"
    override val twrpCardDesc = "سازگار با همه ریکاوری‌های کاستوم: خانواده TWRP (OrangeFox، PitchBlack، SkyHawk، RedWolf، Pterodon)، ریکاوری‌های کلاسیک (CWM، PhilZ، Carliv، 4EXT) و LineageOS / CyanogenMod / OmniROM / AOSP. در حالت recovery:: فایل فلش‌شدنی را مستقیماً یا با اسکریپت خودکار نصب کنید یا با ADB Push منتقل نمایید."
    override val twrpSideloadActiveNotice = "⚠️ گوشی اکنون در حالت ADB Sideload است؛ نصب مستقیم و ADB Push تا زمان خروج از Sideload غیرفعال هستند. فایل را از کارت «ADB Sideload» در بالا بفرستید یا در ریکاوری لغو کنید."
    override val twrpPickZipBtn = "انتخاب فایل فلش‌شدنی (.zip / Magisk .apk)"
    override val twrpDirectFlashBtn = "ارسال و نصب مستقیم در ریکاوری کاستوم"
    override val twrpFlashDone: (String) -> String = { name -> "فایل $name به ریکاوری منتقل و فرمان نصب اجرا شد ✅" }
    override val twrpStartSideloadBtn = "ورود خودکار به Sideload"
    override val twrpCancelSideloadBtn = "لغو حالت Sideload"
    override val twrpCancelSideloadDone = "درخواست خروج از حالت Sideload به ریکاوری ارسال شد"
    override val twrpWipeCacheBtn = "پاک‌سازی Cache و Dalvik"
    override val twrpWipeCacheDone = "پاک‌سازی Cache و Dalvik در ریکاوری انجام شد"
    override val adbPushTitle = "انتقال مستقیم فایل به حافظه گوشی مقصد (ADB Push / Sync)"
    override val adbPushPathLabel = "مسیر ذخیره در گوشی مقصد"
    override val adbPushPickBtn = "انتخاب فایل از گوشی مبدا"
    override val adbPushSendBtn = "ارسال فایل (ADB Push)"
    override val adbPushDone: (String) -> String = { path -> "فایل با موفقیت به $path منتقل شد ✅" }
    override val adbInstallApkBtn = "نصب مستقیم APK روی گوشی مقصد (pm install)"
    override val adbInstallApkDone: (String) -> String = { name -> "بسته $name روی گوشی مقصد نصب شد ✅" }
    override val recoveryBackupCardTitle = "بکاپ و بازگردانی پارتیشن ریکاوری (Recovery Backup / Restore)"
    override val recoveryBackupCardDesc = "بکاپ گرفتن از ریکاوری فعلی گوشی مقصد (.img) و ذخیره روی گوشی مبدا در همه ریکاوری‌های کاستوم (TWRP، OrangeFox، CWM، PhilZ، LineageOS) یا ADB روت‌شده، و بازگردانی ایمیج ریکاوری از طریق ADB یا Fastboot/FastbootD."
    override val recoveryBackupStartBtn = "گرفتن بکاپ از ریکاوری (.img)"
    override val recoveryBackupDoneMsg: (String) -> String = { name -> "بکاپ ریکاوری با موفقیت در $name ذخیره شد ✅" }
    override val recoveryRestorePickBtn = "انتخاب فایل بکاپ ریکاوری (.img)"
    override val recoveryRestoreStartBtn = "بازگردانی ریکاوری (Restore)"
    override val recoveryRestoreDoneMsg: (String) -> String = { name -> "فایل $name با موفقیت روی پارتیشن ریکاوری بازگردانی شد ✅" }
    override val recoveryRestoreConfirmTitle = "تایید بازگردانی پارتیشن ریکاوری"
    override val recoveryRestoreConfirmBody: (String) -> String = { name ->
        "فایل «$name» روی پارتیشن recovery گوشی مقصد نوشته می‌شود.\n\n• مطمئن شوید این فایل .img دقیقاً مخصوص همین مدل گوشی است.\n• فایل‌های اشتباه یا ناسازگار می‌توانند مانع ورود گوشی به ریکاوری شوند."
    }
    override val recoveryRestoreConfirmBtn = "تایید و بازگردانی"
    override val fastbootCardTitle = "فلشر Fastboot (شیائومی، پیکسل، وان‌پلاس...)"
    override val fastbootPartLabel = "نام پارتیشن (مثلاً boot, recovery, vbmeta)"
    override val fastbootPickImg = "انتخاب فایل ایمیج (.img)"
    override val fastbootFlashBtn = "فلش پارتیشن"
    override val fastbootRebootBtn = "ریبوت"
    override val fastbootFlashDone: (String) -> String = { p -> "پارتیشن $p با موفقیت فلش شد" }
    override val fastbootOemSectionTitle = "باز کردن رسمی بوت‌لودر (OEM Unlocking)"
    override val fastbootOemSectionDesc = "فقط زمانی کار می‌کند که مالک دستگاه قبلاً گزینه OEM unlocking را در Developer options روشن کرده باشد. روی بوت‌لودرهای قدیمی و مدیاتک (kernel=lk) به‌صورت خودکار با دستور «oem unlock» و «oem unlock-go» تلاش می‌کند. این دستور باعث ریست فکتوری کامل می‌شود."
    override val fastbootCheckUnlockBtn = "بررسی وضعیت قفل (خودکار)"
    override val fastbootUnlockBtn = "آنلاک (خودکار / flashing)"
    override val fastbootLockBtn = "قفل مجدد (خودکار)"
    override val fastbootOemConfirmTitle = "تایید دستور رسمی بوت‌لودر"
    override val fastbootOemUnlockConfirmBody = "دستور رسمی «fastboot flashing unlock» ارسال می‌شود و روی بوت‌لودرهای مدیاتک LK / اندروید قدیمی به‌صورت خودکار به «oem unlock» و «oem unlock-go» سوییچ می‌کند.\n\n• ابتدا باید گزینه OEM unlocking توسط مالک دستگاه در Developer options فعال شده باشد.\n• تایید این عملیات روی صفحه گوشی مقصد باعث پاک شدن کامل اطلاعات (Factory Reset) می‌شود."
    override val fastbootOemLockConfirmBody = "دستور رسمی «fastboot flashing lock» (و در مدل‌های قدیمی مدیاتک LK دستور «oem lock») ارسال می‌شود.\n\n• فقط روی رام رسمی (Stock) اجرا کنید؛ قفل کردن بوت‌لودر روی رام یا ریکاوری غیررسمی می‌تواند باعث بوت‌لوپ شود و اطلاعات را پاک می‌کند."
    override val fastbootOemConfirmBtn = "ارسال دستور"
    override val fastbootInspectBtn = "خواندن متغیرها (getvar)"
    override val fastbootFastbootdBtn = "Fastbootd"
    override val fastbootSlotABtn = "اسلات A"
    override val fastbootSlotBBtn = "اسلات B"
    override val fastbootProtectedConfirmTitle = "هشدار پارتیشن حساس و حیاتی"
    override val fastbootProtectedConfirmBody: (String) -> String = { p ->
        "⚠️ پارتیشن «$p» جزو پارتیشن‌های حیاتی یا اطلاعات شخصی (IMEI / کالیبراسیون / Userdata / FRP) است.\n\nفلش اشتباه این پارتیشن می‌تواند باعث پریدن آنتن، خرابی سنسورها یا پاک شدن کامل اطلاعات شود. آیا از فلش کردن «$p» مطمئن هستید؟"
    }
    override val fastbootProtectedConfirmBtn = "تایید و فلش پارتیشن"
    override val fastbootRecoveryBtn = "Recovery"
    override val fastbootBootloaderBtn = "Bootloader"
    override val fastbootEdlBtn = "EDL (9008)"
    override val edlConfirmTitle = "ورود به حالت Qualcomm EDL (9008)"
    override val edlConfirmBody = "دستور ورود به حالت اضطراری Qualcomm EDL 9008 به گوشی مقصد ارسال می‌شود.\n\n• در حالت EDL صفحه گوشی مقصد کاملاً سیاه می‌شود و روشن نمی‌ماند.\n• برای خروج از EDL (در صورت نیاز)، دکمه پاور را ۱۰ تا ۱۵ ثانیه نگه دارید.\n• توجه: در برخی مدل‌های جدید شیائومی و کوالکام ورود نرم‌افزاری به EDL بدون آنلاک بوت‌لودر یا تست‌پوینت مسدود است."
    override val edlConfirmBtn = "ورود به EDL"
    override val samCscCardTitle = "تغییر CSC و اطلاعات مودم سامسونگ (USB AT OTG)"
    override val samCscCardDesc = "از طریق درگاه مودم CDC-ACM سامسونگ (بدون نیاز به روت یا کامپیوتر) مشخصات رام، CSC فعال فعلی و تغییر CSC را روی رام‌های Multi-CSC (مثل KSA, XSG, THR, EUR, BTU) اجرا کنید. گوشی مقصد در حالت روشن و با صفحه باز متصل شود."
    override val samCscCodeLabel = "کد ۳ حرفی CSC مقصد (مثلاً XSG, KSA, THR, INS)"
    override val samCscReadInfoBtn = "خواندن مشخصات و CSC"
    override val samCscChangeBtn = "تغییر CSC با OTG"
    override val samCscRebootBtn = "ریبوت (AT+CFUN=1,1)"
    override val samCscChangedMsg: (String) -> String = { csc -> "تغییر CSC به «$csc» انجام شد ✅ (برای اعمال نهایی گوشی را ریبوت کنید)" }
    override val samCscConfirmTitle = "تایید تغییر منطقه (CSC) سامسونگ"
    override val samCscConfirmBody: (String) -> String = { csc ->
        "کد CSC هدف به «$csc» تغییر داده می‌شود (ارسال دستورهای AT+SWATD=0 و AT+PRECONFG=2,$csc).\n\n• توجه: کد $csc حتماً باید داخل بسته Multi-CSC فعلی رام گوشی مقصد موجود باشد.\n• برخی دستگاه‌ها پس از تغییر CSC نیاز به ریبوت یا ریست خودکار دارند."
    }
    override val magiskCardTitle = "ابزار روت با Magisk (دانلود رسمی، تبدیل به ZIP و Sideload)"
    override val magiskCardDesc = "Magisk یک ابزار متن‌باز مدیریت روت، ماژول‌ها و Zygisk است. آخرین نسخه رسمی را از گیت‌هاب دانلود کنید؛ معمولاً همین فایل .apk رسمی مستقیماً قابل فلش در TWRP / ADB Sideload است (یا در صورت نیاز می‌توانید آن را به .zip تبدیل کنید، و برای روش دوم boot/init_boot پچ‌شده را با Fastboot فلش بزنید)."
    override val magiskDownloadBtn = "دریافت آخرین نسخه Magisk از گیت‌هاب"
    override val magiskConvertBtn = "تبدیل Magisk.apk به فایل فلش‌شدنی (.zip)"
    override val magiskConvertNote = "💡 نکته: معمولاً برای فایل فلش‌شدنی نیازی نیست Magisk را از .apk به .zip تبدیل کنید؛ همین .apk بودن برای فلش کردن در بیشتر ریکاوری‌های کاستوم (TWRP / OrangeFox / PBRP) و ADB Sideload کفایت می‌کند. این دکمه برای ریکاوری‌های قدیمی‌تر (مثل CWM / PhilZ / Carliv / AOSP) است که فقط .zip را نمایش می‌دهند یا نصب می‌کنند."
    override val magiskConvertDone: (String) -> String = { name -> "فایل فلش‌شدنی $name با موفقیت ساخته شد" }
    override val magiskInvalidApkError = "فایل انتخاب‌شده یک APK/ZIP معتبر نیست (هدر PK یافت نشد)."
    override val sideloadTitle = "فلش در ریکاوری کاستوم (ADB Sideload)"
    override val sideloadReadyTitle = "حالت ADB Sideload فعال است — آماده فلش مستقیم"
    override val sideloadAutoSyncedNote: (String) -> String = { name -> "فایل «$name» به‌صورت خودکار برای Sideload آماده شد ✅" }
    override val adbToolsCollapsedInSideloadTitle: (Boolean) -> String = { open ->
        if (open) "بستن سایر ابزارهای غیرفعال در حالت Sideload"
        else "نمایش سایر ابزارهای ADB / ریکاوری کاستوم و Fastboot (غیرفعال در Sideload)"
    }
    override val sideloadPickZip = "انتخاب فایل فلش‌شدنی (.zip / .apk) برای Sideload"
    override val sideloadFlashBtn = "ارسال و فلش (ADB Sideload)"
    override val sideloadDoneMsg = "ADB Sideload با موفقیت کامل شد"
    override val guide1Title = "۱. جهت صحیح وصل کردن کابل OTG (بسیار مهم)"
    override val guide1Host = "• گوشی مبدا (گوشی که فایل را می‌ریزد): سر آداپتور OTG باید به این گوشی وصل شود."
    override val guide1Target = "• گوشی مقصد (گوشی که فایل رویش نصب می‌شود): سر کابل شارژر عادی باید به این گوشی وصل شود."
    override val guide1Note = "نکته: اگر سر OTG را برعکس به گوشی مقصد بزنید، گوشی مبدا هیچ دستگاهی را روی پورت USB نخواهد دید."
    override val guideDevTitle = "۲. فعال‌سازی Developer Options و USB Debugging"
    override val guideDevBody = "• برای استفاده از بخش ADB (انتقال به دانلود مود/ریکاورى با یک کلیک یا دستورات Shell)، فعال کردن گزینه‌های توسعه‌دهنده (Developer Options) و اشکال‌زدایی USB (USB Debugging) در تنظیمات گوشی مقصد ضروری است.\n" +
        "• برای فلش مستقیم در حالت Download Mode الزام قطعی نیست، اما ترجیحاً قبل از شروع این دو گزینه را در تنظیمات گوشی مقصد فعال کنید تا در صورت نیاز به ریبوت از طریق ADB یا بررسی قفل OEM به مشکل نخورید."
    override val guideDevToggleTitle = "بلد نیستید Developer Options و USB Debugging را فعال کنید؟"
    override val guideDevToggleSubtitle = "برای مشاهده آموزش گام‌به‌گام لمس کنید"
    override val guideDevSteps = "۱) وارد تنظیمات (Settings) گوشی شوید و به پایین بروید و روی «درباره تلفن» (About phone) بزنید.\n" +
        "۲) وارد «اطلاعات نرم‌افزار» (Software information) شوید (در برخی گوشی‌ها گزینه بعدی همین صفحه است).\n" +
        "۳) روی «شماره ساخت» (Build number) ۷ بار پشت سر هم بزنید تا پیام «حالت توسعه‌دهنده فعال شد» ظاهر شود (در صورت درخواست، رمز یا الگوی گوشی را وارد کنید).\n" +
        "۴) به صفحه اصلی تنظیمات برگردید؛ در پایین‌ترین قسمت، منوی جدید «گزینه‌های توسعه‌دهنده» (Developer options) اضافه شده است. وارد آن شوید.\n" +
        "۵) گزینه «اشکال‌زدایی USB» (USB debugging) را روشن کنید و OK بزنید.\n" +
        "۶) هنگام اتصال کابل OTG در حالت روشن (ADB)، پیغام «Allow USB debugging?» روی صفحه گوشی مقصد ظاهر می‌شود؛ تیک Always allow را بزنید و Allow را لمس کنید."
    override val guide2Title = "۳. نکات مهم برای گوشی‌های Micro-USB و مدل‌های قدیمی‌تر"
    override val guide2Body = "• برخی گوشی‌های Micro-USB (مثل J7 Prime / SM-G610F) هنگام میزبان بودن (Host)، جریان خروجی پورت USB ضعیف‌تری نسبت به گوشی‌های Type-C (مثل A13 / SM-A137F) دارند. اگر گوشی دوم شناسایی نشد:\n" +
        "  ۱) شارژ گوشی مبدا حداقل بالای ۵۰٪ باشد.\n" +
        "  ۲) در تنظیمات گوشی مبدا چک کنید گزینه OTG Connection روشن باشد.\n" +
        "  ۳) از تبدیل OTG سالم با پین ID استاندارد (یا کابل OTG برق‌دار Y-Cable) استفاده کنید.\n" +
        "• برای مدل‌های قدیمی‌تر (مثل Note 2 / GT-N7100 با پروتکل v2)، برنامه به‌طور خودکار اندازه سکانس را روی ۸ مگابایت تنظیم کرده و خطاهای بافر USB را پاک‌سازی می‌کند."
    override val guide3Title = "۴. مراحل صحیح فلش ۵ فایله، بی‌سیم و چنددستگاهی (Download Mode)"
    override val guide3Body = "۱) گوشی مقصد را خاموش کنید و وارد Download Mode شوید. پس از دیدن صفحه هشدار آبی، یک‌بار «ولوم بالا» (Continue) را بزنید تا عبارت Downloading... نمایش داده شود (یا برای Galaxy Watch وارد Wireless Download Mode شده و به وای‌فای ساعت متصل شوید و از بخش اتصال بی‌سیم با IP 192.168.49.1:13579 متصل شوید).\n" +
        "۲) کابل OTG را مطابق جهت مرحله ۱ وصل کنید و دکمه «اسکن و اتصال» را بزنید تا جدول پارتیشن PIT خوانده شود. در صورت اتصال هم‌زمان چند گوشی از طریق هاب USB، دکمه «فلش هم‌زمان همه دستگاه‌ها» فعال می‌شود.\n" +
        "۳) فایل‌های BL، AP، CP، CSC و در صورت نیاز UMS (USERDATA) را انتخاب کنید. استفاده از HOME_CSC اطلاعات را حفظ می‌کند ولی CSC عادی یا گزینه «Erase Userdata» گوشی را ریست فکتوری می‌کند.\n" +
        "۴) قابلیت‌های پیشرفته: حالت سرعت بالا (1MB در Loke v3+)، بررسی خودکار MD5، انتخاب پارتیشن‌های خاص یا اسلات A/B واقعی (A55/S25)، حالت TFlash، Re-Partition دستی یا هوشمند از CSC، و انتخاب وضعیت پایانی (ریبوت، دانلود مجدد، خاموش یا ماندن).\n" +
        "۵) تا پایان پیام PASS! اتصال را قطع نکنید. اگر وسط فلش خطایی رخ داد، گوشی مقصد را با «ولوم پایین + پاور (۷ ثانیه)» ریستارت کرده و مجدد وارد Downloading... شوید."
    override val guide4Title = "۵. راهنمای ADB، Fastboot و OEM Unlocking"
    override val guide4Body = "• برای ADB: در گوشی مقصد USB Debugging را روشن کنید و پس از اتصال، پیغام Allow USB Debugging را روی صفحه گوشی مقصد تایید کنید. سپس می‌توانید با یک کلیک گوشی را ریستارت کنید یا به Download Mode، Fastboot، Recovery، حالت Qualcomm EDL (9008) و حالت امن (Safe Mode) ببرید.\n" +
        "• برای Fastboot: گوشی مقصد را در حالت Fastboot قرار دهید، نام پارتیشن (مثلاً boot یا recovery) و فایل .img را انتخاب کرده و فلش کنید. از دکمه «خواندن متغیرها» برای مشاهده product/slot/fastbootd و از کلیدهای سریع Fastbootd، Recovery، Bootloader، EDL و Slot A/B استفاده کنید.\n" +
        "• برای تغییر CSC سامسونگ بدون کامپیوتر: گوشی روشن را با کابل OTG وصل کنید (مودم USB Modem / CDC-ACM خودکار شناسایی می‌شود) و از کارت «تغییر CSC و اطلاعات مودم سامسونگ» در تب ADB کد جدید مثل XSG یا KSA را ثبت کنید.\n" +
        "• برای OEM Unlocking رسمی: ابتدا در گوشی مقصد وارد Settings → Developer options شوید و گزینه «OEM unlocking» را با رمز خودتان روشن کنید، سپس گوشی را به Fastboot ببرید و از دکمه «بررسی وضعیت قفل» یا «flashing unlock» استفاده کنید (تایید نهایی روی صفحه گوشی مقصد انجام شده و باعث ریست فکتوری استاندارد اندروید می‌شود)."
    override val guide5Title = "۶. راهنمای روت با Magisk Manager (تبدیل APK به ZIP، Sideload و Fastboot)"
    override val guide5Body = "• ویژگی‌های Magisk: مدیریت دسترسی Root برنامه‌ها، نصب ماژول‌های Magisk و قابلیت Zygisk (متن‌باز در گیت‌هاب topjohnwu/Magisk).\n" +
        "• پیش‌نیاز مهم: نصب فایل APK به‌تنهایی گوشی را روت نمی‌کند! بوت‌لودر گوشی مقصد حتماً باید آنلاک باشد و روش نصب به ریکاوری یا نسخه اندروید دستگاه بستگی دارد.\n" +
        "• روش ۱ (دارای ریکاوری کاستوم مثل TWRP / OrangeFox):\n" +
        "  ۱) از تب ADB دکمه «دریافت آخرین نسخه Magisk از گیت‌هاب» را بزنید و فایل Magisk-vXX.X.apk را دانلود کنید.\n" +
        "  ۲) 💡 نکته مهم: معمولاً برای فایل فلش‌شدنی نیازی به تبدیل Magisk از .apk به .zip نیست و همین .apk بودن برای فلش کردن در TWRP، OrangeFox و ADB Sideload کفایت می‌کند. تبدیل به .zip فقط برای ریکاوری‌های قدیمی‌تری است که پسوند .apk را نشان نمی‌دهند.\n" +
        "  ۳) گوشی مقصد را به ریکاوری کاستوم ببرید و از بخش «فلش مستقیم در TWRP» یا «ADB Sideload» داخل همین برنامه فایل .apk (یا .zip تبدیل‌شده) را فلش کنید.\n" +
        "• روش ۲ (بدون ریکاوری کاستوم — گوشی‌های جدیدتر با Fastboot):\n" +
        "  فایل boot.img (یا init_boot.img در اندروید ۱۳ به بالا) را داخل برنامه Magisk پچ کنید و سپس فایل magisk_patched را در بخش Fastboot همین برنامه روی پارتیشن boot یا init_boot فلش بزنید.\n" +
        "⚠️ هشدار: روت کردن ممکن است برخی برنامه‌های بانکی را از کار بیندازد یا در صورت فایل اشتباه باعث مشکل بوت شود؛ حتماً قبل از شروع بکاپ تهیه کنید."
    override val guideFullDlToggleTitle = "راهنمای جامع و کامل فلش OTG سامسونگ (ساختار فایل‌ها، A/B، خطاهای رایج و پرسش‌های متداول)"
    override val guideFullDlToggleSubtitle = "بخش مرجع کامل — برای باز/بسته کردن جزئیات کامل کلیک کنید"
    override val guideFullDlSections = "【 ۱. پیش‌نیازها و محدودیت‌های سخت‌افزاری (Host و Target) 】\n" +
        "• گوشی میزبان (Host): باید سخت‌افزار USB Host (OTG) را پشتیبانی کند (Android 5.0+ با تایید قابلیت FEATURE_USB_HOST).\n" +
        "• دستگاه‌های خاص مثل Android TV یا برخی کروم‌بوک‌ها ممکن است دسترسی سطح پایین UsbManager را محدود کنند یا جریان USB کافی نداشته باشند.\n" +
        "• دستگاه‌های دارای A/B واقعی در سامسونگ (مثل Galaxy A55 و سری S25): این گوشی‌ها دو اسلات پارتیشن دارند؛ حالت «خودکار» یا انتخاب دستی Slot A / Slot B / Both در بخش گزینه‌های پیشرفته را با دقت بررسی کنید.\n" +
        "• قبل از شروع، حتماً فایل‌های رام را از منابع معتبر دقیقاً مطابق با مدل دستگاه (Model Number مثل SM-A137F) و کد باینری (Bootloader Revision مثل U9/S9) دریافت کنید؛ دانلود رام مدل اشتباه باعث بریک یا SW REV CHECK FAIL می‌شود.\n\n" +
        "【 ۲. شناخت کامل فایل‌های ۵ فایله رام سامسونگ 】\n" +
        "• BL (Bootloader): بوت‌لودر سطح پایین و اجزای راه‌انداز اولیه (sboot، param، up_param). معمولاً برای آپدیت‌های جدیدتر ضروری است.\n" +
        "• AP (System & Kernel): بزرگ‌ترین فایل رام؛ شامل boot.img، init_boot، recovery، super.img (system/vendor/product) و کرنل.\n" +
        "• CP (Modem / Baseband): فریمور مودم شبکه، آنتن، 4G/5G و برقراری تماس (modem.bin / radio).\n" +
        "• CSC در مقابل HOME_CSC (بسیار مهم):\n" +
        "  – CSC_...: فایل منطقه همراه با اسکریپت ریست فکتوری و جدول PIT داخلی؛ فلش این فایل تمام اطلاعات کاربر (Userdata) را پاک می‌کند و برای حل مشکل بوت‌لوپ یا تغییر کامل منطقه پیشنهاد می‌شود.\n" +
        "  – HOME_CSC_...: فایل منطقه برای آپدیت رام بدون پاک شدن اطلاعات و برنامه‌های کاربر.\n" +
        "• UMS / USERDATA: مخصوص رام‌های اپراتوری یا پکیج‌های سفارشی کاربر.\n\n" +
        "【 ۳. آماده‌سازی قبل از فلش و نکات پایداری در پس‌زمینه 】\n" +
        "• شارژ گوشی مبدا و گوشی مقصد هر دو ترجیحاً بالای ۵۰٪ باشد تا وسط انتقال فایل سنگین AP برق قطع نشود.\n" +
        "• در تنظیمات باتری گوشی مبدا (Host)، مصرف باتری برنامه را روی «بدون محدودیت» (Unrestricted) بگذارید تا سیستم‌عامل وسط انتقال ۴ تا ۸ گیگابایتی پردازش پس‌زمینه را نبندد (برنامه خودکار از Foreground Service + Keep Screen On استفاده می‌کند).\n" +
        "• در طول فلش گوشی را تکان ندهید و از تبدیل‌های OTG لق یا کابل‌های فرسوده استفاده نکنید.\n\n" +
        "【 ۴. گام‌به‌گام ورود به Download Mode و فلش ایمن 】\n" +
        "۱) گوشی مقصد را کاملاً خاموش کنید.\n" +
        "۲) کلیدهای «ولوم بالا + ولوم پایین» را هم‌زمان نگه دارید و کابل USB را به گوشی مقصد وصل کنید (در گوشی‌های قدیمی‌تر دارای دکمه Home: کلیدهای Home + ولوم پایین + پاور را هم‌زمان نگه دارید).\n" +
        "۳) در صفحه هشدار آبی/فیروزه‌ای، یک‌بار «ولوم بالا» (Continue) را بزنید تا وارد محیط Downloading... شوید.\n" +
        "۴) در برنامه روی «اسکن و اتصال» بزنید و دسترسی USB Host را تایید کنید تا وضعیت Added! نمایش داده شود.\n" +
        "۵) اسلات‌های BL/AP/CP/CSC را پر کنید؛ تیک بررسی MD5 برای اطمینان از سالم بودن دانلود پیشنهاد می‌شود.\n" +
        "۶) روی «شروع فلش» بزنید و تا ظاهر شدن پیام سبز PASS! صبر کنید.\n" +
        "• نکته خروج سریع بدون فایل: اگر گوشی مقصد داخل Download Mode گیر کرده و فقط می‌خواهید خارج شوید، با اسلات‌های خالی مستقیماً دکمه «ریبوت سیستم»، «دانلود مجدد» یا «خاموش کردن» را بزنید.\n\n" +
        "【 ۵. گزینه‌های پیشرفته و قابلیت‌های ویژه 】\n" +
        "• حالت سرعت بالا (Enhanced Speed 1MB): سرعت انتقال رام AP را در بوت‌لودرهای Loke v3+ چند برابر می‌کند و در صورت ناسازگاری به‌صورت خودکار به 128KB برمی‌گردد.\n" +
        "• Re-Partition (دستی با PIT یا خودکار از CSC عادی): فقط زمانی فعال کنید که فایل PIT مطمئنی دارید یا پارتیشن‌بندی دستگاه تغییر کرده است.\n" +
        "• اسکن و انتخاب پارتیشن‌های خاص: پیش از فلش می‌توانید فقط پارتیشن مورد نیاز (مثلاً فقط boot یا recovery) را از داخل فایل .tar/.tar.md5 تیک بزنید.\n" +
        "• TFlash: ارسال دستور فلش روی کارت حافظه SD در بوت‌لودرهای خاص قدیمی.\n" +
        "• فلش هم‌زمان چند دستگاه (USB Hub) و حالت بی‌سیم Wi-Fi TCP 13579 (برای Galaxy Watch در حالت Wireless Download Mode).\n\n" +
        "【 ۶. عیب‌یابی خطاهای رایج و پرسش‌های متداول (FAQ) 】\n" +
        "• گوشی شناسایی نمی‌شود؟ جهت کابل OTG را چک کنید (سر OTG فقط به گوشی مبدا)، پورت شارژ را تمیز کنید و در گوشی‌های شیائومی/اوپو/ویوو/ریلمی گزینه «OTG Connection» را در تنظیمات گوشی مبدا روشن نمایید.\n" +
        "• خطای قفل پورت 0x04E8:0x6860 روی سامسونگ؟ اگر گوشی مقصد داخل TWRP است وارد منوی Mount → «Disable MTP» شوید؛ اگر داخل اندروید عادی است حالت USB مقصد را از File Transfer به PTP یا MIDI تغییر دهید.\n" +
        "• استفاده از فلش مموری USB و هاب OTG؟ هنگام اتصال فلش مموری USB (با هاب USB یا مستقیم)، کافی است از دکمه «مرور فلش USB / پوشه (SAF)» پوشه فلش را انتخاب کنید تا رام ۵ فایله یا فایل ZIP/IMG مستقیم بارگذاری شود.\n" +
        "• خطای SW REV. CHECK FAIL (Fused/Binary) روی صفحه گوشی مقصد؟ یعنی باینری (کاراکتر پنجم از آخر ورژن رام، مثلاً U9 یا S8) فایل انتخابی قدیمی‌تر از باینری فعلی گوشی است؛ سامسونگ اجازه دانگرید باینری را نمی‌دهد و باید رام با باینری مساوی یا بالاتر دانلود کنید.\n" +
        "• خطای KG State / RMM / Prenormal؟ به دلیل قفل امنیتی KnoxGuard/OEM امکان فلش فایل غیررسمی وجود ندارد و فقط باید رام رسمی امضاشده همان مدل فلش شود.\n" +
        "• توقف روی SetupConnection یا قطع ناگهانی؟ یک‌بار با «ولوم پایین + پاور (۷ تا ۱۰ ثانیه)» گوشی مقصد را ریستارت اجباری کنید، دوباره به Downloading... بروید و گزینه Enhanced Speed 1MB را خاموش کرده و مجدد تست کنید."
    override val logsTitle: (Int) -> String = { n -> "گزارش زنده USB ($n)" }
    override val copyBtn = "کپی"
    override val clearBtn = "پاک"
    override val logsCopiedMsg = "گزارش در حافظه کپی شد"
    override val bugReportBtn = "ارسال باگ و لاگ"
    override val bugReportDialogTitle = "ارسال گزارش باگ و لاگ به توسعه‌دهنده"
    override val bugReportAutoSpecsTitle = "مشخصات خودکار استخراج‌شده گوشی مبدا و مقصد (ضمیمه گزارش):"
    override val bugReportDescLabel = "توضیح مشکل (اختیاری — مشخصات گوشی خودکار ضمیمه می‌شود)"
    override val bugReportDescHint = "فقط توضیح دهید چه اتفاقی افتاد (مدل گوشی، اندروید، ABI و لاگ‌ها خودکار ثبت شده‌اند)..."
    override val bugReportSendEmailBtn = "ارسال با ایمیل"
    override val bugReportCopyBtn = "کپی گزارش کامل"
    override val bugReportGithubBtn = "ثبت در GitHub"
    override val bugReportCopiedMsg = "گزارش کامل باگ در حافظه کپی شد"
    override val hostSpecsCardTitle = "مشخصات سخت‌افزاری و سیستمی این گوشی (Host)"
    override val hostSpecsCopyBtn = "کپی مشخصات گوشی و USB"
    override val hostSpecsCopiedMsg = "مشخصات کامل گوشی مبدا و دستگاه‌های USB در حافظه کپی شد"
    override val settingsCardTitle = "تنظیمات زبان (Language)"
    override val settingsLangLabel = "زبان رابط کاربری برنامه را انتخاب کنید:"
    override val updateCardTitle = "بررسی نسخه جدید (غیرمزاحم و اختیاری)"
    override val updateCheckBtn = "بررسی نسخه جدید"
    override val updateCheckingMsg = "در حال بررسی آخرین نسخه در گیت‌هاب..."
    override val updateUpToDateMsg: (String) -> String = { v -> "شما در حال استفاده از آخرین نسخه ($v) هستید ✅" }
    override val updateAvailableMsg: (String) -> String = { v -> "نسخه جدید $v منتشر شده است!" }
    override val updateCheckFailedMsg: (String) -> String = { err -> "امکان بررسی نسخه جدید فراهم نشد ($err)" }
    override val updateMarketNote = "هیچ پنجره اجباری روی صفحه ظاهر نمی‌شود؛ می‌توانید هر زمان از گیت‌هاب یا سایر مارکت‌های اندرویدی برنامه را به‌روزرسانی کنید."
    override val updateOpenReleaseBtn = "مشاهده و دانلود نسخه جدید در گیت‌هاب"
    override val updateAutoCheckLabel = "بررسی بی‌صدا در پس‌زمینه تنظیمات"
    override val updateAutoCheckHint = "فقط وضعیت آپدیت را در همین بخش به‌روز می‌کند (بدون هیچ پیام اجباری روی صفحه)."
    override val aboutTitle = "فلش‌تول OTG — OTG FlashTool"
    override val aboutVersionLine: (String) -> String = { v -> "نسخه $v · ابزار متن‌باز فلش موبایل به موبایل بدون نیاز به کامپیوتر" }
    override val aboutDesc = "توسعه‌یافته با Kotlin و Jetpack Compose برای ارتباط مستقیم با دستگاه دوم از طریق رابط استاندارد USB Host اندروید (Download Mode v2/v3، بی‌سیم TCP 13579، ADB، ریکاوری کاستوم و Fastboot) با درایورهای داخلی سامسونگ و سایر برندها."
    override val githubCardTitle = "سورس‌کد و دریافت آپدیت‌ها (GitHub)"
    override val githubOpenRepo = "صفحه گیت‌هاب"
    override val githubOpenReleases = "نسخه‌های APK"
    override val socialCardTitle = "ارتباط با ما و شبکه‌های اجتماعی (Teniment)"
    override val socialCardSubtitle = "برای آموزش‌های ویدیویی، نسخه‌های جدید و پشتیبانی ما را دنبال کنید:"
    override val contactEmailLabel = "ایمیل پشتیبانی و توسعه‌دهنده:"
    override val contactEmailCopied = "ایمیل در حافظه کپی شد"
    override val complianceCardTitle = "استانداردهای امنیتی و انطباق با گوگل پلی و F-Droid"
    override val complianceBody = "• استفاده انحصاری از Android USB Host API رسمی برای فلش OTG موبایل به موبایل (بدون نیاز اجباری به Root) + ماژول کاملاً اختیاری Root در صورت فعال‌سازی دستی توسط کاربر.\n" +
        "• مجوز INTERNET فقط برای اتصال محلی Wi-Fi TCP پورت 13579 و بررسی اختیاری/غیرمزاحم نسخه جدید در گیت‌هاب استفاده می‌شود — بدون هیچ ردیاب یا تبلیغات.\n" +
        "• ارسال لاگ و گزارش باگ کاملاً ارادی و با کلیک کاربر (از طریق ایمیل یا کپی متن) انجام می‌شود و هیچ اطلاعاتی خودکار ارسال نمی‌گردد.\n" +
        "• انتخاب فایل‌ها از طریق Storage Access Framework (SAF) — بدون درخواست مجوز حساس MANAGE_EXTERNAL_STORAGE.\n" +
        "• مجهز به Foreground Service با نوتیفیکیشن شفاف پیشرفت برای جلوگیری از توقف وسط فلش."
    override val showDisclaimerAgain = "مشاهده مجدد هشدار ایمنی و سلب مسئولیت"
    override val crashDialogTitle = "گزارش خطای اجرای قبلی"
    override val crashDialogSubtitle = "برنامه در اجرای قبلی به‌صورت ناگهانی بسته شده است. جزئیات فنی خطا ذخیره شد تا قابل بررسی یا ارسال باشد:"
    override val crashCopyBtn = "کپی متن خطا"
    override val crashSendBugBtn = "ارسال گزارش باگ"
    override val crashCopiedMsg = "متن خطای کرش در حافظه کپی شد"


}
