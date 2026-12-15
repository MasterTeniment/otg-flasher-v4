package com.otgflashtool.app.tools

import android.content.ContentResolver
import android.net.Uri
import android.util.Xml
import com.otgflashtool.app.usb.DetectedProtocol
import com.otgflashtool.app.usb.UsbBinding
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

data class RawProgramStep(
    val id: String,
    val label: String,
    val filename: String,
    val lun: String,
    val startSector: String,
    val numSectors: String,
    val sectorSize: Int,
    val isErase: Boolean = false
)

data class MtkScatterPartition(
    val index: Int,
    val partitionName: String,
    val fileName: String,
    val startAddr: String,
    val sizeHex: String,
    val isDownload: Boolean,
    val type: String
)

object ChipsetUnbrickEngine {

    // =========================================================================
    // QUALCOMM SAHARA + FIREHOSE XML OVER USB OTG
    // =========================================================================

    private const val SAHARA_HELLO_ID = 0x01
    private const val SAHARA_HELLO_RESP_ID = 0x02
    private const val SAHARA_READ_DATA_ID = 0x03
    private const val SAHARA_END_IMAGE_TX_ID = 0x04
    private const val SAHARA_DONE_ID = 0x05
    private const val SAHARA_DONE_RESP_ID = 0x06
    private const val SAHARA_CMD_SWITCH_MODE_ID = 0x0C
    private const val SAHARA_READ_DATA_64_ID = 0x12

    private fun bulkWriteExact(binding: UsbBinding, bytes: ByteArray, timeoutMs: Int = 5000) {
        var offset = 0
        while (offset < bytes.size) {
            val chunk = minOf(16384, bytes.size - offset)
            val slice = if (offset == 0 && chunk == bytes.size) bytes else bytes.copyOfRange(offset, offset + chunk)
            val w = binding.connection.bulkTransfer(binding.epOut, slice, slice.size, timeoutMs)
            if (w <= 0) throw IllegalStateException("خطا در ارسال بسته USB به چیپست (bulkOut=$w)")
            offset += w
        }
    }

