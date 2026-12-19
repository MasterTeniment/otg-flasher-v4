package com.otgflashtool.app.protocol

import android.content.ContentResolver
import android.net.Uri
import com.otgflashtool.app.usb.UsbBinding
import java.io.BufferedInputStream
import java.util.Locale
import java.util.concurrent.CancellationException
import kotlin.math.min

data class FastbootResult(
    val status: String,
    val message: String,
    val infoLines: List<String>
)

data class FastbootDeviceInfo(
    val product: String = "",
    val currentSlot: String = "",
    val isUserspace: String = "",
    val unlocked: String = "",
    val maxDownloadSize: String = "",
    val bootloaderVersion: String = "",
    val kernel: String = "",
    val secure: String = "",
    val version: String = "",
    val preloaderVersion: String = "",
    val basebandVersion: String = "",
    val hwRevision: String = "",
    val serialNo: String = ""
) {
    val isLegacyMediaTekLk: Boolean
        get() = kernel.equals("lk", ignoreCase = true) ||
            preloaderVersion.isNotBlank() ||
            version.startsWith("0.")

    fun toSpecLines(): List<String> = buildList {
        val idParts = listOfNotNull(
            product.takeIf { it.isNotBlank() }?.let { "product=$it" },
            hwRevision.takeIf { it.isNotBlank() }?.let { "hw=$it" },
            serialNo.takeIf { it.isNotBlank() }?.let { "serial=$it" }
        )
        if (idParts.isNotEmpty()) add("Target Fastboot: ${idParts.joinToString(" · ")}")
        val blParts = listOfNotNull(
            kernel.takeIf { it.isNotBlank() }?.let { "kernel=$it" },
            version.takeIf { it.isNotBlank() }?.let { "fb-ver=$it" },
            preloaderVersion.takeIf { it.isNotBlank() }?.let { "preloader=$it" },
            bootloaderVersion.takeIf { it.isNotBlank() }?.let { "bl=$it" },
            basebandVersion.takeIf { it.isNotBlank() }?.let { "baseband=$it" }
        )
        if (blParts.isNotEmpty()) add("Target Bootloader: ${blParts.joinToString(" · ")}")
        val stateParts = listOfNotNull(
            "unlocked=${unlocked.ifBlank { "?" }}",
            secure.takeIf { it.isNotBlank() }?.let { "secure=$it" },
            "slot=${currentSlot.ifBlank { "none" }}",
            "fastbootd=${isUserspace.ifBlank { "no" }}",
            maxDownloadSize.takeIf { it.isNotBlank() }?.let { "max-dl=$it" }
        )
        add("Target Lock/Slot: ${stateParts.joinToString(" · ")}")
    }
}

class FastbootProtocol(private val binding: UsbBinding) {

    @Volatile
    var lastInfo: FastbootDeviceInfo? = null
        private set

    companion object {
        private val PROTECTED_PARTITIONS = setOf(
            "persist",
            "nvram",
            "nvdata",
            "nvcfg",
            "efs",
            "sec_efs",
            "modemst1",
            "modemst2",
            "fsg",
            "fsc",
            "proinfo",
            "protect1",
            "protect2",
            "userdata",
            "metadata",
            "frp",
            "devinfo",
            "misc",
            "keystore",
            "param"
        )

        fun isProtectedPartition(partitionName: String): Boolean {
            val base = partitionName.trim().lowercase(Locale.US)
                .removeSuffix("_a")
                .removeSuffix("_b")
            return base in PROTECTED_PARTITIONS
        }
    }

    private fun readPacket(timeoutMs: Int = 15000): String {
        val len = maxOf(64, binding.epIn.maxPacketSize)
        val buf = ByteArray(len)
        val startMs = System.currentTimeMillis()
        var zeroPacketRetries = 0
        while (true) {
            val elapsed = (System.currentTimeMillis() - startMs).toInt()
            val remaining = (timeoutMs - elapsed).coerceAtLeast(250)
            val n = binding.connection.bulkTransfer(binding.epIn, buf, buf.size, remaining)
            if (n > 0) {
                return String(buf, 0, n, Charsets.US_ASCII).trimEnd('\u0000')
            }
            if (n == 0) {
                // Handle Zero-Length Packet (ZLP) safely instead of prematurely failing
                zeroPacketRetries++
                if (zeroPacketRetries < 6 && System.currentTimeMillis() - startMs < timeoutMs) {
                    continue
                }
            }
            throw IllegalStateException("پاسخی از Fastboot دریافت نشد (Timeout/کد: $n)")
        }
    }

