package com.otgflashtool.app.tools

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.provider.OpenableColumns
import com.otgflashtool.app.root.RootEngine
import com.otgflashtool.app.shizuku.ShizukuEngine
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PartitionLsblkRow(
    val name: String,
    val blockPath: String,
    val sizeLabel: String,
    val fsType: String,
    val mountPoint: String,
    val isServiceCritical: Boolean
)

data class StorageHealthReport(
    val deviceName: String,
    val manufacturerId: String,
    val lifeTimeRaw: String,
    val preEolInfo: String,
    val recentIoErrors: List<String>,
    val summaryFa: String,
    val summaryEn: String
)

data class KernelTuningSnapshot(
    val currentGovernor: String,
    val availableGovernors: List<String>,
    val currentIoScheduler: String,
    val availableIoSchedulers: List<String>,
    val swappiness: String,
    val zramSizeMb: Long,
    val sysctlPreview: List<String>
)

data class NetworkAndModemReport(
    val basebandVersion: String,
    val simState: String,
    val operatorName: String,
    val carrierId: String,
    val interfaces: List<String>,
    val listeningSockets: List<String>,
    val pingResult: String
)

data class LinuxRootfsEntry(
    val path: String,
    val distroHint: String,
    val sizeHint: String,
    val activeMounts: Int,
    val enterScript: String
)

data class FileHashVerifyResult(
    val fileName: String,
    val sizeBytes: Long,
    val md5: String,
    val sha256: String,
    val matchedExpected: Boolean? // null if no expected hash entered
)

data class ServiceIntakeReport(
    val text: String,
    val batteryCycles: String,
    val batteryHealthLabel: String,
    val cpuFreqsMhz: String
)

/**
 * Pure Kotlin, FOSS / F-Droid safe engine combining:
 * - Authorized mobile repair-box capabilities (lsblk partition inspector, eMMC/UFS health,
 *   safe single-partition backup with SHA-256, checksum verifier, read-only modem/baseband
 *   diagnostics, repair-shop intake report) — zero external box download links, zero IMEI/FRP/bypass exploits!
 * - Linux superpowers (reversible CPU governor / I/O scheduler / ZRAM / swappiness tuning,
 *   read-only sysctl inspector, ip/ss/ping network diagnostics, Chroot/PRoot rootfs manager).
 */
object LinuxAndServiceEngine {

    private val SERVICE_PART_NAMES = setOf(
        "boot", "init_boot", "vendor_boot", "recovery", "dtbo", "vbmeta",
        "efs", "sec_efs", "nvram", "nvdata", "protect1", "protect2",
        "persist", "modem", "prodinfo", "metadata", "super"
    )

    private val SAFE_PART_NAME_REGEX = Regex("^[A-Za-z0-9._-]{1,48}$")
    private val SAFE_GOV_REGEX = Regex("^[A-Za-z0-9_-]{2,32}$")
    private val SAFE_HOST_REGEX = Regex("^[A-Za-z0-9.-]{1,64}$")

    private fun runPriv(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean,
        script: String,
        timeoutSec: Long = 20L
    ): Pair<Boolean, String> {
        return try {
            when {
                useRoot -> RootEngine.execSu(script, timeoutSec).let { it.isSuccess to it.combined }
                useShizuku -> ShizukuEngine.execShell(context, script, timeoutSec).let { it.isSuccess to it.combined }
                else -> false to "Root or Shizuku session is required."
            }
        } catch (t: Throwable) {
            false to (t.message ?: t::class.java.simpleName)
        }
    }

    private fun getProp(key: String): String = runCatching {
        val c = Class.forName("android.os.SystemProperties")
        (c.getMethod("get", String::class.java, String::class.java).invoke(null, key, "") as? String).orEmpty().trim()
    }.getOrDefault("")

