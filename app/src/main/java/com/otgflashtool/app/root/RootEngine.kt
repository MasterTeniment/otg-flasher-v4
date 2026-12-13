package com.otgflashtool.app.root

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import com.otgflashtool.app.shizuku.ShizukuEngine
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class RootStatusInfo(
    val optInEnabled: Boolean = false,
    val checked: Boolean = false,
    val isGranted: Boolean = false,
    val suManager: String = "",
    val suVersion: String = "",
    val activeSlot: String = "",
    val selinuxMode: String = "",
    val isAbDevice: Boolean = false,
    val dynamicPartitions: Boolean = false,
    val bootBlockPath: String = "",
    val initBootBlockPath: String = "",
    val recoveryBlockPath: String = "",
    val vendorBootBlockPath: String = "",
    val hostHasAdbBin: Boolean = false,
    val hostHasFastbootBin: Boolean = false,
    val errorDetail: String = ""
)

enum class QueueItemType(val labelFa: String, val labelEn: String, val defaultPartition: String) {
    ZIP_INSTALL("فایل فلش‌شدنی (ZIP/APK)", "Flashable ZIP / APK", "zip"),
    IMG_BOOT("پارتیشن Boot (کرنل)", "Boot Image (boot)", "boot"),
    IMG_INIT_BOOT("پارتیشن Init Boot", "Init Boot (Android 13+)", "init_boot"),
    IMG_RECOVERY("پارتیشن Recovery", "Recovery Image (recovery)", "recovery"),
    IMG_VENDOR_BOOT("پارتیشن Vendor Boot", "Vendor Boot (vendor_boot)", "vendor_boot"),
    IMG_DTBO("پارتیشن DTBO", "DTBO Image (dtbo)", "dtbo"),
    IMG_VBMETA("پارتیشن VBMeta", "VBMeta Image (vbmeta)", "vbmeta");

    val isZipPackage: Boolean get() = this == ZIP_INSTALL
}

enum class MultiFlashTargetMode {
    HOST_ROOTED,
    TARGET_OTG
}

enum class PostQueueRebootAction {
    NONE,
    SYSTEM,
    RECOVERY,
    BOOTLOADER
}

data class MultiFlashQueueItem(
    val id: String,
    val uri: Uri,
    val name: String,
    val size: Long,
    val type: QueueItemType,
    val enabled: Boolean = true
)

data class ShellExecResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String
) {
    val isSuccess: Boolean get() = exitCode == 0
    val combined: String
        get() = listOf(stdout.trim(), stderr.trim()).filter { it.isNotEmpty() }.joinToString("\n")
}

object RootEngine {

    fun classifyQueueFile(fileName: String): QueueItemType {
        val lower = fileName.lowercase(Locale.US)
        return when {
            lower.endsWith(".zip") || lower.endsWith(".apk") -> QueueItemType.ZIP_INSTALL
            lower.contains("init_boot") -> QueueItemType.IMG_INIT_BOOT
            lower.contains("vendor_boot") -> QueueItemType.IMG_VENDOR_BOOT
            lower.contains("recovery") || lower.contains("twrp") ||
                lower.contains("orangefox") || lower.contains("pbrp") ||
                lower.contains("shrp") -> QueueItemType.IMG_RECOVERY
            lower.contains("dtbo") -> QueueItemType.IMG_DTBO
            lower.contains("vbmeta") -> QueueItemType.IMG_VBMETA
            else -> QueueItemType.IMG_BOOT
        }
    }