    fun sendCommand(command: String, timeoutMs: Int = 20000): FastbootResult {
        val payload = command.toByteArray(Charsets.US_ASCII)
        val sent = binding.connection.bulkTransfer(binding.epOut, payload, payload.size, timeoutMs)
        if (sent != payload.size) {
            throw IllegalStateException("ارسال دستور Fastboot ناموفق بود.")
        }

        val infos = mutableListOf<String>()
        while (true) {
            val reply = readPacket(timeoutMs)
            val prefix = reply.take(4)
            val body = reply.drop(4)
            when (prefix) {
                "INFO" -> infos.add(body)
                "OKAY", "FAIL", "DATA" -> return FastbootResult(prefix, body, infos)
                else -> throw IllegalStateException("پاسخ ناشناخته Fastboot: $reply")
            }
        }
    }

    private fun isUnknownCommand(result: FastbootResult): Boolean {
        val m = result.message.lowercase(Locale.US)
        return result.status == "FAIL" && (
            m.contains("unknown") ||
                m.contains("not support") ||
                m.contains("unrecognized") ||
                m.contains("not implemented") ||
                m.contains("invalid command")
            )
    }

    /**
     * Executes Fastboot bootloader unlock/lock/status commands with smart fallback
     * for legacy MediaTek LK (kernel=lk, version=0.5) and older Android bootloaders
     * that do not support `fastboot flashing *` commands.
     */
    fun smartExecuteBootloaderCommand(
        command: String,
        timeoutMs: Int = 25000,
        onLog: (String) -> Unit
    ): FastbootResult {
        val clean = command.trim()
        val lower = clean.lowercase(Locale.US)
        val isLegacyLk = lastInfo?.isLegacyMediaTekLk == true

        fun trySend(cmd: String, tMs: Int = timeoutMs): FastbootResult? {
            onLog("fastboot > $cmd")
            return runCatching { sendCommand(cmd, timeoutMs = tMs) }
                .onSuccess { res ->
                    res.infoLines.forEach { onLog("INFO: $it") }
                    onLog("${res.status}: ${res.message}")
                }
                .onFailure { err ->
                    onLog("Fastboot ($cmd) no reply: ${err.message}")
                }
                .getOrNull()
        }

        if (lower == "flashing unlock" || lower == "oem unlock") {
            val candidates = if (lower == "oem unlock") {
                listOf("oem unlock", "oem unlock-go", "flashing unlock")
            } else if (isLegacyLk) {
                onLog("تشخیص بوت‌لودر قدیمی / MediaTek LK (kernel=${lastInfo?.kernel}, ver=${lastInfo?.version}) — اولویت با دستور oem unlock.")
                listOf("oem unlock", "oem unlock-go", "flashing unlock")
            } else {
                listOf("flashing unlock", "oem unlock", "oem unlock-go")
            }

            var lastRes: FastbootResult? = null
            for (idx in candidates.indices) {
                val cand = candidates[idx]
                val res = trySend(cand, timeoutMs) ?: continue
                lastRes = res
                if (res.status == "OKAY") {
                    return res
                }
                if (!isUnknownCommand(res)) {
                    // Bootloader recognized the command but rejected it (e.g. OEM unlocking disabled or user cancelled)
                    return res
                }
                if (idx < candidates.lastIndex) {
                    onLog("بوت‌لودر دستور «$cand» را پشتیبانی نکرد؛ تلاش خودکار با «${candidates[idx + 1]}»...")
                }
            }
            return lastRes ?: FastbootResult(
                status = "FAIL",
                message = "بوت‌لودر هیچ‌کدام از دستورات آنلاک (flashing unlock / oem unlock / oem unlock-go) را نپذیرفت. در دستگاه‌های مدیاتک قدیمی ممکن است نیاز به کلید OEM Unlocking در Developer options یا روش BROM/SLA باشد.",
                infoLines = emptyList()
            )
        }

        if (lower == "flashing lock" || lower == "oem lock") {
            val candidates = if (lower == "oem lock" || isLegacyLk) {
                listOf("oem lock", "flashing lock")
            } else {
                listOf("flashing lock", "oem lock")
            }
            var lastRes: FastbootResult? = null
            for (idx in candidates.indices) {
                val cand = candidates[idx]
                val res = trySend(cand, timeoutMs) ?: continue
                lastRes = res
                if (res.status == "OKAY" || !isUnknownCommand(res)) return res
                if (idx < candidates.lastIndex) {
                    onLog("بوت‌لودر دستور «$cand» را پشتیبانی نکرد؛ تلاش خودکار با «${candidates[idx + 1]}»...")
                }
            }
            return lastRes ?: FastbootResult("FAIL", "قفل مجدد بوت‌لودر توسط دستگاه پشتیبانی نشد.", emptyList())
        }

        if (lower == "flashing get_unlock_ability") {
            val primary = if (!isLegacyLk) trySend("flashing get_unlock_ability", 8000) else null
            if (primary != null && primary.status == "OKAY") {
                return primary
            }
            if (isLegacyLk) {
                onLog("تشخیص بوت‌لودر قدیمی / MediaTek LK — بررسی وضعیت قفل با getvar:unlocked و getvar:secure و oem lks...")
            } else {
                onLog("دستور flashing get_unlock_ability پاسخ نداد/پشتیبانی نشد — بررسی وضعیت قفل با getvar:unlocked و oem device-info...")
            }
            val summary = mutableListOf<String>()
            val unlocked = runCatching { sendCommand("getvar:unlocked", 4000) }.getOrNull()
            if (unlocked != null && unlocked.status == "OKAY" && unlocked.message.isNotBlank()) {
                summary.add("unlocked=${unlocked.message.trim()}")
            }
            val secure = runCatching { sendCommand("getvar:secure", 4000) }.getOrNull()
            if (secure != null && secure.status == "OKAY" && secure.message.isNotBlank()) {
                summary.add("secure=${secure.message.trim()}")
            }
            val lks = runCatching { sendCommand("oem lks", 4000) }.getOrNull()
            if (lks != null && lks.status == "OKAY") {
                val lksText = (lks.infoLines + listOf(lks.message)).filter { it.isNotBlank() }.joinToString(" ")
                if (lksText.isNotBlank()) summary.add("lks=$lksText")
            }
            if (summary.isNotEmpty()) {
                val msg = summary.joinToString(" · ")
                onLog("وضعیت قفل (Fallback): $msg")
                return FastbootResult("OKAY", msg, summary)
            }
            val devInfo = trySend("oem device-info", 5000)
            if (devInfo != null && devInfo.status == "OKAY") return devInfo
            return primary ?: devInfo ?: FastbootResult("FAIL", "خواندن وضعیت قفل بوت‌لودر توسط دستگاه پشتیبانی نشد.", emptyList())
        }

        onLog("fastboot > $clean")
        val r = sendCommand(clean, timeoutMs = timeoutMs)
        r.infoLines.forEach { onLog("INFO: $it") }
        onLog("${r.status}: ${r.message}")
        return r
    }

