package com.otgflashtool.app.tools

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.otgflashtool.app.protocol.AdbProtocol
import com.otgflashtool.app.shizuku.ShizukuEngine
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

enum class TerminalTransportMode(
    val labelFa: String,
    val labelEn: String,
    val badge: String
) {
    HOST_SHELL("شل محلی گوشی (Termux-style)", "Host Shell (/system/bin/sh)", "HOST"),
    HOST_ROOT("شل روت گوشی (su)", "Host Root (su)", "ROOT"),
    SHIZUKU("شل Shizuku / Sui", "Shizuku / Sui Shell", "SHIZUKU"),
    TARGET_ADB_OTG("شل گوشی دوم (ADB OTG)", "Target ADB OTG Shell", "OTG-ADB")
}

enum class TerminalLineKind {
    BANNER,
    PROMPT,
    STDOUT,
    STDERR,
    INFO
}

data class TerminalLine(
    val text: String,
    val kind: TerminalLineKind = TerminalLineKind.STDOUT
)

data class TerminalSessionState(
    val id: String,
    val title: String,
    val mode: TerminalTransportMode = TerminalTransportMode.HOST_SHELL,
    val cwd: String = "/sdcard",
    val lines: List<TerminalLine> = emptyList(),
    val history: List<String> = emptyList(),
    val isRunning: Boolean = false
)

data class TerminalExecOutcome(
    val newCwd: String,
    val exitCode: Int
)

object TerminalEmulatorEngine {

    private val activeProcesses = ConcurrentHashMap<String, Process>()
    private val ansiRegex = Regex("\u001B\\[[0-9;?]*[ -/]*[@-~]")
    private const val CWD_MARKER = "__OTG_CWD__="
    private const val EC_MARKER = "__OTG_EC__="

    fun stripAnsi(raw: String): String = ansiRegex.replace(raw, "")

    fun defaultCwd(context: Context): String {
        val ext = runCatching { Environment.getExternalStorageDirectory() }.getOrNull()
        if (ext != null && ext.exists() && ext.canRead()) {
            return ext.absolutePath
        }
        return context.filesDir.absolutePath
    }

    fun initialBannerLines(context: Context, isFa: Boolean): List<TerminalLine> {
        val termuxAvailable = File("/data/data/com.termux/files/usr/bin").exists()
        val header = if (isFa) {
            "ترمینال تعاملی OTG FlashTool (سبک Termux)"
        } else {
            "OTG FlashTool Interactive Terminal (Termux-style)"
        }
        val sub = if (isFa) {
            "دستورات مثل help، sysinfo، getprop، ls، df -h را بزنید یا حالت Target ADB OTG را برای کنترل گوشی دوم انتخاب کنید."
        } else {
            "Type 'help', 'sysinfo', 'getprop', 'ls', or switch to Target ADB OTG to control a 2nd phone over USB."
        }
        val termuxLine = if (termuxAvailable) {
            if (isFa) "پکیج‌های Termux در PATH شناسایی شدند (/data/data/com.termux/files/usr/bin) ✅"
            else "Termux bin prefix detected & added to PATH ✅"
        } else {
            if (isFa) "محیط شل بومی اندروید (/system/bin/sh) آماده است."
            else "Android native POSIX shell (/system/bin/sh) ready."
        }
        return listOf(
            TerminalLine(header, TerminalLineKind.BANNER),
            TerminalLine(sub, TerminalLineKind.INFO),
            TerminalLine(termuxLine, TerminalLineKind.INFO)
        )
    }

    fun cancelSession(sessionId: String): Boolean {
        val proc = activeProcesses.remove(sessionId) ?: return false
        runCatching { proc.destroy() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { proc.destroyForcibly() }
        }
        return true
    }

    private fun singleQuote(value: String): String =
        "'" + value.replace("'", "'\"'\"'") + "'"

