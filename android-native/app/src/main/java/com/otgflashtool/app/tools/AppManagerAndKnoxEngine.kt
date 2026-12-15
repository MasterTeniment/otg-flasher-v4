package com.otgflashtool.app.tools

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.otgflashtool.app.protocol.AdbProtocol
import com.otgflashtool.app.root.RootEngine
import com.otgflashtool.app.root.ShellExecResult
import com.otgflashtool.app.shizuku.ShizukuEngine
import java.io.File
import java.util.Locale
import java.util.zip.ZipInputStream

data class BloatPresetEntry(
    val packageName: String,
    val brand: String,
    val labelFa: String,
    val labelEn: String
)

data class InstalledPackageItem(
    val packageName: String,
    val disabled: Boolean
)

data class KnoxDiagnosticReport(
    val warrantyBit: String,
    val kgState: String,
    val bootloaderLocked: String,
    val verifiedBootState: String,
    val vbmetaState: String,
    val spoofScriptInstalled: Boolean,
    val hasResetprop: Boolean,
    val rawDetails: String
)

object AppManagerAndKnoxEngine {

    val SAFE_DEBLOAT_PRESETS: List<BloatPresetEntry> = listOf(
        // Samsung safe non-critical preloads
        BloatPresetEntry("com.samsung.android.app.spage", "Samsung", "سامسونگ Free / Upday صفحه هوم", "Samsung Free / Home Feed"),
        BloatPresetEntry("com.samsung.android.bixby.agent", "Samsung", "دستیار صوتی Bixby Voice", "Bixby Voice Assistant"),
        BloatPresetEntry("com.samsung.android.ardrawing", "Samsung", "طراحی واقعیت افزوده (AR Doodle)", "AR Doodle"),
        BloatPresetEntry("com.samsung.android.arzone", "Samsung", "اپلیکیشن AR Zone", "AR Zone"),
        BloatPresetEntry("com.samsung.android.kidsinstaller", "Samsung", "نصب‌کننده Samsung Kids", "Samsung Kids Installer"),
        BloatPresetEntry("com.samsung.android.game.gametools", "Samsung", "Game Booster / Game Tools", "Samsung Game Tools"),
        BloatPresetEntry("com.samsung.android.app.tips", "Samsung", "راهنما و نکات سامسونگ (Tips)", "Samsung Tips"),
        // Xiaomi / MIUI / HyperOS safe non-critical preloads
        BloatPresetEntry("com.miui.analytics", "Xiaomi", "تله‌متری و آنالیتیکس MIUI", "MIUI Analytics (Telemetry)"),
        BloatPresetEntry("com.miui.msa.global", "Xiaomi", "سرویس تبلیغات سیستمی MIUI (MSA)", "MIUI System Ads (MSA)"),
        BloatPresetEntry("com.xiaomi.joyose", "Xiaomi", "سرویس Joyose شیائومی", "Xiaomi Joyose"),
        BloatPresetEntry("com.miui.daemon", "Xiaomi", "سرویس پس‌زمینه MIUI Daemon", "MIUI Background Daemon"),
        BloatPresetEntry("com.miui.yellowpage", "Xiaomi", "صفحه زرد MIUI", "MIUI Yellow Pages"),
        // Cross-brand Facebook / Microsoft / carrier stubs
        BloatPresetEntry("com.facebook.services", "Universal", "سرویس پس‌زمینه متا/فیس‌بوک", "Facebook Services Stub"),
        BloatPresetEntry("com.facebook.system", "Universal", "نصب‌کننده سیستمی فیس‌بوک", "Facebook App Installer"),
        BloatPresetEntry("com.facebook.appmanager", "Universal", "مدیر اپلیکیشن متا/فیس‌بوک", "Facebook App Manager"),
        BloatPresetEntry("com.microsoft.appmanager", "Universal", "لینک ویندوز / Microsoft Stub", "Link to Windows Stub")
    )