    // -------------------------------------------------------------------------
    // 1) Graphical lsblk Partition Table & eMMC/UFS Storage Health
    // -------------------------------------------------------------------------
    fun readLsblkPartitions(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): List<PartitionLsblkRow> {
        if (!useRoot && !useShizuku) return emptyList()
        val script = """
            # Map major:minor -> size_kb from /proc/partitions
            PROC_PART=$(cat /proc/partitions 2>/dev/null)
            MOUNTS=$(cat /proc/mounts 2>/dev/null)
            for p in /dev/block/by-name/*; do
              [ -e "${'$'}p" ] || continue
              name=$(basename "${'$'}p")
              real=$(readlink -f "${'$'}p" 2>/dev/null || echo "${'$'}p")
              rbase=$(basename "${'$'}real")
              kb=$(echo "${'$'}PROC_PART" | awk -v d="${'$'}rbase" '${'$'}4==d {print ${'$'}3; exit}')
              fs=$(echo "${'$'}MOUNTS" | awk -v dev="${'$'}real" '${'$'}1==dev {print ${'$'}3; exit}')
              mp=$(echo "${'$'}MOUNTS" | awk -v dev="${'$'}real" '${'$'}1==dev {print ${'$'}2; exit}')
              echo "${'$'}name|${'$'}real|${'$'}{kb:-0}|${'$'}{fs:-raw}|${'$'}{mp:--}"
            done | head -n 60
        """.trimIndent()
        val (ok, out) = runPriv(context, useRoot, useShizuku, script, 20L)
        if (!ok && out.isBlank()) return emptyList()
        return out.lines().mapNotNull { line ->
            val cols = line.trim().split("|")
            if (cols.size < 5) null
            else {
                val name = cols[0]
                val kb = cols[2].toLongOrNull() ?: 0L
                val sizeLabel = when {
                    kb >= 1024L * 1024L -> String.format(Locale.US, "%.2f GB", kb / (1024.0 * 1024.0))
                    kb >= 1024L -> String.format(Locale.US, "%.1f MB", kb / 1024.0)
                    kb > 0L -> "$kb KB"
                    else -> "?"
                }
                val base = name.removeSuffix("_a").removeSuffix("_b").lowercase(Locale.US)
                PartitionLsblkRow(
                    name = name,
                    blockPath = cols[1],
                    sizeLabel = sizeLabel,
                    fsType = cols[3],
                    mountPoint = cols[4],
                    isServiceCritical = base in SERVICE_PART_NAMES
                )
            }
        }.sortedWith(compareByDescending<PartitionLsblkRow> { it.isServiceCritical }.thenBy { it.name })
    }

