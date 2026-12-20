package com.otgflashtool.app.tools

import android.annotation.SuppressLint
import android.os.Build

data class SamsungCscPreset(
    val code: String,
    val titleFa: String,
    val titleEn: String,
    val multiCscFamily: String,
    val callRecording: Boolean,
    val noteFa: String,
    val noteEn: String
)

data class SamsungShellCscReport(
    val sourceLabel: String,
    val manufacturer: String = "",
    val model: String = "",
    val activeCsc: String = "",
    val countryIso: String = "",
    val omcVersion: String = "",
    val omcResPath: String = "",
    val carrierId: String = "",
    val availableFirmwareCscs: List<String> = emptyList(),
    val preconfigPackagePresent: Boolean = false
)

object SamsungCscEngine {
    val presetCatalog: List<SamsungCscPreset> = listOf(
        SamsungCscPreset("THR", "ایران (THR)", "Iran (THR)", "OJM", false, "منوی فارسی و تقویم رسمی + آپدیت خاورمیانه", "Iran region & local carrier settings"),
        SamsungCscPreset("XSG", "امارات (XSG)", "UAE (XSG)", "OJM", false, "آپدیت سریع‌تر One UI · Multi-CSC OJM", "Fast One UI OTA updates · OJM"),
        SamsungCscPreset("EGY", "مصر (EGY)", "Egypt (EGY)", "OJM", true, "ضبط تماس بومی سامسونگ (بدون روت) · OJM", "Native Call Recording (No Root) · OJM"),
        SamsungCscPreset("ILO", "اسرائیل (ILO)", "ILO (Multi-OJM)", "OJM", true, "ضبط تماس بومی سامسونگ + آپدیت سریع · OJM", "Native Call Recording + Fast OTA · OJM"),
        SamsungCscPreset("KSA", "عربستان (KSA)", "Saudi Arabia (KSA)", "OJM", false, "تنظیمات شبکه خاورمیانه · OJM", "Middle East carrier profile · OJM"),
        SamsungCscPreset("MID", "عراق (MID)", "Iraq (MID)", "OJM", false, "پروفایل خاورمیانه · OJM", "Middle East Multi-CSC · OJM"),
        SamsungCscPreset("TUR", "ترکیه (TUR)", "Turkey (TUR)", "OJM/OXM", false, "پشتیبانی VoLTE/5G منطقه‌ای", "Regional VoLTE/5G carrier profile"),
        SamsungCscPreset("AFG", "افغانستان (AFG)", "Afghanistan (AFG)", "OJM", false, "پروفایل OJM هم‌خانواده خاورمیانه", "OJM Middle East Multi-CSC"),
        SamsungCscPreset("PAK", "پاکستان (PAK)", "Pakistan (PAK)", "OJM", false, "پروفایل جنوب آسیا / OJM", "South Asia OJM profile"),
        SamsungCscPreset("THL", "تایلند (THL)", "Thailand (THL)", "OLM/OXM", true, "ضبط تماس بومی سامسونگ (بدون روت) · OLM", "Native Call Recording (No Root) · OLM"),
        SamsungCscPreset("XXV", "ویتنام (XXV)", "Vietnam (XXV)", "OLM", true, "ضبط تماس بومی سامسونگ · OLM (A/M/S)", "Native Call Recording · OLM"),
        SamsungCscPreset("XME", "مالزی (XME)", "Malaysia (XME)", "OLM", false, "رام OLM جنوب شرق آسیا", "Southeast Asia OLM profile"),
        SamsungCscPreset("INS", "هند (INS)", "India (INS)", "ODM/OJM", true, "ضبط تماس بومی + Samsung Pay/Caller ID", "Native Call Recording · India"),
        SamsungCscPreset("EUX", "اروپا (EUX)", "Europe (EUX)", "OXM", false, "Multi-CSC واحد اروپا + دریافت سریع‌تر رام", "Unified EU OXM · Fast OTA"),
        SamsungCscPreset("DBT", "آلمان (DBT)", "Germany (DBT)", "OXM", false, "بدون برنامه اضافی اپراتور · OXM", "Clean unbranded EU · OXM"),
        SamsungCscPreset("BTU", "انگلیس (BTU)", "UK (BTU)", "OXM", false, "رام آزاد بریتانیا · OXM", "UK unlocked OXM firmware"),
        SamsungCscPreset("XAA", "آمریکا آزاد (XAA)", "USA Unlocked (XAA)", "OYN/U1", false, "فقط مخصوص مدل‌های U/U1 آمریکا", "USA U/U1 models only")
    )

