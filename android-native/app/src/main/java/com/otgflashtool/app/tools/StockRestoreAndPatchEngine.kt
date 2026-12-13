package com.otgflashtool.app.tools

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.otgflashtool.app.root.RootEngine
import com.otgflashtool.app.root.RootStatusInfo
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.lz4.FramedLZ4CompressorInputStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.concurrent.CancellationException
import java.util.zip.ZipInputStream

enum class StockPackageKind(val labelFa: String, val labelEn: String) {
    SAMSUNG_AP_TAR("فایل AP رسمی سامسونگ (.tar/.md5)", "Samsung Official AP (.tar/.md5)"),
    SAMSUNG_MAGISK_PATCHED_TAR("فایل AP پچ‌شده Magisk/KSU", "Magisk-Patched AP Tarball"),
    SAMSUNG_BL_CP_CSC("فایل پکیج سامسونگ (BL / CP / CSC)", "Samsung Odin Package (BL/CP/CSC)"),
    RECOVERY_STOCK_ZIP("فایل رام رسمی ZIP (ریکـاوری / OTA)", "Stock ROM / OTA ZIP"),
    RAW_BOOT_OR_INIT_BOOT("ایمیج خام Boot / Init_Boot", "Raw Boot / Init_Boot Image"),
    UNKNOWN("پکیج عمومی رام / بوت", "General Firmware Package")
}

data class StockPackageInspectSummary(
    val fileName: String,
    val sizeBytes: Long,
    val kind: StockPackageKind,
    val hasBootImg: Boolean,
    val hasInitBootImg: Boolean,
    val isLz4Compressed: Boolean,
    val isHomeCsc: Boolean,
    val requiresUnlockedBootloader: Boolean,
    val summaryFa: String,
    val summaryEn: String
)

data class ExtractedBootTarResult(
    val outputUriString: String,
    val outputFileName: String,
    val savedPathLabel: String,
    val outputSizeBytes: Long,
    val extractedEntries: List<String>
)

data class HostRootRestoreProbe(
    val rootGranted: Boolean,
    val suManager: String,
    val suVersion: String,
    val isAbDevice: Boolean,
    val activeSlot: String,
    val bootBlockPath: String,
    val initBootBlockPath: String,
    val vbmetaBlockPath: String,
    val magiskBackupsFound: List<String>,
    val moduleCount: Int,
    val verifiedBootState: String,
    val bootloaderLockHint: String,
    val summaryFa: String,
    val summaryEn: String
)

object StockRestoreAndPatchEngine {

    private val ANDROID_BOOT_MAGIC = "ANDROID!".toByteArray(Charsets.US_ASCII)