    private fun buildHostEnvironment(context: Context): Map<String, String> {
        val env = LinkedHashMap<String, String>()
        val existingPath = System.getenv("PATH") ?: "/system/bin:/system/xbin:/vendor/bin"
        val extraBins = listOf(
            "/data/data/com.termux/files/usr/bin",
            "/data/data/com.termux/files/usr/bin/applets",
            "/data/adb/magisk",
            "/data/adb/ksu/bin",
            "/data/adb/ap/bin"
        ).filter { File(it).exists() }
        val combinedPath = (extraBins + existingPath.split(':'))
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(":")
        env["PATH"] = combinedPath
        env["HOME"] = context.filesDir.absolutePath
        env["TMPDIR"] = context.cacheDir.absolutePath
        env["TERM"] = "xterm-256color"
        env["LANG"] = "en_US.UTF-8"
        if (File("/data/data/com.termux/files/usr").exists()) {
            env["PREFIX"] = "/data/data/com.termux/files/usr"
        }
        return env
    }

    fun buildSysInfoReport(context: Context): String {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)

        val stat = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
        val freeStorageGb = if (stat != null) {
            String.format(Locale.US, "%.2f GB", stat.availableBytes / (1024.0 * 1024.0 * 1024.0))
        } else "?"
        val totalStorageGb = if (stat != null) {
            String.format(Locale.US, "%.2f GB", stat.totalBytes / (1024.0 * 1024.0 * 1024.0))
        } else "?"

