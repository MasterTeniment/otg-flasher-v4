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
}
