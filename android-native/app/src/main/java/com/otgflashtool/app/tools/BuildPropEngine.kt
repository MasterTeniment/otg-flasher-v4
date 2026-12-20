package com.otgflashtool.app.tools

import android.content.Context
import android.net.Uri
import android.os.Build
import com.otgflashtool.app.root.RootEngine
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class BuildPropSource(val labelFa: String, val labelEn: String, val path: String) {
    GETPROP("پراپرتی‌های زنده (getprop)", "Live Runtime (getprop)", "getprop"),
    SYSTEM("/system/build.prop", "/system/build.prop", "/system/build.prop"),
    VENDOR("/vendor/build.prop", "/vendor/build.prop", "/vendor/build.prop"),
    PRODUCT("/product/build.prop", "/product/build.prop", "/product/build.prop"),
    ODM("/odm/build.prop", "/odm/build.prop", "/odm/build.prop"),
    MODULE_PROP("ماژول system.prop ما", "Generated Module system.prop", "/data/adb/modules/otg_buildprop_tweaks/system.prop")
}

data class BuildPropEntry(
    val key: String,
    val value: String,
    val isComment: Boolean = false
)

data class BuildPropPreset(
    val key: String,
    val suggestedValue: String,
    val titleFa: String,
    val titleEn: String,
    val group: String
)

object BuildPropEngine {
    const val MODULE_ID = "otg_buildprop_tweaks"
    const val MODULE_DIR = "/data/adb/modules/$MODULE_ID"
    const val MODULE_SYS_PROP = "$MODULE_DIR/system.prop"

    val commonPresets: List<BuildPropPreset> = listOf(
        BuildPropPreset("ro.csc.sales_code", "XSG", "کد منطقه سامسونگ (CSC)", "Samsung CSC Sales Code", "CSC"),
        BuildPropPreset("ro.sf.lcd_density", "420", "چگالی صفحه (DPI)", "Screen LCD Density (DPI)", "Display"),
        BuildPropPreset("persist.camera.HAL3.enabled", "1", "فعال‌سازی Camera2 API / HAL3", "Enable Camera2 API (HAL3)", "Camera"),
        BuildPropPreset("ro.product.model", Build.MODEL.orEmpty(), "نام مدل دستگاه", "Device Model Name", "Model"),
        BuildPropPreset("ro.product.manufacturer", Build.MANUFACTURER.orEmpty(), "سازنده دستگاه", "Device Manufacturer", "Model"),
        BuildPropPreset("debug.sf.hw", "1", "رندر سخت‌افزاری رابط کاربری", "GPU Hardware Composition", "Perf"),
        BuildPropPreset("wifi.supplicant_scan_interval", "180", "فاصله اسکن وای‌فای (ثانیه)", "Wi-Fi Scan Interval (sec)", "Network"),
        BuildPropPreset("ro.telephony.default_network", "9", "حالت شبکه پیش‌فرض (LTE/Auto)", "Default Radio Network Mode", "Network"),
        BuildPropPreset("persist.sys.timezone", "Asia/Tehran", "منطقه زمانی سیستم", "System Timezone", "CSC"),
        BuildPropPreset("ro.config.media_vol_steps", "25", "تعداد پله‌های صدای رسانه", "Media Volume Steps", "Perf"),
        BuildPropPreset("fw.max_users", "3", "حداکثر کاربران سیستم", "Max Multi-User Profiles", "Misc"),
        BuildPropPreset("debug.egl.swapinterval", "1", "همگام‌سازی فریم (VSync)", "EGL Swap Interval", "Perf")
    )

    private val KEY_REGEX = Regex("^[A-Za-z0-9_.\\-]+$")

    fun isValidPropKey(key: String): Boolean = KEY_REGEX.matches(key.trim())