        val usbHost = context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
        val kernel = System.getProperty("os.version") ?: "unknown"
        val abis = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Build.SUPPORTED_ABIS.joinToString(", ")
        } else {
            @Suppress("DEPRECATION")
            Build.CPU_ABI
        }
        val termuxBin = File("/data/data/com.termux/files/usr/bin").exists()

        return buildString {
            appendLine("=== OTG FlashTool Terminal (sysinfo) ===")
            appendLine("Device   : ${Build.BRAND} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Hardware : ${Build.HARDWARE} / Board=${Build.BOARD}")
            appendLine("Android  : ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Kernel   : $kernel")
            appendLine("ABIs     : $abis")
            appendLine("RAM      : ${availRamMb} MB free / ${totalRamMb} MB total")
            appendLine("Storage  : $freeStorageGb free / $totalStorageGb total")
            appendLine("USB Host : $usbHost")
            appendLine("Termux   : ${if (termuxBin) "Prefix available" else "Not installed / sandboxed"}")
        }.trimEnd()
    }

    fun helpText(isFa: Boolean): String = if (isFa) {
        """
        دستورات آماده و کاربردی:
        • sysinfo / neofetch  -> نمایش مشخصات زنده سخت‌افزار، کرنل، رم و فضای ذخیره‌سازی
        • clear               -> پاک کردن صفحه ترمینال
        • pwd / cd <path>     -> تغییر مسیر کاری (در تمام حالت‌ها حفظ می‌شود)
        • ls -la /sdcard      -> مشاهده فایل‌ها و دسترسی‌ها
        • getprop | grep abi  -> بررسی ویژگی‌های سیستم (ABI, slot, bootloader)
        • ls -l /dev/block/by-name -> لیست پارتیشن‌های گوشی (نیازمند روت یا ADB ریکاوری)
        • dumpsys usb         -> بررسی پورت USB (از طریق Shizuku یا Root یا ADB)
        • از دکمه OTG-ADB در نوار بالا می‌توانید مستقیماً داخل شل گوشی دوم دستور بزنید!
        """.trimIndent()
    } else {
        """
        Useful Terminal Commands:
        • sysinfo / neofetch  -> Show live CPU/ABI, RAM, kernel, storage & USB Host info
        • clear               -> Clear terminal buffer
        • pwd / cd <path>     -> Change working directory (persisted per session)
        • ls -la /sdcard      -> List directory contents
        • getprop | grep abi  -> Inspect Android properties (ABI, slot, bootloader)
        • ls -l /dev/block/by-name -> List block partitions (Root or Target Recovery ADB)
        • dumpsys usb         -> Inspect USB Host stack (Shizuku / Root / Target ADB)
        • Switch mode to OTG-ADB above to execute shell commands directly on the 2nd phone!
        """.trimIndent()
    }

    fun executeCommand(
        context: Context,
        sessionId: String,
        mode: TerminalTransportMode,
        cwd: String,
        rawCommand: String,
        rootOptInEnabled: Boolean,
        rootGranted: Boolean,
        activeAdb: AdbProtocol?,
        isFa: Boolean,
        onLine: (TerminalLine) -> Unit
    ): TerminalExecOutcome {
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) {
            return TerminalExecOutcome(cwd, 0)
        }

        if (trimmed.equals("help", ignoreCase = true) || trimmed == "?") {
            helpText(isFa).lines().forEach { onLine(TerminalLine(it, TerminalLineKind.INFO)) }
            return TerminalExecOutcome(cwd, 0)
        }

        if (trimmed.equals("sysinfo", ignoreCase = true) || trimmed.equals("neofetch", ignoreCase = true)) {
            buildSysInfoReport(context).lines().forEach { onLine(TerminalLine(it, TerminalLineKind.INFO)) }
            return TerminalExecOutcome(cwd, 0)
        }

        return when (mode) {
            TerminalTransportMode.HOST_SHELL -> runLocalProcess(
                sessionId = sessionId,
                commandArgs = listOf("/system/bin/sh"),
                context = context,
                cwd = cwd,
                userCommand = trimmed,
                onLine = onLine
            )

            TerminalTransportMode.HOST_ROOT -> {
                if (!rootOptInEnabled || !rootGranted) {
                    val msg = if (isFa) {
                        "دسترسی روت فعال نیست. ابتدا کلید «Root Opt-In» را در بالای همین تب روشن و تایید کنید."
                    } else {
                        "Root access is not enabled/verified. Enable and verify 'Root Opt-In' at the top first."
                    }
                    onLine(TerminalLine(msg, TerminalLineKind.STDERR))
                    return TerminalExecOutcome(cwd, 1)
                }
                runLocalProcess(
                    sessionId = sessionId,
                    commandArgs = listOf("su", "-c", "sh"),
                    context = context,
                    cwd = cwd,
                    userCommand = trimmed,
                    onLine = onLine
                )
            }

            TerminalTransportMode.SHIZUKU -> runShizukuCommand(
                context = context,
                cwd = cwd,
                userCommand = trimmed,
                isFa = isFa,
                onLine = onLine
            )

            TerminalTransportMode.TARGET_ADB_OTG -> runAdbCommand(
                activeAdb = activeAdb,
                cwd = cwd,
                userCommand = trimmed,
                isFa = isFa,
                onLine = onLine
            )
        }
    }

    private fun buildWrappedShellScript(cwd: String, userCommand: String): String {
        val quotedCwd = singleQuote(cwd)
        return buildString {
            append("cd ").append(quotedCwd).append(" 2>/dev/null || true\n")
            append(userCommand).append('\n')
            append("__OTG_EC__=\$?\n")
            append("printf '\\n").append(CWD_MARKER).append("%s\\n").append(EC_MARKER)
            append("%s\\n' \"\$(pwd)\" \"\$__OTG_EC__\"\n")
        }
    }

    private fun runLocalProcess(
        sessionId: String,
        commandArgs: List<String>,
        context: Context,
        cwd: String,
        userCommand: String,
        onLine: (TerminalLine) -> Unit
    ): TerminalExecOutcome {
        val pb = ProcessBuilder(commandArgs)
        val dirFile = File(cwd)
        if (dirFile.exists() && dirFile.isDirectory && dirFile.canRead()) {
            pb.directory(dirFile)
        } else {
            pb.directory(context.filesDir)
        }
        val env = pb.environment()
        buildHostEnvironment(context).forEach { (k, v) -> env[k] = v }

        val process = pb.start()
        activeProcesses[sessionId] = process

        var updatedCwd = cwd
        var parsedEc: Int? = null

        return try {
            val wrapped = buildWrappedShellScript(cwd, userCommand)
            process.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(wrapped)
                writer.write("exit\n")
                writer.flush()
            }

            val errThread = thread(start = true, isDaemon = true, name = "term-err-$sessionId") {
                runCatching {
                    process.errorStream.bufferedReader(Charsets.UTF_8).forEachLine { line ->
                        val clean = stripAnsi(line)
                        onLine(TerminalLine(clean, TerminalLineKind.STDERR))
                    }
                }
            }

            runCatching {
                process.inputStream.bufferedReader(Charsets.UTF_8).forEachLine { rawLine ->
                    val clean = stripAnsi(rawLine)
                    when {
                        clean.startsWith(CWD_MARKER) -> {
                            val candidate = clean.removePrefix(CWD_MARKER).trim()
                            if (candidate.isNotEmpty()) updatedCwd = candidate
                        }
                        clean.startsWith(EC_MARKER) -> {
                            parsedEc = clean.removePrefix(EC_MARKER).trim().toIntOrNull()
                        }
                        else -> {
                            onLine(TerminalLine(clean, TerminalLineKind.STDOUT))
                        }
                    }
                }
            }

            val exitVal = process.waitFor()
            runCatching { errThread.join(500L) }
            TerminalExecOutcome(updatedCwd, parsedEc ?: exitVal)
        } catch (t: Throwable) {
            onLine(TerminalLine(t.message ?: t::class.java.simpleName, TerminalLineKind.STDERR))
            TerminalExecOutcome(updatedCwd, -1)
        } finally {
            activeProcesses.remove(sessionId)
            runCatching { process.destroy() }
        }
    }

    private fun runShizukuCommand(
        context: Context,
        cwd: String,
        userCommand: String,
        isFa: Boolean,
        onLine: (TerminalLine) -> Unit
    ): TerminalExecOutcome {
        val status = ShizukuEngine.readPassiveStatus(context)
        if (!status.isReady) {
            val msg = if (isFa) {
                "Shizuku متصل یا تایید نشده است. از کارت Shizuku در بالای صفحه مجوز را بدهید."
            } else {
                "Shizuku is not ready/authorized. Tap Authorize Shizuku above first."
            }
            onLine(TerminalLine(msg, TerminalLineKind.STDERR))
            return TerminalExecOutcome(cwd, 1)
        }
        val wrapped = buildWrappedShellScript(cwd, userCommand)
        val res = ShizukuEngine.execShell(context, wrapped, timeoutSec = 60L)
        var updatedCwd = cwd
        var parsedEc = res.exitCode

        stripAnsi(res.stdout).lines().forEach { line ->
            when {
                line.startsWith(CWD_MARKER) -> {
                    val p = line.removePrefix(CWD_MARKER).trim()
                    if (p.isNotEmpty()) updatedCwd = p
                }
                line.startsWith(EC_MARKER) -> {
                    parsedEc = line.removePrefix(EC_MARKER).trim().toIntOrNull() ?: parsedEc
                }
                else -> if (line.isNotEmpty()) onLine(TerminalLine(line, TerminalLineKind.STDOUT))
            }
        }
        stripAnsi(res.stderr).lines().filter { it.isNotBlank() }.forEach { errLine ->
            onLine(TerminalLine(errLine, TerminalLineKind.STDERR))
        }
        return TerminalExecOutcome(updatedCwd, parsedEc)
    }

    private fun runAdbCommand(
        activeAdb: AdbProtocol?,
        cwd: String,
        userCommand: String,
        isFa: Boolean,
        onLine: (TerminalLine) -> Unit
    ): TerminalExecOutcome {
        if (activeAdb == null) {
            val msg = if (isFa) {
                "گوشی دومی در حالت ADB از طریق OTG متصل نیست."
            } else {
                "No target device connected in ADB mode over USB OTG."
            }
            onLine(TerminalLine(msg, TerminalLineKind.STDERR))
            return TerminalExecOutcome(cwd, 1)
        }
        return try {
            val quotedCwd = singleQuote(cwd)
            val adbCmd = "cd $quotedCwd 2>/dev/null; ($userCommand); __EC=\$?; printf '\\n${CWD_MARKER}%s\\n${EC_MARKER}%s\\n' \"\$(pwd)\" \"\$__EC\""
            val rawOut = activeAdb.shell(adbCmd, timeoutMs = 45000)
            var updatedCwd = cwd
            var parsedEc = 0
            stripAnsi(rawOut).lines().forEach { line ->
                when {
                    line.startsWith(CWD_MARKER) -> {
                        val p = line.removePrefix(CWD_MARKER).trim()
                        if (p.isNotEmpty()) updatedCwd = p
                    }
                    line.startsWith(EC_MARKER) -> {
                        parsedEc = line.removePrefix(EC_MARKER).trim().toIntOrNull() ?: parsedEc
                    }
                    else -> if (line.isNotEmpty()) onLine(TerminalLine(line, TerminalLineKind.STDOUT))
                }
            }
            TerminalExecOutcome(updatedCwd, parsedEc)
        } catch (t: Throwable) {
            onLine(TerminalLine(t.message ?: t::class.java.simpleName, TerminalLineKind.STDERR))
            TerminalExecOutcome(cwd, 1)
        }
    }
}
