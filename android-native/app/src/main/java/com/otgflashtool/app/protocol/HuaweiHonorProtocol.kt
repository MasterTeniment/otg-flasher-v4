package com.otgflashtool.app.protocol

import android.content.ContentResolver
import android.net.Uri
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

data class HuaweiUpdatePartitionEntry(
    val name: String,
    val hardwareId: String,
    val date: String,
    val headerOffset: Long,
    val dataOffset: Long,
    val dataSize: Long,
    val fastbootPartitionHint: String
)

data class HuaweiFastbootDeviceInfo(
    val model: String = "",
    val buildNumber: String = "",
    val vendorCountry: String = "",
    val bootInfo: String = "",
    val rescueVersion: String = "",
    val rawLines: List<String> = emptyList()
)

object HuaweiHonorProtocol {

    val COMMON_HUAWEI_PARTITIONS = listOf(
        "recovery_ramdisk",
        "erecovery_ramdisk",
        "kernel",
        "ramdisk",
        "boot",
        "recovery",
        "recovery_vendor",
        "dtbo",
        "vbmeta",
        "system",
        "vendor",
        "odm",
        "cust",
        "super"
    )

    fun mapUpdateAppPartitionToFastboot(moduleName: String): String {
        return when (moduleName.trim().uppercase(Locale.US)) {
            "RECOVERY_RAMDIS", "RECOVERY_RAMDISK" -> "recovery_ramdisk"
            "ERECOVERY_RAMDIS", "ERECOVERY_RAMDISK" -> "erecovery_ramdisk"
            "ERECOVERY_KERNE", "ERECOVERY_KERNEL" -> "erecovery_kernel"
            "ERECOVERY_VBMET", "ERECOVERY_VBMETA" -> "erecovery_vbmeta"
            "RECOVERY_VENDOR" -> "recovery_vendor"
            "RECOVERY_VBMETA" -> "recovery_vbmeta"
            "KERNEL" -> "kernel"
            "RAMDISK" -> "ramdisk"
            "BOOT" -> "boot"
            "RECOVERY" -> "recovery"
            "SYSTEM" -> "system"
            "VENDOR" -> "vendor"
            "PRODUCT" -> "product"
            "ODM" -> "odm"
            "CUST" -> "cust"
            "SUPER" -> "super"
            "DTBO" -> "dtbo"
            "VBMETA" -> "vbmeta"
            "USERDATA" -> "userdata"
            "CACHE" -> "cache"
            else -> moduleName.trim().lowercase(Locale.US)
        }
    }

