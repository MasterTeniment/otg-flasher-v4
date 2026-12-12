package com.otgflashtool.app.protocol

import android.content.ContentResolver
import android.net.Uri
import android.util.Base64
import com.otgflashtool.app.usb.UsbBinding
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.math.BigInteger
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Locale
import java.util.concurrent.CancellationException
import java.util.zip.ZipInputStream
import kotlin.math.min

class AdbProtocol(
    private val binding: UsbBinding? = null,
    private val keyStoreDir: File? = null,
    private val tcpSocket: Socket? = null
) {
    companion object {
        private const val A_CNXN = 0x4E584E43
        private const val A_AUTH = 0x48545541
        private const val A_OPEN = 0x4E45504F
        private const val A_OKAY = 0x59414B4F
        private const val A_CLSE = 0x45534C43
        private const val A_WRTE = 0x45545257

        private const val AUTH_TOKEN = 1
        private const val AUTH_SIGNATURE = 2
        private const val AUTH_RSAPUBLICKEY = 3

        private const val VERSION = 0x01000001
        private const val MAX_DATA = 16384
        private const val MAX_RX_PACKET = 1024 * 1024
        private const val ANDROID_USBFS_MAX_CHUNK = 16384
        // Never land on a 512B/64B/4096B boundary: guarantees every A_WRTE terminates with a USB short packet
        private const val SAFE_WRTE_MAX_DATA = 3800
        private const val SYNC_DATA_CHUNK = 3792
        const val DEFAULT_WIRELESS_ADB_PORT = 5555

        fun connectWireless(host: String, port: Int = DEFAULT_WIRELESS_ADB_PORT, keyStoreDir: File? = null): AdbProtocol {
            val cleanHost = host.trim()
            if (cleanHost.isBlank()) throw IllegalArgumentException("آدرس IP گوشی مقصد خالی است.")
            val sock = Socket()
            sock.connect(InetSocketAddress(cleanHost, port), 6000)
            sock.soTimeout = 15000
            sock.tcpNoDelay = true
            return AdbProtocol(binding = null, keyStoreDir = keyStoreDir, tcpSocket = sock)
        }
    }

    val isWireless: Boolean get() = tcpSocket != null

    fun closeTransport() {
        runCatching { tcpSocket?.close() }
    }

    private data class Packet(val cmd: Int, val arg0: Int, val arg1: Int, val payload: ByteArray)

    private var localIdCounter = 1
    private var remoteMaxData = 4096
    private val rxQueue = ArrayDeque<Byte>()
    private val usbIoLock = Any()

    var banner: String = ""
        private set

    var adbMode: String = "unknown"
        private set

    private fun checksum(data: ByteArray): Int {
        var sum = 0
        for (b in data) sum += (b.toInt() and 0xFF)
        return sum
    }

    private fun safeBulkChunkLen(requested: Int): Int {
        val maxPkt = (binding?.epOut?.maxPacketSize ?: 4096).coerceAtLeast(64)
        return if (requested >= maxPkt && requested % maxPkt == 0) {
            (requested - 8).coerceAtLeast(64)
        } else {
            requested
        }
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
                val skipBuf = ByteArray(65536)
                while (true) {
                    val r = input.read(skipBuf)
                    if (r <= 0) break
                    counted += r.toLong()
                }
            }
        }
        return counted
    }

    private fun sendPacket(cmd: Int, arg0: Int, arg1: Int, payload: ByteArray = ByteArray(0)) {
        val header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(cmd)
            putInt(arg0)
            putInt(arg1)
            putInt(payload.size)
            putInt(checksum(payload))
            putInt(cmd xor -1)
        }.array()

        val sock = tcpSocket
        if (sock != null) {
            val os = sock.getOutputStream()
            os.write(header)
            if (payload.isNotEmpty()) {
                os.write(payload)
            }
            os.flush()
            return
        }

        val usb = binding ?: throw IllegalStateException("درگاه USB یا TCP ADB متصل نیست.")
        val hOut = usb.connection.bulkTransfer(usb.epOut, header, 24, 10000)
        if (hOut != 24) throw IllegalStateException("خطای ارسال هدر ADB ($hOut)")
        var sent = 0
        while (sent < payload.size) {
            val slice = min(ANDROID_USBFS_MAX_CHUNK, payload.size - sent)
            val pOut = if (sent == 0) {
                usb.connection.bulkTransfer(usb.epOut, payload, slice, 15000)
            } else {
                usb.connection.bulkTransfer(usb.epOut, payload, sent, slice, 15000)
            }
            if (pOut <= 0) throw IllegalStateException("خطای ارسال داده ADB ($pOut در بایت $sent/${payload.size})")
            sent += pOut
        }
    }

    /**
     * Buffered exact reader: any surplus bytes returned by bulkTransfer or TCP socket are preserved
     * in [rxQueue] so consecutive ADB headers/payloads are never dropped or desynchronized.
     */
    private fun readExact(
        length: Int,
        timeoutMs: Int,
        isCancelled: () -> Boolean = { false }
    ): ByteArray {
        val out = ByteArray(length)
        var got = 0
        while (got < length && rxQueue.isNotEmpty()) {
            out[got++] = rxQueue.removeFirst()
        }
        val sock = tcpSocket
        val usb = binding
        if (sock == null && usb == null) {
            throw IllegalStateException("درگاه USB یا TCP ADB متصل نیست.")
        }
        val readUnit = maxOf(usb?.epIn?.maxPacketSize ?: 4096, 4096)
        val deadline = System.currentTimeMillis() + timeoutMs.toLong()
        var consecutiveFastErrors = 0
        var firstFastErrorAtMs = 0L
        while (got < length) {
            if (isCancelled()) {
                rxQueue.clear()
                throw CancellationException("عملیات توسط کاربر لغو شد.")
            }
            val remaining = (deadline - System.currentTimeMillis()).toInt()
            if (remaining <= 0) {
                throw IllegalStateException("Timeout دریافت پاسخ ADB (-1)")
            }
            val sliceTimeout = min(remaining, 5000).coerceAtLeast(250)
            val tmp = ByteArray(readUnit)
            val callStartMs = System.currentTimeMillis()
            val n = if (sock != null) {
                try {
                    sock.soTimeout = sliceTimeout
                    val readCount = sock.getInputStream().read(tmp)
                    if (readCount < 0) {
                        throw IllegalStateException("ارتباط Wi-Fi TCP ADB توسط گوشی مقابل بسته شد (EOF).")
                    }
                    readCount
                } catch (_: SocketTimeoutException) {
                    -2
                }
            } else {
                usb!!.connection.bulkTransfer(usb.epIn, tmp, tmp.size, sliceTimeout)
            }
            val callElapsedMs = System.currentTimeMillis() - callStartMs
            if (n < 0) {
                if (isCancelled()) {
                    rxQueue.clear()
                    throw CancellationException("عملیات توسط کاربر لغو شد.")
                }
                if (n != -2 && callElapsedMs < 150L) {
                    if (consecutiveFastErrors == 0) firstFastErrorAtMs = System.currentTimeMillis()
                    consecutiveFastErrors++
                    if (consecutiveFastErrors >= 12 && System.currentTimeMillis() - firstFastErrorAtMs < 2000L) {
                        throw IllegalStateException("قطع یا قفل شدن فوری کانال حین انتظار پاسخ ADB ($n)")
                    }
                    runCatching { Thread.sleep(25) }
                } else {
                    consecutiveFastErrors = 0
                }
                if (System.currentTimeMillis() < deadline) {
                    continue
                }
                throw IllegalStateException("Timeout دریافت پاسخ ADB ($n)")
            }
            consecutiveFastErrors = 0
            if (n == 0) continue
            val need = length - got
            val copy = min(n, need)
            System.arraycopy(tmp, 0, out, got, copy)
            got += copy
            for (i in copy until n) {
                rxQueue.addLast(tmp[i])
            }
        }
        return out
    }

    private fun readPacket(
        timeoutMs: Int = 15000,
        isCancelled: () -> Boolean = { false }
    ): Packet {
        val header = ByteBuffer.wrap(readExact(24, timeoutMs, isCancelled)).order(ByteOrder.LITTLE_ENDIAN)
        val cmd = header.getInt(0)
        val arg0 = header.getInt(4)
        val arg1 = header.getInt(8)
        val rawLen = header.getInt(12)
        val magic = header.getInt(20)
        if (magic != (cmd xor -1) || rawLen < 0 || rawLen > MAX_RX_PACKET) {
            rxQueue.clear()
            throw IllegalStateException("خطای همگام‌سازی بسته ADB (cmd=0x%08X, len=$rawLen). کابل را جدا و مجدد متصل کنید.".format(cmd))
        }
        val payload = if (rawLen > 0) readExact(rawLen, timeoutMs, isCancelled) else ByteArray(0)
        return Packet(cmd, arg0, arg1, payload)
    }

    private fun loadOrCreateKeyPair(): Pair<RSAPublicKey, RSAPrivateKey> {
        if (keyStoreDir != null) {
            val privFile = File(keyStoreDir, "adbkey.pk8")
            val pubFile = File(keyStoreDir, "adbkey.x509")
            if (privFile.exists() && pubFile.exists()) {
                val loaded = runCatching {
                    val kf = KeyFactory.getInstance("RSA")
                    val priv = kf.generatePrivate(PKCS8EncodedKeySpec(privFile.readBytes())) as RSAPrivateKey
                    val pub = kf.generatePublic(X509EncodedKeySpec(pubFile.readBytes())) as RSAPublicKey
                    pub to priv
                }.getOrNull()
                if (loaded != null) return loaded
            }
        }
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val pair = kpg.generateKeyPair()
        val pub = pair.public as RSAPublicKey
        val priv = pair.private as RSAPrivateKey
        if (keyStoreDir != null) {
            runCatching {
                File(keyStoreDir, "adbkey.pk8").writeBytes(priv.encoded)
                File(keyStoreDir, "adbkey.x509").writeBytes(pub.encoded)
            }
        }
        return pub to priv
    }

    private fun buildAndroidPublicKey(pub: RSAPublicKey): ByteArray {
        val words = 64
        val n = pub.modulus
        val e = pub.publicExponent
        val mod32 = BigInteger.ONE.shiftLeft(32)
        val n0 = n.and(mod32.subtract(BigInteger.ONE))
        val n0Inv = mod32.subtract(n0.modInverse(mod32)).mod(mod32)
        val r = BigInteger.ONE.shiftLeft(2048).mod(n)
        val rr = r.multiply(r).mod(n)

        val bb = ByteBuffer.allocate(4 + 4 + words * 4 + words * 4 + 4).order(ByteOrder.LITTLE_ENDIAN)
        bb.putInt(words)
        bb.putInt(n0Inv.toInt())

        var tmpN = n
        for (i in 0 until words) {
            bb.putInt(tmpN.and(BigInteger.valueOf(0xFFFFFFFFL)).toInt())
            tmpN = tmpN.shiftRight(32)
        }
        var tmpRr = rr
        for (i in 0 until words) {
            bb.putInt(tmpRr.and(BigInteger.valueOf(0xFFFFFFFFL)).toInt())
            tmpRr = tmpRr.shiftRight(32)
        }
        bb.putInt(e.toInt())

        val b64 = Base64.encodeToString(bb.array(), Base64.NO_WRAP)
        return "$b64 otgflashtool@android\u0000".toByteArray(Charsets.US_ASCII)
    }

    private fun signToken(token: ByteArray, priv: RSAPrivateKey): ByteArray {
        val sha1Prefix = byteArrayOf(
            0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2B, 0x0E,
            0x03, 0x02, 0x1A, 0x05, 0x00, 0x04, 0x14
        )
        val keyBytes = 256
        val em = ByteArray(keyBytes)
        val psLen = keyBytes - sha1Prefix.size - token.size - 3
        em[0] = 0x00
        em[1] = 0x01
        for (i in 0 until psLen) em[2 + i] = 0xFF.toByte()
        em[2 + psLen] = 0x00
        System.arraycopy(sha1Prefix, 0, em, 3 + psLen, sha1Prefix.size)
        System.arraycopy(token, 0, em, 3 + psLen + sha1Prefix.size, token.size)

        val m = BigInteger(1, em)
        val sigInt = m.modPow(priv.privateExponent, priv.modulus)
        val raw = sigInt.toByteArray()
        val out = ByteArray(keyBytes)
        val srcStart = maxOf(0, raw.size - keyBytes)
        val copyLen = min(raw.size, keyBytes)
        System.arraycopy(raw, srcStart, out, keyBytes - copyLen, copyLen)
        return out
    }

    fun connectAndAuth(onLog: (String) -> Unit): String = synchronized(usbIoLock) {
        rxQueue.clear()
        val (pub, priv) = loadOrCreateKeyPair()

        onLog("ارسال CNXN به adbd گوشی مقصد...")
        sendPacket(A_CNXN, VERSION, MAX_DATA, "host::\u0000".toByteArray(Charsets.US_ASCII))

        var sentSig = false
        for (i in 0 until 8) {
            val pkt = readPacket(if (sentSig) 45000 else 12000)
            if (pkt.cmd == A_CNXN) {
                remoteMaxData = if (pkt.arg1 > 0) maxOf(4096, min(pkt.arg1, MAX_DATA)) else 4096
                val rawBanner = String(pkt.payload, Charsets.UTF_8).trimEnd('\u0000')
                banner = rawBanner
                adbMode = rawBanner.substringBefore("::", "device").lowercase().ifBlank { "device" }
                onLog("اتصال ADB برقرار شد (حالت=$adbMode · maxdata=$remoteMaxData): $rawBanner")
                return rawBanner
            }
            if (pkt.cmd == A_AUTH && pkt.arg0 == AUTH_TOKEN) {
                if (!sentSig) {
                    sendPacket(A_AUTH, AUTH_SIGNATURE, 0, signToken(pkt.payload, priv))
                    sentSig = true
                } else {
                    onLog("روی صفحه گوشی مقصد گزینه «Allow USB debugging» را تایید کنید...")
                    sendPacket(A_AUTH, AUTH_RSAPUBLICKEY, 0, buildAndroidPublicKey(pub))
                }
            }
        }
        throw IllegalStateException("احراز هویت ADB تایید نشد.")
    }

    fun shell(command: String, timeoutMs: Int = 30000): String = synchronized(usbIoLock) {
        if (adbMode == "sideload") {
            throw IllegalStateException("گوشی در حالت «ADB Sideload» است و دستور Shell نمی‌پذیرد؛ از بخش «ارسال و فلش (ADB Sideload)» استفاده کنید یا Sideload را در ریکاوری لغو کنید.")
        }
        val localId = localIdCounter++
        sendPacket(A_OPEN, localId, 0, "shell:$command\u0000".toByteArray(Charsets.UTF_8))

        val out = ByteArrayOutputStream()
        var remoteId = 0
        var streamOpened = false

        while (true) {
            val pkt = readPacket(timeoutMs)
            if (pkt.arg1 != localId) continue
            when (pkt.cmd) {
                A_OKAY -> {
                    streamOpened = true
                    remoteId = pkt.arg0
                }
                A_WRTE -> {
                    out.write(pkt.payload)
                    val ackDest = if (pkt.arg0 != 0) pkt.arg0 else remoteId
                    sendPacket(A_OKAY, localId, ackDest)
                }
                A_CLSE -> {
                    val ackDest = if (pkt.arg0 != 0) pkt.arg0 else remoteId
                    if (ackDest != 0) {
                        runCatching { sendPacket(A_CLSE, localId, ackDest) }
                    }
                    if (!streamOpened && out.size() == 0) {
                        throw IllegalStateException("سرویس Shell توسط adbd بسته شد (مطمئن شوید گوشی در صفحه اصلی TWRP یا سیستم است، نه داخل صفحه ADB Sideload).")
                    }
                    break
                }
            }
        }
        return out.toString("UTF-8")
    }

    fun reboot(target: String) = synchronized(usbIoLock) {
        if (adbMode == "sideload") {
            throw IllegalStateException("در صفحه ADB Sideload امکان اجرای دستور Reboot نیست؛ ابتدا در TWRP دکمه Cancel Sideload را بزنید.")
        }
        val localId = localIdCounter++
        sendPacket(A_OPEN, localId, 0, "reboot:$target\u0000".toByteArray(Charsets.US_ASCII))
        // Drain A_OKAY / A_CLSE so leftover ACK packets never desynchronize subsequent ADB operations
        runCatching {
            val ack = readPacket(2500)
            if (ack.cmd == A_OKAY && ack.arg1 == localId && ack.arg0 != 0) {
                sendPacket(A_CLSE, localId, ack.arg0)
            }
        }
    }

    /**
     * Reboots the target into Android Safe Mode:
     * - Inside Custom Recovery (`recovery::`) or rooted Android (`su`), sets `persist.sys.safemode = 1` and reboots.
     * - On non-rooted stock Android where SELinux restricts `persist.sys.safemode`, triggers the system Power Menu
     *   (`KEYCODE_POWER --longpress`) so the user can hold "Power off" for Safe Mode, and returns `"safemode_prompted_nonroot"`.
     */
    fun rebootToSafeMode(onLog: (String) -> Unit): String {
        if (adbMode == "sideload") {
            throw IllegalStateException("در صفحه ADB Sideload امکان تغییر به حالت امن نیست؛ ابتدا Sideload را لغو کنید.")
        }
        onLog("تلاش برای ورود به حالت امن (Safe Mode) روی گوشی مقصد...")
        if (adbMode == "recovery") {
            val recOut = shell(
                "(ls /data/property >/dev/null 2>&1 || mount /data >/dev/null 2>&1); " +
                    "if resetprop persist.sys.safemode 1 >/dev/null 2>&1; then echo OK_REC; " +
                    "elif setprop persist.sys.safemode 1 >/dev/null 2>&1; then echo OK_REC; " +
                    "elif [ -d /data/property ]; then printf '1' > /data/property/persist.sys.safemode && chmod 0600 /data/property/persist.sys.safemode && echo OK_REC; " +
                    "else echo FAIL_REC; fi",
                timeoutMs = 8000
            )
            if (recOut.contains("OK_REC")) {
                onLog("فلگ حالت امن (persist.sys.safemode=1) در ریکاوری ثبت شد ✅ — در حال ریبوت به Safe Mode...")
                reboot("")
                return "safemode_rebooted"
            }
            throw IllegalStateException(
                "امکان ثبت فلگ Safe Mode در ریکاوری نبود (ممکن است /data رمزگذاری‌شده باشد؛ ابتدا از ریکاوری رمزگشایی کنید یا هنگام بوت دکمه ولوم پایین را نگه دارید)."
            )
        } else {
            val sysOut = shell(
                "if setprop persist.sys.safemode 1 >/dev/null 2>&1; then echo OK_SETPROP; " +
                    "elif su -c 'setprop persist.sys.safemode 1' >/dev/null 2>&1; then echo OK_SU; " +
                    "else echo NON_ROOT; fi",
                timeoutMs = 8000
            )
            if (sysOut.contains("OK_SETPROP") || sysOut.contains("OK_SU")) {
                onLog("فلگ حالت امن (persist.sys.safemode=1) تنظیم شد ✅ — در حال ریبوت به Safe Mode...")
                reboot("")
                return "safemode_rebooted"
            }
            runCatching {
                shell(
                    "input keyevent --longpress 26 >/dev/null 2>&1 || cmd power global-action >/dev/null 2>&1",
                    timeoutMs = 4000
                )
            }
            onLog(
                "گوشی مقصد روت نیست و SELinux تغییر مستقیم persist.sys.safemode را محدود کرده است؛ " +
                    "منوی پاور روی صفحه گوشی باز شد — انگشت خود را روی «خاموش کردن / Power off» نگه دارید تا گزینه Safe Mode ظاهر شود، " +
                    "یا هنگام روشن شدن روی لوگو دکمه «ولوم پایین» را نگه دارید."
            )
            return "safemode_prompted_nonroot"
        }
    }

    /**
     * Pushes any file URI to [remotePath] via the standard ADB `sync:` protocol (SEND/DATA/DONE).
     * Works seamlessly in Custom Recovery (TWRP / OrangeFox -> `/sdcard/...` or `/tmp/...`) and booted Android.
     */
    fun pushUri(
        resolver: ContentResolver,
        uri: Uri,
        remotePath: String,
        fileSize: Long,
        onLog: (String) -> Unit,
        onProgress: (sent: Long, total: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ) = synchronized(usbIoLock) {
        if (adbMode == "sideload") {
            throw IllegalStateException("در حالت ADB Sideload امکان ارسال مستقیم فایل (ADB Push) وجود ندارد؛ از دکمه Sideload استفاده کنید یا به منوی اصلی TWRP برگردید.")
        }
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
        val localId = localIdCounter++
        onLog("باز کردن کانال ADB Sync برای ارسال به $remotePath...")
        sendPacket(A_OPEN, localId, 0, "sync:\u0000".toByteArray(Charsets.US_ASCII))

        var remoteId = 0
        while (true) {
            if (isCancelled()) {
                throw CancellationException("عملیات توسط کاربر لغو شد.")
            }
            val pkt = readPacket(15000, isCancelled)
            if (pkt.arg1 != localId) continue
            if (pkt.cmd == A_OKAY) {
                remoteId = pkt.arg0
                break
            }
            if (pkt.cmd == A_CLSE) {
                runCatching { sendPacket(A_CLSE, localId, pkt.arg0) }
                throw IllegalStateException("سرویس sync توسط ریکاوری/گوشی رد شد.")
            }
        }

        val syncIn = ArrayDeque<Byte>()
        val wrteLimit = safeBulkChunkLen(min(remoteMaxData, SAFE_WRTE_MAX_DATA).coerceAtLeast(1024))
        val effectiveFileSize = resolveExactStreamSize(resolver, uri, fileSize)
        val totalTarget = maxOf(effectiveFileSize, 1L)
        var ackedFileBytes = 0L
        var lastProgressBytes = -1L
        var lastProgressAtMs = 0L
        var loggedFirstDataAck = false

        fun extractSyncFailMessage(): String? {
            if (syncIn.size < 8) return null
            val arr = ByteArray(syncIn.size)
            for (i in arr.indices) arr[i] = syncIn.elementAt(i)
            if (String(arr, 0, 4, Charsets.US_ASCII) != "FAIL") return null
            val msgLen = ByteBuffer.wrap(arr, 4, 4).order(ByteOrder.LITTLE_ENDIAN).getInt()
            if (msgLen <= 0 || arr.size < 8 + msgLen) return "Sync FAIL"
            return String(arr, 8, msgLen, Charsets.UTF_8)
        }

        fun emitProgress(force: Boolean = false) {
            val now = System.currentTimeMillis()
            val capped = min(ackedFileBytes, maxOf(effectiveFileSize, ackedFileBytes))
            val denom = maxOf(effectiveFileSize, ackedFileBytes)
            if (force ||
                lastProgressBytes < 0L ||
                capped - lastProgressBytes >= 65536L ||
                now - lastProgressAtMs >= 120L
            ) {
                lastProgressBytes = capped
                lastProgressAtMs = now
                onProgress(capped, denom)
            }
        }

        fun sendSyncPayload(data: ByteArray, headerBytesCount: Int = data.size) {
            var pos = 0
            var remainingHeader = headerBytesCount.coerceIn(0, data.size)
            while (pos < data.size) {
                if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
                val len = safeBulkChunkLen(min(wrteLimit, data.size - pos))
                val part = if (pos == 0 && len == data.size) data else data.copyOfRange(pos, pos + len)
                try {
                    sendPacket(A_WRTE, localId, remoteId, part)
                    while (true) {
                        val ack = readPacket(30000, isCancelled)
                        if (ack.arg1 != localId) continue
                        if (ack.cmd == A_OKAY) break
                        if (ack.cmd == A_WRTE) {
                            for (b in ack.payload) syncIn.addLast(b)
                            sendPacket(A_OKAY, localId, remoteId)
                        } else if (ack.cmd == A_CLSE) {
                            val failMsg = extractSyncFailMessage()
                            if (failMsg != null) {
                                throw IllegalStateException("خطای ذخیره فایل در $remotePath: $failMsg")
                            }
                            throw IllegalStateException("کانال ADB Sync حین انتقال بسته شد (ارسال‌شده=${ackedFileBytes} بایت).")
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: IllegalStateException) {
                    if (e.message?.contains("Timeout") == true) {
                        throw IllegalStateException(
                            "${e.message} (ارسال‌شده=$ackedFileBytes/$totalTarget بایت · wrte=${wrteLimit}B · maxdata=$remoteMaxData)"
                        )
                    }
                    throw e
                }
                val usedHeader = min(remainingHeader, len)
                remainingHeader -= usedHeader
                val dataAcked = len - usedHeader
                if (dataAcked > 0) {
                    ackedFileBytes += dataAcked.toLong()
                    if (!loggedFirstDataAck) {
                        loggedFirstDataAck = true
                        onLog("اولین بسته داده روی USB تایید شد (ACK · chunk=${wrteLimit}B · maxdata=$remoteMaxData) ✅ — در حال ارسال فایل...")
                    }
                    emitProgress(force = ackedFileBytes <= wrteLimit.toLong())
                }
                pos += len
            }
        }

        fun readSyncExact(count: Int, timeoutMs: Int = 30000): ByteArray {
            val out = ByteArray(count)
            var got = 0
            while (got < count && syncIn.isNotEmpty()) {
                out[got++] = syncIn.removeFirst()
            }
            while (got < count) {
                val pkt = readPacket(timeoutMs, isCancelled)
                if (pkt.arg1 != localId) continue
                when (pkt.cmd) {
                    A_WRTE -> {
                        for (b in pkt.payload) syncIn.addLast(b)
                        sendPacket(A_OKAY, localId, remoteId)
                        while (got < count && syncIn.isNotEmpty()) {
                            out[got++] = syncIn.removeFirst()
                        }
                    }
                    A_CLSE -> {
                        val failMsg = extractSyncFailMessage()
                        if (failMsg != null) {
                            throw IllegalStateException("خطای ذخیره فایل در $remotePath: $failMsg")
                        }
                        throw IllegalStateException("پایان غیرمنتظره کانال ADB Sync.")
                    }
                }
            }
            return out
        }

        try {
            // 1. Send SEND + len + "<remotePath>,0644" first so remote open/permission issues fail fast
            val specBytes = "$remotePath,33188".toByteArray(Charsets.UTF_8) // 0100644 (regular file 0644)
            val sendHdr = ByteBuffer.allocate(8 + specBytes.size).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("SEND".toByteArray(Charsets.US_ASCII))
                putInt(specBytes.size)
                put(specBytes)
            }.array()
            sendSyncPayload(sendHdr)
            onLog("درخواست ساخت فایل روی مقصد تایید شد (SEND OK) — ارسال بسته‌های داده...")

            // 2. Stream file chunks with non-512B-multiple lengths using BufferedInputStream (fast for SD Card / USB SAF)
            val chunkCap = min(SYNC_DATA_CHUNK, (wrteLimit - 8).coerceAtLeast(1024))
            val buf = ByteArray(chunkCap)
            var sentTotal = 0L
            resolver.openInputStream(uri)?.let { raw ->
                BufferedInputStream(raw, 256 * 1024).use { input ->
                    while (true) {
                        if (isCancelled()) {
                            throw CancellationException("عملیات توسط کاربر لغو شد.")
                        }
                        val n = input.read(buf)
                        if (n <= 0) break
                        val dataPacket = ByteArray(8 + n)
                        dataPacket[0] = 'D'.code.toByte()
                        dataPacket[1] = 'A'.code.toByte()
                        dataPacket[2] = 'T'.code.toByte()
                        dataPacket[3] = 'A'.code.toByte()
                        ByteBuffer.wrap(dataPacket, 4, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(n)
                        System.arraycopy(buf, 0, dataPacket, 8, n)

                        sendSyncPayload(dataPacket, headerBytesCount = 8)
                        sentTotal += n
                    }
                }
            } ?: throw IllegalStateException("امکان باز کردن فایل محلی برای ارسال وجود ندارد.")

            val mtimeSec = (System.currentTimeMillis() / 1000L).toInt()
            val donePacket = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("DONE".toByteArray(Charsets.US_ASCII))
                putInt(mtimeSec)
            }.array()
            sendSyncPayload(donePacket)

            val statusBytes = readSyncExact(8, timeoutMs = 45000)
            val statusId = String(statusBytes, 0, 4, Charsets.US_ASCII)
            val statusArg = ByteBuffer.wrap(statusBytes, 4, 4).order(ByteOrder.LITTLE_ENDIAN).getInt()
            if (statusId == "FAIL") {
                val errMsg = if (statusArg > 0) String(readSyncExact(statusArg), Charsets.UTF_8) else "Sync FAIL"
                throw IllegalStateException("خطای ذخیره فایل در $remotePath: $errMsg")
            }
            if (statusId != "OKAY") {
                throw IllegalStateException("پاسخ نامعتبر از ADB Sync: $statusId")
            }
            runCatching {
                sendSyncPayload(
                    byteArrayOf(
                        'Q'.code.toByte(), 'U'.code.toByte(), 'I'.code.toByte(), 'T'.code.toByte(),
                        0, 0, 0, 0
                    )
                )
            }
            onProgress(maxOf(effectiveFileSize, sentTotal), maxOf(effectiveFileSize, sentTotal))
            onLog("فایل با موفقیت در $remotePath ذخیره شد ($sentTotal بایت) ✅")
        } finally {
            if (remoteId != 0) {
                runCatching { sendPacket(A_CLSE, localId, remoteId) }
            }
        }
    }

    private fun readZipCentralDirectoryEntryNames(
        resolver: ContentResolver,
        uri: Uri
    ): List<String>? {
        return runCatching {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                FileInputStream(pfd.fileDescriptor).use { fis ->
                    val ch = fis.channel
                    val totalSize = ch.size()
                    if (totalSize < 22L) return@runCatching null
                    val tailSize = min(totalSize, 65557L).toInt()
                    val tailStart = totalSize - tailSize.toLong()
                    val tailBuf = ByteBuffer.allocate(tailSize)
                    ch.position(tailStart)
                    while (tailBuf.hasRemaining()) {
                        if (ch.read(tailBuf) <= 0) break
                    }
                    tailBuf.flip()
                    val tailBytes = tailBuf.array()
                    val limit = tailBuf.limit()

                    var eocdRel = -1
                    for (i in (limit - 22) downTo 0) {
                        if (tailBytes[i] == 0x50.toByte() &&
                            tailBytes[i + 1] == 0x4B.toByte() &&
                            tailBytes[i + 2] == 0x05.toByte() &&
                            tailBytes[i + 3] == 0x06.toByte()
                        ) {
                            val commentLen = ((tailBytes[i + 20].toInt() and 0xFF) or
                                ((tailBytes[i + 21].toInt() and 0xFF) shl 8))
                            if (i + 22 + commentLen == limit) {
                                eocdRel = i
                                break
                            }
                        }
                    }
                    if (eocdRel < 0) return@runCatching null

                    val eocd = ByteBuffer.wrap(tailBytes, eocdRel, 22).order(ByteOrder.LITTLE_ENDIAN)
                    val cdSizeUnsigned = eocd.getInt(12).toLong() and 0xFFFFFFFFL
                    val cdOffsetUnsigned = eocd.getInt(16).toLong() and 0xFFFFFFFFL
                    // ZIP64 or unreasonably large Central Directory -> let ZipInputStream handle
                    if (cdSizeUnsigned == 0xFFFFFFFFL ||
                        cdOffsetUnsigned == 0xFFFFFFFFL ||
                        cdSizeUnsigned <= 0L ||
                        cdSizeUnsigned > 16L * 1024L * 1024L ||
                        cdOffsetUnsigned + cdSizeUnsigned > totalSize
                    ) {
                        return@runCatching null
                    }

                    val cdBytes = ByteArray(cdSizeUnsigned.toInt())
                    val cdBuf = ByteBuffer.wrap(cdBytes)
                    ch.position(cdOffsetUnsigned)
                    while (cdBuf.hasRemaining()) {
                        if (ch.read(cdBuf) <= 0) break
                    }
                    if (cdBuf.hasRemaining()) return@runCatching null

                    val names = mutableListOf<String>()
                    var p = 0
                    val cdView = ByteBuffer.wrap(cdBytes).order(ByteOrder.LITTLE_ENDIAN)
                    while (p + 46 <= cdBytes.size) {
                        if (cdView.getInt(p) != 0x02014B50) break
                        val nameLen = cdView.getShort(p + 28).toInt() and 0xFFFF
                        val extraLen = cdView.getShort(p + 30).toInt() and 0xFFFF
                        val commentLen = cdView.getShort(p + 32).toInt() and 0xFFFF
                        val nextPos = p + 46 + nameLen + extraLen + commentLen
                        if (nextPos > cdBytes.size) break
                        if (nameLen > 0) {
                            names.add(String(cdBytes, p + 46, nameLen, Charsets.UTF_8))
                        }
                        p = nextPos
                    }
                    if (names.isEmpty()) null else names
                }
            }
        }.getOrNull()
    }

    /**
     * Verifies before USB transfer/sideload that the selected file is a real Android flashable
     * package (`META-INF/com/google/android/update-binary` or `anykernel.sh`), rather than a raw
     * `.img` or a plain archive containing an `.img` (which causes TWRP `Invalid zip file format!`).
     * Uses O(1) Central Directory lookup first so multi-GB ROMs on SD Cards / USB Flash verify instantly.
     */
    private fun validateRecoveryFlashablePackage(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        onLog: (String) -> Unit
    ) {
        val header = ByteArray(4)
        val headerRead = resolver.openInputStream(uri)?.use { it.read(header) } ?: -1
        val hasPkMagic = headerRead >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
        if (!hasPkMagic) {
            throw IllegalStateException(
                "فایل «$fileName» یک پکیج زیپ فلش‌شدنی (PKZIP) نیست (احتمالاً فایل خام .img است). " +
                    "فایل‌های .img را با «ADB Push» به گوشی بفرستید و داخل ریکاوری کاستوم (مثل TWRP / OrangeFox / PBRP) نصب کنید یا در Download Mode / Fastboot فلش بزنید."
            )
        }

        var hasUpdater = false
        val imageEntries = mutableListOf<String>()

        val cdNames = readZipCentralDirectoryEntryNames(resolver, uri)
        if (cdNames != null) {
            for (rawName in cdNames) {
                val normalized = rawName.replace('\\', '/').trimStart('/')
                if (normalized.equals("META-INF/com/google/android/update-binary", ignoreCase = true) ||
                    normalized.endsWith("/anykernel.sh", ignoreCase = true) ||
                    normalized.equals("anykernel.sh", ignoreCase = true)
                ) {
                    hasUpdater = true
                    break
                }
                if (normalized.endsWith(".img", ignoreCase = true) && imageEntries.size < 3) {
                    imageEntries.add(normalized)
                }
            }
        } else {
            runCatching {
                resolver.openInputStream(uri)?.use { raw ->
                    ZipInputStream(raw.buffered(65536)).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            val normalized = entry.name.replace('\\', '/').trimStart('/')
                            if (normalized.equals("META-INF/com/google/android/update-binary", ignoreCase = true) ||
                                normalized.endsWith("/anykernel.sh", ignoreCase = true) ||
                                normalized.equals("anykernel.sh", ignoreCase = true)
                            ) {
                                hasUpdater = true
                                break
                            }
                            if (normalized.endsWith(".img", ignoreCase = true) && imageEntries.size < 3) {
                                imageEntries.add(normalized)
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
            }
        }

        if (!hasUpdater) {
            val imgHint = if (imageEntries.isNotEmpty()) {
                " داخل این زیپ فقط ایمیج (${imageEntries.joinToString()}) قرار دارد."
            } else {
                ""
            }
            throw IllegalStateException(
                "فایل «$fileName» اسکریپت فلش ریکاوری (META-INF/com/google/android/update-binary) را ندارد و ریکاوری خطای Invalid zip file format می‌دهد!$imgHint\n" +
                    "• فایل‌های .img را با بخش «ADB Push» پایین‌تر به گوشی بفرستید و داخل ریکاوری یا Fastboot نصب کنید."
            )
        }
        onLog("ساختار پکیج فلش‌شدنی تایید شد (META-INF/update-binary) ✅")
    }

    private data class RecoveryEnvironment(
        val flavor: String,
        val hasTwrpCli: Boolean,
        val twrpBin: String,
        val supportsOrs: Boolean,
        val supportsExtendedCmd: Boolean,
        val supportsAospCmd: Boolean,
        val tmpFreeKb: Long,
        val cacheFreeKb: Long,
        val cacheWritable: Boolean,
        val sdPath: String,
        val sdWritable: Boolean,
        val dataOtaWritable: Boolean
    )

    private fun detectRecoveryEnvironment(onLog: (String) -> Unit): RecoveryEnvironment {
        val probe = """
            FLAVOR=""
            LOG_HEAD=${'$'}(head -n 60 /tmp/recovery.log 2>/dev/null | tr '\n' ' ')
            TWRP_BIN=""
            if [ -x /sbin/twrp ]; then
              TWRP_BIN="/sbin/twrp"
            elif [ -x /system/bin/twrp ]; then
              TWRP_BIN="/system/bin/twrp"
            elif [ -x /vendor/bin/twrp ]; then
              TWRP_BIN="/vendor/bin/twrp"
            elif command -v twrp >/dev/null 2>&1; then
              TWRP_BIN="twrp"
            elif which twrp >/dev/null 2>&1; then
              TWRP_BIN="twrp"
            fi
            TWRP_CLI=0
            if [ -n "${'$'}TWRP_BIN" ]; then
              TWRP_CLI=1
            fi
            HAS_ORS=0
            if [ "${'$'}TWRP_CLI" = "1" ] || [ -x /sbin/openrecoveryscript ] || grep -qi 'openrecoveryscript' /sbin/recovery /tmp/recovery.log 2>/dev/null; then
              HAS_ORS=1
            fi
            HAS_EXT=0
            if grep -qi 'extendedcommand' /sbin/recovery 2>/dev/null || [ -e /sbin/nandroid ] || [ -e /sbin/killrecovery.sh ]; then
              HAS_EXT=1
            fi
            HAS_AOSP=0
            if grep -qi 'update_package' /sbin/recovery 2>/dev/null || [ -d /cache/recovery ]; then
              HAS_AOSP=1
            fi

            PROP_ORX=${'$'}(getprop ro.orangefox.version 2>/dev/null || true)
            PROP_PBRP=${'$'}(getprop ro.pbrp.version 2>/dev/null || true)
            PROP_SHRP=${'$'}(getprop ro.shrp.version 2>/dev/null || true)

            if [ -n "${'$'}PROP_ORX" ] || echo "${'$'}LOG_HEAD" | grep -qi 'OrangeFox'; then
              FLAVOR="OrangeFox"
            elif [ -n "${'$'}PROP_PBRP" ] || echo "${'$'}LOG_HEAD" | grep -qi -e 'PitchBlack' -e 'PBRP'; then
              FLAVOR="PitchBlack (PBRP)"
            elif [ -n "${'$'}PROP_SHRP" ] || echo "${'$'}LOG_HEAD" | grep -qi -e 'SkyHawk' -e 'SHRP'; then
              FLAVOR="SkyHawk (SHRP)"
            elif echo "${'$'}LOG_HEAD" | grep -qi 'RedWolf'; then
              FLAVOR="RedWolf (RWRP)"
            elif echo "${'$'}LOG_HEAD" | grep -qi 'Pterodon'; then
              FLAVOR="Pterodon"
            elif echo "${'$'}LOG_HEAD" | grep -qi 'OrangeWolf'; then
              FLAVOR="OrangeWolf"
            elif echo "${'$'}LOG_HEAD" | grep -qi 'PhilZ'; then
              FLAVOR="PhilZ Touch (CWM)"
            elif echo "${'$'}LOG_HEAD" | grep -qi -e 'Carliv' -e 'CTR'; then
              FLAVOR="Carliv Touch (CTR)"
            elif echo "${'$'}LOG_HEAD" | grep -qi -e 'ClockworkMod' -e 'CWM-based'; then
              FLAVOR="ClockworkMod (CWM)"
            elif echo "${'$'}LOG_HEAD" | grep -qi '4EXT'; then
              FLAVOR="4EXT Recovery"
            elif echo "${'$'}LOG_HEAD" | grep -qi 'Amon_RA'; then
              FLAVOR="Amon_RA"
            elif echo "${'$'}LOG_HEAD" | grep -qi 'RZRecovery'; then
              FLAVOR="RZ Recovery"
            elif echo "${'$'}LOG_HEAD" | grep -qi 'LineageOS'; then
              FLAVOR="LineageOS Recovery"
            elif echo "${'$'}LOG_HEAD" | grep -qi 'Cyanogen'; then
              FLAVOR="CyanogenMod Recovery"
            elif echo "${'$'}LOG_HEAD" | grep -qi 'OmniROM'; then
              FLAVOR="OmniROM Recovery"
            elif [ "${'$'}TWRP_CLI" = "1" ] || [ -f /etc/twrp.fstab ] || echo "${'$'}LOG_HEAD" | grep -qi 'TWRP'; then
              FLAVOR="TWRP"
            elif [ "${'$'}HAS_EXT" = "1" ]; then
              FLAVOR="CWM / Classic Recovery"
            elif [ "${'$'}HAS_ORS" = "1" ]; then
              FLAVOR="OpenRecoveryScript Recovery"
            else
              FLAVOR="AOSP / Minimal Recovery"
            fi

            free_kb() {
              DF_OUT=${'$'}(df -k "${'$'}1" 2>/dev/null | tail -n 1)
              set -- ${'$'}DF_OUT
              VAL=0
              case "${'$'}#" in
                6) VAL="${'$'}4" ;;
                5) VAL="${'$'}3" ;;
                4) VAL="${'$'}3" ;;
              esac
              case "${'$'}VAL" in
                ''|*[!0-9]*) VAL=0 ;;
              esac
              echo "${'$'}VAL"
            }

            mount /cache >/dev/null 2>&1 || true
            mount /data >/dev/null 2>&1 || true
            mount /sdcard >/dev/null 2>&1 || true

            TMP_FREE=${'$'}(free_kb /tmp)

            CACHE_WR=0
            mkdir -p /cache/recovery >/dev/null 2>&1 || true
            if touch /cache/recovery/.wtest >/dev/null 2>&1 && rm -f /cache/recovery/.wtest >/dev/null 2>&1; then
              CACHE_WR=1
            fi
            CACHE_FREE=${'$'}(free_kb /cache)

            SD_PATH=""
            SD_WR=0
            for candidate in /sdcard /storage/sdcard0 /data/media/0 /storage/emulated/0 /mnt/sdcard /extSdCard /external_sd; do
              if [ -d "${'$'}candidate" ] && mkdir -p "${'$'}candidate/OTG_Flash" >/dev/null 2>&1 && touch "${'$'}candidate/OTG_Flash/.wtest" >/dev/null 2>&1; then
                rm -f "${'$'}candidate/OTG_Flash/.wtest" >/dev/null 2>&1
                SD_PATH="${'$'}candidate"
                SD_WR=1
                break
              fi
            done
            if [ "${'$'}SD_WR" = "0" ] && [ -n "${'$'}TWRP_BIN" ]; then
              "${'$'}TWRP_BIN" mount sdcard >/dev/null 2>&1 || "${'$'}TWRP_BIN" mount data >/dev/null 2>&1 || true
              for candidate in /sdcard /data/media/0 /external_sd; do
                if [ -d "${'$'}candidate" ] && mkdir -p "${'$'}candidate/OTG_Flash" >/dev/null 2>&1 && touch "${'$'}candidate/OTG_Flash/.wtest" >/dev/null 2>&1; then
                  rm -f "${'$'}candidate/OTG_Flash/.wtest" >/dev/null 2>&1
                  SD_PATH="${'$'}candidate"
                  SD_WR=1
                  break
                fi
              done
            fi

            DATA_OTA_WR=0
            if mkdir -p /data/ota_package >/dev/null 2>&1 && touch /data/ota_package/.wtest >/dev/null 2>&1; then
              rm -f /data/ota_package/.wtest >/dev/null 2>&1
              DATA_OTA_WR=1
            fi

            echo "REC_ENV|${'$'}FLAVOR|${'$'}TWRP_CLI|${'$'}HAS_ORS|${'$'}HAS_EXT|${'$'}HAS_AOSP|${'$'}TMP_FREE|${'$'}CACHE_FREE|${'$'}CACHE_WR|${'$'}SD_PATH|${'$'}SD_WR|${'$'}DATA_OTA_WR|${'$'}TWRP_BIN"
        """.trimIndent()

        val out = runCatching { shell(probe, timeoutMs = 12000) }.getOrElse { err ->
            onLog("هشدار اجرای اسکریپت شناسایی ریکاوری: ${err.message}")
            ""
        }
        val line = out.lineSequence().lastOrNull { it.startsWith("REC_ENV|") }.orEmpty()
        if (line.isBlank() && out.isNotBlank()) {
            onLog("خروجی غیرمنتظره اسکریپت ریکاوری: ${out.trim().take(200)}")
        }
        val parts = line.split("|")
        val env = RecoveryEnvironment(
            flavor = parts.getOrNull(1).orEmpty().ifBlank { "Custom Recovery" },
            hasTwrpCli = parts.getOrNull(2) == "1",
            twrpBin = parts.getOrNull(12).orEmpty().ifBlank { "twrp" },
            supportsOrs = parts.getOrNull(3) == "1",
            supportsExtendedCmd = parts.getOrNull(4) == "1",
            supportsAospCmd = parts.getOrNull(5) == "1",
            tmpFreeKb = parts.getOrNull(6)?.toLongOrNull() ?: 0L,
            cacheFreeKb = parts.getOrNull(7)?.toLongOrNull() ?: 0L,
            cacheWritable = parts.getOrNull(8) == "1",
            sdPath = parts.getOrNull(9).orEmpty().ifBlank { "/sdcard" },
            sdWritable = parts.getOrNull(10) == "1",
            dataOtaWritable = parts.getOrNull(11) == "1"
        )
        onLog(
            "محیط ریکاوری شناسایی شد: ${env.flavor} (twrp=${env.hasTwrpCli} · ORS=${env.supportsOrs} · CWM-Ext=${env.supportsExtendedCmd} · cacheWR=${env.cacheWritable} · sdWR=${env.sdWritable}) ✅"
        )
        return env
    }

    /**
     * Triggers ADB Sideload in TWRP-family (`twrp sideload`) or script-based recoveries (ORS / AOSP command).
     */
    fun enterTwrpSideload(onLog: (String) -> Unit): String = synchronized(usbIoLock) {
        if (adbMode == "sideload") {
            onLog("گوشی هم‌اکنون در حالت ADB Sideload قرار دارد ✅")
            return "sideload"
        }
        val env = detectRecoveryEnvironment(onLog)
        if (env.hasTwrpCli) {
            onLog("ارسال فرمان ${env.twrpBin} sideload به ${env.flavor}...")
            return try {
                val out = shell("${env.twrpBin} sideload", timeoutMs = 6000)
                onLog("فرمان Sideload ارسال شد ✅ — منتظر اتصال مجدد USB در حالت Sideload باشید.")
                out.ifBlank { "twrp sideload sent" }
            } catch (e: Exception) {
                val msg = e.message.orEmpty()
                val expectedReconnect = msg.contains("هدر ADB") ||
                    msg.contains("Timeout") ||
                    msg.contains("بسته شد") ||
                    msg.contains("CLSE")
                if (expectedReconnect) {
                    onLog("فرمان ورود به ADB Sideload اجرا شد ✅ — ریکاوری در حال تغییر حالت USB به Sideload است...")
                    "twrp sideload triggered (USB reconnecting)"
                } else {
                    throw e
                }
            }
        }

        if (env.cacheWritable && env.supportsOrs) {
            onLog("تنظیم اسکریپت OpenRecoveryScript برای ورود خودکار به Sideload در ${env.flavor}...")
            shell("echo 'sideload' > /cache/recovery/openrecoveryscript && sync", timeoutMs = 6000)
            runCatching { reboot("recovery") }
            onLog("فرمان ریبوت به حالت Sideload ارسال شد ✅")
            return "openrecoveryscript sideload reboot sent"
        }

        if (env.cacheWritable && env.supportsAospCmd) {
            onLog("تنظیم /cache/recovery/command برای ورود به ADB Sideload در ${env.flavor}...")
            shell("echo '--sideload' > /cache/recovery/command && sync", timeoutMs = 6000)
            runCatching { reboot("recovery") }
            onLog("فرمان ریبوت به حالت Sideload ارسال شد ✅")
            return "aosp recovery --sideload reboot sent"
        }

        throw IllegalStateException(
            "ریکاورى فعلی (${env.flavor}) دستور مستقیم ورود خودکار به Sideload ندارد.\n" +
                "• در ریکاوری‌های CWM / PhilZ / Carliv روی خود صفحه گوشی وارد «Install zip → install zip from sideload» شوید یا مستقیماً از دکمه «ارسال و نصب مستقیم / اسکریپت ریکاوری» همین بخش استفاده کنید."
        )
    }

    /**
     * Cancels active waiting inside Recovery `Starting ADB sideload feature...` (`sideload::` / minadbd).
     * Never sends illegal `A_CLSE(localId, 0)` and orders legacy `sideload:` vs modern `sideload-host:` by banner/maxdata.
     */
    fun cancelSideloadWait(onLog: (String) -> Unit): String = synchronized(usbIoLock) {
        if (adbMode != "sideload") {
            onLog("گوشی در حالت ADB Sideload نیست (حالت فعلی: $adbMode).")
            return adbMode
        }
        val isLegacyMinadbd = !banner.contains("features=", ignoreCase = true) && remoteMaxData <= 4096
        val services = if (isLegacyMinadbd) {
            listOf("sideload:0", "sideload:512", "sideload-host:0:65536")
        } else {
            listOf("sideload-host:0:65536", "sideload-host:512:512", "sideload:0")
        }
        onLog("ارسال فرمان خروج از حالت ADB Sideload (${if (isLegacyMinadbd) "کلاسیک" else "مدرن"})...")
        return try {
            for (svc in services) {
                val id = localIdCounter++
                sendPacket(A_OPEN, id, 0, "$svc\u0000".toByteArray(Charsets.US_ASCII))
                var resp = readPacket(4500)
                while (resp.arg1 != id) {
                    resp = readPacket(4500)
                }
                if (resp.cmd == A_OKAY) {
                    if (resp.arg0 != 0) {
                        runCatching { sendPacket(A_CLSE, id, resp.arg0) }
                    }
                    onLog("سیگنال خروج از Sideload ($svc) ارسال شد ✅ — ریکاوری در حال بازگشت است (در CWM/قدیمی در صورت ماندن، از منوی گوشی Cancel/Back را بزنید).")
                    return "sideload cancelled ($svc)"
                } else if (resp.cmd == A_CLSE && resp.arg0 != 0) {
                    runCatching { sendPacket(A_CLSE, id, resp.arg0) }
                }
            }
            onLog("ریکاوری فرمان لغو خودکار Sideload را نپذیرفت — در ریکاوری‌های کلاسیک (مثل CWM/PhilZ) دکمه پاور یا Back/Cancel را روی خود گوشی بزنید.")
            "sideload cancel manual required"
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            val expectedReconnect = msg.contains("هدر ADB") ||
                msg.contains("Timeout") ||
                msg.contains("بسته شد") ||
                msg.contains("CLSE")
            if (expectedReconnect) {
                onLog("کانال ADB Sideload بسته شد ✅ — ریکاوری در حال بازگشت به منوی اصلی است...")
                "sideload exited (USB reconnecting)"
            } else {
                throw e
            }
        }
    }

    /**
     * Universal Custom Recovery flash:
     * - TWRP / OrangeFox / PBRP / SHRP / RedWolf / Pterodon / OrangeWolf: pushes to /tmp or /sdcard and runs `twrp install` live.
     * - CWM / PhilZ / Carliv / 4EXT / OpenRecoveryScript: pushes to persistent /sdcard or /cache (never /tmp!) and queues extendedcommand / openrecoveryscript + `reboot recovery`.
     * - AOSP / LineageOS / CyanogenMod / OmniROM / Minimal: pushes to persistent /cache or /data/ota_package and queues `/cache/recovery/command` (`--update_package=`) + `reboot recovery`.
     */
    fun flashZipInCustomRecovery(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        fileSize: Long,
        onLog: (String) -> Unit,
        onProgress: (sent: Long, total: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): String {
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
        val effectiveSize = resolveExactStreamSize(resolver, uri, fileSize)
        validateRecoveryFlashablePackage(resolver, uri, fileName, onLog)
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "otg_flash.zip" }
        val needKb = (effectiveSize / 1024L) + 16L * 1024L

        val env = detectRecoveryEnvironment(onLog)
        if (env.hasTwrpCli) {
            val targetPath = when {
                effectiveSize > 0L && env.tmpFreeKb >= needKb -> "/tmp/$safeName"
                env.sdWritable -> "${env.sdPath}/OTG_Flash/$safeName"
                env.cacheWritable && env.cacheFreeKb >= needKb -> {
                    shell("mkdir -p /cache/OTG_Flash >/dev/null 2>&1 || true", timeoutMs = 4000)
                    "/cache/OTG_Flash/$safeName"
                }
                else -> "/tmp/$safeName"
            }
            onLog("مسیر انتقال انتخاب‌شده در ${env.flavor}: $targetPath (tmpFree=${env.tmpFreeKb / 1024} MB)")
            try {
                pushUri(resolver, uri, targetPath, effectiveSize, onLog, onProgress, isCancelled = isCancelled)
            } catch (ce: CancellationException) {
                runCatching { shell("rm -f \"$targetPath\"", timeoutMs = 4000) }
                throw ce
            } catch (e: Exception) {
                if (e.message?.contains("Timeout") == true) {
                    throw IllegalStateException(
                        "${e.message}\n• اگر پورت USB یا حافظه ریکاوری پاسخ نداد، از «ADB Sideload» یا دکمه «ورود خودکار به Sideload» استفاده کنید."
                    )
                }
                throw e
            }
            if (isCancelled()) {
                runCatching { shell("rm -f \"$targetPath\"", timeoutMs = 4000) }
                throw CancellationException("نصب در ریکاوری پیش از اجرا توسط کاربر لغو شد.")
            }
            try {
                onLog("اجرای نصب خودکار در ${env.flavor}: ${env.twrpBin} install $targetPath ...")
                val rawOut = shell("${env.twrpBin} install \"$targetPath\" 2>&1; echo \"__EC=${'$'}?\"", timeoutMs = 600000)
                val ecLine = rawOut.lineSequence().lastOrNull { it.startsWith("__EC=") }
                val exitCode = ecLine?.substringAfter("__EC=")?.trim()?.toIntOrNull() ?: 0
                val cleanOut = rawOut.lineSequence().filterNot { it.startsWith("__EC=") }.joinToString("\n").trim()
                onLog(cleanOut.ifBlank { "فرمان نصب در ${env.flavor} پایان یافت (EC=$exitCode)." })
                if (exitCode != 0 ||
                    cleanOut.contains("Error installing zip file", ignoreCase = true) ||
                    cleanOut.contains("Updater process ended with ERROR", ignoreCase = true) ||
                    cleanOut.contains("Zip signature verification failed", ignoreCase = true)
                ) {
                    throw IllegalStateException(
                        cleanOut.ifBlank { "نصب فایل در ${env.flavor} با خطا متوقف شد (کد خروج: $exitCode)." }
                    )
                }
                return cleanOut
            } finally {
                if (targetPath.startsWith("/tmp/")) {
                    runCatching { shell("rm -f \"$targetPath\"", timeoutMs = 4000) }
                }
            }
        }

        // Script-based recoveries (CWM / PhilZ / Carliv / 4EXT / LineageOS / CyanogenMod / OmniROM / AOSP)
        // Must stage on persistent storage (/sdcard, /cache, or /data/ota_package) because recovery reboots to execute script.
        val persistentPath = when {
            env.sdWritable -> "${env.sdPath}/OTG_Flash/$safeName"
            env.cacheWritable && env.cacheFreeKb >= needKb -> {
                shell("mkdir -p /cache/otg_flash >/dev/null 2>&1 || true", timeoutMs = 4000)
                "/cache/otg_flash/$safeName"
            }
            env.dataOtaWritable -> "/data/ota_package/$safeName"
            else -> throw IllegalStateException(
                "در ریکاوری ${env.flavor} هیچ حافظه دائمی (/sdcard یا /cache) قابل نوشتن نیست تا اسکریپت نصب خودکار پس از ریبوت اجرا شود.\n" +
                    "• در منوی ریکاوری پارتیشن /sdcard یا /cache را Mount کنید و دوباره بزنید، یا فایل را روی کارت حافظه بریزید و نصب کنید."
            )
        }
        onLog("مسیر ذخیره‌سازی دائمی برای ${env.flavor}: $persistentPath")
        pushUri(resolver, uri, persistentPath, effectiveSize, onLog, onProgress, isCancelled = isCancelled)
        if (isCancelled()) {
            runCatching { shell("rm -f \"$persistentPath\"", timeoutMs = 4000) }
            throw CancellationException("عملیات توسط کاربر لغو شد.")
        }

        val scriptPath = if (persistentPath.startsWith("/data/media/0/")) {
            "/sdcard/" + persistentPath.removePrefix("/data/media/0/")
        } else {
            persistentPath
        }

        if (!env.cacheWritable) {
            onLog("فایل به $scriptPath منتقل شد ✅ — چون /cache/recovery قابل نوشتن نبود، در منوی ${env.flavor} گزینه Install zip → $scriptPath را دستی انتخاب کنید.")
            return "فایل به $scriptPath منتقل شد (آماده نصب دستی در ${env.flavor})"
        }

        val scriptResult = when {
            env.supportsExtendedCmd -> {
                onLog("ثبت اسکریپت CWM (/cache/recovery/extendedcommand) برای نصب خودکار $scriptPath...")
                shell(
                    "(echo 'ui_print(\"OTG FlashTool: Installing $safeName...\");' && echo 'install_zip(\"$scriptPath\");') > /cache/recovery/extendedcommand && sync",
                    timeoutMs = 8000
                )
                "CWM extendedcommand: install_zip(\"$scriptPath\")"
            }
            env.supportsOrs -> {
                onLog("ثبت اسکریپت OpenRecoveryScript برای نصب خودکار $scriptPath...")
                shell(
                    "echo 'install $scriptPath' > /cache/recovery/openrecoveryscript && sync",
                    timeoutMs = 8000
                )
                "OpenRecoveryScript: install $scriptPath"
            }
            else -> {
                onLog("ثبت اسکریپت AOSP Recovery (/cache/recovery/command) برای نصب $scriptPath...")
                shell(
                    "echo '--update_package=$scriptPath' > /cache/recovery/command && sync",
                    timeoutMs = 8000
                )
                "AOSP command: --update_package=$scriptPath"
            }
        }
        onLog("اجرای ریبوت ریکاوری برای شروع نصب خودکار ($scriptResult)...")
        runCatching { reboot("recovery") }
        return "$scriptResult — ریکاوری در حال اجرای خودکار نصب است ✅"
    }

    /**
     * Multi-ZIP flasher for the connected OTG Target Phone!
     * - If Target is in Custom Recovery: pushes all queued ZIPs in order and executes them
     *   sequentially (`twrp install` for TWRP/OrangeFox, or `openrecoveryscript` / CWM `extendedcommand`).
     * - If Target is in normal booted Android (`device` mode): checks if Target has Root (`su`),
     *   pushes all ZIPs via ADB Sync, stages `/cache/recovery/openrecoveryscript` via `su`,
     *   and reboots Target into Recovery to flash all ZIPs automatically.
     */
    fun flashZipQueueInTarget(
        resolver: ContentResolver,
        items: List<Triple<Uri, String, Long>>,
        wipeCacheAfter: Boolean,
        rebootToSystemAfter: Boolean,
        onLog: (String) -> Unit,
        onProgress: (index: Int, totalCount: Int, sent: Long, totalBytes: Long, fileName: String) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): String {
        if (items.isEmpty()) throw IllegalStateException("صف فایل‌های ZIP خالی است.")
        if (adbMode == "sideload") {
            throw IllegalStateException("در حالت ADB Sideload امکان اجرای صف چندفایله خودکار نیست؛ از ریکاوری معمولی یا دکمه Sideload تکی استفاده کنید.")
        }

        // Validate every ZIP/APK package header before pushing anything
        for ((idx, item) in items.withIndex()) {
            if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
            onLog("بررسی بسته #${idx + 1}: ${item.second}...")
            validateRecoveryFlashablePackage(resolver, item.first, item.second, onLog)
        }

        if (adbMode != "recovery") {
            // Normal Android Target -> requires su root on target to stage OpenRecoveryScript + reboot recovery
            val suOk = shell("if [ \"\$(id -u 2>/dev/null || echo 2000)\" = \"0\" ] || su -c 'id -u' 2>/dev/null | grep -qx '0'; then echo OK; else echo NO; fi", 10000).trim()
            if (!suOk.contains("OK")) {
                throw IllegalStateException(
                    "گوشی مقصد در حالت اندروید عادی است و دسترسی روت (su) ندارد.\n" +
                        "• یا گوشی مقصد را وارد ریکاوری کاستوم (TWRP / OrangeFox) کنید (از تب ADB دکمه Recovery)، یا در گوشی مقصد روت Magisk/KernelSU فعال باشد."
                )
            }

            val remoteDir = "/sdcard/OTG_Flash_Queue"
            shell("mkdir -p '$remoteDir' >/dev/null 2>&1 || true", 5000)
            val orsLines = mutableListOf<String>()

            for ((idx, item) in items.withIndex()) {
                if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
                val effSize = resolveExactStreamSize(resolver, item.first, item.third)
                val safeName = "%02d_%s".format(
                    Locale.US,
                    idx + 1,
                    item.second.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "pkg.zip" }
                )
                val remotePath = "$remoteDir/$safeName"
                onLog("ارسال بسته #${idx + 1}/${items.size} به گوشی دوم: $remotePath...")
                pushUri(
                    resolver = resolver,
                    uri = item.first,
                    remotePath = remotePath,
                    fileSize = effSize,
                    onLog = onLog,
                    onProgress = { s, t -> onProgress(idx, items.size, s, t, item.second) },
                    isCancelled = isCancelled
                )
                orsLines.add("install $remotePath")
            }

            if (wipeCacheAfter) {
                orsLines.add("wipe cache")
                orsLines.add("wipe dalvik")
            }

            val orsPayload = orsLines.joinToString("\n")
            val stageTmp = "/data/local/tmp/.otg_ors"
            shell(
                "cat <<'EOF' > $stageTmp\n$orsPayload\nEOF\n" +
                    "if [ \"\$(id -u)\" = \"0\" ]; then " +
                    "mkdir -p /cache/recovery && cp -f $stageTmp /cache/recovery/openrecoveryscript && chmod 644 /cache/recovery/openrecoveryscript && sync; " +
                    "else su -c 'mkdir -p /cache/recovery && cp -f $stageTmp /cache/recovery/openrecoveryscript && chmod 644 /cache/recovery/openrecoveryscript && sync'; fi && rm -f $stageTmp",
                timeoutMs = 15000
            )
            onLog("صف چندگانه OpenRecoveryScript (${items.size} فایل ZIP) با روت روی گوشی دوم ثبت شد؛ انتقال به ریکاوری...")
            runCatching { reboot("recovery") }
            return "${items.size} فایل ZIP برای فلش خودکار در ریکاوری گوشی دوم صف‌بندی و ریبوت شد ✅"
        }

        // Target is already in Custom Recovery
        val env = detectRecoveryEnvironment(onLog)
        val queueBase = when {
            env.sdWritable -> "${env.sdPath}/OTG_Flash_Queue"
            env.cacheWritable -> "/cache/OTG_Flash_Queue"
            else -> "/tmp/OTG_Flash_Queue"
        }
        shell("mkdir -p '$queueBase' >/dev/null 2>&1 || true", 5000)

        val remotePaths = mutableListOf<String>()
        for ((idx, item) in items.withIndex()) {
            if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
            val effSize = resolveExactStreamSize(resolver, item.first, item.third)
            val safeName = "%02d_%s".format(
                Locale.US,
                idx + 1,
                item.second.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "pkg.zip" }
            )
            val remotePath = "$queueBase/$safeName"
            onLog("ارسال بسته #${idx + 1}/${items.size} به ریکاوری مقصد: $remotePath...")
            pushUri(
                resolver = resolver,
                uri = item.first,
                remotePath = remotePath,
                fileSize = effSize,
                onLog = onLog,
                onProgress = { s, t -> onProgress(idx, items.size, s, t, item.second) },
                isCancelled = isCancelled
            )
            remotePaths.add(remotePath)
        }

        if (env.hasTwrpCli) {
            for ((idx, path) in remotePaths.withIndex()) {
                if (isCancelled()) throw CancellationException("عملیات پیش از اجرای کامل صف لغو شد.")
                onLog("نصب #${idx + 1}/${remotePaths.size} در ${env.flavor}: ${env.twrpBin} install $path")
                val rawOut = shell("${env.twrpBin} install \"$path\" 2>&1; echo \"__EC=${'$'}?\"", timeoutMs = 600000)
                val ecLine = rawOut.lineSequence().lastOrNull { it.startsWith("__EC=") }
                val exitCode = ecLine?.substringAfter("__EC=")?.trim()?.toIntOrNull() ?: 0
                val cleanOut = rawOut.lineSequence().filterNot { it.startsWith("__EC=") }.joinToString("\n").trim()
                onLog(cleanOut.ifBlank { "پایان نصب بسته #${idx + 1} (EC=$exitCode)." })
                if (exitCode != 0 ||
                    cleanOut.contains("Error installing zip file", ignoreCase = true) ||
                    cleanOut.contains("Updater process ended with ERROR", ignoreCase = true) ||
                    cleanOut.contains("Zip signature verification failed", ignoreCase = true)
                ) {
                    throw IllegalStateException(
                        cleanOut.ifBlank { "نصب بسته #${idx + 1} در ${env.flavor} با خطا متوقف شد (EC=$exitCode)." }
                    )
                }
            }
            if (wipeCacheAfter) {
                runCatching { shell("${env.twrpBin} wipe cache 2>&1 && ${env.twrpBin} wipe dalvik 2>&1", timeoutMs = 45000) }
            }
            if (queueBase.startsWith("/tmp/")) {
                runCatching { shell("rm -rf '$queueBase'", timeoutMs = 5000) }
            }
            if (rebootToSystemAfter) {
                onLog("ریبوت سیستم گوشی مقصد پس از پایان صف...")
                runCatching { reboot("") }
            }
            return "${remotePaths.size} فایل با موفقیت پشت‌سرهم در ${env.flavor} فلش شدند ✅"
        }

        // Non-TWRP script recovery fallback (CWM / ORS / AOSP)
        if (!env.cacheWritable || queueBase.startsWith("/tmp/")) {
            throw IllegalStateException("حافظه دائمی /cache یا /sdcard برای صف اسکریپت در ${env.flavor} قابل نوشتن نیست.")
        }
        val scriptPaths = remotePaths.map { p ->
            if (p.startsWith("/data/media/0/")) "/sdcard/" + p.removePrefix("/data/media/0/") else p
        }
        when {
            env.supportsExtendedCmd -> {
                val cmdText = scriptPaths.joinToString("\n") { "install_zip(\"$it\");" }
                shell("cat <<'EOF' > /cache/recovery/extendedcommand && sync\n$cmdText\nEOF", timeoutMs = 8000)
            }
            env.supportsOrs -> {
                val orsText = scriptPaths.joinToString("\n") { "install $it" } +
                    (if (wipeCacheAfter) "\nwipe cache\nwipe dalvik" else "")
                shell("cat <<'EOF' > /cache/recovery/openrecoveryscript && sync\n$orsText\nEOF", timeoutMs = 8000)
            }
            else -> {
                val cmdText = scriptPaths.joinToString("\n") { "--update_package=$it" }
                shell("cat <<'EOF' > /cache/recovery/command && sync\n$cmdText\nEOF", timeoutMs = 8000)
            }
        }
        onLog("صف اسکریپت ${remotePaths.size} فایل ثبت شد — ریبوت به ریکاوری برای اجرای خودکار...")
        runCatching { reboot("recovery") }
        return "${remotePaths.size} فایل ZIP در صف ریکاوری ${env.flavor} ثبت و اجرا شد ✅"
    }

    /**
     * Wipes /cache and Dalvik/ART cache across all custom recoveries:
     * - TWRP-family: runs `twrp wipe cache && twrp wipe dalvik`
     * - CWM / PhilZ / Carliv / AOSP / LineageOS: cleans mounted /cache (keeping /cache/recovery) & /data/dalvik-cache directly,
     *   or queues `extendedcommand` (`format("/cache");`) / `--wipe_cache` + `reboot recovery`.
     */
    fun wipeCacheInRecovery(onLog: (String) -> Unit): String = synchronized(usbIoLock) {
        if (adbMode == "sideload") {
            throw IllegalStateException("در حالت ADB Sideload امکان پاک‌سازی Cache نیست؛ ابتدا از Sideload خارج شوید.")
        }
        val env = detectRecoveryEnvironment(onLog)
        if (env.hasTwrpCli) {
            onLog("اجرای پاک‌سازی Cache و Dalvik در ${env.flavor} (${env.twrpBin} wipe)...")
            val out = shell("${env.twrpBin} wipe cache 2>&1 && ${env.twrpBin} wipe dalvik 2>&1", timeoutMs = 45000)
            onLog(out.ifBlank { "پاک‌سازی Cache و Dalvik در ${env.flavor} کامل شد ✅" })
            return out.ifBlank { "Wipe Cache & Dalvik OK (${env.flavor})" }
        }

        // Direct non-destructive clean of /cache contents (preserving /cache/recovery) + /data/dalvik-cache if mounted
        onLog("پاک‌سازی مستقیم Cache و Dalvik در ${env.flavor}...")
        val directOut = shell(
            "mount /cache >/dev/null 2>&1 || true; " +
                "CACHE_DONE=0; DALVIK_DONE=0; " +
                "if [ -d /cache ]; then " +
                "  for x in /cache/* /cache/.[!.]*; do " +
                "    [ -e \"\$x\" ] || continue; " +
                "    case \"\$x\" in /cache/recovery|/cache/lost+found) continue ;; esac; " +
                "    rm -rf \"\$x\" >/dev/null 2>&1 || true; " +
                "  done; CACHE_DONE=1; fi; " +
                "if [ -d /data/dalvik-cache ]; then rm -rf /data/dalvik-cache/* >/dev/null 2>&1 && DALVIK_DONE=1; fi; " +
                "sync; echo \"WIPE_STAT|cache=\$CACHE_DONE|dalvik=\$DALVIK_DONE\"",
            timeoutMs = 20000
        ).trim()

        if (directOut.contains("cache=1")) {
            val dalvikCleared = directOut.contains("dalvik=1")
            val msg = if (dalvikCleared) {
                "Cache و Dalvik در ${env.flavor} پاک‌سازی شدند ✅"
            } else {
                "پارتیشن Cache در ${env.flavor} پاک‌سازی شد ✅ (برای پاک‌سازی Dalvik در صورت رمزنگاری بودن /data، از منوی گوشی Mount Data را بزنید)"
            }
            onLog(msg)
            return msg
        }

        if (env.cacheWritable && env.supportsExtendedCmd) {
            shell("echo 'format(\"/cache\");' > /cache/recovery/extendedcommand && sync", timeoutMs = 8000)
            runCatching { reboot("recovery") }
            val msg = "اسکریپت پاک‌سازی Cache (extendedcommand) برای ${env.flavor} ثبت و اجرا شد ✅"
            onLog(msg)
            return msg
        }

        if (env.cacheWritable) {
            shell("echo '--wipe_cache' > /cache/recovery/command && sync", timeoutMs = 8000)
            runCatching { reboot("recovery") }
            val msg = "فرمان --wipe_cache در ${env.flavor} ثبت و ریکاوری ریبوت شد ✅"
            onLog(msg)
            return msg
        }

        throw IllegalStateException("پارتیشن /cache در ${env.flavor} قفل یا Mount نشده است؛ از منوی خود ریکاوری Mount /cache را فعال کنید.")
    }

    fun installApk(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        fileSize: Long,
        onLog: (String) -> Unit,
        onProgress: (sent: Long, total: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): String {
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "app.apk" }
        val remoteApk = "/data/local/tmp/$safeName"
        try {
            pushUri(resolver, uri, remoteApk, fileSize, onLog, onProgress, isCancelled = isCancelled)
        } catch (ce: CancellationException) {
            runCatching { shell("rm -f \"$remoteApk\"", timeoutMs = 4000) }
            throw ce
        }
        if (isCancelled()) {
            runCatching { shell("rm -f \"$remoteApk\"", timeoutMs = 4000) }
            throw CancellationException("نصب APK پیش از اجرا توسط کاربر لغو شد.")
        }
        onLog("در حال نصب $safeName از طریق pm install -r ...")
        val result = shell("pm install -r \"$remoteApk\"; rm -f \"$remoteApk\"", timeoutMs = 90000)
        onLog("نتیجه نصب APK: ${result.trim()}")
        return result
    }

    /**
     * Sends a flashable .zip to a target device in Recovery ADB Sideload mode (`sideload::`).
     * Automatically prioritizes legacy `sideload:<size>` on CWM/PhilZ/Carliv/Android 4.x `minadbd`
     * (when banner lacks `features=` and maxdata <= 4096), or `sideload-host:<size>:<block_size>` on modern
     * recoveries (TWRP / OrangeFox / PBRP / SHRP / LineageOS / AOSP), strictly verifying exact bytes sent!
     */
    fun sideloadUri(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        fileSize: Long,
        onLog: (String) -> Unit,
        onProgress: (sent: Long, total: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ) = synchronized(usbIoLock) {
        val effectiveSize = resolveExactStreamSize(resolver, uri, fileSize)
        require(effectiveSize > 0L) { "حجم فایل زیپ نامعتبر است ($effectiveSize)." }
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
        if (adbMode == "recovery") {
            throw IllegalStateException(
                "گوشی اکنون در منوی اصلی ریکاوری (recovery::) است، نه حالت Sideload!\n" +
                    "می‌توانید از دکمه «ارسال و نصب مستقیم در ریکاوری کاستوم» استفاده کنید یا وارد Sideload شوید."
            )
        }
        validateRecoveryFlashablePackage(resolver, uri, fileName, onLog)
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")

        val blockSize = 65536
        val wrteLimit = safeBulkChunkLen(min(remoteMaxData, SAFE_WRTE_MAX_DATA).coerceAtLeast(1024))
        val isLegacyMinadbd = !banner.contains("features=", ignoreCase = true) && remoteMaxData <= 4096

        fun runLegacySideload(legacyId: Int, remoteId: Int) {
            onLog("پروتکل Sideload کلاسیک باز شد (legacyId=$legacyId · remoteId=$remoteId · chunk=${wrteLimit}B) — شروع انتقال...")
            var sentTotal = 0L
            var closedEarly = false
            val remoteMessages = StringBuilder()
            var lastLogPctBucket = -1
            var lastUiReportAt = 0L
            var ackedFirst = false
            try {
                resolver.openInputStream(uri)?.let { raw ->
                    BufferedInputStream(raw, 256 * 1024).use { input ->
                        val buf = ByteArray(wrteLimit)
                        while (sentTotal < effectiveSize) {
                            if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
                            val wantNow = safeBulkChunkLen(min(buf.size.toLong(), effectiveSize - sentTotal).toInt())
                            val n = input.read(buf, 0, wantNow)
                            if (n <= 0) break
                            val chunk = if (n == buf.size) buf else buf.copyOf(n)
                            sendPacket(A_WRTE, legacyId, remoteId, chunk)

                            var chunkAcked = false
                            while (!chunkAcked && !closedEarly) {
                                val ack = readPacket(60000, isCancelled)
                                if (ack.arg1 != legacyId) continue
                                when (ack.cmd) {
                                    A_OKAY -> chunkAcked = true
                                    A_WRTE -> {
                                        if (ack.arg0 != 0) {
                                            runCatching { sendPacket(A_OKAY, legacyId, ack.arg0) }
                                        }
                                        val txt = String(ack.payload, Charsets.UTF_8)
                                            .trim('\u0000', ' ', '\r', '\n')
                                        if (txt.isNotBlank()) {
                                            if (remoteMessages.length < 240) {
                                                if (remoteMessages.isNotEmpty()) remoteMessages.append(" | ")
                                                remoteMessages.append(txt)
                                            }
                                            onLog("پیام ریکاوری: $txt")
                                            if (txt.contains("FAIL", ignoreCase = true)) {
                                                closedEarly = true
                                            }
                                        }
                                    }
                                    A_CLSE -> {
                                        closedEarly = true
                                    }
                                }
                            }
                            if (closedEarly) break

                            sentTotal += n
                            if (!ackedFirst) {
                                ackedFirst = true
                                onLog("اولین بسته Sideload کلاسیک تایید شد (${n}B) ✅ — در حال ارسال فایل...")
                            }
                            val now = System.currentTimeMillis()
                            val pct = ((sentTotal * 100L) / effectiveSize).toInt().coerceIn(0, 100)
                            val bucket = pct / 25
                            if (bucket > lastLogPctBucket && pct > 0) {
                                lastLogPctBucket = bucket
                                onLog("پیشرفت ADB Sideload کلاسیک: $pct% ($sentTotal / $effectiveSize بایت)")
                            }
                            if (now - lastUiReportAt >= 120L || sentTotal == effectiveSize) {
                                lastUiReportAt = now
                                onProgress(min(sentTotal, effectiveSize), effectiveSize)
                            }
                        }
                    }
                } ?: throw IllegalStateException("امکان خواندن فایل زیپ وجود ندارد.")

                // Check for any trailing error/status packet from minadbd before concluding
                while (true) {
                    val tail = runCatching { readPacket(if (sentTotal >= effectiveSize) 1500 else 250) }.getOrNull() ?: break
                    if (tail.arg1 != legacyId) continue
                    if (tail.cmd == A_WRTE) {
                        if (tail.arg0 != 0) {
                            runCatching { sendPacket(A_OKAY, legacyId, tail.arg0) }
                        }
                        val txt = String(tail.payload, Charsets.UTF_8).trim('\u0000', ' ', '\r', '\n')
                        if (txt.isNotBlank()) {
                            if (remoteMessages.length < 240) {
                                if (remoteMessages.isNotEmpty()) remoteMessages.append(" | ")
                                remoteMessages.append(txt)
                            }
                            onLog("وضعیت پایانی ریکاوری: $txt")
                        }
                    } else if (tail.cmd == A_CLSE) {
                        break
                    }
                }

                if (sentTotal < effectiveSize || remoteMessages.toString().contains("FAIL", ignoreCase = true)) {
                    val detail = buildString {
                        append("ارسال‌شده=$sentTotal/$effectiveSize بایت")
                        if (closedEarly) append(" · کانال توسط minadbd ریکاوری بسته شد (A_CLSE)")
                        if (remoteMessages.isNotEmpty()) append(" · پاسخ=${remoteMessages}")
                    }
                    throw IllegalStateException(
                        "انتقال ADB Sideload (حالت کلاسیک) نیمه‌کاره رد شد ($detail).\n" +
                            "• در ریکاوری‌های قدیمی (CWM / PhilZ / Carliv): فایل‌های بزرگ‌تر از حافظه موقت /tmp در حالت Sideload رد می‌شوند، یا باید در گوشی دوباره گزینه Install zip from sideload را بزنید.\n" +
                            "• راه‌حل قطعی برای CWM/PhilZ: از Sideload خارج شوید و فایل زیپ را با «ADB Push» به /sdcard/OTG_Flash/ بفرستید و از «Install zip from sdcard» فلش کنید."
                    )
                }

                onProgress(effectiveSize, effectiveSize)
                onLog("ارسال کامل فایل با ADB Sideload کلاسیک انجام شد ($sentTotal بایت) ✅ — در حال نصب روی ریکاوری...")
            } finally {
                if (remoteId != 0) {
                    runCatching { sendPacket(A_CLSE, legacyId, remoteId) }
                }
            }
        }

        val localId = localIdCounter++
        val primaryService = if (isLegacyMinadbd) {
            onLog("تشخیص حالت کلاسیک بدون features (maxdata=$remoteMaxData) — شروع مستقیم sideload:$effectiveSize (wrte=${wrteLimit}B)...")
            "sideload:$effectiveSize"
        } else {
            onLog("شروع ADB Sideload (sideload-host:$effectiveSize:$blockSize · wrte=${wrteLimit}B · maxdata=$remoteMaxData)...")
            "sideload-host:$effectiveSize:$blockSize"
        }

        sendPacket(A_OPEN, localId, 0, "$primaryService\u0000".toByteArray(Charsets.US_ASCII))
        var openResp = readPacket(30000, isCancelled)
        while (openResp.arg1 != localId) {
            openResp = readPacket(30000, isCancelled)
        }

        if (isLegacyMinadbd && openResp.cmd == A_OKAY && openResp.arg0 != 0) {
            runLegacySideload(localId, openResp.arg0)
            return@synchronized
        }

        if (openResp.cmd == A_CLSE) {
            if (openResp.arg0 != 0) {
                runCatching { sendPacket(A_CLSE, localId, openResp.arg0) }
            }
            val fallbackService = if (isLegacyMinadbd) {
                "sideload-host:$effectiveSize:$blockSize"
            } else {
                "sideload:$effectiveSize"
            }
            onLog("سرویس $primaryService توسط ریکاوری پذیرفته نشد — تلاش با $fallbackService...")
            val fbId = localIdCounter++
            sendPacket(A_OPEN, fbId, 0, "$fallbackService\u0000".toByteArray(Charsets.US_ASCII))
            var fbResp = readPacket(20000, isCancelled)
            while (fbResp.arg1 != fbId) {
                fbResp = readPacket(20000, isCancelled)
            }
            if (fbResp.cmd != A_OKAY || fbResp.arg0 == 0) {
                if (fbResp.arg0 != 0) {
                    runCatching { sendPacket(A_CLSE, fbId, fbResp.arg0) }
                }
                throw IllegalStateException(
                    "ریکاورى آماده دریافت Sideload نیست (پاسخ 0x%X). مطمئن شوید روی صفحه گوشی وارد بخش «ADB Sideload» شده‌اید و اگر قبلاً بسته شده، دوباره وارد شوید."
                        .format(fbResp.cmd)
                )
            }
            if (!isLegacyMinadbd) {
                runLegacySideload(fbId, fbResp.arg0)
                return@synchronized
            } else {
                // Fall through into sideload-host block engine below using fbId / fbResp.arg0
                openResp = fbResp
            }
        }

        if (openResp.cmd != A_OKAY) {
            throw IllegalStateException("گوشی مقصد آماده دریافت Sideload نیست (کد پاسخ: 0x%X).".format(openResp.cmd))
        }
        val hostLocalId = if (openResp.arg1 != 0) openResp.arg1 else localId
        val remoteId = openResp.arg0
        if (remoteId == 0) {
            throw IllegalStateException("شناسه کانال Sideload نامعتبر است (remoteId=0).")
        }

        val ctrlByteQueue = ArrayDeque<Byte>()
        var remoteClosed = false
        var sentBlocksBytes = 0L

        fun enqueueControlBytes(bytes: ByteArray) {
            for (b in bytes) ctrlByteQueue.addLast(b)
        }

        fun waitForOkayAndQueueWrte(timeoutMs: Int = 60000) {
            while (true) {
                val pkt = readPacket(timeoutMs, isCancelled)
                if (pkt.arg1 != hostLocalId) continue
                when (pkt.cmd) {
                    A_OKAY -> return
                    A_WRTE -> {
                        sendPacket(A_OKAY, hostLocalId, remoteId)
                        enqueueControlBytes(pkt.payload)
                    }
                    A_CLSE -> {
                        remoteClosed = true
                        return
                    }
                }
            }
        }

        fun nextControlMessage(): String {
            while (ctrlByteQueue.size < 8) {
                if (remoteClosed) return "DONEDONE"
                if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
                val pkt = readPacket(180000, isCancelled)
                if (pkt.arg1 != hostLocalId) continue
                when (pkt.cmd) {
                    A_WRTE -> {
                        sendPacket(A_OKAY, hostLocalId, remoteId)
                        enqueueControlBytes(pkt.payload)
                    }
                    A_CLSE -> {
                        remoteClosed = true
                        if (ctrlByteQueue.isEmpty()) return "DONEDONE"
                        break
                    }
                }
            }
            val takeLen = min(8, ctrlByteQueue.size)
            val msgBytes = ByteArray(takeLen)
            for (i in 0 until takeLen) msgBytes[i] = ctrlByteQueue.removeFirst()
            return String(msgBytes, Charsets.US_ASCII).trim('\u0000', ' ', '\r', '\n')
        }

        val pfd = runCatching { resolver.openFileDescriptor(uri, "r") }.getOrNull()
        val buf = ByteArray(blockSize)
        var loggedFirstBlock = false
        var seqStream: BufferedInputStream? = null
        var seqPos = 0L

        fun closeSeqStream() {
            runCatching { seqStream?.close() }
            seqStream = null
            seqPos = 0L
        }

        try {
            var fis = pfd?.let { FileInputStream(it.fileDescriptor) }
            var channel = fis?.channel
            var channelSeekable = channel != null && runCatching {
                channel.position(0L)
                true
            }.getOrDefault(false)
            if (!channelSeekable) {
                runCatching { fis?.close() }
                fis = null
                channel = null
            }
            try {
                while (true) {
                    if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
                    val msg = nextControlMessage()
                    if (msg == "DONEDONE") {
                        runCatching { sendPacket(A_CLSE, hostLocalId, remoteId) }
                        onProgress(effectiveSize, effectiveSize)
                        onLog("ADB Sideload با موفقیت روی ریکاورى تمام شد (DONEDONE).")
                        return@synchronized
                    }
                    if (msg == "FAILFAIL") {
                        runCatching { sendPacket(A_CLSE, hostLocalId, remoteId) }
                        throw IllegalStateException("ریکاورى مقصد فایل را رد کرد (FAILFAIL).")
                    }
                    val blockIdx = msg.toLongOrNull()
                        ?: throw IllegalStateException("پیام نامعتبر از Sideload ریکاوری: $msg")
                    val offset = blockIdx * blockSize.toLong()
                    val want = min(blockSize.toLong(), maxOf(0L, effectiveSize - offset)).toInt()
                    var payload: ByteArray? = null
                    if (channelSeekable && fis != null && channel != null) {
                        val seekRead = runCatching {
                            channel.position(offset)
                            var readTotal = 0
                            while (readTotal < want) {
                                val r = fis.read(buf, readTotal, want - readTotal)
                                if (r <= 0) break
                                readTotal += r
                            }
                            if (readTotal == want) {
                                if (readTotal == buf.size) buf.copyOf() else buf.copyOf(readTotal)
                            } else {
                                null
                            }
                        }.getOrNull()
                        if (seekRead != null) {
                            payload = seekRead
                        } else {
                            channelSeekable = false
                        }
                    }
                    if (payload == null) {
                        // Persistent sequential stream cursor for non-seekable SD Card / USB Flash URIs
                        if (seqStream == null || offset < seqPos) {
                            closeSeqStream()
                            val raw = resolver.openInputStream(uri)
                                ?: throw IllegalStateException("امکان باز کردن فایل زیپ برای بلاک $blockIdx وجود ندارد.")
                            seqStream = BufferedInputStream(raw, 256 * 1024)
                            seqPos = 0L
                        }
                        val activeSeq = seqStream!!
                        while (seqPos < offset) {
                            if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
                            val step = offset - seqPos
                            val s = activeSeq.skip(step)
                            if (s <= 0) {
                                if (activeSeq.read() == -1) break
                                seqPos++
                            } else {
                                seqPos += s
                            }
                        }
                        var readTotal = 0
                        while (readTotal < want) {
                            val r = activeSeq.read(buf, readTotal, want - readTotal)
                            if (r <= 0) break
                            readTotal += r
                        }
                        seqPos += readTotal.toLong()
                        if (readTotal != want) {
                            throw IllegalStateException("خواندن بلاک $blockIdx ناقص بود ($readTotal از $want بایت — ارتباط کارت حافظه/فلش را بررسی کنید).")
                        }
                        payload = buf.copyOf(readTotal)
                    }

                    if (!loggedFirstBlock) {
                        loggedFirstBlock = true
                        onLog("اولین درخواست بلاک ریکاوری (#$blockIdx · ${payload.size}B) دریافت شد — شروع ارسال...")
                    }

                    var pos = 0
                    val blockStartBytes = sentBlocksBytes
                    var lastSideloadReportAt = 0L
                    while (pos < payload.size) {
                        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
                        val partLen = safeBulkChunkLen(min(wrteLimit, payload.size - pos))
                        val part = if (pos == 0 && partLen == payload.size) payload else payload.copyOfRange(pos, pos + partLen)
                        sendPacket(A_WRTE, hostLocalId, remoteId, part)
                        waitForOkayAndQueueWrte()
                        pos += partLen
                        val now = System.currentTimeMillis()
                        if (now - lastSideloadReportAt >= 120L || pos == payload.size) {
                            lastSideloadReportAt = now
                            onProgress(min(effectiveSize, blockStartBytes + pos.toLong()), effectiveSize)
                        }
                    }
                    sentBlocksBytes = min(effectiveSize, blockStartBytes + payload.size.toLong())
                    onProgress(sentBlocksBytes, effectiveSize)
                }
            } catch (ce: CancellationException) {
                runCatching { sendPacket(A_CLSE, hostLocalId, remoteId) }
                throw ce
            } finally {
                closeSeqStream()
                runCatching { fis?.close() }
            }
        } finally {
            runCatching { pfd?.close() }
        }
    }

    /**
     * Pulls a remote file on the target device via standard ADB Sync `RECV` protocol
     * directly into [destUri] on the host phone without touching host internal temp files.
     */
    fun pullToUri(
        resolver: ContentResolver,
        remotePath: String,
        destUri: Uri,
        expectedSize: Long = 0L,
        onLog: (String) -> Unit,
        onProgress: (received: Long, total: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): Long = synchronized(usbIoLock) {
        if (adbMode == "sideload") {
            throw IllegalStateException("در حالت ADB Sideload امکان دریافت فایل (ADB Pull) وجود ندارد.")
        }
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
        val localId = localIdCounter++
        onLog("باز کردن کانال ADB Sync (RECV) برای دریافت $remotePath...")
        sendPacket(A_OPEN, localId, 0, "sync:\u0000".toByteArray(Charsets.US_ASCII))

        var remoteId = 0
        while (true) {
            if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
            val pkt = readPacket(15000, isCancelled)
            if (pkt.arg1 != localId) continue
            if (pkt.cmd == A_OKAY) {
                remoteId = pkt.arg0
                break
            }
            if (pkt.cmd == A_CLSE) {
                runCatching { sendPacket(A_CLSE, localId, pkt.arg0) }
                throw IllegalStateException("سرویس sync توسط ریکاوری/گوشی رد شد.")
            }
        }

        val syncIn = ArrayDeque<Byte>()
        val wrteLimit = min(remoteMaxData, SAFE_WRTE_MAX_DATA).coerceAtLeast(1024)

        fun sendSyncPayload(data: ByteArray) {
            var pos = 0
            while (pos < data.size) {
                if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
                val len = min(wrteLimit, data.size - pos)
                val part = if (pos == 0 && len == data.size) data else data.copyOfRange(pos, pos + len)
                sendPacket(A_WRTE, localId, remoteId, part)
                while (true) {
                    val ack = readPacket(30000, isCancelled)
                    if (ack.arg1 != localId) continue
                    if (ack.cmd == A_OKAY) break
                    if (ack.cmd == A_WRTE) {
                        for (b in ack.payload) syncIn.addLast(b)
                        sendPacket(A_OKAY, localId, remoteId)
                    } else if (ack.cmd == A_CLSE) {
                        throw IllegalStateException("کانال ADB Sync حین دریافت بسته شد.")
                    }
                }
                pos += len
            }
        }

        fun readSyncExact(count: Int, timeoutMs: Int = 30000): ByteArray {
            val out = ByteArray(count)
            var got = 0
            while (got < count && syncIn.isNotEmpty()) {
                out[got++] = syncIn.removeFirst()
            }
            while (got < count) {
                val pkt = readPacket(timeoutMs, isCancelled)
                if (pkt.arg1 != localId) continue
                when (pkt.cmd) {
                    A_WRTE -> {
                        for (b in pkt.payload) syncIn.addLast(b)
                        sendPacket(A_OKAY, localId, remoteId)
                        while (got < count && syncIn.isNotEmpty()) {
                            out[got++] = syncIn.removeFirst()
                        }
                    }
                    A_CLSE -> throw IllegalStateException("پایان غیرمنتظره کانال ADB Sync حین دریافت فایل.")
                }
            }
            return out
        }

        var receivedTotal = 0L
        try {
            val pathBytes = remotePath.toByteArray(Charsets.UTF_8)
            val recvReq = ByteBuffer.allocate(8 + pathBytes.size).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RECV".toByteArray(Charsets.US_ASCII))
                putInt(pathBytes.size)
                put(pathBytes)
            }.array()
            sendSyncPayload(recvReq)

            resolver.openOutputStream(destUri)?.buffered(256 * 1024)?.use { output ->
                while (true) {
                    if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
                    val chunkHdr = readSyncExact(8, timeoutMs = 45000)
                    val tag = String(chunkHdr, 0, 4, Charsets.US_ASCII)
                    val arg = ByteBuffer.wrap(chunkHdr, 4, 4).order(ByteOrder.LITTLE_ENDIAN).getInt()
                    when (tag) {
                        "DATA" -> {
                            val chunkSize = arg.coerceIn(0, 256 * 1024)
                            if (chunkSize > 0) {
                                val data = readSyncExact(chunkSize, timeoutMs = 45000)
                                output.write(data)
                                receivedTotal += chunkSize
                                val denom = maxOf(expectedSize, receivedTotal)
                                onProgress(receivedTotal, denom)
                            }
                        }
                        "DONE" -> {
                            output.flush()
                            break
                        }
                        "FAIL" -> {
                            val msg = if (arg > 0) String(readSyncExact(arg), Charsets.UTF_8) else "RECV FAIL"
                            throw IllegalStateException("خطای دریافت فایل از $remotePath: $msg")
                        }
                        else -> throw IllegalStateException("پاسخ نامعتبر ADB Sync RECV: $tag")
                    }
                }
            } ?: throw IllegalStateException("امکان باز کردن فایل مقصد روی حافظه گوشی میزبان وجود ندارد.")

            runCatching {
                sendSyncPayload(
                    byteArrayOf(
                        'Q'.code.toByte(), 'U'.code.toByte(), 'I'.code.toByte(), 'T'.code.toByte(),
                        0, 0, 0, 0
                    )
                )
            }
            onProgress(receivedTotal, maxOf(expectedSize, receivedTotal))
            onLog("دریافت فایل با موفقیت کامل شد ($receivedTotal بایت) ✅")
            return receivedTotal
        } finally {
            if (remoteId != 0) {
                runCatching { sendPacket(A_CLSE, localId, remoteId) }
            }
        }
    }

    private data class RecoveryPartitionTarget(
        val blockPath: String,
        val sizeBytes: Long,
        val useSu: Boolean,
        val stagingFile: String
    )

    private fun detectRecoveryBlockDevice(
        stagingFileName: String,
        onLog: (String) -> Unit
    ): RecoveryPartitionTarget {
        val probeScript = """
            UID=${'$'}(id -u 2>/dev/null || echo 2000)
            USE_SU=0
            if [ "${'$'}UID" != "0" ]; then
              if su -c 'id -u' 2>/dev/null | grep -qx '0'; then
                USE_SU=1
              else
                echo "NO_ROOT"
                exit 0
              fi
            fi
            run_cmd() {
              if [ "${'$'}USE_SU" = "1" ]; then
                su -c "${'$'}1"
              else
                sh -c "${'$'}1"
              fi
            }
            SLOT=${'$'}(getprop ro.boot.slot_suffix 2>/dev/null || true)
            PART=${'$'}(run_cmd 'for p in /dev/block/bootdevice/by-name/recovery'"${'$'}SLOT"' /dev/block/bootdevice/by-name/recovery /dev/block/bootdevice/by-name/RECOVERY'"${'$'}SLOT"' /dev/block/bootdevice/by-name/RECOVERY /dev/block/by-name/recovery'"${'$'}SLOT"' /dev/block/by-name/recovery /dev/block/by-name/RECOVERY'"${'$'}SLOT"' /dev/block/by-name/RECOVERY /dev/block/platform/*/by-name/recovery'"${'$'}SLOT"' /dev/block/platform/*/by-name/recovery /dev/block/platform/*/by-name/RECOVERY'"${'$'}SLOT"' /dev/block/platform/*/by-name/RECOVERY /dev/block/platform/*/*/by-name/recovery'"${'$'}SLOT"' /dev/block/platform/*/*/by-name/recovery /dev/block/platform/*/*/by-name/RECOVERY'"${'$'}SLOT"' /dev/block/platform/*/*/by-name/RECOVERY; do if [ -e "'"${'$'}p"'" ]; then echo "'"${'$'}p"'"; break; fi; done' 2>/dev/null)
            if [ -z "${'$'}PART" ]; then
              PART=${'$'}(run_cmd 'for f in /etc/twrp.fstab /etc/recovery.fstab /vendor/etc/recovery.fstab; do if [ -r "'"${'$'}f"'" ]; then hit='"${'$'}(grep -E "'"(^|[[:space:]])/recovery([[:space:]]|${'$'})"'" "'"${'$'}f"'" 2>/dev/null | tr " \t" "\n" | grep "^/dev/block/" | head -n 1)"'; if [ -n "'"${'$'}hit"'" ] && [ -e "'"${'$'}hit"'" ]; then echo "'"${'$'}hit"'"; break; fi; fi; done' 2>/dev/null)
            fi
            if [ -z "${'$'}PART" ]; then
              VBOOT=${'$'}(run_cmd 'for p in /dev/block/bootdevice/by-name/vendor_boot'"${'$'}SLOT"' /dev/block/by-name/vendor_boot'"${'$'}SLOT"' /dev/block/platform/*/*/by-name/vendor_boot'"${'$'}SLOT"'; do if [ -e "'"${'$'}p"'" ]; then echo "'"${'$'}p"'"; break; fi; done' 2>/dev/null)
              echo "NO_REC|${'$'}VBOOT"
              exit 0
            fi
            SIZE=${'$'}(run_cmd "blockdev --getsize64 '${'$'}PART' 2>/dev/null || wc -c < '${'$'}PART' 2>/dev/null || echo 0")
            STAGE=""
            if [ -d /sdcard ] && (mkdir -p /sdcard/OTG_Flash 2>/dev/null || [ -d /sdcard/OTG_Flash ]) && (touch "/sdcard/OTG_Flash/.wtest" 2>/dev/null && rm -f "/sdcard/OTG_Flash/.wtest" 2>/dev/null); then
              STAGE="/sdcard/OTG_Flash/$stagingFileName"
            elif [ -d /data/local/tmp ] && (touch "/data/local/tmp/.wtest" 2>/dev/null && rm -f "/data/local/tmp/.wtest" 2>/dev/null); then
              STAGE="/data/local/tmp/$stagingFileName"
            else
              STAGE="/tmp/$stagingFileName"
            fi
            echo "OK|${'$'}PART|${'$'}SIZE|${'$'}USE_SU|${'$'}STAGE"
        """.trimIndent()

        val out = shell(probeScript, timeoutMs = 15000).trim()
        val line = out.lineSequence().lastOrNull { it.isNotBlank() }.orEmpty()
        if (line == "NO_ROOT") {
            throw IllegalStateException(
                "دسترسی Root روی ADB برای خواندن/نوشتن مستقیم پارتیشن recovery وجود ندارد. " +
                    "گوشی مقصد را وارد ریکاوری کاستوم (TWRP / OrangeFox) کنید (یا روت Magisk/su داشته باشید)؛ برای بازگردانی می‌توانید از حالت Fastboot هم استفاده کنید."
            )
        }
        if (line.startsWith("NO_REC|")) {
            val vboot = line.substringAfter("NO_REC|", "").trim()
            val extra = if (vboot.isNotBlank()) " (این دستگاه از پارتیشن یکپارچه vendor_boot برای ریکاوری استفاده می‌کند؛ از بخش Fastboot مدیریت کنید)" else ""
            throw IllegalStateException("پارتیشن اختصاصی recovery روی گوشی مقصد پیدا نشد.$extra")
        }
        if (!line.startsWith("OK|")) {
            throw IllegalStateException("امکان شناسایی پارتیشن recovery وجود نداشت ($line).")
        }
        val parts = line.split("|")
        val blockPath = parts.getOrNull(1).orEmpty().trim()
        val sizeBytes = parts.getOrNull(2)?.trim()?.toLongOrNull() ?: 0L
        val useSu = parts.getOrNull(3)?.trim() == "1"
        val stage = parts.getOrNull(4).orEmpty().trim().ifBlank { "/tmp/$stagingFileName" }
        onLog("پارتیشن ریکاوری شناسایی شد: $blockPath (حجم=${if (sizeBytes > 0) "${sizeBytes / (1024 * 1024)} MB" else "نامشخص"} · su=$useSu) ✅")
        return RecoveryPartitionTarget(blockPath, sizeBytes, useSu, stage)
    }

    private fun validateRecoveryImageForRestore(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        onLog: (String) -> Unit
    ) {
        val header = ByteArray(512)
        val readCount = resolver.openInputStream(uri)?.use { it.read(header) } ?: -1
        if (readCount <= 0) {
            throw IllegalStateException("فایل ایمیج انتخاب‌شده ($fileName) قابل خواندن نیست یا خالی است.")
        }
        if (readCount >= 4 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() && header[3] == 0x04.toByte()
        ) {
            throw IllegalStateException("فایل «$fileName» یک آرشیو ZIP است، نه فایل .img! برای بازگردانی ریکاوری باید فایل استخراج‌شده .img را انتخاب کنید.")
        }
        if ((readCount >= 4 && header[0] == 0x04.toByte() && header[1] == 0x22.toByte() &&
                header[2] == 0x4D.toByte() && header[3] == 0x18.toByte()) ||
            (readCount >= 2 && header[0] == 0x1F.toByte() && header[1] == 0x8B.toByte()) ||
            (readCount >= 263 && String(header, 257, 5, Charsets.US_ASCII) == "ustar")
        ) {
            throw IllegalStateException("فایل «$fileName» فشرده (LZ4 / GZIP / TAR) است! ابتدا فایل recovery.img را استخراج کنید.")
        }
        val kind = when {
            readCount >= 8 && String(header, 0, 8, Charsets.US_ASCII) == "ANDROID!" -> "Android Boot/Recovery Image (ANDROID!)"
            readCount >= 4 && String(header, 0, 4, Charsets.US_ASCII) == "AVB0" -> "Android Verified Boot Image (AVB0)"
            else -> "Raw Recovery Image (.img)"
        }
        onLog("بررسی فایل بازگردانی ($fileName): $kind ✅")
    }

    fun backupRecoveryToUri(
        resolver: ContentResolver,
        destUri: Uri,
        destName: String,
        onLog: (String) -> Unit,
        onProgress: (doneBytes: Long, totalBytes: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): Long {
        if (adbMode == "sideload") {
            throw IllegalStateException("در حالت ADB Sideload امکان بکاپ گرفتن نیست؛ ابتدا Sideload را لغو کنید.")
        }
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
        val target = detectRecoveryBlockDevice("otg_recovery_backup.img", onLog)
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")

        val ddRaw = "dd if=\"${target.blockPath}\" of=\"${target.stagingFile}\" bs=1048576 2>&1 && chmod 0644 \"${target.stagingFile}\" && wc -c < \"${target.stagingFile}\""
        val ddCmd = if (target.useSu) {
            "su -c '${ddRaw.replace("'", "'\\''")}'"
        } else {
            ddRaw
        }

        try {
            onLog("در حال خواندن و استخراج پارتیشن ریکاوری روی دستگاه مقصد...")
            val dumpOut = shell(ddCmd, timeoutMs = 120000).trim()
            if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
            val dumpedSize = dumpOut.lineSequence().lastOrNull { it.trim().all { ch -> ch.isDigit() } }?.trim()?.toLongOrNull()
                ?: target.sizeBytes
            if (dumpedSize <= 0L) {
                throw IllegalStateException("استخراج پارتیشن ریکاوری ناموفق بود: $dumpOut")
            }
            onLog("ایمیج موقت ریکاوری استخراج شد (${dumpedSize / (1024 * 1024)} MB) — شروع انتقال به گوشی میزبان ($destName)...")
            return pullToUri(
                resolver = resolver,
                remotePath = target.stagingFile,
                destUri = destUri,
                expectedSize = dumpedSize,
                onLog = onLog,
                onProgress = onProgress,
                isCancelled = isCancelled
            )
        } finally {
            val rmCmd = if (target.useSu) "su -c 'rm -f \"${target.stagingFile}\"'" else "rm -f \"${target.stagingFile}\""
            runCatching { shell(rmCmd, timeoutMs = 5000) }
        }
    }

    fun restoreRecoveryFromUri(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        fileSize: Long,
        onLog: (String) -> Unit,
        onProgress: (sent: Long, total: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): String {
        if (adbMode == "sideload") {
            throw IllegalStateException("در حالت ADB Sideload امکان فلش مستقیم پارتیشن .img نیست؛ Sideload را لغو کنید.")
        }
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
        validateRecoveryImageForRestore(resolver, uri, fileName, onLog)
        if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")

        val target = detectRecoveryBlockDevice("otg_recovery_restore.img", onLog)
        if (target.sizeBytes > 0L && fileSize > target.sizeBytes) {
            throw IllegalStateException(
                "حجم فایل «$fileName» (${fileSize} بایت) از ظرفیت پارتیشن recovery دستگاه (${target.sizeBytes} بایت) بزرگ‌تر است!"
            )
        }

        try {
            pushUri(resolver, uri, target.stagingFile, fileSize, onLog, onProgress, isCancelled = isCancelled)
            if (isCancelled()) throw CancellationException("عملیات توسط کاربر لغو شد.")
            onLog("در حال نوشتن $fileName روی پارتیشن ${target.blockPath}...")
            val writeRaw = "dd if=\"${target.stagingFile}\" of=\"${target.blockPath}\" bs=1048576 conv=fsync 2>&1 && sync"
            val writeCmd = if (target.useSu) {
                "su -c '${writeRaw.replace("'", "'\\''")}'"
            } else {
                writeRaw
            }
            val writeOut = shell(writeCmd, timeoutMs = 180000).trim()
            onLog("بازگردانی پارتیشن ریکاوری با موفقیت انجام شد ✅\n${writeOut.take(200)}")
            return writeOut
        } finally {
            val rmCmd = if (target.useSu) "su -c 'rm -f \"${target.stagingFile}\"'" else "rm -f \"${target.stagingFile}\""
            runCatching { shell(rmCmd, timeoutMs = 5000) }
        }
    }

    /**
     * Pulls a small remote file (e.g. screenshot PNG) directly into memory via ADB Sync RECV.
     */
    fun pullToBytes(
        remotePath: String,
        maxBytes: Int = 24 * 1024 * 1024
    ): ByteArray = synchronized(usbIoLock) {
        if (adbMode == "sideload") {
            throw IllegalStateException("در حالت ADB Sideload امکان دریافت فایل نیست.")
        }
        val localId = localIdCounter++
        sendPacket(A_OPEN, localId, 0, "sync:\u0000".toByteArray(Charsets.US_ASCII))

        var remoteId = 0
        while (true) {
            val pkt = readPacket(10000)
            if (pkt.arg1 != localId) continue
            if (pkt.cmd == A_OKAY) {
                remoteId = pkt.arg0
                break
            }
            if (pkt.cmd == A_CLSE) {
                runCatching { sendPacket(A_CLSE, localId, pkt.arg0) }
                throw IllegalStateException("سرویس sync توسط دستگاه رد شد.")
            }
        }

        val syncIn = ArrayDeque<Byte>()
        val wrteLimit = min(remoteMaxData, SAFE_WRTE_MAX_DATA).coerceAtLeast(1024)

        fun sendSyncPayload(data: ByteArray) {
            var pos = 0
            while (pos < data.size) {
                val len = min(wrteLimit, data.size - pos)
                val part = if (pos == 0 && len == data.size) data else data.copyOfRange(pos, pos + len)
                sendPacket(A_WRTE, localId, remoteId, part)
                while (true) {
                    val ack = readPacket(15000)
                    if (ack.arg1 != localId) continue
                    if (ack.cmd == A_OKAY) break
                    if (ack.cmd == A_WRTE) {
                        for (b in ack.payload) syncIn.addLast(b)
                        sendPacket(A_OKAY, localId, remoteId)
                    } else if (ack.cmd == A_CLSE) {
                        throw IllegalStateException("کانال ADB Sync حین دریافت بسته شد.")
                    }
                }
                pos += len
            }
        }

        fun readSyncExact(count: Int, timeoutMs: Int = 15000): ByteArray {
            val out = ByteArray(count)
            var got = 0
            while (got < count && syncIn.isNotEmpty()) {
                out[got++] = syncIn.removeFirst()
            }
            while (got < count) {
                val pkt = readPacket(timeoutMs)
                if (pkt.arg1 != localId) continue
                when (pkt.cmd) {
                    A_WRTE -> {
                        for (b in pkt.payload) syncIn.addLast(b)
                        sendPacket(A_OKAY, localId, remoteId)
                        while (got < count && syncIn.isNotEmpty()) {
                            out[got++] = syncIn.removeFirst()
                        }
                    }
                    A_CLSE -> throw IllegalStateException("پایان غیرمنتظره کانال ADB Sync.")
                }
            }
            return out
        }

        val outBytes = ByteArrayOutputStream()
        try {
            val pathBytes = remotePath.toByteArray(Charsets.UTF_8)
            val recvReq = ByteBuffer.allocate(8 + pathBytes.size).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RECV".toByteArray(Charsets.US_ASCII))
                putInt(pathBytes.size)
                put(pathBytes)
            }.array()
            sendSyncPayload(recvReq)

            while (true) {
                val chunkHdr = readSyncExact(8, timeoutMs = 15000)
                val tag = String(chunkHdr, 0, 4, Charsets.US_ASCII)
                val arg = ByteBuffer.wrap(chunkHdr, 4, 4).order(ByteOrder.LITTLE_ENDIAN).getInt()
                when (tag) {
                    "DATA" -> {
                        val chunkSize = arg.coerceIn(0, 256 * 1024)
                        if (chunkSize > 0) {
                            val data = readSyncExact(chunkSize, timeoutMs = 15000)
                            if (outBytes.size() + chunkSize > maxBytes) {
                                throw IllegalStateException("حجم فایل دریافتی بیش از حد مجاز است.")
                            }
                            outBytes.write(data)
                        }
                    }
                    "DONE" -> break
                    "FAIL" -> {
                        val msg = if (arg > 0) String(readSyncExact(arg), Charsets.UTF_8) else "RECV FAIL"
                        throw IllegalStateException("خطا در دریافت $remotePath: $msg")
                    }
                    else -> throw IllegalStateException("فریم نامعتبر RECV: $tag")
                }
            }
            runCatching {
                sendSyncPayload(
                    byteArrayOf(
                        'Q'.code.toByte(), 'U'.code.toByte(), 'I'.code.toByte(), 'T'.code.toByte(),
                        0, 0, 0, 0
                    )
                )
            }
            return outBytes.toByteArray()
        } finally {
            if (remoteId != 0) {
                runCatching { sendPacket(A_CLSE, localId, remoteId) }
            }
        }
    }

    /**
     * Captures a live PNG screenshot of the connected OTG target phone (inspired by Bugjaeger & aShell You),
     * rescuing devices with broken/unresponsive touchscreens.
     */
    fun captureScreenshotPng(onLog: (String) -> Unit): ByteArray {
        if (adbMode == "sideload") {
            throw IllegalStateException("در صفحه ADB Sideload امکان اسکرین‌شات وجود ندارد.")
        }
        val tmpPath = "/data/local/tmp/_otg_cap.png"
        try {
            val capOut = shell("screencap -p $tmpPath 2>&1; wc -c < $tmpPath 2>/dev/null || echo 0", timeoutMs = 15000)
            val bytes = pullToBytes(tmpPath)
            if (bytes.size < 64) {
                throw IllegalStateException("اسکرین‌شات خالی بود ($capOut).")
            }
            onLog("اسکرین‌شات زنده از صفحه گوشی مقصد گرفته شد (${bytes.size / 1024} KB) ✅")
            return bytes
        } finally {
            runCatching { shell("rm -f $tmpPath", timeoutMs = 4000) }
        }
    }

    fun readLogcatSnapshot(
        minPriority: String = "I",
        tagOrKeywordFilter: String = "",
        maxLines: Int = 250
    ): String {
        val allowed = setOf("V", "D", "I", "W", "E", "F")
        val prio = minPriority.uppercase(Locale.US).takeIf { it in allowed } ?: "I"
        val safeMax = maxLines.coerceIn(50, 800)
        val raw = shell("logcat -d -t $safeMax -v threadtime *:$prio 2>&1 || logcat -d -v time *:$prio 2>&1", timeoutMs = 15000)
        val filter = tagOrKeywordFilter.trim()
        if (filter.isEmpty()) return raw.trim()
        return raw.lineSequence()
            .filter { it.contains(filter, ignoreCase = true) }
            .joinToString("\n")
            .ifBlank { "(هیچ لاگی با فیلتر «$filter» یافت نشد)" }
    }

    fun clearLogcat(): String {
        return shell("logcat -c 2>&1", timeoutMs = 6000).ifBlank { "Logcat buffer cleared ✅" }
    }

    fun sendRemoteInput(sanitizedInputArgs: String): String {
        val clean = sanitizedInputArgs.replace(Regex("[^A-Za-z0-9_ .-]"), "").trim()
        require(clean.isNotBlank()) { "ورودی نامعتبر است." }
        return shell("input $clean 2>&1", timeoutMs = 6000).ifBlank { "input $clean ✅" }
    }

    fun readLiveTargetTelemetry(): String {
        val script = "echo \"MODEL=$(getprop ro.product.manufacturer) $(getprop ro.product.model) ($(getprop ro.product.device))\" ; " +
            "echo \"ANDROID=$(getprop ro.build.version.release) (SDK $(getprop ro.build.version.sdk)) · ABI=$(getprop ro.product.cpu.abi)\" ; " +
            "dumpsys battery 2>/dev/null | grep -E 'level:|temperature:|status:' | tr '\\n' ' ' ; echo '' ; " +
            "df -h /data 2>/dev/null | tail -n 1 || df /data 2>/dev/null | tail -n 1 ; " +
            "head -n 3 /proc/meminfo 2>/dev/null | tr '\\n' ' '"
        return shell(script, timeoutMs = 8000).trim()
    }
}
