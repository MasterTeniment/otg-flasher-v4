package com.otgflashtool.app.tools

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import com.otgflashtool.app.protocol.AdbProtocol
import com.otgflashtool.app.protocol.FastbootProtocol
import com.otgflashtool.app.root.RootEngine
import com.otgflashtool.app.root.ShellExecResult
import com.otgflashtool.app.shizuku.ShizukuEngine
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class HybridTargetScope(val labelFa: String, val labelEn: String) {
    TARGET_OTG("گوشی دوم (OTG)", "2nd Phone (OTG)"),
    HOST_LOCAL("این گوشی (Root / Shizuku)", "This Phone (Root / Shizuku)")
}

enum class HybridModuleTab(val labelFa: String, val labelEn: String) {
    INSTALL("نصب و فلش", "Install"),
    WIPE("پاک‌سازی (Wipe)", "Wipe"),
    BACKUP("بکاپ و ریستور", "Backup"),
    MOUNT_SLOTS("مانت و اسلات A/B", "Mount & A/B"),
    RESCUE_TOOLS("ابزارهای نجات (Fox/SHRP)", "Fox / SHRP Tools"),
    POWER("منوی ریبوت", "Reboot")
}

enum class HybridPowerTarget(
    val labelFa: String,
    val labelEn: String,
    val adbTarget: String,
    val fastbootCmd: String,
    val suCmd: String
) {
    SYSTEM("سیستم (System)", "System", "", "reboot", "svc power reboot || reboot"),
    RECOVERY("ریکاوری (Recovery)", "Recovery", "recovery", "reboot-recovery", "reboot recovery"),
    BOOTLOADER("بوت‌لودر / Fastboot", "Bootloader", "bootloader", "reboot-bootloader", "reboot bootloader"),
    FASTBOOTD("FastbootD (پارتیشن داینامیک)", "FastbootD", "fastboot", "reboot-fastboot", "reboot fastboot"),
    SIDELOAD("حالت ADB Sideload", "ADB Sideload", "sideload", "", ""),
    DOWNLOAD("حالت دانلود (Download)", "Download Mode", "download", "", "reboot download"),
    EDL("حالت کوالکام EDL (9008)", "Qualcomm EDL", "edl", "oem edl", "reboot edl"),
    MTK_PRELOADER("مدیاتک Preloader / BROM", "MTK Preloader", "preloader", "oem reboot-preloader", "reboot preloader || setprop sys.powerctl reboot,preloader"),
    POWER_OFF("خاموش کردن کامل", "Power Off", "", "", "svc power shutdown || reboot -p")
}

data class MagiskModuleEntry(
    val id: String,
    val name: String,
    val version: String,
    val disabled: Boolean
)

data class HybridCapabilitySnapshot(
    val scope: HybridTargetScope,
    val environmentLabel: String,
    val isStockWithoutCustomRecovery: Boolean,
    val activeSlot: String,
    val selinuxMode: String,
    val dynamicPartitions: Boolean,
    val hasPrivilegedShell: Boolean,
    val hasStockAdbOrShizuku: Boolean,
    val hasFastboot: Boolean,
    val availableActionsSummary: String
)

object HybridRecoveryEngine {

    private fun runTargetAdb(adb: AdbProtocol, cmd: String, timeoutMs: Int = 25000): String {
        return adb.shell(cmd, timeoutMs = timeoutMs)
    }

    private fun runHostShell(
        context: Context,
        rootGranted: Boolean,
        useShizuku: Boolean,
        script: String,
        timeoutSec: Long = 35L
    ): ShellExecResult {
        return when {
            rootGranted -> RootEngine.execSu(script, timeoutSec)
            useShizuku -> ShizukuEngine.execShell(context, script, timeoutSec)
            else -> ShellExecResult(-1, "", "Neither Root nor Shizuku is active on host.")
        }
    }