    private fun sq(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    /**
     * Reads properties either passively without root (getprop / readable /system/build.prop)
     * or via Root/Shizuku Root for protected partitions and module system.prop.
     */
    fun loadProperties(
        context: Context,
        source: BuildPropSource,
        hasRootOrShizukuRoot: Boolean,
        useShizukuRoot: Boolean,
        onLog: (String) -> Unit
    ): List<BuildPropEntry> {
        val raw = when {
            source == BuildPropSource.GETPROP -> {
                if (hasRootOrShizukuRoot) {
                    RootEngine.execPrivileged(context, useShizukuRoot, "getprop", 15L).stdout
                } else {
                    readGetpropNoRoot()
                }
            }
            hasRootOrShizukuRoot -> {
                val p = source.path
                val script = if (source == BuildPropSource.SYSTEM) {
                    "if [ -f /system/build.prop ]; then cat /system/build.prop; " +
                        "elif [ -f /system/system/build.prop ]; then cat /system/system/build.prop; " +
                        "else echo '__MISSING__'; fi"
                } else {
                    "if [ -f ${sq(p)} ]; then cat ${sq(p)}; else echo '__MISSING__'; fi"
                }
                RootEngine.execPrivileged(context, useShizukuRoot, script, 15L).stdout
            }
            else -> {
                // Best-effort read-only attempt without root
                val f = java.io.File(source.path)
                val alt = if (source == BuildPropSource.SYSTEM) java.io.File("/system/system/build.prop") else null
                when {
                    f.canRead() -> runCatching { f.readText() }.getOrDefault("")
                    alt != null && alt.canRead() -> runCatching { alt.readText() }.getOrDefault("")
                    else -> "__MISSING__"
                }
            }
        }

        if (raw.contains("__MISSING__") && raw.trim() == "__MISSING__") {
            onLog("build.prop: مسیر ${source.path} در این دستگاه موجود یا قابل خواندن نیست.")
            return emptyList()
        }

        val parsed = if (source == BuildPropSource.GETPROP) {
            parseGetpropOutput(raw)
        } else {
            parsePropFileContent(raw)
        }
        onLog("build.prop (${source.path}): ${parsed.size} مورد خوانده شد.")
        return parsed
    }

    private fun readGetpropNoRoot(): String {
        return runCatching {
            val p = ProcessBuilder("getprop").redirectErrorStream(true).start()
            BufferedReader(InputStreamReader(p.inputStream, Charsets.UTF_8)).use { it.readText() }
        }.getOrDefault("")
    }

    fun parseGetpropOutput(raw: String): List<BuildPropEntry> {
        val reg = Regex("^\\[([^\\]]+)\\]:\\s*\\[(.*)\\]$")
        val list = mutableListOf<BuildPropEntry>()
        raw.lineSequence().forEach { line ->
            val m = reg.matchEntire(line.trim())
            if (m != null) {
                list.add(BuildPropEntry(key = m.groupValues[1], value = m.groupValues[2]))
            }
        }
        return list.sortedBy { it.key.lowercase(Locale.US) }
    }

    fun parsePropFileContent(raw: String): List<BuildPropEntry> {
        val list = mutableListOf<BuildPropEntry>()
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEach
            val idx = trimmed.indexOf('=')
            if (idx > 0) {
                val k = trimmed.substring(0, idx).trim()
                val v = trimmed.substring(idx + 1).trim()
                list.add(BuildPropEntry(key = k, value = v))
            }
        }
        return list.sortedBy { it.key.lowercase(Locale.US) }
    }

    /**
     * Applies a property immediately in memory using Magisk/KernelSU/APatch `resetprop`.
     */
    fun applyResetprop(
        context: Context,
        useShizukuRoot: Boolean,
        key: String,
        value: String,
        onLog: (String) -> Unit
    ): String {
        val cleanKey = key.trim()
        val cleanVal = value.replace("\n", "").replace("\r", "")
        require(isValidPropKey(cleanKey)) { "کلید build.prop نامعتبر است: $cleanKey" }

        val script = """
            if [ "${'$'}(id -u)" != "0" ]; then echo 'ERR_NO_ROOT'; exit 2; fi
            RP="${'$'}(which resetprop 2>/dev/null || echo /data/adb/magisk/resetprop)"
            if [ -x "${'$'}RP" ] || which resetprop >/dev/null 2>&1; then
              "${'$'}RP" -n ${sq(cleanKey)} ${sq(cleanVal)} 2>&1 || "${'$'}RP" ${sq(cleanKey)} ${sq(cleanVal)} 2>&1
              echo "NOW=${'$'}(getprop ${sq(cleanKey)} 2>/dev/null)"
            else
              echo 'ERR_NO_RESETPROP'
              exit 3
            fi
        """.trimIndent()
        val res = RootEngine.execPrivileged(context, useShizukuRoot, script, 15L)
        onLog("[resetprop] $cleanKey=$cleanVal -> ${res.combined}")
        if (res.stdout.contains("ERR_NO_ROOT")) throw IllegalStateException("دسترسی روت (uid=0) فعال نیست.")
        if (res.stdout.contains("ERR_NO_RESETPROP")) throw IllegalStateException("ابزار resetprop یافت نشد (نیازمند Magisk/KernelSU/APatch).")
        if (!res.isSuccess) throw IllegalStateException("اجرای resetprop ناموفق بود: ${res.combined}")
        return "پراپرتی زنده اعمال شد ✅ ($cleanKey = $cleanVal)"
    }

