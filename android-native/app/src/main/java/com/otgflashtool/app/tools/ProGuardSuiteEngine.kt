package com.otgflashtool.app.tools

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.OpenableColumns
import com.otgflashtool.app.root.RootEngine
import com.otgflashtool.app.shizuku.ShizukuEngine
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class LocalAiPackInfo(
    val fileName: String,
    val sizeBytes: Long,
    val isValidGguf: Boolean,
    val ggufVersion: Int,
    val tensorCount: Long,
    val metadataCount: Long,
    val sha256Short: String,
    val importedAtMs: Long
)

data class OfflineCrashDiagnosis(
    val likelyCauseTitleFa: String,
    val likelyCauseTitleEn: String,
    val severity: String, // "INFO", "WARN", "CRITICAL"
    val explanationFa: String,
    val explanationEn: String,
    val suspectedModules: List<String>,
    val diffPreview: String,
    val safeActionHintFa: String,
    val safeActionHintEn: String
)

data class DeviceBootSafetyProfile(
    val brand: String,
    val model: String,
    val codename: String,
    val androidRelease: String,
    val sdkInt: Int,
    val isAbDevice: Boolean,
    val activeSlot: String,
    val dynamicPartitions: Boolean,
    val hasInitBoot: Boolean,
    val recommendedRootPartition: String, // "init_boot" or "boot"
    val samsungBootloader: String,
    val samsungBinaryBit: String,
    val xiaomiArbIndex: String,
    val securityPatch: String
)

data class PreFlashImageCheck(
    val fileName: String,
    val sizeBytes: Long,
    val sha256Full: String,
    val isAndroidBootMagic: Boolean,
    val bootHeaderVersion: Int,
    val detectedTarget: String,
    val warningsFa: List<String>,
    val warningsEn: List<String>,
    val safeToProceed: Boolean
)

data class PropChangeEntry(
    val key: String,
    val newValue: String,
    val oldValue: String = ""
)

data class BuiltModuleResult(
    val installZipPath: String,
    val undoZipPath: String,
    val moduleId: String,
    val diffPreview: String,
    val sizeBytes: Long
)

data class RestorePointRecord(
    val id: String,
    val path: String,
    val timestampLabel: String,
    val moduleCount: Int,
    val slot: String,
    val hasSettingsBackup: Boolean
)

data class InstalledModuleState(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val flaggedByCrashLog: Boolean = false
)

data class ProcessInfoRow(
    val pid: String,
    val cpuPct: String,
    val rssKb: String,
    val command: String
)

data class TaskManagerSnapshot(
    val ramTotalMb: Long,
    val ramAvailMb: Long,
    val ramUsedPct: Int,
    val storageTotalGb: Double,
    val storageFreeGb: Double,
    val batteryPct: Int,
    val batteryTempC: Float,
    val batteryVoltageMv: Int,
    val uptimeLabel: String,
    val loadAvg: String,
    val topProcesses: List<ProcessInfoRow>,
    val privilegedProcessView: Boolean
)

data class DeviceManagerSnapshot(
    val socHardware: String,
    val supportedAbis: String,
    val kernelVersion: String,
    val sensorCount: Int,
    val sensorSample: List<String>,
    val usbDevices: List<String>,
    val kernelModules: List<String>,
    val partitions: List<String>
)

data class PhantomProcessStatus(
    val maxPhantomProcesses: String,
    val monitorEnabled: String,
    val isFixActive: Boolean
)

/**
 * Pure Kotlin, F-Droid / FOSS safe engine providing:
 * 1) Optional local GGUF AI pack manager + safe offline crash/log advisor (diff-only, never writes /system)
 * 2) Pre-flash anti-brick safety checker (init_boot vs boot, Samsung binary/bit, Xiaomi ARB, SHA-256)
 * 3) Systemless Magisk / KernelSU / APatch module + Undo ZIP builder
 * 4) Windows-style System Restore snapshots, Safe Mode (disable all modules), Bootloop Rescue Wizard
 * 5) On-demand Task Manager & Hardware Device Manager (zero background polling)
 * 6) Modern Android (12-16) fixes: Phantom Process Killer toggle, A/B slot switcher, critical partition backup
 */
object ProGuardSuiteEngine {

    private const val AI_PACKS_DIR = "optional_ai_packs"
    private const val MODULES_OUT_DIR = "OTGFlashTool_Modules"
    private const val RESTORE_DIR = "OTGFlashTool_Restore"

    private val SAFE_PROP_KEY_REGEX = Regex("^[A-Za-z0-9._-]{2,80}$")
    private val SAFE_MODULE_ID_REGEX = Regex("^[a-z0-9_-]{3,40}$")

    // -------------------------------------------------------------------------
    // Shared Privileged Shell Runner (never called unless user taps a button)
    // -------------------------------------------------------------------------
    fun runPrivileged(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean,
        script: String,
        timeoutSec: Long = 30L
    ): Pair<Boolean, String> {
        return try {
            when {
                useRoot -> {
                    val res = RootEngine.execSu(script, timeoutSec)
                    res.isSuccess to res.combined
                }
                useShizuku -> {
                    val res = ShizukuEngine.execShell(context, script, timeoutSec)
                    res.isSuccess to res.combined
                }
                else -> false to "No Root or Shizuku session active."
            }
        } catch (t: Throwable) {
            false to (t.message ?: t::class.java.simpleName)
        }
    }