    fun inspectTargetStockPackage(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        fileSize: Long
    ): StockPackageInspectSummary {
        val lower = fileName.lowercase(Locale.US)
        val isTarLike = lower.endsWith(".tar") || lower.endsWith(".tar.md5") || lower.endsWith(".md5")
        val isZip = lower.endsWith(".zip")
        val isRawImg = lower.endsWith(".img") || lower.endsWith(".img.lz4")

        var hasBoot = false
        var hasInitBoot = false
        var isLz4 = lower.endsWith(".lz4")
        val isPatchedName = lower.contains("magisk_patched") || lower.contains("ksu_patched") || lower.contains("apatch_patched")
        val isHomeCsc = lower.startsWith("home_csc") || lower.contains("_home_csc")
        val isCleanCsc = !isHomeCsc && (lower.startsWith("csc_") || lower.contains("_csc_"))

        if (isTarLike) {
            runCatching {
                resolver.openInputStream(uri)?.use { raw ->
                    TarArchiveInputStream(BufferedInputStream(raw, 64 * 1024)).use { tis ->
                        while (true) {
                            val entry = tis.nextTarEntry ?: break
                            if (entry.isDirectory) continue
                            val base = entry.name.substringAfterLast('/').lowercase(Locale.US)
                            when (base) {
                                "boot.img" -> hasBoot = true
                                "boot.img.lz4" -> {
                                    hasBoot = true
                                    isLz4 = true
                                }
                                "init_boot.img" -> hasInitBoot = true
                                "init_boot.img.lz4" -> {
                                    hasInitBoot = true
                                    isLz4 = true
                                }
                            }
                        }
                    }
                }
            }
        } else if (isZip) {
            runCatching {
                resolver.openInputStream(uri)?.use { raw ->
                    ZipInputStream(BufferedInputStream(raw, 64 * 1024)).use { zis ->
                        var scanned = 0
                        while (scanned < 64) {
                            val e = zis.nextEntry ?: break
                            val n = e.name.lowercase(Locale.US)
                            if (n == "boot.img" || n.endsWith("/boot.img")) hasBoot = true
                            if (n == "init_boot.img" || n.endsWith("/init_boot.img")) hasInitBoot = true
                            scanned++
                        }
                    }
                }
            }
        } else if (isRawImg) {
            hasBoot = lower.contains("boot") && !lower.contains("init_boot") && !lower.contains("vendor_boot")
            hasInitBoot = lower.contains("init_boot")
        }

        val kind = when {
            isPatchedName -> StockPackageKind.SAMSUNG_MAGISK_PATCHED_TAR
            isTarLike && (lower.startsWith("ap_") || lower.contains("_ap_") || hasBoot || hasInitBoot) -> StockPackageKind.SAMSUNG_AP_TAR
            isTarLike && (lower.startsWith("bl_") || lower.startsWith("cp_") || isCleanCsc || isHomeCsc) -> StockPackageKind.SAMSUNG_BL_CP_CSC
            isZip -> StockPackageKind.RECOVERY_STOCK_ZIP
            isRawImg -> StockPackageKind.RAW_BOOT_OR_INIT_BOOT
            else -> StockPackageKind.UNKNOWN
        }

        val requiresUnlocked = kind == StockPackageKind.SAMSUNG_MAGISK_PATCHED_TAR || isPatchedName
        val fa = when (kind) {
            StockPackageKind.SAMSUNG_MAGISK_PATCHED_TAR ->
                "AP پچ‌شده شناسایی شد — همراه BL + CP + CSC (بدون HOME_CSC) برای کلین اینستال رام رسمی روت‌شده آماده است. ⚠️ نیازمند آنلاک بودن Bootloader است."
            StockPackageKind.SAMSUNG_AP_TAR -> buildString {
                append("فایل رسمی AP سامسونگ")
                val parts = listOfNotNull(
                    if (hasBoot) "boot.img" else null,
                    if (hasInitBoot) "init_boot.img" else null
                )
                if (parts.isNotEmpty()) {
                    append(" (حاوی ${parts.joinToString(" + ")}${if (isLz4) " به‌صورت LZ4" else ""})")
                }
                append(" — آماده استخراج برای پچ Magisk یا فلش مستقیم استوک.")
            }
            StockPackageKind.SAMSUNG_BL_CP_CSC ->
                if (isHomeCsc) "فایل HOME_CSC (دیتا حفظ می‌شود؛ برای تغییر بین کاستوم رام و رام استوک توصیه نمی‌شود! از CSC معمولی استفاده کنید)."
                else "پکیج رسمی BL/CP/CSC سامسونگ — CSC معمولی برای Clean Install کامل و جلوگیری از بوت‌لوپ توصیه می‌شود."
            StockPackageKind.RECOVERY_STOCK_ZIP ->
                "پکیج رام ZIP قابل صف‌بندی در ریکاوری (OpenRecoveryScript / TWRP / ADB Sideload)."
            StockPackageKind.RAW_BOOT_OR_INIT_BOOT ->
                "ایمیج خام Boot/Init_Boot استوک برای بازگردانی تمیز و Unroot کامل این گوشی."
            StockPackageKind.UNKNOWN ->
                "فایل شناسایی شد؛ نوع پکیج قبل از فلش بررسی شود."
        }

        val en = when (kind) {
            StockPackageKind.SAMSUNG_MAGISK_PATCHED_TAR ->
                "Patched AP detected — ready to route with BL + CP + CSC for a Clean Rooted Stock Install. ⚠️ Requires Unlocked Bootloader."
            StockPackageKind.SAMSUNG_AP_TAR ->
                "Official Samsung AP tarball (${listOfNotNull(if (hasBoot) "boot" else null, if (hasInitBoot) "init_boot" else null).joinToString("+").ifBlank { "standard" }}) — ready to extract boot.tar for Magisk."
            StockPackageKind.SAMSUNG_BL_CP_CSC ->
                if (isHomeCsc) "HOME_CSC keeps userdata — avoid when switching from Custom ROM to Stock; use regular CSC for Clean Install."
                else "Samsung Odin package ready for BL/CP/CSC slot routing."
            StockPackageKind.RECOVERY_STOCK_ZIP ->
                "Recovery-flashable ROM ZIP package."
            StockPackageKind.RAW_BOOT_OR_INIT_BOOT ->
                "Raw stock boot/init_boot image ready for clean Unroot restoration."
            StockPackageKind.UNKNOWN ->
                "General firmware package selected."
        }

        return StockPackageInspectSummary(
            fileName = fileName,
            sizeBytes = fileSize,
            kind = kind,
            hasBootImg = hasBoot,
            hasInitBootImg = hasInitBoot,
            isLz4Compressed = isLz4,
            isHomeCsc = isHomeCsc,
            requiresUnlockedBootloader = requiresUnlocked,
            summaryFa = fa,
            summaryEn = en
        )
    }