    fun readStorageHealth(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): StorageHealthReport {
        if (!useRoot && !useShizuku) {
            return StorageHealthReport(
                deviceName = "n/a",
                manufacturerId = "n/a",
                lifeTimeRaw = "n/a",
                preEolInfo = "n/a",
                recentIoErrors = emptyList(),
                summaryFa = "برای خواندن سلامت سخت‌افزاری حافظه eMMC/UFS، روت یا Shizuku را فعال کنید.",
                summaryEn = "Enable Root or Shizuku to read eMMC/UFS hardware wear indicators."
            )
        }
        val script = """
            NAME=$(cat /sys/block/mmcblk0/device/name 2>/dev/null || cat /sys/block/sda/device/model 2>/dev/null || echo "unknown")
            MANF=$(cat /sys/block/mmcblk0/device/manfid 2>/dev/null || cat /sys/block/sda/device/vendor 2>/dev/null || echo "unknown")
            LIFE=$(cat /sys/block/mmcblk0/device/life_time 2>/dev/null || echo "n/a")
            EOL=$(cat /sys/block/mmcblk0/device/pre_eol_info 2>/dev/null || echo "n/a")
            echo "NAME=${'$'}NAME"
            echo "MANF=${'$'}MANF"
            echo "LIFE=${'$'}LIFE"
            echo "EOL=${'$'}EOL"
            echo "---ERR---"
            dmesg 2>/dev/null | grep -iE 'mmc[0-9]|ufshcd|i/o error|blk_update_request|corrupt' | tail -n 10
        """.trimIndent()
        val (_, out) = runPriv(context, useRoot, useShizuku, script, 15L)
        var name = "unknown"
        var manf = "unknown"
        var life = "n/a"
        var eol = "n/a"
        val errs = mutableListOf<String>()
        var inErr = false
        out.lines().forEach { l ->
            val t = l.trim()
            when {
                t == "---ERR---" -> inErr = true
                inErr && t.isNotBlank() -> errs += t
                t.startsWith("NAME=") -> name = t.removePrefix("NAME=").trim()
                t.startsWith("MANF=") -> manf = t.removePrefix("MANF=").trim()
                t.startsWith("LIFE=") -> life = t.removePrefix("LIFE=").trim()
                t.startsWith("EOL=") -> eol = t.removePrefix("EOL=").trim()
            }
        }
        val eolNoteFa = when {
            eol.contains("01") -> "سالم (کمتر از ۸۰٪ عمر مصرف‌شده)"
            eol.contains("02") -> "هشدار (۸۰٪ تا ۹۰٪ عمر مصرف‌شده — بکاپ بگیرید)"
            eol.contains("03") -> "بحرانی (بالای ۹۰٪ عمر مصرف‌شده!)"
            else -> "مقدار سخت‌افزاری توسط کرنل گزارش نشده (متداول در UFS بدون دسترسی vendor)"
        }
        val eolNoteEn = when {
            eol.contains("01") -> "Healthy (<80% life used)"
            eol.contains("02") -> "Warning (80-90% life used — back up data)"
            eol.contains("03") -> "Critical (>90% life used!)"
            else -> "Pre-EOL not exposed by kernel (common on some UFS controllers)"
        }
        return StorageHealthReport(
            deviceName = name,
            manufacturerId = manf,
            lifeTimeRaw = life,
            preEolInfo = eol,
            recentIoErrors = errs,
            summaryFa = eolNoteFa,
            summaryEn = eolNoteEn
        )
    }

    // -------------------------------------------------------------------------
    // 2) Reversible Kernel Live Tuning (CPU Governor, I/O Scheduler, ZRAM, sysctl)
    // -------------------------------------------------------------------------
    fun readKernelTuning(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): KernelTuningSnapshot {
        val script = """
            echo "GOV_CUR=$(cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor 2>/dev/null || echo n/a)"
            echo "GOV_AV=$(cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_available_governors 2>/dev/null || true)"
            IOS=$(cat /sys/block/sda/queue/scheduler 2>/dev/null || cat /sys/block/mmcblk0/queue/scheduler 2>/dev/null || echo n/a)
            echo "IOS=${'$'}IOS"
            echo "SWAP=$(cat /proc/sys/vm/swappiness 2>/dev/null || echo n/a)"
            ZBYTES=$(cat /sys/block/zram0/disksize 2>/dev/null || echo 0)
            echo "ZRAM=${'$'}ZBYTES"
            echo "---SYSCTL---"
            sysctl -a 2>/dev/null | grep -E '^(vm\.(swappiness|vfs_cache_pressure|dirty_ratio)|kernel\.sched_|net\.ipv4\.tcp_congestion)' | head -n 14
        """.trimIndent()
        val (_, out) = runPriv(context, useRoot, useShizuku, script, 15L)
        var govCur = "n/a"
        var govAv = emptyList<String>()
        var iosCur = "n/a"
        var iosAv = emptyList<String>()
        var swap = "n/a"
        var zramMb = 0L
        val sysctlLines = mutableListOf<String>()
        var inSys = false
        out.lines().forEach { l ->
            val t = l.trim()
            when {
                t == "---SYSCTL---" -> inSys = true
                inSys && t.isNotBlank() -> sysctlLines += t
                t.startsWith("GOV_CUR=") -> govCur = t.removePrefix("GOV_CUR=").trim()
                t.startsWith("GOV_AV=") -> govAv = t.removePrefix("GOV_AV=").trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                t.startsWith("IOS=") -> {
                    val raw = t.removePrefix("IOS=").trim()
                    val m = Regex("\\[([^\\]]+)\\]").find(raw)
                    iosCur = m?.groupValues?.getOrNull(1) ?: raw.substringBefore(" ").ifBlank { "n/a" }
                    iosAv = raw.replace("[", "").replace("]", "").split(Regex("\\s+")).filter { it.isNotBlank() && it != "n/a" }
                }
                t.startsWith("SWAP=") -> swap = t.removePrefix("SWAP=").trim()
                t.startsWith("ZRAM=") -> zramMb = (t.removePrefix("ZRAM=").trim().toLongOrNull() ?: 0L) / (1024L * 1024L)
            }
        }
        return KernelTuningSnapshot(govCur, govAv, iosCur, iosAv, swap, zramMb, sysctlLines)
    }