    /**
     * Streams a Huawei / Honor `UPDATE.APP` package (`55 AA 5A A5` frame headers)
     * without loading the multi-gigabyte archive into RAM.
     */
    fun inspectUpdateApp(
        resolver: ContentResolver,
        uri: Uri,
        onLog: (String) -> Unit
    ): List<HuaweiUpdatePartitionEntry> {
        val entries = mutableListOf<HuaweiUpdatePartitionEntry>()
        resolver.openInputStream(uri)?.use { raw ->
            val stream = BufferedInputStream(raw, 64 * 1024)
            var offset = 0L

            // Locate initial 0x55 0xAA 0x5A 0xA5 sync marker (typically at offset 0x5C = 92 bytes)
            val probe = ByteArray(8192)
            stream.mark(probe.size)
            val n = readUpTo(stream, probe)
            if (n < 96) {
                throw IllegalStateException("فایل انتخاب‌شده کوچک‌تر از ساختار استاندارد Huawei UPDATE.APP است.")
            }
            var firstMagicIdx = -1
            for (i in 0..(n - 4)) {
                if (probe[i] == 0x55.toByte() &&
                    probe[i + 1] == 0xAA.toByte() &&
                    probe[i + 2] == 0x5A.toByte() &&
                    probe[i + 3] == 0xA5.toByte()
                ) {
                    firstMagicIdx = i
                    break
                }
            }
            if (firstMagicIdx < 0) {
                throw IllegalStateException("امضای باینری Huawei UPDATE.APP (55 AA 5A A5) در فایل یافت نشد.")
            }
            stream.reset()
            skipExact(stream, firstMagicIdx.toLong())
            offset += firstMagicIdx.toLong()

            val hdrFixed = ByteArray(98)
            var count = 0
            while (count < 256) {
                val got = readUpTo(stream, hdrFixed, 98)
                if (got < 98) break
                if (hdrFixed[0] != 0x55.toByte() ||
                    hdrFixed[1] != 0xAA.toByte() ||
                    hdrFixed[2] != 0x5A.toByte() ||
                    hdrFixed[3] != 0xA5.toByte()
                ) {
                    break
                }
                val bb = ByteBuffer.wrap(hdrFixed).order(ByteOrder.LITTLE_ENDIAN)
                val headerSize = bb.getInt(4).toLong() and 0xFFFFFFFFL
                val dataSize = bb.getInt(24).toLong() and 0xFFFFFFFFL
                if (headerSize < 98L || headerSize > 1024L * 1024L) break

                val hwId = readAsciiZ(hdrFixed, 12, 8)
                val date = readAsciiZ(hdrFixed, 28, 16)
                val moduleName = readAsciiZ(hdrFixed, 60, 16).ifBlank { "PART_$count" }

                val remainingHeader = headerSize - 98L
                if (remainingHeader > 0L) {
                    skipExact(stream, remainingHeader)
                }
                val dataOffset = offset + headerSize
                entries.add(
                    HuaweiUpdatePartitionEntry(
                        name = moduleName,
                        hardwareId = hwId,
                        date = date,
                        headerOffset = offset,
                        dataOffset = dataOffset,
                        dataSize = dataSize,
                        fastbootPartitionHint = mapUpdateAppPartitionToFastboot(moduleName)
                    )
                )

                val paddedPayload = (dataSize + 3L) and -4L
                val skipped = skipExactLenient(stream, paddedPayload)
                if (skipped < paddedPayload) break
                offset = dataOffset + paddedPayload
                count++
            }
        } ?: throw IllegalStateException("امکان باز کردن فایل Huawei UPDATE.APP وجود ندارد.")

        onLog("اسکن UPDATE.APP کامل شد: ${entries.size} پارتیشن/ماژول استخراج‌پذیر یافت شد ✅")
        return entries
    }

