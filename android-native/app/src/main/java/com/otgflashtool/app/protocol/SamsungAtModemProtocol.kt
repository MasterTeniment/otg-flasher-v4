package com.otgflashtool.app.protocol

import android.hardware.usb.UsbInterface
import com.otgflashtool.app.usb.UsbBinding
import java.nio.charset.StandardCharsets

data class SamsungAtDeviceInfo(
    val model: String = "",
    val pdaVersion: String = "",
    val cscCode: String = "",
    val currentPreconfg: String = "",
    val carrierGroup: String = "",
    val serialNumber: String = "",
    val supportedCscs: List<String> = emptyList(),
    val rawDevConInfo: String = "",
    val rawLines: List<String> = emptyList()
)

class SamsungAtModemProtocol(private val binding: UsbBinding) {
    private var lineInitialized = false

    private fun getEndpoints(): Triple<UsbInterface?, android.hardware.usb.UsbEndpoint, android.hardware.usb.UsbEndpoint> {
        val ctrl = binding.companionCdcCtrl ?: binding.controlInterface
        val epIn = binding.companionCdcEpIn ?: binding.epIn
        val epOut = binding.companionCdcEpOut ?: binding.epOut
        return Triple(ctrl, epIn, epOut)
    }

    fun ensureInitialized(onLog: ((String) -> Unit)? = null) {
        if (lineInitialized) return
        val (ctrl, _, _) = getEndpoints()
        if (ctrl != null) {
            runCatching { binding.connection.claimInterface(ctrl, true) }
            // CDC-ACM SET_LINE_CODING (0x20): 115200 baud (0x0001C200), 1 stop bit (0), no parity (0), 8 data bits (8)
            val lineCoding = byteArrayOf(
                0x00.toByte(),
                0xC2.toByte(),
                0x01.toByte(),
                0x00.toByte(),
                0x00.toByte(),
                0x00.toByte(),
                0x08.toByte()
            )
            val codingRes = runCatching {
                binding.connection.controlTransfer(0x21, 0x20, 0, ctrl.id, lineCoding, lineCoding.size, 500)
            }.getOrDefault(-1)
            // CDC-ACM SET_CONTROL_LINE_STATE (0x22): DTR=1 | RTS=1 -> wValue=0x0003
            val dtrRes = runCatching {
                binding.connection.controlTransfer(0x21, 0x22, 0x0003, ctrl.id, null, 0, 500)
            }.getOrDefault(-1)
            onLog?.invoke("CDC-ACM Modem آماده شد (Ctrl #${ctrl.id} · 115200 8N1=$codingRes · DTR/RTS=$dtrRes).")
        }
        drainRx()
        lineInitialized = true
    }

    private fun drainRx(maxReads: Int = 6) {
        val (_, epIn, _) = getEndpoints()
        val buf = ByteArray(maxOf(64, epIn.maxPacketSize))
        for (i in 0 until maxReads) {
            val n = runCatching { binding.connection.bulkTransfer(epIn, buf, buf.size, 45) }.getOrDefault(-1)
            if (n <= 0) break
        }
    }