    /**
     * Streams Samsung `AP_*.tar(.md5)` sequentially using Apache Commons Compress without loading
     * multi-GB `super.img` into memory, extracts `boot.img(.lz4)` / `init_boot.img(.lz4)`,
     * decompresses LZ4 frames if needed, and repacks them into a clean `*_boot_for_magisk.tar`
     * in Downloads/OTGFlashTool/PatchedAP/ ready for Magisk patching.
     */
    fun extractBootTarForMagiskPatching(
        context: Context,
        apUri: Uri,
        apFileName: String,
        onLog: (String) -> Unit,
        onProgress: (Long, Long) -> Unit = { _, _ -> },
        isCancelled: () -> Boolean = { false }
    ): ExtractedBootTarResult {
        val resolver = context.contentResolver
        val workDir = File(context.cacheDir, "magisk_ap_extract_${System.currentTimeMillis()}")
        workDir.mkdirs()

        val extractedFiles = mutableListOf<File>()
        try {
            val totalSize = runCatching {
                resolver.openAssetFileDescriptor(apUri, "r")?.use { it.length } ?: 0L
            }.getOrDefault(0L)
            var bytesScanned = 0L

            resolver.openInputStream(apUri)?.use { raw ->
                val countedStream = object : InputStream() {
                    val buf = BufferedInputStream(raw, 128 * 1024)
                    override fun read(): Int {
                        if (isCancelled()) throw CancellationException("عملیات لغو شد.")
                        val r = buf.read()
                        if (r >= 0) bytesScanned++
                        return r
                    }
                    override fun read(b: ByteArray, off: Int, len: Int): Int {
                        if (isCancelled()) throw CancellationException("عملیات لغو شد.")
                        val n = buf.read(b, off, len)
                        if (n > 0) {
                            bytesScanned += n
                            if (totalSize > 0L) onProgress(bytesScanned, totalSize)
                        }
                        return n
                    }
                    override fun close() = buf.close()
                }

                TarArchiveInputStream(countedStream).use { tis ->
                    while (true) {
                        if (isCancelled()) throw CancellationException("عملیات لغو شد.")
                        val entry = tis.nextTarEntry ?: break
                        if (entry.isDirectory) continue
                        val base = entry.name.substringAfterLast('/').lowercase(Locale.US)
                        if (base == "boot.img" || base == "boot.img.lz4" ||
                            base == "init_boot.img" || base == "init_boot.img.lz4"
                        ) {
                            onLog("یافت شد در AP: ${entry.name} (${entry.size} بایت)")
                            val rawExtracted = File(workDir, base)
                            FileOutputStream(rawExtracted).use { fos ->
                                val buf = ByteArray(64 * 1024)
                                var remaining = entry.size
                                while (remaining > 0L) {
                                    if (isCancelled()) throw CancellationException("عملیات لغو شد.")
                                    val toRead = minOf(buf.size.toLong(), remaining).toInt()
                                    val r = tis.read(buf, 0, toRead)
                                    if (r < 0) break
                                    fos.write(buf, 0, r)
                                    remaining -= r
                                }
                            }

                            val finalImg = if (base.endsWith(".lz4")) {
                                val outName = base.removeSuffix(".lz4")
                                val decompFile = File(workDir, outName)
                                onLog("در حال استخراج فشرده‌سازی LZ4 ← $outName ...")
                                FileInputStream(rawExtracted).use { fis ->
                                    FramedLZ4CompressorInputStream(BufferedInputStream(fis, 64 * 1024)).use { lz4In ->
                                        FileOutputStream(decompFile).use { fos ->
                                            val buf = ByteArray(64 * 1024)
                                            while (true) {
                                                if (isCancelled()) throw CancellationException("عملیات لغو شد.")
                                                val n = lz4In.read(buf)
                                                if (n < 0) break
                                                fos.write(buf, 0, n)
                                            }
                                        }
                                    }
                                }
                                rawExtracted.delete()
                                decompFile
                            } else {
                                rawExtracted
                            }

                            if (finalImg.length() > 0L) {
                                extractedFiles.add(finalImg)
                            }
                        }
                    }
                }
            } ?: throw IllegalStateException("خطا در باز کردن فایل AP انتخاب‌شده.")

            if (extractedFiles.isEmpty()) {
                throw IllegalStateException("در داخل فایل $apFileName هیچ boot.img یا init_boot.img پیدا نشد.")
            }

            val cleanBase = apFileName
                .substringBeforeLast(".md5")
                .substringBeforeLast(".tar")
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .take(40)
                .ifBlank { "samsung_ap" }
            val outTarName = "${cleanBase}_boot_for_magisk.tar"

            val (savedUri, pathLabel, outBytes) = writeFilesToDownloadsTar(
                context = context,
                files = extractedFiles,
                outputFileName = outTarName
            )
            onLog("بسته سبک $outTarName با موفقیت ساخته شد ($pathLabel · ${extractedFiles.joinToString { it.name }}) ✅")

            return ExtractedBootTarResult(
                outputUriString = savedUri.toString(),
                outputFileName = outTarName,
                savedPathLabel = pathLabel,
                outputSizeBytes = outBytes,
                extractedEntries = extractedFiles.map { it.name }
            )
        } finally {
            runCatching { workDir.deleteRecursively() }
        }
    }