    fun uploadFirehoseProgrammer(
        binding: UsbBinding,
        resolver: ContentResolver,
        progUri: Uri,
        progName: String,
        cacheDir: File,
        onLog: (String) -> Unit,
        onProgress: (sent: Long, total: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): String {
        if (binding.protocol != DetectedProtocol.EDL_9008) {
            throw IllegalStateException("دستگاه در حالت Qualcomm EDL 9008 نیست.")
        }
        val tempProg = File(cacheDir, "edl_prog.bin")
        resolver.openInputStream(progUri)?.use { inp ->
            tempProg.outputStream().use { out -> inp.copyTo(out) }
        } ?: throw IllegalStateException("امکان خواندن فایل Firehose وجود ندارد.")

        val totalSize = tempProg.length()
        if (totalSize < 1024L) {
            tempProg.delete()
            throw IllegalStateException("فایل Programmer انتخاب‌شده ($progName) خیلی کوچک یا نامعتبر است.")
        }

        try {
            val rxBuf = ByteArray(4096)
            var len = binding.connection.bulkTransfer(binding.epIn, rxBuf, rxBuf.size, 2000)
            val preCmd = if (len >= 4) ByteBuffer.wrap(rxBuf, 0, len).order(ByteOrder.LITTLE_ENDIAN).getInt(0) else -1
            if (len < 0 || preCmd == 0x0B) {
                // Attempt switching from Command Mode back to Image Transfer mode
                onLog("درخواست سوئیچ Sahara به حالت انتقال Programmer (SWITCH_MODE)...")
                val sw = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
                sw.putInt(SAHARA_CMD_SWITCH_MODE_ID)
                sw.putInt(12)
                sw.putInt(0x00)
                runCatching { bulkWriteExact(binding, sw.array(), 1500) }
                len = binding.connection.bulkTransfer(binding.epIn, rxBuf, rxBuf.size, 2500)
            }
            if (len < 48) {
                throw IllegalStateException(
                    "پنجره انتظار Sahara روی پورت 9008 بسته شده است؛ لطفاً کابل OTG را بکشید، گوشی را دوباره در حالت EDL 9008 متصل کنید و بلافاصله آپلود Firehose را بزنید."
                )
            }

            val helloBb = ByteBuffer.wrap(rxBuf, 0, len).order(ByteOrder.LITTLE_ENDIAN)
            if (helloBb.getInt(0) != SAHARA_HELLO_ID) {
                throw IllegalStateException("پاسخ اولیه Sahara HELLO دریافت نشد (cmd=0x${helloBb.getInt(0).toString(16)}).")
            }
            val version = helloBb.getInt(8)
            val resp = ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN)
            resp.putInt(SAHARA_HELLO_RESP_ID)
            resp.putInt(48)
            resp.putInt(version)
            resp.putInt(1)
            resp.putInt(0) // Status OK
            resp.putInt(0) // Mode: Image Transfer Pending
            bulkWriteExact(binding, resp.array(), 2000)
            onLog("Sahara HELLO_RESP (Image Transfer Mode) ارسال شد ✅")

            var sentTotal = 0L
            FileInputStream(tempProg).use { fis ->
                val channel = fis.channel
                while (true) {
                    if (isCancelled()) throw java.util.concurrent.CancellationException("عملیات توسط کاربر لغو شد.")
                    val pktLen = binding.connection.bulkTransfer(binding.epIn, rxBuf, rxBuf.size, 6000)
                    if (pktLen < 8) throw IllegalStateException("قطع ارتباط در حین انتقال Firehose (len=$pktLen)")
                    val bb = ByteBuffer.wrap(rxBuf, 0, pktLen).order(ByteOrder.LITTLE_ENDIAN)
                    val cmd = bb.getInt(0)

                    when (cmd) {
                        SAHARA_READ_DATA_ID -> {
                            if (pktLen < 20) throw IllegalStateException("بسته ناقص SAHARA_READ_DATA (len=$pktLen)")
                            val offset = bb.getInt(12).toLong() and 0xFFFFFFFFL
                            val reqLen = bb.getInt(16)
                            if (reqLen !in 1..(4 * 1024 * 1024) || offset < 0L || offset >= totalSize) {
                                throw IllegalStateException("درخواست نامعتبر Sahara (offset=$offset, len=$reqLen)")
                            }
                            val chunk = ByteArray(reqLen)
                            channel.position(offset)
                            val readBuf = ByteBuffer.wrap(chunk)
                            while (readBuf.hasRemaining()) {
                                val r = channel.read(readBuf)
                                if (r <= 0) break
                            }
                            bulkWriteExact(binding, chunk, 5000)
                            sentTotal += reqLen.toLong()
                            onProgress(minOf(sentTotal, totalSize), totalSize)
                        }

                        SAHARA_READ_DATA_64_ID -> {
                            if (pktLen < 32) throw IllegalStateException("بسته ناقص SAHARA_READ_DATA_64 (len=$pktLen)")
                            val offset = bb.getLong(16)
                            val reqLenLong = bb.getLong(24)
                            if (reqLenLong !in 1L..(4L * 1024L * 1024L) || offset < 0L || offset >= totalSize) {
                                throw IllegalStateException("درخواست نامعتبر Sahara64 (offset=$offset, len=$reqLenLong)")
                            }
                            val reqLen = reqLenLong.toInt()
                            val chunk = ByteArray(reqLen)
                            channel.position(offset)
                            val readBuf = ByteBuffer.wrap(chunk)
                            while (readBuf.hasRemaining()) {
                                val r = channel.read(readBuf)
                                if (r <= 0) break
                            }
                            bulkWriteExact(binding, chunk, 5000)
                            sentTotal += reqLen.toLong()
                            onProgress(minOf(sentTotal, totalSize), totalSize)
                        }

                        SAHARA_END_IMAGE_TX_ID -> {
                            if (pktLen < 16) throw IllegalStateException("بسته ناقص SAHARA_END_IMAGE_TX (len=$pktLen)")
                            val status = bb.getInt(12)
                            if (status != 0) {
                                throw IllegalStateException("BootROM چیپست فایل Firehose را رد کرد (Sahara status=0x${status.toString(16)}) — فایل امضای صحیح همین مدل نیست.")
                            }
                            val done = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                            done.putInt(SAHARA_DONE_ID)
                            done.putInt(8)
                            bulkWriteExact(binding, done.array(), 2000)

                            val doneAck = binding.connection.bulkTransfer(binding.epIn, rxBuf, rxBuf.size, 3000)
                            onLog("فایل Firehose روی حافظه چیپست بوت شد (DONE_RESP len=$doneAck) ✅")
                            break
                        }

                        else -> throw IllegalStateException("پاسخ غیرمنتظره Sahara cmd=0x${cmd.toString(16)}")
                    }
                }
            }
            return "Firehose Programmer ($progName) با موفقیت بوت شد ✅"
        } finally {
            runCatching { tempProg.delete() }
        }
    }

