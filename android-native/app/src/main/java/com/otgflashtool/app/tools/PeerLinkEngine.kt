package com.otgflashtool.app.tools

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.otgflashtool.app.root.RootEngine
import com.otgflashtool.app.shizuku.ShizukuEngine
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

enum class AppOperationMode(
    val labelFa: String,
    val labelEn: String
) {
    STANDALONE("حالت تکی (Standalone)", "Standalone (Single Phone)"),
    HOST_CONTROLLER("میزبان / کنترل‌کننده (گوشی اول)", "Host / Controller (Phone 1)"),
    TARGET_LISTENER("هدف / دریافت‌کننده (گوشی دوم)", "Target / Listener (Phone 2)")
}

enum class PeerRemoteRebootTarget(
    val adbArg: String,
    val labelFa: String,
    val labelEn: String
) {
    SYSTEM("", "ریبوت سیستم", "Reboot System"),
    RECOVERY("recovery", "ریکاوری", "Recovery"),
    BOOTLOADER("bootloader", "بوت‌لودر / Fastboot", "Bootloader"),
    FASTBOOTD("fastboot", "FastbootD", "FastbootD"),
    MTK_PRELOADER("preloader", "مدیاتک Preloader", "MTK Preloader"),
    EDL("edl", "کوالکام EDL 9008", "Qualcomm EDL")
}

data class PeerDeviceInfo(
    val appVersion: String,
    val brand: String,
    val model: String,
    val codename: String,
    val sdkInt: Int,
    val abiLabel: String,
    val is64Bit: Boolean,
    val isAb: Boolean,
    val batteryPct: Int,
    val hasRoot: Boolean,
    val shizukuReady: Boolean,
    val hostIp: String,
    val tcpPort: Int
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("appVersion", appVersion)
        put("brand", brand)
        put("model", model)
        put("codename", codename)
        put("sdkInt", sdkInt)
        put("abiLabel", abiLabel)
        put("is64Bit", is64Bit)
        put("isAb", isAb)
        put("batteryPct", batteryPct)
        put("hasRoot", hasRoot)
        put("shizukuReady", shizukuReady)
        put("hostIp", hostIp)
        put("tcpPort", tcpPort)
    }

    companion object {
        fun fromJson(obj: JSONObject, fallbackIp: String, fallbackPort: Int): PeerDeviceInfo = PeerDeviceInfo(
            appVersion = obj.optString("appVersion", "?"),
            brand = obj.optString("brand", Build.BRAND ?: "?"),
            model = obj.optString("model", "?"),
            codename = obj.optString("codename", "?"),
            sdkInt = obj.optInt("sdkInt", 0),
            abiLabel = obj.optString("abiLabel", "?"),
            is64Bit = obj.optBoolean("is64Bit", false),
            isAb = obj.optBoolean("isAb", false),
            batteryPct = obj.optInt("batteryPct", -1),
            hasRoot = obj.optBoolean("hasRoot", false),
            shizukuReady = obj.optBoolean("shizukuReady", false),
            hostIp = obj.optString("hostIp", fallbackIp).ifBlank { fallbackIp },
            tcpPort = obj.optInt("tcpPort", fallbackPort)
        )
    }
}

data class DiscoveredPeer(
    val ip: String,
    val port: Int,
    val deviceLabel: String,
    val codename: String,
    val appVersion: String,
    val lastSeenMs: Long
)

data class PeerReceivedFile(
    val id: String,
    val fileName: String,
    val uriString: String,
    val savedPathLabel: String,
    val sizeBytes: Long,
    val sha256: String,
    val codename: String,
    val autoQueued: Boolean,
    val receivedAtMs: Long
)

object PeerLinkEngine {

    const val UDP_DISCOVERY_PORT = 27885
    const val DEFAULT_TCP_PORT = 27886
    private const val MAGIC = 0x4F544750 // "OTGP"
    private const val FRAME_JSON = 1
    private const val MAX_JSON_BYTES = 2 * 1024 * 1024

    fun generateDefaultPin(): String = ((1000..9999).random()).toString()