    fun inspectVariables(onLog: (String) -> Unit): FastbootDeviceInfo {
        fun getVar(name: String, tMs: Int = 2500): String {
            return runCatching {
                val res = sendCommand("getvar:$name", timeoutMs = tMs)
                if (res.status == "OKAY") res.message.trim() else ""
            }.getOrDefault("")
        }

        val product = getVar("product", 3500)
        val slot = getVar("current-slot")
        val userspace = getVar("is-userspace")
        val unlocked = getVar("unlocked", 3000)
        val maxDl = getVar("max-download-size")
        val blVer = getVar("version-bootloader")
        val kernel = getVar("kernel")
        val secure = getVar("secure")
        val version = getVar("version")
        val preloaderVer = getVar("version-preloader")
        val baseband = getVar("version-baseband")
        val hwRev = getVar("hw-revision")
        val serial = getVar("serialno")

        val info = FastbootDeviceInfo(
            product = product,
            currentSlot = slot,
            isUserspace = userspace,
            unlocked = unlocked,
            maxDownloadSize = maxDl,
            bootloaderVersion = blVer,
            kernel = kernel,
            secure = secure,
            version = version,
            preloaderVersion = preloaderVer,
            basebandVersion = baseband,
            hwRevision = hwRev,
            serialNo = serial
        )
        lastInfo = info

        onLog(
            "Fastboot Vars: product=${product.ifBlank { "?" }} · slot=${slot.ifBlank { "none" }} · " +
                "fastbootd=${userspace.ifBlank { "no" }} · unlocked=${unlocked.ifBlank { "?" }} · " +
                "kernel=${kernel.ifBlank { "?" }} · max-dl=${maxDl.ifBlank { "?" }}"
        )
        return info
    }