    /**
     * Executes a shell script via `su`. NEVER called automatically on app launch;
     * callers must verify that the user has opted in to Root features.
     */
    fun execSu(script: String, timeoutSec: Long = 60L): ShellExecResult {
        val process = ProcessBuilder("su", "-c", "sh")
            .redirectErrorStream(false)
            .start()
        return try {
            process.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(script)
                writer.newLine()
                writer.write("exit\n")
                writer.flush()
            }
            val finished = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                process.waitFor(timeoutSec, TimeUnit.SECONDS)
            } else {
                process.waitFor()
                true
            }
            if (!finished) {
                process.destroy()
                return ShellExecResult(-1, "", "Timeout waiting for root shell (${timeoutSec}s)")
            }
            val out = process.inputStream.bufferedReader(Charsets.UTF_8).readText()
            val err = process.errorStream.bufferedReader(Charsets.UTF_8).readText()
            ShellExecResult(process.exitValue(), out, err)
        } catch (t: Throwable) {
            runCatching { process.destroy() }
            ShellExecResult(-1, "", t.message ?: t::class.java.simpleName)
        }
    }

    /**
     * Executes via `su` when Root Opt-In is active, or delegates to Shizuku (Sui / Root uid=0)
     * when `useShizukuRoot` is enabled and `su` is not directly used.
     */
    fun execPrivileged(
        context: Context?,
        useShizukuRoot: Boolean,
        script: String,
        timeoutSec: Long = 60L
    ): ShellExecResult {
        if (useShizukuRoot && context != null) {
            return ShizukuEngine.execShell(context, script, timeoutSec)
        }
        return execSu(script, timeoutSec)
    }

    /**
     * Opt-in probe triggered explicitly by user action.
     * Collects root provider (Magisk / KernelSU / APatch), active slot, SELinux and block paths.
     */
    fun probeRootStatus(optInEnabled: Boolean, onLog: (String) -> Unit): RootStatusInfo {
        if (!optInEnabled) {
            return RootStatusInfo(optInEnabled = false, checked = false, isGranted = false)
        }
        val probeScript = """
            ID_VAL=${'$'}(id -u 2>/dev/null || echo 2000)
            echo "UID=${'$'}ID_VAL"
            SLOT=${'$'}(getprop ro.boot.slot_suffix 2>/dev/null || true)
            echo "SLOT=${'$'}SLOT"
            AB=${'$'}(getprop ro.build.ab_update 2>/dev/null || true)
            echo "AB=${'$'}AB"
            DYN=${'$'}(getprop ro.boot.dynamic_partitions 2>/dev/null || true)
            echo "DYN=${'$'}DYN"
            SE=${'$'}(getenforce 2>/dev/null || echo unknown)
            echo "SE=${'$'}SE"
            SUV=${'$'}(su -v 2>/dev/null || true)
            echo "SUV=${'$'}SUV"
            MVER=${'$'}(magisk -v 2>/dev/null || true)
            echo "MVER=${'$'}MVER"
            KSU=${'$'}(/data/adb/ksud -V 2>/dev/null || getprop ro.kernel.version 2>/dev/null || true)
            echo "KSU=${'$'}KSU"
            APATCH=${'$'}(/data/adb/apd -V 2>/dev/null || true)
            echo "APATCH=${'$'}APATCH"
            find_part() {
              NAME=${'$'}1
              for p in \
                "/dev/block/bootdevice/by-name/${'$'}NAME${'$'}SLOT" \
                "/dev/block/bootdevice/by-name/${'$'}NAME" \
                "/dev/block/by-name/${'$'}NAME${'$'}SLOT" \
                "/dev/block/by-name/${'$'}NAME" \
                /dev/block/platform/*/by-name/"${'$'}NAME${'$'}SLOT" \
                /dev/block/platform/*/by-name/"${'$'}NAME" \
                /dev/block/platform/*/*/by-name/"${'$'}NAME${'$'}SLOT" \
                /dev/block/platform/*/*/by-name/"${'$'}NAME"; do
                if [ -e "${'$'}p" ]; then
                  echo "${'$'}p"
                  return
                fi
              done
            }
            echo "P_BOOT=${'$'}(find_part boot)"
            echo "P_INIT=${'$'}(find_part init_boot)"
            echo "P_REC=${'$'}(find_part recovery)"
            echo "P_VBOOT=${'$'}(find_part vendor_boot)"
            if command -v adb >/dev/null 2>&1 || [ -x /data/data/com.termux/files/usr/bin/adb ]; then echo "HAS_ADB=1"; else echo "HAS_ADB=0"; fi
            if command -v fastboot >/dev/null 2>&1 || [ -x /data/data/com.termux/files/usr/bin/fastboot ]; then echo "HAS_FB=1"; else echo "HAS_FB=0"; fi
        """.trimIndent()

        val res = execSu(probeScript, timeoutSec = 15L)
        if (!res.isSuccess && res.stdout.isBlank()) {
            val err = res.stderr.ifBlank { "Root access denied or `su` binary not installed." }
            onLog("بررسی اختیاری روت ناموفق بود: $err")
            return RootStatusInfo(
                optInEnabled = true,
                checked = true,
                isGranted = false,
                errorDetail = err
            )
        }

        val map = mutableMapOf<String, String>()
        res.stdout.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
            }
        }
        val uidOk = map["UID"] == "0"
        if (!uidOk) {
            val err = res.stderr.ifBlank { "uid=${map["UID"] ?: "?"} (مجوز Superuser تایید نشد)" }
            onLog("مجوز روت تایید نشد: $err")
            return RootStatusInfo(
                optInEnabled = true,
                checked = true,
                isGranted = false,
                errorDetail = err
            )
        }

        val suv = map["SUV"].orEmpty()
        val mver = map["MVER"].orEmpty()
        val apatch = map["APATCH"].orEmpty()
        val manager = when {
            apatch.isNotBlank() || suv.contains("APatch", ignoreCase = true) -> "APatch"
            suv.contains("KernelSU", ignoreCase = true) -> "KernelSU"
            mver.isNotBlank() || suv.contains("MAGISK", ignoreCase = true) -> "Magisk"
            else -> "Root (su)"
        }
        val ver = when {
            mver.isNotBlank() -> mver
            apatch.isNotBlank() -> apatch
            suv.isNotBlank() -> suv
            else -> "uid=0"
        }
        val slot = map["SLOT"].orEmpty()
        val isAb = map["AB"].equals("true", ignoreCase = true) || slot.isNotBlank()
        val dyn = map["DYN"].equals("true", ignoreCase = true)
        val info = RootStatusInfo(
            optInEnabled = true,
            checked = true,
            isGranted = true,
            suManager = manager,
            suVersion = ver,
            activeSlot = slot,
            selinuxMode = map["SE"].orEmpty(),
            isAbDevice = isAb,
            dynamicPartitions = dyn,
            bootBlockPath = map["P_BOOT"].orEmpty(),
            initBootBlockPath = map["P_INIT"].orEmpty(),
            recoveryBlockPath = map["P_REC"].orEmpty(),
            vendorBootBlockPath = map["P_VBOOT"].orEmpty(),
            hostHasAdbBin = map["HAS_ADB"] == "1",
            hostHasFastbootBin = map["HAS_FB"] == "1"
        )
        onLog(
            "دسترسی روت فعال شد ✅ ($manager $ver · slot=${slot.ifBlank { "A-only" }} · " +
                "SELinux=${info.selinuxMode} · boot=${info.bootBlockPath.ifBlank { "?" }})"
        )
        return info
    }

    /**
     * Resolves a partition block device path on the rooted host device (e.g., boot, recovery, init_boot).
     */
    fun resolveHostPartitionBlock(
        partition: String,
        activeSlot: String,
        context: Context? = null,
        useShizukuRoot: Boolean = false
    ): String? {
        val clean = partition.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "")
        if (clean.isBlank()) return null
        val script = """
            SLOT="${'$'}(getprop ro.boot.slot_suffix 2>/dev/null || echo '$activeSlot')"
            for p in \
              "/dev/block/bootdevice/by-name/${clean}${'$'}SLOT" \
              "/dev/block/bootdevice/by-name/$clean" \
              "/dev/block/by-name/${clean}${'$'}SLOT" \
              "/dev/block/by-name/$clean" \
              /dev/block/platform/*/by-name/"${clean}${'$'}SLOT" \
              /dev/block/platform/*/by-name/"$clean" \
              /dev/block/platform/*/*/by-name/"${clean}${'$'}SLOT" \
              /dev/block/platform/*/*/by-name/"$clean"; do
              if [ -e "${'$'}p" ]; then
                echo "${'$'}p"
                exit 0
              fi
            done
        """.trimIndent()
        val res = execPrivileged(context, useShizukuRoot, script, timeoutSec = 10L)
        return res.stdout.lineSequence().firstOrNull { it.startsWith("/dev/block/") }?.trim()
    }

    /**
     * Backs up key host partitions (`boot`, `init_boot`, `recovery`, `vendor_boot`) via `dd`
     * into `/sdcard/OTGFlashTool/Backups/<timestamp>/`.
     */
    fun backupHostPartitions(
        partitions: List<String>,
        activeSlot: String,
        onLog: (String) -> Unit,
        context: Context? = null,
        useShizukuRoot: Boolean = false
    ): String {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val backupDir = "/sdcard/OTGFlashTool/Backups/${Build.DEVICE}_$ts"
        val backedUp = mutableListOf<String>()
        execPrivileged(context, useShizukuRoot, "mkdir -p '$backupDir'", 10L)
        for (part in partitions.distinct()) {
            val block = resolveHostPartitionBlock(part, activeSlot, context, useShizukuRoot) ?: continue
            val outFile = "$backupDir/$part.img"
            onLog("بکاپ‌گیری از پارتیشن $part ($block)...")
            val res = execPrivileged(context, useShizukuRoot, "dd if='$block' of='$outFile' bs=4096 && sync", timeoutSec = 120L)
            if (res.isSuccess) {
                backedUp.add(part)
                onLog("بکاپ $part ذخیره شد: $outFile ✅")
            } else {
                onLog("هشدار بکاپ $part: ${res.combined}")
            }
        }
        if (backedUp.isEmpty()) {
            throw IllegalStateException("هیچ پارتیشن قابل بکاپ‌گیری روی گوشی روت‌شده یافت نشد.")
        }
        return "$backupDir (${backedUp.joinToString(", ")})"
    }

    /**
     * Frees locked USB / MTP / ADB host interfaces or triggers sysfs/USB host diagnostic on a rooted or Shizuku host.
     */
    fun resetHostUsbOtgWithRoot(
        onLog: (String) -> Unit,
        context: Context? = null,
        useShizukuRoot: Boolean = false
    ): String {
        val script = """
            echo "=== USB Host /dev/bus/usb ==="
            ls -l /dev/bus/usb/*/* 2>/dev/null | head -n 20 || true
            echo "=== Kernel USB OTG Host Drivers ==="
            lsusb 2>/dev/null || cat /sys/kernel/debug/usb/devices 2>/dev/null | grep -E '^(T:|P:|S:|I:)' | head -n 30 || true
            chmod 666 /dev/bus/usb/*/* 2>/dev/null || true
            echo "USB_PERMS_REFRESHED=1"
        """.trimIndent()
        val res = execPrivileged(context, useShizukuRoot, script, timeoutSec = 15L)
        val out = res.combined.ifBlank { "No kernel USB details reported" }
        onLog("تشخیص و آزادسازی پورت USB OTG:\n$out")
        return out
    }

    /**
     * Executes Flashify-style Multi-File Queue directly on the Rooted / Shizuku-Root Host Phone!
     * - `.img` entries: copied cleanly via ContentResolver -> validated against block size -> flashed via `dd bs=4096 conv=fsync`
     * - `.zip` / `.apk` entries: staged to `/sdcard/OTGFlashTool/Queue` & `/cache/recovery/otg_queue`
     *   and queued in exact order inside `/cache/recovery/openrecoveryscript` for automatic sequential recovery install!
     */
    fun executeHostMultiQueue(
        context: Context,
        items: List<MultiFlashQueueItem>,
        activeSlot: String,
        createAutoBackup: Boolean,
        wipeCacheAfterZips: Boolean,
        postReboot: PostQueueRebootAction,
        onLog: (String) -> Unit,
        onProgress: (Float, String) -> Unit,
        useShizukuRoot: Boolean = false
    ): String {
        val enabledItems = items.filter { it.enabled }
        if (enabledItems.isEmpty()) {
            throw IllegalStateException("هیچ فایلی در صف فلش تیک نخورده است.")
        }
        val probe = execPrivileged(context, useShizukuRoot, "id -u", 10L)
        if (!probe.isSuccess || probe.stdout.trim() != "0") {
            throw IllegalStateException("دسترسی روت (uid=0) از طریق su یا Shizuku فعال نیست؛ ابتدا روت یا Shizuku Root/Sui را فعال کنید.")
        }

        val imgItems = enabledItems.filter { !it.type.isZipPackage }
        val zipItems = enabledItems.filter { it.type.isZipPackage }

        if (createAutoBackup && imgItems.isNotEmpty()) {
            onProgress(0.05f, "بکاپ‌گیری خودکار قبل از فلش...")
            runCatching {
                backupHostPartitions(imgItems.map { it.type.defaultPartition }, activeSlot, onLog, context, useShizukuRoot)
            }.onFailure { err ->
                onLog("هشدار بکاپ‌گیری: ${err.message}")
            }
        }

        val resolver: ContentResolver = context.contentResolver
        val stageDir = File(context.cacheDir, "root_flash_stage").apply { mkdirs() }
        val totalCount = enabledItems.size
        var doneCount = 0

        // 1) Flash all selected partition images (.img) via dd
        for (item in imgItems) {
            val partName = item.type.defaultPartition
            val block = resolveHostPartitionBlock(partName, activeSlot, context, useShizukuRoot)
                ?: throw IllegalStateException("مسیر پارتیشن $partName روی این گوشی پیدا نشد.")

            onProgress(doneCount.toFloat() / totalCount, "کپی موقت ${item.name}...")
            val stagedFile = File(stageDir, "stage_${partName}.img")
            try {
                copyUriToFile(resolver, item.uri, stagedFile)
                if (stagedFile.length() <= 0L) {
                    throw IllegalStateException("فایل ${item.name} خالی است.")
                }
                // Guard against flashing ZIP/TAR/LZ4 directly to raw block partition
                val hdr = stagedFile.inputStream().use { inp ->
                    ByteArray(16).also { inp.read(it) }
                }
                if (hdr.size >= 4 && hdr[0] == 0x50.toByte() && hdr[1] == 0x4B.toByte() &&
                    hdr[2] == 0x03.toByte() && hdr[3] == 0x04.toByte()
                ) {
                    throw IllegalStateException("فایل ${item.name} یک ZIP است، نه فایل خام .img! نوع آن را به ZIP تغییر دهید.")
                }

                val sizeCheck = execPrivileged(
                    context,
                    useShizukuRoot,
                    "BLK=${'$'}(blockdev --getsize64 '$block' 2>/dev/null || echo 0); " +
                        "IMG=${'$'}(wc -c < '${stagedFile.absolutePath}' 2>/dev/null || echo 0); " +
                        "echo \"${'$'}BLK|${'$'}IMG\"",
                    10L
                ).stdout.trim().split("|")
                val blkSize = sizeCheck.getOrNull(0)?.toLongOrNull() ?: 0L
                val imgSize = sizeCheck.getOrNull(1)?.toLongOrNull() ?: stagedFile.length()
                if (blkSize > 0L && imgSize > blkSize) {
                    throw IllegalStateException(
                        "حجم ${item.name} (${imgSize / 1024} KB) از ظرفیت پارتیشن $partName (${blkSize / 1024} KB) بیشتر است!"
                    )
                }

                onLog("در حال فلش ${item.name} روی $block (${imgSize / 1024} KB)...")
                onProgress((doneCount + 0.5f) / totalCount, "فلش $partName...")
                val ddRes = execPrivileged(
                    context,
                    useShizukuRoot,
                    "dd if='${stagedFile.absolutePath}' of='$block' bs=4096 conv=fsync && sync",
                    timeoutSec = 120L
                )
                if (!ddRes.isSuccess) {
                    throw IllegalStateException("خطا در فلش $partName: ${ddRes.combined}")
                }
                onLog("فلش پارتیشن $partName از ${item.name} با موفقیت انجام شد ✅")
                doneCount++
                onProgress(doneCount.toFloat() / totalCount, "$partName کامل شد")
            } finally {
                runCatching { stagedFile.delete() }
            }
        }

        // 2) Stage multiple ZIP / APK files into ordered OpenRecoveryScript for TWRP / OrangeFox
        val orsLines = mutableListOf<String>()
        if (zipItems.isNotEmpty()) {
            val remoteQueueDir = "/data/media/0/OTGFlashTool/Queue"
            val fallbackQueueDir = "/cache/recovery/otg_queue"
            val chooseDirScript = """
                if mkdir -p '$remoteQueueDir' 2>/dev/null && touch '$remoteQueueDir/.w' 2>/dev/null; then
                  rm -f '$remoteQueueDir/.w'
                  echo "$remoteQueueDir"
                elif mkdir -p '$fallbackQueueDir' 2>/dev/null && touch '$fallbackQueueDir/.w' 2>/dev/null; then
                  rm -f '$fallbackQueueDir/.w'
                  echo "$fallbackQueueDir"
                else
                  mkdir -p /data/local/tmp/otg_queue && echo "/data/local/tmp/otg_queue"
                fi
            """.trimIndent()
            val targetDir = execPrivileged(context, useShizukuRoot, chooseDirScript, 10L).stdout.trim().ifBlank { remoteQueueDir }
            execPrivileged(context, useShizukuRoot, "rm -f '$targetDir'/* 2>/dev/null || true", 10L)

            for ((idx, zItem) in zipItems.withIndex()) {
                val cleanName = "%02d_%s".format(Locale.US, idx + 1, zItem.name.replace(Regex("[^A-Za-z0-9._\\-]"), "_"))
                val localTemp = File(stageDir, cleanName)
                val destPath = "$targetDir/$cleanName"
                onProgress(doneCount.toFloat() / totalCount, "آماده‌سازی صف ZIP: ${zItem.name}...")
                try {
                    copyUriToFile(resolver, zItem.uri, localTemp)
                    val cpRes = execPrivileged(
                        context,
                        useShizukuRoot,
                        "cp -f '${localTemp.absolutePath}' '$destPath' && chmod 644 '$destPath' && sync",
                        timeoutSec = 120L
                    )
                    if (!cpRes.isSuccess) {
                        throw IllegalStateException("خطا در انتقال ${zItem.name} به $destPath: ${cpRes.combined}")
                    }
                    // For OpenRecoveryScript inside TWRP/OrangeFox, /sdcard/ is mounted faster than /data/media/0/ if encrypted
                    val orsPath = if (destPath.startsWith("/data/media/0/")) {
                        "/sdcard/${destPath.removePrefix("/data/media/0/")}"
                    } else {
                        destPath
                    }
                    orsLines.add("install $orsPath")
                    onLog("ZIP #${idx + 1} به صف OpenRecoveryScript اضافه شد: $orsPath ✅")
                    doneCount++
                    onProgress(doneCount.toFloat() / totalCount, "${zItem.name} آماده شد")
                } finally {
                    runCatching { localTemp.delete() }
                }
            }

            if (wipeCacheAfterZips) {
                orsLines.add("wipe cache")
                orsLines.add("wipe dalvik")
            }

            val orsTemp = File(stageDir, "openrecoveryscript")
            orsTemp.writeText(orsLines.joinToString("\n") + "\n", Charsets.UTF_8)
            val installOrsRes = execPrivileged(
                context,
                useShizukuRoot,
                "mkdir -p /cache/recovery && cp -f '${orsTemp.absolutePath}' /cache/recovery/openrecoveryscript && chmod 644 /cache/recovery/openrecoveryscript && sync",
                15L
            )
            runCatching { orsTemp.delete() }
            if (!installOrsRes.isSuccess) {
                throw IllegalStateException("امکان نوشتن /cache/recovery/openrecoveryscript وجود نداشت: ${installOrsRes.combined}")
            }
            onLog("اسکریپت خودکار نصب چندگانه (/cache/recovery/openrecoveryscript) با ${zipItems.size} فایل ZIP ثبت شد ✅")
        }

        // 3) Post-queue reboot if requested
        when (postReboot) {
            PostQueueRebootAction.RECOVERY -> {
                onLog("در حال ریبوت گوشی به ریکاوری کاستوم برای اجرای صف...")
                execPrivileged(context, useShizukuRoot, "sync && reboot recovery", 10L)
            }
            PostQueueRebootAction.BOOTLOADER -> {
                onLog("در حال ریبوت گوشی به Bootloader / Fastboot...")
                execPrivileged(context, useShizukuRoot, "sync && reboot bootloader", 10L)
            }
            PostQueueRebootAction.SYSTEM -> {
                if (zipItems.isEmpty()) {
                    onLog("در حال ریبوت سیستم...")
                    execPrivileged(context, useShizukuRoot, "sync && reboot", 10L)
                } else {
                    onLog("چون صف ZIP آماده است، ریبوت به ریکاوری اولویت دارد (از دکمه ریبوت ریکاوری استفاده کنید).")
                }
            }
            PostQueueRebootAction.NONE -> Unit
        }

        return buildString {
            if (imgItems.isNotEmpty()) append("${imgItems.size} ایمیج فلش شد ✅ ")
            if (zipItems.isNotEmpty()) append("${zipItems.size} فایل ZIP در صف OpenRecoveryScript آماده شد (ریبوت به ریکاوری = نصب خودکار پشت‌سرهم)")
        }.trim()
    }

    private fun copyUriToFile(resolver: ContentResolver, uri: Uri, dest: File) {
        resolver.openInputStream(uri)?.use { inp ->
            dest.outputStream().use { out ->
                val buf = ByteArray(128 * 1024)
                while (true) {
                    val r = inp.read(buf)
                    if (r <= 0) break
                    out.write(buf, 0, r)
                }
                out.flush()
            }
        } ?: throw IllegalStateException("امکان خواندن فایل انتخاب‌شده وجود ندارد.")
    }
}
