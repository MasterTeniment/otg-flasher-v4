package com.otgflashtool.app.tools

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.otgflashtool.app.protocol.BrandFirmwareStep
import com.otgflashtool.app.protocol.BrandPackageStepType
import com.otgflashtool.app.usb.UsbBinding
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.ZipInputStream

data class UnisocPacEntry(
    val fileId: String,
    val fileName: String,
    val dataOffset: Long,
    val fileSize: Long,
    val fileFlag: Int
)

data class ParsedPackageReport(
    val kind: String,
    val title: String,
    val summary: String,
    val details: List<String>,
    val pacEntries: List<UnisocPacEntry> = emptyList()
)

data class FileChecksumReport(
    val fileName: String,
    val sizeBytes: Long,
    val md5: String,
    val sha1: String,
    val sha256: String,
    val crc32: String,
    val elapsedMs: Long
)

data class EcosystemToolEntry(
    val name: String,
    val originGroup: String,
    val integratedFeature: String
)

object MultiAppToolboxEngine {

    private const val PAC_MAGIC = 0xFFFAFFFA.toInt()

    // =========================================================================
    // 1. Sony Xperia S1 Flashmode Protocol (newflasher / Xperia FlashTool)
    // =========================================================================

    fun buildSonyS1Packet(cmd: Int, flags: Int, data: ByteArray = ByteArray(0)): ByteArray {
        val header = ByteArray(13)
        ByteBuffer.wrap(header, 0, 12).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(cmd)
            putInt(flags)
            putInt(data.size)
        }
        var xorAcc = 0
        for (i in 0 until 12) {
            xorAcc = xorAcc xor (header[i].toInt() and 0xFF)
        }
        header[12] = xorAcc.toByte()