    fun probeCapabilities(
        context: Context,
        scope: HybridTargetScope,
        rootOptInEnabled: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        activeFastboot: FastbootProtocol?,
        isFa: Boolean
    ): HybridCapabilitySnapshot {
        val shizuku = ShizukuEngine.readPassiveStatus(context)
        val useShizukuRoot = !rootGranted && shizuku.isRootMode

        if (scope == HybridTargetScope.HOST_LOCAL) {
            val hasPriv = (rootOptInEnabled && rootGranted) || shizuku.isRootMode
            val hasShizukuAny = shizuku.isReady
            val probeScript = "echo SLOT=\$(getprop ro.boot.slot_suffix); echo DYN=\$(getprop ro.boot.dynamic_partitions); echo SE=\$(getenforce 2>/dev/null || echo ?)"
            val res = when {
                hasPriv -> RootEngine.execPrivileged(context, useShizukuRoot, probeScript, 10L).stdout
                hasShizukuAny -> ShizukuEngine.execShell(context, probeScript, 10L).stdout
                else -> ""
            }
            val slot = extractLineVal(res, "SLOT=").ifBlank { "A-only" }
            val dyn = extractLineVal(res, "DYN=") == "true"
            val se = extractLineVal(res, "SE=").ifBlank { "?" }
            val envLabel = when {
                hasPriv -> if (isFa) "این گوشی (Root/Sui فعال — شبیه‌سازی کامل ریکاوری)" else "Host Phone (Root/Sui Ready)"
                hasShizukuAny -> if (isFa) "این گوشی (Shizuku ADB Shell — ابزارهای بدون روت)" else "Host Phone (Shizuku Non-Root)"
                else -> if (isFa) "این گوشی (بدون دسترسی سطح بالا)" else "Host Phone (Unprivileged)"
            }
            val summary = when {
                hasPriv -> if (isFa) "بکاپ پارتیشن، نصب ZIP/IMG، مدیریت ماژول Magisk، پاک‌سازی کش، تعویض اسلات و فیکس SELinux آماده است ✅" else "Partition backup, ZIP/IMG install, Magisk rescue, wipe cache, slot & SELinux tools ready ✅"
                hasShizukuAny -> if (isFa) "بدون نیاز به TWRP یا روت: پاک‌سازی کش برنامه‌ها، بکاپ APK، بررسی مانت و اجرای دستورات ADB آماده است ✅" else "No TWRP/Root needed: app cache trim, APK backup, mounts & ADB shell tools ready ✅"
                else -> if (isFa) "برای کار روی این گوشی، دسترسی Root Opt-In یا Shizuku را فعال کنید یا به گوشی دوم OTG بروید." else "Enable Root Opt-In or Shizuku for host recovery tasks, or switch to 2nd Phone (OTG)."
            }
            return HybridCapabilitySnapshot(
                scope = scope,
                environmentLabel = envLabel,
                isStockWithoutCustomRecovery = true,
                activeSlot = slot,
                selinuxMode = se,
                dynamicPartitions = dyn,
                hasPrivilegedShell = hasPriv,
                hasStockAdbOrShizuku = hasShizukuAny || hasPriv,
                hasFastboot = false,
                availableActionsSummary = summary
            )
        }

        // TARGET_OTG scope
        if (activeFastboot != null) {
            val fbVars = runCatching { activeFastboot.inspectVariables { } }.getOrNull()
            val slot = fbVars?.currentSlot?.ifBlank { "A-only" } ?: "A-only"
            val isUserspace = fbVars?.isUserspace?.equals("yes", ignoreCase = true) == true ||
                fbVars?.isUserspace?.equals("true", ignoreCase = true) == true
            val label = if (isUserspace) {
                if (isFa) "گوشی دوم در FastbootD (بدون نیاز به TWRP)" else "Target in FastbootD (No TWRP Needed)"
            } else {
                if (isFa) "گوشی دوم در Bootloader / Fastboot" else "Target in Bootloader / Fastboot"
            }
            val summary = if (isFa) {
                "فلش مستقیم .img، پچ/غیرفعال‌سازی vbmeta، پاک‌سازی cache/userdata، تعویض اسلات A/B و ریبوت به FastbootD/EDL آماده است ✅"
            } else {
                "Direct .img flash, vbmeta AVB patch, wipe cache/userdata, A/B slot switch & reboot matrix ready ✅"
            }
            return HybridCapabilitySnapshot(
                scope = scope,
                environmentLabel = label,
                isStockWithoutCustomRecovery = true,
                activeSlot = slot,
                selinuxMode = "Bootloader",
                dynamicPartitions = isUserspace,
                hasPrivilegedShell = false,
                hasStockAdbOrShizuku = false,
                hasFastboot = true,
                availableActionsSummary = summary
            )
        }

        if (activeAdb != null) {
            val mode = activeAdb.adbMode
            if (mode == "sideload") {
                return HybridCapabilitySnapshot(
                    scope = scope,
                    environmentLabel = if (isFa) "گوشی دوم در ADB Sideload" else "Target in ADB Sideload",
                    isStockWithoutCustomRecovery = false,
                    activeSlot = "?",
                    selinuxMode = "Sideload",
                    dynamicPartitions = false,
                    hasPrivilegedShell = false,
                    hasStockAdbOrShizuku = true,
                    hasFastboot = false,
                    availableActionsSummary = if (isFa) "ارسال ZIP با Sideload فعال است." else "ZIP Sideload ready."
                )
            }
            val probeOut = runCatching {
                runTargetAdb(
                    activeAdb,
                    "echo UID=\$(id -u); echo SLOT=\$(getprop ro.boot.slot_suffix); echo DYN=\$(getprop ro.boot.dynamic_partitions); echo SE=\$(getenforce 2>/dev/null || echo ?); " +
                        "if which twrp >/dev/null 2>&1 || [ -d /twres ]; then echo REC=TWRP; " +
                        "elif [ -d /fox ] || [ -f /sbin/foxstart ]; then echo REC=OFOX; " +
                        "elif which su >/dev/null 2>&1 && su -c id 2>/dev/null | grep -q 'uid=0'; then echo REC=ROOT_SYS; " +
                        "else echo REC=STOCK; fi",
                    timeoutMs = 10000
                )
            }.getOrDefault("")
            val uid = extractLineVal(probeOut, "UID=")
            val recFlag = extractLineVal(probeOut, "REC=")
            val slot = extractLineVal(probeOut, "SLOT=").ifBlank { "A-only" }
            val dyn = extractLineVal(probeOut, "DYN=") == "true"
            val se = extractLineVal(probeOut, "SE=").ifBlank { "?" }
            val hasPriv = uid == "0" || recFlag == "ROOT_SYS" || recFlag == "TWRP" || recFlag == "OFOX"
            val isStock = recFlag == "STOCK" || recFlag.isBlank()
            val envLabel = when (recFlag) {
                "OFOX" -> "OrangeFox / TWRP Recovery (OTG)"
                "TWRP" -> "TWRP Custom Recovery (OTG)"
                "ROOT_SYS" -> if (isFa) "اندروید روت‌شده بدون کاستوم ریکاوری (OTG ADB+su)" else "Rooted Stock OS (OTG ADB+su)"
                else -> if (isFa) "گوشی استاندارد بدون کاستوم ریکاوری (Stock ADB)" else "Stock OS without Custom Recovery (ADB)"
            }
            val summary = when {
                hasPriv -> if (isFa) "تمام قابلیت‌های تلفیقی (بکاپ پارتیشن، حذف ماژول Magisk، فیکس SELinux، نصب ZIP/APK، مانت و ریبوت) فعال است ✅" else "Full Hybrid features (Partition dd backup, Magisk rescue, SELinux fix, install & reboot) ready ✅"
                else -> if (isFa) "گوشی بدون کاستوم ریکاوری/روت است: نصب APK، پاک‌سازی کش بدون روت، بکاپ APK برنامه‌ها، نمایش پارتیشن/اسلات و ریبوت Fastboot/Recovery آماده است ✅" else "No TWRP/Root: APK install, no-root cache trim, APK backup, slot/mount view & reboot matrix ready ✅"
            }
            return HybridCapabilitySnapshot(
                scope = scope,
                environmentLabel = envLabel,
                isStockWithoutCustomRecovery = isStock,
                activeSlot = slot,
                selinuxMode = se,
                dynamicPartitions = dyn,
                hasPrivilegedShell = hasPriv,
                hasStockAdbOrShizuku = true,
                hasFastboot = false,
                availableActionsSummary = summary
            )
        }

        return HybridCapabilitySnapshot(
            scope = scope,
            environmentLabel = if (isFa) "هیچ گوشی دومی به OTG وصل نیست" else "No OTG Target Connected",
            isStockWithoutCustomRecovery = true,
            activeSlot = "-",
            selinuxMode = "-",
            dynamicPartitions = false,
            hasPrivilegedShell = false,
            hasStockAdbOrShizuku = false,
            hasFastboot = false,
            availableActionsSummary = if (isFa) "کابل OTG را وصل کنید یا حالت را روی «این گوشی» بگذارید." else "Connect a target device via USB OTG or switch scope to This Phone."
        )
    }