    fun readAllVariables(onLog: (String) -> Unit): List<Pair<String, String>> {
        onLog("fastboot > getvar:all")
        val res = runCatching { sendCommand("getvar:all", timeoutMs = 10000) }.getOrNull()
        val parsed = mutableListOf<Pair<String, String>>()
        val seen = mutableSetOf<String>()
        if (res != null && res.infoLines.isNotEmpty()) {
            res.infoLines.forEach { raw ->
                val line = raw.trim()
                val idx = line.indexOf(':')
                if (idx > 0) {
                    val k = line.substring(0, idx).trim()
                    val v = line.substring(idx + 1).trim()
                    val dedupKey = "$k=$v"
                    if (seen.add(dedupKey)) {
                        parsed.add(k to v)
                        onLog("  $k = $v")
                    }
                } else if (line.isNotBlank() && seen.add(line)) {
                    parsed.add("info" to line)
                    onLog("  $line")
                }
            }
        }
        if (parsed.isEmpty()) {
            val fallbackKeys = listOf(
                "product", "variant", "serialno", "kernel", "version", "version-preloader",
                "version-bootloader", "version-baseband",
                "current-slot", "slot-count", "is-userspace", "unlocked", "secure",
                "hw-revision", "max-download-size", "battery-soc-ok", "battery-voltage"
            )
            for (key in fallbackKeys) {
                val r = runCatching { sendCommand("getvar:$key", timeoutMs = 3000) }.getOrNull()
                if (r != null && r.status == "OKAY" && r.message.isNotBlank()) {
                    val v = r.message.trim()
                    parsed.add(key to v)
                    onLog("  $key = $v")
                }
            }
        }
        return parsed
    }

    fun enterEdl(onLog: (String) -> Unit) {
        onLog("fastboot > oem edl")
        val oemResp = runCatching { sendCommand("oem edl", timeoutMs = 8000) }.getOrNull()
        if (oemResp != null && oemResp.status == "OKAY") {
            oemResp.infoLines.forEach { onLog("INFO: $it") }
            onLog("OKAY — دستگاه وارد حالت Qualcomm EDL (9008) شد.")
            return
        }
        if (oemResp != null) {
            onLog("پاسخ oem edl: ${oemResp.status} (${oemResp.message}) — تلاش با reboot-edl...")
        }
        onLog("fastboot > reboot-edl")
        val rbResp = sendCommand("reboot-edl", timeoutMs = 8000)
        rbResp.infoLines.forEach { onLog("INFO: $it") }
        if (rbResp.status != "OKAY") {
            throw IllegalStateException(
                "بوت‌لودر ورود به EDL را نپذیرفت (${rbResp.message}) — در برخی مدل‌های شیائومی/کوالکام نیاز به آنلاک بوت‌لودر یا تست‌پوینت است."
            )
        }
        onLog("OKAY — دستور reboot-edl اجرا شد.")
    }