    fun applyKernelProfile(
        context: Context,
        useRoot: Boolean,
        governor: String?,
        swappiness: Int?
    ): Pair<Boolean, String> {
        if (!useRoot) return false to "Root is required to apply reversible kernel tunings."
        val cmds = mutableListOf<String>()
        if (!governor.isNullOrBlank()) {
            if (!SAFE_GOV_REGEX.matches(governor)) return false to "Invalid governor name."
            cmds += """
                for g in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do
                  [ -w "${'$'}g" ] && echo "$governor" > "${'$'}g" 2>/dev/null || true
                done
            """.trimIndent()
        }
        if (swappiness != null && swappiness in 10..160) {
            cmds += "echo $swappiness > /proc/sys/vm/swappiness 2>/dev/null || sysctl -w vm.swappiness=$swappiness"
        }
        if (cmds.isEmpty()) return false to "Nothing to apply."
        cmds += "echo KERNEL_TUNED_TEMPORARY"
        return runPriv(context, true, false, cmds.joinToString("\n"), 15L)
    }

    // -------------------------------------------------------------------------
    // 3) Authorized Modem / Baseband & Linux Network Diagnostics (No IMEI/FRP!)
    // -------------------------------------------------------------------------
    fun readNetworkAndModemReport(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean,
        pingHost: String
    ): NetworkAndModemReport {
        val baseband = getProp("gsm.version.baseband").ifBlank { "n/a" }
        val sim = getProp("gsm.sim.state").ifBlank { "n/a" }
        val op = getProp("gsm.operator.alpha").ifBlank { "n/a" }
        val cid = getProp("ro.boot.carrierid").ifBlank { getProp("ro.csc.sales_code").ifBlank { "n/a" } }

        val hostClean = pingHost.trim().takeIf { SAFE_HOST_REGEX.matches(it) } ?: "1.1.1.1"
        val ifList = mutableListOf<String>()
        val sockList = mutableListOf<String>()
        var pingOut = "Run with Root/Shizuku or inspect local info."

        if (useRoot || useShizuku) {
            val script = """
                echo "---IF---"
                ip -br addr 2>/dev/null | head -n 12
                echo "---SS---"
                ss -tulpn 2>/dev/null | head -n 12 || netstat -tuln 2>/dev/null | head -n 12
                echo "---PING---"
                ping -c 2 -W 2 $hostClean 2>&1 | tail -n 5
            """.trimIndent()
            val (_, out) = runPriv(context, useRoot, useShizuku, script, 15L)
            var section = ""
            val pingSb = StringBuilder()
            out.lines().forEach { l ->
                val t = l.trim()
                when (t) {
                    "---IF---" -> section = "if"
                    "---SS---" -> section = "ss"
                    "---PING---" -> section = "ping"
                    else -> if (t.isNotBlank()) when (section) {
                        "if" -> ifList += t
                        "ss" -> sockList += t
                        "ping" -> pingSb.appendLine(t)
                    }
                }
            }
            if (pingSb.isNotBlank()) pingOut = pingSb.toString().trim()
        }

        return NetworkAndModemReport(
            basebandVersion = baseband,
            simState = sim,
            operatorName = op,
            carrierId = cid,
            interfaces = ifList,
            listeningSockets = sockList,
            pingResult = pingOut
        )
    }