    @SuppressLint("PrivateApi")
    fun readSystemPropHost(key: String): String {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java, String::class.java)
            (method.invoke(null, key, "") as? String)?.trim().orEmpty()
        }.getOrDefault("")
    }

    fun readHostPassiveSummary(): SamsungShellCscReport {
        val active = readSystemPropHost("ro.csc.sales_code")
            .ifBlank { readSystemPropHost("mdc.unified_sales_code") }
            .ifBlank { readSystemPropHost("ro.boot.sales_code") }
        val omcVer = readSystemPropHost("ro.omc.build.version")
        val resPath = readSystemPropHost("persist.sys.omc_respath")
        val country = readSystemPropHost("ro.csc.countryiso_code")
        val carrierId = readSystemPropHost("ro.boot.carrierid")
        return SamsungShellCscReport(
            sourceLabel = "Host Device (Read-Only)",
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            activeCsc = active.uppercase(),
            countryIso = country.uppercase(),
            omcVersion = omcVer,
            omcResPath = resPath,
            carrierId = carrierId
        )
    }

    fun inspectViaShell(
        sourceLabel: String,
        execShell: (String) -> String,
        onLog: (String) -> Unit
    ): SamsungShellCscReport {
        val script = """
            echo "MFG=${'$'}(getprop ro.product.manufacturer 2>/dev/null)"
            echo "MODEL=${'$'}(getprop ro.product.model 2>/dev/null)"
            echo "CSC=${'$'}(getprop ro.csc.sales_code 2>/dev/null)"
            echo "CSC2=${'$'}(getprop ro.boot.sales_code 2>/dev/null)"
            echo "COUNTRY=${'$'}(getprop ro.csc.countryiso_code 2>/dev/null)"
            echo "OMCV=${'$'}(getprop ro.omc.build.version 2>/dev/null)"
            echo "OMCP=${'$'}(getprop persist.sys.omc_respath 2>/dev/null)"
            echo "CID=${'$'}(getprop ro.boot.carrierid 2>/dev/null)"
            echo "PRECFG=${'$'}(pm path com.sec.android.Preconfig 2>/dev/null | head -n 1)"
            echo "CSCLIST_BEGIN"
            for d in /optics/configs/carriers /prism/etc/carriers /system/csc /omr; do
              if [ -d "${'$'}d" ]; then
                ls -1 "${'$'}d" 2>/dev/null
              fi
            done
            echo "CSCLIST_END"
        """.trimIndent()

        val raw = execShell(script)
        onLog("[$sourceLabel] پاسخ بررسی CSC بدون روت:\n${raw.take(800)}")

        val kv = mutableMapOf<String, String>()
        val cscSet = linkedSetOf<String>()
        var inList = false
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed == "CSCLIST_BEGIN") {
                inList = true
                return@forEach
            }
            if (trimmed == "CSCLIST_END") {
                inList = false
                return@forEach
            }
            if (inList) {
                val candidate = trimmed.substringAfterLast('/').uppercase()
                if (Regex("^[A-Z0-9]{3}$").matches(candidate)) {
                    cscSet.add(candidate)
                }
            } else {
                val idx = trimmed.indexOf('=')
                if (idx > 0) {
                    kv[trimmed.substring(0, idx)] = trimmed.substring(idx + 1).trim()
                }
            }
        }

        val active = kv["CSC"].orEmpty().ifBlank { kv["CSC2"].orEmpty() }.uppercase()
        return SamsungShellCscReport(
            sourceLabel = sourceLabel,
            manufacturer = kv["MFG"].orEmpty(),
            model = kv["MODEL"].orEmpty(),
            activeCsc = active,
            countryIso = kv["COUNTRY"].orEmpty().uppercase(),
            omcVersion = kv["OMCV"].orEmpty(),
            omcResPath = kv["OMCP"].orEmpty(),
            carrierId = kv["CID"].orEmpty(),
            availableFirmwareCscs = cscSet.sorted(),
            preconfigPackagePresent = kv["PRECFG"].orEmpty().contains("package:", ignoreCase = true)
        )
    }

    fun launchPreconfigViaShell(
        sourceLabel: String,
        execShell: (String) -> String,
        onLog: (String) -> Unit
    ): Pair<Boolean, String> {
        val script = """
            echo "PKG=${'$'}(pm path com.sec.android.Preconfig 2>/dev/null | head -n 1)"
            am start -n com.sec.android.Preconfig/.Preconfig 2>&1 || true
            am start -n com.sec.android.Preconfig/.PreconfigActivity 2>&1 || true
            am start -n com.sec.android.Preconfig/.ui.PreconfigActivity 2>&1 || true
            am start -a com.samsung.android.action.SECRET_CODE -d "android_secret_code://27262826" 2>&1 || true
        """.trimIndent()
        val out = execShell(script)
        onLog("[$sourceLabel] Preconfig Launch:\n$out")
        val started = out.contains("Starting: Intent", ignoreCase = true) &&
            !out.lines().all {
                it.contains("Error", ignoreCase = true) ||
                    it.contains("Permission Denial", ignoreCase = true) ||
                    it.contains("Activity class", ignoreCase = true)
            }
        return started to out.trim()
    }

    /**
     * Tries to open Samsung's hidden Preconfig CSC selector directly on THIS phone without needing a second device.
     */
    fun launchLocalPreconfigDirect(context: android.content.Context): Pair<Boolean, String> {
        val candidates = listOf(
            android.content.Intent().setClassName("com.sec.android.Preconfig", "com.sec.android.Preconfig.Preconfig"),
            android.content.Intent().setClassName("com.sec.android.Preconfig", "com.sec.android.Preconfig.PreconfigActivity"),
            android.content.Intent().setClassName("com.sec.android.Preconfig", "com.sec.android.Preconfig.ui.PreconfigActivity"),
            android.content.Intent("com.samsung.android.action.SECRET_CODE", android.net.Uri.parse("android_secret_code://27262826"))
        )
        for (intent in candidates) {
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            val ok = runCatching { context.startActivity(intent) }.isSuccess
            if (ok) return true to "Preconfig opened directly on this device"
        }
        return false to "Direct Preconfig launch restricted on this firmware; use Root Change CSC, Shizuku, or dialer *#272*IMEI#."
    }

    private fun isValidCscCode(code: String): Boolean {
        return Regex("^[A-Z0-9]{3}$").matches(code.trim().uppercase(java.util.Locale.US))
    }

    /**
     * Reads complete CSC / OMC / EFS status directly on THIS rooted (su or Shizuku Root uid=0) phone.
     */
    fun inspectRootHostCsc(
        context: android.content.Context,
        useShizukuRoot: Boolean,
        onLog: (String) -> Unit
    ): SamsungRootCscReport {
        val script = """
            echo "UID=${'$'}(id -u 2>/dev/null || echo 2000)"
            echo "MFG=${'$'}(getprop ro.product.manufacturer 2>/dev/null)"
            echo "MODEL=${'$'}(getprop ro.product.model 2>/dev/null)"
            echo "CSC=${'$'}(getprop ro.csc.sales_code 2>/dev/null)"
            echo "CSC2=${'$'}(getprop ro.boot.sales_code 2>/dev/null)"
            echo "MDC=${'$'}(getprop mdc.unified_sales_code 2>/dev/null)"
            echo "COUNTRY=${'$'}(getprop ro.csc.countryiso_code 2>/dev/null)"
            echo "OMCV=${'$'}(getprop ro.omc.build.version 2>/dev/null)"
            echo "OMCP=${'$'}(getprop persist.sys.omc_respath 2>/dev/null)"
            echo "CID=${'$'}(getprop ro.boot.carrierid 2>/dev/null)"
            if [ -d /efs/imei ]; then echo "EFS=1"; else echo "EFS=0"; fi
            echo "MPS=${'$'}(cat /efs/imei/mps_code.dat 2>/dev/null | tr -d '\r\n ')"
            echo "OMCNW=${'$'}(cat /efs/imei/omcnw_code.dat 2>/dev/null | tr -d '\r\n ')"
            echo "OMCNW2=${'$'}(cat /efs/imei/omcnw_code2.dat 2>/dev/null | tr -d '\r\n ')"
            echo "SALES=${'$'}(cat /efs/imei/sales_code.dat 2>/dev/null | tr -d '\r\n ')"
            echo "PRODC=${'$'}(cat /efs/imei/prodcode.dat 2>/dev/null | tr -d '\r\n ')"
            if which resetprop >/dev/null 2>&1 || [ -x /data/adb/magisk/resetprop ]; then echo "RP=1"; else echo "RP=0"; fi
            if [ -f /data/adb/service.d/98_otg_csc_spoof.sh ]; then echo "PERSIST=1"; else echo "PERSIST=0"; fi
            if [ -d /data/adb/otg_csc_backup ]; then echo "BACKUP=1"; else echo "BACKUP=0"; fi
            echo "CSCLIST_BEGIN"
            for d in /optics/configs/carriers /prism/etc/carriers /system/csc /omr; do
              if [ -d "${'$'}d" ]; then
                ls -1 "${'$'}d" 2>/dev/null
              fi
            done
            echo "CSCLIST_END"
        """.trimIndent()

        val res = com.otgflashtool.app.root.RootEngine.execPrivileged(context, useShizukuRoot, script, 20L)
        onLog("[Root Host CSC Inspect]\n${res.combined.take(1200)}")
        val kv = mutableMapOf<String, String>()
        val cscSet = linkedSetOf<String>()
        var inList = false
        res.stdout.lineSequence().forEach { line ->
            val t = line.trim()
            if (t == "CSCLIST_BEGIN") {
                inList = true
                return@forEach
            }
            if (t == "CSCLIST_END") {
                inList = false
                return@forEach
            }
            if (inList) {
                val cand = t.substringAfterLast('/').uppercase(java.util.Locale.US)
                if (isValidCscCode(cand)) cscSet.add(cand)
            } else {
                val idx = t.indexOf('=')
                if (idx > 0) kv[t.substring(0, idx)] = t.substring(idx + 1).trim()
            }
        }
        if (kv["UID"] != "0") {
            throw IllegalStateException("دسترسی روت (uid=0) فعال نیست؛ ابتدا سوئیچ روت یا Shizuku Root/Sui را فعال کنید.")
        }
        val active = kv["CSC"].orEmpty()
            .ifBlank { kv["MDC"].orEmpty() }
            .ifBlank { kv["CSC2"].orEmpty() }
            .uppercase(java.util.Locale.US)
        return SamsungRootCscReport(
            manufacturer = kv["MFG"].orEmpty(),
            model = kv["MODEL"].orEmpty(),
            activeCsc = active,
            countryIso = kv["COUNTRY"].orEmpty().uppercase(java.util.Locale.US),
            omcVersion = kv["OMCV"].orEmpty(),
            omcResPath = kv["OMCP"].orEmpty(),
            carrierId = kv["CID"].orEmpty(),
            efsPresent = kv["EFS"] == "1",
            mpsCodeDat = kv["MPS"].orEmpty().uppercase(java.util.Locale.US),
            omcnwCodeDat = kv["OMCNW"].orEmpty().uppercase(java.util.Locale.US),
            omcnwCode2Dat = kv["OMCNW2"].orEmpty().uppercase(java.util.Locale.US),
            salesCodeDat = kv["SALES"].orEmpty().uppercase(java.util.Locale.US),
            prodCodeDat = kv["PRODC"].orEmpty(),
            hasResetprop = kv["RP"] == "1",
            hasPersistentScript = kv["PERSIST"] == "1",
            hasBackup = kv["BACKUP"] == "1",
            availableFirmwareCscs = cscSet.sorted()
        )
    }

    /**
     * Applies a rooted Samsung CSC change on THIS phone with mandatory EFS backup first.
     * Supports updating existing EFS CSC dat files (`mps_code.dat`, `omcnw_code.dat`, `sales_code.dat`), runtime `resetprop` override,
     * and optional persistent `/data/adb/service.d/98_otg_csc_spoof.sh`.
     */
    fun applyRootHostCsc(
        context: android.content.Context,
        useShizukuRoot: Boolean,
        targetCsc: String,
        updateEfsFiles: Boolean,
        applyResetprop: Boolean,
        persistAcrossBoots: Boolean,
        onLog: (String) -> Unit
    ): String {
        val code = targetCsc.trim().uppercase(java.util.Locale.US)
        require(isValidCscCode(code)) { "کد CSC باید دقیقاً ۳ کاراکتر انگلیسی/عددی باشد (مثلاً THR، XSG، EGY)." }
        require(updateEfsFiles || applyResetprop) { "حداقل یکی از روش‌های EFS یا resetprop را انتخاب کنید." }

        val ts = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        val sdBackup = "/sdcard/OTGFlashTool/Backups/CSC_EFS_$ts"
        val adbBackup = "/data/adb/otg_csc_backup"
        val persistFile = "/data/adb/service.d/98_otg_csc_spoof.sh"

        val script = buildString {
            append("set -e\n")
            append("if [ \"\$(id -u)\" != \"0\" ]; then echo 'ERR_NO_ROOT'; exit 2; fi\n")
            // 1) Always back up existing EFS CSC files before touching anything
            append("if [ -d /efs/imei ]; then\n")
            append("  mkdir -p '$sdBackup' '$adbBackup'\n")
            append("  for f in mps_code.dat omcnw_code.dat omcnw_code2.dat sales_code.dat; do\n")
            append("    if [ -f \"/efs/imei/\$f\" ]; then\n")
            append("      cp -p \"/efs/imei/\$f\" '$sdBackup/'\n")
            append("      if [ ! -f \"$adbBackup/\$f\" ]; then cp -p \"/efs/imei/\$f\" '$adbBackup/'; fi\n")
            append("    fi\n")
            append("  done\n")
            append("  echo 'BACKUP_DIR=$sdBackup'\n")
            append("fi\n")

            // 2) Update existing EFS CSC dat files cleanly preserving perms & SELinux context
            if (updateEfsFiles) {
                append("UPDATED_EFS=''\n")
                append("if [ -d /efs/imei ]; then\n")
                append("  for f in mps_code.dat omcnw_code.dat omcnw_code2.dat sales_code.dat; do\n")
                append("    if [ -f \"/efs/imei/\$f\" ]; then\n")
                append("      printf '%s' '$code' > \"/efs/imei/\$f\"\n")
                append("      restorecon \"/efs/imei/\$f\" 2>/dev/null || true\n")
                append("      UPDATED_EFS=\"\$UPDATED_EFS \$f\"\n")
                append("    fi\n")
                append("  done\n")
                append("  if [ -z \"\$UPDATED_EFS\" ]; then\n")
                append("    printf '%s' '$code' > /efs/imei/mps_code.dat\n")
                append("    chmod 664 /efs/imei/mps_code.dat 2>/dev/null || true\n")
                append("    restorecon /efs/imei/mps_code.dat 2>/dev/null || true\n")
                append("    UPDATED_EFS='mps_code.dat(created)'\n")
                append("  fi\n")
                append("  echo \"EFS_UPDATED=\$UPDATED_EFS\"\n")
                append("else\n")
                append("  echo 'EFS_MISSING=1'\n")
                append("fi\n")
            }

            // 3) Live runtime resetprop (Magisk/KernelSU/APatch)
            if (applyResetprop) {
                append("RP=\"\$(which resetprop 2>/dev/null || echo /data/adb/magisk/resetprop)\"\n")
                append("if [ -x \"\$RP\" ] || which resetprop >/dev/null 2>&1; then\n")
                append("  \"\$RP\" -n ro.csc.sales_code '$code' 2>/dev/null || true\n")
                append("  \"\$RP\" -n mdc.unified_sales_code '$code' 2>/dev/null || true\n")
                append("  \"\$RP\" -n ro.boot.sales_code '$code' 2>/dev/null || true\n")
                append("  \"\$RP\" persist.sys.csc_sales_code '$code' 2>/dev/null || true\n")
                append("  echo 'RESETPROP_OK=1'\n")
                if (persistAcrossBoots) {
                    append("  mkdir -p /data/adb/service.d\n")
                    append("  cat > '$persistFile' <<'EOF_CSC'\n")
                    append("#!/system/bin/sh\n")
                    append("RP=\"\$(which resetprop 2>/dev/null || echo /data/adb/magisk/resetprop)\"\n")
                    append("[ -x \"\$RP\" ] || which resetprop >/dev/null 2>&1 || exit 0\n")
                    append("\"\$RP\" -n ro.csc.sales_code '$code' 2>/dev/null || true\n")
                    append("\"\$RP\" -n mdc.unified_sales_code '$code' 2>/dev/null || true\n")
                    append("\"\$RP\" -n ro.boot.sales_code '$code' 2>/dev/null || true\n")
                    append("EOF_CSC\n")
                    append("  chmod 755 '$persistFile'\n")
                    append("  echo 'PERSIST_OK=1'\n")
                }
                append("else\n")
                append("  echo 'RESETPROP_MISSING=1'\n")
                append("fi\n")
            } else if (!persistAcrossBoots) {
                append("rm -f '$persistFile' 2>/dev/null || true\n")
            }
            append("sync\n")
        }

        val res = com.otgflashtool.app.root.RootEngine.execPrivileged(context, useShizukuRoot, script, 25L)
        onLog("[Root Host Change CSC -> $code]\n${res.combined}")
        if (!res.isSuccess || res.stdout.contains("ERR_NO_ROOT")) {
            throw IllegalStateException("تغییر CSC با روت ناموفق بود: ${res.combined.ifBlank { "Root denied" }}")
        }

        val parts = mutableListOf<String>()
        if (res.stdout.contains("EFS_UPDATED=")) {
            val files = res.stdout.lineSequence().firstOrNull { it.startsWith("EFS_UPDATED=") }?.removePrefix("EFS_UPDATED=").orEmpty().trim()
            parts.add("EFS ($files)")
        } else if (res.stdout.contains("EFS_MISSING=1")) {
            parts.add("پوشه /efs/imei یافت نشد (غیرسامسونگ یا ساختار متفاوت)")
        }
        if (res.stdout.contains("RESETPROP_OK=1")) parts.add("resetprop زنده")
        if (res.stdout.contains("PERSIST_OK=1")) parts.add("سرویس بوت دائمی")
        if (res.stdout.contains("RESETPROP_MISSING=1")) parts.add("resetprop نصب نیست")

        return "تغییر CSC این گوشی به $code انجام شد ✅ [${parts.joinToString(" · ")}] — بکاپ: $sdBackup"
    }

    /**
     * Restores original backed-up EFS CSC dat files (`mps_code.dat`, `omcnw_code.dat`, `sales_code.dat`) and removes the persistent CSC boot script.
     */
    fun restoreRootHostCscBackup(
        context: android.content.Context,
        useShizukuRoot: Boolean,
        onLog: (String) -> Unit
    ): String {
        val script = """
            set -e
            if [ "$(id -u)" != "0" ]; then echo 'ERR_NO_ROOT'; exit 2; fi
            RESTORED=''
            if [ -d /data/adb/otg_csc_backup ] && [ -d /efs/imei ]; then
              for f in mps_code.dat omcnw_code.dat omcnw_code2.dat sales_code.dat; do
                if [ -f "/data/adb/otg_csc_backup/${'$'}f" ]; then
                  cp -p "/data/adb/otg_csc_backup/${'$'}f" "/efs/imei/${'$'}f"
                  restorecon "/efs/imei/${'$'}f" 2>/dev/null || true
                  RESTORED="${'$'}RESTORED ${'$'}f"
                fi
              done
            fi
            rm -f /data/adb/service.d/98_otg_csc_spoof.sh 2>/dev/null || true
            sync
            echo "RESTORED=${'$'}RESTORED"
        """.trimIndent()
        val res = com.otgflashtool.app.root.RootEngine.execPrivileged(context, useShizukuRoot, script, 20L)
        onLog("[Root Host CSC Restore]\n${res.combined}")
        if (!res.isSuccess || res.stdout.contains("ERR_NO_ROOT")) {
            throw IllegalStateException("بازگردانی بکاپ CSC ناموفق بود: ${res.combined}")
        }
        val restored = res.stdout.lineSequence().firstOrNull { it.startsWith("RESTORED=") }?.removePrefix("RESTORED=").orEmpty().trim()
        return if (restored.isNotBlank()) {
            "بکاپ اصلی CSC بازگردانی شد ($restored) و اسکریپت بوت حذف گردید ✅"
        } else {
            "اسکریپت بوت CSC حذف شد (بکاپ EFS قبلی در /data/adb/otg_csc_backup وجود نداشت؛ می‌توانید فایل‌های بکاپ SD را بررسی کنید)."
        }
    }
}

data class SamsungRootCscReport(
    val manufacturer: String = "",
    val model: String = "",
    val activeCsc: String = "",
    val countryIso: String = "",
    val omcVersion: String = "",
    val omcResPath: String = "",
    val carrierId: String = "",
    val efsPresent: Boolean = false,
    val mpsCodeDat: String = "",
    val omcnwCodeDat: String = "",
    val omcnwCode2Dat: String = "",
    val salesCodeDat: String = "",
    val prodCodeDat: String = "",
    val hasResetprop: Boolean = false,
    val hasPersistentScript: Boolean = false,
    val hasBackup: Boolean = false,
    val availableFirmwareCscs: List<String> = emptyList()
)
