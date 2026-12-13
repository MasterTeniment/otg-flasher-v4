package com.otgflashtool.app.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import com.otgflashtool.app.root.ShellExecResult
import rikka.shizuku.Shizuku
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

data class ShizukuStatusInfo(
    val supportedSdk: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M,
    val managerInstalled: Boolean = false,
    val binderAlive: Boolean = false,
    val isPermissionGranted: Boolean = false,
    val serverUid: Int = -1,
    val serverVersion: Int = -1,
    val serviceBound: Boolean = false,
    val activeSlot: String = "",
    val selinuxMode: String = "",
    val bootBlockPath: String = "",
    val initBootBlockPath: String = "",
    val recoveryBlockPath: String = "",
    val vendorBootBlockPath: String = "",
    val errorDetail: String = ""
) {
    val isRootMode: Boolean get() = isPermissionGranted && serverUid == 0
    val isAdbShellMode: Boolean get() = isPermissionGranted && serverUid == 2000
    val isReady: Boolean get() = binderAlive && isPermissionGranted
}

object ShizukuEngine {
    const val SHIZUKU_PERMISSION_REQUEST_CODE = 3401
    private const val SERVICE_VERSION = 40
    private const val SHIZUKU_MANAGER_PKG = "moe.shizuku.privileged.api"

    @Volatile
    private var remoteService: IShizukuShellService? = null

    @Volatile
    private var userServiceArgs: Shizuku.UserServiceArgs? = null

    private val listenersRegistered = AtomicBoolean(false)
    private var statusCallback: (() -> Unit)? = null
    private var permissionCallback: ((Boolean) -> Unit)? = null