    private fun runTargetOrHost(
        context: Context,
        onTargetOtg: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        script: String,
        timeoutSec: Long = 30L
    ): ShellExecResult {
        if (onTargetOtg) {
            val adb = activeAdb ?: return ShellExecResult(-1, "", "گوشی دوم در حالت ADB متصل نیست.")
            return try {
                val out = adb.shell(script, timeoutMs = (timeoutSec * 1000L).toInt())
                ShellExecResult(0, out, "")
            } catch (t: Throwable) {
                ShellExecResult(-1, "", t.message ?: "ADB shell error")
            }
        }
        val shizuku = ShizukuEngine.readPassiveStatus(context)
        return when {
            rootGranted -> RootEngine.execSu(script, timeoutSec)
            shizuku.isReady -> ShizukuEngine.execShell(context, script, timeoutSec)
            else -> ShellExecResult(-1, "", "برای اجرا روی این گوشی، Shizuku یا Root Opt-In لازم است.")
        }
    }

    // =========================================================================
    // 1) SPLIT APK BUNDLE INSTALLER (.apks / .xapk / .apkm / .apk)
    // =========================================================================

    fun installSplitOrSinglePackage(
        context: Context,
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        fileSize: Long,
        onTargetOtg: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        cacheDir: File,
        onLog: (String) -> Unit,
        onProgress: (done: Int, total: Int) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): String {
        val lower = fileName.lowercase(Locale.US)
        if (lower.endsWith(".apk")) {
            if (onTargetOtg) {
                val adb = activeAdb ?: throw IllegalStateException("گوشی دوم در حالت ADB متصل نیست.")
                return adb.installApk(
                    resolver = resolver,
                    uri = uri,
                    fileName = fileName,
                    fileSize = fileSize,
                    onLog = onLog,
                    onProgress = { s, t ->
                        val scaled = if (t > 0L) ((s * 1000L) / t).toInt().coerceIn(0, 1000) else 0
                        onProgress(scaled, 1000)
                    },
                    isCancelled = isCancelled
                )
            }
            val stageDir = context.externalCacheDir ?: cacheDir
            val safe = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "app.apk" }
            val tempApk = File(stageDir, safe)
            try {
                resolver.openInputStream(uri)?.use { inp ->
                    tempApk.outputStream().use { out -> inp.copyTo(out) }
                } ?: throw IllegalStateException("خطا در خواندن فایل APK")
                val res = runTargetOrHost(context, false, rootGranted, null, "pm install -r '${tempApk.absolutePath}' 2>&1", 90L)
                onLog("Host pm install: ${res.combined}")
                if (!res.combined.contains("Success", ignoreCase = true) && !res.isSuccess) {
                    throw IllegalStateException(res.combined.ifBlank { "نصب ناموفق بود" })
                }
                return "نصب APK روی این گوشی انجام شد ✅"
            } finally {
                runCatching { tempApk.delete() }
            }
        }

