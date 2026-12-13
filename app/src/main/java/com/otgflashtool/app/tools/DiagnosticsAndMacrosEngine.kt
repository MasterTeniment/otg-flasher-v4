package com.otgflashtool.app.tools

import android.content.Context
import com.otgflashtool.app.protocol.AdbProtocol
import com.otgflashtool.app.root.RootEngine
import com.otgflashtool.app.shizuku.ShizukuEngine
import org.json.JSONArray
import org.json.JSONObject

data class BootloopDiagnosisResult(
    val headlineFa: String,
    val headlineEn: String,
    val causes: List<String>,
    val evidenceSnippet: String
)

data class TerminalMacro(
    val id: String,
    val name: String,
    val command: String,
    val mode: TerminalTransportMode = TerminalTransportMode.HOST_SHELL
)

object DiagnosticsAndMacrosEngine {

    private const val PREFS_NAME = "otg_flashtool_prefs"
    private const val KEY_MACROS_JSON = "terminal_macros_json_v1"

    val DEFAULT_MACROS: List<TerminalMacro> = listOf(
        TerminalMacro("m_diag", "Battery & Storage", "dumpsys battery | head -n 18 && df -h /data /sdcard", TerminalTransportMode.TARGET_ADB_OTG),
        TerminalMacro("m_knox", "Knox & Bootloader", "getprop | grep -E 'warranty_bit|kg\\.state|verifiedboot|flash\\.locked'", TerminalTransportMode.TARGET_ADB_OTG),
        TerminalMacro("m_crash", "Crash / Fatal Log", "logcat -d -b crash -t 80 | tail -n 30", TerminalTransportMode.TARGET_ADB_OTG),
        TerminalMacro("m_parts", "List Partitions", "ls -l /dev/block/by-name 2>/dev/null || ls -l /dev/block/bootdevice/by-name", TerminalTransportMode.HOST_ROOT),
        TerminalMacro("m_usb", "USB OTG Devices", "dumpsys usb | head -n 30", TerminalTransportMode.SHIZUKU)
    )