    private fun extractLineVal(text: String, prefix: String): String {
        return text.lineSequence()
            .firstOrNull { it.startsWith(prefix) }
            ?.removePrefix(prefix)
            ?.trim()
            ?: ""
    }

    // =========================================================================
    // 1) INSTALL / FLASH / AVB VBMETA PATCH
    // =========================================================================

    fun patchVbmetaFlagsDisableVerity(
        resolver: ContentResolver,
        sourceUri: Uri,
        cacheDir: File,
        onLog: (String) -> Unit
    ): File {
        val raw = resolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("خطا در خواندن فایل vbmeta")
        if (raw.size < 256 || raw[0] != 'A'.code.toByte() || raw[1] != 'V'.code.toByte() || raw[2] != 'B'.code.toByte() || raw[3] != '0'.code.toByte()) {
            throw IllegalStateException("فایل انتخاب‌شده هدر استاندارد Android Verified Boot (AVB0) ندارد.")
        }
        val patched = raw.copyOf()
        // Per libavb avb_vbmeta_image.h: flags uint32 big-endian sits at byte offset 120..123
        // Flags 0x01 (AVB_VBMETA_IMAGE_FLAGS_HASHTREE_DISABLED) | 0x02 (AVB_VBMETA_IMAGE_FLAGS_VERIFICATION_DISABLED) = 0x03
        val prevFlags = ((patched[120].toInt() and 0xFF) shl 24) or
            ((patched[121].toInt() and 0xFF) shl 16) or
            ((patched[122].toInt() and 0xFF) shl 8) or
            (patched[123].toInt() and 0xFF)
        val newFlags = prevFlags or 0x03
        patched[120] = ((newFlags ushr 24) and 0xFF).toByte()
        patched[121] = ((newFlags ushr 16) and 0xFF).toByte()
        patched[122] = ((newFlags ushr 8) and 0xFF).toByte()
        patched[123] = (newFlags and 0xFF).toByte()

        val outFile = File(cacheDir, "vbmeta_verity_disabled_${System.currentTimeMillis()}.img")
        outFile.writeBytes(patched)
        onLog("فایل vbmeta با فلگ غیرفعال‌سازی dm-verity و AVB پچ شد (0x${prevFlags.toString(16)} -> 0x${newFlags.toString(16)}) ✅")
        return outFile
    }

    // =========================================================================
    // 2) WIPE ENGINE (NO-TWRP STOCK + CUSTOM RECOVERY + FASTBOOT)
    // =========================================================================