        // Split bundle (.apks / .xapk / .apkm / .zip)
        val stageRoot = File(if (onTargetOtg) cacheDir else (context.externalCacheDir ?: cacheDir), "otg_splits_${System.currentTimeMillis()}")
        stageRoot.mkdirs()
        val extractedApks = mutableListOf<File>()
        try {
            resolver.openInputStream(uri)?.use { rawIn ->
                ZipInputStream(rawIn).use { zis ->
                    val buf = ByteArray(64 * 1024)
                    var idx = 0
                    while (true) {
                        if (isCancelled()) throw java.util.concurrent.CancellationException("لغو شد.")
                        val entry = zis.nextEntry ?: break
                        if (!entry.isDirectory && entry.name.lowercase(Locale.US).endsWith(".apk")) {
                            idx += 1
                            val cleanBase = entry.name.substringAfterLast('/')
                                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                                .ifBlank { "split_$idx.apk" }
                            val outFile = File(stageRoot, "${idx}_$cleanBase")
                            outFile.outputStream().use { fos ->
                                while (true) {
                                    val r = zis.read(buf)
                                    if (r <= 0) break
                                    fos.write(buf, 0, r)
                                }
                            }
                            extractedApks.add(outFile)
                        }
                        zis.closeEntry()
                    }
                }
            } ?: throw IllegalStateException("امکان باز کردن بسته Split APK نیست.")

            if (extractedApks.isEmpty()) {
                throw IllegalStateException("هیچ فایل .apk معتبری داخل $fileName پیدا نشد.")
            }

            val totalBytes = extractedApks.sumOf { it.length() }
            onLog("استخراج ${extractedApks.size} تکه Split APK (حجم کل=$totalBytes بایت)...")

            if (onTargetOtg) {
                val adb = activeAdb ?: throw IllegalStateException("گوشی دوم در حالت ADB متصل نیست.")
                val createOut = adb.shell("pm install-create -r -S $totalBytes", 15000).trim()
                val sessionId = Regex("\\[(\\d+)]").find(createOut)?.groupValues?.getOrNull(1)
                    ?: throw IllegalStateException("ایجاد نشست نصب Split APK ناموفق: $createOut")

                adb.shell("mkdir -p /data/local/tmp/otg_splits", 6000)
                var committed = false
                try {
                    extractedApks.forEachIndexed { i, f ->
                        if (isCancelled()) {
                            throw java.util.concurrent.CancellationException("لغو شد.")
                        }
                        onProgress(i + 1, extractedApks.size)
                        val remote = "/data/local/tmp/otg_splits/${f.name}"
                        adb.pushUri(resolver, Uri.fromFile(f), remote, f.length(), onLog = {}, onProgress = { _, _ -> }, isCancelled = isCancelled)
                        val wrOut = adb.shell("pm install-write -S ${f.length()} $sessionId ${f.name} '$remote'", 30000).trim()
                        onLog("install-write [${i + 1}/${extractedApks.size}]: ${f.name} -> $wrOut")
                        if (wrOut.contains("Failure", ignoreCase = true) || wrOut.contains("Exception", ignoreCase = true)) {
                            throw IllegalStateException("خطای write بسته Split: $wrOut")
                        }
                    }
                    val commitOut = adb.shell("pm install-commit $sessionId", 60000).trim()
                    onLog("pm install-commit: $commitOut")
                    if (!commitOut.contains("Success", ignoreCase = true)) {
                        throw IllegalStateException("خطای نهایی Commit: $commitOut")
                    }
                    committed = true
                    return "نصب Split APK (${extractedApks.size} فایل) روی گوشی دوم کامل شد ✅"
                } finally {
                    if (!committed) {
                        runCatching { adb.shell("pm install-abandon $sessionId", 5000) }
                    }
                    runCatching { adb.shell("rm -rf /data/local/tmp/otg_splits", 5000) }
                }
            } else {
                val createRes = runTargetOrHost(context, false, rootGranted, null, "pm install-create -r -S $totalBytes 2>&1", 15L)
                val sessionId = Regex("\\[(\\d+)]").find(createRes.combined)?.groupValues?.getOrNull(1)
                    ?: throw IllegalStateException("خطای pm install-create (نیازمند Shizuku/Root): ${createRes.combined}")
                val wrScript = buildString {
                    extractedApks.forEachIndexed { i, f ->
                        append("pm install-write -S ").append(f.length()).append(' ').append(sessionId)
                            .append(" '").append(f.name).append("' '").append(f.absolutePath).append("' 2>&1 || exit 1\n")
                        onProgress(i + 1, extractedApks.size)
                    }
                    append("pm install-commit ").append(sessionId).append(" 2>&1\n")
                }
                val finalRes = runTargetOrHost(context, false, rootGranted, null, wrScript, 120L)
                onLog("Host Split Commit:\n${finalRes.combined}")
                if (!finalRes.combined.contains("Success", ignoreCase = true)) {
                    runCatching { runTargetOrHost(context, false, rootGranted, null, "pm install-abandon $sessionId", 5L) }
                    throw IllegalStateException(finalRes.combined.ifBlank { "Commit failed" })
                }
                return "نصب Split APK (${extractedApks.size} فایل) روی این گوشی انجام شد ✅"
            }
        } finally {
            runCatching { stageRoot.deleteRecursively() }
        }
    }

    // =========================================================================
    // 2) SMART DEBLOATER WITH UNDO (NO ROOT NEEDED VIA ADB / SHIZUKU)
    // =========================================================================

    fun listPackagesForDebloat(
        context: Context,
        onTargetOtg: Boolean,
        includeSystem: Boolean,
        filterText: String,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?
    ): List<InstalledPackageItem> {
        val enabledFlag = if (includeSystem) "" else "-3"
        val script = "pm list packages -e $enabledFlag 2>/dev/null | sed 's/^package://' | sort; echo '---DISABLED---'; pm list packages -d $enabledFlag 2>/dev/null | sed 's/^package://' | sort"
        val res = runTargetOrHost(context, onTargetOtg, rootGranted, activeAdb, script, 20L)
        if (!res.isSuccess && res.stdout.isBlank()) throw IllegalStateException(res.stderr.ifBlank { "خطا در خواندن لیست بسته‌ها" })

        val lines = res.stdout.lines()
        val sepIdx = lines.indexOf("---DISABLED---")
        val enabledSet = if (sepIdx >= 0) lines.subList(0, sepIdx) else lines
        val disabledSet = if (sepIdx >= 0 && sepIdx + 1 < lines.size) lines.subList(sepIdx + 1, lines.size) else emptyList()

        val combined = (enabledSet.map { it.trim() to false } + disabledSet.map { it.trim() to true })
            .filter { it.first.isNotBlank() && !it.first.contains(" ") }
            .distinctBy { it.first }
            .map { InstalledPackageItem(it.first, it.second) }

        val q = filterText.trim().lowercase(Locale.US)
        return (if (q.isEmpty()) combined else combined.filter { it.packageName.lowercase(Locale.US).contains(q) })
            .take(120)
    }

    fun debloatPackageSafe(
        context: Context,
        onTargetOtg: Boolean,
        packageName: String,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): String {
        val clean = packageName.trim().replace(Regex("[^A-Za-z0-9._]"), "")
        if (clean.isBlank()) throw IllegalArgumentException("نام پکیج معتبر نیست")
        val script = "OUT=$(pm uninstall -k --user 0 '$clean' 2>&1); echo \"\$OUT\"; case \"\$OUT\" in *Success*) ;; *) pm disable-user --user 0 '$clean' 2>&1 ;; esac"
        val res = runTargetOrHost(context, onTargetOtg, rootGranted, activeAdb, script, 15L)
        onLog("Debloat [$clean]: ${res.combined}")
        if (!res.combined.contains("Success", ignoreCase = true) &&
            !res.combined.contains("new state: disabled", ignoreCase = true) &&
            res.combined.contains("Failure", ignoreCase = true)
        ) {
            throw IllegalStateException("نتیجه حذف [$clean]: ${res.combined}")
        }
        return "پکیج $clean برای کاربر فعلی غیرفعال/حذف شد ✅"
    }

    fun restoreDebloatedPackage(
        context: Context,
        onTargetOtg: Boolean,
        packageName: String,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): String {
        val clean = packageName.trim().replace(Regex("[^A-Za-z0-9._]"), "")
        if (clean.isBlank()) throw IllegalArgumentException("نام پکیج معتبر نیست")
        val script = "cmd package install-existing '$clean' 2>&1; pm enable '$clean' 2>&1"
        val res = runTargetOrHost(context, onTargetOtg, rootGranted, activeAdb, script, 15L)
        onLog("Undo Debloat [$clean]: ${res.combined}")
        return "بازگردانی پکیج $clean انجام شد ✅"
    }

    // =========================================================================
    // 3) SAMSUNG KNOX / KG INSPECTOR + RUNTIME SPOOF (0x1 -> 0x0 IN OS)
    // =========================================================================

    fun inspectKnoxState(
        context: Context,
        onTargetOtg: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?
    ): KnoxDiagnosticReport {
        val script = buildString {
            append("echo \"WBIT=\$(getprop ro.boot.warranty_bit)\"; ")
            append("echo \"RWBIT=\$(getprop ro.warranty_bit)\"; ")
            append("echo \"KG=\$(getprop ro.boot.kg.state)\"; ")
            append("echo \"LOCKED=\$(getprop ro.boot.flash.locked)\"; ")
            append("echo \"VBOOT=\$(getprop ro.boot.verifiedbootstate)\"; ")
            append("echo \"VBM=\$(getprop ro.boot.vbmeta.device_state)\"; ")
            append("if which resetprop >/dev/null 2>&1 || [ -x /data/adb/magisk/resetprop ]; then echo RP=1; else echo RP=0; fi; ")
            append("if [ -f /data/adb/service.d/99_otg_knox_spoof.sh ]; then echo SP=1; else echo SP=0; fi")
        }
        val res = runTargetOrHost(context, onTargetOtg, rootGranted, activeAdb, script, 12L)
        val out = res.stdout

        fun pick(k: String): String =
            out.lineSequence().firstOrNull { it.startsWith("$k=") }?.removePrefix("$k=")?.trim().orEmpty()

        val wBit = pick("WBIT").ifBlank { pick("RWBIT") }.ifBlank { "unknown" }
        val kg = pick("KG").ifBlank { "none / clean" }
        val locked = pick("LOCKED").ifBlank { "?" }
        val vboot = pick("VBOOT").ifBlank { "?" }
        val vbm = pick("VBM").ifBlank { "?" }
        val hasRp = pick("RP") == "1"
        val hasSp = pick("SP") == "1"

        return KnoxDiagnosticReport(
            warrantyBit = wBit,
            kgState = kg,
            bootloaderLocked = locked,
            verifiedBootState = vboot,
            vbmetaState = vbm,
            spoofScriptInstalled = hasSp,
            hasResetprop = hasRp,
            rawDetails = "warranty_bit=$wBit | kg.state=$kg | flash.locked=$locked | verifiedboot=$vboot | vbmeta=$vbm | resetprop=$hasRp | persistentSpoof=$hasSp"
        )
    }

    fun applyKnoxRuntimeSpoof0x0(
        context: Context,
        onTargetOtg: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        persistOnBoot: Boolean,
        onLog: (String) -> Unit
    ): String {
        val spoofCore = """
            RP_BIN="${'$'}(which resetprop 2>/dev/null || echo /data/adb/magisk/resetprop)"
            if [ ! -x "${'$'}RP_BIN" ]; then
              echo "NO_RESETPROP"
              exit 1
            fi
            "${'$'}RP_BIN" ro.boot.warranty_bit 0
            "${'$'}RP_BIN" ro.warranty_bit 0
            "${'$'}RP_BIN" ro.boot.flash.locked 1
            "${'$'}RP_BIN" ro.boot.verifiedbootstate green
            "${'$'}RP_BIN" ro.boot.vbmeta.device_state locked
            "${'$'}RP_BIN" ro.boot.veritymode enforcing
            "${'$'}RP_BIN" ro.secure 1
            "${'$'}RP_BIN" ro.debuggable 0
        """.trimIndent()

        val fullScript = buildString {
            append(spoofCore).append('\n')
            if (persistOnBoot) {
                append("mkdir -p /data/adb/service.d 2>/dev/null || true\n")
                append("cat <<'EOF' > /data/adb/service.d/99_otg_knox_spoof.sh\n")
                append("#!/system/bin/sh\n")
                append("sleep 5\n")
                append("RP=\"\$(which resetprop 2>/dev/null || echo /data/adb/magisk/resetprop)\"\n")
                append("[ -x \"\$RP\" ] || exit 0\n")
                append("\"\$RP\" ro.boot.warranty_bit 0\n")
                append("\"\$RP\" ro.warranty_bit 0\n")
                append("\"\$RP\" ro.boot.flash.locked 1\n")
                append("\"\$RP\" ro.boot.verifiedbootstate green\n")
                append("\"\$RP\" ro.boot.vbmeta.device_state locked\n")
                append("\"\$RP\" ro.boot.veritymode enforcing\n")
                append("\"\$RP\" ro.secure 1\n")
                append("\"\$RP\" ro.debuggable 0\n")
                append("EOF\n")
                append("chmod 0755 /data/adb/service.d/99_otg_knox_spoof.sh\n")
            }
            append("echo \"AFTER_WBIT=\$(getprop ro.boot.warranty_bit)|\$(getprop ro.warranty_bit)\"\n")
            append("echo KNOX_SPOOF_OK\n")
        }

        val execCmd = if (onTargetOtg) "su -c " + "'" + fullScript.replace("'", "'\"'\"'") + "'" else fullScript
        val res = if (onTargetOtg) {
            val adb = activeAdb ?: throw IllegalStateException("گوشی دوم در حالت ADB متصل نیست.")
            ShellExecResult(0, adb.shell(execCmd, 15000), "")
        } else {
            val shizuku = ShizukuEngine.readPassiveStatus(context)
            val useSui = !rootGranted && shizuku.isRootMode
            if (!rootGranted && !useSui) throw IllegalStateException("برای تغییر پراپرتی‌های هسته Knox نیاز به Root (Magisk / KernelSU) است.")
            RootEngine.execPrivileged(context, useSui, fullScript, 15L)
        }

        onLog("Knox Software Runtime Spoof (0x1 -> 0x0):\n${res.combined}")
        if (res.combined.contains("NO_RESETPROP")) {
            throw IllegalStateException("ابزار resetprop یافت نشد — گوشی باید با Magisk، KernelSU یا APatch روت شده باشد.")
        }
        if (!res.combined.contains("KNOX_SPOOF_OK")) {
            throw IllegalStateException("اجرای Spoof با دسترسی روت انجام نشد؛ مطمئن شوید مجوز su داده شده است.")
        }
        return "وضعیت Knox سیستمی (OS Runtime) با resetprop روی 0x0 تنظیم شد" +
            (if (persistOnBoot) " و در سرویس بوت Magisk ذخیره گردید ✅" else " ✅")
    }

    fun revertKnoxSpoof(
        context: Context,
        onTargetOtg: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): String {
        val script = buildString {
            append("rm -f /data/adb/service.d/99_otg_knox_spoof.sh 2>/dev/null || true; ")
            append("RP=\$(which resetprop 2>/dev/null || echo /data/adb/magisk/resetprop); ")
            append("if [ -x \"\$RP\" ]; then \"\$RP\" ro.boot.warranty_bit 1; \"\$RP\" ro.warranty_bit 1; fi; ")
            append("echo REVERT_KNOX_OK")
        }
        val execCmd = if (onTargetOtg) "su -c " + "'" + script.replace("'", "'\"'\"'") + "'" else script
        val res = if (onTargetOtg) {
            val adb = activeAdb ?: throw IllegalStateException("گوشی دوم در حالت ADB متصل نیست.")
            ShellExecResult(0, adb.shell(execCmd, 10000), "")
        } else {
            val shizuku = ShizukuEngine.readPassiveStatus(context)
            RootEngine.execPrivileged(context, !rootGranted && shizuku.isRootMode, script, 10L)
        }
        onLog("Revert Knox Spoof: ${res.combined}")
        return "اسکریپت Spoof حذف شد و حالت واقعی برگشت (برای اعمال کامل بوت یک بار ریبوت کنید) ✅"
    }
}