    /**
     * Saves/updates a property inside a clean, reversible systemless Magisk/KernelSU/APatch module
     * (`/data/adb/modules/otg_buildprop_tweaks/system.prop`). Safe on Android 10–17 EROFS/AVB!
     */
    fun upsertSystemlessModuleProp(
        context: Context,
        useShizukuRoot: Boolean,
        key: String,
        value: String,
        onLog: (String) -> Unit
    ): String {
        val cleanKey = key.trim()
        val cleanVal = value.replace("\n", "").replace("\r", "")
        require(isValidPropKey(cleanKey)) { "کلید build.prop نامعتبر است: $cleanKey" }

        val moduleProp = """
            id=$MODULE_ID
            name=OTG FlashTool build.prop Tweaks
            version=v1.0
            versionCode=1
            author=OTG FlashTool
            description=Systemless build.prop overrides managed cleanly from OTG FlashTool Root Kit.
        """.trimIndent()

        val script = """
            set -e
            if [ "${'$'}(id -u)" != "0" ]; then echo 'ERR_NO_ROOT'; exit 2; fi
            mkdir -p '$MODULE_DIR'
            if [ ! -f '$MODULE_DIR/module.prop' ]; then
              cat > '$MODULE_DIR/module.prop' <<'EOF_MOD'
$moduleProp
EOF_MOD
            fi
            touch '$MODULE_SYS_PROP'
            TMP='/data/local/tmp/otg_sysprop.tmp'
            grep -v "^${'$'}(printf '%s' ${sq(cleanKey)} | sed 's/\./\\./g')=" '$MODULE_SYS_PROP' > "${'$'}TMP" 2>/dev/null || true
            printf '%s=%s\n' ${sq(cleanKey)} ${sq(cleanVal)} >> "${'$'}TMP"
            mv -f "${'$'}TMP" '$MODULE_SYS_PROP'
            chmod 644 '$MODULE_DIR/module.prop' '$MODULE_SYS_PROP'
            sync
            echo "OK_MOD=1"
        """.trimIndent()

        val res = RootEngine.execPrivileged(context, useShizukuRoot, script, 20L)
        onLog("[Systemless Module system.prop] $cleanKey=$cleanVal -> ${res.combined}")
        if (res.stdout.contains("ERR_NO_ROOT")) throw IllegalStateException("دسترسی روت (uid=0) فعال نیست.")
        if (!res.isSuccess) throw IllegalStateException("ثبت در ماژول system.prop ناموفق بود: ${res.combined}")
        return "در ماژول systemless ذخیره شد ✅ ($cleanKey = $cleanVal) — برای اعمال دائمی ریبوت کنید."
    }

    fun removeSystemlessModule(
        context: Context,
        useShizukuRoot: Boolean,
        onLog: (String) -> Unit
    ): String {
        val res = RootEngine.execPrivileged(
            context,
            useShizukuRoot,
            "if [ \"\$(id -u)\" != \"0\" ]; then echo ERR_NO_ROOT; exit 2; fi; rm -rf '$MODULE_DIR' && sync && echo OK",
            15L
        )
        onLog("[Remove system.prop module] ${res.combined}")
        if (res.stdout.contains("ERR_NO_ROOT")) throw IllegalStateException("دسترسی روت فعال نیست.")
        if (!res.isSuccess) throw IllegalStateException("حذف ماژول ناموفق بود: ${res.combined}")
        return "ماژول $MODULE_ID حذف شد ✅ — پس از ریبوت همه مقادیر به حالت کارخانه برمی‌گردند."
    }