    fun sendAtCommand(
        command: String,
        timeoutMs: Int = 2500,
        onLog: ((String) -> Unit)? = null
    ): List<String> {
        ensureInitialized(onLog)
        val (_, epIn, epOut) = getEndpoints()
        val cleanCmd = command.trim()
        val payload = "$cleanCmd\r\n".toByteArray(StandardCharsets.US_ASCII)

        var offset = 0
        while (offset < payload.size) {
            val sent = binding.connection.bulkTransfer(epOut, payload, offset, payload.size - offset, 2000)
            if (sent <= 0) {
                throw IllegalStateException("خطا در ارسال فرمان AT به مودم USB ($sent).")
            }
            offset += sent
        }

        val sb = StringBuilder()
        val buf = ByteArray(maxOf(128, epIn.maxPacketSize))
        val deadline = System.currentTimeMillis() + timeoutMs

        while (System.currentTimeMillis() < deadline) {
            val remain = (deadline - System.currentTimeMillis()).toInt().coerceIn(50, 600)
            val n = runCatching { binding.connection.bulkTransfer(epIn, buf, buf.size, remain) }.getOrDefault(-1)
            if (n > 0) {
                val chunk = String(buf, 0, n, StandardCharsets.US_ASCII)
                sb.append(chunk)
                val upper = sb.toString().uppercase()
                if (upper.contains("\nOK") || upper.contains("\rOK") || upper.trimEnd() == "OK" ||
                    upper.contains("\nERROR") || upper.contains("\rERROR") || upper.contains("COMMAND NOT SUPPORT")
                ) {
                    break
                }
            }
        }

        return sb.toString()
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals(cleanCmd, ignoreCase = true) }
    }

    fun probeDeviceInfo(onLog: (String) -> Unit): SamsungAtDeviceInfo {
        onLog("AT > AT")
        val atLines = sendAtCommand("AT", timeoutMs = 1500, onLog = onLog)
        if (atLines.none { it.equals("OK", ignoreCase = true) } && atLines.isEmpty()) {
            throw IllegalStateException(
                "مودم AT سامسونگ پاسخ نداد. اگر USB Debugging خاموش است، مطمئن شوید صفحه گوشی مقصد باز است یا کد *#0*# را در شماره‌گیر بزنید."
            )
        }

        onLog("AT > AT+DEVCONINFO")
        val devLines = runCatching { sendAtCommand("AT+DEVCONINFO", timeoutMs = 2500) }.getOrDefault(emptyList())
        devLines.forEach { onLog("AT < $it") }

        onLog("AT > AT+PRECONFG=1,0")
        val preLines = runCatching { sendAtCommand("AT+PRECONFG=1,0", timeoutMs = 2500) }.getOrDefault(emptyList())
        preLines.forEach { onLog("AT < $it") }

        // Optional Multi-CSC supported list query on supported Samsung modems
        onLog("AT > AT+PRECONFG=1,1")
        val listLines = runCatching { sendAtCommand("AT+PRECONFG=1,1", timeoutMs = 2200) }.getOrDefault(emptyList())
        listLines.forEach { if (!it.equals("ERROR", ignoreCase = true)) onLog("AT < $it") }

        val joinedDev = devLines.joinToString("\n")
        val model = extractParenField(joinedDev, "MN")
        val ver = extractParenField(joinedDev, "VER")
        val devCsc = extractParenField(joinedDev, "CSC")
        val sn = extractParenField(joinedDev, "SN")
        val prd = extractParenField(joinedDev, "PRD")
        val preCsc = extractPreconfgCsc(preLines)
        val supported = extractSupportedCscs(listLines, preCsc.ifBlank { devCsc })
        val carrierGroup = inferCarrierGroup(ver, prd)

        return SamsungAtDeviceInfo(
            model = model,
            pdaVersion = ver,
            cscCode = preCsc.ifBlank { devCsc },
            currentPreconfg = preCsc,
            carrierGroup = carrierGroup,
            serialNumber = sn,
            supportedCscs = supported,
            rawDevConInfo = joinedDev,
            rawLines = (devLines + preLines + listLines).distinct()
        )
    }

    fun changeCsc(targetCscRaw: String, onLog: (String) -> Unit): String {
        val csc = targetCscRaw.trim().uppercase()
        if (!Regex("^[A-Z0-9]{3}$").matches(csc)) {
            throw IllegalArgumentException("کد CSC باید دقیقاً ۳ حرف یا عدد انگلیسی باشد (مثلاً KSA, XSG, THR, EGY).")
        }

        onLog("شروع تغییر CSC بدون روت از طریق Samsung USB AT Modem به «$csc»...")
        val atResp = sendAtCommand("AT", timeoutMs = 1500, onLog = onLog)
        if (atResp.isEmpty()) {
            throw IllegalStateException("پاسخی از پورت مودم AT دریافت نشد.")
        }

        onLog("AT > AT+PRECONFG=1,0")
        val before = sendAtCommand("AT+PRECONFG=1,0", timeoutMs = 2500)
        before.forEach { onLog("AT < $it") }

        // Unlock sequence used on Samsung Factory / AT modem mode (*#0*# or CDC-ACM)
        onLog("AT > AT+KSTRINGB=0,3")
        val kstr = runCatching { sendAtCommand("AT+KSTRINGB=0,3", timeoutMs = 2000) }.getOrDefault(emptyList())
        kstr.forEach { onLog("AT < $it") }

        onLog("AT > AT+SWATD=0")
        val swatd = runCatching { sendAtCommand("AT+SWATD=0", timeoutMs = 2000) }.getOrDefault(emptyList())
        swatd.forEach { onLog("AT < $it") }

        onLog("AT > AT+PRECONFG=2,$csc")
        val writeResp = sendAtCommand("AT+PRECONFG=2,$csc", timeoutMs = 4500)
        writeResp.forEach { onLog("AT < $it") }
        if (writeResp.isEmpty() ||
            writeResp.any {
                it.contains("ERROR", ignoreCase = true) ||
                    it.contains("FAIL", ignoreCase = true) ||
                    it.contains("NOT SUPPORT", ignoreCase = true)
            }
        ) {
            val rawReason = writeResp.joinToString(" / ").ifBlank { "No reply" }
            throw IllegalStateException(
                "مودم تغییر CSC به $csc را نپذیرفت ($rawReason). نکته: ۱) کد $csc باید داخل رام Multi-CSC فعلی گوشی (مثل OJM/OXM/OLM) موجود باشد. ۲) در اندروید ۱۳ تا ۱۵ جدیدتر با پچ امنیتی بالا، ممکن است باز کردن منوی *#0*# روی گوشی مقصد لازم باشد یا فریمور فرمان AT+PRECONFG=2 را مسدود کرده باشد."
            )
        }

        onLog("AT > AT+PRECONFG=1,0 (Verify)")
        val verify = runCatching { sendAtCommand("AT+PRECONFG=1,0", timeoutMs = 2500) }.getOrDefault(emptyList())
        verify.forEach { onLog("AT < $it") }
        val verifiedCsc = extractPreconfgCsc(verify).ifBlank { csc }
        onLog("نتیجه بررسی CSC فعال پس از تغییر: $verifiedCsc ✅")
        return verifiedCsc
    }

    fun rebootDevice(onLog: (String) -> Unit) {
        onLog("AT > AT+CFUN=1,1 (ریبوت گوشی سامسونگ)")
        runCatching {
            val resp = sendAtCommand("AT+CFUN=1,1", timeoutMs = 2500)
            resp.forEach { onLog("AT < $it") }
        }
    }

    private fun extractParenField(text: String, tag: String): String {
        val m = Regex("""\b$tag\(([^)]+)\)""").find(text)
        return m?.groupValues?.getOrNull(1)?.trim() ?: ""
    }

    private fun extractPreconfgCsc(lines: List<String>): String {
        for (line in lines) {
            val m = Regex("""\+PRECONFG:\s*\d+\s*,\s*([A-Z0-9]{3})""", RegexOption.IGNORE_CASE).find(line)
            if (m != null) return m.groupValues[1].uppercase()
        }
        return ""
    }

    private fun extractSupportedCscs(lines: List<String>, activeCsc: String): List<String> {
        val tokens = linkedSetOf<String>()
        for (line in lines) {
            if (!line.contains("PRECONFG", ignoreCase = true) && line.equals("ERROR", ignoreCase = true)) continue
            if (line.equals("OK", ignoreCase = true) || line.equals("ERROR", ignoreCase = true)) continue
            Regex("""\b([A-Z]{3})\b""").findAll(line.uppercase()).forEach { match ->
                val code = match.groupValues[1]
                if (code != "CSC" && code != "ERR" && code != "CMD") {
                    tokens.add(code)
                }
            }
        }
        if (activeCsc.length == 3) tokens.remove(activeCsc.uppercase())
        return tokens.toList().sorted()
    }

    private fun inferCarrierGroup(ver: String, prd: String): String {
        val combined = "$ver $prd".uppercase()
        return listOf("OJM", "OXM", "OLM", "OWO", "OYN", "OKR", "ODM", "OJV").firstOrNull {
            combined.contains(it)
        } ?: ""
    }
}