        val crc = CRC32().apply { update(data) }.value.toInt()
        val full = ByteArray(13 + data.size + 4)
        System.arraycopy(header, 0, full, 0, 13)
        if (data.isNotEmpty()) {
            System.arraycopy(data, 0, full, 13, data.size)
        }
        ByteBuffer.wrap(full, 13 + data.size, 4).order(ByteOrder.BIG_ENDIAN).putInt(crc)
        return full
    }

    fun querySonyS1Vars(binding: UsbBinding, onLog: (String) -> Unit): List<String> {
        val details = mutableListOf(
            "VID=0x%04X PID=0x%04X · EP OUT=0x%02X · IN=0x%02X".format(
                Locale.US,
                binding.device.vendorId,
                binding.device.productId,
                binding.epOut.address,
                binding.epIn.address
            )
        )
        // Standard S1 v1/v2 GetVar command (cmd = 0x01, flags = 0x00)
        val probe = buildSonyS1Packet(cmd = 0x01, flags = 0x00, data = ByteArray(0))
        val wr = runCatching {
            binding.connection.bulkTransfer(binding.epOut, probe, probe.size, 900)
        }.getOrDefault(-1)

        if (wr == probe.size) {
            val rx = ByteArray(1024)
            val rd = runCatching {
                binding.connection.bulkTransfer(binding.epIn, rx, rx.size, 1000)
            }.getOrDefault(-1)
            if (rd >= 17) {
                val bb = ByteBuffer.wrap(rx, 0, rd).order(ByteOrder.BIG_ENDIAN)
                val replyCmd = bb.getInt(0)
                val replyFlags = bb.getInt(4)
                val replyLen = bb.getInt(8).coerceIn(0, maxOf(0, rd - 17))
                val asciiText = if (replyLen > 0) {
                    String(rx, 13, replyLen, Charsets.UTF_8)
                        .replace(Regex("[^\\x20-\\x7E;]"), " ")
                        .trim()
                } else {
                    ""
                }
                details.add("S1 Reply: cmd=0x%02X flags=0x%02X len=%d".format(Locale.US, replyCmd, replyFlags, replyLen))
                if (asciiText.isNotBlank()) {
                    details.add("S1 Info: ${asciiText.take(180)}")
                }
                onLog("پاسخ پروتکل S1 سونی دریافت شد (cmd=0x%02X · %dB) ✅".format(Locale.US, replyCmd, replyLen))
            } else {
                details.add("S1 Loader handshake waiting (GordonGate 0x0FCE:0x%04X) — S1 Flashmode packet builder ready.".format(Locale.US, binding.device.productId))
            }
        } else {
            details.add("S1 Flashmode port attached (PID=0x%04X).".format(Locale.US, binding.device.productId))
        }
        details.add("Tip: Hold Vol DOWN + plug USB for Green LED S1 (.ftf/.sin); hold Vol UP for Blue LED Fastboot (.img).")
        return details
    }

    // =========================================================================
    // 2. Unisoc / Spreadtrum HDLC 0x7E + CRC16-CCITT (spd_dump)
    // =========================================================================

    fun crc16Spreadtrum(data: ByteArray, offset: Int = 0, length: Int = data.size): Int {
        var crc = 0
        for (i in offset until (offset + length)) {
            crc = crc xor ((data[i].toInt() and 0xFF) shl 8)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc and 0xFFFF
    }

    fun encodeUnisocHdlcFrame(cmdType: Int, payload: ByteArray = ByteArray(0)): ByteArray {
        val raw = ByteArray(4 + payload.size)
        raw[0] = ((cmdType ushr 8) and 0xFF).toByte()
        raw[1] = (cmdType and 0xFF).toByte()
        raw[2] = ((payload.size ushr 8) and 0xFF).toByte()
        raw[3] = (payload.size and 0xFF).toByte()
        if (payload.isNotEmpty()) {
            System.arraycopy(payload, 0, raw, 4, payload.size)
        }
        val crc = crc16Spreadtrum(raw)
        val out = ByteArrayOutputStream(raw.size + 8)
        out.write(0x7E)
        fun writeEscaped(b: Int) {
            when (b and 0xFF) {
                0x7E -> {
                    out.write(0x7D)
                    out.write(0x5E)
                }
                0x7D -> {
                    out.write(0x7D)
                    out.write(0x5D)
                }
                else -> out.write(b and 0xFF)
            }
        }
        for (b in raw) writeEscaped(b.toInt())
        writeEscaped((crc ushr 8) and 0xFF)
        writeEscaped(crc and 0xFF)
        out.write(0x7E)
        return out.toByteArray()
    }

    fun decodeUnisocHdlcFrame(bytes: ByteArray, len: Int): Pair<Int, String>? {
        if (len < 6) return null
        val start = (0 until len).firstOrNull { bytes[it] == 0x7E.toByte() } ?: return null
        val end = (start + 1 until len).firstOrNull { bytes[it] == 0x7E.toByte() } ?: len
        val decoded = ByteArrayOutputStream()
        var idx = start + 1
        while (idx < end) {
            val b = bytes[idx].toInt() and 0xFF
            if (b == 0x7D && idx + 1 < end) {
                idx++
                decoded.write((bytes[idx].toInt() and 0xFF) xor 0x20)
            } else {
                decoded.write(b)
            }
            idx++
        }
        val arr = decoded.toByteArray()
        if (arr.size < 4) return null
        val rspType = ((arr[0].toInt() and 0xFF) shl 8) or (arr[1].toInt() and 0xFF)
        val ascii = if (arr.size > 6) {
            String(arr, 4, arr.size - 6, Charsets.US_ASCII)
                .replace(Regex("[^\\x20-\\x7E]"), "")
                .trim()
        } else {
            ""
        }
        return rspType to ascii
    }

    fun probeUnisocHdlcConnect(binding: UsbBinding, onLog: (String) -> Unit): List<String> {
        val details = mutableListOf(
            "VID=0x1782 PID=0x%04X · OUT=0x%02X · IN=0x%02X".format(
                Locale.US,
                binding.device.productId,
                binding.epOut.address,
                binding.epIn.address
            )
        )
        // Step 1: BSL_CMD_CHECK_BAUD (0x7E)
        val baudSync = byteArrayOf(0x7E)
        val rx = ByteArray(256)
        runCatching { binding.connection.bulkTransfer(binding.epOut, baudSync, 1, 600) }
        val rd1 = runCatching { binding.connection.bulkTransfer(binding.epIn, rx, rx.size, 600) }.getOrDefault(-1)
        if (rd1 > 0) {
            decodeUnisocHdlcFrame(rx, rd1)?.let { (rsp, ascii) ->
                details.add("BSL_CHECK_BAUD Reply: 0x%04X %s".format(Locale.US, rsp, ascii).trim())
            }
        }
        // Step 2: BSL_CMD_CONNECT (0x0000) in HDLC + CRC16
        val connectFrame = encodeUnisocHdlcFrame(0x0000)
        val wr2 = runCatching {
            binding.connection.bulkTransfer(binding.epOut, connectFrame, connectFrame.size, 700)
        }.getOrDefault(-1)
        if (wr2 == connectFrame.size) {
            val rd2 = runCatching {
                binding.connection.bulkTransfer(binding.epIn, rx, rx.size, 700)
            }.getOrDefault(-1)
            if (rd2 > 0) {
                decodeUnisocHdlcFrame(rx, rd2)?.let { (rsp, ascii) ->
                    details.add("BSL_CONNECT Reply: 0x%04X %s".format(Locale.US, rsp, ascii).trim())
                    onLog("پروتکل Unisoc HDLC 0x7E پاسخ داد (0x%04X) ✅".format(Locale.US, rsp))
                }
            }
        }
        details.add("Used by: itel, Tecno, Infinix, Nokia C-series, ZTE & Realme C-series Spreadtrum/Unisoc.")
        return details
    }

    // =========================================================================
    // 3. Sony .ftf, Unisoc .pac & AnyKernel3 .zip Inspectors + .pac Extractor
    // =========================================================================

    fun inspectAnyFirmwareOrKernelPackage(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String
    ): ParsedPackageReport {
        val lower = fileName.lowercase(Locale.US)
        return when {
            lower.endsWith(".pac") -> inspectUnisocPac(resolver, uri, fileName)
            lower.endsWith(".ftf") -> inspectSonyFtf(resolver, uri, fileName)
            else -> inspectAnyKernelOrZip(resolver, uri, fileName)
        }
    }

    private fun inspectSonyFtf(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String
    ): ParsedPackageReport {
        val manifestLines = mutableListOf<String>()
        val sinEntries = mutableListOf<String>()
        var otherCount = 0

        resolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(BufferedInputStream(raw, 64 * 1024)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (!entry.isDirectory) {
                        val name = entry.name
                        val base = name.substringAfterLast('/')
                        when {
                            name.equals("META-INF/MANIFEST.MF", ignoreCase = true) -> {
                                val text = readCappedBytes(zis, 64 * 1024).toString(Charsets.UTF_8)
                                text.lineSequence()
                                    .map { it.trim() }
                                    .filter {
                                        it.startsWith("device:", true) ||
                                            it.startsWith("version:", true) ||
                                            it.startsWith("branding:", true) ||
                                            it.startsWith("revision:", true) ||
                                            it.startsWith("cdf", true)
                                    }
                                    .forEach { manifestLines.add(it) }
                            }
                            base.endsWith(".sin", ignoreCase = true) -> {
                                val hdr = ByteArray(16)
                                val r = zis.read(hdr)
                                val sinVer = detectSinVersion(hdr, r)
                                val mb = if (entry.size > 0) "${entry.size / (1024 * 1024)} MB" else "? MB"
                                sinEntries.add("$base [$sinVer · $mb]")
                            }
                            else -> otherCount++
                        }
                    }
                    zis.closeEntry()
                }
            }
        } ?: throw IllegalStateException("امکان باز کردن فایل .ftf وجود ندارد.")

        val details = buildList {
            addAll(manifestLines)
            add("SIN Images (${sinEntries.size}) · Other entries ($otherCount):")
            addAll(sinEntries.take(28))
            if (sinEntries.size > 28) add("... (+${sinEntries.size - 28} more .sin partitions)")
        }

        return ParsedPackageReport(
            kind = "SONY_FTF",
            title = "Sony Xperia FTF Package ($fileName)",
            summary = "${sinEntries.size} SIN partitions" + (manifestLines.firstOrNull()?.let { " · $it" } ?: ""),
            details = details
        )
    }

    private fun detectSinVersion(hdr: ByteArray, readLen: Int): String {
        if (readLen < 4) return "SIN"
        if (hdr[0] == 0x53.toByte() && hdr[1] == 0x49.toByte() && hdr[2] == 0x4E.toByte()) {
            return "SIN v4/Tar"
        }
        val v = hdr[0].toInt() and 0xFF
        return if (v in 1..4) "SIN v$v" else "SIN"
    }

    private fun inspectUnisocPac(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String
    ): ParsedPackageReport {
        resolver.openInputStream(uri)?.use { raw ->
            val bis = BufferedInputStream(raw, 128 * 1024)
            val hdr = readExactOrLess(bis, 2124)
            if (hdr.size < 1096) {
                throw IllegalStateException("فایل «$fileName» ساختار معتبر Spreadtrum/Unisoc PAC ندارد.")
            }

            val pacVersion = decodeUtf16LeZ(hdr, 0, 48).ifBlank { "?" }
            val prdName = decodeUtf16LeZ(hdr, 56, 512).ifBlank { "?" }
            val prdVersion = decodeUtf16LeZ(hdr, 568, 512).ifBlank { "?" }
            val fileCount = readLeInt(hdr, 1080).coerceIn(0, 256)
            val tableOffset = (readLeInt(hdr, 1084).toLong() and 0xFFFFFFFFL)
                .takeIf { it in 1088L..65536L } ?: 2124L
            val magicOk = hdr.size >= 2124 && readLeInt(hdr, 2120) == PAC_MAGIC

            val toSkip = (tableOffset - hdr.size.toLong()).coerceAtLeast(0L)
            if (toSkip > 0L) skipFully(bis, toSkip)

            val entries = mutableListOf<UnisocPacEntry>()
            val entryProbeBuf = ByteArray(4096)
            for (i in 0 until fileCount) {
                val sizePrefix = readExactOrLess(bis, 4)
                if (sizePrefix.size < 4) break
                val structSize = readLeInt(sizePrefix, 0)
                if (structSize < 1560 || structSize > 4096) break
                val remain = structSize - 4
                val body = readExactOrLess(bis, remain)
                if (body.size < remain) break

                System.arraycopy(sizePrefix, 0, entryProbeBuf, 0, 4)
                System.arraycopy(body, 0, entryProbeBuf, 4, remain)

                val fileId = decodeUtf16LeZ(entryProbeBuf, 4, 512)
                val nameInPac = decodeUtf16LeZ(entryProbeBuf, 516, 512)
                val fSize = readLeInt(entryProbeBuf, 1540).toLong() and 0xFFFFFFFFL
                val fFlag = readLeInt(entryProbeBuf, 1544)
                val dataOffset = readLeInt(entryProbeBuf, 1552).toLong() and 0xFFFFFFFFL

                if (fileId.isNotBlank() || nameInPac.isNotBlank()) {
                    entries.add(
                        UnisocPacEntry(
                            fileId = fileId.ifBlank { nameInPac },
                            fileName = nameInPac.ifBlank { fileId }.substringAfterLast('\\').substringAfterLast('/'),
                            dataOffset = dataOffset,
                            fileSize = fSize,
                            fileFlag = fFlag
                        )
                    )
                }
            }

            val nonEmpty = entries.count { it.fileSize > 0L }
            val details = buildList {
                add("PAC Format: $pacVersion · Magic=${if (magicOk) "0xFFFAFFFA ✅" else "Compat"}")
                add("Product: $prdName")
                add("Firmware: $prdVersion")
                add("Total Records: ${entries.size} ($nonEmpty downloadable files)")
            }

            return ParsedPackageReport(
                kind = "UNISOC_PAC",
                title = "Unisoc / Spreadtrum PAC ($prdName)",
                summary = "$prdVersion · $nonEmpty files",
                details = details,
                pacEntries = entries
            )
        } ?: throw IllegalStateException("امکان باز کردن فایل .pac وجود ندارد.")
    }

    fun extractUnisocPacEntry(
        context: Context,
        pacUri: Uri,
        entry: UnisocPacEntry
    ): String {
        require(entry.fileSize > 0L && entry.dataOffset > 0L) {
            "این رکورد داخل PAC فایل باینری قابل استخراج ندارد (${entry.fileId})."
        }
        val safeName = entry.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "${entry.fileId}.bin" }

        context.contentResolver.openInputStream(pacUri)?.use { raw ->
            val bis = BufferedInputStream(raw, 128 * 1024)
            skipFully(bis, entry.dataOffset)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/OTGFlashTool/PAC_Extract")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val itemUri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("ساخت فایل خروجی در Downloads ناموفق بود.")
                try {
                    context.contentResolver.openOutputStream(itemUri)?.use { out ->
                        copyBounded(bis, out, entry.fileSize)
                    } ?: throw IllegalStateException("امکان نوشتن در MediaStore وجود ندارد.")
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    context.contentResolver.update(itemUri, values, null, null)
                } catch (t: Throwable) {
                    runCatching { context.contentResolver.delete(itemUri, null, null) }
                    throw t
                }
                return "Downloads/OTGFlashTool/PAC_Extract/$safeName"
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "OTGFlashTool/PAC_Extract"
                ).apply { mkdirs() }
                val outFile = File(dir, safeName)
                FileOutputStream(outFile).use { out ->
                    copyBounded(bis, out, entry.fileSize)
                }
                return outFile.absolutePath
            }
        } ?: throw IllegalStateException("امکان خواندن فایل .pac برای استخراج وجود ندارد.")
    }

    private fun inspectAnyKernelOrZip(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String
    ): ParsedPackageReport {
        var akScript: String? = null
        val detectedImages = mutableListOf<String>()
        var totalEntries = 0
        var hasUpdateBinary = false

        resolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(BufferedInputStream(raw, 64 * 1024)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (!entry.isDirectory) {
                        totalEntries++
                        val norm = entry.name.replace('\\', '/').trimStart('/')
                        val base = norm.substringAfterLast('/').lowercase(Locale.US)
                        when {
                            base == "anykernel.sh" -> {
                                akScript = readCappedBytes(zis, 64 * 1024).toString(Charsets.UTF_8)
                            }
                            norm.equals("META-INF/com/google/android/update-binary", ignoreCase = true) -> {
                                hasUpdateBinary = true
                            }
                            base in setOf("image", "image.gz", "image.gz-dtb", "image.lz4-dtb", "dtbo.img", "dtb", "boot.img", "init_boot.img", "payload.bin") -> {
                                detectedImages.add(base)
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }
        } ?: throw IllegalStateException("فایل ZIP باز نشد.")

        val ak = akScript
        if (ak != null) {
            val props = parseAnyKernelProperties(ak)
            return ParsedPackageReport(
                kind = "ANYKERNEL3",
                title = "AnyKernel3 Kernel Package ($fileName)",
                summary = props.firstOrNull() ?: "AnyKernel3 Flashable Kernel",
                details = buildList {
                    addAll(props)
                    if (detectedImages.isNotEmpty()) {
                        add("Kernel / DTB Artifacts: ${detectedImages.joinToString(", ")}")
                    }
                    add("Archive Entries: $totalEntries")
                }
            )
        }

        return ParsedPackageReport(
            kind = "ZIP_PACKAGE",
            title = "Android ZIP Archive ($fileName)",
            summary = "$totalEntries entries · update-binary=$hasUpdateBinary",
            details = buildList {
                add("Flashable Recovery Script (update-binary): ${if (hasUpdateBinary) "Yes ✅" else "No"}")
                if (detectedImages.isNotEmpty()) {
                    add("Key Images: ${detectedImages.joinToString(", ")}")
                }
                add("Total Files Inside Archive: $totalEntries")
            }
        )
    }

    private fun parseAnyKernelProperties(script: String): List<String> {
        val out = mutableListOf<String>()
        val interestingKeys = listOf(
            "kernel.string",
            "do.devicecheck",
            "do.modules",
            "do.systemless",
            "do.cleanup",
            "device.name1",
            "device.name2",
            "device.name3",
            "device.name4",
            "device.name5",
            "block",
            "is_slot_device",
            "ramdisk_compression"
        )
        script.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("#") && it.contains("=") }
            .forEach { line ->
                val clean = line.removeSuffix(";").trim()
                val key = clean.substringBefore('=').trim()
                if (key in interestingKeys) {
                    val value = clean.substringAfter('=').trim().trim('"', '\'')
                    if (value.isNotBlank()) {
                        out.add("$key = $value")
                    }
                }
            }
        return out
    }

    // =========================================================================
    // 4. Xiaomi / AOSP / OnePlus Scripted Fastboot Parser (ROM Flasher / NekoFlash)
    // =========================================================================

    fun parseFastbootShellScript(
        scriptText: String,
        sourceName: String
    ): List<BrandFirmwareStep> {
        val steps = mutableListOf<BrandFirmwareStep>()
        var idx = 0
        for (rawLine in scriptText.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() ||
                trimmed.startsWith("#") ||
                trimmed.startsWith("REM ", ignoreCase = true) ||
                trimmed.startsWith("::") ||
                trimmed.startsWith("if ", ignoreCase = true) ||
                trimmed.startsWith("echo ", ignoreCase = true)
            ) {
                continue
            }
            if (!trimmed.contains("fastboot", ignoreCase = true)) continue

            // Strip `|| @echo ... ; exit 1` or `2>&1` suffixes
            val beforeChain = trimmed.split("||", "&&", ";").firstOrNull().orEmpty().trim()
            val tokens = beforeChain.split(Regex("\\s+")).filter {
                it.isNotBlank() &&
                    it != "$*" &&
                    it != "%*" &&
                    !it.endsWith("fastboot", ignoreCase = true) &&
                    !it.endsWith("fastboot.exe", ignoreCase = true) &&
                    !it.startsWith("-s")
            }
            if (tokens.isEmpty()) continue

            val cmd = tokens[0].lowercase(Locale.US)
            when (cmd) {
                "flash" -> {
                    val part = tokens.getOrNull(1).orEmpty().trim()
                    val rawPath = tokens.getOrNull(2).orEmpty()
                        .replace("`dirname $0`/", "")
                        .replace("$(dirname $0)/", "")
                        .replace("%~dp0", "")
                        .replace('\\', '/')
                        .trim('"', '\'', '/')
                    if (part.isNotBlank() && rawPath.isNotBlank()) {
                        val isWipePart = part.equals("userdata", ignoreCase = true)
                        steps.add(
                            BrandFirmwareStep(
                                id = "sh_${idx++}_${part}_${rawPath.substringAfterLast('/')}",
                                stepType = BrandPackageStepType.FLASH,
                                partition = part,
                                sourceEntryPath = rawPath,
                                enabled = !isWipePart,
                                note = sourceName.substringAfterLast('/')
                            )
                        )
                    }
                }
                "erase" -> {
                    val part = tokens.getOrNull(1).orEmpty().trim()
                    if (part.isNotBlank()) {
                        val wipeUser = part.equals("userdata", ignoreCase = true) ||
                            part.equals("metadata", ignoreCase = true)
                        steps.add(
                            BrandFirmwareStep(
                                id = "sh_${idx++}_erase_$part",
                                stepType = BrandPackageStepType.ERASE,
                                partition = part,
                                sourceEntryPath = "",
                                enabled = !wipeUser,
                                note = if (wipeUser) "erase:$part (اختیاری)" else "erase:$part"
                            )
                        )
                    }
                }
                "set_active" -> {
                    val slot = tokens.getOrNull(1).orEmpty().trim()
                    if (slot.isNotBlank()) {
                        steps.add(
                            BrandFirmwareStep(
                                id = "sh_${idx++}_slot_$slot",
                                stepType = BrandPackageStepType.SET_ACTIVE,
                                partition = "",
                                sourceEntryPath = "",
                                commandArg = "set_active:$slot",
                                enabled = true,
                                note = "set_active:$slot"
                            )
                        )
                    }
                }
                "oem" -> {
                    val arg = tokens.drop(1).joinToString(" ").trim()
                    if (arg.isNotBlank() && !arg.startsWith("edl", true)) {
                        steps.add(
                            BrandFirmwareStep(
                                id = "sh_${idx++}_oem_$arg",
                                stepType = BrandPackageStepType.OEM,
                                partition = "",
                                sourceEntryPath = "",
                                commandArg = "oem $arg",
                                enabled = true,
                                note = "oem $arg"
                            )
                        )
                    }
                }
            }
        }
        return steps
    }

    // =========================================================================
    // 5. Multi-Algorithm Streaming File Hash Checker (Androfus)
    // =========================================================================

    fun computeFileChecksums(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String
    ): FileChecksumReport {
        val t0 = System.currentTimeMillis()
        val md5 = MessageDigest.getInstance("MD5")
        val sha1 = MessageDigest.getInstance("SHA-1")
        val sha256 = MessageDigest.getInstance("SHA-256")
        val crc32 = CRC32()
        var total = 0L

        resolver.openInputStream(uri)?.use { raw ->
            val bis = BufferedInputStream(raw, 128 * 1024)
            val buf = ByteArray(128 * 1024)
            while (true) {
                val n = bis.read(buf)
                if (n <= 0) break
                md5.update(buf, 0, n)
                sha1.update(buf, 0, n)
                sha256.update(buf, 0, n)
                crc32.update(buf, 0, n)
                total += n.toLong()
            }
        } ?: throw IllegalStateException("امکان باز کردن فایل برای محاسبه هش وجود ندارد.")

        fun ByteArray.toHex(): String = joinToString("") { "%02x".format(Locale.US, it.toInt() and 0xFF) }

        return FileChecksumReport(
            fileName = fileName,
            sizeBytes = total,
            md5 = md5.digest().toHex(),
            sha1 = sha1.digest().toHex(),
            sha256 = sha256.digest().toHex(),
            crc32 = "%08x".format(Locale.US, crc32.value),
            elapsedMs = System.currentTimeMillis() - t0
        )
    }

    // =========================================================================
    // 6. Save Live Screenshot PNG & Export Logcat Snapshot (Bugjaeger / aShell You)
    // =========================================================================

    fun saveScreenshotPng(context: Context, pngBytes: ByteArray): String {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val name = "otg_screen_$ts.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/OTGFlashTool")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("خطا در ثبت تصویر در گالری.")
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pngBytes) }
                    ?: throw IllegalStateException("امکان نوشتن PNG وجود ندارد.")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            } catch (t: Throwable) {
                runCatching { context.contentResolver.delete(uri, null, null) }
                throw t
            }
            return "Pictures/OTGFlashTool/$name"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "OTGFlashTool"
            ).apply { mkdirs() }
            val file = File(dir, name)
            file.writeBytes(pngBytes)
            return file.absolutePath
        }
    }

    fun saveLogcatText(context: Context, logText: String): String {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val name = "otg_logcat_$ts.txt"
        val payload = logText.toByteArray(Charsets.UTF_8)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/OTGFlashTool")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("خطا در ایجاد فایل Logcat در Downloads.")
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(payload) }
                    ?: throw IllegalStateException("امکان نوشتن Logcat وجود ندارد.")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            } catch (t: Throwable) {
                runCatching { context.contentResolver.delete(uri, null, null) }
                throw t
            }
            return "Downloads/OTGFlashTool/$name"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "OTGFlashTool"
            ).apply { mkdirs() }
            val file = File(dir, name)
            file.writeBytes(payload)
            return file.absolutePath
        }
    }

    // =========================================================================
    // 7. Integrated Mobile-to-Mobile + External Flasher Capabilities Reference
    // =========================================================================

    fun ecosystemCatalog(isFa: Boolean): List<EcosystemToolEntry> = if (isFa) {
        listOf(
            EcosystemToolEntry("Bugjaeger Mobile ADB", "فهرست ابزارها", "نمایشگر زنده صفحه گوشی تاچ‌شکسته (Screenshot Mirror) + کنترل کلید/لمس + Shell/APK"),
            EcosystemToolEntry("aShell You", "فهرست ابزارها", "مانیتور زنده Logcat با فیلتر سطح V/D/I/W/E و تگ + خروجی متنی + ADB OTG"),
            EcosystemToolEntry("Leaf Flasher / FB Flasher", "فهرست ابزارها", "استخراج جریانی OTA payload.bin (CrAU)، پشتیبانی FastbootD و ADB Sideload بدون روت"),
            EcosystemToolEntry("ROM Flasher / NekoFlash", "فهرست و خارج فهرست", "خواندن و اجرای خودکار اسکریپت‌های flash_all.sh و flash_all.bat درون رام‌های شیائومی/AOSP"),
            EcosystemToolEntry("Xperia FlashTool / Newflasher", "فهرست و خارج فهرست", "شناسه GordonGate 0x0FCE:0xB00B/0x51DA، پکت‌های باینری S1 + خواندن .ftf و هدرهای .sin"),
            EcosystemToolEntry("spd_dump (Unisoc / Spreadtrum)", "خارج از فهرست", "فریمینگ HDLC 0x7E + CRC16، خواندن و استخراج مستقیم پارتیشن‌های فایل .pac"),
            EcosystemToolEntry("Kernel Flasher / AnyKernel3", "خارج از فهرست", "تحلیل کامل بسته‌های کرنل AnyKernel3 (anykernel.sh، کدنام دستگاه و بلوک هدف) + صف Flashify"),
            EcosystemToolEntry("Androfus / USB-Serial", "فهرست ابزارها", "محاسبه هم‌زمان MD5/SHA-1/SHA-256/CRC32 + درایور مبدل‌های UART (FTDI/CP210x/CH340/PL2303)"),
            EcosystemToolEntry("MTKClient / Qualcomm EDL / PixelFlasher / LADB", "خارج از فهرست", "سنک MediaTek BROM و ریبوت Preloader، هندشیک Sahara 9008، فلش پکیج Pixel و ADB بی‌سیم جفت‌شونده")
        )
    } else {
        listOf(
            EcosystemToolEntry("Bugjaeger Mobile ADB", "User List", "Live Target Screen Mirror for broken-touch phones + Remote Keys/Tap + ADB OTG"),
            EcosystemToolEntry("aShell You", "User List", "Live Logcat Viewer with V/D/I/W/E priority & tag filtering + log export"),
            EcosystemToolEntry("Leaf Flasher / FB Flasher", "User List", "Zero-root OTA payload.bin (CrAU) streaming extractor, FastbootD & ADB Sideload"),
            EcosystemToolEntry("ROM Flasher / NekoFlash", "List & External", "Auto-parses flash_all.sh & flash_all.bat inside Xiaomi/OnePlus/AOSP ROM ZIPs"),
            EcosystemToolEntry("Xperia FlashTool / Newflasher", "List & External", "GordonGate 0x0FCE:0xB00B/0x51DA, S1 binary packet probe & .ftf/.sin inspector"),
            EcosystemToolEntry("spd_dump (Unisoc / Spreadtrum)", "External", "HDLC 0x7E + CRC16-CCITT probe, .pac header/table parser & binary partition extractor"),
            EcosystemToolEntry("Kernel Flasher / AnyKernel3", "External", "AnyKernel3 anykernel.sh inspector + Flashify multi-ZIP queue execution"),
            EcosystemToolEntry("Androfus / USB-Serial", "User List", "Streaming MD5/SHA-1/SHA-256/CRC32 checksums + FTDI/CP210x/CH340/PL2303 UART detection"),
            EcosystemToolEntry("MTKClient / Qualcomm EDL / PixelFlasher / LADB", "External", "MTK BROM & Preloader reboot, Sahara EDL handshake, Pixel image-*.zip & Wireless ADB pairing")
        )
    }

    // =========================================================================
    // Binary & Stream Helpers
    // =========================================================================

    private fun readLeInt(buf: ByteArray, offset: Int): Int {
        if (offset + 4 > buf.size) return 0
        return (buf[offset].toInt() and 0xFF) or
            ((buf[offset + 1].toInt() and 0xFF) shl 8) or
            ((buf[offset + 2].toInt() and 0xFF) shl 16) or
            ((buf[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun decodeUtf16LeZ(buf: ByteArray, offset: Int, byteLen: Int): String {
        val end = minOf(buf.size, offset + byteLen)
        var actualEnd = offset
        while (actualEnd + 1 < end) {
            if (buf[actualEnd] == 0.toByte() && buf[actualEnd + 1] == 0.toByte()) break
            actualEnd += 2
        }
        if (actualEnd <= offset) return ""
        return String(buf, offset, actualEnd - offset, Charsets.UTF_16LE).trim()
    }

    private fun readExactOrLess(input: InputStream, count: Int): ByteArray {
        val out = ByteArray(count)
        var pos = 0
        while (pos < count) {
            val n = input.read(out, pos, count - pos)
            if (n <= 0) break
            pos += n
        }
        return if (pos == count) out else out.copyOf(pos)
    }

    private fun skipFully(input: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        val discard = ByteArray(64 * 1024)
        while (remaining > 0L) {
            val s = input.skip(remaining)
            if (s > 0L) {
                remaining -= s
            } else {
                val n = input.read(discard, 0, minOf(discard.size.toLong(), remaining).toInt())
                if (n <= 0) break
                remaining -= n.toLong()
            }
        }
    }

    private fun copyBounded(input: InputStream, output: java.io.OutputStream, totalBytes: Long) {
        var remaining = totalBytes
        val buf = ByteArray(64 * 1024)
        while (remaining > 0L) {
            val n = input.read(buf, 0, minOf(buf.size.toLong(), remaining).toInt())
            if (n <= 0) break
            output.write(buf, 0, n)
            remaining -= n.toLong()
        }
        output.flush()
    }

    private fun readCappedBytes(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var remain = maxBytes
        while (remain > 0) {
            val r = input.read(buf, 0, minOf(buf.size, remain))
            if (r <= 0) break
            out.write(buf, 0, r)
            remain -= r
        }
        return out.toByteArray()
    }
}