    // -------------------------------------------------------------------------
    // 4) Linux Chroot / PRoot Rootfs Helper (Kali NetHunter / Alpine / Debian)
    // -------------------------------------------------------------------------
    fun scanLinuxRootfs(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): List<LinuxRootfsEntry> {
        if (!useRoot && !useShizuku) return emptyList()
        val script = """
            MOUNTS=$(cat /proc/mounts 2>/dev/null)
            for base in /data/local/nhsystem /data/local/linux /data/adb/linux; do
              [ -d "${'$'}base" ] || continue
              for d in "${'$'}base"/*; do
                [ -d "${'$'}d" ] || continue
                [ -d "${'$'}d/etc" ] || continue
                sz=$(du -sh "${'$'}d" 2>/dev/null | awk '{print ${'$'}1}')
                mc=$(echo "${'$'}MOUNTS" | grep -c "${'$'}d/" 2>/dev/null || echo 0)
                echo "${'$'}d|${'$'}{sz:-?}|${'$'}mc"
              done
            done
        """.trimIndent()
        val (_, out) = runPriv(context, useRoot, useShizuku, script, 20L)
        return out.lines().mapNotNull { line ->
            val p = line.trim().split("|")
            if (p.size < 3 || p[0].isBlank()) null
            else {
                val path = p[0]
                val lower = path.lowercase(Locale.US)
                val distro = when {
                    lower.contains("kali") || lower.contains("nhsystem") -> "Kali NetHunter"
                    lower.contains("alpine") -> "Alpine Linux"
                    lower.contains("debian") -> "Debian"
                    lower.contains("ubuntu") -> "Ubuntu"
                    else -> "Linux RootFS"
                }
                val enter = """
                    ROOT="$path"
                    mount -t proc proc "${'$'}ROOT/proc" 2>/dev/null || true
                    mount -t sysfs sysfs "${'$'}ROOT/sys" 2>/dev/null || true
                    mount --bind /dev "${'$'}ROOT/dev" 2>/dev/null || true
                    chroot "${'$'}ROOT" /usr/bin/env -i HOME=/root PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin TERM=xterm-256color /bin/bash --login
                """.trimIndent()
                LinuxRootfsEntry(path, distro, p[1], p[2].toIntOrNull() ?: 0, enter)
            }
        }
    }

    fun unmountLinuxRootfs(
        context: Context,
        useRoot: Boolean,
        path: String
    ): Pair<Boolean, String> {
        if (!useRoot) return false to "Root is required to unmount chroot bind mounts."
        if (!path.startsWith("/data/local/") && !path.startsWith("/data/adb/linux/")) {
            return false to "Refusing to unmount path outside allowed Linux rootfs directories."
        }
        val safe = path.replace("'", "'\"'\"'")
        val script = """
            for mp in dev/pts dev sys proc; do
              umount -l '$safe'/"${'$'}mp" 2>/dev/null || true
            done
            echo "UNMOUNT_CLEAN=$path"
        """.trimIndent()
        return runPriv(context, true, false, script, 15L)
    }

    // -------------------------------------------------------------------------
    // 5) Single-Partition Safe Backup + Firmware MD5/SHA-256 Verifier
    // -------------------------------------------------------------------------
    fun backupSinglePartition(
        context: Context,
        useRoot: Boolean,
        partitionName: String
    ): Pair<Boolean, String> {
        if (!useRoot) return false to "Root is required for block partition backup."
        val clean = partitionName.trim()
        if (!SAFE_PART_NAME_REGEX.matches(clean)) return false to "Invalid partition name."
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outDir = "/sdcard/Download/OTGFlashTool_Backups/${stamp}_$clean"
        val script = """
            BLK="/dev/block/by-name/$clean"
            [ -e "${'$'}BLK" ] || { echo "Partition not found: ${'$'}BLK"; exit 1; }
            mkdir -p "$outDir" || exit 1
            dd if="${'$'}BLK" of="$outDir/$clean.img" bs=4M 2>/dev/null || exit 1
            cd "$outDir" && sha256sum "$clean.img" > SHA256SUMS.txt 2>/dev/null
            cat SHA256SUMS.txt
            echo "SAVED=$outDir/$clean.img"
        """.trimIndent()
        return runPriv(context, true, false, script, 180L)
    }