    fun sendFirehoseXmlCommand(
        binding: UsbBinding,
        xmlPayload: String,
        timeoutMs: Int = 5000
    ): String {
        val bytes = xmlPayload.toByteArray(Charsets.UTF_8)
        bulkWriteExact(binding, bytes, timeoutMs)
        val out = StringBuilder()
        val rx = ByteArray(16384)
        for (i in 0 until 6) {
            val n = binding.connection.bulkTransfer(binding.epIn, rx, rx.size, timeoutMs)
            if (n <= 0) break
            val chunk = String(rx, 0, n, Charsets.UTF_8)
            out.append(chunk)
            if (chunk.contains("value=\"ACK\"") || chunk.contains("value=\"NAK\"")) break
        }
        return out.toString().trim()
    }

    fun firehoseConfigureAndProbeStorage(
        binding: UsbBinding,
        memoryType: String = "ufs",
        onLog: (String) -> Unit
    ): String {
        val cfgXml = """<?xml version="1.0" ?><data><configure MemoryName="$memoryType" Verbose="0" AlwaysValidate="0" MaxDigestTableSizeInBytes="2048" MaxPayloadSizeToTargetInBytes="1048576" ZlpAwareHost="1" SkipStorageInit="0"/></data>"""
        val cfgResp = sendFirehoseXmlCommand(binding, cfgXml, 5000)
        onLog("Firehose Configure ($memoryType):\n$cfgResp")
        if (cfgResp.contains("value=\"NAK\"") && memoryType.equals("ufs", ignoreCase = true)) {
            val emmcXml = """<?xml version="1.0" ?><data><configure MemoryName="eMMC" Verbose="0" AlwaysValidate="0" MaxDigestTableSizeInBytes="2048" MaxPayloadSizeToTargetInBytes="1048576" ZlpAwareHost="1" SkipStorageInit="0"/></data>"""
            val emmcResp = sendFirehoseXmlCommand(binding, emmcXml, 5000)
            onLog("Firehose Configure Fallback (eMMC):\n$emmcResp")
        }
        val infoXml = """<?xml version="1.0" ?><data><getstorageinfo physical_partition_number="0"/></data>"""
        val infoResp = sendFirehoseXmlCommand(binding, infoXml, 5000)
        onLog("Firehose Storage Info:\n$infoResp")
        return infoResp.ifBlank { cfgResp.ifBlank { "No Firehose XML response (ensure Firehose programmer is uploaded first)." } }
    }