    fun wipeAppCachesNoRoot(
        context: Context,
        scope: HybridTargetScope,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): String {
        val cmd = "pm trim-caches 999999999999 2>&1 && echo TRIM_OK"
        val out = when (scope) {
            HybridTargetScope.TARGET_OTG -> {
                val adb = activeAdb ?: throw IllegalStateException("گوشی دوم در حالت ADB متصل نیست.")
                runTargetAdb(adb, cmd, timeoutMs = 20000)
            }
            HybridTargetScope.HOST_LOCAL -> {
                val shizuku = ShizukuEngine.readPassiveStatus(context)
                val res = runHostShell(context, rootGranted, shizuku.isReady, cmd, 20L)
                if (!res.isSuccess && res.stdout.isBlank()) throw IllegalStateException(res.stderr.ifBlank { "Shizuku/Root required" })
                res.combined
            }
        }
        onLog("نتیجه پاک‌سازی کش اپلیکیشن‌ها:\n$out")
        return if (out.contains("TRIM_OK") || out.contains("Success", ignoreCase = true) || out.isBlank()) {
            "پاک‌سازی کش برنامه‌ها بدون نیاز به روت انجام شد ✅"
        } else out.trim()
    }

    fun wipeCacheAndDalvikHybrid(
        context: Context,
        scope: HybridTargetScope,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        activeFastboot: FastbootProtocol?,
        onLog: (String) -> Unit
    ): String {
        if (scope == HybridTargetScope.TARGET_OTG && activeFastboot != null) {
            onLog("پاک‌سازی پارتیشن cache و metadata در Fastboot...")
            val rCache = runCatching { activeFastboot.sendCommand("erase:cache", 20000) }.getOrNull()
            val rMeta = runCatching { activeFastboot.sendCommand("erase:metadata", 20000) }.getOrNull()
            val msg = "Fastboot erase cache=${rCache?.status ?: "skip"} · metadata=${rMeta?.status ?: "skip"}"
            onLog(msg)
            return msg
        }
        if (scope == HybridTargetScope.TARGET_OTG && activeAdb != null) {
            if (activeAdb.adbMode == "recovery") {
                return activeAdb.wipeCacheInRecovery(onLog)
            }
            val script = "if which su >/dev/null 2>&1; then su -c 'rm -rf /data/dalvik-cache/* /cache/* 2>/dev/null; sync'; echo ROOT_WIPE_OK; else pm trim-caches 999999999999 && echo STOCK_TRIM_OK; fi"
            val out = runTargetAdb(activeAdb, script, 25000)
            onLog(out)
            return if (out.contains("ROOT_WIPE_OK")) {
                "Dalvik/ART و /cache گوشی دوم با روت پاک شدند ✅"
            } else {
                "گوشی روت نیست؛ کش تمام اپلیکیشن‌ها با pm trim-caches آزاد شد ✅"
            }
        }
        val shizuku = ShizukuEngine.readPassiveStatus(context)
        val useRoot = rootGranted || shizuku.isRootMode
        val script = if (useRoot) {
            "rm -rf /data/dalvik-cache/* /cache/dalvik-cache/* 2>/dev/null || true; pm trim-caches 999999999999 2>/dev/null || true; sync; echo HOST_DALVIK_OK"
        } else {
            "pm trim-caches 999999999999 && echo HOST_TRIM_OK"
        }
        val res = runHostShell(context, rootGranted, shizuku.isReady, script, 25L)
        onLog(res.combined)
        if (!res.isSuccess && res.stdout.isBlank()) throw IllegalStateException(res.stderr.ifBlank { "Operation failed" })
        return if (useRoot) "Dalvik/ART Cache پاک شد ✅" else "کش اپلیکیشن‌ها با Shizuku پاک شد ✅"
    }

    fun wipeDataFactoryResetHybrid(
        activeAdb: AdbProtocol?,
        activeFastboot: FastbootProtocol?,
        onLog: (String) -> Unit
    ): String {
        if (activeFastboot != null) {
            onLog("فرمت Userdata و Metadata از طریق Fastboot...")
            val u = activeFastboot.sendCommand("erase:userdata", 45000)
            val m = runCatching { activeFastboot.sendCommand("erase:metadata", 20000) }.getOrNull()
            val msg = "Fastboot wipe userdata=${u.status} (${u.message}) · metadata=${m?.status ?: "n/a"}"
            onLog(msg)
            return msg
        }
        val adb = activeAdb ?: throw IllegalStateException("فقط روی گوشی دوم متصل در حالت Fastboot یا ADB قابل اجراست.")
        if (adb.adbMode == "recovery") {
            val out = runTargetAdb(
                adb,
                "if which twrp >/dev/null 2>&1; then twrp wipe data && echo TWRP_WIPED; " +
                    "elif [ -d /cache/recovery ]; then echo '--wipe_data' > /cache/recovery/command && sync && echo CMD_WRITTEN; " +
                    "else echo NO_WIPE; fi",
                timeoutMs = 45000
            )
            onLog(out)
            if (out.contains("CMD_WRITTEN")) {
                runCatching { adb.reboot("recovery") }
                return "دستور Factory Reset در ریکاوری ثبت و اجرا شد ✅"
            }
            if (out.contains("TWRP_WIPED")) return "پاک‌سازی Data در کاستوم ریکاوری انجام شد ✅"
            throw IllegalStateException("پارتیشن /cache یا twrp CLI برای فرمت Data در دسترس نیست.")
        }
        val sysOut = runTargetAdb(
            adb,
            "su -c 'mkdir -p /cache/recovery && echo --wipe_data > /cache/recovery/command && sync && reboot recovery' 2>&1 || echo NEED_ROOT",
            timeoutMs = 15000
        )
        onLog(sysOut)
        if (sysOut.contains("NEED_ROOT")) {
            throw IllegalStateException("برای Factory Reset بدون تایید لمسی در اندروید عادی، گوشی را به Fastboot ببرید.")
        }
        return "دستور Factory Reset ارسال شد ✅"
    }