    fun loadMacros(context: Context): List<TerminalMacro> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MACROS_JSON, null)
        if (raw.isNullOrBlank()) return DEFAULT_MACROS
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<TerminalMacro>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val modeName = obj.optString("mode", TerminalTransportMode.HOST_SHELL.name)
                val mode = TerminalTransportMode.values().firstOrNull { it.name == modeName }
                    ?: TerminalTransportMode.HOST_SHELL
                list.add(
                    TerminalMacro(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        command = obj.getString("command"),
                        mode = mode
                    )
                )
            }
            if (list.isEmpty()) DEFAULT_MACROS else list
        }.getOrDefault(DEFAULT_MACROS)
    }

    fun saveMacros(context: Context, macros: List<TerminalMacro>) {
        val arr = JSONArray()
        macros.forEach { m ->
            val obj = JSONObject()
            obj.put("id", m.id)
            obj.put("name", m.name)
            obj.put("command", m.command)
            obj.put("mode", m.mode.name)
            arr.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MACROS_JSON, arr.toString())
            .apply()
    }

    private fun runDiagShell(
        context: Context,
        onTargetOtg: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        script: String
    ): String {
        if (onTargetOtg) {
            val adb = activeAdb ?: throw IllegalStateException("گوشی دوم در حالت ADB متصل نیست.")
            return adb.shell(script, timeoutMs = 20000)
        }
        val shizuku = ShizukuEngine.readPassiveStatus(context)
        val res = when {
            rootGranted -> RootEngine.execSu(script, 20L)
            shizuku.isReady -> ShizukuEngine.execShell(context, script, 20L)
            else -> throw IllegalStateException("برای اجرای تشخیص روی این گوشی، Shizuku یا Root Opt-In لازم است.")
        }
        return res.combined
    }

    fun analyzeBootloop(
        context: Context,
        onTargetOtg: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): BootloopDiagnosisResult {
        val script = buildString {
            append("echo '=== CRASH BUFFER ==='; ")
            append("logcat -d -b crash -t 120 2>/dev/null | tail -n 50 || true; ")
            append("echo '=== ANDROID RUNTIME / ZYGOTE ==='; ")
            append("logcat -d -t 250 2>/dev/null | grep -E 'FATAL EXCEPTION|AndroidRuntime|Zygote|avc: denied|SystemServer|dm-verity' | tail -n 35 || true; ")
            append("echo '=== PSTORE / DMESG ==='; ")
            append("(cat /sys/fs/pstore/console-ramoops* 2>/dev/null || dmesg 2>/dev/null) | grep -iE 'panic|verity|avc:|ext4|f2fs|error|fail' | tail -n 25 || true")
        }
        val raw = runDiagShell(context, onTargetOtg, rootGranted, activeAdb, script)
        onLog("Bootloop Diagnostic Dump:\n${raw.take(2500)}")

        val causes = mutableListOf<String>()
        if (raw.contains("FATAL EXCEPTION", ignoreCase = true) || raw.contains("SystemServer", ignoreCase = true)) {
            causes.add("خطای جاوا/سرویس سیستم (FATAL EXCEPTION در SystemServer یا یک ماژول LSPosed/SystemUI)")
        }
        if (raw.contains("avc: denied", ignoreCase = true)) {
            causes.add("خطای مجوزهای SELinux (avc: denied) — اجرای Fix Contexts پیشنهاد می‌شود")
        }
        if (raw.contains("dm-verity", ignoreCase = true) || raw.contains("vbmeta", ignoreCase = true)) {
            causes.add("خطای تایید سلامت بوت (dm-verity / AVB) — پچ کردن vbmeta توصیه می‌شود")
        }
        if (raw.contains("panic", ignoreCase = true)) {
            causes.add("کرنل پنیک (Kernel Panic) — احتمال ناسازگاری کرنل یا درایور ماژول")
        }
        if (raw.contains("Zygote", ignoreCase = true)) {
            causes.add("توقف Zygote — یکی از ماژول‌های Zygisk / Magisk باعث کرش بوت است")
        }
        if (causes.isEmpty()) {
            causes.add("خطای بحرانی مشخصی در بافر فعلی دیده نشد؛ اگر ماژول Magisk جدید نصب کرده‌اید گزینه غیرفعال کردن ماژول‌ها را امتحان کنید.")
        }

        val evidence = raw.lines()
            .filter { it.isNotBlank() }
            .takeLast(30)
            .joinToString("\n")
            .ifBlank { "No crash/dmesg entries returned." }

        val headlineFa = if (causes.size == 1 && causes[0].contains("دیده نشد")) {
            "تحلیل انجام شد — خطای شدید کرش ثبت نشده"
        } else {
            "${causes.size} سرنخ احتمالی Bootloop پیدا شد ⚠️"
        }
        val headlineEn = "${causes.size} potential bootloop indicator(s) analyzed"
        return BootloopDiagnosisResult(headlineFa, headlineEn, causes, evidence)
    }

    fun runShopHardwareDiagnostics(
        context: Context,
        onTargetOtg: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): String {
        val script = buildString {
            append("echo '=== DEVICE & BUILD ==='; ")
            append("echo \"Model=\$(getprop ro.product.brand) \$(getprop ro.product.model) (\$(getprop ro.product.device))\"; ")
            append("echo \"Android=\$(getprop ro.build.version.release) (SDK \$(getprop ro.build.version.sdk)) | Patch=\$(getprop ro.build.version.security_patch)\"; ")
            append("echo \"Bootloader=\$(getprop ro.bootloader) | Slot=\$(getprop ro.boot.slot_suffix)\"; ")
            append("echo '=== SECURITY / KNOX / KG ==='; ")
            append("echo \"WarrantyBit=\$(getprop ro.boot.warranty_bit) | KG=\$(getprop ro.boot.kg.state)\"; ")
            append("echo \"FlashLocked=\$(getprop ro.boot.flash.locked) | VerifiedBoot=\$(getprop ro.boot.verifiedbootstate)\"; ")
            append("echo '=== BATTERY HEALTH ==='; ")
            append("dumpsys battery 2>/dev/null | grep -E 'level:|status:|health:|temperature:|voltage:|Charge counter|Cycle' | head -n 12; ")
            append("echo '=== STORAGE / UFS & EMMC ==='; ")
            append("df -h /data /sdcard 2>/dev/null; ")
            append("cat /sys/block/sda/device/model 2>/dev/null && echo ' (UFS)' || true; ")
            append("cat /sys/block/mmcblk0/device/life_time 2>/dev/null || true")
        }
        val out = runDiagShell(context, onTargetOtg, rootGranted, activeAdb, script).trim()
        onLog("Shop Diagnostics:\n$out")
        return out.ifBlank { "اطلاعاتی بازگردانده نشد." }
    }
}