    fun getLocalIpv4Addresses(): List<String> {
        val result = linkedSetOf<String>()
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val nif = ifaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress?.trim().orEmpty()
                        if (host.isNotBlank() && !host.startsWith("127.")) {
                            result.add(host)
                        }
                    }
                }
            }
        }
        return result.toList()
    }

    private fun getBroadcastTargets(): List<InetAddress> {
        val targets = linkedSetOf<InetAddress>()
        runCatching { targets.add(InetAddress.getByName("255.255.255.255")) }
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val nif = ifaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                for (ia in nif.interfaceAddresses) {
                    val bcast = ia.broadcast
                    if (bcast is Inet4Address) {
                        targets.add(bcast)
                    }
                }
            }
        }
        return targets.toList()
    }

    fun readBatteryPercent(context: Context): Int {
        return runCatching {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else -1
        }.getOrDefault(-1)
    }

    fun collectSelfPeerInfo(
        context: Context,
        appVersion: String,
        hasRoot: Boolean,
        shizukuReady: Boolean,
        tcpPort: Int = DEFAULT_TCP_PORT
    ): PeerDeviceInfo {
        val profile = CustomRomRecoveryEngine.detectHostProfile(context)
        val primaryIp = getLocalIpv4Addresses().firstOrNull() ?: "127.0.0.1"
        val primaryAbi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        } else {
            ""
        }.ifBlank { if (profile.is64Bit) "arm64-v8a" else "armeabi-v7a" }
        return PeerDeviceInfo(
            appVersion = appVersion,
            brand = profile.brand,
            model = profile.model,
            codename = profile.codename,
            sdkInt = profile.androidSdk,
            abiLabel = primaryAbi,
            is64Bit = profile.is64Bit,
            isAb = profile.isAb,
            batteryPct = readBatteryPercent(context),
            hasRoot = hasRoot,
            shizukuReady = shizukuReady,
            hostIp = primaryIp,
            tcpPort = tcpPort
        )
    }

    class PeerLinkServer(
        private val context: Context,
        private val appVersion: String,
        private val port: Int,
        private val pinProvider: () -> String,
        private val allowRemoteControlProvider: () -> Boolean,
        private val rootGrantedProvider: () -> Boolean,
        private val shizukuReadyProvider: () -> Boolean,
        private val onLog: (String) -> Unit,
        private val onFileReceived: (PeerReceivedFile) -> Unit,
        private val onRemoteCommand: (String) -> Unit
    ) {
        private val running = AtomicBoolean(false)
        private var serverSocket: ServerSocket? = null
        private var acceptThread: Thread? = null
        private var beaconThread: Thread? = null

        fun start() {
            if (!running.compareAndSet(false, true)) return
            val ss = ServerSocket()
            ss.reuseAddress = true
            ss.bind(InetSocketAddress(port))
            serverSocket = ss

            acceptThread = Thread {
                onLog("PeerLink Listener شروع شد روی پورت TCP $port ✅")
                while (running.get()) {
                    try {
                        val client = ss.accept()
                        Thread { handleClient(client) }.apply { isDaemon = true }.start()
                    } catch (_: Exception) {
                        if (running.get()) {
                            runCatching { Thread.sleep(150) }
                        }
                    }
                }
            }.apply {
                isDaemon = true
                name = "PeerLinkAccept"
                start()
            }

            beaconThread = Thread {
                val dgram = runCatching {
                    DatagramSocket().apply { broadcast = true }
                }.getOrNull()
                while (running.get() && dgram != null) {
                    try {
                        val payload = JSONObject().apply {
                            put("app", "OTGFlashTool")
                            put("ver", appVersion)
                            put("port", port)
                            put("label", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
                            put("codename", Build.DEVICE ?: "")
                        }.toString().toByteArray(Charsets.UTF_8)
                        for (addr in getBroadcastTargets()) {
                            runCatching {
                                dgram.send(DatagramPacket(payload, payload.size, addr, UDP_DISCOVERY_PORT))
                            }
                        }
                    } catch (_: Exception) {
                    }
                    runCatching { Thread.sleep(2000) }
                }
                runCatching { dgram?.close() }
            }.apply {
                isDaemon = true
                name = "PeerLinkBeacon"
                start()
            }
        }

        fun stop() {
            if (!running.compareAndSet(true, false)) return
            runCatching { serverSocket?.close() }
            serverSocket = null
            acceptThread = null
            beaconThread = null
            onLog("PeerLink Listener متوقف شد.")
        }

        private fun handleClient(socket: Socket) {
            socket.use { sock ->
                runCatching {
                    sock.soTimeout = 120_000
                    val dis = DataInputStream(BufferedInputStream(sock.getInputStream()))
                    val dos = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))

                    val reqJson = readJsonFrame(dis)
                    val action = reqJson.optString("action", "")
                    val suppliedPin = reqJson.optString("pin", "").trim()
                    val expectedPin = pinProvider().trim()

                    if (expectedPin.isNotEmpty() && suppliedPin != expectedPin) {
                        sendJsonFrame(
                            dos,
                            JSONObject().apply {
                                put("ok", false)
                                put("error", "PIN اشتباه است (کد ۴ رقمی گوشی هدف را بررسی کنید).")
                            }
                        )
                        return
                    }

                    when (action) {
                        "PING_INFO" -> {
                            val selfInfo = collectSelfPeerInfo(
                                context = context,
                                appVersion = appVersion,
                                hasRoot = rootGrantedProvider(),
                                shizukuReady = shizukuReadyProvider(),
                                tcpPort = port
                            )
                            sendJsonFrame(
                                dos,
                                JSONObject().apply {
                                    put("ok", true)
                                    put("info", selfInfo.toJson())
                                }
                            )
                            onLog("PeerLink Handshake ✅ از ${sock.inetAddress?.hostAddress}")
                        }

                        "FILE_PUSH" -> {
                            val fileName = reqJson.optString("fileName", "peer_file.bin")
                                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                                .ifBlank { "peer_file.bin" }
                            val sizeBytes = reqJson.optLong("sizeBytes", 0L)
                            val expectedSha = reqJson.optString("sha256", "").trim().lowercase(Locale.US)
                            val codename = reqJson.optString("codename", Build.DEVICE ?: "")
                            val autoQueue = reqJson.optBoolean("autoAddQueue", true)
                            if (sizeBytes <= 0L) {
                                sendJsonFrame(
                                    dos,
                                    JSONObject().apply {
                                        put("ok", false)
                                        put("error", "حجم فایل نامعتبر است ($sizeBytes).")
                                    }
                                )
                                return
                            }
                            onLog("در حال دریافت فایل Peer: $fileName ($sizeBytes B)...")
                            val received = receiveBinaryFile(
                                dis = dis,
                                fileName = fileName,
                                sizeBytes = sizeBytes,
                                expectedSha256 = expectedSha,
                                codename = codename,
                                autoQueue = autoQueue
                            )
                            onFileReceived(received)
                            sendJsonFrame(
                                dos,
                                JSONObject().apply {
                                    put("ok", true)
                                    put("savedPath", received.savedPathLabel)
                                    put("sha256", received.sha256)
                                    put("message", "$fileName با موفقیت دریافت و تایید شد ✅")
                                }
                            )
                            onLog("دریافت فایل کامل شد ✅: ${received.fileName} (SHA-256: ${received.sha256.take(12)}...)")
                        }

                        "REBOOT_CMD" -> {
                            if (!allowRemoteControlProvider()) {
                                sendJsonFrame(
                                    dos,
                                    JSONObject().apply {
                                        put("ok", false)
                                        put("error", "کنترل و ریبوت از راه دور در گوشی هدف خاموش است.")
                                    }
                                )
                                return
                            }
                            val targetName = reqJson.optString("target", "SYSTEM")
                            val target = runCatching {
                                PeerRemoteRebootTarget.valueOf(targetName)
                            }.getOrDefault(PeerRemoteRebootTarget.SYSTEM)
                            onRemoteCommand("Remote Reboot -> ${target.labelEn}")
                            val out = executeLocalReboot(
                                target = target,
                                hasRoot = rootGrantedProvider(),
                                shizukuReady = shizukuReadyProvider()
                            )
                            sendJsonFrame(
                                dos,
                                JSONObject().apply {
                                    put("ok", out.first)
                                    put("output", out.second)
                                    if (!out.first) put("error", out.second)
                                }
                            )
                        }

                        "SHELL_CMD" -> {
                            if (!allowRemoteControlProvider()) {
                                sendJsonFrame(
                                    dos,
                                    JSONObject().apply {
                                        put("ok", false)
                                        put("error", "اجرای دستور از راه دور در گوشی هدف خاموش است.")
                                    }
                                )
                                return
                            }
                            val cmd = reqJson.optString("command", "").trim()
                            if (cmd.isEmpty()) {
                                sendJsonFrame(
                                    dos,
                                    JSONObject().apply {
                                        put("ok", false)
                                        put("error", "دستور خالی است.")
                                    }
                                )
                                return
                            }
                            onRemoteCommand("Remote Shell: $cmd")
                            val out = executeLocalShell(
                                command = cmd,
                                hasRoot = rootGrantedProvider(),
                                shizukuReady = shizukuReadyProvider()
                            )
                            sendJsonFrame(
                                dos,
                                JSONObject().apply {
                                    put("ok", true)
                                    put("output", out)
                                }
                            )
                        }

                        else -> {
                            sendJsonFrame(
                                dos,
                                JSONObject().apply {
                                    put("ok", false)
                                    put("error", "دستور ناشناخته: $action")
                                }
                            )
                        }
                    }
                }.onFailure { err ->
                    onLog("PeerLink Client Error (${sock.inetAddress?.hostAddress ?: "?"}): ${err.message}")
                }
            }
        }

        private fun receiveBinaryFile(
            dis: DataInputStream,
            fileName: String,
            sizeBytes: Long,
            expectedSha256: String,
            codename: String,
            autoQueue: Boolean
        ): PeerReceivedFile {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            var remaining = sizeBytes
            var written = 0L

            var resultUri: Uri
            var savedLabel: String

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                    put(MediaStore.Downloads.RELATIVE_PATH, "Download/OTGFlashTool/PeerReceived")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("خطا در ایجاد فایل در Downloads/OTGFlashTool/PeerReceived")
                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        while (remaining > 0L) {
                            val toRead = minOf(remaining, buffer.size.toLong()).toInt()
                            val n = dis.read(buffer, 0, toRead)
                            if (n < 0) throw IllegalStateException("اتصال حین دریافت فایل قطع شد.")
                            out.write(buffer, 0, n)
                            digest.update(buffer, 0, n)
                            remaining -= n
                            written += n
                        }
                        out.flush()
                    } ?: throw IllegalStateException("امکان باز کردن خروجی MediaStore وجود ندارد.")
                    val doneVals = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    resolver.update(itemUri, doneVals, null, null)
                } catch (t: Throwable) {
                    runCatching { resolver.delete(itemUri, null, null) }
                    throw t
                }
                resultUri = itemUri
                savedLabel = "Downloads/OTGFlashTool/PeerReceived/$fileName"
            } else {
                val dir = runCatching {
                    val pub = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    File(pub, "OTGFlashTool/PeerReceived").apply { mkdirs() }
                }.getOrNull()?.takeIf { it.exists() && it.canWrite() }
                    ?: File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir, "PeerReceived").apply { mkdirs() }
                val dest = File(dir, fileName)
                try {
                    FileOutputStream(dest).use { out ->
                        while (remaining > 0L) {
                            val toRead = minOf(remaining, buffer.size.toLong()).toInt()
                            val n = dis.read(buffer, 0, toRead)
                            if (n < 0) throw IllegalStateException("اتصال حین دریافت فایل قطع شد.")
                            out.write(buffer, 0, n)
                            digest.update(buffer, 0, n)
                            remaining -= n
                            written += n
                        }
                        out.flush()
                    }
                } catch (t: Throwable) {
                    runCatching { dest.delete() }
                    throw t
                }
                resultUri = Uri.fromFile(dest)
                savedLabel = dest.absolutePath
            }

            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            if (expectedSha256.isNotBlank() && !actualSha.equals(expectedSha256, ignoreCase = true)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching { context.contentResolver.delete(resultUri, null, null) }
                } else {
                    runCatching { File(savedLabel).delete() }
                }
                throw IllegalStateException("خطای SHA-256 در فایل دریافتی ($fileName)!")
            }

            return PeerReceivedFile(
                id = "peer_${System.currentTimeMillis()}_$fileName",
                fileName = fileName,
                uriString = resultUri.toString(),
                savedPathLabel = savedLabel,
                sizeBytes = written,
                sha256 = actualSha,
                codename = codename.ifBlank { Build.DEVICE ?: "generic" },
                autoQueued = autoQueue,
                receivedAtMs = System.currentTimeMillis()
            )
        }

        private fun executeLocalReboot(
            target: PeerRemoteRebootTarget,
            hasRoot: Boolean,
            shizukuReady: Boolean
        ): Pair<Boolean, String> {
            val cmd = when (target) {
                PeerRemoteRebootTarget.SYSTEM -> "svc power reboot || reboot || setprop sys.powerctl reboot"
                PeerRemoteRebootTarget.RECOVERY -> "reboot recovery || setprop sys.powerctl reboot,recovery"
                PeerRemoteRebootTarget.BOOTLOADER -> "reboot bootloader || setprop sys.powerctl reboot,bootloader"
                PeerRemoteRebootTarget.FASTBOOTD -> "reboot fastboot || setprop sys.powerctl reboot,fastboot"
                PeerRemoteRebootTarget.MTK_PRELOADER -> "reboot preloader || setprop sys.powerctl reboot,preloader"
                PeerRemoteRebootTarget.EDL -> "reboot edl || setprop sys.powerctl reboot,edl"
            }
            return try {
                val resText = when {
                    hasRoot -> {
                        val r = RootEngine.execSu(cmd, timeoutSec = 8)
                        r.combined.ifBlank { "Root reboot (${target.labelEn}) triggered ✅" }
                    }
                    shizukuReady -> {
                        val r = ShizukuEngine.execShell(context, cmd, timeoutSec = 8)
                        r.combined.ifBlank { "Shizuku reboot (${target.labelEn}) triggered ✅" }
                    }
                    else -> {
                        return Pair(false, "برای ریبوت خود گوشی هدف، روی گوشی هدف Root Opt-In یا Shizuku را فعال کنید (یا از کابل OTG استفاده کنید).")
                    }
                }
                Pair(true, resText)
            } catch (e: Exception) {
                Pair(false, e.message ?: "Reboot Failed")
            }
        }

        private fun executeLocalShell(
            command: String,
            hasRoot: Boolean,
            shizukuReady: Boolean
        ): String {
            return when {
                hasRoot -> RootEngine.execSu(command, timeoutSec = 25).combined.ifBlank { "(empty output)" }
                shizukuReady -> ShizukuEngine.execShell(context, command, timeoutSec = 25).combined.ifBlank { "(empty output)" }
                else -> {
                    val proc = ProcessBuilder("sh", "-c", command).redirectErrorStream(true).start()
                    val txt = proc.inputStream.bufferedReader().readText()
                    proc.waitFor()
                    txt.ifBlank { "(empty output, uid=app)" }
                }
            }
        }
    }

    fun discoverPeersOnLan(timeoutMs: Int = 2500): List<DiscoveredPeer> {
        val found = linkedMapOf<String, DiscoveredPeer>()
        val myIps = getLocalIpv4Addresses().toSet()
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket(null).apply {
                reuseAddress = true
                soTimeout = 450
                bind(InetSocketAddress(UDP_DISCOVERY_PORT))
            }
            val buf = ByteArray(2048)
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    socket.receive(packet)
                    val senderIp = packet.address?.hostAddress?.trim().orEmpty()
                    if (senderIp.isBlank() || senderIp in myIps) continue
                    val raw = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    val json = JSONObject(raw)
                    if (json.optString("app") != "OTGFlashTool") continue
                    val peerPort = json.optInt("port", DEFAULT_TCP_PORT)
                    if (peerPort !in 1..65535) continue
                    val peer = DiscoveredPeer(
                        ip = senderIp,
                        port = peerPort,
                        deviceLabel = json.optString("label", senderIp),
                        codename = json.optString("codename", ""),
                        appVersion = json.optString("ver", "?"),
                        lastSeenMs = System.currentTimeMillis()
                    )
                    found["$senderIp:${peer.port}"] = peer
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { socket?.close() }
        }
        return found.values.toList()
    }

    fun connectAndFetchPeerInfo(
        host: String,
        port: Int,
        pin: String
    ): PeerDeviceInfo {
        Socket().use { sock ->
            sock.connect(InetSocketAddress(host.trim(), port), 5000)
            sock.soTimeout = 10_000
            val dos = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
            val dis = DataInputStream(BufferedInputStream(sock.getInputStream()))
            sendJsonFrame(
                dos,
                JSONObject().apply {
                    put("action", "PING_INFO")
                    put("pin", pin.trim())
                }
            )
            val resp = readJsonFrame(dis)
            if (!resp.optBoolean("ok", false)) {
                throw IllegalStateException(resp.optString("error", "اتصال ناموفق بود."))
            }
            val infoObj = resp.optJSONObject("info")
                ?: throw IllegalStateException("پاسخ مشخصات دستگاه معتبر نیست.")
            return PeerDeviceInfo.fromJson(infoObj, host.trim(), port)
        }
    }

    fun pushFileToPeer(
        context: Context,
        host: String,
        port: Int,
        pin: String,
        uri: Uri,
        fileName: String,
        fileSize: Long,
        codename: String,
        autoAddQueue: Boolean,
        onProgress: (sent: Long, total: Long) -> Unit
    ): String {
        val resolver = context.contentResolver
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(64 * 1024)
        var measuredSize = 0L

        resolver.openInputStream(uri)?.use { input ->
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
                measuredSize += n
            }
        } ?: throw IllegalStateException("امکان خواندن فایل $fileName وجود ندارد.")

        val actualSize = if (measuredSize > 0L) measuredSize else fileSize
        require(actualSize > 0L) { "حجم فایل $fileName صفر یا نامعتبر است." }
        val shaHex = digest.digest().joinToString("") { "%02x".format(it) }

        Socket().use { sock ->
            sock.connect(InetSocketAddress(host.trim(), port), 6000)
            sock.soTimeout = 120_000
            val dos = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
            val dis = DataInputStream(BufferedInputStream(sock.getInputStream()))

            sendJsonFrame(
                dos,
                JSONObject().apply {
                    put("action", "FILE_PUSH")
                    put("pin", pin.trim())
                    put("fileName", fileName)
                    put("sizeBytes", actualSize)
                    put("sha256", shaHex)
                    put("codename", codename)
                    put("autoAddQueue", autoAddQueue)
                }
            )

            var sent = 0L
            resolver.openInputStream(uri)?.use { input ->
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    dos.write(buf, 0, n)
                    sent += n
                    onProgress(sent, actualSize)
                }
                dos.flush()
            } ?: throw IllegalStateException("امکان ارسال استریم فایل $fileName وجود ندارد.")

            val resp = readJsonFrame(dis)
            if (!resp.optBoolean("ok", false)) {
                throw IllegalStateException(resp.optString("error", "خطا در تایید فایل روی گوشی مقابل."))
            }
            return resp.optString("message", "$fileName ارسال و تایید شد ✅")
        }
    }

    fun sendRemoteReboot(
        host: String,
        port: Int,
        pin: String,
        target: PeerRemoteRebootTarget
    ): String {
        Socket().use { sock ->
            sock.connect(InetSocketAddress(host.trim(), port), 5000)
            sock.soTimeout = 12_000
            val dos = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
            val dis = DataInputStream(BufferedInputStream(sock.getInputStream()))
            sendJsonFrame(
                dos,
                JSONObject().apply {
                    put("action", "REBOOT_CMD")
                    put("pin", pin.trim())
                    put("target", target.name)
                }
            )
            val resp = readJsonFrame(dis)
            if (!resp.optBoolean("ok", false)) {
                throw IllegalStateException(resp.optString("error", "دستور ریبوت رد شد."))
            }
            return resp.optString("output", "دستور ریبوت (${target.labelEn}) اجرا شد ✅")
        }
    }

    fun sendRemoteShell(
        host: String,
        port: Int,
        pin: String,
        command: String
    ): String {
        Socket().use { sock ->
            sock.connect(InetSocketAddress(host.trim(), port), 5000)
            sock.soTimeout = 30_000
            val dos = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
            val dis = DataInputStream(BufferedInputStream(sock.getInputStream()))
            sendJsonFrame(
                dos,
                JSONObject().apply {
                    put("action", "SHELL_CMD")
                    put("pin", pin.trim())
                    put("command", command)
                }
            )
            val resp = readJsonFrame(dis)
            if (!resp.optBoolean("ok", false)) {
                throw IllegalStateException(resp.optString("error", "اجرای دستور رد شد."))
            }
            return resp.optString("output", "(empty)")
        }
    }

    fun exportSelfApkToDownloads(context: Context, versionLabel: String): Pair<Uri, String> {
        val srcApk = File(context.applicationInfo.sourceDir)
        require(srcApk.exists() && srcApk.length() > 0L) {
            "فایل نصبی APK برنامه یافت نشد."
        }
        val cleanVer = versionLabel.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val outName = "OTGFlashTool-$cleanVer.apk"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, outName)
                put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                put(MediaStore.Downloads.RELATIVE_PATH, "Download/OTGFlashTool")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val destUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("خطا در ایجاد APK در پوشه Downloads/OTGFlashTool")
            try {
                FileInputStream(srcApk).use { input ->
                    resolver.openOutputStream(destUri)?.use { out ->
                        input.copyTo(out, 64 * 1024)
                        out.flush()
                    } ?: throw IllegalStateException("امکان باز کردن خروجی APK وجود ندارد.")
                }
                resolver.update(
                    destUri,
                    ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                    null,
                    null
                )
            } catch (t: Throwable) {
                runCatching { resolver.delete(destUri, null, null) }
                throw t
            }
            return Pair(destUri, "Downloads/OTGFlashTool/$outName")
        } else {
            val dir = runCatching {
                val pub = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                File(pub, "OTGFlashTool").apply { mkdirs() }
            }.getOrNull()?.takeIf { it.exists() && it.canWrite() }
                ?: (context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir)
            val dest = File(dir, outName)
            FileInputStream(srcApk).use { input ->
                FileOutputStream(dest).use { out ->
                    input.copyTo(out, 64 * 1024)
                    out.flush()
                }
            }
            return Pair(Uri.fromFile(dest), dest.absolutePath)
        }
    }

    private fun sendJsonFrame(dos: DataOutputStream, json: JSONObject) {
        val bytes = json.toString().toByteArray(Charsets.UTF_8)
        dos.writeInt(MAGIC)
        dos.writeByte(FRAME_JSON)
        dos.writeInt(bytes.size)
        dos.write(bytes)
        dos.flush()
    }

    private fun readJsonFrame(dis: DataInputStream): JSONObject {
        val magic = dis.readInt()
        require(magic == MAGIC) { "پروتکل PeerLink نامعتبر است." }
        val frameType = dis.readByte().toInt()
        require(frameType == FRAME_JSON) { "فریم JSON انتظار می‌رفت." }
        val len = dis.readInt()
        require(len in 1..MAX_JSON_BYTES) { "اندازه پیام PeerLink غیرمجاز است ($len)." }
        val buf = ByteArray(len)
        dis.readFully(buf)
        return JSONObject(String(buf, Charsets.UTF_8))
    }
}