    /**
     * Backs up `/system/build.prop` and attempts legacy RW edit (only works on writable ext4 /system;
     * on modern EROFS/dynamic/AVB devices cleanly suggests using the Systemless Module mode instead).
     */
    fun editLegacySystemBuildProp(
        context: Context,
        useShizukuRoot: Boolean,
        key: String,
        value: String,
        onLog: (String) -> Unit
    ): String {
        val cleanKey = key.trim()
        val cleanVal = value.replace("\n", "").replace("\r", "")
        require(isValidPropKey(cleanKey)) { "کلید build.prop نامعتبر است: $cleanKey" }

        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val backupPath = "/sdcard/OTGFlashTool/Backups/build.prop.$ts.bak"
        val script = """
            if [ "${'$'}(id -u)" != "0" ]; then echo 'ERR_NO_ROOT'; exit 2; fi
            TARGET='/system/build.prop'
            [ -f /system/system/build.prop ] && TARGET='/system/system/build.prop'
            mkdir -p /sdcard/OTGFlashTool/Backups
            cp -f "${'$'}TARGET" ${sq(backupPath)} || true
            mount -o rw,remount / 2>/dev/null || mount -o rw,remount /system 2>/dev/null || true
            if [ ! -w "${'$'}TARGET" ]; then
              echo "ERR_RO"
              exit 4
            fi
            TMP='/data/local/tmp/otg_buildprop.tmp'
            grep -v "^${'$'}(printf '%s' ${sq(cleanKey)} | sed 's/\./\\./g')=" "${'$'}TARGET" > "${'$'}TMP"
            printf '%s=%s\n' ${sq(cleanKey)} ${sq(cleanVal)} >> "${'$'}TMP"
            cp -f "${'$'}TMP" "${'$'}TARGET"
            rm -f "${'$'}TMP"
            chmod 644 "${'$'}TARGET"
            restorecon "${'$'}TARGET" 2>/dev/null || true
            mount -o ro,remount /system 2>/dev/null || mount -o ro,remount / 2>/dev/null || true
            sync
            echo "OK_DIRECT=${'$'}TARGET"
        """.trimIndent()
        val res = RootEngine.execPrivileged(context, useShizukuRoot, script, 25L)
        onLog("[Direct build.prop] $cleanKey=$cleanVal -> ${res.combined}")
        if (res.stdout.contains("ERR_NO_ROOT")) throw IllegalStateException("دسترسی روت فعال نیست.")
        if (res.stdout.contains("ERR_RO")) {
            throw IllegalStateException(
                "پارتیشن /system در این گوشی Read-Only / EROFS است (اندروید ۱۰ به بالا). برای تغییر ایمن و واقعی بدون آسیب به dm-verity از گزینه «ماژول Systemless» یا «resetprop زنده» استفاده کنید. (بکاپ ذخیره شد: $backupPath)"
            )
        }
        if (!res.isSuccess) throw IllegalStateException("ویرایش مستقیم build.prop ناموفق بود: ${res.combined}")
        return "تغییر مستقیم در build.prop ذخیره شد ✅ (بکاپ: $backupPath)"
    }

    fun exportPropsToUri(
        context: Context,
        uri: Uri,
        entries: List<BuildPropEntry>,
        sourceLabel: String
    ): Int {
        val text = buildString {
            append("# Exported by OTG FlashTool\n")
            append("# Source: $sourceLabel\n")
            append("# Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})\n\n")
            entries.forEach { entry ->
                append("${entry.key}=${entry.value}\n")
            }
        }
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: throw IllegalStateException("امکان ذخیره فایل build.prop در مسیر انتخابی وجود ندارد.")
        return entries.size
    }

    fun backupBuildPropToSdcard(
        context: Context,
        useShizukuRoot: Boolean,
        onLog: (String) -> Unit
    ): String {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val dir = "/sdcard/OTGFlashTool/Backups/build_prop_$ts"
        val script = """
            if [ "${'$'}(id -u)" != "0" ]; then echo 'ERR_NO_ROOT'; exit 2; fi
            mkdir -p ${sq(dir)}
            SAVED=''
            for f in /system/build.prop /system/system/build.prop /vendor/build.prop /product/build.prop /odm/build.prop; do
              if [ -f "${'$'}f" ]; then
                NAME=${'$'}(echo "${'$'}f" | sed 's|^/||; s|/|_|g')
                cp -f "${'$'}f" "${sq(dir)}/${'$'}NAME" && SAVED="${'$'}SAVED ${'$'}NAME"
              fi
            done
            getprop > "${sq(dir)}/getprop_dump.txt" 2>/dev/null || true
            sync
            echo "SAVED=${'$'}SAVED"
        """.trimIndent()
        val res = RootEngine.execPrivileged(context, useShizukuRoot, script, 20L)
        onLog("[build.prop Backup] ${res.combined}")
        if (res.stdout.contains("ERR_NO_ROOT")) throw IllegalStateException("دسترسی روت فعال نیست.")
        if (!res.isSuccess) throw IllegalStateException("بکاپ build.prop ناموفق بود: ${res.combined}")
        return "بکاپ build.prop ذخیره شد: $dir ✅"
    }
}