    @Volatile
    private var activeBindLatch: CountDownLatch? = null

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        statusCallback?.invoke()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        remoteService = null
        activeBindLatch?.countDown()
        statusCallback?.invoke()
    }

    private val permResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            permissionCallback?.invoke(granted)
            statusCallback?.invoke()
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remoteService = if (service != null && service.pingBinder()) {
                IShizukuShellService.Stub.asInterface(service)
            } else {
                null
            }
            activeBindLatch?.countDown()
            statusCallback?.invoke()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            remoteService = null
            activeBindLatch?.countDown()
            statusCallback?.invoke()
        }
    }

    fun initListeners(onStatusChanged: () -> Unit, onPermissionResult: (Boolean) -> Unit) {
        statusCallback = onStatusChanged
        permissionCallback = onPermissionResult
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        if (listenersRegistered.compareAndSet(false, true)) {
            runCatching {
                Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
                Shizuku.addBinderDeadListener(binderDeadListener)
                Shizuku.addRequestPermissionResultListener(permResultListener)
            }
        }
    }

    fun releaseListeners() {
        statusCallback = null
        permissionCallback = null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        if (listenersRegistered.compareAndSet(true, false)) {
            runCatching {
                Shizuku.removeBinderReceivedListener(binderReceivedListener)
                Shizuku.removeBinderDeadListener(binderDeadListener)
                Shizuku.removeRequestPermissionResultListener(permResultListener)
                val args = userServiceArgs
                if (args != null) {
                    Shizuku.unbindUserService(args, serviceConnection, true)
                }
            }
        }
    }

    fun isShizukuManagerInstalled(context: Context): Boolean {
        return runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(SHIZUKU_MANAGER_PKG, 0)
            true
        }.getOrDefault(false)
    }

    fun readPassiveStatus(context: Context): ShizukuStatusInfo {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return ShizukuStatusInfo(
                supportedSdk = false,
                errorDetail = "Shizuku requires Android 6.0+ (API 23+)."
            )
        }
        val installed = isShizukuManagerInstalled(context)
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!alive) {
            return ShizukuStatusInfo(
                supportedSdk = true,
                managerInstalled = installed,
                binderAlive = false,
                isPermissionGranted = false,
                errorDetail = if (installed) {
                    "Shizuku installed but service is not started yet."
                } else {
                    "Shizuku / Sui is not active on this device."
                }
            )
        }
        val ver = runCatching { Shizuku.getVersion() }.getOrDefault(-1)
        val preV11 = runCatching { Shizuku.isPreV11() }.getOrDefault(false)
        if (preV11) {
            return ShizukuStatusInfo(
                supportedSdk = true,
                managerInstalled = installed,
                binderAlive = true,
                serverVersion = ver,
                errorDetail = "Shizuku pre-v11 is not supported; update Shizuku."
            )
        }
        val uid = runCatching { Shizuku.getUid() }.getOrDefault(-1)
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val bound = remoteService?.asBinder()?.pingBinder() == true
        return ShizukuStatusInfo(
            supportedSdk = true,
            managerInstalled = installed,
            binderAlive = true,
            isPermissionGranted = granted,
            serverUid = uid,
            serverVersion = ver,
            serviceBound = bound
        )
    }

    fun requestShizukuPermission(context: Context): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return "UNSUPPORTED_SDK"
        }
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            return "NOT_RUNNING"
        }
        if (runCatching { Shizuku.isPreV11() }.getOrDefault(false)) {
            return "PRE_V11"
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (granted) return "ALREADY_GRANTED"
        if (runCatching { Shizuku.shouldShowRequestPermissionRationale() }.getOrDefault(false)) {
            return "RATIONALE_DENIED"
        }
        runCatching {
            Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
        }.onFailure {
            return "ERROR:${it.message}"
        }
        return "REQUESTED"
    }

    @Synchronized
    private fun ensureBoundService(context: Context): IShizukuShellService? {
        val current = remoteService
        if (current != null && current.asBinder().pingBinder()) {
            return current
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return null
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) return null
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (!granted) return null

        val args = userServiceArgs ?: Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuShellUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shizuku_shell")
            .debuggable(false)
            .version(SERVICE_VERSION)
            .also { userServiceArgs = it }

        val latch = CountDownLatch(1)
        activeBindLatch = latch
        val boundCall = runCatching {
            Shizuku.bindUserService(args, serviceConnection)
            true
        }.getOrDefault(false)
        if (!boundCall) {
            activeBindLatch = null
            return null
        }
        runCatching { latch.await(8L, TimeUnit.SECONDS) }
        activeBindLatch = null
        return remoteService?.takeIf { it.asBinder().pingBinder() }
    }

    fun execShell(context: Context, script: String, timeoutSec: Long = 60L): ShellExecResult {
        val svc = ensureBoundService(context)
            ?: return ShellExecResult(-1, "", "Shizuku UserService is not bound or permission denied.")
        return try {
            val raw = svc.runShell(script, timeoutSec)
            val exitLine = raw.lineSequence().firstOrNull { it.startsWith("__EXIT=") }
            val exitCode = exitLine?.substringAfter("__EXIT=")?.trim()?.toIntOrNull() ?: -1
            val stdout = raw.substringAfter("__OUT=", "").substringBefore("\n__ERR_MARK__")
            val stderr = if (raw.contains("__ERR_MARK__")) raw.substringAfter("__ERR_MARK__", "") else ""
            ShellExecResult(exitCode, stdout, stderr)
        } catch (t: Throwable) {
            remoteService = null
            ShellExecResult(-1, "", t.message ?: t::class.java.simpleName)
        }
    }

    fun probeAndPopulate(context: Context, onLog: (String) -> Unit): ShizukuStatusInfo {
        val base = readPassiveStatus(context)
        if (!base.isReady) {
            return base
        }
        val probeScript = """
            echo "MYUID=${'$'}(id -u 2>/dev/null || echo -1)"
            echo "SLOT=${'$'}(getprop ro.boot.slot_suffix 2>/dev/null || true)"
            echo "SE=${'$'}(getenforce 2>/dev/null || echo unknown)"
            SLOT=${'$'}(getprop ro.boot.slot_suffix 2>/dev/null || true)
            find_part() {
              NAME=${'$'}1
              for p in \
                "/dev/block/bootdevice/by-name/${'$'}NAME${'$'}SLOT" \
                "/dev/block/bootdevice/by-name/${'$'}NAME" \
                "/dev/block/by-name/${'$'}NAME${'$'}SLOT" \
                "/dev/block/by-name/${'$'}NAME" \
                /dev/block/platform/*/by-name/"${'$'}NAME${'$'}SLOT" \
                /dev/block/platform/*/by-name/"${'$'}NAME"; do
                if [ -e "${'$'}p" ]; then
                  echo "${'$'}p"
                  return
                fi
              done
            }
            echo "P_BOOT=${'$'}(find_part boot)"
            echo "P_INIT=${'$'}(find_part init_boot)"
            echo "P_REC=${'$'}(find_part recovery)"
            echo "P_VBOOT=${'$'}(find_part vendor_boot)"
        """.trimIndent()
        val res = execShell(context, probeScript, timeoutSec = 15L)
        if (!res.isSuccess && res.stdout.isBlank()) {
            val err = res.stderr.ifBlank { "Shizuku service bind failed" }
            onLog("Shizuku probe failed: $err")
            return base.copy(serviceBound = false, errorDetail = err)
        }
        val map = mutableMapOf<String, String>()
        res.stdout.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
        }
        val uidVal = map["MYUID"]?.toIntOrNull() ?: base.serverUid
        val modeDesc = if (uidVal == 0) "Root / Sui (uid=0)" else "ADB Shell (uid=$uidVal)"
        val populated = base.copy(
            serverUid = uidVal,
            serviceBound = true,
            activeSlot = map["SLOT"].orEmpty(),
            selinuxMode = map["SE"].orEmpty(),
            bootBlockPath = map["P_BOOT"].orEmpty(),
            initBootBlockPath = map["P_INIT"].orEmpty(),
            recoveryBlockPath = map["P_REC"].orEmpty(),
            vendorBootBlockPath = map["P_VBOOT"].orEmpty(),
            errorDetail = ""
        )
        onLog("Shizuku آماده شد ✅ ($modeDesc · v${populated.serverVersion} · slot=${populated.activeSlot.ifBlank { "A-only" }})")
        return populated
    }

    fun inspectHostUsbAndPropsWithShizuku(context: Context, onLog: (String) -> Unit): String {
        val script = """
            echo "=== Shizuku Identity ==="
            id
            echo "=== Android / Hardware Props ==="
            echo "model=${'$'}(getprop ro.product.model) | device=${'$'}(getprop ro.product.device) | board=${'$'}(getprop ro.board.platform)"
            echo "slot=${'$'}(getprop ro.boot.slot_suffix) | ab=${'$'}(getprop ro.build.ab_update) | dynamic=${'$'}(getprop ro.boot.dynamic_partitions) | treble=${'$'}(getprop ro.treble.enabled)"
            echo "=== USB /dev/bus/usb ==="
            ls -l /dev/bus/usb/*/* 2>/dev/null | head -n 16 || true
            echo "=== dumpsys usb (head) ==="
            dumpsys usb 2>/dev/null | grep -iE 'UsbDevice|mProduct|mManufacturer|host|otg|role|state|connected' | head -n 24 || true
        """.trimIndent()
        val res = execShell(context, script, timeoutSec = 15L)
        val out = res.combined.ifBlank { "No output from Shizuku shell" }
        onLog("تشخیص سخت‌افزار و USB میزبان با Shizuku:\n$out")
        return out
    }
}