    // =========================================================================
    // 3) UNIFIED BACKUP (NO-TWRP PARTITION DD + STOCK APK PULL)
    // =========================================================================

    fun listBlockPartitions(
        context: Context,
        scope: HybridTargetScope,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?
    ): List<String> {
        val script = "ls /dev/block/bootdevice/by-name /dev/block/by-name /dev/block/platform/*/by-name /dev/block/platform/*/*/by-name 2>/dev/null | grep -v ':\$' | grep -v '^\$' | sort -u | head -n 80"
        val raw = when (scope) {
            HybridTargetScope.TARGET_OTG -> {
                val adb = activeAdb ?: return emptyList()
                val cmd = "($script) || su -c \"$script\" 2>/dev/null"
                runCatching { runTargetAdb(adb, cmd, 12000) }.getOrDefault("")
            }
            HybridTargetScope.HOST_LOCAL -> {
                val shizuku = ShizukuEngine.readPassiveStatus(context)
                runHostShell(context, rootGranted, shizuku.isReady, script, 12L).stdout
            }
        }
        return raw.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("/") && !it.contains("Permission denied", ignoreCase = true) }
            .distinct()
    }

    fun backupPartitionsHybrid(
        context: Context,
        scope: HybridTargetScope,
        partitions: List<String>,
        activeSlot: String,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): String {
        val cleanParts = partitions.map { it.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "") }.filter { it.isNotBlank() }.distinct()
        if (cleanParts.isEmpty()) throw IllegalStateException("حداقل یک پارتیشن را انتخاب کنید.")

        val shizuku = ShizukuEngine.readPassiveStatus(context)
        if (scope == HybridTargetScope.HOST_LOCAL) {
            return RootEngine.backupHostPartitions(
                partitions = cleanParts,
                activeSlot = activeSlot,
                onLog = onLog,
                context = context,
                useShizukuRoot = !rootGranted && shizuku.isRootMode
            )
        }

        val adb = activeAdb ?: throw IllegalStateException("گوشی دوم در حالت ADB متصل نیست.")
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val targetBackupDir = "/sdcard/OTGFlashTool/HybridBackup_$ts"
        val backed = mutableListOf<String>()

        for (part in cleanParts) {
            val partCmd = buildString {
                append("mkdir -p '").append(targetBackupDir).append("' 2>/dev/null || true; ")
                append("BLK=''; for p in /dev/block/bootdevice/by-name/").append(part)
                append(" /dev/block/by-name/").append(part)
                append(" /dev/block/platform/*/by-name/").append(part)
                append(" /dev/block/platform/*/*/by-name/").append(part)
                append("; do [ -e \"\$p\" ] && BLK=\"\$p\" && break; done; ")
                append("if [ -z \"\$BLK\" ]; then echo NO_BLK; exit 0; fi; ")
                append("dd if=\"\$BLK\" of='").append(targetBackupDir).append('/').append(part).append(".img' bs=4096 2>&1 && sync && echo BK_OK")
            }
            val execStr = if (adb.adbMode == "recovery") {
                partCmd
            } else {
                "su -c " + "'" + partCmd.replace("'", "'\"'\"'") + "'"
            }
            val out = runTargetAdb(adb, execStr, timeoutMs = 120000)
            onLog("Backup [$part]: ${out.trim()}")
            if (out.contains("BK_OK")) backed.add(part)
        }
        if (backed.isEmpty()) {
            throw IllegalStateException("بکاپ پارتیشن روی گوشی دوم انجام نشد (گوشی دوم باید در کاستوم ریکاوری یا دارای روت su باشد).")
        }
        return "در گوشی دوم ذخیره شد: $targetBackupDir (${backed.joinToString(", ")}) ✅"
    }

    fun backupUserApksNoRoot(
        context: Context,
        scope: HybridTargetScope,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): String {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outDir = "/sdcard/OTGFlashTool/ApkBackup_$ts"
        val script = buildString {
            append("mkdir -p '").append(outDir).append("' 2>/dev/null || exit 1; ")
            append("CNT=0; ")
            append("for line in \$(pm list packages -3 -f 2>/dev/null | head -n 40); do ")
            append("  path=\$(echo \"\$line\" | sed 's/^package://; s/=[^=]*\$//'); ")
            append("  pkg=\$(echo \"\$line\" | sed 's/.*=//'); ")
            append("  if [ -r \"\$path\" ]; then cp \"\$path\" '").append(outDir).append("/'\"\${pkg}.apk\" 2>/dev/null && CNT=\$((CNT+1)); fi; ")
            append("done; echo \"APK_BACKUP_COUNT=\$CNT\"")
        }
        val raw = when (scope) {
            HybridTargetScope.TARGET_OTG -> {
                val adb = activeAdb ?: throw IllegalStateException("گوشی دوم در حالت ADB متصل نیست.")
                runTargetAdb(adb, script, timeoutMs = 60000)
            }
            HybridTargetScope.HOST_LOCAL -> {
                val shizuku = ShizukuEngine.readPassiveStatus(context)
                runHostShell(context, rootGranted, shizuku.isReady, script, 60L).combined
            }
        }
        onLog("نتیجه بکاپ APK بدون روت:\n$raw")
        val cnt = extractLineVal(raw, "APK_BACKUP_COUNT=").toIntOrNull() ?: 0
        if (cnt == 0) {
            throw IllegalStateException("هیچ APK قابل کپی در حافظه داخلی کپی نشد (مجوز حافظه /sdcard را بررسی کنید).")
        }
        return "$cnt اپلیکیشن در مسیر $outDir بکاپ گرفته شد ✅"
    }

    // =========================================================================
    // 4) MOUNT, A/B SLOTS & DYNAMIC PARTITIONS
    // =========================================================================

    fun inspectMountsAndSlots(
        context: Context,
        scope: HybridTargetScope,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        activeFastboot: FastbootProtocol?
    ): String {
        if (scope == HybridTargetScope.TARGET_OTG && activeFastboot != null) {
            val info = activeFastboot.inspectVariables { }
            return buildString {
                appendLine("=== Fastboot Partition & Slot Info ===")
                appendLine("Product     : ${info.product}")
                appendLine("Bootloader  : ${info.bootloaderVersion}")
                appendLine("Current Slot: ${info.currentSlot.ifBlank { "A-only" }}")
                appendLine("Max Download: ${info.maxDownloadSize}")
                appendLine("Userspace FD: ${info.isUserspace}")
                appendLine("Unlocked    : ${info.unlocked}")
            }.trimEnd()
        }

        val script = buildString {
            append("echo '=== A/B Slot & Dynamic ==='; ")
            append("echo \"slot_suffix=\$(getprop ro.boot.slot_suffix)\"; ")
            append("echo \"dynamic_partitions=\$(getprop ro.boot.dynamic_partitions)\"; ")
            append("echo \"virtual_ab=\$(getprop ro.virtual_ab.enabled)\"; ")
            append("echo '=== Key Mounts ==='; ")
            append("mount | grep -E ' (/|/system|/vendor|/product|/data|/cache|/sdcard) ' | head -n 20; ")
            append("echo '=== Storage (df -h) ==='; ")
            append("df -h 2>/dev/null | head -n 15")
        }

        return when (scope) {
            HybridTargetScope.TARGET_OTG -> {
                val adb = activeAdb ?: return "گوشی دوم متصل نیست."
                runCatching { runTargetAdb(adb, script, 12000) }.getOrElse { it.message ?: "ADB error" }
            }
            HybridTargetScope.HOST_LOCAL -> {
                val shizuku = ShizukuEngine.readPassiveStatus(context)
                val res = runHostShell(context, rootGranted, shizuku.isReady, script, 12L)
                res.combined.ifBlank { "Root/Shizuku active نیست؛ از ترمینال محلی mount را بزنید." }
            }
        }
    }

    fun switchAbSlot(
        context: Context,
        scope: HybridTargetScope,
        targetSlot: String, // "a" or "b"
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        activeFastboot: FastbootProtocol?,
        onLog: (String) -> Unit
    ): String {
        val slot = if (targetSlot.lowercase(Locale.US).contains("b")) "b" else "a"
        val slotIdx = if (slot == "b") 1 else 0

        if (scope == HybridTargetScope.TARGET_OTG && activeFastboot != null) {
            val res = activeFastboot.sendCommand("set_active:$slot", 15000)
            onLog("Fastboot set_active:$slot -> ${res.status} ${res.message}")
            if (res.status != "OKAY") throw IllegalStateException("${res.status}: ${res.message}")
            return "اسلات فعال در Fastboot روی $slot تنظیم شد ✅"
        }

        val cmd = "if which bootctl >/dev/null 2>&1; then bootctl set-active-boot-slot $slotIdx && echo BOOTCTL_OK; else echo NO_BOOTCTL; fi"
        val raw = when (scope) {
            HybridTargetScope.TARGET_OTG -> {
                val adb = activeAdb ?: throw IllegalStateException("گوشی دوم در Fastboot یا ADB Recovery/Root متصل نیست.")
                val wrapped = if (adb.adbMode == "recovery") cmd else "su -c '$cmd'"
                runTargetAdb(adb, wrapped, 12000)
            }
            HybridTargetScope.HOST_LOCAL -> {
                val shizuku = ShizukuEngine.readPassiveStatus(context)
                runHostShell(context, rootGranted, shizuku.isReady, cmd, 12L).combined
            }
        }
        onLog("Switch A/B Slot: $raw")
        if (raw.contains("BOOTCTL_OK")) {
            return "اسلات بوت روی Slot ${slot.uppercase(Locale.US)} تنظیم شد ✅"
        }
        throw IllegalStateException("ابزار bootctl یا دسترسی Root/Fastboot برای تغییر اسلات در دسترس نیست.")
    }

    // =========================================================================
    // 5) ORANGEFOX / PBRP / SHRP / TWRP RESCUE TOOLS
    // =========================================================================

    fun listMagiskModules(
        context: Context,
        scope: HybridTargetScope,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?
    ): List<MagiskModuleEntry> {
        val script = buildString {
            append("for d in /data/adb/modules/*; do ")
            append("[ -d \"\$d\" ] || continue; ")
            append("id=\$(basename \"\$d\"); ")
            append("dis=0; [ -f \"\$d/disable\" ] && dis=1; ")
            append("nm=\$(grep '^name=' \"\$d/module.prop\" 2>/dev/null | head -n 1 | cut -d= -f2-); ")
            append("vr=\$(grep '^version=' \"\$d/module.prop\" 2>/dev/null | head -n 1 | cut -d= -f2-); ")
            append("echo \"MOD|\$id|\${nm:-\$id}|\${vr:-?}|\$dis\"; ")
            append("done")
        }
        val raw = when (scope) {
            HybridTargetScope.TARGET_OTG -> {
                val adb = activeAdb ?: return emptyList()
                val cmd = if (adb.adbMode == "recovery") script else "su -c " + "'" + script.replace("'", "'\"'\"'") + "'"
                runCatching { runTargetAdb(adb, cmd, 10000) }.getOrDefault("")
            }
            HybridTargetScope.HOST_LOCAL -> {
                val shizuku = ShizukuEngine.readPassiveStatus(context)
                if (!rootGranted && !shizuku.isRootMode) return emptyList()
                runHostShell(context, rootGranted, shizuku.isRootMode, script, 10L).stdout
            }
        }
        return raw.lines()
            .filter { it.startsWith("MOD|") }
            .mapNotNull { line ->
                val p = line.split('|', limit = 5)
                if (p.size < 5) null else MagiskModuleEntry(
                    id = p[1].trim(),
                    name = p[2].trim(),
                    version = p[3].trim(),
                    disabled = p[4].trim() == "1"
                )
            }
    }

    fun toggleMagiskModule(
        context: Context,
        scope: HybridTargetScope,
        moduleId: String,
        disable: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): String {
        val safeId = moduleId.replace(Regex("[^A-Za-z0-9._\\-]"), "")
        if (safeId.isBlank()) throw IllegalArgumentException("Invalid module id")
        val targetFile = "/data/adb/modules/$safeId/disable"
        val script = if (disable) {
            "touch '$targetFile' && echo MOD_TOGGLE_OK"
        } else {
            "rm -f '$targetFile' && echo MOD_TOGGLE_OK"
        }
        val raw = when (scope) {
            HybridTargetScope.TARGET_OTG -> {
                val adb = activeAdb ?: throw IllegalStateException("گوشی دوم متصل نیست.")
                val cmd = if (adb.adbMode == "recovery") script else "su -c \"$script\""
                runTargetAdb(adb, cmd, 8000)
            }
            HybridTargetScope.HOST_LOCAL -> {
                val shizuku = ShizukuEngine.readPassiveStatus(context)
                runHostShell(context, rootGranted, shizuku.isRootMode, script, 8L).combined
            }
        }
        onLog("Magisk Module [$safeId] disabled=$disable: $raw")
        if (!raw.contains("MOD_TOGGLE_OK")) throw IllegalStateException("دسترسی به /data/adb/modules تایید نشد.")
        return if (disable) "ماژول $safeId غیرفعال شد ✅" else "ماژول $safeId فعال شد ✅"
    }

    fun disableAllMagiskModulesRescue(
        context: Context,
        scope: HybridTargetScope,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): String {
        val script = "for d in /data/adb/modules/*; do [ -d \"\$d\" ] && touch \"\$d/disable\"; done; touch /data/adb/modules/.disable_magisk 2>/dev/null || true; sync; echo SAFE_RESCUE_OK"
        val raw = when (scope) {
            HybridTargetScope.TARGET_OTG -> {
                val adb = activeAdb ?: throw IllegalStateException("گوشی دوم متصل نیست.")
                val cmd = if (adb.adbMode == "recovery") script else "su -c " + "'" + script.replace("'", "'\"'\"'") + "'"
                runTargetAdb(adb, cmd, 12000)
            }
            HybridTargetScope.HOST_LOCAL -> {
                val shizuku = ShizukuEngine.readPassiveStatus(context)
                runHostShell(context, rootGranted, shizuku.isRootMode, script, 12L).combined
            }
        }
        onLog("Magisk Safe Mode Rescue: $raw")
        if (!raw.contains("SAFE_RESCUE_OK")) throw IllegalStateException("برای دسترسی به /data/adb/modules دسترسی روت یا TWRP لازم است.")
        return "تمام ماژول‌های Magisk / KernelSU برای رفع بوت‌لوپ غیرفعال شدند ✅"
    }

    fun fixSelinuxContexts(
        context: Context,
        scope: HybridTargetScope,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): String {
        val script = "restorecon -RF /data/adb /data/local/tmp /sdcard 2>&1 || true; echo \"SE=\$(getenforce 2>/dev/null)\"; echo FIX_CON_OK"
        val raw = when (scope) {
            HybridTargetScope.TARGET_OTG -> {
                val adb = activeAdb ?: throw IllegalStateException("گوشی دوم متصل نیست.")
                val cmd = if (adb.adbMode == "recovery") script else "su -c " + "'" + script.replace("'", "'\"'\"'") + "'"
                runTargetAdb(adb, cmd, 30000)
            }
            HybridTargetScope.HOST_LOCAL -> {
                val shizuku = ShizukuEngine.readPassiveStatus(context)
                runHostShell(context, rootGranted, shizuku.isRootMode, script, 30L).combined
            }
        }
        onLog("Fix Contexts:\n$raw")
        return "فیکس دسترسی‌های SELinux (restorecon) انجام شد ✅"
    }

    fun rescueLockscreenDb(
        context: Context,
        scope: HybridTargetScope,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): String {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val bk = "/sdcard/OTGFlashTool/LockBackup_$ts"
        val script = buildString {
            append("mkdir -p '").append(bk).append("' 2>/dev/null || true; ")
            append("if [ ! -d /data/system ]; then echo NO_DATA_SYS; exit 1; fi; ")
            append("cp /data/system/locksettings.db* '").append(bk).append("/' 2>/dev/null || true; ")
            append("rm -f /data/system/locksettings.db* /data/system/gatekeeper.*.key /data/system/gesture.key /data/system/password.key 2>/dev/null; ")
            append("sync; echo LOCK_RESCUE_OK")
        }
        val raw = when (scope) {
            HybridTargetScope.TARGET_OTG -> {
                val adb = activeAdb ?: throw IllegalStateException("گوشی دوم متصل نیست.")
                val cmd = if (adb.adbMode == "recovery") script else "su -c " + "'" + script.replace("'", "'\"'\"'") + "'"
                runTargetAdb(adb, cmd, 15000)
            }
            HybridTargetScope.HOST_LOCAL -> {
                val shizuku = ShizukuEngine.readPassiveStatus(context)
                runHostShell(context, rootGranted, shizuku.isRootMode, script, 15L).combined
            }
        }
        onLog("Lockscreen DB Rescue: $raw")
        if (!raw.contains("LOCK_RESCUE_OK")) {
            throw IllegalStateException("پارتیشن /data رمزگذاری‌شده است یا دسترسی Root/TWRP وجود ندارد.")
        }
        return "دیتابیس قفل صفحه بکاپ‌گیری و پاک شد (یک بار گوشی را ریبوت کنید) ✅"
    }

    // =========================================================================
    // 6) UNIFIED POWER / REBOOT MATRIX
    // =========================================================================

    fun executePowerAction(
        context: Context,
        scope: HybridTargetScope,
        target: HybridPowerTarget,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        activeFastboot: FastbootProtocol?,
        onLog: (String) -> Unit
    ): String {
        if (scope == HybridTargetScope.TARGET_OTG && activeFastboot != null) {
            val fbCmd = target.fastbootCmd
            if (fbCmd.isBlank()) throw IllegalStateException("این حالت ریبوت در Fastboot پشتیبانی نمی‌شود.")
            onLog("Fastboot power > $fbCmd")
            val res = activeFastboot.sendCommand(fbCmd, 15000)
            if (target == HybridPowerTarget.MTK_PRELOADER && res.status != "OKAY") {
                onLog("Fastboot fallback > reboot preloader")
                val fbAlt = runCatching { activeFastboot.sendCommand("reboot-preloader", 10000) }.getOrNull()
                if (fbAlt != null && fbAlt.status == "OKAY") return "Fastboot: ${fbAlt.status} ${fbAlt.message}"
            }
            return "Fastboot: ${res.status} ${res.message}"
        }
        if (scope == HybridTargetScope.TARGET_OTG && activeAdb != null) {
            if (target == HybridPowerTarget.POWER_OFF) {
                runTargetAdb(activeAdb, "reboot -p || su -c 'reboot -p' || svc power shutdown", 8000)
                return "فرمان خاموش کردن به گوشی دوم ارسال شد ✅"
            }
            if (target == HybridPowerTarget.SIDELOAD && activeAdb.adbMode == "recovery") {
                return activeAdb.enterTwrpSideload(onLog)
            }
            if (target == HybridPowerTarget.MTK_PRELOADER) {
                runCatching { activeAdb.reboot("preloader") }
                    .onFailure {
                        runCatching {
                            runTargetAdb(activeAdb, "su -c 'reboot preloader || setprop sys.powerctl reboot,preloader'", 6000)
                        }
                    }
                return "فرمان ریبوت به MediaTek Preloader ارسال شد ✅ (اگر گوشی رفت، پنجره Preloader سریع متصل می‌شود)"
            }
            activeAdb.reboot(target.adbTarget)
            return "گوشی دوم به ${target.labelEn} ریبوت شد ✅"
        }
        // Host phone (Root / Sui only)
        val cmd = target.suCmd
        if (cmd.isBlank()) throw IllegalStateException("این گزینه فقط روی گوشی دوم (OTG) قابل اجراست.")
        val shizuku = ShizukuEngine.readPassiveStatus(context)
        val res = runHostShell(context, rootGranted, shizuku.isRootMode, cmd, 10L)
        onLog("Host Power [$cmd]: ${res.combined}")
        if (!res.isSuccess && res.stderr.isNotBlank()) throw IllegalStateException(res.stderr)
        return "دستور ریبوت به ${target.labelEn} اجرا شد ✅"
    }
}
