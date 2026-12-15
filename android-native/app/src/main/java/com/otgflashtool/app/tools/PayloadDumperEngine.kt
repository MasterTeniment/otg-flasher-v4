package com.otgflashtool.app.tools

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import com.otgflashtool.app.protocol.AdbProtocol
import com.otgflashtool.app.root.RootEngine
import com.otgflashtool.app.shizuku.ShizukuEngine
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.tukaani.xz.XZInputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PayloadExtent(
    val startBlock: Long,
    val numBlocks: Long
)

data class PayloadInstallOp(
    val type: Int,
    val dataOffset: Long,
    val dataLength: Long,
    val dstExtents: List<PayloadExtent>
)

data class PayloadPartitionInfo(
    val name: String,
    val sizeBytes: Long,
    val expectedSha256Hex: String,
    val operations: List<PayloadInstallOp>
)

data class PayloadInspectResult(
    val sourceName: String,
    val payloadBaseOffset: Long,
    val dataBaseOffset: Long,
    val blockSize: Int,
    val partitions: List<PayloadPartitionInfo>
)

data class VitalBackupSummary(
    val backupDir: String,
    val entries: List<Pair<String, String>> // partition -> sha256
)

object PayloadDumperEngine {

    private const val OP_REPLACE = 0
    private const val OP_REPLACE_BZ = 1
    private const val OP_ZERO = 6
    private const val OP_REPLACE_XZ = 8

    private fun readChannelExact(channel: FileChannel, offset: Long, size: Int): ByteArray {
        val out = ByteArray(size)
        val bb = ByteBuffer.wrap(out)
        channel.position(offset)
        while (bb.hasRemaining()) {
            val r = channel.read(bb)
            if (r < 0) throw IllegalStateException("انتهای غیرمنتظره فایل هنگام خواندن بایت‌ها (offset=$offset)")
        }
        return out
    }

    private fun locatePayloadBaseOffset(channel: FileChannel): Long {
        val magic = ByteArray(4)
        channel.position(0L)
        channel.read(ByteBuffer.wrap(magic))
        if (magic.contentEquals(byteArrayOf('C'.code.toByte(), 'r'.code.toByte(), 'A'.code.toByte(), 'U'.code.toByte()))) {
            return 0L
        }
        // Check if it's a ZIP OTA archive containing STORED payload.bin
        if (magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte()) {
            val fileSize = channel.size()
            val searchLen = minOf(fileSize, 65557L).toInt()
            val tail = readChannelExact(channel, fileSize - searchLen, searchLen)
            var eocdPos = -1
            for (i in searchLen - 22 downTo 0) {
                if (tail[i] == 0x50.toByte() && tail[i + 1] == 0x4B.toByte() &&
                    tail[i + 2] == 0x05.toByte() && tail[i + 3] == 0x06.toByte()
                ) {
                    eocdPos = i
                    break
                }
            }
            if (eocdPos < 0) throw IllegalStateException("ساختار ZIP معتبر نیست (EOCD یافت نشد).")
            val eocdBuf = ByteBuffer.wrap(tail, eocdPos, 22).order(ByteOrder.LITTLE_ENDIAN)
            val cdSize = eocdBuf.getInt(12).toLong() and 0xFFFFFFFFL
            val cdOffset = eocdBuf.getInt(16).toLong() and 0xFFFFFFFFL
            if (cdOffset + cdSize > fileSize || cdSize > 32L * 1024L * 1024L) {
                throw IllegalStateException("اندازه Central Directory در فایل OTA معتبر نیست.")
            }
            val cdBytes = readChannelExact(channel, cdOffset, cdSize.toInt())
            var pos = 0
            while (pos + 46 <= cdBytes.size) {
                val hdr = ByteBuffer.wrap(cdBytes, pos, 46).order(ByteOrder.LITTLE_ENDIAN)
                if (hdr.getInt(0) != 0x02014B50) break
                val method = hdr.getShort(10).toInt() and 0xFFFF
                val nameLen = hdr.getShort(28).toInt() and 0xFFFF
                val extraLen = hdr.getShort(30).toInt() and 0xFFFF
                val commentLen = hdr.getShort(32).toInt() and 0xFFFF
                val localHdrOffset = hdr.getInt(42).toLong() and 0xFFFFFFFFL
                val nameEnd = minOf(cdBytes.size, pos + 46 + nameLen)
                val entryName = String(cdBytes, pos + 46, nameEnd - (pos + 46), Charsets.UTF_8)
                if (entryName == "payload.bin" || entryName.endsWith("/payload.bin")) {
                    if (method != 0) {
                        throw IllegalStateException("فایل payload.bin داخل این ZIP فشرده است (method=$method)؛ ابتدا آن را Extract کنید.")
                    }
                    val lfh = readChannelExact(channel, localHdrOffset, 30)
                    val lfhBb = ByteBuffer.wrap(lfh).order(ByteOrder.LITTLE_ENDIAN)
                    val lNameLen = lfhBb.getShort(26).toInt() and 0xFFFF
                    val lExtraLen = lfhBb.getShort(28).toInt() and 0xFFFF
                    return localHdrOffset + 30L + lNameLen + lExtraLen
                }
                pos += 46 + nameLen + extraLen + commentLen
            }
            throw IllegalStateException("فایل payload.bin در این بسته OTA ZIP یافت نشد.")
        }
        throw IllegalStateException("فایل انتخاب‌شده نه payload.bin استاندارد (CrAU) است و نه OTA ZIP.")
    }