    fun verifyFileHashes(
        resolver: ContentResolver,
        uri: Uri,
        expectedHash: String
    ): Result<FileHashVerifyResult> = runCatching {
        var name = "firmware_file"
        var size = 0L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val s = c.getColumnIndex(OpenableColumns.SIZE)
                if (n >= 0) name = c.getString(n) ?: name
                if (s >= 0) size = c.getLong(s)
            }
        }
        val md5 = MessageDigest.getInstance("MD5")
        val sha = MessageDigest.getInstance("SHA-256")
        var total = 0L
        resolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(64 * 1024)
            var read = input.read(buf)
            while (read >= 0) {
                if (read > 0) {
                    md5.update(buf, 0, read)
                    sha.update(buf, 0, read)
                    total += read
                }
                read = input.read(buf)
            }
        } ?: error("Cannot open selected file.")

        val md5Hex = md5.digest().joinToString("") { "%02x".format(it) }
        val shaHex = sha.digest().joinToString("") { "%02x".format(it) }
        val exp = expectedHash.trim().lowercase(Locale.US)
        val matched = if (exp.isBlank()) null else (exp == md5Hex || exp == shaHex)

        FileHashVerifyResult(name, maxOf(size, total), md5Hex, shaHex, matched)
    }

    // -------------------------------------------------------------------------
    // 6) Repair-Shop Service Intake Diagnostic Report (Legal & Read-Only)
    // -------------------------------------------------------------------------
    fun generateServiceIntakeReport(context: Context): ServiceIntakeReport {
        val cycles = runCatching {
            File("/sys/class/power_supply/battery/cycle_count").readText().trim()
        }.getOrDefault("n/a")

        val bat = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        val healthCode = bat?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "GOOD"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "OVERHEAT"
            BatteryManager.BATTERY_HEALTH_DEAD -> "DEAD"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "OVER_VOLTAGE"
            BatteryManager.BATTERY_HEALTH_COLD -> "COLD"
            else -> "UNKNOWN"
        }

        val freqs = (0..7).mapNotNull { i ->
            runCatching {
                val khz = File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq").readText().trim().toLong()
                "c$i:${khz / 1000}MHz"
            }.getOrNull()
        }.joinToString(" ").ifBlank { "n/a" }

        val report = buildString {
            appendLine("=== OTG FlashTool Service Intake Report ===")
            appendLine("Date: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) · Patch: ${if (Build.VERSION.SDK_INT >= 23) Build.VERSION.SECURITY_PATCH else "n/a"}")
            appendLine("Bootloader: ${getProp("ro.bootloader").ifBlank { "n/a" }} · Slot: ${getProp("ro.boot.slot_suffix").ifBlank { "A-only" }}")
            appendLine("Baseband: ${getProp("gsm.version.baseband").ifBlank { "n/a" }} · CSC/Carrier: ${getProp("ro.csc.sales_code").ifBlank { getProp("ro.boot.carrierid").ifBlank { "n/a" } }}")
            appendLine("Kernel: ${System.getProperty("os.version") ?: "n/a"} · ABI: ${Build.SUPPORTED_ABIS.joinToString(",")}")
            appendLine("Battery Health: $healthLabel · Cycles: $cycles")
            appendLine("CPU Live Freqs: $freqs")
        }.trimEnd()

        return ServiceIntakeReport(report, cycles, healthLabel, freqs)
    }
}