    fun validateImageForFastboot(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        onLog: (String) -> Unit
    ) {
        val header = ByteArray(512)
        val readCount = resolver.openInputStream(uri)?.use { input ->
            input.read(header)
        } ?: throw IllegalStateException("امکان باز کردن فایل ایمیج برای بررسی وجود ندارد.")

        if (readCount <= 0) {
            throw IllegalStateException("فایل انتخاب‌شده ($fileName) خالی است.")
        }

        // Check LZ4 magic (0x184D2204 LE -> 04 22 4D 18)
        if (readCount >= 4 &&
            header[0] == 0x04.toByte() &&
            header[1] == 0x22.toByte() &&
            header[2] == 0x4D.toByte() &&
            header[3] == 0x18.toByte()
        ) {
            throw IllegalStateException(
                "فایل «$fileName» فشرده‌سازی LZ4 است و مستقیماً در Fastboot قابل فلش نیست! ابتدا آن را به .img استخراج کنید."
            )
        }

        // Check ZIP magic (PK\x03\x04)
        if (readCount >= 4 &&
            header[0] == 0x50.toByte() &&
            header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() &&
            header[3] == 0x04.toByte()
        ) {
            throw IllegalStateException(
                "فایل «$fileName» یک آرشیو ZIP است! فایل‌های ZIP/OTA را باید از بخش ADB Sideload یا TWRP فلش کنید، نه Fastboot."
            )
        }

        // Check GZIP (1F 8B) or XZ (FD 37 7A 58 5A)
        if ((readCount >= 2 && header[0] == 0x1F.toByte() && header[1] == 0x8B.toByte()) ||
            (readCount >= 5 && header[0] == 0xFD.toByte() && header[1] == 0x37.toByte() &&
                header[2] == 0x7A.toByte() && header[3] == 0x58.toByte() && header[4] == 0x5A.toByte())
        ) {
            throw IllegalStateException(
                "فایل «$fileName» فشرده (GZIP/XZ) است! پیش از فلش با Fastboot، فایل .img را از حالت فشرده خارج کنید."
            )
        }

        // Check TAR ustar header at offset 257
        if (readCount >= 263 && String(header, 257, 5, Charsets.US_ASCII) == "ustar") {
            throw IllegalStateException(
                "فایل «$fileName» یک پکیج .tar / .tar.md5 مخصوص Download Mode سامسونگ است و در Fastboot فلش نمی‌شود."
            )
        }

        val detectedFormat = when {
            readCount >= 4 &&
                header[0] == 0x3A.toByte() &&
                header[1] == 0xFF.toByte() &&
                header[2] == 0x26.toByte() &&
                header[3] == 0xED.toByte() -> "Android Sparse Image (0xED26FF3A)"
            readCount >= 8 &&
                String(header, 0, 8, Charsets.US_ASCII) == "ANDROID!" -> "Android Boot / InitBoot Image (ANDROID!)"
            readCount >= 4 &&
                String(header, 0, 4, Charsets.US_ASCII) == "AVB0" -> "Android Verified Boot (AVB0 / vbmeta)"
            readCount >= 4 &&
                header[0] == 0x7F.toByte() &&
                header[1] == 0x45.toByte() &&
                header[2] == 0x4C.toByte() &&
                header[3] == 0x46.toByte() -> "ELF Firmware Binary"
            else -> "Raw Partition Image (.img/.bin)"
        }
        onLog("بررسی هدر ایمیج ($fileName): $detectedFormat ✅")
    }