    fun parseRawProgramXml(resolver: ContentResolver, uri: Uri): List<RawProgramStep> {
        val steps = mutableListOf<RawProgramStep>()
        resolver.openInputStream(uri)?.use { stream ->
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(InputStreamReader(stream, Charsets.UTF_8))
            var idx = 0
            var ev = parser.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG) {
                    val tag = parser.name.lowercase(Locale.US)
                    if (tag == "program" || tag == "erase") {
                        val label = parser.getAttributeValue(null, "label").orEmpty()
                        val fname = parser.getAttributeValue(null, "filename").orEmpty()
                        val lun = parser.getAttributeValue(null, "physical_partition_number") ?: "0"
                        val start = parser.getAttributeValue(null, "start_sector") ?: "0"
                        val sectors = parser.getAttributeValue(null, "num_partition_sectors") ?: "0"
                        val secSize = parser.getAttributeValue(null, "SECTOR_SIZE_IN_BYTES")?.toIntOrNull() ?: 4096
                        if (fname.isNotBlank() || tag == "erase") {
                            idx += 1
                            steps.add(
                                RawProgramStep(
                                    id = "rp_$idx",
                                    label = label.ifBlank { fname.ifBlank { tag } },
                                    filename = fname,
                                    lun = lun,
                                    startSector = start,
                                    numSectors = sectors,
                                    sectorSize = secSize,
                                    isErase = tag == "erase"
                                )
                            )
                        }
                    }
                }
                ev = parser.next()
            }
        } ?: throw IllegalStateException("امکان خواندن فایل rawprogram.xml نیست.")
        return steps
    }

    // =========================================================================
    // MEDIATEK SCATTER PARSER & BROM DA SENDER
    // =========================================================================

    fun parseMtkScatter(resolver: ContentResolver, uri: Uri): List<MtkScatterPartition> {
        val result = mutableListOf<MtkScatterPartition>()
        val text = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: throw IllegalStateException("خطا در خواندن فایل Scatter مدیاتک.")

        var curName = ""
        var curFile = ""
        var curStart = ""
        var curSize = ""
        var curDownload = false
        var curType = ""
        var idx = 0

        fun flushBlock() {
            if (curName.isNotBlank()) {
                idx += 1
                result.add(
                    MtkScatterPartition(
                        index = idx,
                        partitionName = curName,
                        fileName = curFile,
                        startAddr = curStart,
                        sizeHex = curSize,
                        isDownload = curDownload,
                        type = curType
                    )
                )
            }
            curName = ""
            curFile = ""
            curStart = ""
            curSize = ""
            curDownload = false
            curType = ""
        }

        text.lines().forEach { raw ->
            val line = raw.trim()
            if (line.startsWith("- partition_index:") || line.startsWith("partition_index:")) {
                flushBlock()
            } else if (line.startsWith("partition_name:")) {
                curName = line.substringAfter(':').trim()
            } else if (line.startsWith("file_name:")) {
                curFile = line.substringAfter(':').trim()
            } else if (line.startsWith("linear_start_addr:")) {
                curStart = line.substringAfter(':').trim()
            } else if (line.startsWith("partition_size:")) {
                curSize = line.substringAfter(':').trim()
            } else if (line.startsWith("is_download:")) {
                curDownload = line.substringAfter(':').trim().equals("true", ignoreCase = true)
            } else if (line.startsWith("type:")) {
                curType = line.substringAfter(':').trim()
            }
        }
        flushBlock()
        return result
    }

    fun bromSyncAndInspect(binding: UsbBinding, onLog: (String) -> Unit): String {
        if (binding.protocol != DetectedProtocol.MTK_BROM) {
            throw IllegalStateException("دستگاه در حالت MediaTek BROM / Preloader متصل نیست.")
        }
        binding.enableCdcControlFallback(onLog)
        binding.drainStaleRx(4)
        val pid = binding.device.productId
        val isPreloaderPid = pid == 0x2000 || pid == 0x2001

        val syncTx = byteArrayOf(0xA0.toByte(), 0x0A, 0x50, 0x05)
        val syncExp = byteArrayOf(0x5F.toByte(), 0xF5.toByte(), 0xAF.toByte(), 0xFA.toByte())
        val rx = ByteArray(64)

        var syncOk = true
        for (i in syncTx.indices) {
            val wr = binding.connection.bulkTransfer(binding.epOut, byteArrayOf(syncTx[i]), 1, 700)
            val rd = if (wr == 1) binding.connection.bulkTransfer(binding.epIn, rx, rx.size, 700) else -1
            if (rd < 1 || rx[0] != syncExp[i]) {
                syncOk = false
                break
            }
        }

        if (!syncOk && isPreloaderPid) {
            // Try MediaTek Preloader ASCII READY greeting probe
            val readyTx = "READY".toByteArray(Charsets.US_ASCII)
            val wr = binding.connection.bulkTransfer(binding.epOut, readyTx, readyTx.size, 800)
            val rd = if (wr > 0) binding.connection.bulkTransfer(binding.epIn, rx, rx.size, 800) else -1
            val reply = if (rd > 0) String(rx, 0, rd, Charsets.US_ASCII).trim() else ""
            if (reply.isNotBlank()) {
                val msg = "MTK Preloader VCOM Connected ✅ (PID=0x%04X · Reply=$reply)".format(Locale.US, pid)
                onLog(msg)
                return msg
            }
        }

        if (!syncOk) {
            throw IllegalStateException(
                "پاسخ همگام‌سازی ${if (isPreloaderPid) "Preloader" else "BROM"} دریافت نشد (پنجره Preloader حدود ۱.۵ ثانیه باز می‌ماند؛ کابل را بکشید، ولوم‌ها را نگه دارید و مجدد بزنید)."
            )
        }

        fun readWord(cmd: Int): Int {
            if (binding.connection.bulkTransfer(binding.epOut, byteArrayOf(cmd.toByte()), 1, 700) != 1) return -1
            val buf = ByteArray(16)
            val n = binding.connection.bulkTransfer(binding.epIn, buf, buf.size, 700)
            if (n < 3 || (buf[0].toInt() and 0xFF) != cmd) return -1
            return ((buf[1].toInt() and 0xFF) shl 8) or (buf[2].toInt() and 0xFF)
        }

        val hwCode = readWord(0xFD)
        val cfg = readWord(0xD8)
        val sbc = cfg >= 0 && (cfg and 0x01) != 0
        val sla = cfg >= 0 && (cfg and 0x02) != 0
        val daa = cfg >= 0 && (cfg and 0x04) != 0
        val modeTag = if (isPreloaderPid) "Preloader VCOM" else "BootROM"
        val summary = "MTK $modeTag Connected ✅ (0x%04X) · HW_CODE=0x%04X · TargetCfg=0x%04X (SBC=$sbc, SLA=$sla, DAA=$daa)".format(
            Locale.US, pid, maxOf(0, hwCode), maxOf(0, cfg)
        )
        onLog(summary)
        return summary
    }
}