    fun inspectPayload(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        onLog: (String) -> Unit
    ): PayloadInspectResult {
        val pfd: ParcelFileDescriptor = resolver.openFileDescriptor(uri, "r")
            ?: throw IllegalStateException("امکان باز کردن فایل برای خواندن مستقیم وجود ندارد.")
        return pfd.use {
            FileInputStream(it.fileDescriptor).use { fis ->
                val channel = fis.channel
                val baseOffset = locatePayloadBaseOffset(channel)
                val hdrBytes = readChannelExact(channel, baseOffset, 24)
                val hdr = ByteBuffer.wrap(hdrBytes).order(ByteOrder.BIG_ENDIAN)
                if (hdrBytes[0] != 'C'.code.toByte() || hdrBytes[1] != 'r'.code.toByte() ||
                    hdrBytes[2] != 'A'.code.toByte() || hdrBytes[3] != 'U'.code.toByte()
                ) {
                    throw IllegalStateException("هدر CrAU payload.bin نامعتبر است.")
                }
                val formatVersion = hdr.getLong(4)
                val manifestSize = hdr.getLong(12)
                val metadataSigSize = if (formatVersion >= 2L) hdr.getInt(20).toLong() and 0xFFFFFFFFL else 0L
                if (manifestSize <= 0L || manifestSize > 64L * 1024L * 1024L) {
                    throw IllegalStateException("اندازه مانیفست payload نامعتبر است: $manifestSize")
                }
                val manifestBytes = readChannelExact(channel, baseOffset + 24L, manifestSize.toInt())
                val dataBaseOffset = baseOffset + 24L + manifestSize + metadataSigSize
                val parsed = parseManifestProtobuf(manifestBytes)
                onLog("پکیج OTA payload.bin خوانده شد: ${parsed.second.size} پارتیشن (blockSize=${parsed.first}) ✅")
                PayloadInspectResult(
                    sourceName = fileName,
                    payloadBaseOffset = baseOffset,
                    dataBaseOffset = dataBaseOffset,
                    blockSize = parsed.first,
                    partitions = parsed.second
                )
            }
        }
    }