    private fun readSystemPropFallback(key: String): String {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val m = clazz.getMethod("get", String::class.java, String::class.java)
            (m.invoke(null, key, "") as? String).orEmpty().trim()
        }.getOrDefault("")
    }

    private fun sha256OfStream(input: BufferedInputStream): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(64 * 1024)
        var read = input.read(buf)
        while (read >= 0) {
            if (read > 0) md.update(buf, 0, read)
            read = input.read(buf)
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun queryDisplayNameAndSize(resolver: ContentResolver, uri: Uri): Pair<String, Long> {
        var name = "selected_file"
        var size = 0L
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nIdx >= 0) name = c.getString(nIdx) ?: name
                    if (sIdx >= 0) size = c.getLong(sIdx)
                }
            }
        }
        return name to size
    }

    private fun readLittleEndianInt(bytes: ByteArray, offset: Int): Int {
        if (offset + 4 > bytes.size) return 0
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun readLittleEndianLong(bytes: ByteArray, offset: Int): Long {
        if (offset + 8 > bytes.size) return 0L
        var v = 0L
        for (i in 0..7) {
            v = v or ((bytes[offset + i].toLong() and 0xFFL) shl (8 * i))
        }
        return v
    }

    private fun escapeShellSingleQuote(raw: String): String =
        "'" + raw.replace("'", "'\"'\"'") + "'"

    // -------------------------------------------------------------------------
    // 1. Optional Local Offline AI Pack Manager (.gguf) & Safe Crash Advisor
    // -------------------------------------------------------------------------
    private fun aiPackDir(context: Context): File =
        File(context.filesDir, AI_PACKS_DIR).apply { mkdirs() }

    fun importOptionalGgufPack(context: Context, uri: Uri): Result<LocalAiPackInfo> = runCatching {
        val resolver = context.contentResolver
        val (rawName, _) = queryDisplayNameAndSize(resolver, uri)
        val safeName = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "model.gguf" }
        val dst = File(aiPackDir(context), safeName)

        val md = MessageDigest.getInstance("SHA-256")
        val header = ByteArray(24)
        var headerRead = 0
        var total = 0L

        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dst).use { out ->
                val buf = ByteArray(64 * 1024)
                var n = input.read(buf)
                while (n >= 0) {
                    if (n > 0) {
                        if (headerRead < header.size) {
                            val copyLen = minOf(n, header.size - headerRead)
                            System.arraycopy(buf, 0, header, headerRead, copyLen)
                            headerRead += copyLen
                        }
                        md.update(buf, 0, n)
                        out.write(buf, 0, n)
                        total += n
                    }
                    n = input.read(buf)
                }
            }
        } ?: error("Cannot open selected file.")

        val magicOk = headerRead >= 4 &&
            header[0] == 'G'.code.toByte() &&
            header[1] == 'G'.code.toByte() &&
            header[2] == 'U'.code.toByte() &&
            header[3] == 'F'.code.toByte()

        if (!magicOk) {
            dst.delete()
            error("Invalid GGUF header — only real local .gguf model packs are accepted.")
        }

        LocalAiPackInfo(
            fileName = safeName,
            sizeBytes = total,
            isValidGguf = true,
            ggufVersion = readLittleEndianInt(header, 4),
            tensorCount = readLittleEndianLong(header, 8),
            metadataCount = readLittleEndianLong(header, 16),
            sha256Short = md.digest().take(6).joinToString("") { "%02x".format(it) },
            importedAtMs = System.currentTimeMillis()
        )
    }

    fun listImportedAiPacks(context: Context): List<LocalAiPackInfo> {
        val dir = aiPackDir(context)
        val files = dir.listFiles()?.filter { it.isFile } ?: return emptyList()
        return files.sortedByDescending { it.lastModified() }.map { f ->
            val header = ByteArray(24)
            var hLen = 0
            runCatching {
                f.inputStream().use { hLen = it.read(header) }
            }
            val valid = hLen >= 4 &&
                header[0] == 'G'.code.toByte() &&
                header[1] == 'G'.code.toByte() &&
                header[2] == 'U'.code.toByte() &&
                header[3] == 'F'.code.toByte()
            LocalAiPackInfo(
                fileName = f.name,
                sizeBytes = f.length(),
                isValidGguf = valid,
                ggufVersion = if (valid) readLittleEndianInt(header, 4) else 0,
                tensorCount = if (valid) readLittleEndianLong(header, 8) else 0L,
                metadataCount = if (valid) readLittleEndianLong(header, 16) else 0L,
                sha256Short = "local",
                importedAtMs = f.lastModified()
            )
        }
    }

    fun removeAiPack(context: Context, fileName: String): Boolean {
        val safe = File(fileName).name
        val target = File(aiPackDir(context), safe)
        return target.exists() && target.delete()
    }

    fun readSystemCrashLogs(context: Context, useRoot: Boolean, useShizuku: Boolean): String {
        if (!useRoot && !useShizuku) {
            return "Root or Shizuku is required to inspect pstore/dmesg/crash logcat.\nYou can also paste any crash log manually below."
        }
        val script = """
            echo "=== PSTORE ==="
            if [ -d /sys/fs/pstore ]; then
              ls -la /sys/fs/pstore 2>/dev/null | head -n 10
              for f in /sys/fs/pstore/console-ramoops* /sys/fs/pstore/dmesg-ramoops*; do
                if [ -f "${'$'}f" ]; then tail -n 60 "${'$'}f" 2>/dev/null; fi
              done
            else
              echo "(no pstore mounted)"
            fi
            echo "=== DMESG (tail) ==="
            dmesg 2>/dev/null | tail -n 80
            echo "=== LOGCAT CRASH ==="
            logcat -d -b crash -t 60 2>/dev/null
        """.trimIndent()
        val (_, out) = runPrivileged(context, useRoot, useShizuku, script, timeoutSec = 25L)
        return out.ifBlank { "(empty log output)" }
    }

    /**
     * Offline safe advisor: inspects crash/bootloop logs and produces a diff-only
     * recommendation + suspected Magisk/KernelSU module IDs. Never modifies /system.
     */
    fun analyzeCrashLogOffline(rawLog: String, knownModules: List<String> = emptyList()): OfflineCrashDiagnosis {
        val text = rawLog.lowercase(Locale.US)
        val suspected = knownModules.filter { id ->
            id.length >= 3 && text.contains(id.lowercase(Locale.US))
        }
        val extractedModMatches = Regex("/data/adb/modules/([a-zA-Z0-9._-]+)")
            .findAll(rawLog)
            .map { it.groupValues[1] }
            .distinct()
            .toList()
        val allSuspected = (suspected + extractedModMatches).distinct().take(6)

        return when {
            text.isBlank() -> OfflineCrashDiagnosis(
                likelyCauseTitleFa = "لاگی برای بررسی وارد نشده است",
                likelyCauseTitleEn = "No log provided",
                severity = "INFO",
                explanationFa = "روی «خواندن لاگ سیستم» بزنید یا متن کرش/pstore را پیست کنید تا علت احتمالی همراه با پیشنهاد Diff-only نمایش داده شود.",
                explanationEn = "Tap Read System Logs or paste crash/pstore output for an offline diff-only diagnosis.",
                suspectedModules = emptyList(),
                diffPreview = "# No system change proposed.",
                safeActionHintFa = "هیچ تغییری روی سیستم اعمال نمی‌شود.",
                safeActionHintEn = "No system modification is performed."
            )
            allSuspected.isNotEmpty() || text.contains("zygisk") || text.contains("magisk") && (text.contains("segfault") || text.contains("fatal")) -> OfflineCrashDiagnosis(
                likelyCauseTitleFa = "احتمال تداخل یا کرش ماژول روت / Zygisk",
                likelyCauseTitleEn = "Likely Root / Zygisk Module Conflict",
                severity = "CRITICAL",
                explanationFa = "رد پای ماژول در لاگ کرش دیده شد: ${allSuspected.joinToString(", ").ifBlank { "Zygisk / Magisk module" }}. این حالت یکی از رایج‌ترین دلایل بوت‌لوپ است.",
                explanationEn = "Crash log references module(s): ${allSuspected.joinToString(", ").ifBlank { "Zygisk / Magisk module" }}. This is a leading cause of bootloops.",
                suspectedModules = allSuspected,
                diffPreview = allSuspected.ifEmpty { listOf("<module_id>") }.joinToString("\n") {
                    "--- /data/adb/modules/$it/disable (absent)\n+++ /data/adb/modules/$it/disable (present)\n+ # Safe reversible disable flag — zero data loss"
                },
                safeActionHintFa = "از بخش «بازیابی و بوت‌لوپ» فقط ماژول مشکوک را غیرفعال کنید یا Safe Mode را بزنید.",
                safeActionHintEn = "Disable only the suspected module or trigger Safe Mode in the Restore & Rescue tab."
            )
            text.contains("dm-verity") || text.contains("vbmeta") || text.contains("avb") || text.contains("verification failed") -> OfflineCrashDiagnosis(
                likelyCauseTitleFa = "خطای تأیید امضای پارتیشن (dm-verity / AVB / vbmeta)",
                likelyCauseTitleEn = "Verified Boot Failure (dm-verity / AVB / vbmeta)",
                severity = "CRITICAL",
                explanationFa = "بوت‌لودر خطای AVB یا vbmeta برگردانده است؛ معمولاً بعد از فلش ایمیج پچ‌شده یا تغییر مستقیم /system بدون غیرفعال‌کردن verity رخ می‌دهد.",
                explanationEn = "Bootloader rejected partition verification — typically caused by modifying /system directly or missing vbmeta flags.",
                suspectedModules = allSuspected,
                diffPreview = "# Suggested safe command (review before executing):\n- fastboot flash vbmeta vbmeta.img\n+ fastboot --disable-verity --disable-verification flash vbmeta vbmeta.img",
                safeActionHintFa = "قبل از فلش دوباره، از ایمیج‌های سالم بکاپ بگیرید و از سازنده ماژول سیستم‌لس استفاده کنید.",
                safeActionHintEn = "Never modify /system directly; use systemless modules and verify vbmeta options before flashing."
            )
            text.contains("avc: denied") || text.contains("selinux") -> OfflineCrashDiagnosis(
                likelyCauseTitleFa = "رد دسترسی امنیتی SELinux (avc: denied)",
                likelyCauseTitleEn = "SELinux Policy Denial (avc: denied)",
                severity = "WARN",
                explanationFa = "یک سرویس یا ماژول با خطای دسترسی SELinux متوقف شده است. نیازی به خاموش‌کردن دائم SELinux نیست؛ بهتر است کانتکست یا ماژول مربوطه اصلاح شود.",
                explanationEn = "A service or module hit an SELinux denial. Prefer restoring file contexts or disabling the offending module over disabling SELinux globally.",
                suspectedModules = allSuspected,
                diffPreview = "# Suggested safe diagnostic:\n+ restorecon -R /data/adb/modules\n# Keep SELinux enforcing for security",
                safeActionHintFa = "اگر بعد از نصب ماژول جدید رخ داده، همان ماژول را در تب نجات غیرفعال کنید.",
                safeActionHintEn = "If triggered after installing a module, disable that module in the Rescue tab."
            )
            text.contains("init_boot") || text.contains("ramdisk") || text.contains("kernel panic") -> OfflineCrashDiagnosis(
                likelyCauseTitleFa = "کرنل پنیک یا عدم تطابق boot / init_boot",
                likelyCauseTitleEn = "Kernel Panic or boot / init_boot Mismatch",
                severity = "CRITICAL",
                explanationFa = "خطای سطح کرنل یا ramdisk شناسایی شد. روی اندروید ۱۳ به بعد، پچ‌کردن boot.img به‌جای init_boot.img یا کرنل ناسازگار باعث این خطا می‌شود.",
                explanationEn = "Kernel panic or ramdisk error detected. On Android 13+, patching boot.img instead of init_boot.img or flashing a mismatched kernel causes this.",
                suspectedModules = allSuspected,
                diffPreview = "# Suggested recovery check:\n- flashing patched boot.img on Android 13+ init_boot device\n+ verify ro.boot.slot_suffix and restore stock boot / init_boot matching exact firmware build",
                safeActionHintFa = "با ابزار «ضد-بریک» در همین بخش بررسی کنید گوشی شما init_boot دارد یا boot.",
                safeActionHintEn = "Use the Pre-Flash Safety Check tab to verify whether your device uses init_boot or boot."
            )
            text.contains("build.prop") || text.contains("resetprop") || text.contains("ro.") -> OfflineCrashDiagnosis(
                likelyCauseTitleFa = "تغییر مشکوک در build.prop / پراپرتی سیستم",
                likelyCauseTitleEn = "Suspicious build.prop / Property Modification",
                severity = "WARN",
                explanationFa = "ارجاع به build.prop یا resetprop در لاگ دیده شد. مقدار اشتباه در پراپرتی‌های بوت می‌تواند باعث کرش SystemUI یا بوت‌لوپ شود.",
                explanationEn = "Log references build.prop or resetprop. Invalid system property values can crash SystemUI or trigger bootloops.",
                suspectedModules = allSuspected,
                diffPreview = "# Recommended reversible rollback:\n- Direct /system/build.prop edits\n+ Flash generated UNDO systemless ZIP module",
                safeActionHintFa = "تغییرات جدید را فقط به‌صورت ماژول سیستم‌لس همراه با فایل Undo بسازید.",
                safeActionHintEn = "Always apply property tweaks as a systemless module with its companion Undo ZIP."
            )
            else -> OfflineCrashDiagnosis(
                likelyCauseTitleFa = "خطای بحرانی واضحی یافت نشد",
                likelyCauseTitleEn = "No Critical Bootloop Signature Matched",
                severity = "INFO",
                explanationFa = "لاگ بررسی شد ولی الگوی قطعی بوت‌لوپ/کرنل پنیک/AVB پیدا نشد. در صورت وارد کردن فایل مدل محلی .gguf می‌توانید از آن در موتور سازگار با llama.cpp برای تحلیل عمیق‌تر استفاده کنید.",
                explanationEn = "No known critical bootloop signature was found. Keep optional local GGUF packs ready for deeper offline analysis with a compatible llama.cpp runtime.",
                suspectedModules = allSuspected,
                diffPreview = "# No changes proposed (read-only analysis).",
                safeActionHintFa = "برای امنیت کامل، قبل از هر تغییر جدید یک Restore Point بسازید.",
                safeActionHintEn = "Create a Restore Point before making further system changes."
            )
        }
    }

    // -------------------------------------------------------------------------
    // 2. Pre-Flash Anti-Brick Safety Check
    // -------------------------------------------------------------------------
    fun detectDeviceBootProfile(context: Context, useRoot: Boolean, useShizuku: Boolean): DeviceBootSafetyProfile {
        val abProp = readSystemPropFallback("ro.build.ab_update").equals("true", true)
        val activeSlot = readSystemPropFallback("ro.boot.slot_suffix").ifBlank { "A-only" }
        val dynParts = readSystemPropFallback("ro.boot.dynamic_partitions").equals("true", true)
        val bootloader = readSystemPropFallback("ro.bootloader").ifBlank { readSystemPropFallback("ro.boot.bootloader") }
        val xiaomiArb = readSystemPropFallback("ro.boot.arb_ver")
            .ifBlank { readSystemPropFallback("ro.boot.anti_rollback_index") }
            .ifBlank { "unknown" }

        var hasInitBoot = Build.VERSION.SDK_INT >= 33 && File("/dev/block/by-name/init_boot${if (activeSlot.startsWith("_")) activeSlot else ""}").exists()
        if (!hasInitBoot && (useRoot || useShizuku)) {
            val (ok, out) = runPrivileged(
                context, useRoot, useShizuku,
                "ls /dev/block/by-name/init_boot* 2>/dev/null | head -n 1",
                timeoutSec = 10L
            )
            if (ok && out.contains("init_boot")) hasInitBoot = true
        }

        val bitFromBootloader = parseSamsungBinaryBit(Build.MANUFACTURER, bootloader)
        val recommended = if (hasInitBoot) "init_boot" else "boot"

        return DeviceBootSafetyProfile(
            brand = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            codename = Build.DEVICE.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            isAbDevice = abProp || activeSlot.startsWith("_"),
            activeSlot = activeSlot,
            dynamicPartitions = dynParts,
            hasInitBoot = hasInitBoot,
            recommendedRootPartition = recommended,
            samsungBootloader = bootloader.ifBlank { "n/a" },
            samsungBinaryBit = bitFromBootloader,
            xiaomiArbIndex = xiaomiArb,
            securityPatch = if (Build.VERSION.SDK_INT >= 23) Build.VERSION.SECURITY_PATCH else "unknown"
        )
    }

    /**
     * Samsung bootloader version format typically carries the Binary/Bit digit at index len-4
     * (e.g., S918BXXS6CXJ1 -> '6', or G998BXXU9 -> '9').
     */
    private fun parseSamsungBinaryBit(manufacturer: String, bootloader: String): String {
        if (!manufacturer.equals("samsung", ignoreCase = true)) return "n/a"
        val clean = bootloader.trim().uppercase(Locale.US)
        if (clean.length < 6) return "unknown"
        val m = Regex("[US]([0-9A-Z])[A-Z0-9]{3}$").find(clean)
        return m?.groupValues?.getOrNull(1) ?: "check manually"
    }

    fun inspectImageBeforeFlash(
        resolver: ContentResolver,
        uri: Uri,
        profile: DeviceBootSafetyProfile
    ): Result<PreFlashImageCheck> = runCatching {
        val (name, sizeHint) = queryDisplayNameAndSize(resolver, uri)
        val md = MessageDigest.getInstance("SHA-256")
        val header = ByteArray(64)
        var hLen = 0
        var total = 0L

        resolver.openInputStream(uri)?.use { raw ->
            val buf = ByteArray(64 * 1024)
            var n = raw.read(buf)
            while (n >= 0) {
                if (n > 0) {
                    if (hLen < header.size) {
                        val copyLen = minOf(n, header.size - hLen)
                        System.arraycopy(buf, 0, header, hLen, copyLen)
                        hLen += copyLen
                    }
                    md.update(buf, 0, n)
                    total += n
                }
                n = raw.read(buf)
            }
        } ?: error("Unable to open image stream.")

        val sha = md.digest().joinToString("") { "%02x".format(it) }
        val isBootMagic = hLen >= 8 && String(header, 0, 8, Charsets.US_ASCII) == "ANDROID!"
        val headerVer = if (isBootMagic && hLen >= 44) readLittleEndianInt(header, 40) else -1
        val lower = name.lowercase(Locale.US)

        val detectedTarget = when {
            lower.contains("init_boot") -> "init_boot"
            lower.contains("vendor_boot") -> "vendor_boot"
            lower.contains("vbmeta") -> "vbmeta"
            lower.contains("recovery") || lower.contains("twrp") || lower.contains("orangefox") -> "recovery"
            lower.contains("boot") -> "boot"
            lower.endsWith(".tar") || lower.endsWith(".md5") -> "odin_tar"
            lower.endsWith(".zip") -> "flashable_zip"
            else -> "unknown"
        }

        val warnFa = mutableListOf<String>()
        val warnEn = mutableListOf<String>()

        if (detectedTarget == "boot" && profile.hasInitBoot) {
            warnFa += "خطر مهم: دستگاه شما پارتیشن init_boot دارد (اندروید ۱۳+). برای روت با Magisk/APatch باید init_boot.img را پچ کنید، نه boot.img!"
            warnEn += "Critical mismatch: Your device has init_boot (Android 13+). Patch init_boot.img for root instead of boot.img!"
        }
        if (detectedTarget == "init_boot" && !profile.hasInitBoot && profile.sdkInt < 33) {
            warnFa += "خطر: روی این نسخه اندروید پارتیشن init_boot وجود ندارد؛ احتمالاً به boot.img نیاز دارید."
            warnEn += "Mismatch: init_boot is normally absent on Android < 13; you likely need boot.img."
        }
        if (profile.brand.equals("samsung", ignoreCase = true) && profile.samsungBinaryBit != "n/a") {
            warnFa += "سامسونگ (باینری/بیت فعلی: ${profile.samsungBinaryBit}): هرگز رام یا بوت‌لودر با بیت کمتر فلش نکنید؛ باعث بریک و قفل سخت‌افزاری می‌شود."
            warnEn += "Samsung (current Binary/Bit: ${profile.samsungBinaryBit}): Never downgrade to a lower bootloader binary/bit."
        }
        if (profile.brand.contains("xiaomi", true) || profile.brand.contains("redmi", true) || profile.brand.contains("poco", true)) {
            warnFa += "شیائومی/پوکو (ARB: ${profile.xiaomiArbIndex}): قبل از فلش فست‌بوت، از دانگرید Anti-Rollback مطمئن شوید تا گوشی هاردبریک نشود."
            warnEn += "Xiaomi/Redmi/POCO (ARB: ${profile.xiaomiArbIndex}): Verify you are not downgrading past your Anti-Rollback index."
        }
        if (detectedTarget in listOf("boot", "init_boot", "recovery") && !isBootMagic) {
            warnFa += "هشدار: هدر ANDROID! داخل این فایل دیده نشد — مطمئن شوید فایل خراب، فشرده (lz4/gz) یا اشتباه نیست."
            warnEn += "Warning: Missing ANDROID! boot image magic — verify the file is not compressed (lz4/gz) or corrupted."
        }
        if (total == 0L && sizeHint == 0L) {
            warnFa += "فایل خالی است!"
            warnEn += "File is empty!"
        }

        val critical = warnEn.any { it.startsWith("Critical") || it.startsWith("Mismatch") || it.startsWith("File is empty") }
        PreFlashImageCheck(
            fileName = name,
            sizeBytes = maxOf(total, sizeHint),
            sha256Full = sha,
            isAndroidBootMagic = isBootMagic,
            bootHeaderVersion = headerVer,
            detectedTarget = detectedTarget,
            warningsFa = warnFa,
            warningsEn = warnEn,
            safeToProceed = !critical
        )
    }

    // -------------------------------------------------------------------------
    // 3. Systemless Mod Builder (Magisk / KernelSU / APatch ZIP + Undo ZIP)
    // -------------------------------------------------------------------------
    fun buildUnifiedDiff(changes: List<PropChangeEntry>): String {
        if (changes.isEmpty()) return "# No property changes configured."
        val sb = StringBuilder()
        sb.append("--- /system/build.prop (untouched)\n")
        sb.append("+++ /data/adb/modules/<id>/system.prop (systemless)\n")
        changes.forEach { c ->
            if (c.oldValue.isNotBlank()) sb.append("- ${c.key}=${c.oldValue}\n")
            else sb.append("- ${c.key}=<unset>\n")
            sb.append("+ ${c.key}=${c.newValue}\n")
        }
        return sb.toString().trimEnd()
    }

    fun buildSystemlessModuleZipPair(
        context: Context,
        rawModuleId: String,
        moduleName: String,
        description: String,
        changes: List<PropChangeEntry>
    ): Result<BuiltModuleResult> = runCatching {
        val cleanId = rawModuleId.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_-]"), "_")
        require(SAFE_MODULE_ID_REGEX.matches(cleanId)) {
            "Module ID must be 3-40 lowercase chars (a-z, 0-9, _, -)."
        }
        val validChanges = changes.filter {
            SAFE_PROP_KEY_REGEX.matches(it.key.trim()) &&
                !it.newValue.contains('\n') &&
                !it.newValue.contains('\r')
        }
        require(validChanges.isNotEmpty()) {
            "Add at least one valid key=value property."
        }

        val outDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
            MODULES_OUT_DIR
        ).apply { mkdirs() }

        val installZip = File(outDir, "${cleanId}_systemless.zip")
        val undoZip = File(outDir, "${cleanId}_UNDO.zip")

        val moduleProp = buildString {
            appendLine("id=$cleanId")
            appendLine("name=${moduleName.ifBlank { cleanId }.replace("\n", " ")}")
            appendLine("version=v1.0")
            appendLine("versionCode=1")
            appendLine("author=OTGFlashTool")
            appendLine("description=${description.ifBlank { "Systemless props module (reversible)" }.replace("\n", " ")}")
        }
        val systemProp = validChanges.joinToString("\n") { "${it.key.trim()}=${it.newValue.trim()}" } + "\n"
        val updateBinary = """
            #!/sbin/sh
            OUTFD=${'$'}2
            ZIPFILE=${'$'}3
            MODPATH="/data/adb/modules/$cleanId"
            ui_print() { echo "ui_print ${'$'}1" >&${'$'}OUTFD; echo "ui_print" >&${'$'}OUTFD; }
            ui_print "Installing systemless module $cleanId..."
            mkdir -p "${'$'}MODPATH"
            unzip -o "${'$'}ZIPFILE" module.prop system.prop uninstall.sh -d "${'$'}MODPATH" >/dev/null 2>&1
            chmod 644 "${'$'}MODPATH/module.prop" "${'$'}MODPATH/system.prop" 2>/dev/null
            chmod 755 "${'$'}MODPATH/uninstall.sh" 2>/dev/null
            ui_print "Done! Reboot to apply. Flash ${cleanId}_UNDO.zip to revert."
        """.trimIndent() + "\n"
        val undoUpdateBinary = """
            #!/sbin/sh
            OUTFD=${'$'}2
            ui_print() { echo "ui_print ${'$'}1" >&${'$'}OUTFD; echo "ui_print" >&${'$'}OUTFD; }
            ui_print "Removing systemless module $cleanId..."
            rm -rf "/data/adb/modules/$cleanId"
            ui_print "Removed! Reboot to fully restore original state."
        """.trimIndent() + "\n"
        val uninstallSh = "#!/system/bin/sh\nrm -rf /data/adb/modules/$cleanId\n"

        writeZipEntries(
            installZip,
            mapOf(
                "module.prop" to moduleProp,
                "system.prop" to systemProp,
                "uninstall.sh" to uninstallSh,
                "META-INF/com/google/android/update-binary" to updateBinary,
                "META-INF/com/google/android/updater-script" to "#MAGISK\n"
            )
        )
        writeZipEntries(
            undoZip,
            mapOf(
                "META-INF/com/google/android/update-binary" to undoUpdateBinary,
                "META-INF/com/google/android/updater-script" to "#MAGISK\n"
            )
        )

        BuiltModuleResult(
            installZipPath = installZip.absolutePath,
            undoZipPath = undoZip.absolutePath,
            moduleId = cleanId,
            diffPreview = buildUnifiedDiff(validChanges),
            sizeBytes = installZip.length()
        )
    }

    private fun writeZipEntries(dest: File, entries: Map<String, String>) {
        ZipOutputStream(FileOutputStream(dest)).use { zos ->
            entries.forEach { (name, content) ->
                val e = ZipEntry(name)
                zos.putNextEntry(e)
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
    }

    // -------------------------------------------------------------------------
    // 4. Windows-Style System Restore, Safe Mode & Bootloop Rescue Wizard
    // -------------------------------------------------------------------------
    fun createRestorePoint(context: Context, useRoot: Boolean, useShizuku: Boolean): Pair<Boolean, String> {
        if (!useRoot && !useShizuku) return false to "Root or Shizuku is required to capture a restore snapshot."
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val baseDir = "/data/local/tmp/$RESTORE_DIR/$stamp"
        val script = """
            mkdir -p "$baseDir" || exit 1
            getprop ro.boot.slot_suffix > "$baseDir/slot.txt" 2>/dev/null
            getprop > "$baseDir/props.txt" 2>/dev/null
            settings list global > "$baseDir/settings_global.txt" 2>/dev/null
            settings list system > "$baseDir/settings_system.txt" 2>/dev/null
            settings list secure > "$baseDir/settings_secure.txt" 2>/dev/null
            if [ -d /data/adb/modules ]; then
              for d in /data/adb/modules/*; do
                [ -d "${'$'}d" ] || continue
                id=${'$'}(basename "${'$'}d")
                if [ -f "${'$'}d/disable" ]; then
                  echo "${'$'}id=disabled" >> "$baseDir/modules.txt"
                else
                  echo "${'$'}id=enabled" >> "$baseDir/modules.txt"
                fi
              done
            fi
            echo "SNAPSHOT_OK=$baseDir"
        """.trimIndent()
        return runPrivileged(context, useRoot, useShizuku, script, timeoutSec = 25L)
    }

    fun listRestorePoints(context: Context, useRoot: Boolean, useShizuku: Boolean): List<RestorePointRecord> {
        if (!useRoot && !useShizuku) return emptyList()
        val script = """
            BASE="/data/local/tmp/$RESTORE_DIR"
            [ -d "${'$'}BASE" ] || exit 0
            for d in "${'$'}BASE"/*; do
              [ -d "${'$'}d" ] || continue
              id=${'$'}(basename "${'$'}d")
              slot=${'$'}(cat "${'$'}d/slot.txt" 2>/dev/null | tr -d '\r\n')
              mc=${'$'}(wc -l < "${'$'}d/modules.txt" 2>/dev/null | tr -d ' ')
              sb=0
              [ -f "${'$'}d/settings_global.txt" ] && sb=1
              echo "${'$'}id|${'$'}d|${'$'}slot|${'$'}mc|${'$'}sb"
            done
        """.trimIndent()
        val (_, out) = runPrivileged(context, useRoot, useShizuku, script, timeoutSec = 15L)
        return out.lines()
            .map { it.trim() }
            .filter { it.contains("|") }
            .mapNotNull { line ->
                val p = line.split("|")
                if (p.size < 5) null
                else RestorePointRecord(
                    id = p[0],
                    path = p[1],
                    timestampLabel = p[0].replace("_", " "),
                    slot = p[2].ifBlank { "A-only" },
                    moduleCount = p[3].toIntOrNull() ?: 0,
                    hasSettingsBackup = p[4] == "1"
                )
            }
            .sortedByDescending { it.id }
    }

    fun restoreModuleStatesFromSnapshot(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean,
        snapshotPath: String
    ): Pair<Boolean, String> {
        if (!snapshotPath.startsWith("/data/local/tmp/$RESTORE_DIR/")) {
            return false to "Invalid snapshot path."
        }
        val safePath = escapeShellSingleQuote("$snapshotPath/modules.txt")
        val script = """
            MF=$safePath
            [ -f "${'$'}MF" ] || { echo "No module list in snapshot."; exit 1; }
            while IFS='=' read -r mid state; do
              [ -n "${'$'}mid" ] || continue
              [ -d "/data/adb/modules/${'$'}mid" ] || continue
              if [ "${'$'}state" = "disabled" ]; then
                touch "/data/adb/modules/${'$'}mid/disable"
              else
                rm -f "/data/adb/modules/${'$'}mid/disable"
              fi
            done < "${'$'}MF"
            echo "RESTORED_MODULE_STATES"
        """.trimIndent()
        return runPrivileged(context, useRoot, useShizuku, script, timeoutSec = 20L)
    }

    fun listInstalledModules(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean,
        suspectedIds: Set<String> = emptySet()
    ): List<InstalledModuleState> {
        if (!useRoot && !useShizuku) return emptyList()
        val script = """
            [ -d /data/adb/modules ] || exit 0
            for d in /data/adb/modules/*; do
              [ -d "${'$'}d" ] || continue
              id=${'$'}(basename "${'$'}d")
              name=${'$'}(grep '^name=' "${'$'}d/module.prop" 2>/dev/null | head -n 1 | cut -d= -f2-)
              dis=0
              [ -f "${'$'}d/disable" ] && dis=1
              echo "${'$'}id|${'$'}name|${'$'}dis"
            done
        """.trimIndent()
        val (_, out) = runPrivileged(context, useRoot, useShizuku, script, timeoutSec = 15L)
        return out.lines().mapNotNull { line ->
            val p = line.trim().split("|")
            if (p.size < 3 || p[0].isBlank()) null
            else InstalledModuleState(
                id = p[0],
                name = p[1].ifBlank { p[0] },
                enabled = p[2] != "1",
                flaggedByCrashLog = p[0] in suspectedIds
            )
        }.sortedByDescending { it.flaggedByCrashLog }
    }

    fun setModuleEnabled(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean,
        moduleId: String,
        enabled: Boolean
    ): Pair<Boolean, String> {
        val safe = moduleId.trim()
        if (!Regex("^[A-Za-z0-9._-]{1,80}$").matches(safe)) return false to "Invalid module id."
        val target = "/data/adb/modules/$safe/disable"
        val cmd = if (enabled) "rm -f '$target' && echo ENABLED" else "touch '$target' && echo DISABLED"
        return runPrivileged(context, useRoot, useShizuku, cmd, timeoutSec = 10L)
    }

    fun triggerSafeModeDisableAllModules(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): Pair<Boolean, String> {
        val script = """
            [ -d /data/adb/modules ] || { echo "No /data/adb/modules directory."; exit 1; }
            CNT=0
            for d in /data/adb/modules/*; do
              [ -d "${'$'}d" ] || continue
              touch "${'$'}d/disable" && CNT=${'$'}((CNT+1))
            done
            echo "SAFE_MODE_DISABLED=${'$'}CNT"
        """.trimIndent()
        return runPrivileged(context, useRoot, useShizuku, script, timeoutSec = 15L)
    }

    // -------------------------------------------------------------------------
    // 5. On-Demand Task Manager & Hardware Device Manager (Zero Polling!)
    // -------------------------------------------------------------------------
    fun readTaskManagerSnapshot(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): TaskManagerSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val totalMb = mi.totalMem / (1024L * 1024L)
        val availMb = mi.availMem / (1024L * 1024L)
        val usedPct = if (totalMb > 0L) (((totalMb - availMb) * 100L) / totalMb).toInt().coerceIn(0, 100) else 0

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalGb = stat.totalBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        val freeGb = stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)

        val bat = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = bat?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = bat?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batPct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val tempC = (bat?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val voltMv = bat?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

        val uptimeSec = android.os.SystemClock.elapsedRealtime() / 1000L
        val h = uptimeSec / 3600L
        val m = (uptimeSec % 3600L) / 60L
        val uptimeLabel = "${h}h ${m}m"

        val loadAvg = runCatching {
            File("/proc/loadavg").readText().trim().split(" ").take(3).joinToString(" ")
        }.getOrDefault("n/a")

        val procs = mutableListOf<ProcessInfoRow>()
        val hasPriv = useRoot || useShizuku
        if (hasPriv) {
            val (ok, out) = runPrivileged(
                context, useRoot, useShizuku,
                "ps -Ao PID,RSS,NAME 2>/dev/null | sort -k2 -nr | head -n 16",
                timeoutSec = 10L
            )
            if (ok) {
                out.lines().drop(1).forEach { line ->
                    val cols = line.trim().split(Regex("\\s+"), limit = 3)
                    if (cols.size >= 3) {
                        procs += ProcessInfoRow(
                            pid = cols[0],
                            cpuPct = "-",
                            rssKb = cols[1],
                            command = cols[2]
                        )
                    }
                }
            }
        }

        return TaskManagerSnapshot(
            ramTotalMb = totalMb,
            ramAvailMb = availMb,
            ramUsedPct = usedPct,
            storageTotalGb = totalGb,
            storageFreeGb = freeGb,
            batteryPct = batPct,
            batteryTempC = tempC,
            batteryVoltageMv = voltMv,
            uptimeLabel = uptimeLabel,
            loadAvg = loadAvg,
            topProcesses = procs,
            privilegedProcessView = hasPriv
        )
    }

    fun readDeviceManagerSnapshot(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): DeviceManagerSnapshot {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensors = sm?.getSensorList(Sensor.TYPE_ALL).orEmpty()
        val um = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        val usbList = um?.deviceList?.values?.map { dev ->
            val vid = "%04X".format(dev.vendorId)
            val pid = "%04X".format(dev.productId)
            "${dev.productName ?: dev.deviceName} ($vid:$pid)"
        }.orEmpty()

        val kernelMods = if (useRoot) {
            val (ok, out) = runPrivileged(context, true, false, "lsmod 2>/dev/null | head -n 20", 10L)
            if (ok) out.lines().drop(1).map { it.trim().substringBefore(" ") }.filter { it.isNotBlank() }
            else emptyList()
        } else emptyList()

        val parts = if (useRoot || useShizuku) {
            val (ok, out) = runPrivileged(context, useRoot, useShizuku, "ls /dev/block/by-name 2>/dev/null | head -n 36", 10L)
            if (ok) out.lines().map { it.trim() }.filter { it.isNotBlank() } else emptyList()
        } else emptyList()

        return DeviceManagerSnapshot(
            socHardware = "${Build.HARDWARE} / ${if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL else Build.BOARD}",
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            kernelVersion = System.getProperty("os.version").orEmpty().ifBlank { "unknown" },
            sensorCount = sensors.size,
            sensorSample = sensors.take(12).map { it.name },
            usbDevices = usbList,
            kernelModules = kernelMods,
            partitions = parts
        )
    }

    // -------------------------------------------------------------------------
    // 6. Modern Android (12–16) Fixes: Phantom Process Killer, A/B Slot, EFS/Persist/Boot Backup
    // -------------------------------------------------------------------------
    fun checkPhantomProcessStatus(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): PhantomProcessStatus {
        val (ok, out) = runPrivileged(
            context, useRoot, useShizuku,
            """
                echo "MAX=${'$'}(device_config get activity_manager max_phantom_processes 2>/dev/null)"
                echo "MON=${'$'}(settings get global settings_enable_monitor_phantom_procs 2>/dev/null)"
            """.trimIndent(),
            timeoutSec = 10L
        )
        if (!ok) return PhantomProcessStatus("unknown", "unknown", false)
        var maxV = "default"
        var monV = "default"
        out.lines().forEach { l ->
            if (l.startsWith("MAX=")) maxV = l.removePrefix("MAX=").trim().ifBlank { "default" }
            if (l.startsWith("MON=")) monV = l.removePrefix("MON=").trim().ifBlank { "default" }
        }
        val fixed = (maxV.toLongOrNull() ?: 0L) >= 2147483647L || monV.equals("false", true)
        return PhantomProcessStatus(maxV, monV, fixed)
    }

    fun applyPhantomProcessFix(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): Pair<Boolean, String> {
        val script = """
            device_config set_sync_disabled_for_tests persistent 2>/dev/null || true
            device_config put activity_manager max_phantom_processes 2147483647
            settings put global settings_enable_monitor_phantom_procs false
            echo "PHANTOM_FIX_APPLIED"
        """.trimIndent()
        return runPrivileged(context, useRoot, useShizuku, script, timeoutSec = 15L)
    }

    fun revertPhantomProcessFix(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): Pair<Boolean, String> {
        val script = """
            device_config delete activity_manager max_phantom_processes 2>/dev/null || true
            settings delete global settings_enable_monitor_phantom_procs 2>/dev/null || true
            device_config set_sync_disabled_for_tests none 2>/dev/null || true
            echo "PHANTOM_FIX_REVERTED"
        """.trimIndent()
        return runPrivileged(context, useRoot, useShizuku, script, timeoutSec = 15L)
    }

    fun switchAbSlotSafe(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean,
        targetSlotIndex: Int
    ): Pair<Boolean, String> {
        if (targetSlotIndex !in 0..1) return false to "Invalid slot index."
        val script = """
            if command -v bootctl >/dev/null 2>&1; then
              bootctl set-active-boot-slot $targetSlotIndex && echo "SLOT_SWITCHED=$targetSlotIndex"
            else
              echo "bootctl not present on this device."
              exit 1
            fi
        """.trimIndent()
        return runPrivileged(context, useRoot, useShizuku, script, timeoutSec = 15L)
    }

    fun backupCriticalPartitions(
        context: Context,
        useRoot: Boolean
    ): Pair<Boolean, String> {
        if (!useRoot) return false to "Root is required for raw block partition backups (boot/init_boot/efs/persist/modem)."
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outDir = "/sdcard/Download/OTGFlashTool_Backups/$stamp"
        val script = """
            OUT="$outDir"
            mkdir -p "${'$'}OUT" || exit 1
            SLOT=${'$'}(getprop ro.boot.slot_suffix 2>/dev/null | tr -d '\r\n')
            COUNT=0
            for base in boot init_boot vendor_boot dtbo vbmeta efs persist modem; do
              BLK=""
              if [ -e "/dev/block/by-name/${'$'}base${'$'}SLOT" ]; then
                BLK="/dev/block/by-name/${'$'}base${'$'}SLOT"
              elif [ -e "/dev/block/by-name/${'$'}base" ]; then
                BLK="/dev/block/by-name/${'$'}base"
              fi
              if [ -n "${'$'}BLK" ]; then
                dd if="${'$'}BLK" of="${'$'}OUT/${'$'}base.img" bs=4M 2>/dev/null && COUNT=${'$'}((COUNT+1))
              fi
            done
            cd "${'$'}OUT" && sha256sum *.img > SHA256SUMS.txt 2>/dev/null
            echo "BACKUP_OK count=${'$'}COUNT dir=${'$'}OUT"
        """.trimIndent()
        return runPrivileged(context, useRoot = true, useShizuku = false, script = script, timeoutSec = 180L)
    }
}