    private fun writeFilesToDownloadsTar(
        context: Context,
        files: List<File>,
        outputFileName: String
    ): Triple<Uri, String, Long> {
        val tempTar = File(context.cacheDir, outputFileName)
        try {
            TarArchiveOutputStream(BufferedOutputStream(FileOutputStream(tempTar), 64 * 1024)).use { tos ->
                tos.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX)
                tos.setBigNumberMode(TarArchiveOutputStream.BIGNUMBER_POSIX)
                for (f in files) {
                    val entry = TarArchiveEntry(f, f.name)
                    tos.putArchiveEntry(entry)
                    FileInputStream(f).use { fis ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = fis.read(buf)
                            if (n < 0) break
                            tos.write(buf, 0, n)
                        }
                    }
                    tos.closeArchiveEntry()
                }
                tos.finish()
            }

            val finalSize = tempTar.length()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relPath = "${Environment.DIRECTORY_DOWNLOADS}/OTGFlashTool/PatchedAP"
                val cv = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, outputFileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/x-tar")
                    put(MediaStore.Downloads.RELATIVE_PATH, relPath)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val outUri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)
                    ?: throw IllegalStateException("خطا در ایجاد فایل خروجی داخل Downloads.")
                try {
                    context.contentResolver.openOutputStream(outUri)?.use { os ->
                        FileInputStream(tempTar).use { it.copyTo(os) }
                    } ?: throw IllegalStateException("امکان نوشتن در پوشه Downloads وجود ندارد.")
                    val doneCv = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    context.contentResolver.update(outUri, doneCv, null, null)
                    return Triple(outUri, "Downloads/OTGFlashTool/PatchedAP/$outputFileName", finalSize)
                } catch (e: Throwable) {
                    runCatching { context.contentResolver.delete(outUri, null, null) }
                    throw e
                }
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "OTGFlashTool/PatchedAP")
                dir.mkdirs()
                val destFile = File(dir, outputFileName)
                FileInputStream(tempTar).use { fis ->
                    FileOutputStream(destFile).use { fos ->
                        fis.copyTo(fos)
                    }
                }
                return Triple(Uri.fromFile(destFile), destFile.absolutePath, finalSize)
            }
        } finally {
            runCatching { tempTar.delete() }
        }
    }

    /**
     * Checks host device root environment, Magisk stock backups (`/data/adb/magisk/stock_boot_*.img.gz`),
     * modules count, active A/B slot, and bootloader lock status.
     */
    fun probeHostCleanUnrootState(
        context: Context?,
        useShizukuRoot: Boolean,
        rootStatus: RootStatusInfo
    ): HostRootRestoreProbe {
        val granted = rootStatus.isGranted || useShizukuRoot
        if (!granted) {
            return HostRootRestoreProbe(
                rootGranted = false,
                suManager = rootStatus.suManager,
                suVersion = rootStatus.suVersion,
                isAbDevice = rootStatus.isAbDevice,
                activeSlot = rootStatus.activeSlot,
                bootBlockPath = rootStatus.bootBlockPath,
                initBootBlockPath = rootStatus.initBootBlockPath,
                vbmetaBlockPath = "",
                magiskBackupsFound = emptyList(),
                moduleCount = 0,
                verifiedBootState = runCatching { readSysProp("ro.boot.verifiedbootstate") }.getOrDefault("unknown"),
                bootloaderLockHint = runCatching { readSysProp("ro.boot.flash.locked") }.getOrDefault("unknown"),
                summaryFa = "دسترسی روت یا Shizuku Root فعال نیست. ابتدا از کارت بالای تب، روت را تایید کنید.",
                summaryEn = "Root / Shizuku Root is not active yet. Tap Verify Root above first."
            )
        }

        val script = """
            SLOT=${'$'}(getprop ro.boot.slot_suffix 2>/dev/null || true)
            echo "SLOT=${'$'}SLOT"
            VBS=${'$'}(getprop ro.boot.verifiedbootstate 2>/dev/null || echo unknown)
            echo "VBS=${'$'}VBS"
            LOCKED=${'$'}(getprop ro.boot.flash.locked 2>/dev/null || getprop ro.boot.vbmeta.device_state 2>/dev/null || echo unknown)
            echo "LOCKED=${'$'}LOCKED"
            MODS=${'$'}(ls -1d /data/adb/modules/*/ 2>/dev/null | wc -l)
            echo "MODS=${'$'}MODS"
            for f in /data/adb/magisk/stock_boot_*.img.gz /data/adb/magisk/stock_boot.img /data/adb/stock_boot*.img*; do
              if [ -e "${'$'}f" ]; then echo "BACKUP=${'$'}f"; fi
            done
            for p in \
              "/dev/block/bootdevice/by-name/vbmeta${'$'}SLOT" \
              "/dev/block/bootdevice/by-name/vbmeta" \
              "/dev/block/by-name/vbmeta${'$'}SLOT" \
              "/dev/block/by-name/vbmeta"; do
              if [ -e "${'$'}p" ]; then echo "P_VBMETA=${'$'}p"; break; fi
            done
        """.trimIndent()

        val res = RootEngine.execPrivileged(context, useShizukuRoot, script, timeoutSec = 20L)
        val backups = mutableListOf<String>()
        var slot = rootStatus.activeSlot
        var vbs = "unknown"
        var locked = "unknown"
        var mods = 0
        var vbmetaPath = ""

        res.stdout.lineSequence().forEach { line ->
            when {
                line.startsWith("SLOT=") -> {
                    val v = line.removePrefix("SLOT=").trim()
                    if (v.isNotBlank()) slot = v
                }
                line.startsWith("VBS=") -> vbs = line.removePrefix("VBS=").trim()
                line.startsWith("LOCKED=") -> locked = line.removePrefix("LOCKED=").trim()
                line.startsWith("MODS=") -> mods = line.removePrefix("MODS=").trim().toIntOrNull() ?: 0
                line.startsWith("BACKUP=") -> {
                    val b = line.removePrefix("BACKUP=").trim()
                    if (b.isNotBlank()) backups.add(b)
                }
                line.startsWith("P_VBMETA=") -> vbmetaPath = line.removePrefix("P_VBMETA=").trim()
            }
        }

        val summaryFa = buildString {
            append("روت: ${rootStatus.suManager.ifBlank { "Root/Sui" }} (${rootStatus.suVersion.ifBlank { "uid=0" }})")
            append(" · اسلات: ${slot.ifBlank { "A-only" }}")
            append(" · ماژول‌های Magisk/KSU: $mods")
            append(" · بکاپ استوک Magisk: ${if (backups.isNotEmpty()) "${backups.size} عدد یافت شد ✅" else "ندارد (فایل boot/init_boot استوک بدهید)"}")
        }
        val summaryEn =
            "Root: ${rootStatus.suManager.ifBlank { "Root/Sui" }} · Slot: ${slot.ifBlank { "A-only" }} · Modules: $mods · Stock Backups: ${backups.size}"

        return HostRootRestoreProbe(
            rootGranted = true,
            suManager = rootStatus.suManager.ifBlank { "Root" },
            suVersion = rootStatus.suVersion,
            isAbDevice = rootStatus.isAbDevice,
            activeSlot = slot,
            bootBlockPath = rootStatus.bootBlockPath,
            initBootBlockPath = rootStatus.initBootBlockPath,
            vbmetaBlockPath = vbmetaPath,
            magiskBackupsFound = backups,
            moduleCount = mods,
            verifiedBootState = vbs,
            bootloaderLockHint = locked,
            summaryFa = summaryFa,
            summaryEn = summaryEn
        )
    }

    /**
     * Performs genuine clean self-unroot or stock/rooted-stock restoration on the rooted host device:
     * - Mode A: Restore official stock boot from Magisk SHA1 backup (`/data/adb/magisk/stock_boot_*.img.gz`)
     * - Mode B: Flash user-selected clean stock `boot.img` / `init_boot.img` (raw or `.lz4`) directly via `dd`
     * - Mode C: Queue official Stock ROM `.zip` (+ optional Magisk ZIP for Rooted Stock transition from Custom ROM)
     *   in `/cache/recovery/openrecoveryscript` and reboot to Recovery.
     */
    fun performCleanSelfUnrootAndRestore(
        context: Context,
        useShizukuRoot: Boolean,
        targetBootPartition: String,
        useMagiskStockBackup: Boolean,
        customStockBootUri: Uri?,
        customStockBootName: String,
        stockRomZipUri: Uri?,
        stockRomZipName: String,
        optionalMagiskZipUri: Uri?,
        optionalMagiskZipName: String,
        wipeModulesAndDataAdb: Boolean,
        wipeDalvikAndCache: Boolean,
        rebootToRecovery: Boolean,
        onLog: (String) -> Unit
    ): String {
        val resolver = context.contentResolver
        val activeSlot = RootEngine.execPrivileged(
            context,
            useShizukuRoot,
            "getprop ro.boot.slot_suffix 2>/dev/null || true",
            timeoutSec = 10L
        ).stdout.trim()

        val summarySteps = mutableListOf<String>()
        val tempFiles = mutableListOf<File>()

        try {
            // Step 1: Resolve clean boot/init_boot flashing (either from Magisk backup or user image)
            if (useMagiskStockBackup) {
                onLog("بررسی بکاپ استوک Magisk در /data/adb/magisk/ ...")
                val blockPath = RootEngine.resolveHostPartitionBlock(
                    partition = targetBootPartition,
                    activeSlot = activeSlot,
                    context = context,
                    useShizukuRoot = useShizukuRoot
                )
                    ?: throw IllegalStateException("پارتیشن هدف $targetBootPartition روی این گوشی پیدا نشد.")
                val restoreScript = """
                    set -e
                    BACKUP=""
                    for f in /data/adb/magisk/stock_boot_*.img.gz /data/adb/magisk/stock_boot.img /data/adb/stock_boot*.img*; do
                      if [ -e "${'$'}f" ]; then BACKUP="${'$'}f"; break; fi
                    done
                    if [ -z "${'$'}BACKUP" ]; then
                      echo "ERR_NO_BACKUP"
                      exit 12
                    fi
                    TMP_IMG="/data/local/tmp/otg_stock_restore.img"
                    rm -f "${'$'}TMP_IMG"
                    case "${'$'}BACKUP" in
                      *.gz) gzip -dc "${'$'}BACKUP" > "${'$'}TMP_IMG" ;;
                      *) cp "${'$'}BACKUP" "${'$'}TMP_IMG" ;;
                    esac
                    MAGIC=${'$'}(dd if="${'$'}TMP_IMG" bs=8 count=1 2>/dev/null)
                    if [ "${'$'}MAGIC" != "ANDROID!" ]; then
                      rm -f "${'$'}TMP_IMG"
                      echo "ERR_BAD_MAGIC"
                      exit 13
                    fi
                    dd if="${'$'}TMP_IMG" of="$blockPath" bs=4096 conv=fsync
                    sync
                    rm -f "${'$'}TMP_IMG"
                    echo "RESTORED_FROM=${'$'}BACKUP"
                """.trimIndent()
                val res = RootEngine.execPrivileged(context, useShizukuRoot, restoreScript, timeoutSec = 90L)
                if (!res.isSuccess) {
                    throw IllegalStateException("بازگردانی بکاپ Magisk ناموفق بود: ${res.combined.ifBlank { "Exit ${res.exitCode}" }}")
                }
                onLog("بکاپ استوک Magisk روی $blockPath رایت شد ✅")
                summarySteps.add("بازگردانی استوک از بکاپ Magisk به $targetBootPartition")
            } else if (customStockBootUri != null) {
                val safeName = customStockBootName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "stock_boot.img" }
                val stagedRaw = File(context.cacheDir, "stage_$safeName")
                tempFiles.add(stagedRaw)
                resolver.openInputStream(customStockBootUri)?.use { ins ->
                    FileOutputStream(stagedRaw).use { fos -> ins.copyTo(fos) }
                } ?: throw IllegalStateException("امکان خواندن فایل $customStockBootName وجود ندارد.")

                val stagedImg = if (safeName.lowercase(Locale.US).endsWith(".lz4")) {
                    val outImg = File(context.cacheDir, "stage_${safeName.removeSuffix(".lz4")}")
                    tempFiles.add(outImg)
                    FileInputStream(stagedRaw).use { fis ->
                        FramedLZ4CompressorInputStream(BufferedInputStream(fis, 64 * 1024)).use { lz4In ->
                            FileOutputStream(outImg).use { fos -> lz4In.copyTo(fos) }
                        }
                    }
                    outImg
                } else stagedRaw

                val magic = ByteArray(8)
                FileInputStream(stagedImg).use { it.read(magic) }
                if (!magic.contentEquals(ANDROID_BOOT_MAGIC)) {
                    throw IllegalStateException("فایل $customStockBootName هدر معتبر بوت اندروید (ANDROID!) ندارد.")
                }

                val blockPath = RootEngine.resolveHostPartitionBlock(
                    partition = targetBootPartition,
                    activeSlot = activeSlot,
                    context = context,
                    useShizukuRoot = useShizukuRoot
                )
                    ?: throw IllegalStateException("مسیر بلوک پارتیشن $targetBootPartition روی دستگاه یافت نشد.")

                onLog("در حال رایت ایمیج استوک ${stagedImg.name} روی $blockPath ...")
                val remoteTmp = "/data/local/tmp/otg_clean_boot.img"
                val copyRes = RootEngine.execPrivileged(
                    context,
                    useShizukuRoot,
                    "cp '${stagedImg.absolutePath}' '$remoteTmp' && dd if='$remoteTmp' of='$blockPath' bs=4096 conv=fsync && sync && rm -f '$remoteTmp'",
                    timeoutSec = 120L
                )
                if (!copyRes.isSuccess) {
                    throw IllegalStateException("خطا در رایت پارتیشن $targetBootPartition: ${copyRes.combined}")
                }
                summarySteps.add("رایت ایمیج استوک به $targetBootPartition ($blockPath)")
            }

            // Step 2: Optional clean removal of modules / Magisk state
            if (wipeModulesAndDataAdb) {
                onLog("در حال پاک‌سازی ماژول‌ها و بقایای روت در /data/adb/ ...")
                val cleanRes = RootEngine.execPrivileged(
                    context,
                    useShizukuRoot,
                    """
                    rm -rf /data/adb/modules/* 2>/dev/null || true
                    rm -rf /data/adb/post-fs-data.d/* 2>/dev/null || true
                    rm -rf /data/adb/service.d/* 2>/dev/null || true
                    rm -rf /data/adb/magisk /data/adb/magisk.db /data/adb/ksu /data/adb/ap 2>/dev/null || true
                    sync
                    """.trimIndent(),
                    timeoutSec = 30L
                )
                if (cleanRes.isSuccess) {
                    summarySteps.add("پاک‌سازی کامل /data/adb و ماژول‌ها")
                }
            }

            // Step 3: Optional Stock ROM ZIP (+ optional Magisk ZIP for Rooted Stock) via OpenRecoveryScript
            if (stockRomZipUri != null) {
                val safeZip = stockRomZipName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "stock_rom.zip" }
                val cachedRomZip = File(context.cacheDir, "ors_$safeZip")
                tempFiles.add(cachedRomZip)
                resolver.openInputStream(stockRomZipUri)?.use { ins ->
                    FileOutputStream(cachedRomZip).use { fos -> ins.copyTo(fos) }
                } ?: throw IllegalStateException("امکان خواندن رام ZIP انتخاب‌شده وجود ندارد.")

                val remoteRom = "/data/media/0/OTGFlashTool_Stock_$safeZip"
                val scriptLines = mutableListOf<String>()
                var stageCmd = "mkdir -p /data/media/0 /cache/recovery && cp '${cachedRomZip.absolutePath}' '$remoteRom'"
                scriptLines.add("install $remoteRom")

                if (optionalMagiskZipUri != null) {
                    val safeMag = optionalMagiskZipName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "Magisk.zip" }
                    val cachedMag = File(context.cacheDir, "ors_$safeMag")
                    tempFiles.add(cachedMag)
                    resolver.openInputStream(optionalMagiskZipUri)?.use { ins ->
                        FileOutputStream(cachedMag).use { fos -> ins.copyTo(fos) }
                    }
                    val remoteMag = "/data/media/0/OTGFlashTool_Root_$safeMag"
                    stageCmd += " && cp '${cachedMag.absolutePath}' '$remoteMag'"
                    scriptLines.add("install $remoteMag")
                }
                if (wipeDalvikAndCache) {
                    scriptLines.add("wipe cache")
                    scriptLines.add("wipe dalvik")
                }
                val orsText = scriptLines.joinToString("\n") + "\n"
                val orsRes = RootEngine.execPrivileged(
                    context,
                    useShizukuRoot,
                    "$stageCmd && cat << 'EOF_ORS' > /cache/recovery/openrecoveryscript\n$orsText\nEOF_ORS\nsync",
                    timeoutSec = 120L
                )
                if (!orsRes.isSuccess) {
                    throw IllegalStateException("خطا در آماده‌سازی صف ریکاوری: ${orsRes.combined}")
                }
                summarySteps.add(
                    if (optionalMagiskZipUri != null) "صف ریکاوری رام استوک + روت Magisk"
                    else "صف ریکاوری بازگشت به رام استوک (${stockRomZipName})"
                )
            }

            if (summarySteps.isEmpty()) {
                throw IllegalStateException("هیچ عملیاتی انتخاب نشده است (بکاپ Magisk، ایمیج Boot یا رام استوک ZIP را مشخص کنید).")
            }

            if (rebootToRecovery) {
                onLog("در حال ریبوت به Recovery برای تکمیل فرآیند...")
                RootEngine.execPrivileged(context, useShizukuRoot, "svc power reboot recovery || reboot recovery", timeoutSec = 10L)
            }

            return "عملیات انجام شد: ${summarySteps.joinToString(" + ")} ✅"
        } finally {
            tempFiles.forEach { runCatching { it.delete() } }
        }
    }

    /**
     * Launches Magisk, Kitsune, KernelSU or APatch app directly so the user can patch the extracted
     * `*_boot_for_magisk.tar` in 1 tap.
     */
    fun launchRootManagerApp(context: Context): String {
        val candidates = listOf(
            "com.topjohnwu.magisk" to "Magisk",
            "io.github.huskydg.magisk" to "Magisk Delta / Kitsune",
            "me.weishu.kernelsu" to "KernelSU",
            "me.bmax.apatch" to "APatch"
        )
        val pm = context.packageManager
        for ((pkg, label) in candidates) {
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return label
            }
        }
        throw IllegalStateException("اپلیکیشن Magisk / KernelSU / APatch روی این گوشی نصب نیست (ابتدا از تب «کتابخانه رام» دانلود و نصب کنید).")
    }

    private fun readSysProp(key: String): String {
        val proc = ProcessBuilder("getprop", key).start()
        return proc.inputStream.bufferedReader().readText().trim()
    }
}