    fun extractPartitionToUri(
        resolver: ContentResolver,
        payloadUri: Uri,
        inspect: PayloadInspectResult,
        partition: PayloadPartitionInfo,
        destUri: Uri,
        cacheDir: File,
        onLog: (String) -> Unit,
        onProgress: (doneOps: Int, totalOps: Int) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): Pair<Long, String> {
        val pfd = resolver.openFileDescriptor(payloadUri, "r")
            ?: throw IllegalStateException("دسترسی خواندن payload.bin برقرار نشد.")
        val tempOut = File(cacheDir, "payload_extract_${partition.name}.img")
        if (tempOut.exists()) tempOut.delete()

        val blockSize = inspect.blockSize.toLong()
        val totalOps = maxOf(1, partition.operations.size)
        val ioBuf = ByteArray(128 * 1024)
        val zeroBlock = ByteArray(inspect.blockSize)

        try {
            pfd.use { fd ->
                FileInputStream(fd.fileDescriptor).use { fis ->
                    val channel = fis.channel
                    RandomAccessFile(tempOut, "rw").use { raf ->
                        if (partition.sizeBytes > 0L) {
                            raf.setLength(partition.sizeBytes)
                        }
                        for ((opIdx, op) in partition.operations.withIndex()) {
                            if (isCancelled()) throw java.util.concurrent.CancellationException("استخراج توسط کاربر لغو شد.")
                            onProgress(opIdx + 1, totalOps)

                            if (op.type == OP_ZERO) {
                                for (ext in op.dstExtents) {
                                    if (ext.startBlock < 0L || ext.numBlocks < 0L) {
                                        throw IllegalStateException("بازه نامعتبر در پارتیشن ${partition.name}")
                                    }
                                    raf.seek(ext.startBlock * blockSize)
                                    for (b in 0L until ext.numBlocks) {
                                        raf.write(zeroBlock)
                                    }
                                }
                                continue
                            }

                            if (op.dataLength <= 0L || op.dataLength > 256L * 1024L * 1024L) {
                                throw IllegalStateException("اندازه عملیات نامعتبر در پارتیشن ${partition.name}: ${op.dataLength}")
                            }
                            val compressedBytes = readChannelExact(
                                channel = channel,
                                offset = inspect.dataBaseOffset + op.dataOffset,
                                size = op.dataLength.toInt()
                            )

                            val rawStream: InputStream = when (op.type) {
                                OP_REPLACE -> ByteArrayInputStream(compressedBytes)
                                OP_REPLACE_BZ -> BZip2CompressorInputStream(ByteArrayInputStream(compressedBytes))
                                OP_REPLACE_XZ -> XZInputStream(ByteArrayInputStream(compressedBytes))
                                else -> throw IllegalStateException(
                                    "نوع عملیات (${op.type}) این پارتیشن دلتا/پیشرفته است؛ این استخراج‌کننده برای رام‌های کامل (Full OTA: REPLACE/BZ2/XZ) طراحی شده است."
                                )
                            }

                            rawStream.use { stream ->
                                for (ext in op.dstExtents) {
                                    if (ext.startBlock < 0L || ext.numBlocks < 0L) {
                                        throw IllegalStateException("بازه نامعتبر در پارتیشن ${partition.name}")
                                    }
                                    var remaining = ext.numBlocks * blockSize
                                    raf.seek(ext.startBlock * blockSize)
                                    while (remaining > 0L) {
                                        val want = minOf(remaining, ioBuf.size.toLong()).toInt()
                                        val read = stream.read(ioBuf, 0, want)
                                        if (read < 0) break
                                        raf.write(ioBuf, 0, read)
                                        remaining -= read.toLong()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Compute SHA-256 and stream to destination Uri
            val md = MessageDigest.getInstance("SHA-256")
            val outSize = tempOut.length()
            resolver.openOutputStream(destUri, "w")?.use { outStream ->
                tempOut.inputStream().use { inStream ->
                    while (true) {
                        if (isCancelled()) throw java.util.concurrent.CancellationException("استخراج توسط کاربر لغو شد.")
                        val n = inStream.read(ioBuf)
                        if (n <= 0) break
                        md.update(ioBuf, 0, n)
                        outStream.write(ioBuf, 0, n)
                    }
                    outStream.flush()
                }
            } ?: throw IllegalStateException("امکان نوشتن در فایل خروجی وجود ندارد.")

            val actualHex = md.digest().joinToString("") { "%02x".format(Locale.US, it.toInt() and 0xFF) }
            val matchText = if (partition.expectedSha256Hex.isNotBlank()) {
                if (actualHex.equals(partition.expectedSha256Hex, ignoreCase = true)) {
                    "SHA-256 VERIFIED ✅"
                } else {
                    "SHA-256 MISMATCH (expected=${partition.expectedSha256Hex.take(12)}..., got=${actualHex.take(12)}...)"
                }
            } else "SHA-256=${actualHex.take(16)}..."

            onLog("پارتیشن ${partition.name}.img استخراج شد ($outSize بایت · $matchText) ✅")
            return Pair(outSize, matchText)
        } finally {
            runCatching { tempOut.delete() }
        }
    }

    // =========================================================================
    // Minimal AOSP DeltaArchiveManifest Protobuf Wire Decoder
    // =========================================================================

    private class ProtoReader(private val data: ByteArray, private val start: Int = 0, private val end: Int = data.size) {
        var pos = start
        fun hasMore(): Boolean = pos < end

        fun readVarint(): Long {
            var res = 0L
            var shift = 0
            while (pos < end) {
                val b = data[pos++].toInt() and 0xFF
                res = res or ((b and 0x7F).toLong() shl shift)
                if ((b and 0x80) == 0) return res
                shift += 7
                if (shift >= 64) throw IllegalStateException("Malformed protobuf varint")
            }
            throw IllegalStateException("Unexpected EOF in protobuf varint")
        }

        fun readBytesSlice(): ByteArray {
            val len = readVarint().toInt()
            if (len < 0 || pos + len > end) throw IllegalStateException("Invalid protobuf bytes len=$len")
            val slice = data.copyOfRange(pos, pos + len)
            pos += len
            return slice
        }

        fun skipField(wireType: Int) {
            when (wireType) {
                0 -> readVarint()
                1 -> {
                    if (pos + 8 > end) throw IllegalStateException("Unexpected EOF in fixed64")
                    pos += 8
                }
                2 -> {
                    val lenLong = readVarint()
                    if (lenLong < 0L || lenLong > (end - pos).toLong()) {
                        throw IllegalStateException("Invalid protobuf skip len=$lenLong")
                    }
                    pos += lenLong.toInt()
                }
                5 -> {
                    if (pos + 4 > end) throw IllegalStateException("Unexpected EOF in fixed32")
                    pos += 4
                }
                else -> throw IllegalStateException("Unsupported wireType=$wireType")
            }
        }
    }

    private fun parseManifestProtobuf(bytes: ByteArray): Pair<Int, List<PayloadPartitionInfo>> {
        var blockSize = 4096
        val parts = mutableListOf<PayloadPartitionInfo>()
        val reader = ProtoReader(bytes)
        while (reader.hasMore()) {
            val tag = reader.readVarint()
            val field = (tag ushr 3).toInt()
            val wire = (tag and 0x07).toInt()
            when {
                field == 3 && wire == 0 -> blockSize = reader.readVarint().toInt().coerceAtLeast(512)
                field == 13 && wire == 2 -> parts.add(parsePartitionUpdate(reader.readBytesSlice()))
                else -> reader.skipField(wire)
            }
        }
        return Pair(blockSize, parts)
    }

    private fun parsePartitionUpdate(bytes: ByteArray): PayloadPartitionInfo {
        var name = ""
        var sizeBytes = 0L
        var shaHex = ""
        val ops = mutableListOf<PayloadInstallOp>()
        val r = ProtoReader(bytes)
        while (r.hasMore()) {
            val tag = r.readVarint()
            val field = (tag ushr 3).toInt()
            val wire = (tag and 0x07).toInt()
            when {
                field == 1 && wire == 2 -> name = String(r.readBytesSlice(), Charsets.UTF_8)
                field == 7 && wire == 2 -> {
                    val (sz, hx) = parsePartitionInfo(r.readBytesSlice())
                    sizeBytes = sz
                    shaHex = hx
                }
                field == 8 && wire == 2 -> ops.add(parseInstallOperation(r.readBytesSlice()))
                else -> r.skipField(wire)
            }
        }
        return PayloadPartitionInfo(name = name, sizeBytes = sizeBytes, expectedSha256Hex = shaHex, operations = ops)
    }

    private fun parsePartitionInfo(bytes: ByteArray): Pair<Long, String> {
        var sz = 0L
        var hx = ""
        val r = ProtoReader(bytes)
        while (r.hasMore()) {
            val tag = r.readVarint()
            val field = (tag ushr 3).toInt()
            val wire = (tag and 0x07).toInt()
            when {
                field == 1 && wire == 0 -> sz = r.readVarint()
                field == 2 && wire == 2 -> hx = r.readBytesSlice().joinToString("") { "%02x".format(Locale.US, it.toInt() and 0xFF) }
                else -> r.skipField(wire)
            }
        }
        return Pair(sz, hx)
    }

    private fun parseInstallOperation(bytes: ByteArray): PayloadInstallOp {
        var type = 0
        var dataOffset = 0L
        var dataLength = 0L
        val extents = mutableListOf<PayloadExtent>()
        val r = ProtoReader(bytes)
        while (r.hasMore()) {
            val tag = r.readVarint()
            val field = (tag ushr 3).toInt()
            val wire = (tag and 0x07).toInt()
            when {
                field == 1 && wire == 0 -> type = r.readVarint().toInt()
                field == 2 && wire == 0 -> dataOffset = r.readVarint()
                field == 3 && wire == 0 -> dataLength = r.readVarint()
                field == 6 && wire == 2 -> extents.add(parseExtent(r.readBytesSlice()))
                else -> r.skipField(wire)
            }
        }
        return PayloadInstallOp(type = type, dataOffset = dataOffset, dataLength = dataLength, dstExtents = extents)
    }

    private fun parseExtent(bytes: ByteArray): PayloadExtent {
        var startBlock = 0L
        var numBlocks = 0L
        val r = ProtoReader(bytes)
        while (r.hasMore()) {
            val tag = r.readVarint()
            val field = (tag ushr 3).toInt()
            val wire = (tag and 0x07).toInt()
            when {
                field == 1 && wire == 0 -> startBlock = r.readVarint()
                field == 2 && wire == 0 -> numBlocks = r.readVarint()
                else -> r.skipField(wire)
            }
        }
        return PayloadExtent(startBlock = startBlock, numBlocks = numBlocks)
    }

    // =========================================================================
    // Anti-IMEI Loss Vital Partition Backup + SHA-256 Verification
    // =========================================================================

    val VITAL_IMEI_PARTITIONS = listOf(
        "efs", "sec_efs", "modemst1", "modemst2", "fsg", "fsc",
        "nvram", "nvdata", "nvcfg", "proinfo", "persist", "protect1", "protect2"
    )

    fun backupVitalPartitionsWithSha256(
        context: Context,
        onTargetOtg: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        onLog: (String) -> Unit
    ): VitalBackupSummary {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val results = mutableListOf<Pair<String, String>>()

        if (onTargetOtg) {
            val adb = activeAdb ?: throw IllegalStateException("گوشی دوم در حالت ADB متصل نیست.")
            val modelRaw = runCatching { adb.shell("getprop ro.product.model", 4000).trim() }.getOrDefault("Target")
            val safeModel = modelRaw.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "Target" }
            val outDir = "/sdcard/OTGFlashTool/VitalBackups/${safeModel}_$ts"

            val script = buildString {
                append("mkdir -p '").append(outDir).append("'; ")
                append("touch '").append(outDir).append("/MANIFEST_SHA256.txt'; ")
                for (p in VITAL_IMEI_PARTITIONS) {
                    append("for b in /dev/block/bootdevice/by-name/").append(p)
                    append(" /dev/block/by-name/").append(p)
                    append(" /dev/block/platform/*/by-name/").append(p)
                    append(" /dev/block/platform/*/*/by-name/").append(p).append("; do ")
                    append("if [ -e \"\$b\" ]; then ")
                    append("dd if=\"\$b\" of='").append(outDir).append('/').append(p).append(".img' bs=4096 2>/dev/null && sync; ")
                    append("H=\$(sha256sum '").append(outDir).append('/').append(p).append(".img' 2>/dev/null | cut -d' ' -f1); ")
                    append("echo \"VITAL|").append(p).append("|\${H:-ok}\" >> '").append(outDir).append("/MANIFEST_SHA256.txt'; ")
                    append("echo \"VITAL|").append(p).append("|\${H:-ok}\"; break; fi; done; ")
                }
            }
            val execCmd = if (adb.adbMode == "recovery") script else "su -c " + "'" + script.replace("'", "'\"'\"'") + "'"
            val raw = adb.shell(execCmd, timeoutMs = 120000)
            onLog("Anti-IMEI Backup:\n$raw")
            raw.lines().filter { it.startsWith("VITAL|") }.forEach { line ->
                val parts = line.split('|', limit = 3)
                if (parts.size == 3) results.add(parts[1] to parts[2])
            }
            if (results.isEmpty()) {
                throw IllegalStateException("پارتیشن‌های حیاتی IMEI در دسترس نیستند (گوشی دوم باید در TWRP یا دارای دسترسی Root باشد).")
            }
            return VitalBackupSummary(outDir, results)
        } else {
            val shizuku = ShizukuEngine.readPassiveStatus(context)
            val useSuiRoot = !rootGranted && shizuku.isRootMode
            if (!rootGranted && !useSuiRoot) {
                throw IllegalStateException("برای بکاپ پارتیشن‌های IMEI این گوشی، Root Opt-In یا Shizuku Sui لازم است.")
            }
            val safeModel = Build.MODEL.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "Host" }
            val outDir = "/sdcard/OTGFlashTool/VitalBackups/${safeModel}_$ts"
            val script = buildString {
                append("mkdir -p '").append(outDir).append("'; ")
                append("touch '").append(outDir).append("/MANIFEST_SHA256.txt'; ")
                for (p in VITAL_IMEI_PARTITIONS) {
                    append("for b in /dev/block/bootdevice/by-name/").append(p)
                    append(" /dev/block/by-name/").append(p)
                    append(" /dev/block/platform/*/by-name/").append(p)
                    append(" /dev/block/platform/*/*/by-name/").append(p).append("; do ")
                    append("if [ -e \"\$b\" ]; then ")
                    append("dd if=\"\$b\" of='").append(outDir).append('/').append(p).append(".img' bs=4096 2>/dev/null && sync; ")
                    append("H=\$(sha256sum '").append(outDir).append('/').append(p).append(".img' 2>/dev/null | cut -d' ' -f1); ")
                    append("echo \"VITAL|").append(p).append("|\${H:-ok}\" >> '").append(outDir).append("/MANIFEST_SHA256.txt'; ")
                    append("echo \"VITAL|").append(p).append("|\${H:-ok}\"; break; fi; done; ")
                }
            }
            val res = RootEngine.execPrivileged(context, useSuiRoot, script, timeoutSec = 120L)
            onLog("Host Anti-IMEI Backup:\n${res.combined}")
            res.stdout.lines().filter { it.startsWith("VITAL|") }.forEach { line ->
                val parts = line.split('|', limit = 3)
                if (parts.size == 3) results.add(parts[1] to parts[2])
            }
            if (results.isEmpty()) {
                throw IllegalStateException("هیچ پارتیشن EFS/NVRAM قابل بکاپ‌گیری روی این گوشی یافت نشد.")
            }
            return VitalBackupSummary(outDir, results)
        }
    }
}