    fun extractEntryToUri(
        resolver: ContentResolver,
        sourceUri: Uri,
        entry: HuaweiUpdatePartitionEntry,
        destUri: Uri,
        onProgress: (Long, Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): Long {
        resolver.openInputStream(sourceUri)?.use { raw ->
            val stream = BufferedInputStream(raw, 128 * 1024)
            skipExact(stream, entry.dataOffset)
            resolver.openOutputStream(destUri)?.use { out ->
                val buf = ByteArray(128 * 1024)
                var remaining = entry.dataSize
                var written = 0L
                var lastEmit = 0L
                while (remaining > 0L) {
                    if (isCancelled()) throw java.util.concurrent.CancellationException("استخراج UPDATE.APP لغو شد.")
                    val toRead = minOf(buf.size.toLong(), remaining).toInt()
                    val r = stream.read(buf, 0, toRead)
                    if (r <= 0) break
                    out.write(buf, 0, r)
                    written += r.toLong()
                    remaining -= r.toLong()
                    if (written - lastEmit >= 256 * 1024L || remaining == 0L) {
                        lastEmit = written
                        onProgress(written, entry.dataSize)
                    }
                }
                out.flush()
                return written
            } ?: throw IllegalStateException("امکان ایجاد فایل خروجی وجود ندارد.")
        } ?: throw IllegalStateException("امکان باز کردن UPDATE.APP مبدا وجود ندارد.")
    }

    /**
     * Reads Huawei / Honor Fastboot OEM variables & lock states over active OTG Fastboot session.
     */
    fun readFastbootHuaweiInfo(fb: FastbootProtocol, onLog: (String) -> Unit): HuaweiFastbootDeviceInfo {
        fun tryCmd(cmd: String): String {
            return runCatching {
                val res = fb.sendCommand(cmd, timeoutMs = 4000)
                val info = res.infoLines.joinToString(" | ").trim()
                val msg = res.message.trim()
                val combined = listOf(info, msg).filter { it.isNotBlank() }.joinToString(" ")
                if (res.status == "OKAY") combined else ""
            }.getOrDefault("")
        }

        val model = tryCmd("oem get-product-model").ifBlank { tryCmd("getvar:product") }
        val build = tryCmd("oem get-build-number").ifBlank { tryCmd("oem oeminforead-SYSTEM_VERSION") }
        val vc = tryCmd("getvar:vendorcountry")
        val bootInfo = tryCmd("oem get-bootinfo")
        val rescue = tryCmd("getvar:rescue_version")
        val raw = listOf(
            "Model: ${model.ifBlank { "?" }}",
            "Build: ${build.ifBlank { "?" }}",
            "Vendor/Country: ${vc.ifBlank { "?" }}",
            "Bootloader State: ${bootInfo.ifBlank { "?" }}",
            "Rescue Version: ${rescue.ifBlank { "?" }}"
        )
        onLog("اطلاعات Huawei/Honor Fastboot خوانده شد: ${raw.joinToString(" · ")}")
        return HuaweiFastbootDeviceInfo(
            model = model,
            buildNumber = build,
            vendorCountry = vc,
            bootInfo = bootInfo,
            rescueVersion = rescue,
            rawLines = raw
        )
    }

    fun sendHuaweiUnlockCode(fb: FastbootProtocol, code: String, relock: Boolean, onLog: (String) -> Unit): String {
        val clean = code.trim()
        if (clean.isEmpty()) {
            throw IllegalStateException("کد آنلاک بوت‌لودر هواوی/آنر (معمولاً ۱۶ رقم) وارد نشده است.")
        }
        val cmd = if (relock) "oem relock $clean" else "oem unlock $clean"
        onLog("fastboot > $cmd")
        val res = fb.sendCommand(cmd, timeoutMs = 15000)
        res.infoLines.forEach { onLog("INFO: $it") }
        if (res.status != "OKAY") {
            throw IllegalStateException("خطای دستور هواوی (${res.status}): ${res.message}")
        }
        val msg = "${res.status} ${res.message}".trim()
        onLog("پاسخ هواوی/آنر: $msg ✅")
        return msg
    }

    private fun readAsciiZ(buf: ByteArray, offset: Int, maxLen: Int): String {
        val out = ByteArrayOutputStream()
        for (i in 0 until maxLen) {
            if (offset + i >= buf.size) break
            val b = buf[offset + i].toInt() and 0xFF
            if (b == 0) break
            if (b in 32..126) out.write(b)
        }
        return out.toString("US-ASCII").trim()
    }

    private fun readUpTo(stream: InputStream, buf: ByteArray, len: Int = buf.size): Int {
        var total = 0
        while (total < len) {
            val r = stream.read(buf, total, len - total)
            if (r <= 0) break
            total += r
        }
        return total
    }

    private fun skipExact(stream: InputStream, bytes: Long) {
        val skipped = skipExactLenient(stream, bytes)
        if (skipped < bytes) throw EOFException("Unexpected EOF while reading UPDATE.APP")
    }

    private fun skipExactLenient(stream: InputStream, bytes: Long): Long {
        var remaining = bytes
        val trash = ByteArray(32 * 1024)
        while (remaining > 0L) {
            val s = stream.skip(remaining)
            if (s > 0L) {
                remaining -= s
            } else {
                val r = stream.read(trash, 0, minOf(trash.size.toLong(), remaining).toInt())
                if (r <= 0) break
                remaining -= r.toLong()
            }
        }
        return bytes - remaining
    }
}