    private fun resolveExactStreamSize(resolver: ContentResolver, uri: Uri, knownSize: Long): Long {
        if (knownSize > 0L) return knownSize
        val statLen = runCatching {
            resolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: 0L
        }.getOrDefault(0L)
        if (statLen > 0L) return statLen
        val afdLen = runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
        }.getOrDefault(0L)
        if (afdLen > 0L) return afdLen
        var counted = 0L
        runCatching {
            resolver.openInputStream(uri)?.use { input ->
                val buf = ByteArray(65536)
                while (true) {
                    val r = input.read(buf)
                    if (r <= 0) break
                    counted += r.toLong()
                }
            }
        }
        return counted
    }

    fun flashUri(
        resolver: ContentResolver,
        partition: String,
        uri: Uri,
        fileName: String,
        fileSize: Long,
        onLog: (String) -> Unit,
        onProgress: (sent: Long, total: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ) {
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
        validateImageForFastboot(resolver, uri, fileName, onLog)
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
        val effectiveSize = resolveExactStreamSize(resolver, uri, fileSize)
        require(effectiveSize > 0L) { "حجم فایل ایمیج برای Fastboot نامعتبر است ($effectiveSize)." }
        streamAndFlash(
            partition = partition,
            fileName = fileName,
            effectiveSize = effectiveSize,
            openStream = { resolver.openInputStream(uri) },
            onLog = onLog,
            onProgress = onProgress,
            isCancelled = isCancelled
        )
    }

    fun flashFile(
        partition: String,
        file: java.io.File,
        onLog: (String) -> Unit,
        onProgress: (sent: Long, total: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ) {
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
        val effectiveSize = file.length()
        require(effectiveSize > 0L) { "حجم فایل ایمیج (${file.name}) برای Fastboot نامعتبر است ($effectiveSize)." }
        streamAndFlash(
            partition = partition,
            fileName = file.name,
            effectiveSize = effectiveSize,
            openStream = { java.io.FileInputStream(file) },
            onLog = onLog,
            onProgress = onProgress,
            isCancelled = isCancelled
        )
    }

    private fun streamAndFlash(
        partition: String,
        fileName: String,
        effectiveSize: Long,
        openStream: () -> java.io.InputStream?,
        onLog: (String) -> Unit,
        onProgress: (sent: Long, total: Long) -> Unit,
        isCancelled: () -> Boolean
    ) {
        val hexSize = "%08x".format(Locale.US, effectiveSize)
        onLog("fastboot > download:$hexSize ($fileName)")
        val dlResp = sendCommand("download:$hexSize")
        if (dlResp.status != "DATA") {
            throw IllegalStateException("بوت‌لودر درخواست download را رد کرد: ${dlResp.message}")
        }

        openStream()?.use { rawIn ->
            val input = BufferedInputStream(rawIn, 256 * 1024)
            val buf = ByteArray(16384) // Safe Android USBFS max buffer size (16 KiB)
            var sentTotal = 0L
            while (sentTotal < effectiveSize) {
                if (isCancelled()) {
                    onLog("لغو ایمن انتقال Fastboot پیش از شروع دستور flash:$partition — حافظه گوشی تغییر نکرد ✅")
                    throw CancellationException("عملیات توسط کاربر لغو شد.")
                }
                val want = min(buf.size.toLong(), effectiveSize - sentTotal).toInt()
                val read = input.read(buf, 0, want)
                if (read <= 0) break
                var offset = 0
                while (offset < read) {
                    val remain = read - offset
                    val written = if (offset == 0) {
                        binding.connection.bulkTransfer(binding.epOut, buf, remain, 15000)
                    } else {
                        binding.connection.bulkTransfer(binding.epOut, buf, offset, remain, 15000)
                    }
                    if (written <= 0) throw IllegalStateException("خطای ارسال داده Fastboot ($written)")
                    offset += written
                    sentTotal += written
                }
                onProgress(sentTotal, effectiveSize)
            }
        } ?: throw IllegalStateException("امکان باز کردن فایل ایمیج وجود ندارد.")

        val dlDone = readPacket(30000)
        if (!dlDone.startsWith("OKAY")) {
            throw IllegalStateException("تایید دریافت داده ناموفق بود: $dlDone")
        }

        if (isCancelled()) {
            onLog("لغو ایمن پیش از اجرای flash:$partition — پارتیشن تغییر نکرد ✅")
            throw CancellationException("عملیات توسط کاربر لغو شد.")
        }

        onLog("fastboot > flash:$partition")
        val flashResp = sendCommand("flash:$partition", timeoutMs = 120000)
        flashResp.infoLines.forEach { onLog("INFO: $it") }
        if (flashResp.status != "OKAY") {
            throw IllegalStateException("خطای نوشتن $partition: ${flashResp.message}")
        }
        onLog("OKAY — پارتیشن $partition با موفقیت فلش شد ✅")
    }
}
